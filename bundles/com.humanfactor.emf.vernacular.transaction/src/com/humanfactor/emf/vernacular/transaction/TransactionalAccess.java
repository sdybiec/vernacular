/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.transaction;

import java.util.Map;
import java.util.function.Supplier;

import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.transaction.RollbackException;
import org.eclipse.emf.transaction.RunnableWithResult;
import org.eclipse.emf.transaction.Transaction;
import org.eclipse.emf.transaction.TransactionalCommandStack;
import org.eclipse.emf.transaction.TransactionalEditingDomain;
import org.eclipse.emf.transaction.impl.InternalTransaction;
import org.eclipse.emf.transaction.impl.InternalTransactionalEditingDomain;
import com.humanfactor.emf.vernacular.edit.access.ModelAccess;
import com.humanfactor.emf.vernacular.expression.dependency.ChangeBatches;

/**
 * {@link ModelAccess} in EMF Transaction's transactions, usable from any
 * thread: commands run in the stack's transactions, changes without undo in a
 * write transaction of their own, and reads in a read-only one. A change or
 * read made while this thread already holds a transaction joins it.
 */
public final class TransactionalAccess implements ModelAccess {

	private final TransactionalEditingDomain domain;

	public TransactionalAccess(TransactionalEditingDomain domain) {
		this.domain = domain;
	}

	@Override
	public boolean execute(Command command) {
		if (!command.canExecute()) {
			command.dispose();
			return false;
		}
		try {
			((TransactionalCommandStack) domain.getCommandStack()).execute(command, null);
			return true;
		} catch (RollbackException e) {
			return false;
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			return false;
		}
	}

	@Override
	public void change(Runnable change) {
		InternalTransactionalEditingDomain internal = (InternalTransactionalEditingDomain) domain;
		Transaction active = internal.getActiveTransaction();
		if (active != null && active.getOwner() == Thread.currentThread() && !active.isReadOnly()) {
			ChangeBatches.of(domain.getResourceSet()).run(change);
			return;
		}
		InternalTransaction transaction;
		try {
			transaction = internal.startTransaction(false, Map.of(Transaction.OPTION_NO_UNDO, Boolean.TRUE));
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			throw new IllegalStateException("Interrupted while waiting to change the model", e);
		}
		ChangeBatches batches = ChangeBatches.of(domain.getResourceSet());
		try {
			batches.run(change);
			transaction.commit();
		} catch (RollbackException e) {
			throw new IllegalStateException(e.getStatus().getMessage(), e);
		} finally {
			if (transaction.isActive()) {
				transaction.rollback();
			}
		}
	}

	@Override
	public <T> T read(Supplier<T> reader) {
		RunnableWithResult.Impl<T> read = new RunnableWithResult.Impl<>() {
			@Override
			public void run() {
				setResult(reader.get());
			}
		};
		try {
			domain.runExclusive(read);
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			throw new IllegalStateException("Interrupted while waiting to read the model", e);
		}
		return read.getResult();
	}

	@Override
	public boolean isThreadSafe() {
		return true;
	}

	/** The domain whose transactions this access opens. */
	public TransactionalEditingDomain getDomain() {
		return domain;
	}
}

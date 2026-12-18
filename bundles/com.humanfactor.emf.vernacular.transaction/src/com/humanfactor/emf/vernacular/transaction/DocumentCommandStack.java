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

import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.common.command.CompoundCommand;
import org.eclipse.emf.transaction.RollbackException;
import org.eclipse.emf.transaction.impl.TransactionalCommandStackImpl;

import com.humanfactor.emf.bindery.core.EDocumentCommandStack;
import com.humanfactor.emf.bindery.core.EDocumentStackOperation;
import com.humanfactor.emf.bindery.core.EDocumentStackSupport;

/**
 * EMF Transaction's command stack with Bindery's save tracking and execution
 * listeners (SPI-06), so a Bindery document can use it.
 * <p>
 * Each execute, undo and redo runs in its transaction. Inside it, Bindery's
 * {@link EDocumentStackOperation} (the partition operation for a partitioned
 * model) runs around the command, and the execution listeners hear it start
 * and end, so the changes they batch are made in the transaction. The
 * transaction's triggers, such as Vernacular's reactions, run as it commits
 * and join the command's undo; the command they join keeps its label, so
 * Undo and Redo still name the user's change.
 */
public class DocumentCommandStack extends TransactionalCommandStackImpl implements EDocumentCommandStack {

	private final EDocumentStackSupport support;

	/** A stack whose commands run inside {@code operation}. */
	public DocumentCommandStack(EDocumentStackOperation operation) {
		support = new EDocumentStackSupport(this, super::isSaveNeeded, operation, this::listenerFailed);
		addCommandStackListener(event -> support.saveNeededMayHaveChanged());
	}

	/** Whether {@link #handleError} is handling a listener's failure rather than a command's. */
	private boolean listenerFailing;

	/**
	 * Handles what a command threw, as EMF's stack does, and reports it to the execution listeners
	 * (Bindery's SPI-06). Also called for a listener that throws, which is not reported to the others as
	 * a command's failure.
	 */
	@Override
	protected void handleError(Exception exception) {
		if (!listenerFailing) {
			support.commandFailed(exception);
		}
		super.handleError(exception);
	}

	private void listenerFailed(RuntimeException exception) {
		boolean outer = listenerFailing;
		listenerFailing = true;
		try {
			handleError(exception);
		} finally {
			listenerFailing = outer;
		}
	}

	@Override
	protected void doExecute(Command command, Map<?, ?> options) throws InterruptedException, RollbackException {
		super.doExecute(command, options);
		// Triggers make the stack hold a compound of the command and theirs: name it after the command.
		if (mostRecentCommand != command && mostRecentCommand instanceof CompoundCommand compound
				&& !compound.getCommandList().isEmpty() && compound.getCommandList().get(0) == command) {
			compound.setLabel(command.getLabel());
			compound.setDescription(command.getDescription());
		}
	}

	@Override
	protected void basicExecute(Command command) {
		support.run(Execution.EXECUTE, command, () -> super.basicExecute(command));
	}

	@Override
	protected void basicUndo() {
		support.run(Execution.UNDO, getUndoCommand(), super::basicUndo);
	}

	@Override
	protected void basicRedo() {
		support.run(Execution.REDO, getRedoCommand(), super::basicRedo);
	}

	@Override
	public boolean isSaveNeeded() {
		return support.isSaveNeeded();
	}

	@Override
	public void saveIsDone() {
		super.saveIsDone();
		support.saveIsDone();
	}

	@Override
	public void markSaveNeeded() {
		support.markSaveNeeded();
	}

	@Override
	public void flush() {
		support.unmark();
		super.flush();
		support.saveNeededMayHaveChanged();
	}

	@Override
	public void addSaveNeededListener(SaveNeededListener listener) {
		support.addSaveNeededListener(listener);
	}

	@Override
	public void removeSaveNeededListener(SaveNeededListener listener) {
		support.removeSaveNeededListener(listener);
	}

	@Override
	public void addExecutionListener(ExecutionListener listener) {
		support.addExecutionListener(listener);
	}

	@Override
	public void removeExecutionListener(ExecutionListener listener) {
		support.removeExecutionListener(listener);
	}
}

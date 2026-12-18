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

import java.util.HashMap;
import java.util.Map;
import java.util.function.Predicate;

import org.eclipse.core.commands.operations.IOperationHistory;
import org.eclipse.core.commands.operations.IUndoContext;
import org.eclipse.core.commands.operations.OperationHistoryFactory;

import org.eclipse.emf.common.notify.AdapterFactory;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.ResourceSet;
import org.eclipse.emf.ecore.plugin.EcorePlugin;
import org.eclipse.emf.edit.domain.AdapterFactoryEditingDomain;
import org.eclipse.emf.transaction.RollbackException;
import org.eclipse.emf.transaction.Transaction;
import org.eclipse.emf.transaction.TransactionalCommandStack;
import org.eclipse.emf.transaction.TransactionalEditingDomain;
import org.eclipse.emf.transaction.impl.InternalTransaction;
import org.eclipse.emf.transaction.impl.InternalTransactionalEditingDomain;
import org.eclipse.emf.workspace.IWorkspaceCommandStack;
import com.humanfactor.emf.vernacular.app.DocumentDomains;
import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.edit.access.ModelAccess;
import com.humanfactor.emf.vernacular.edit.behavior.Behavior;
import com.humanfactor.emf.vernacular.edit.delete.DeletionRules;

import com.humanfactor.emf.bindery.core.EDocumentCommandStack;
import com.humanfactor.emf.bindery.core.EDocumentStackOperation;

/**
 * Transactional editing domains for a {@link com.humanfactor.emf.vernacular.app.ModelDocument}:
 * <pre>
 * document.setDomains(new TransactionalDomains());
 * </pre>
 * Each open model gets a {@link TransactionalVernacularDomain} on a
 * {@link DocumentCommandStack}, so Bindery's save tracking, partitioned models
 * and Vernacular's batches work as without transactions, and
 * {@link TransactionalAccess} reads and changes it from any thread.
 * <ul>
 * <li>A behavior's reactions run as triggers that join the transaction, so
 * one Undo takes back a change and its reactions.</li>
 * <li>Validation on commit is off by default: Vernacular's own validation runs
 * after each change and reports problems, as without transactions.
 * {@link #setValidateOnCommit(boolean)} turns EMF Transaction's on, so a
 * change that breaks an error-level live constraint of EMF Validation is
 * rolled back.</li>
 * <li>Workbench undo is off by default. {@link #setWorkbenchUndo(boolean)}
 * puts each document's commands into the Eclipse operation history through
 * EMF Workspace, on a {@link DocumentWorkspaceCommandStack}, with one undo
 * context per document ({@link #getUndoContext(ModelDocument)}). Needed for a
 * history shared with operations that are not EMF commands, such as GMF
 * diagrams'; Vernacular's own Undo and Redo work either way.</li>
 * </ul>
 */
public class TransactionalDomains implements DocumentDomains {

	/**
	 * The system property that, when this bundle starts, sets the default domains
	 * of every document: {@code transactional}, or {@code workbench} for
	 * workbench undo too ({@link ModelDocument#setDefaultDomains}).
	 */
	public static final String PROPERTY = "vernacular.domains";

	private boolean validateOnCommit;
	private IOperationHistory workbenchHistory;

	/**
	 * The domains a value of {@link #PROPERTY} names: {@code transactional}, or
	 * {@code workbench} for workbench undo too; {@code null} for no value or
	 * {@code standard}.
	 *
	 * @throws IllegalArgumentException for any other value
	 */
	public static TransactionalDomains fromProperty(String value) {
		if (value == null || value.isBlank() || value.strip().equalsIgnoreCase("standard")) {
			return null;
		}
		return switch (value.strip().toLowerCase(java.util.Locale.ROOT)) {
			case "transactional" -> new TransactionalDomains();
			case "workbench" -> new TransactionalDomains().setWorkbenchUndo(true);
			default -> throw new IllegalArgumentException(
					PROPERTY + " is standard, transactional or workbench, not " + value);
		};
	}

	/** Whether a commit runs EMF Validation's live constraints and rolls back a change that breaks one. */
	public boolean isValidateOnCommit() {
		return validateOnCommit;
	}

	/** Turns validation on commit on or off for the domains made after this; off by default. */
	public TransactionalDomains setValidateOnCommit(boolean validateOnCommit) {
		this.validateOnCommit = validateOnCommit;
		return this;
	}

	/** Whether documents' commands go into the Eclipse operation history. */
	public boolean isWorkbenchUndo() {
		return workbenchHistory != null;
	}

	/**
	 * Puts the commands of the documents opened after this into the workbench's
	 * operation history, or not; off by default.
	 */
	public TransactionalDomains setWorkbenchUndo(boolean workbenchUndo) {
		return setOperationHistory(workbenchUndo ? OperationHistoryFactory.getOperationHistory() : null);
	}

	/**
	 * Puts the commands of the documents opened after this into {@code history},
	 * such as an application's own; {@code null} turns workbench undo off.
	 */
	public TransactionalDomains setOperationHistory(IOperationHistory history) {
		this.workbenchHistory = history;
		return this;
	}

	/**
	 * Transactional domains don't work with a shared model: its engine changes
	 * the objects outside any transaction when other users commit.
	 */
	@Override
	public boolean supportsSharedModels() {
		return false;
	}

	/**
	 * The undo context of a document's commands in the operation history, for
	 * the workbench's undo and redo action handlers; {@code null} when its
	 * commands are not in the history.
	 */
	public static IUndoContext getUndoContext(ModelDocument document) {
		return document.getEditingDomain().getCommandStack() instanceof IWorkspaceCommandStack stack
				? stack.getDefaultUndoContext()
				: null;
	}

	@Override
	public EDocumentCommandStack createCommandStack(EDocumentStackOperation operation) {
		return workbenchHistory != null ? new DocumentWorkspaceCommandStack(workbenchHistory, operation)
				: new DocumentCommandStack(operation);
	}

	@Override
	public AdapterFactoryEditingDomain createDomain(AdapterFactory adapterFactory, EDocumentCommandStack stack,
			ResourceSet resourceSet, DeletionRules deletionRules, Predicate<Resource> readOnly) {
		if (!(stack instanceof TransactionalCommandStack transactional)) {
			throw new IllegalArgumentException("A transactional domain needs a stack from createCommandStack");
		}
		TransactionalVernacularDomain domain = new TransactionalVernacularDomain(adapterFactory, transactional,
				resourceSet, deletionRules, readOnly);
		Map<Object, Object> options = new HashMap<>(domain.getDefaultTransactionOptions());
		options.put(Transaction.OPTION_NO_VALIDATION, !validateOnCommit);
		domain.setDefaultTransactionOptions(options);
		return domain;
	}

	@Override
	public ModelAccess createAccess(AdapterFactoryEditingDomain domain) {
		return new TransactionalAccess((TransactionalEditingDomain) domain);
	}

	/** Bindery's own changes need no undo, triggers or validation; they are the model's storage, not edits. */
	private static final Map<String, Object> BINDERY_CHANGES = Map.of(Transaction.OPTION_UNPROTECTED, Boolean.TRUE,
			Transaction.OPTION_NO_UNDO, Boolean.TRUE, Transaction.OPTION_NO_TRIGGERS, Boolean.TRUE,
			Transaction.OPTION_NO_VALIDATION, Boolean.TRUE);

	@Override
	public Runnable allowChanges(AdapterFactoryEditingDomain domain) {
		InternalTransaction transaction;
		try {
			transaction = ((InternalTransactionalEditingDomain) domain).startTransaction(false, BINDERY_CHANGES);
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			throw new IllegalStateException("Interrupted while waiting to change the model", e);
		}
		return () -> {
			if (!transaction.isActive()) {
				return;
			}
			try {
				transaction.commit();
			} catch (RollbackException | RuntimeException e) {
				EcorePlugin.INSTANCE.log(e);
			} finally {
				if (transaction.isActive()) {
					transaction.rollback();
				}
			}
		};
	}

	@Override
	public Runnable attachReactions(AdapterFactoryEditingDomain domain, Behavior behavior) {
		TransactionalEditingDomain transactional = (TransactionalEditingDomain) domain;
		ReactionTriggers triggers = new ReactionTriggers(behavior);
		transactional.addResourceSetListener(triggers);
		return () -> transactional.removeResourceSetListener(triggers);
	}
}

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

import java.util.HashSet;
import java.util.Map;

import org.eclipse.core.commands.ExecutionException;
import org.eclipse.core.commands.operations.IOperationHistory;
import org.eclipse.core.commands.operations.IOperationHistoryListener;
import org.eclipse.core.commands.operations.OperationHistoryEvent;
import org.eclipse.core.runtime.IAdaptable;
import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.NullProgressMonitor;
import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.transaction.RollbackException;
import org.eclipse.emf.transaction.impl.InternalTransactionalEditingDomain;
import org.eclipse.emf.workspace.EMFCommandOperation;
import org.eclipse.emf.workspace.impl.WorkspaceCommandStackImpl;

import com.humanfactor.emf.bindery.core.EDocumentCommandStack;
import com.humanfactor.emf.bindery.core.EDocumentStackOperation;
import com.humanfactor.emf.bindery.core.EDocumentStackSupport;

/**
 * EMF Workspace's command stack, which puts each command into the Eclipse
 * operation history, with Bindery's save tracking and execution listeners
 * (SPI-06), so a Bindery document can use it.
 * <p>
 * A document's commands share one undo context, {@link #getDefaultUndoContext()}:
 * Undo in any view of the document takes back its last change, and the
 * workbench's own Undo and Redo, or any other client of the history, see the
 * same operations. Commands are never also given a context per resource.
 * <p>
 * As on {@link DocumentCommandStack}, each execute, undo and redo runs in its
 * transaction, with Bindery's {@link EDocumentStackOperation} and the
 * execution listeners around the command inside it; this holds also when the
 * history undoes an operation without the stack. The operation keeps the
 * command's label, so Undo and Redo name the change as without the history.
 * The history keeps every operation of the document, as the stack without it
 * does.
 */
public class DocumentWorkspaceCommandStack extends WorkspaceCommandStackImpl implements EDocumentCommandStack {

	private final EDocumentStackSupport support;
	private final IOperationHistoryListener historyListener;
	private boolean inStack;

	/** A stack in {@code history} whose commands run inside {@code operation}. */
	public DocumentWorkspaceCommandStack(IOperationHistory history, EDocumentStackOperation operation) {
		super(history);
		setResourceUndoContextPolicy((op, notifications) -> new HashSet<>());
		history.setLimit(getDefaultUndoContext(), Integer.MAX_VALUE);
		support = new EDocumentStackSupport(this, super::isSaveNeeded, operation, this::handleError);
		addCommandStackListener(event -> support.saveNeededMayHaveChanged());
		historyListener = this::historyNotification;
	}

	@Override
	public void setEditingDomain(InternalTransactionalEditingDomain domain) {
		getOperationHistory().removeOperationHistoryListener(historyListener);
		super.setEditingDomain(domain);
		if (domain != null) {
			getOperationHistory().addOperationHistoryListener(historyListener);
		}
	}

	/**
	 * Tells the stack's listeners of a change to this document's history that the
	 * stack didn't make: an undo or redo through the workbench, or an operation
	 * of another kind, such as a diagram's, given the document's context.
	 */
	private void historyNotification(OperationHistoryEvent event) {
		if (inStack || !event.getOperation().hasContext(getDefaultUndoContext())) {
			return;
		}
		switch (event.getEventType()) {
			case OperationHistoryEvent.DONE, OperationHistoryEvent.UNDONE, OperationHistoryEvent.REDONE,
					OperationHistoryEvent.OPERATION_REMOVED ->
				notifyListeners();
			default -> {
				// Nothing that changes what Undo and Redo do.
			}
		}
	}

	@Override
	protected void doExecute(Command command, Map<?, ?> options) throws InterruptedException, RollbackException {
		inStack = true;
		try {
			executeOperation(command, options);
		} finally {
			inStack = false;
		}
	}

	/** {@link WorkspaceCommandStackImpl#doExecute} with Vernacular's operation. */
	private void executeOperation(Command command, Map<?, ?> options) throws RollbackException {
		DocumentOperation operation = new DocumentOperation(command, options);
		operation.addContext(getDefaultUndoContext());
		try {
			IStatus status = getOperationHistory().execute(operation, new NullProgressMonitor(), null);
			if (status.getSeverity() >= IStatus.ERROR) {
				throw new RollbackException(status);
			}
			notifyListeners();
		} catch (ExecutionException e) {
			command.dispose();
			if (e.getCause() instanceof RollbackException rollback) {
				throw rollback;
			} else if (e.getCause() instanceof RuntimeException runtime) {
				throw runtime;
			}
			handleError(e);
		}
	}

	@Override
	public void undo() {
		inStack = true;
		try {
			super.undo();
		} finally {
			inStack = false;
		}
	}

	@Override
	public void redo() {
		inStack = true;
		try {
			super.redo();
		} finally {
			inStack = false;
		}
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
		inStack = true;
		try {
			super.flush();
		} finally {
			inStack = false;
		}
		notifyListeners();
	}

	@Override
	public void dispose() {
		getOperationHistory().removeOperationHistoryListener(historyListener);
		super.dispose();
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

	/** A command's operation that runs it inside Bindery's operation and keeps its label. */
	private final class DocumentOperation extends EMFCommandOperation {

		DocumentOperation(Command command, Map<?, ?> options) {
			super(DocumentWorkspaceCommandStack.this.getDomain(), command, options);
		}

		@Override
		protected void improveLabel(Command command) {
			// Keep the command's own label, such as an undo label the application gave it.
		}

		@Override
		protected IStatus doExecute(IProgressMonitor monitor, IAdaptable info) throws ExecutionException {
			return run(Execution.EXECUTE, () -> super.doExecute(monitor, info));
		}

		@Override
		protected IStatus doUndo(IProgressMonitor monitor, IAdaptable info) throws ExecutionException {
			return run(Execution.UNDO, () -> super.doUndo(monitor, info));
		}

		@Override
		protected IStatus doRedo(IProgressMonitor monitor, IAdaptable info) throws ExecutionException {
			return run(Execution.REDO, () -> super.doRedo(monitor, info));
		}

		private IStatus run(Execution execution, Step step) throws ExecutionException {
			IStatus[] status = new IStatus[1];
			ExecutionException[] failure = new ExecutionException[1];
			support.run(execution, getCommand(), () -> {
				try {
					status[0] = step.run();
				} catch (ExecutionException e) {
					// The execution listeners hear of it before the end (Bindery's SPI-06).
					support.commandFailed(e);
					failure[0] = e;
				} catch (RuntimeException e) {
					support.commandFailed(e);
					throw e;
				}
			});
			if (failure[0] != null) {
				throw failure[0];
			}
			return status[0];
		}
	}

	private interface Step {
		IStatus run() throws ExecutionException;
	}
}

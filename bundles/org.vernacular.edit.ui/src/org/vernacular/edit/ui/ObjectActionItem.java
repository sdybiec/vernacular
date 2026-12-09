/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.vernacular.edit.ui;

import java.util.List;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.jface.action.Action;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;
import org.vernacular.edit.access.ModelAccess;
import org.vernacular.edit.action.ObjectAction;

/**
 * An {@link ObjectAction} as a menu item for one selection: enabled when the
 * action can run, with the reason it can't as its tooltip, and running it as
 * one undoable command. An operation's action with parameters first asks for
 * its arguments.
 */
public class ObjectActionItem extends Action {

	private final ObjectAction action;
	private final List<EObject> selection;
	private final EditingDomain domain;

	public ObjectActionItem(ObjectAction action, List<EObject> selection, EditingDomain domain) {
		super(action.getLabel());
		this.action = action;
		this.selection = List.copyOf(selection);
		this.domain = domain;
		setId(action.getId());
		String reason = action.whyDisabled(this.selection);
		setEnabled(reason == null && !readOnly());
		if (reason != null) {
			setToolTipText(reason);
		}
	}

	private boolean readOnly() {
		return selection.stream()
				.anyMatch(object -> object.eResource() != null && domain.isReadOnly(object.eResource()));
	}

	public ObjectAction getObjectAction() {
		return action;
	}

	@Override
	public void run() {
		if (!isEnabled()) {
			return;
		}
		if (action.needsArguments()) {
			List<Object> arguments = askForArguments(selection.get(0));
			if (arguments != null) {
				ModelAccess.of(domain).execute(action.createCommand(domain, selection, arguments));
			}
		} else {
			ModelAccess.of(domain).execute(action.createCommand(domain, selection));
		}
	}

	/**
	 * Asks for the arguments of an operation's action, by default with an
	 * {@link OperationArgumentsDialog}: their values, or {@code null} to
	 * cancel.
	 */
	protected List<Object> askForArguments(EObject target) {
		Display display = Display.getCurrent();
		Shell shell = display == null ? null : display.getActiveShell();
		return OperationArgumentsDialog.ask(shell, action, target, domain);
	}
}

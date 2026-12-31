/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit.ui;

import java.util.Collection;
import java.util.List;
import java.util.function.Consumer;

import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.edit.domain.AdapterFactoryEditingDomain;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.emf.edit.provider.AdapterFactoryItemDelegator;
import org.eclipse.jface.action.Action;
import org.eclipse.osgi.util.NLS;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;
import com.humanfactor.emf.vernacular.edit.VernacularCommands;
import com.humanfactor.emf.vernacular.edit.access.ModelAccess;
import com.humanfactor.emf.vernacular.edit.action.ObjectAction;
import com.humanfactor.emf.vernacular.edit.ui.messages.Messages;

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
	private Consumer<Collection<?>> selector;

	public ObjectActionItem(ObjectAction action, List<EObject> selection, EditingDomain domain) {
		super(action.getLabel());
		this.action = action;
		this.selection = List.copyOf(selection);
		this.domain = domain;
		setId(action.getId());
		String reason = action.whyDisabled(this.selection);
		if (reason == null && action.changesModel()) {
			reason = refusal();
		}
		setEnabled(reason == null && (!action.changesModel() || !readOnly()));
		if (reason != null) {
			setToolTipText(reason);
		}
		MenuImages.set(this, action.getImage());
	}

	/** Why a selected object can't be changed, by the domain's edit guards, such as another user's lock. */
	private String refusal() {
		VernacularCommands commands = VernacularCommands.of(domain);
		if (commands == null) {
			return null;
		}
		for (EObject object : selection) {
			String refusal = commands.refusal(object);
			if (refusal != null) {
				String label = domain instanceof AdapterFactoryEditingDomain adapterDomain
						? new AdapterFactoryItemDelegator(adapterDomain.getAdapterFactory()).getText(object)
						: String.valueOf(object);
				return NLS.bind(Messages.ObjectActionItem_refused, label, refusal);
			}
		}
		return null;
	}

	private boolean readOnly() {
		return selection.stream()
				.anyMatch(object -> object.eResource() != null && domain.isReadOnly(object.eResource()));
	}

	public ObjectAction getObjectAction() {
		return action;
	}

	/** Sets what selects the objects that the command affected, for an action that asks for it. */
	void setSelector(Consumer<Collection<?>> selector) {
		this.selector = selector;
	}

	@Override
	public void run() {
		if (!isEnabled()) {
			return;
		}
		if (!action.changesModel()) {
			action.perform(domain, selection);
		} else if (action.needsArguments()) {
			List<Object> arguments = askForArguments(selection.get(0));
			if (arguments != null) {
				execute(action.createCommand(domain, selection, arguments));
			}
		} else {
			execute(action.createCommand(domain, selection));
		}
	}

	private void execute(Command command) {
		ModelAccess.of(domain).execute(command);
		if (selector != null && action.selectsAffected()) {
			selector.accept(command.getAffectedObjects());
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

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

import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.edit.domain.AdapterFactoryEditingDomain;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.emf.edit.provider.AdapterFactoryItemDelegator;
import org.eclipse.emf.edit.ui.action.DeleteAction;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;
import com.humanfactor.emf.vernacular.edit.VernacularCommands;
import com.humanfactor.emf.vernacular.edit.access.ModelAccess;
import com.humanfactor.emf.vernacular.edit.delete.DeletionPlan;
import com.humanfactor.emf.vernacular.edit.delete.DeletionRules;
import com.humanfactor.emf.vernacular.edit.delete.SafeDeleteCommand;

/**
 * EMF's Delete action, made safe: it deletes with a {@link SafeDeleteCommand},
 * asks first when the deletion changes more than the selection, and explains
 * a refusal instead of being disabled without a reason.
 * <p>
 * The rules are the domain's {@link VernacularCommands}', or else read from the
 * model's annotations. In an EMF-generated action bar contributor:
 *
 * <pre>
 * protected DeleteAction createDeleteAction() {
 *     return new SafeDeleteAction();
 * }
 * </pre>
 */
public class SafeDeleteAction extends DeleteAction {

	/** When to ask before deleting. */
	public enum Confirmation {
		/** Always. */
		ALWAYS,
		/** When the deletion changes objects other than the selection and its contents. */
		WHEN_OTHERS_CHANGE,
		/** Never. */
		NEVER
	}

	private Confirmation confirmation = Confirmation.WHEN_OTHERS_CHANGE;
	private List<?> selection = List.of();
	private DeletionRules fallbackRules;

	public SafeDeleteAction() {
		super(true);
	}

	public SafeDeleteAction(EditingDomain domain) {
		super(domain, true);
	}

	public void setConfirmation(Confirmation confirmation) {
		this.confirmation = confirmation;
	}

	public Confirmation getConfirmation() {
		return confirmation;
	}

	@Override
	public Command createCommand(Collection<?> selection) {
		return new SafeDeleteCommand(domain, selection, rules());
	}

	private DeletionRules rules() {
		VernacularCommands commands = VernacularCommands.of(domain);
		if (commands != null) {
			return commands.getDeletionRules();
		}
		if (fallbackRules == null) {
			fallbackRules = DeletionRules.fromAnnotations();
		}
		return fallbackRules;
	}

	/**
	 * Enabled for any model objects, so a refused deletion can say why. The
	 * plan, which searches the model for references, is only made when the
	 * action runs, not on every selection change.
	 */
	@Override
	public boolean updateSelection(IStructuredSelection selection) {
		this.selection = List.copyOf(selection.toList());
		command = createCommand(this.selection);
		return !DeletionPlan.expand(this.selection).isEmpty();
	}

	@Override
	public void run() {
		// A fresh command: the last one may have run, or the model changed since.
		command = createCommand(selection);
		SafeDeleteCommand safe = (SafeDeleteCommand) command;
		DeletionPlan plan = safe.getPlan();
		if (!plan.isAllowed()) {
			ask(plan);
			return;
		}
		boolean othersChange = !plan.getCascades().isEmpty() || !plan.getClearedReferences().isEmpty();
		boolean ask = confirmation == Confirmation.ALWAYS
				|| confirmation == Confirmation.WHEN_OTHERS_CHANGE && othersChange;
		if (!ask || ask(plan)) {
			ModelAccess.of(domain).execute(command);
		}
	}

	/**
	 * Shows the plan, and returns whether the user chose to delete. Override to
	 * show it another way.
	 */
	protected boolean ask(DeletionPlan plan) {
		Display display = Display.getCurrent();
		Shell shell = display == null ? null : display.getActiveShell();
		return new DeletionDialog(shell, plan, this::label).open() == DeletionDialog.DELETE && plan.isAllowed();
	}

	/** Returns an object's label, as the editor shows it. */
	protected String label(Object object) {
		if (domain instanceof AdapterFactoryEditingDomain adapterDomain) {
			return new AdapterFactoryItemDelegator(adapterDomain.getAdapterFactory()).getText(object);
		}
		return String.valueOf(object);
	}
}

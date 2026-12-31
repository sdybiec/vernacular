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

import java.util.List;
import java.util.function.Function;

import org.eclipse.jface.dialogs.IDialogConstants;
import org.eclipse.jface.dialogs.MessageDialog;
import org.eclipse.jface.layout.GridDataFactory;
import org.eclipse.osgi.util.NLS;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Shell;
import com.humanfactor.emf.vernacular.edit.delete.DeletionPlan;
import com.humanfactor.emf.vernacular.edit.ui.messages.Messages;

/**
 * Shows a {@link DeletionPlan} to the user. When the plan is allowed, it asks
 * whether to delete and lists everything the deletion does; when it is not,
 * it explains why, and only offers OK.
 */
public class DeletionDialog extends MessageDialog {

	/** The index of the Delete button, as {@link #open()} returns it. */
	public static final int DELETE = 0;

	private final List<String> effects;
	private org.eclipse.swt.widgets.List effectList;

	/**
	 * @param labels the objects' labels, as the user sees them
	 */
	public DeletionDialog(Shell parentShell, DeletionPlan plan, Function<Object, String> labels) {
		super(parentShell, plan.isAllowed() ? Messages.DeletionDialog_delete2 : Messages.DeletionDialog_cannotDelete,
				null, message(plan, labels),
				plan.isAllowed() ? QUESTION : ERROR, 0,
				plan.isAllowed() ? new String[] { Messages.DeletionDialog_delete3, IDialogConstants.CANCEL_LABEL }
						: new String[] { IDialogConstants.OK_LABEL });
		this.effects = plan.describe(labels);
		setShellStyle(getShellStyle() | SWT.RESIZE);
	}

	private static String message(DeletionPlan plan, Function<Object, String> labels) {
		int selected = plan.getSelected().size();
		String what = selected == 1 ? labels.apply(plan.getSelected().get(0)) : NLS.bind(Messages.DeletionDialog_objects,
				selected);
		if (!plan.isAllowed()) {
			return plan.getVetoes().isEmpty() ? NLS.bind(Messages.DeletionDialog_notNow, what) : NLS.bind(selected == 1
					? Messages.DeletionDialog_referredTo : Messages.DeletionDialog_severalReferredTo, what);
		}
		int others = plan.getCascades().size() + plan.getClearedReferences().size();
		return others == 0 ? NLS.bind(Messages.DeletionDialog_delete, what)
				: NLS.bind(Messages.DeletionDialog_changesOthers, what);
	}

	@Override
	protected Control createCustomArea(Composite parent) {
		effectList = new org.eclipse.swt.widgets.List(parent, SWT.BORDER | SWT.V_SCROLL | SWT.H_SCROLL);
		ControlNames.set(effectList, Messages.DeletionDialog_details);
		effectList.setItems(effects.toArray(String[]::new));
		GridDataFactory.fillDefaults().grab(true, true).hint(SWT.DEFAULT, Math.min(effects.size(), 10) * 20 + 10)
				.applyTo(effectList);
		return effectList;
	}

	/** The plan's effects, as listed in the dialog. */
	public List<String> getEffects() {
		return effects;
	}

	/** The message above the list of effects. */
	public String getMessage() {
		return message;
	}

	/** The list that shows the effects, once the dialog is open; for tests. */
	org.eclipse.swt.widgets.List getEffectList() {
		return effectList;
	}
}

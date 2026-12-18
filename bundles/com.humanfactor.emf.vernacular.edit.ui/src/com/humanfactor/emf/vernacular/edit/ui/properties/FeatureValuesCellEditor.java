/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit.ui.properties;

import java.util.function.Function;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.edit.provider.IItemPropertyDescriptor;
import org.eclipse.emf.common.ui.celleditor.ExtendedDialogCellEditor;
import org.eclipse.jface.viewers.ILabelProvider;
import org.eclipse.jface.window.Window;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Shell;

/**
 * A cell showing a multi-valued property's values, whose button opens a
 * {@link FeatureValuesDialog} to change them. Its value is the list of values.
 */
public class FeatureValuesCellEditor extends ExtendedDialogCellEditor {

	private final Function<Shell, FeatureValuesDialog> dialogs;
	private FeatureValuesDialog dialog;

	/** A cell for an object's property, as {@link FeatureValuesDialog#forProperty} edits it. */
	public FeatureValuesCellEditor(Composite parent, EObject object, IItemPropertyDescriptor descriptor) {
		this(parent, FeatureValuesDialog.labelProvider(descriptor.getLabelProvider(object)),
				shell -> FeatureValuesDialog.forProperty(shell, object, descriptor));
	}

	/**
	 * @param labels  shows the values in the cell
	 * @param dialogs makes the dialog that edits them
	 */
	public FeatureValuesCellEditor(Composite parent, ILabelProvider labels, Function<Shell, FeatureValuesDialog> dialogs) {
		super(parent, labels);
		this.dialogs = dialogs;
	}

	@Override
	protected Object openDialogBox(Control cellEditorWindow) {
		dialog = dialogs.apply(cellEditorWindow.getShell());
		try {
			return dialog.open() == Window.OK ? dialog.getResult() : null;
		} finally {
			dialog = null;
		}
	}

	/** The dialog while it is open, or {@code null}: for tests. */
	public FeatureValuesDialog getDialog() {
		return dialog;
	}
}

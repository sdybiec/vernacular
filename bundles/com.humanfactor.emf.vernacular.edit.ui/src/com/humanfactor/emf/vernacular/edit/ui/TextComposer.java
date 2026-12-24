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

import org.eclipse.swt.widgets.Shell;

import com.humanfactor.emf.vernacular.edit.value.EditedValue;

/**
 * Edits a text in a dialog of its own, which a form opens with a button beside
 * the text's field. The text can also be typed in the field.
 * <p>
 * Register one with {@link com.humanfactor.emf.vernacular.edit.value.ValueEditors} as
 * {@link com.humanfactor.emf.vernacular.edit.value.ValueEditor#custom(Object)}. The
 * property sheet and tables edit the value as text.
 */
@FunctionalInterface
public interface TextComposer {

	/**
	 * Opens the dialog.
	 *
	 * @param edited the value that the text is of
	 * @param text   the text now in the field, which need not be valid
	 * @return the text the user made, or {@code null} if they cancelled
	 */
	String compose(Shell shell, EditedValue edited, String text);
}

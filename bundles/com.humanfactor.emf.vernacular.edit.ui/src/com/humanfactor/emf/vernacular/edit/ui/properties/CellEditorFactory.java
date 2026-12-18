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

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.edit.provider.IItemPropertyDescriptor;
import org.eclipse.jface.viewers.CellEditor;
import org.eclipse.swt.widgets.Composite;

/**
 * Makes the cell editor for one property of one object, in the property sheet
 * or a table cell.
 * <p>
 * Register one with {@link com.humanfactor.emf.vernacular.edit.value.ValueEditors} as
 * {@link com.humanfactor.emf.vernacular.edit.value.ValueEditor#custom(Object)}. An item
 * property descriptor can also implement this interface itself, and is then
 * asked first.
 */
@FunctionalInterface
public interface CellEditorFactory {

	/**
	 * Returns a new cell editor, or {@code null} for the editor EMF would use.
	 *
	 * @param parent     the control the editor goes in
	 * @param object     the object whose property is edited
	 * @param descriptor the property's item descriptor
	 */
	CellEditor createEditor(Composite parent, EObject object, IItemPropertyDescriptor descriptor);
}

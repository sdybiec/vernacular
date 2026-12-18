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

import java.util.Collection;
import java.util.List;

import org.eclipse.jface.viewers.CellEditor;
import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.CCombo;
import org.eclipse.swt.events.FocusAdapter;
import org.eclipse.swt.events.FocusEvent;
import org.eclipse.swt.events.SelectionAdapter;
import org.eclipse.swt.events.SelectionEvent;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;

/**
 * Edits a string in a text field with a drop down of suggestions. Unlike
 * JFace's combo box editor, its value is the text, so the user can type a
 * value that is not suggested.
 */
public class SuggestionCellEditor extends CellEditor {

	private final List<String> suggestions;
	private CCombo combo;

	public SuggestionCellEditor(Composite parent, Collection<String> suggestions) {
		super();
		this.suggestions = List.copyOf(suggestions);
		create(parent);
	}

	/** Returns the values offered in the drop down. */
	public List<String> getSuggestions() {
		return suggestions;
	}

	@Override
	protected Control createControl(Composite parent) {
		combo = new CCombo(parent, SWT.NONE);
		combo.setFont(parent.getFont());
		for (String suggestion : suggestions) {
			combo.add(suggestion);
		}
		combo.setVisibleItemCount(Math.min(10, Math.max(1, suggestions.size())));
		combo.addModifyListener(event -> markDirty());
		combo.addSelectionListener(new SelectionAdapter() {
			@Override
			public void widgetDefaultSelected(SelectionEvent event) {
				apply();
			}
		});
		combo.addTraverseListener(event -> {
			if (event.detail == SWT.TRAVERSE_ESCAPE) {
				event.doit = false;
				fireCancelEditor();
			} else if (event.detail == SWT.TRAVERSE_RETURN) {
				event.doit = false;
				apply();
			}
		});
		combo.addFocusListener(new FocusAdapter() {
			@Override
			public void focusLost(FocusEvent event) {
				if (isActivated()) {
					apply();
				}
			}
		});
		return combo;
	}

	private void apply() {
		fireApplyEditorValue();
		deactivate();
	}

	@Override
	protected Object doGetValue() {
		return combo.getText();
	}

	@Override
	protected void doSetFocus() {
		combo.setFocus();
	}

	@Override
	protected void doSetValue(Object value) {
		combo.setText(value == null ? "" : value.toString());
	}

	@Override
	protected boolean dependsOnExternalFocusListener() {
		return false;
	}
}

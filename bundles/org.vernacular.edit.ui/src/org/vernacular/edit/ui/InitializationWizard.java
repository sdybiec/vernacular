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

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.eclipse.jface.layout.GridDataFactory;
import org.eclipse.jface.layout.GridLayoutFactory;
import org.eclipse.jface.wizard.Wizard;
import org.eclipse.jface.wizard.WizardPage;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Label;
import org.vernacular.edit.init.InitializationForm;
import org.vernacular.edit.init.InitializationForm.Field;
import org.vernacular.edit.init.InitializationForm.FormPage;
import org.vernacular.edit.ui.ValueFields.ValueField;
import org.vernacular.edit.value.EditedValue;

/**
 * A wizard that fills in a new object's fields, one page per
 * {@link FormPage}, each field edited as its {@link org.vernacular.edit.value.ValueEditors
 * value editor} says, with its problem shown beside it. Finish is enabled
 * once every required field has a valid value; Cancel puts back the values
 * the object had.
 */
public class InitializationWizard extends Wizard {

	private final InitializationForm form;

	public InitializationWizard(InitializationForm form, String windowTitle) {
		this.form = form;
		setWindowTitle(windowTitle);
	}

	public InitializationForm getForm() {
		return form;
	}

	@Override
	public void addPages() {
		for (FormPage page : form.getPages()) {
			addPage(new FieldsPage(page));
		}
	}

	@Override
	public boolean performFinish() {
		return form.isComplete();
	}

	@Override
	public boolean performCancel() {
		form.revert();
		return true;
	}

	/** A page of fields. */
	final class FieldsPage extends WizardPage {

		private final FormPage page;
		private final Map<Field, ValueField> fields = new LinkedHashMap<>();
		private boolean edited;

		FieldsPage(FormPage page) {
			super(page.title());
			this.page = page;
			setTitle(page.title());
		}

		@Override
		public void createControl(Composite parent) {
			Composite composite = new Composite(parent, SWT.NONE);
			GridLayoutFactory.swtDefaults().numColumns(2).spacing(12, 5).applyTo(composite);
			for (Field field : page.fields()) {
				Label label = new Label(composite, SWT.NONE);
				label.setText(field.getLabel() + (field.isRequired() ? " *" : "") + ":");
				ValueField valueField = ValueFields.create(composite, binding(field), form::getText, () -> {
					edited = true;
					update();
				});
				GridDataFactory.fillDefaults().grab(true, false).applyTo(valueField.getLayoutControl());
				valueField.setEnabled(field.isEditable());
				String description = field.getDescription();
				if (description != null) {
					label.setToolTipText(description);
					valueField.getControl().setToolTipText(description);
				}
				fields.put(field, valueField);
			}
			setControl(composite);
			update();
		}

		private void update() {
			String problem = form.getProblem(page);
			// A conversion problem is an error at once; a missing value is only a
			// hint until the user has edited something, and the initializer's
			// problems are errors from then on.
			boolean error = page.fields().stream().anyMatch(f -> f.getError() != null)
					|| edited && problem != null && !form.check().isEmpty()
							&& page.fields().stream().noneMatch(f -> f.isMissing() && f.isEditable());
			setErrorMessage(error ? problem : null);
			setMessage(!error && problem != null && edited ? problem : null, INFORMATION);
			setPageComplete(problem == null);
			fields.forEach((field, valueField) -> valueField.showProblem(problemBeside(field)));
		}

		private String problemBeside(Field field) {
			if (field.getError() != null) {
				return field.getError();
			}
			if (!edited) {
				return null;
			}
			if (field.isMissing() && field.isEditable()) {
				return field.getLabel() + " is required.";
			}
			return form.getCheckProblem(field);
		}

		/** The field for a feature; for tests. */
		ValueField getValueField(Field field) {
			return fields.get(field);
		}

		/** The control that edits a field; for tests. */
		Control getControl(Field field) {
			ValueField valueField = fields.get(field);
			return valueField == null ? null : valueField.getControl();
		}
	}

	static ValueFields.Binding binding(Field field) {
		return new ValueFields.Binding() {
			@Override
			public EditedValue getEditing() {
				return field.getEditing();
			}

			@Override
			public Object getValue() {
				return field.getValue();
			}

			@Override
			public void setValue(Object value) {
				field.setValue(value);
			}

			@Override
			public String getText() {
				return field.getText();
			}

			@Override
			public String setText(String text) {
				return field.setText(text);
			}

			@Override
			public List<Object> getChoices() {
				return field.getChoices();
			}
		};
	}
}

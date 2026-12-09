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
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Combo;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Text;
import org.vernacular.edit.init.InitializationForm;
import org.vernacular.edit.init.InitializationForm.Field;
import org.vernacular.edit.init.InitializationForm.FormPage;

/**
 * A wizard that fills in a new object's fields, one page per
 * {@link FormPage}: text boxes, check boxes and drop-downs. Finish is enabled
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
		private final Map<Field, Control> controls = new LinkedHashMap<>();

		FieldsPage(FormPage page) {
			super(page.title());
			this.page = page;
			setTitle(page.title());
		}

		@Override
		public void createControl(Composite parent) {
			Composite composite = new Composite(parent, SWT.NONE);
			GridLayoutFactory.swtDefaults().numColumns(2).applyTo(composite);
			for (Field field : page.fields()) {
				Label label = new Label(composite, SWT.NONE);
				label.setText(field.getLabel() + (field.isRequired() ? " *" : "") + ":");
				Control control = switch (field.getKind()) {
				case TEXT -> text(composite, field);
				case BOOLEAN -> checkBox(composite, field);
				case CHOICE -> choice(composite, field);
				};
				GridDataFactory.fillDefaults().grab(true, false).applyTo(control);
				control.setEnabled(field.isEditable());
				String description = field.getDescription();
				if (description != null) {
					label.setToolTipText(description);
					control.setToolTipText(description);
				}
				controls.put(field, control);
			}
			setControl(composite);
			update(false);
		}

		private Control text(Composite parent, Field field) {
			Text text = new Text(parent, SWT.BORDER);
			text.setText(field.getText());
			text.addModifyListener(e -> {
				field.setText(text.getText());
				update(true);
			});
			return text;
		}

		private Control checkBox(Composite parent, Field field) {
			Button button = new Button(parent, SWT.CHECK);
			button.setSelection(Boolean.TRUE.equals(field.getValue()));
			button.addListener(SWT.Selection, e -> {
				field.setValue(button.getSelection());
				update(true);
			});
			return button;
		}

		private Control choice(Composite parent, Field field) {
			Combo combo = new Combo(parent, SWT.READ_ONLY | SWT.DROP_DOWN);
			List<Object> choices = field.getChoices();
			combo.setItems(choices.stream().map(form::getText).toArray(String[]::new));
			int current = choices.indexOf(field.getValue());
			if (current >= 0) {
				combo.select(current);
			}
			combo.addListener(SWT.Selection, e -> {
				int index = combo.getSelectionIndex();
				field.setValue(index < 0 ? null : choices.get(index));
				update(true);
			});
			return combo;
		}

		private void update(boolean edited) {
			String problem = form.getProblem(page);
			boolean conversion = page.fields().stream().anyMatch(f -> f.getError() != null);
			// A missing value is only a hint until the user has edited something.
			setErrorMessage(conversion ? problem : null);
			setMessage(!conversion && problem != null && edited ? problem : null, INFORMATION);
			setPageComplete(problem == null);
		}

		/** The control for a field; for tests. */
		Control getControl(Field field) {
			return controls.get(field);
		}
	}
}

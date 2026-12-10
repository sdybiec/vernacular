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

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.eclipse.jface.layout.GridDataFactory;
import org.eclipse.jface.layout.GridLayoutFactory;
import org.eclipse.jface.wizard.IWizardPage;
import org.eclipse.jface.wizard.Wizard;
import org.eclipse.jface.wizard.WizardPage;
import org.eclipse.swt.SWT;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Group;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Text;
import org.vernacular.edit.init.InitializationForm;
import org.vernacular.edit.init.InitializationForm.Field;
import org.vernacular.edit.init.InitializationForm.FormPage;
import org.vernacular.edit.init.InitializationForm.FormSection;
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
	private final WizardReplacements replacements;
	private final Map<IWizardPage, FormPage> formPages = new HashMap<>();

	public InitializationWizard(InitializationForm form, String windowTitle) {
		this(form, windowTitle, null);
	}

	/**
	 * @param replacements pages replacing some of the form's pages; may be
	 *                     {@code null}
	 */
	public InitializationWizard(InitializationForm form, String windowTitle, WizardReplacements replacements) {
		this.form = form;
		this.replacements = replacements;
		setWindowTitle(windowTitle);
	}

	public InitializationForm getForm() {
		return form;
	}

	@Override
	public void addPages() {
		for (FormPage page : form.getPages()) {
			WizardReplacements.PageFactory factory = replacements == null ? null
					: replacements.getPage(form.getObject().eClass(), page.title());
			IWizardPage wizardPage = factory == null ? new FieldsPage(page) : factory.create(form, page);
			formPages.put(wizardPage, page);
			addPage(wizardPage);
		}
	}

	/** The next page shown for the object as it stands, skipping pages whose conditions don't hold. */
	@Override
	public IWizardPage getNextPage(IWizardPage page) {
		IWizardPage next = super.getNextPage(page);
		while (next != null && !shown(next)) {
			next = super.getNextPage(next);
		}
		return next;
	}

	@Override
	public IWizardPage getPreviousPage(IWizardPage page) {
		IWizardPage previous = super.getPreviousPage(page);
		while (previous != null && !shown(previous)) {
			previous = super.getPreviousPage(previous);
		}
		return previous;
	}

	@Override
	public IWizardPage getStartingPage() {
		for (IWizardPage page : getPages()) {
			if (shown(page)) {
				return page;
			}
		}
		return super.getStartingPage();
	}

	/**
	 * Whether the form is complete: every page shown for the object as it
	 * stands, including one whose condition has only now come to hold, and
	 * every replaced page shown says it is complete.
	 */
	@Override
	public boolean canFinish() {
		if (!form.isComplete()) {
			return false;
		}
		for (IWizardPage page : getPages()) {
			if (!(page instanceof FieldsPage) && shown(page) && !page.isPageComplete()) {
				return false;
			}
		}
		return true;
	}

	/** Whether a page is shown: its form page's condition, if any, holds of the object as it stands. */
	private boolean shown(IWizardPage page) {
		FormPage formPage = formPages.get(page);
		return formPage == null || form.isShown(formPage);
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
		private final Map<Field, Label> labels = new LinkedHashMap<>();
		private final Map<FormSection, Composite> sections = new LinkedHashMap<>();
		private Composite composite;
		private boolean edited;

		FieldsPage(FormPage page) {
			super(page.title());
			this.page = page;
			setTitle(page.title());
		}

		@Override
		public void createControl(Composite parent) {
			composite = new Composite(parent, SWT.NONE);
			GridLayoutFactory.swtDefaults().spacing(12, 8).applyTo(composite);
			for (FormSection section : page.sections()) {
				Composite body;
				if (section.title() != null) {
					Group group = new Group(composite, SWT.NONE);
					group.setText(section.title());
					GridLayoutFactory.swtDefaults().numColumns(2 * section.columns()).spacing(12, 5).applyTo(group);
					body = group;
				} else {
					body = new Composite(composite, SWT.NONE);
					GridLayoutFactory.fillDefaults().numColumns(2 * section.columns()).spacing(12, 5).applyTo(body);
				}
				GridDataFactory.fillDefaults().grab(true, false).applyTo(body);
				sections.put(section, body);
				for (Field field : section.fields()) {
					Label label = new Label(body, SWT.NONE);
					label.setText(field.getLabel() + (field.isRequired() ? " *" : "") + ":");
					GridDataFactory.swtDefaults().applyTo(label);
					ValueField valueField;
					if (field.getFeature() == null) {
						Text text = new Text(body, SWT.BORDER | SWT.READ_ONLY);
						text.setText(field.getText());
						valueField = new ValueField(text, text);
					} else {
						valueField = ValueFields.create(body, binding(field), form::getText, () -> {
							edited = true;
							update();
						});
					}
					GridDataFactory.fillDefaults().grab(true, false).applyTo(valueField.getLayoutControl());
					String description = field.getDescription();
					if (description != null) {
						label.setToolTipText(description);
						valueField.getControl().setToolTipText(description);
					}
					fields.put(field, valueField);
					labels.put(field, label);
				}
			}
			setControl(composite);
			update();
		}

		@Override
		public void setVisible(boolean visible) {
			if (visible) {
				update();
			}
			super.setVisible(visible);
		}

		private void update() {
			String problem = form.getProblem(page);
			// A conversion problem is an error at once; a missing value is only a
			// hint until the user has edited something, and the initializer's
			// problems are errors from then on.
			boolean error = page.fields().stream().anyMatch(f -> f.isShown() && f.getError() != null)
					|| edited && problem != null && !form.check().isEmpty()
							&& page.fields().stream().noneMatch(f -> f.isShown() && f.isMissing() && f.isEditable());
			setErrorMessage(error ? problem : null);
			setMessage(!error && problem != null && edited ? problem : null, INFORMATION);
			setPageComplete(problem == null);
			fields.forEach((field, valueField) -> valueField.showProblem(problemBeside(field)));
			arrange();
		}

		/** Shows the sections and fields whose conditions hold, and enables those that can be changed. */
		private void arrange() {
			boolean moved = false;
			for (Map.Entry<FormSection, Composite> section : sections.entrySet()) {
				moved |= show(section.getValue(), form.isShown(section.getKey()));
			}
			for (Map.Entry<Field, ValueField> entry : fields.entrySet()) {
				Field field = entry.getKey();
				ValueField valueField = entry.getValue();
				boolean shown = field.isShown();
				moved |= show(labels.get(field), shown);
				moved |= show(valueField.getLayoutControl(), shown);
				valueField.setEnabled(field.isEditable());
				if (field.getFeature() == null && valueField.getControl() instanceof Text text
						&& !text.getText().equals(field.getText())) {
					text.setText(field.getText());
				}
			}
			if (moved && composite != null) {
				composite.layout(true, true);
			}
			if (getContainer() != null && getContainer().getCurrentPage() == this) {
				getContainer().updateButtons();
			}
		}

		/** Shows or hides a control in its grid; returns whether that changed. */
		private boolean show(Control control, boolean shown) {
			if (!(control.getLayoutData() instanceof GridData data) || data.exclude == !shown) {
				return false;
			}
			data.exclude = !shown;
			control.setVisible(shown);
			return true;
		}

		private String problemBeside(Field field) {
			if (field.getError() != null) {
				return field.getError();
			}
			if (!edited) {
				return null;
			}
			if (field.isShown() && field.isMissing() && field.isEditable()) {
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

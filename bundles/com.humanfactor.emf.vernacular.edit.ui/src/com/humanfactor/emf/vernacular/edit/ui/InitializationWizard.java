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

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.jface.wizard.IWizardPage;
import org.eclipse.jface.wizard.Wizard;
import org.eclipse.jface.wizard.WizardPage;
import org.eclipse.osgi.util.NLS;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import com.humanfactor.emf.vernacular.edit.init.InitializationForm;
import com.humanfactor.emf.vernacular.edit.init.InitializationForm.Field;
import com.humanfactor.emf.vernacular.edit.init.InitializationForm.FormPage;
import com.humanfactor.emf.vernacular.edit.init.KeyProblem;
import com.humanfactor.emf.vernacular.edit.ui.ValueFields.ValueField;
import com.humanfactor.emf.vernacular.edit.ui.messages.Messages;
import com.humanfactor.emf.vernacular.edit.value.EditedValue;

/**
 * A wizard that fills in a new object's fields, one page per
 * {@link FormPage}, each field edited as its {@link com.humanfactor.emf.vernacular.edit.value.ValueEditors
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
		private FormPageControl control;
		private boolean edited;

		FieldsPage(FormPage page) {
			super(page.title());
			this.page = page;
			setTitle(page.title());
		}

		@Override
		public void createControl(Composite parent) {
			control = new FormPageControl(parent, page,
					(body, field) -> ValueFields.create(body, binding(field), form::getText, () -> {
						edited = true;
						update();
					}));
			setControl(control.getControl());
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
			KeyProblem key = edited ? form.getKeyProblem(page) : null;
			boolean error = page.fields().stream().anyMatch(f -> f.isShown() && f.getError() != null)
					|| edited && problem != null && !form.check().isEmpty()
							&& page.fields().stream().noneMatch(f -> f.isShown() && f.isMissing() && f.isEditable())
					|| key != null && key.isRejected() && key.message().equals(problem);
			setErrorMessage(error ? problem : null);
			if (problem == null && key != null) {
				setMessage(key.message(), WARNING); // the object can be created, so only said
			} else {
				setMessage(!error && problem != null && edited ? problem : null, INFORMATION);
			}
			setPageComplete(problem == null);
			control.getValueFields().forEach((field, valueField) -> valueField.showProblem(problemBeside(field)));
			control.arrange(form::isShown);
			if (getContainer() != null && getContainer().getCurrentPage() == this) {
				getContainer().updateButtons();
			}
		}

		private String problemBeside(Field field) {
			if (field.getError() != null) {
				return field.getError();
			}
			if (!edited) {
				return null;
			}
			if (field.isShown() && field.isMissing() && field.isEditable()) {
				return NLS.bind(Messages.InitializationWizard_required, field.getLabel());
			}
			String check = form.getCheckProblem(field);
			KeyProblem key = check == null ? form.getKeyProblem(field) : null;
			return key == null ? check : key.message();
		}

		/** The field for a feature; for tests. */
		ValueField getValueField(Field field) {
			return control.getValueField(field);
		}

		/** The control that edits a field; for tests. */
		Control getControl(Field field) {
			ValueField valueField = control.getValueField(field);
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

			@Override
			public Map<EStructuralFeature, List<Object>> getListChoices() {
				return field.getListChoices();
			}

			@Override
			public EObject getOwner() {
				return field.isMany() ? field.getObject() : null;
			}

			@Override
			public EStructuralFeature getFeature() {
				return field.getFeature();
			}

			@Override
			public String getLabel() {
				return field.getLabel();
			}
		};
	}
}

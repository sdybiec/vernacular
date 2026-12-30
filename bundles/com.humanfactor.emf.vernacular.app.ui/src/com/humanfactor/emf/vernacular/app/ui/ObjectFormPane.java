/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.app.ui;

import org.eclipse.emf.common.command.CommandStack;
import org.eclipse.emf.common.command.CommandStackListener;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.edit.ui.provider.AdapterFactoryLabelProvider;
import org.eclipse.swt.SWT;
import org.eclipse.swt.layout.FillLayout;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.TabItem;
import com.humanfactor.emf.vernacular.edit.ui.FilesFollower;
import com.humanfactor.emf.vernacular.app.DocumentListener;
import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.edit.init.Initialization;
import com.humanfactor.emf.vernacular.edit.init.ObjectForm;
import com.humanfactor.emf.vernacular.edit.ui.ModelItemLabelProvider;
import com.humanfactor.emf.vernacular.edit.ui.ObjectFormControl;
import com.humanfactor.emf.vernacular.edit.value.ValueEditors;
import com.humanfactor.emf.vernacular.validation.edit.EditorValidation;
import com.humanfactor.emf.vernacular.validation.tracking.ValidationListener;
import com.humanfactor.emf.vernacular.validation.tracking.ValidationTracker;

/**
 * The form of one object of a document, laid out as its layout says, for a
 * view such as {@link FormView} or an editor to show. It follows changes made
 * elsewhere and the model's files, and clears when its object is deleted or
 * the document closes. Dispose of it with its part.
 */
public class ObjectFormPane {

	private final Composite area;
	private Label nothing;
	private ModelDocument document;
	private EObject input;
	private ObjectForm form;
	private ObjectFormControl control;
	private AdapterFactoryLabelProvider labels;
	private CommandStack stack;
	private ValidationTracker tracker;
	private boolean refreshPending;

	private final CommandStackListener commandStackListener = event -> {
		commandDone();
		scheduleRefresh();
	};

	private final ValidationListener validationListener = new ValidationListener() {
		@Override
		public void diagnosticChanged(EObject object, Diagnostic oldDiagnostic, Diagnostic newDiagnostic) {
			scheduleRefresh();
		}
	};

	private final DocumentListener documentListener = new DocumentListener() {
		@Override
		public void opened(ModelDocument opened) {
			listenTo(opened.getEditingDomain().getCommandStack());
			show(opened, null);
		}

		@Override
		public void closed(ModelDocument closed) {
			listenTo(closed.getEditingDomain().getCommandStack());
			show(closed, null);
		}

		@Override
		public void changedByOthers(ModelDocument changed) {
			// Shows another user's changes, or clears if they deleted the object shown.
			scheduleRefresh();
		}
	};

	public ObjectFormPane(Composite parent) {
		area = new Composite(parent, SWT.NONE);
		area.setLayout(new FillLayout());
		nothing = new Label(area, SWT.WRAP);
		nothing.setText(getNothingShown());
		FilesFollower.follow(area, () -> input == null ? null : input.eClass().getEPackage(), this::filesChanged);
	}

	/** The layouts forms are made from; by default from annotations and loaded Vernacular model files. */
	protected Initialization getInitialization() {
		return Initialization.fromAnnotations();
	}

	/** The value editors fields use; by default the shown document's. */
	protected ValueEditors getValueEditors() {
		return document == null ? ValueEditors.fromAnnotations() : document.getValueEditors();
	}

	/** What to say while there is no object to show. */
	protected String getNothingShown() {
		return ModelSelectionView.NOTHING_SELECTED;
	}

	/** Called when another object is shown, or the one shown may have changed. */
	protected void shownChanged() {
	}

	/** Called when the model commands run in changes: that of the document given, or none for {@code null}. */
	protected void modelChanged(ModelDocument changed) {
	}

	/** Called after each command, including Undo and Redo. */
	protected void commandDone() {
	}

	/** Shows an object of a document, or nothing for {@code null}. */
	public void show(ModelDocument newDocument, EObject object) {
		if (newDocument != document) {
			unhook();
			document = newDocument;
			hook();
		}
		EObject newInput = document == null || object == null || object.eResource() == null ? null : object;
		if (newInput == input && (input == null || form != null)) {
			return;
		}
		clearForm();
		input = newInput;
		if (input != null) {
			form = ObjectForm.of(input, document.getEditingDomain(), getInitialization(),
					document.getEditingDomain().getAdapterFactory());
			form.setValueEditors(getValueEditors());
			ModelDocument formDocument = document;
			form.setProblems((owner, feature) -> {
				Diagnostic problem = DocumentPropertySheetPage.problem(formDocument, owner, feature);
				return problem == null ? null : problem.getMessage();
			});
			if (nothing != null) {
				nothing.dispose();
				nothing = null;
			}
			control = new ObjectFormControl(area, form);
			area.layout(true, true);
		} else if (nothing == null) {
			nothing = new Label(area, SWT.WRAP);
			nothing.setText(getNothingShown());
			area.layout(true, true);
		}
		shownChanged();
	}

	/** Makes the form afresh, showing the same page of the same object. */
	private void filesChanged() {
		EObject shown = input;
		if (shown == null) {
			return;
		}
		String page = control == null || control.getTabFolder().getSelectionIndex() < 0 ? null
				: control.getTabFolder().getItem(control.getTabFolder().getSelectionIndex()).getText();
		clearForm();
		input = null;
		show(document, shown);
		if (control != null) {
			for (TabItem item : control.getTabFolder().getItems()) {
				if (item.getText().equals(page)) {
					control.getTabFolder().setSelection(item);
				}
			}
		}
	}

	private void clearForm() {
		if (control != null) {
			control.getControl().dispose();
			control = null;
		}
		if (form != null) {
			form.dispose();
			form = null;
		}
	}

	private void hook() {
		if (document == null) {
			return;
		}
		document.addListener(documentListener);
		listenTo(document.getEditingDomain().getCommandStack());
		labels = new ModelItemLabelProvider(document.getLabelAdapterFactory());
		EditorValidation validation = document.getValidation();
		if (validation != null) {
			tracker = validation.getTracker();
			tracker.addListener(validationListener);
		}
	}

	private void unhook() {
		if (document == null) {
			return;
		}
		clearForm();
		input = null;
		document.removeListener(documentListener);
		listenTo(null);
		if (tracker != null) {
			tracker.removeListener(validationListener);
			tracker = null;
		}
		labels.dispose();
		labels = null;
	}

	private void listenTo(CommandStack newStack) {
		if (stack != null) {
			stack.removeCommandStackListener(commandStackListener);
		}
		stack = newStack;
		if (stack != null) {
			stack.addCommandStackListener(commandStackListener);
		}
		modelChanged(newStack == null ? null : document);
	}

	private void scheduleRefresh() {
		if (refreshPending || area == null || area.isDisposed()) {
			return;
		}
		refreshPending = true;
		area.getDisplay().asyncExec(() -> {
			refreshPending = false;
			refresh();
		});
	}

	/** Shows the object as it stands, or clears the form if it left the model. */
	public void refresh() {
		if (area == null || area.isDisposed()) {
			return;
		}
		if (input != null && input.eResource() == null) {
			show(document, null);
			return;
		}
		if (control != null) {
			control.update();
			shownChanged();
		}
	}

	/** The object shown, or {@code null}. */
	public EObject getInput() {
		return input;
	}

	/** The label of the object shown, or what to say when there is none. */
	public String getDescription() {
		return input == null ? getNothingShown() : labels.getText(input);
	}

	/** The document of the object shown, or {@code null}. */
	public ModelDocument getDocument() {
		return document;
	}

	/** The form shown, or {@code null}. */
	public ObjectForm getForm() {
		return form;
	}

	/** The form's controls, or {@code null}. */
	public ObjectFormControl getFormControl() {
		return control;
	}

	/** The control holding the form. */
	public Composite getControl() {
		return area;
	}

	public void setFocus() {
		if (control != null) {
			control.getControl().setFocus();
		} else {
			area.setFocus();
		}
	}

	public void dispose() {
		unhook();
		document = null;
	}
}

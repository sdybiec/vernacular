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
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.emf.edit.domain.IEditingDomainProvider;
import org.eclipse.emf.edit.ui.provider.AdapterFactoryLabelProvider;
import org.eclipse.jface.action.Action;
import org.eclipse.jface.action.IAction;
import org.eclipse.jface.viewers.ISelection;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.swt.SWT;
import org.eclipse.swt.layout.FillLayout;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.TabItem;
import org.eclipse.ui.ISelectionListener;
import org.eclipse.ui.IWorkbenchPart;
import org.eclipse.ui.part.ViewPart;
import com.humanfactor.emf.vernacular.edit.ui.FilesFollower;
import com.humanfactor.emf.vernacular.app.DocumentListener;
import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.edit.init.Initialization;
import com.humanfactor.emf.vernacular.edit.init.ObjectForm;
import com.humanfactor.emf.vernacular.edit.ui.ObjectFormControl;
import com.humanfactor.emf.vernacular.edit.value.ValueEditors;
import com.humanfactor.emf.vernacular.validation.edit.EditorValidation;
import com.humanfactor.emf.vernacular.validation.tracking.ValidationListener;
import com.humanfactor.emf.vernacular.validation.tracking.ValidationTracker;

/**
 * Shows the object selected in the navigator, a table or another view laid out
 * as its layout says, beside the Properties view: its pages as tabs, with
 * sections and fields as in its wizard, or as its class's form layout says.
 * Each field changes the model when the user presses Enter or leaves it,
 * through one command, so Undo takes it back. Fields follow changes made
 * elsewhere, conditions are checked again after each change, and each field
 * shows its feature's validation problems.
 * <p>
 * Like the Contents and References views, it can be pinned to its object, and
 * it clears when its object is deleted or its document closes. Subclass it to
 * give the form the application's {@link #getInitialization() layouts} or
 * {@link #getValueEditors() value editors}.
 */
public class FormView extends ViewPart implements IEditingDomainProvider {

	public static final String ID = "com.humanfactor.emf.vernacular.app.ui.form";

	private Composite area;
	private Label nothing;
	private ModelDocument document;
	private EObject input;
	private ObjectForm form;
	private ObjectFormControl control;
	private Action pin;
	private AdapterFactoryLabelProvider labels;
	private CommandStack stack;
	private ValidationTracker tracker;
	private boolean refreshPending;
	private PartActions actions;

	private final ISelectionListener selectionListener = this::selectionChanged;

	private final CommandStackListener commandStackListener = event -> {
		actions.update();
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

	/** The layouts forms are made from; by default from annotations and loaded Vernacular model files. */
	protected Initialization getInitialization() {
		return Initialization.fromAnnotations();
	}

	/** The value editors fields use; by default the shown document's. */
	protected ValueEditors getValueEditors() {
		return document == null ? ValueEditors.fromAnnotations() : document.getValueEditors();
	}

	@Override
	public void createPartControl(Composite parent) {
		area = new Composite(parent, SWT.NONE);
		area.setLayout(new FillLayout());
		nothing = new Label(area, SWT.WRAP);
		nothing.setText(ModelSelectionView.NOTHING_SELECTED);
		setContentDescription(ModelSelectionView.NOTHING_SELECTED);

		actions = new PartActions(getViewSite().getActionBars(), area);
		PartActions.addFind(getViewSite().getActionBars(), getSite(), this::getDocument);

		pin = new Action("Pin to This Object", IAction.AS_CHECK_BOX) {
			@Override
			public void run() {
				if (!isChecked()) {
					followCurrentSelection();
				}
			}
		};
		getViewSite().getActionBars().getToolBarManager().add(pin);
		FilesFollower.follow(area, this::filesChanged);

		getSite().getPage().addPostSelectionListener(selectionListener);
		followCurrentSelection();
	}

	private void followCurrentSelection() {
		IWorkbenchPart active = getSite().getPage().getActivePart();
		if (active != null && active != this && active.getSite().getSelectionProvider() != null) {
			selectionChanged(active, active.getSite().getSelectionProvider().getSelection());
		}
	}

	private void selectionChanged(IWorkbenchPart part, ISelection selection) {
		if (part == this || isPinned() || area == null || area.isDisposed()) {
			return;
		}
		ModelDocument partDocument = part.getAdapter(ModelDocument.class);
		if (partDocument == null || !(selection instanceof IStructuredSelection structured)
				|| !(structured.getFirstElement() instanceof EObject object)) {
			// Group nodes, other kinds of selection and other parts keep the current object.
			return;
		}
		show(partDocument, object);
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
			nothing.setText(ModelSelectionView.NOTHING_SELECTED);
			area.layout(true, true);
		}
		updateDescription();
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
		labels = new AdapterFactoryLabelProvider(document.getLabelAdapterFactory());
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
		actions.setDocument(newStack == null ? null : document);
	}

	private void updateDescription() {
		setContentDescription(input == null ? ModelSelectionView.NOTHING_SELECTED : labels.getText(input));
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

	/** Shows the object as it stands, or clears the view if it left the model. */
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
			updateDescription();
		}
	}

	/** Returns the object shown, or {@code null}. */
	public EObject getInput() {
		return input;
	}

	/** Returns the document of the object shown, or {@code null}. */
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

	public boolean isPinned() {
		return pin != null && pin.isChecked();
	}

	/** Keeps showing the current object, or follows the selection again. */
	public void setPinned(boolean pinned) {
		pin.setChecked(pinned);
		pin.run();
	}

	@Override
	public EditingDomain getEditingDomain() {
		return document == null ? null : document.getEditingDomain();
	}

	@Override
	public <T> T getAdapter(Class<T> type) {
		if (type == ModelDocument.class && document != null) {
			return type.cast(document);
		}
		return super.getAdapter(type);
	}

	@Override
	public void setFocus() {
		if (control != null) {
			control.getControl().setFocus();
		} else {
			area.setFocus();
		}
	}

	@Override
	public void dispose() {
		getSite().getPage().removePostSelectionListener(selectionListener);
		if (actions != null) {
			actions.dispose();
		}
		unhook();
		document = null;
		super.dispose();
	}
}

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

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.emf.edit.domain.IEditingDomainProvider;
import org.eclipse.jface.action.Action;
import org.eclipse.jface.action.IAction;
import org.eclipse.jface.viewers.ISelection;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.ui.ISelectionListener;
import org.eclipse.ui.IWorkbenchPart;
import org.eclipse.ui.part.ViewPart;
import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.app.ui.messages.Messages;
import com.humanfactor.emf.vernacular.edit.init.Initialization;
import com.humanfactor.emf.vernacular.edit.init.ObjectForm;
import com.humanfactor.emf.vernacular.edit.ui.ObjectFormControl;
import com.humanfactor.emf.vernacular.edit.value.ValueEditors;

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

	private ObjectFormPane pane;
	private Action pin;
	private PartActions actions;

	private final ISelectionListener selectionListener = this::selectionChanged;

	/** The layouts forms are made from; by default from annotations and loaded Vernacular model files. */
	protected Initialization getInitialization() {
		return Initialization.fromAnnotations();
	}

	/** The value editors fields use; by default the shown document's. */
	protected ValueEditors getValueEditors() {
		return getDocument() == null ? ValueEditors.fromAnnotations() : getDocument().getValueEditors();
	}

	@Override
	public void createPartControl(Composite parent) {
		DocumentBars bars = new DocumentBars(parent, getSite().getPage());
		pane = new ObjectFormPane(bars.getBody()) {
			@Override
			protected Initialization getInitialization() {
				return FormView.this.getInitialization();
			}

			@Override
			protected ValueEditors getValueEditors() {
				return FormView.this.getValueEditors();
			}

			@Override
			protected void shownChanged() {
				setContentDescription(getDescription());
			}

			@Override
			protected void modelChanged(ModelDocument changed) {
				actions.setDocument(changed);
				bars.setDocument(changed);
			}

			@Override
			protected void commandDone() {
				actions.update();
			}
		};
		setContentDescription(pane.getDescription());
		actions = new PartActions(getViewSite().getActionBars(), pane.getControl());
		PartActions.addFind(getViewSite().getActionBars(), getSite(), this::getDocument);

		pin = new Action(Messages.FormView_pinToThisObject, IAction.AS_CHECK_BOX) {
			@Override
			public void run() {
				if (!isChecked()) {
					followCurrentSelection();
				}
			}
		};
		getViewSite().getActionBars().getToolBarManager().add(pin);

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
		if (part == this || isPinned() || pane == null || pane.getControl().isDisposed()) {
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
		pane.show(newDocument, object);
	}

	/** Shows the object as it stands, or clears the view if it left the model. */
	public void refresh() {
		if (pane != null) {
			pane.refresh();
		}
	}

	/** Returns the object shown, or {@code null}. */
	public EObject getInput() {
		return pane == null ? null : pane.getInput();
	}

	/** Returns the document of the object shown, or {@code null}. */
	public ModelDocument getDocument() {
		return pane == null ? null : pane.getDocument();
	}

	/** The form shown, or {@code null}. */
	public ObjectForm getForm() {
		return pane == null ? null : pane.getForm();
	}

	/** The form's controls, or {@code null}. */
	public ObjectFormControl getFormControl() {
		return pane == null ? null : pane.getFormControl();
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
		return getDocument() == null ? null : getDocument().getEditingDomain();
	}

	@Override
	public <T> T getAdapter(Class<T> type) {
		if (type == ModelDocument.class && getDocument() != null) {
			return type.cast(getDocument());
		}
		return super.getAdapter(type);
	}

	@Override
	public void setFocus() {
		pane.setFocus();
	}

	@Override
	public void dispose() {
		getSite().getPage().removePostSelectionListener(selectionListener);
		if (actions != null) {
			actions.dispose();
		}
		if (pane != null) {
			pane.dispose();
		}
		super.dispose();
	}
}

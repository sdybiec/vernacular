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

import org.eclipse.jface.viewers.ISelection;
import org.eclipse.ui.IWorkbenchPart;
import java.util.Comparator;
import java.util.List;

import org.eclipse.emf.common.command.CommandStack;
import org.eclipse.emf.common.command.CommandStackListener;
import org.eclipse.emf.common.util.BasicDiagnostic;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import com.humanfactor.emf.vernacular.edit.behavior.Behavior;
import com.humanfactor.emf.vernacular.edit.ui.FilesFollower;
import com.humanfactor.emf.vernacular.app.DocumentListener;
import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.edit.ui.properties.ModelPropertySheetPage;
import com.humanfactor.emf.vernacular.edit.value.ValueEditors;
import com.humanfactor.emf.vernacular.validation.edit.EditorValidation;
import com.humanfactor.emf.vernacular.validation.tracking.ProblemList;
import com.humanfactor.emf.vernacular.validation.tracking.ProblemList.Problem;
import com.humanfactor.emf.vernacular.validation.tracking.ValidationListener;
import com.humanfactor.emf.vernacular.validation.tracking.ValidationTracker;

/**
 * The Properties view's page for a {@link ModelDocument}: edits through the
 * open model's editing domain, follows the document as models open, and shows
 * the document's problems beside the properties they concern. When the part it
 * is for shows another document, as views that follow the active editor do,
 * so does the page.
 */
public class DocumentPropertySheetPage extends ModelPropertySheetPage {

	private ModelDocument document;
	private ValidationTracker tracker;
	private boolean refreshPending;
	private CommandStack stack;
	/** Shows changes made elsewhere, and undone ones. */
	private final CommandStackListener commandStackListener = event -> scheduleRefresh();

	private final DocumentListener documentListener = new DocumentListener() {
		@Override
		public void opened(ModelDocument opened) {
			editingDomain = opened.getEditingDomain();
			listenTo(editingDomain.getCommandStack());
			scheduleRefresh();
		}

		@Override
		public void closed(ModelDocument closed) {
			editingDomain = closed.getEditingDomain();
			listenTo(editingDomain.getCommandStack());
			scheduleRefresh();
		}
	};

	private final ValidationListener validationListener = new ValidationListener() {
		@Override
		public void diagnosticChanged(EObject object, Diagnostic oldDiagnostic, Diagnostic newDiagnostic) {
			scheduleRefresh();
		}
	};

	/** A page with the document's value editors. */
	public DocumentPropertySheetPage(ModelDocument document) {
		this(document, document.getValueEditors());
	}

	public DocumentPropertySheetPage(ModelDocument document, ValueEditors editors) {
		super(document.getEditingDomain(), editors);
		this.document = document;
		setProblems(this::problem);
	}

	public ModelDocument getDocument() {
		return document;
	}

	@Override
	public void createControl(Composite parent) {
		super.createControl(parent);
		FilesFollower.follow(getControl(), () -> document.getRootClass().getEPackage(), this::refresh);
		hook();
	}

	private void hook() {
		document.addListener(documentListener);
		listenTo(document.getEditingDomain().getCommandStack());
		EditorValidation validation = document.getValidation();
		if (validation != null) {
			tracker = validation.getTracker();
			tracker.addListener(validationListener);
		}
	}

	/** Hears about changes on one command stack: the open model's, which changes as models open. */
	private void listenTo(CommandStack newStack) {
		if (stack != null) {
			stack.removeCommandStackListener(commandStackListener);
		}
		stack = newStack;
		if (stack != null) {
			stack.addCommandStackListener(commandStackListener);
		}
	}

	private void unhook() {
		document.removeListener(documentListener);
		listenTo(null);
		if (tracker != null) {
			tracker.removeListener(validationListener);
			tracker = null;
		}
	}

	/** Shows the properties of what a part selects, in the document the part shows now. */
	@Override
	public void selectionChanged(IWorkbenchPart part, ISelection selection) {
		ModelDocument shown = part == null ? null : part.getAdapter(ModelDocument.class);
		if (shown != null && shown != document) {
			unhook();
			document = shown;
			setEditingDomain(document.getEditingDomain(), document.getValueEditors());
			hook();
		}
		super.selectionChanged(part, selection);
	}

	@Override
	public void dispose() {
		unhook();
		super.dispose();
	}

	private Diagnostic problem(EObject object, EStructuralFeature feature) {
		return problem(document, object, feature);
	}

	/** The worst warning or error with a feature of an object, from the document's validation, or {@code null}. */
	static Diagnostic problem(ModelDocument document, EObject object, EStructuralFeature feature) {
		return problem(document.getValidation(), object, feature);
	}

	/**
	 * The worst error or warning about a feature of an object, or {@code null} if
	 * there is none, or no validation.
	 */
	public static Diagnostic problem(EditorValidation validation, EObject object, EStructuralFeature feature) {
		if (validation == null) {
			return null;
		}
		Diagnostic diagnostic = validation.getTracker().getDiagnostic(object);
		if (diagnostic == null || diagnostic.getSeverity() < Diagnostic.WARNING) {
			return null;
		}
		// A derived value that can be set has the problems of what holds it, such as a name that isn't found.
		List<EStructuralFeature> held = Behavior.storedIn(object, feature);
		return ProblemList.problems(object, diagnostic).stream()
				.filter(problem -> problem.feature() != null)
				.filter(problem -> problem.feature() == feature || held.contains(problem.feature()))
				.max(Comparator.comparingInt(Problem::severity))
				.map(problem -> (Diagnostic) new BasicDiagnostic(problem.severity(),
						ModelDocument.DIAGNOSTIC_SOURCE, 0, problem.message(), new Object[] { object, feature }))
				.orElse(null);
	}

	/** Refreshes once, after the change that caused it has finished. */
	private void scheduleRefresh() {
		Control control = getControl();
		if (refreshPending || control == null || control.isDisposed()) {
			return;
		}
		refreshPending = true;
		control.getDisplay().asyncExec(() -> {
			refreshPending = false;
			if (getControl() != null && !getControl().isDisposed()) {
				refresh();
			}
		});
	}
}

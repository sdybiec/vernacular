/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.workbench.ui;

import org.eclipse.core.resources.IFile;
import org.eclipse.emf.common.notify.AdapterFactory;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.edit.ui.provider.AdapterFactoryLabelProvider;
import org.eclipse.jface.viewers.DelegatingStyledCellLabelProvider;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.ui.IEditorInput;
import org.eclipse.ui.IURIEditorInput;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.PartInitException;
import org.eclipse.ui.ide.ResourceUtil;
import org.eclipse.ui.part.FileEditorInput;

import com.humanfactor.emf.vernacular.app.NavigatorTabs.Tab;
import com.humanfactor.emf.vernacular.workbench.rules.RuledElement;
import com.humanfactor.emf.vernacular.workbench.rules.RuledPackage;
import com.humanfactor.emf.vernacular.workbench.rules.RulesPackage;

/**
 * Edits the validation rules of an {@code .ecore}: its classes and features,
 * each with the rules it declares below it. Nothing else in the file changes.
 */
public class ModelRulesEditor extends DocumentEditor<RulesDocument> {

	public static final String ID = "com.humanfactor.emf.vernacular.workbench.ui.ruleseditor";

	private static final RulesPackage R = RulesPackage.eINSTANCE;

	/**
	 * Opens the rules of an {@code .ecore}, or finds them open.
	 *
	 * @param fragment where the class or feature to select is in the file, or {@code null}
	 */
	public static ModelRulesEditor open(IWorkbenchPage page, IFile ecore, String fragment) throws PartInitException {
		// By its editor too: the same file is often open in the Ecore editor.
		ModelRulesEditor editor = (ModelRulesEditor) page.openEditor(new FileEditorInput(ecore), ID, true,
				IWorkbenchPage.MATCH_INPUT | IWorkbenchPage.MATCH_ID);
		if (fragment != null) {
			editor.reveal(fragment);
		}
		return editor;
	}

	private void reveal(String fragment) {
		RuledElement element = getFile().getResource() == null ? null : getFile().getResource().find(fragment);
		if (element != null) {
			selectReveal(new StructuredSelection(element));
			getViewer().setExpandedState(element, true);
		}
	}

	@Override
	RulesDocument openInput(IEditorInput input) throws PartInitException {
		IFile file = ResourceUtil.getFile(input);
		if (file != null) {
			return RulesDocument.open(file, DocumentEditor::activeShell);
		}
		if (input instanceof IURIEditorInput elsewhere) {
			return RulesDocument.open(URI.createURI(elsewhere.getURI().toString()), DocumentEditor::activeShell);
		}
		throw new PartInitException("The rules of " + input.getName() + " can't be read from where it is.");
	}

	/** The rules, or {@code null} if the file couldn't be read. */
	public RuledPackage getRules() {
		return getFile().getRules();
	}

	@Override
	EObject getRoot() {
		return getRules();
	}

	@Override
	Tab getTab(EObject root) {
		return new Tab("Model", java.util.List.of(R.getRuledPackage_Types(), R.getRuledPackage_Packages()));
	}

	@Override
	void configure(TreeViewer viewer, AdapterFactory labels) {
		viewer.setLabelProvider(
				new DelegatingStyledCellLabelProvider(new AdapterFactoryLabelProvider.StyledLabelProvider(labels, viewer)));
	}

	@Override
	String getNothingShown() {
		return "Select a class, a feature or a rule to see it here.";
	}
}

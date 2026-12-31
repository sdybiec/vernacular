/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.diagram.ui;

import java.util.List;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.jface.action.Action;
import org.eclipse.jface.action.IContributionItem;
import org.eclipse.jface.action.MenuManager;
import org.eclipse.jface.dialogs.ErrorDialog;
import org.eclipse.jface.viewers.ISelection;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.IWorkbenchPart;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.PartInitException;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.actions.CompoundContributionItem;
import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.diagram.ui.messages.Messages;
import com.humanfactor.emf.vernacular.edit.diagram.DiagramDefinition;

/**
 * An Open Diagram submenu listing the diagrams of the selected object, or of
 * the document's root when nothing is selected: on context menus and the
 * Window menu. It is left out when there are none.
 */
public class OpenDiagramItems extends CompoundContributionItem {

	@Override
	protected IContributionItem[] getContributionItems() {
		IWorkbenchWindow window = PlatformUI.getWorkbench().getActiveWorkbenchWindow();
		IWorkbenchPage page = window == null ? null : window.getActivePage();
		IWorkbenchPart part = page == null ? null : page.getActivePart();
		ModelDocument document = part == null ? null : part.getAdapter(ModelDocument.class);
		if (document == null || !document.isOpen()) {
			return new IContributionItem[0];
		}
		EObject object = selected(part);
		if (object == null) {
			object = document.getRoot();
		}
		MenuManager menu = items(page, document, object);
		return menu == null ? new IContributionItem[0] : new IContributionItem[] { menu };
	}

	private static EObject selected(IWorkbenchPart part) {
		ISelection selection = part.getSite().getSelectionProvider() == null ? null
				: part.getSite().getSelectionProvider().getSelection();
		if (selection instanceof IStructuredSelection structured && structured.size() == 1
				&& structured.getFirstElement() instanceof EObject object) {
			return object;
		}
		return null;
	}

	/** The Open Diagram submenu for an object, or null when it has no diagrams. */
	public static MenuManager items(IWorkbenchPage page, ModelDocument document, EObject object) {
		List<DiagramDefinition> diagrams = object == null ? List.of()
				: document.getDiagrams().getDiagrams(object.eClass());
		if (diagrams.isEmpty()) {
			return null;
		}
		MenuManager menu = new MenuManager(Messages.OpenDiagramItems_openDiagram,
				"com.humanfactor.emf.vernacular.diagram.ui.open");
		for (DiagramDefinition diagram : diagrams) {
			menu.add(new Action(diagram.name().replace("&", "&&")) {
				@Override
				public void run() {
					try {
						DiagramEditor.open(page, document, object, diagram);
					} catch (PartInitException e) {
						ErrorDialog.openError(page.getWorkbenchWindow().getShell(),
								Messages.OpenDiagramItems_openDiagram2, null,
								e.getStatus());
					}
				}
			});
		}
		return menu;
	}
}

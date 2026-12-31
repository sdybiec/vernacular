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

import java.util.function.Supplier;

import org.eclipse.emf.common.util.BasicDiagnostic;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.edit.ui.provider.AdapterFactoryLabelProvider;
import org.eclipse.jface.viewers.ISelectionProvider;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.window.IShellProvider;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.IWorkbenchPart;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.PartInitException;
import org.eclipse.ui.PlatformUI;
import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.app.ModelJobs;
import com.humanfactor.emf.vernacular.app.ui.messages.Messages;
import com.humanfactor.emf.vernacular.edit.find.FindQuery;
import com.humanfactor.emf.vernacular.edit.find.FindResult;
import com.humanfactor.emf.vernacular.edit.ui.ModelItemLabelProvider;

/** Edit &gt; Find on a document: asks what to find and lists the matches in a page's Find view. */
final class DocumentFind {

	private DocumentFind() {
	}

	/** @param page where the Find view is, giving {@code null} if there is none */
	static void ask(ModelDocument document, IShellProvider shell, Interaction interaction,
			Supplier<IWorkbenchPage> page) {
		if (!document.isOpen()) {
			return;
		}
		EObject selected = selectedObject(document, page.get());
		String label = null;
		if (selected != null) {
			AdapterFactoryLabelProvider labels = new ModelItemLabelProvider(document.getLabelAdapterFactory());
			label = labels.getText(selected);
			labels.dispose();
		}
		FindDialog.Request request = interaction.askFind(shell.getShell(), label);
		if (request == null) {
			return;
		}
		EObject scope = request.inSelection() && selected != null ? selected : document.getRoot();
		// With a thread-safe model access, as transactions give, the search runs as a background job.
		ModelJobs.read(document, Messages.DocumentFind_find, () -> document.getFinder().find(scope, request.query(),
				document.getLabelAdapterFactory()), shell.getShell().getDisplay()::asyncExec, result -> {
					if (shell.getShell() != null && !shell.getShell().isDisposed() && document.isOpen()) {
						show(document, result, shell, interaction, page.get());
					}
				});
	}

	static FindResult find(ModelDocument document, FindQuery query, EObject scope, IShellProvider shell,
			Interaction interaction, Supplier<IWorkbenchPage> page) {
		FindResult result = document.getModelAccess()
				.read(() -> document.getFinder().find(scope, query, document.getLabelAdapterFactory()));
		show(document, result, shell, interaction, page.get());
		return result;
	}

	private static void show(ModelDocument document, FindResult result, IShellProvider shell, Interaction interaction,
			IWorkbenchPage page) {
		if (page == null) {
			return;
		}
		try {
			((FindView) page.showView(FindView.ID)).show(document, result);
		} catch (PartInitException e) {
			interaction.showError(shell.getShell(), Messages.DocumentFind_find,
					new BasicDiagnostic(Diagnostic.ERROR, ModelDocument.DIAGNOSTIC_SOURCE, 0, e.getMessage(), null));
		}
	}

	/** The active window's page, or {@code null} if no workbench is running. */
	static IWorkbenchPage activePage() {
		IWorkbenchWindow window = PlatformUI.isWorkbenchRunning()
				? PlatformUI.getWorkbench().getActiveWorkbenchWindow()
				: null;
		return window == null ? null : window.getActivePage();
	}

	/** The object selected in the active part, if it is in the document. */
	private static EObject selectedObject(ModelDocument document, IWorkbenchPage page) {
		IWorkbenchPart part = page == null ? null : page.getActivePart();
		ISelectionProvider provider = part == null ? null : part.getSite().getSelectionProvider();
		if (provider != null && provider.getSelection() instanceof IStructuredSelection selection
				&& selection.getFirstElement() instanceof EObject object && document.getRoot() != null
				&& EcoreUtil.isAncestor(document.getRoot(), object)) {
			return object;
		}
		return null;
	}
}

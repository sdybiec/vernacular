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

import org.eclipse.core.commands.AbstractHandler;
import org.eclipse.core.commands.ExecutionEvent;
import org.eclipse.core.commands.ExecutionException;
import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.Adapters;
import org.eclipse.core.runtime.IPath;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.ENamedElement;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.PartInitException;
import org.eclipse.ui.handlers.HandlerUtil;

import com.humanfactor.emf.vernacular.workbench.design.DomainElement;
import com.humanfactor.emf.vernacular.workbench.design.DomainPackage;

/** Opens the validation rules of an {@code .ecore}, or of a class or feature chosen in a model file's editor. */
public class EditRulesHandler extends AbstractHandler {

	@Override
	public Object execute(ExecutionEvent event) throws ExecutionException {
		if (HandlerUtil.getCurrentSelection(event) instanceof IStructuredSelection selection && selection.size() == 1) {
			try {
				open(HandlerUtil.getActiveWorkbenchWindowChecked(event).getActivePage(), selection.getFirstElement());
			} catch (PartInitException e) {
				throw new ExecutionException("The rules can't be opened: " + e.getMessage(), e);
			}
		}
		return null;
	}

	/** Opens the rules of what is selected, or does nothing if it has none. */
	static ModelRulesEditor open(IWorkbenchPage page, Object selected) throws PartInitException {
		ENamedElement element = selected instanceof DomainElement part ? part.getElement()
				: selected instanceof DomainPackage part ? part.getDescribed() : null;
		if (element == null) {
			IFile file = Adapters.adapt(selected, IFile.class);
			return file == null ? null : ModelRulesEditor.open(page, file, null);
		}
		URI uri = EcoreUtil.getURI(element);
		return uri.isPlatformResource() ? ModelRulesEditor.open(page, ResourcesPlugin.getWorkspace().getRoot()
				.getFile(IPath.fromPortableString(uri.toPlatformString(true))), uri.fragment()) : null;
	}
}

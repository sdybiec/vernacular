/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.validation.codegen.ui;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.runtime.Adapters;
import org.eclipse.emf.codegen.ecore.genmodel.GenBase;
import org.eclipse.emf.codegen.ecore.genmodel.GenModel;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.ResourceSet;
import org.eclipse.emf.ecore.resource.impl.ResourceSetImpl;
import org.eclipse.jface.viewers.ISelection;
import org.eclipse.jface.viewers.IStructuredSelection;

/** Finds the GenModel a selection is about. */
public final class GenModelSelection {

	private GenModelSelection() {
	}

	/**
	 * Returns the GenModel of a selected GenModel element, or loads the GenModel
	 * of a selected {@code .genmodel} file; {@code null} if there is neither.
	 */
	public static GenModel resolve(ISelection selection) {
		if (!(selection instanceof IStructuredSelection structured) || structured.size() != 1) {
			return null;
		}
		Object element = structured.getFirstElement();
		if (element instanceof GenBase genBase) {
			return genBase.getGenModel();
		}
		IFile file = Adapters.adapt(element, IFile.class);
		if (file != null && "genmodel".equals(file.getFileExtension())) {
			return load(file);
		}
		return null;
	}

	/**
	 * Loads the GenModel in a file and reconciles it with its Ecore model, or
	 * returns {@code null} if the file holds none.
	 */
	public static GenModel load(IFile file) {
		ResourceSet resourceSet = new ResourceSetImpl();
		Resource resource = resourceSet
				.getResource(URI.createPlatformResourceURI(file.getFullPath().toString(), true), true);
		if (resource.getContents().isEmpty() || !(resource.getContents().get(0) instanceof GenModel genModel)) {
			return null;
		}
		genModel.reconcile();
		return genModel;
	}
}

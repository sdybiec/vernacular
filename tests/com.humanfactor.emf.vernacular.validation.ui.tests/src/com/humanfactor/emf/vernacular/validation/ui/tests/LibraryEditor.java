/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.validation.ui.tests;

import java.util.List;

import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.emf.common.command.BasicCommandStack;
import org.eclipse.emf.common.ui.viewer.IViewerProvider;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.edit.domain.AdapterFactoryEditingDomain;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.emf.edit.domain.IEditingDomainProvider;
import org.eclipse.emf.edit.provider.ComposedAdapterFactory;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.eclipse.emf.edit.provider.resource.ResourceItemProviderAdapterFactory;
import org.eclipse.emf.edit.ui.provider.AdapterFactoryContentProvider;
import org.eclipse.emf.edit.ui.provider.AdapterFactoryLabelProvider;
import org.eclipse.jface.resource.ImageDescriptor;
import org.eclipse.jface.viewers.ISelection;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.jface.viewers.Viewer;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.ui.IEditorInput;
import org.eclipse.ui.IEditorSite;
import org.eclipse.ui.IPersistableElement;
import org.eclipse.ui.part.EditorPart;
import org.eclipse.ui.part.ISetSelectionTarget;
import com.humanfactor.emf.vernacular.edit.ui.ControlNames;
import com.humanfactor.emf.vernacular.validation.ValidatorRegistry;
import com.humanfactor.emf.vernacular.validation.edit.EditorValidation;

/**
 * A minimal EMF editor that switches validation on with
 * {@link EditorValidation}, the way a generated editor would.
 */
public class LibraryEditor extends EditorPart implements IEditingDomainProvider, IViewerProvider, ISetSelectionTarget {

	public static final String ID = "com.humanfactor.emf.vernacular.validation.ui.tests.libraryEditor";

	/** Opens a library object with a set of rules. */
	public record Input(EObject library, ValidatorRegistry registry) implements IEditorInput {

		@Override
		public boolean exists() {
			return false;
		}

		@Override
		public ImageDescriptor getImageDescriptor() {
			return null;
		}

		@Override
		public String getName() {
			return "Library";
		}

		@Override
		public IPersistableElement getPersistable() {
			return null;
		}

		@Override
		public String getToolTipText() {
			return "Library";
		}

		@Override
		public <T> T getAdapter(Class<T> adapter) {
			return null;
		}
	}

	private AdapterFactoryEditingDomain domain;
	private ComposedAdapterFactory itemProviders;
	private EditorValidation validation;
	private TreeViewer viewer;

	@Override
	public void init(IEditorSite site, IEditorInput input) {
		setSite(site);
		setInput(input);
		setPartName(input.getName());
		itemProviders = new ComposedAdapterFactory(List.of(new ResourceItemProviderAdapterFactory(),
				new ReflectiveItemProviderAdapterFactory()));
		domain = new AdapterFactoryEditingDomain(itemProviders, new BasicCommandStack());
		Input library = (Input) input;
		Resource resource = domain.getResourceSet().createResource(URI.createURI("memory:/library.xmi"));
		resource.getContents().add(library.library());
		validation = new EditorValidation(domain, library.registry());
	}

	@Override
	public void createPartControl(Composite parent) {
		viewer = new TreeViewer(parent, SWT.MULTI);
		ControlNames.set(viewer.getControl(), "Library");
		viewer.setContentProvider(new AdapterFactoryContentProvider(validation.getAdapterFactory()));
		viewer.setLabelProvider(new AdapterFactoryLabelProvider(validation.getAdapterFactory()));
		viewer.setInput(domain.getResourceSet().getResources().get(0));
		viewer.expandAll();
		getSite().setSelectionProvider(viewer);
	}

	@Override
	public <T> T getAdapter(Class<T> adapter) {
		T result = validation.getAdapter(adapter);
		return result != null ? result : super.getAdapter(adapter);
	}

	@Override
	public EditingDomain getEditingDomain() {
		return domain;
	}

	@Override
	public Viewer getViewer() {
		return viewer;
	}

	@Override
	public void selectReveal(ISelection selection) {
		viewer.setSelection(selection, true);
	}

	public List<?> getSelectedElements() {
		return viewer.getStructuredSelection().toList();
	}

	@Override
	public void dispose() {
		validation.dispose();
		itemProviders.dispose();
		super.dispose();
	}

	@Override
	public void setFocus() {
		viewer.getControl().setFocus();
	}

	@Override
	public void doSave(IProgressMonitor monitor) {
	}

	@Override
	public void doSaveAs() {
	}

	@Override
	public boolean isDirty() {
		return false;
	}

	@Override
	public boolean isSaveAsAllowed() {
		return false;
	}
}

/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit.ui.properties;

import java.util.Objects;

import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.edit.domain.AdapterFactoryEditingDomain;
import org.eclipse.emf.edit.ui.provider.PropertyDescriptor;
import org.eclipse.emf.edit.ui.view.ExtendedPropertySheetPage;
import org.eclipse.jface.fieldassist.FieldDecorationRegistry;
import org.eclipse.jface.resource.ImageDescriptor;
import org.eclipse.jface.resource.JFaceResources;
import org.eclipse.jface.resource.LocalResourceManager;
import org.eclipse.jface.viewers.DecorationOverlayIcon;
import org.eclipse.jface.viewers.IDecoration;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.ui.views.properties.IPropertyDescriptor;
import org.eclipse.ui.views.properties.IPropertySheetEntry;
import org.eclipse.ui.views.properties.PropertySheetEntry;
import org.eclipse.ui.views.properties.PropertySheetSorter;
import com.humanfactor.emf.vernacular.edit.ui.ControlNames;
import com.humanfactor.emf.vernacular.edit.ui.messages.Messages;
import com.humanfactor.emf.vernacular.edit.value.ValueEditors;

/**
 * The Properties view's page for a model's objects. On top of EMF's page,
 * which edits through the editing domain's command stack and has the
 * categories, advanced properties, restore default and copy actions:
 * <ul>
 * <li>properties are listed in the order the model declares their features,
 * not alphabetically (see {@link #setModelOrder(boolean)});</li>
 * <li>editors come from {@link ValueEditors}, so a property edits as it
 * does in a table cell;</li>
 * <li>a property with an error or warning has a marker on its value's icon,
 * and the problem's message in the status line (see
 * {@link #setProblems(PropertyProblems)}).</li>
 * </ul>
 */
public class ModelPropertySheetPage extends ExtendedPropertySheetPage {

	private ModelPropertySourceProvider sourceProvider;
	private PropertyProblems problems = PropertyProblems.NONE;
	private boolean modelOrder = true;
	private LocalResourceManager resources;

	/** A page with the {@linkplain ValueEditors#of domain's} editors, by default those the model names. */
	public ModelPropertySheetPage(AdapterFactoryEditingDomain domain) {
		this(domain, ValueEditors.of(domain));
	}

	public ModelPropertySheetPage(AdapterFactoryEditingDomain domain, ValueEditors editors) {
		super(domain, Decoration.NONE);
		sourceProvider = new ModelPropertySourceProvider(domain.getAdapterFactory(), editors);
		setPropertySourceProvider(sourceProvider);
		setSorter(new PropertySheetSorter() {
			@Override
			public int compare(IPropertySheetEntry a, IPropertySheetEntry b) {
				int byModel = modelOrder ? Integer.compare(position(a), position(b)) : 0;
				return byModel != 0 ? byModel : super.compare(a, b);
			}
		});
	}

	/** Shows objects of another editing domain from now on, with other editors. */
	protected void setEditingDomain(AdapterFactoryEditingDomain domain, ValueEditors editors) {
		ModelPropertySourceProvider old = sourceProvider;
		editingDomain = domain;
		sourceProvider = new ModelPropertySourceProvider(domain.getAdapterFactory(), editors);
		setPropertySourceProvider(sourceProvider);
		if (getControl() != null && !getControl().isDisposed()) {
			setRootEntry(createRootEntry());
		}
		old.dispose();
	}

	private ModelEntry createRootEntry() {
		ModelEntry root = new ModelEntry();
		root.setPropertySourceProvider(sourceProvider);
		return root;
	}

	public ModelPropertySourceProvider getPropertySourceProvider() {
		return sourceProvider;
	}

	/**
	 * Lists properties in the order their features are declared, supertypes'
	 * first, or alphabetically for {@code false}. Categories stay alphabetical.
	 */
	public void setModelOrder(boolean modelOrder) {
		if (this.modelOrder != modelOrder) {
			this.modelOrder = modelOrder;
			refreshIfShown();
		}
	}

	public boolean isModelOrder() {
		return modelOrder;
	}

	/** Sets where the page finds problems to show beside properties. */
	public void setProblems(PropertyProblems problems) {
		this.problems = Objects.requireNonNull(problems);
		refreshIfShown();
	}

	public PropertyProblems getProblems() {
		return problems;
	}

	@Override
	public void createControl(Composite parent) {
		super.createControl(parent);
		ControlNames.set(getControl(), Messages.ModelPropertySheetPage_properties);
		resources = new LocalResourceManager(JFaceResources.getResources(), getControl());
		// EMF's page sets its own root entry here; ours adds order and problems to it.
		setRootEntry(createRootEntry());
	}

	private void refreshIfShown() {
		if (getControl() != null && !getControl().isDisposed()) {
			refresh();
		}
	}

	private static int position(IPropertySheetEntry entry) {
		return entry instanceof ModelEntry modelEntry ? modelEntry.position() : Integer.MAX_VALUE;
	}

	/** An entry that knows its feature's position and its problem. */
	private final class ModelEntry extends ExtendedPropertySheetEntry {

		ModelEntry() {
			super(null);
		}

		@Override
		protected PropertySheetEntry createChildEntry() {
			return new ModelEntry();
		}

		int position() {
			EObject object = object();
			EStructuralFeature feature = feature();
			if (object == null || feature == null) {
				return Integer.MAX_VALUE;
			}
			int index = object.eClass().getEAllStructuralFeatures().indexOf(feature);
			return index < 0 ? Integer.MAX_VALUE : index;
		}

		Diagnostic problem() {
			EObject object = object();
			EStructuralFeature feature = feature();
			if (object == null || feature == null) {
				return null;
			}
			Diagnostic problem = problems.getProblem(object, feature);
			return problem != null && problem.getSeverity() >= Diagnostic.WARNING ? problem : null;
		}

		private EObject object() {
			IPropertyDescriptor descriptor = getDescriptor();
			return descriptor instanceof PropertyDescriptor emf && emf.getObject() instanceof EObject object ? object
					: null;
		}

		private EStructuralFeature feature() {
			IPropertyDescriptor descriptor = getDescriptor();
			return descriptor instanceof PropertyDescriptor emf
					&& emf.getFeature() instanceof EStructuralFeature feature ? feature : null;
		}

		/** The value's icon, with an error or warning marker when the property has a problem. */
		@Override
		public Image getImage() {
			Image image = super.getImage();
			Diagnostic problem = problem();
			if (problem == null) {
				return image;
			}
			String decoration = problem.getSeverity() >= Diagnostic.ERROR ? FieldDecorationRegistry.DEC_ERROR
					: FieldDecorationRegistry.DEC_WARNING;
			Image marker = FieldDecorationRegistry.getDefault().getFieldDecoration(decoration).getImage();
			if (image == null || resources == null) {
				return marker;
			}
			return resources.create(
					new DecorationOverlayIcon(image, ImageDescriptor.createFromImage(marker), IDecoration.BOTTOM_LEFT));
		}

		@Override
		public String getDescription() {
			Diagnostic problem = problem();
			String description = super.getDescription();
			if (problem == null) {
				return description;
			}
			return description == null || description.isBlank() ? problem.getMessage()
					: description + " – " + problem.getMessage();
		}
	}
}

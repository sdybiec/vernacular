/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.vernacular.edit.ui.properties;

import java.util.Objects;

import org.eclipse.emf.common.notify.AdapterFactory;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.edit.provider.IItemPropertyDescriptor;
import org.eclipse.emf.edit.provider.IItemPropertySource;
import org.eclipse.emf.edit.ui.provider.AdapterFactoryContentProvider;
import org.eclipse.emf.edit.ui.provider.PropertyDescriptor;
import org.eclipse.emf.edit.ui.provider.PropertySource;
import org.eclipse.jface.viewers.CellEditor;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.ui.views.properties.IPropertyDescriptor;
import org.eclipse.ui.views.properties.IPropertySource;
import org.vernacular.edit.ModelAnnotations;

/**
 * Property sources for a model's objects whose editors come from
 * {@link PropertyEditors}.
 */
public class ModelPropertySourceProvider extends AdapterFactoryContentProvider {

	private final PropertyEditors editors;

	public ModelPropertySourceProvider(AdapterFactory adapterFactory, PropertyEditors editors) {
		super(adapterFactory);
		this.editors = Objects.requireNonNull(editors);
	}

	public PropertyEditors getEditors() {
		return editors;
	}

	@Override
	protected IPropertySource createPropertySource(Object object, IItemPropertySource itemPropertySource) {
		return new PropertySource(object, itemPropertySource) {
			@Override
			protected IPropertyDescriptor createPropertyDescriptor(IItemPropertyDescriptor itemPropertyDescriptor) {
				return new ModelPropertyDescriptor(object, itemPropertyDescriptor, editors);
			}
		};
	}

	/** EMF's property descriptor, with its editor chosen by {@link PropertyEditors}. */
	public static class ModelPropertyDescriptor extends PropertyDescriptor {

		private final PropertyEditors editors;

		public ModelPropertyDescriptor(Object object, IItemPropertyDescriptor itemPropertyDescriptor,
				PropertyEditors editors) {
			super(object, itemPropertyDescriptor);
			this.editors = editors;
		}

		@Override
		public CellEditor createPropertyEditor(Composite composite) {
			CellEditor editor = object instanceof EObject eObject
					? editors.createEditor(composite, eObject, itemPropertyDescriptor)
					: null;
			return editor != null ? editor : super.createPropertyEditor(composite);
		}

		/**
		 * The item provider's category, as a generated item provider gives it,
		 * or else the feature's {@code category} domain annotation.
		 */
		@Override
		public String getCategory() {
			String category = super.getCategory();
			if (category == null && itemPropertyDescriptor.getFeature(object) instanceof EStructuralFeature feature) {
				category = ModelAnnotations.getCategory(feature);
			}
			return category;
		}
	}
}

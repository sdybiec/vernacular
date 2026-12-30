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

import org.eclipse.emf.common.notify.AdapterFactory;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.edit.provider.IItemPropertyDescriptor;
import org.eclipse.emf.edit.provider.IItemPropertySource;
import org.eclipse.emf.edit.ui.provider.AdapterFactoryContentProvider;
import org.eclipse.emf.edit.ui.provider.PropertyDescriptor;
import org.eclipse.emf.edit.ui.provider.PropertySource;
import org.eclipse.jface.viewers.CellEditor;
import org.eclipse.jface.viewers.ILabelProvider;
import org.eclipse.jface.viewers.LabelProvider;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.ui.views.properties.IPropertyDescriptor;
import org.eclipse.ui.views.properties.IPropertySource;
import com.humanfactor.emf.vernacular.edit.DisplayNames;
import com.humanfactor.emf.vernacular.edit.ModelAnnotations;
import com.humanfactor.emf.vernacular.edit.ui.ControlNames;
import com.humanfactor.emf.vernacular.edit.value.EditedValue;
import com.humanfactor.emf.vernacular.edit.value.ValueEditor;
import com.humanfactor.emf.vernacular.edit.value.ValueEditors;
import com.humanfactor.emf.vernacular.expression.path.KnownValues;

/**
 * Property sources for a model's objects whose editors come from
 * {@link ValueEditors}.
 */
public class ModelPropertySourceProvider extends AdapterFactoryContentProvider {

	private final ValueEditors editors;

	public ModelPropertySourceProvider(AdapterFactory adapterFactory, ValueEditors editors) {
		super(adapterFactory);
		this.editors = Objects.requireNonNull(editors);
	}

	public ValueEditors getEditors() {
		return editors;
	}

	@Override
	protected IPropertySource createPropertySource(Object object, IItemPropertySource itemPropertySource) {
		return new PropertySource(object, itemPropertySource) {
			@Override
			protected IPropertyDescriptor createPropertyDescriptor(IItemPropertyDescriptor itemPropertyDescriptor) {
				return new ModelPropertyDescriptor(object, itemPropertyDescriptor, editors);
			}

			/** An unknown value is shown empty, not as its type's default. */
			@Override
			public Object getPropertyValue(Object propertyId) {
				return canBeUnknown(propertyId) && !isPropertySet(propertyId) ? null : super.getPropertyValue(propertyId);
			}

			/** Emptying a value that can be unknown unsets it. */
			@Override
			public void setPropertyValue(Object propertyId, Object value) {
				if (value == null && canBeUnknown(propertyId)) {
					if (isPropertySet(propertyId)) {
						resetPropertyValue(propertyId);
					}
				} else {
					super.setPropertyValue(propertyId, value);
				}
			}

			private boolean canBeUnknown(Object propertyId) {
				IItemPropertyDescriptor descriptor = itemPropertySource.getPropertyDescriptor(object, propertyId);
				return descriptor != null && descriptor.getFeature(object) instanceof EStructuralFeature feature
						&& KnownValues.canBeUnknown(feature);
			}
		};
	}

	/**
	 * EMF's property descriptor, with its editor chosen by
	 * {@link ValueEditors}, and the names and descriptions that code or a
	 * Vernacular model file give its feature and enumeration values
	 * ({@link DisplayNames}).
	 */
	public static class ModelPropertyDescriptor extends PropertyDescriptor {

		/** How a password is shown in labels. */
		public static final String MASK = com.humanfactor.emf.vernacular.edit.value.ValueEditors.MASK;

		private final ValueEditors editors;

		public ModelPropertyDescriptor(Object object, IItemPropertyDescriptor itemPropertyDescriptor,
				ValueEditors editors) {
			super(object, itemPropertyDescriptor);
			this.editors = editors;
		}

		@Override
		public CellEditor createPropertyEditor(Composite composite) {
			CellEditor editor = object instanceof EObject eObject
					? ValueCellEditors.create(composite, editors, eObject, itemPropertyDescriptor)
					: null;
			if (editor == null) {
				editor = super.createPropertyEditor(composite);
				if (editor != null && editor.getControl() != null) {
					ControlNames.setAll(editor.getControl(), getDisplayName());
				}
			}
			return editor;
		}

		@Override
		public String getDisplayName() {
			String name = feature() != null ? DisplayNames.explicitName(feature()) : null;
			return name != null ? name : super.getDisplayName();
		}

		@Override
		public String getDescription() {
			String description = feature() != null ? DisplayNames.explicitDescription(feature()) : null;
			return description != null ? description : super.getDescription();
		}

		@Override
		public ILabelProvider getLabelProvider() {
			return formats(names(FeatureValuesDialog.labelProvider(itemPropertyDescriptor.getLabelProvider(object))));
		}

		/**
		 * A single value's text in its display format, or {@code null} where
		 * it is shown as stored, or is not data.
		 */
		public static String formatted(ValueEditors editors, EObject object, EStructuralFeature feature, Object value) {
			if (editors == null || value == null || feature.isMany() || !(feature instanceof EAttribute)
					|| feature.getEType() instanceof EEnum) {
				return null;
			}
			try {
				EditedValue edited = editors.edit(object, feature);
				if (edited.getWidget() == ValueEditor.Widget.PASSWORD) {
					return value.toString().isEmpty() ? "" : MASK;
				}
				return edited.isStoredText() || !edited.isText() ? null : edited.toText(value);
			} catch (IllegalArgumentException e) {
				return null;
			}
		}

		/** A label provider that shows values in their display format. */
		private ILabelProvider formats(ILabelProvider labels) {
			EStructuralFeature feature = feature();
			if (!(object instanceof EObject eObject) || feature == null) {
				return labels;
			}
			return new LabelProvider() {
				@Override
				public String getText(Object element) {
					Object value = element instanceof IItemPropertySource source ? source.getEditableValue(element)
							: element;
					String text = formatted(editors, eObject, feature, value);
					return text != null ? text : labels.getText(element);
				}

				@Override
				public Image getImage(Object element) {
					return labels.getImage(element);
				}
			};
		}

		@Override
		protected ILabelProvider getEditLabelProvider() {
			return names(super.getEditLabelProvider());
		}

		private EStructuralFeature feature() {
			return itemPropertyDescriptor.getFeature(object) instanceof EStructuralFeature feature ? feature : null;
		}

		/** A label provider that shows enumeration values by their display names. */
		private ILabelProvider names(ILabelProvider labels) {
			EStructuralFeature feature = feature();
			if (feature == null || feature.isMany() || !(feature.getEType() instanceof EEnum eEnum)) {
				return labels;
			}
			return new LabelProvider() {
				@Override
				public String getText(Object element) {
					Object value = element instanceof IItemPropertySource source ? source.getEditableValue(element)
							: element;
					String name = DisplayNames.explicitEnumerator(eEnum, value);
					return name != null ? name : labels.getText(element);
				}

				@Override
				public Image getImage(Object element) {
					return labels.getImage(element);
				}
			};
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

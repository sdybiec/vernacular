/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.vernacular.edit.init;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import org.eclipse.emf.common.notify.AdapterFactory;
import org.eclipse.emf.common.notify.Notifier;
import org.eclipse.emf.common.util.Enumerator;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EDataType;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EEnumLiteral;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.edit.domain.AdapterFactoryEditingDomain;
import org.eclipse.emf.edit.provider.AdapterFactoryItemDelegator;
import org.eclipse.emf.edit.provider.IItemPropertyDescriptor;
import org.eclipse.emf.edit.provider.IItemPropertySource;
import org.vernacular.edit.DisplayNames;
import org.vernacular.edit.FeatureGroup;
import org.vernacular.edit.Partition;
import org.vernacular.edit.Presentation;
import org.vernacular.edit.PresentationAdapterFactory;
import org.vernacular.edit.behavior.Behavior;
import org.vernacular.edit.init.Initialization.Page;

/**
 * The values a user fills in for a new object before it is added to the
 * model, independent of any user interface. Values are set on the new object
 * itself as they become valid; {@link #revert()} puts back what it had.
 */
public final class InitializationForm {

	/** How a field is edited. */
	public enum Kind {
		/** Typed as text, converted to the feature's type. */
		TEXT,
		/** A check box. */
		BOOLEAN,
		/** One of a list of choices: enumeration literals or model objects. */
		CHOICE
	}

	/** A page of fields. */
	public record FormPage(String title, List<Field> fields) {
	}

	private final EObject object;
	private final Notifier scope;
	private final AdapterFactoryItemDelegator labels;
	private final Presentation presentation;
	private final List<FormPage> pages = new ArrayList<>();
	private final Map<EStructuralFeature, Object> original = new HashMap<>();
	private final Map<EStructuralFeature, Boolean> originallySet = new HashMap<>();

	/**
	 * @param object         the new object, not yet in the model
	 * @param parent         what it will be added to: a model object, a group or
	 *                       partition node, or a resource; choices of objects
	 *                       come from its resource set or tree
	 * @param pages          the pages to fill in
	 * @param adapterFactory for labels; may be {@code null}
	 */
	public InitializationForm(EObject object, Object parent, List<Page> pages, AdapterFactory adapterFactory) {
		this.object = object;
		this.scope = scope(parent);
		this.labels = adapterFactory == null ? null : new AdapterFactoryItemDelegator(adapterFactory);
		this.presentation = adapterFactory instanceof PresentationAdapterFactory shown ? shown.getPresentation()
				: null;
		for (Page page : pages) {
			List<Field> fields = new ArrayList<>();
			for (EStructuralFeature feature : page.features()) {
				original.put(feature, object.eGet(feature));
				originallySet.put(feature, object.eIsSet(feature));
				fields.add(new Field(feature, label(feature, adapterFactory)));
			}
			this.pages.add(new FormPage(page.title(), List.copyOf(fields)));
		}
	}

	private static Notifier scope(Object parent) {
		Object owner = AdapterFactoryEditingDomain.unwrap(parent);
		if (owner instanceof Partition partition) {
			owner = partition.getGroup().getOwner();
		} else if (owner instanceof FeatureGroup group) {
			owner = group.getOwner();
		}
		if (owner instanceof EObject eObject) {
			Resource resource = eObject.eResource();
			return resource == null ? EcoreUtil.getRootContainer(eObject)
					: resource.getResourceSet() != null ? resource.getResourceSet() : resource;
		}
		if (owner instanceof Resource resource) {
			return resource.getResourceSet() != null ? resource.getResourceSet() : resource;
		}
		return null;
	}

	private String label(EStructuralFeature feature, AdapterFactory adapterFactory) {
		String explicit = DisplayNames.explicitName(feature);
		if (explicit != null) {
			return explicit;
		}
		if (adapterFactory != null
				&& adapterFactory.adapt(object, IItemPropertySource.class) instanceof IItemPropertySource source) {
			IItemPropertyDescriptor descriptor = source.getPropertyDescriptor(object, feature);
			if (descriptor != null && descriptor.getDisplayName(object) != null) {
				return descriptor.getDisplayName(object);
			}
		}
		return DisplayNames.name(feature);
	}

	public EObject getObject() {
		return object;
	}

	public List<FormPage> getPages() {
		return List.copyOf(pages);
	}

	/** The first problem on a page, or {@code null} if the page is complete. */
	public String getProblem(FormPage page) {
		for (Field field : page.fields()) {
			if (field.getError() != null) {
				return field.getError();
			}
		}
		for (Field field : page.fields()) {
			if (field.isMissing() && field.isEditable()) {
				return field.getLabel() + " is required.";
			}
		}
		return null;
	}

	/** The first problem on any page, or {@code null} if the form is complete. */
	public String getProblem() {
		for (FormPage page : pages) {
			String problem = getProblem(page);
			if (problem != null) {
				return problem;
			}
		}
		return null;
	}

	public boolean isComplete() {
		return getProblem() == null;
	}

	/** Puts back the values the new object had before the form changed them. */
	public void revert() {
		original.forEach((feature, value) -> {
			if (originallySet.get(feature)) {
				object.eSet(feature, value);
			} else {
				object.eUnset(feature);
			}
		});
		for (FormPage page : pages) {
			page.fields().forEach(field -> field.error = null);
		}
	}

	/** Returns how the form shows a value: an object's label, a literal, or text. */
	public String getText(Object value) {
		if (value == null) {
			return "";
		}
		if (value instanceof Enumerator enumerator) {
			String name = DisplayNames.enumerator(enumOf(enumerator), enumerator);
			return name != null ? name : enumerator.getLiteral();
		}
		if (value instanceof EObject && labels != null) {
			return labels.getText(value);
		}
		return String.valueOf(value);
	}

	/** The enumeration a value belongs to: its own, or that of a feature of the object of its class. */
	private EEnum enumOf(Enumerator enumerator) {
		if (enumerator instanceof EEnumLiteral literal) {
			return literal.getEEnum();
		}
		for (EStructuralFeature feature : object.eClass().getEAllStructuralFeatures()) {
			if (feature.getEType() instanceof EEnum eEnum && eEnum.getInstanceClass() == enumerator.getClass()) {
				return eEnum;
			}
		}
		return null;
	}

	/** One feature to fill in. */
	public final class Field {

		private final EStructuralFeature feature;
		private final String label;
		private String error;

		Field(EStructuralFeature feature, String label) {
			this.feature = feature;
			this.label = label;
		}

		public EStructuralFeature getFeature() {
			return feature;
		}

		public String getLabel() {
			return label;
		}

		/** The feature's description, shown as help, or {@code null}. */
		public String getDescription() {
			return DisplayNames.description(feature);
		}

		public boolean isRequired() {
			return feature.isRequired();
		}

		/**
		 * Whether the field can be changed: no read-only condition of the
		 * presentation holds of the object, and its behavior lets it be edited.
		 */
		public boolean isEditable() {
			if (presentation != null && presentation.isReadOnly(object, feature)) {
				return false;
			}
			Behavior behavior = Behavior.of(object);
			return behavior == null || behavior.canEdit(object, feature);
		}

		public Kind getKind() {
			if (feature instanceof EReference || feature.getEType() instanceof EEnum) {
				return Kind.CHOICE;
			}
			Class<?> type = feature.getEType().getInstanceClass();
			return type == boolean.class || type == Boolean.class ? Kind.BOOLEAN : Kind.TEXT;
		}

		public Object getValue() {
			return object.eGet(feature);
		}

		/** Sets a value of the feature's type: for check boxes and choices. */
		public void setValue(Object value) {
			error = null;
			if (value == null) {
				object.eUnset(feature);
			} else {
				object.eSet(feature, value);
			}
		}

		/** The value as text. */
		public String getText() {
			Object value = getValue();
			if (value == null) {
				return "";
			}
			if (feature instanceof EAttribute attribute && getKind() == Kind.TEXT) {
				return EcoreUtil.convertToString(attribute.getEAttributeType(), value);
			}
			return InitializationForm.this.getText(value);
		}

		/**
		 * Converts text to the feature's type and sets it; empty text unsets
		 * the feature. Returns the problem, or {@code null} if the text is valid,
		 * in which case the value is set.
		 */
		public String setText(String text) {
			if (!(feature instanceof EAttribute attribute)) {
				throw new IllegalStateException(label + " is not typed as text");
			}
			if (text == null || text.isEmpty()) {
				setValue(null);
				return null;
			}
			EDataType type = attribute.getEAttributeType();
			try {
				Object value = EcoreUtil.createFromString(type, isString(type) ? text : text.strip());
				setValue(value);
				return null;
			} catch (RuntimeException e) {
				error = label + " must be " + describe(type) + ".";
				return error;
			}
		}

		/** The conversion problem with the last text, or {@code null}. */
		public String getError() {
			return error;
		}

		/** Whether a required field has no value. */
		public boolean isMissing() {
			if (!isRequired()) {
				return false;
			}
			Object value = getValue();
			return value == null || value instanceof String string && string.isBlank();
		}

		/**
		 * The values to choose from, with {@code null} first if the field is
		 * optional, narrowed by the object's behavior.
		 */
		public List<Object> getChoices() {
			List<Object> choices = new ArrayList<>();
			if (!isRequired()) {
				choices.add(null);
			}
			if (feature.getEType() instanceof EEnum eEnum) {
				eEnum.getELiterals().forEach(literal -> choices.add(literal.getInstance()));
			} else if (feature instanceof EReference reference) {
				choices.addAll(reachable(reference.getEReferenceType()));
			}
			Behavior behavior = Behavior.of(object);
			return behavior == null ? choices : new ArrayList<>(behavior.getChoices(object, feature, choices));
		}

		@Override
		public String toString() {
			return "Field[" + feature.getName() + "]";
		}
	}

	private Collection<EObject> reachable(EClassifier type) {
		List<EObject> found = new ArrayList<>();
		if (scope == null) {
			return found;
		}
		Iterator<?> contents = EcoreUtil.getAllContents(List.of(scope), true);
		while (contents.hasNext()) {
			if (contents.next() instanceof EObject candidate && candidate != object && type.isInstance(candidate)) {
				found.add(candidate);
			}
		}
		return found;
	}

	private static boolean isString(EDataType type) {
		return type.getInstanceClass() == String.class;
	}

	private static String describe(EDataType type) {
		Class<?> instance = type.getInstanceClass();
		if (instance == int.class || instance == Integer.class || instance == long.class || instance == Long.class
				|| instance == short.class || instance == Short.class || instance == byte.class
				|| instance == Byte.class || instance == BigInteger.class) {
			return "a whole number";
		}
		if (instance == double.class || instance == Double.class || instance == float.class
				|| instance == Float.class || instance == BigDecimal.class) {
			return "a number";
		}
		if (instance == Date.class) {
			return "a date";
		}
		return "a valid " + DisplayNames.name(type).toLowerCase(java.util.Locale.ROOT);
	}
}

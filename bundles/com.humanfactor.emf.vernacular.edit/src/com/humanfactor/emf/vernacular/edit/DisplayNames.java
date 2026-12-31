/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit;

import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;
import java.util.MissingResourceException;
import java.util.Optional;
import java.util.WeakHashMap;

import org.eclipse.emf.common.notify.impl.AdapterImpl;
import org.eclipse.emf.common.util.Enumerator;
import org.eclipse.emf.common.util.ResourceLocator;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EEnumLiteral;
import org.eclipse.emf.ecore.ENamedElement;
import org.eclipse.emf.ecore.EOperation;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EParameter;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.impl.EPackageImpl;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.edit.provider.ComposedAdapterFactory;
import org.eclipse.emf.edit.provider.IItemLabelProvider;
import org.eclipse.emf.edit.provider.ItemProviderAdapter;
import com.humanfactor.emf.vernacular.edit.file.FileSettings;

/**
 * The names users see for classes, features and enumeration values, and
 * their descriptions.
 * <p>
 * A name comes from code ({@link #setName}, or {@link Presentation#name}),
 * then from the Vernacular model files registered on the model's package,
 * then from a generated item provider's strings ({@code plugin.properties}),
 * and last from the identifier itself, humanized as
 * {@link Presentation#humanize} does; an enumeration value falls back to its
 * literal. Names set in code apply to the package, so every view of it shows
 * them.
 * <p>
 * Group nodes show a class's plural, wizards and New Child menus its
 * singular name.
 */
public final class DisplayNames {

	private static final Map<EPackage, Optional<ResourceLocator>> LOCATORS = new WeakHashMap<>();

	private DisplayNames() {
	}

	/** The name shown for a class, feature, enumeration value or data type. */
	public static String name(ENamedElement element) {
		String name = explicitName(element);
		if (name == null) {
			name = generated(element, "");
		}
		if (name == null) {
			name = element instanceof EEnumLiteral literal ? literal.getLiteral() : Presentation.humanize(element.getName());
		}
		return name;
	}

	/** The plural name shown for a class: its own, else its singular name. */
	public static String plural(EClass eClass) {
		String plural = explicitPlural(eClass);
		return plural != null ? plural : name(eClass);
	}

	/**
	 * A class's, feature's or enumeration value's description, or {@code null}
	 * if nothing describes it.
	 */
	public static String description(ENamedElement element) {
		String description = explicitDescription(element);
		if (description == null && element instanceof EStructuralFeature) {
			description = generated(element, "description");
		}
		return description;
	}

	/**
	 * The description code or a Vernacular model file gives an element, or
	 * {@code null} if neither does.
	 */
	public static String explicitDescription(ENamedElement element) {
		CodeNames code = CodeNames.of(element, false);
		String description = code != null ? code.descriptions.get(element) : null;
		if (description == null) {
			FileSettings settings = FileSettings.of(element);
			description = settings != null ? settings.getDescription(element) : null;
		}
		return description;
	}

	/**
	 * The name shown for an enumeration value of a feature or data type,
	 * given as EMF stores it: an {@link EEnumLiteral} or a generated
	 * {@link Enumerator}. Returns {@code null} for any other value.
	 */
	public static String enumerator(EEnum eEnum, Object value) {
		EEnumLiteral literal = literal(eEnum, value);
		return literal != null ? name(literal) : null;
	}

	/**
	 * The name code or a Vernacular model file gives an enumeration value, or
	 * {@code null}: for views that otherwise keep their own text.
	 */
	public static String explicitEnumerator(EEnum eEnum, Object value) {
		EEnumLiteral literal = literal(eEnum, value);
		return literal != null ? explicitName(literal) : null;
	}

	private static EEnumLiteral literal(EEnum eEnum, Object value) {
		if (value instanceof EEnumLiteral literal) {
			return literal;
		}
		return eEnum != null && value instanceof Enumerator enumerator ? eEnum.getEEnumLiteral(enumerator.getName())
				: null;
	}

	/**
	 * The default label of a reference's group node: the reference's own name
	 * from code or a file, else the plural that code or a file gives its type,
	 * else the reference's name from generated strings or humanized.
	 */
	public static String groupLabel(EReference reference) {
		String label = explicitName(reference);
		if (label == null) {
			label = explicitPlural(reference.getEReferenceType());
		}
		return label != null ? label : name(reference);
	}

	/**
	 * The name code or a Vernacular model file gives an element, or
	 * {@code null} if neither does: for views whose own text, such as a
	 * generated item provider's, should otherwise stay.
	 */
	public static String explicitName(ENamedElement element) {
		CodeNames code = CodeNames.of(element, false);
		String name = code != null ? code.names.get(element) : null;
		if (name == null) {
			FileSettings settings = FileSettings.of(element);
			name = settings != null ? settings.getName(element) : null;
		}
		return name;
	}

	private static String explicitPlural(EClass eClass) {
		CodeNames code = CodeNames.of(eClass, false);
		String plural = code != null ? code.plurals.get(eClass) : null;
		if (plural == null) {
			FileSettings settings = FileSettings.of(eClass);
			plural = settings != null ? settings.getPlural(eClass) : null;
		}
		return plural;
	}

	/**
	 * Sets the name shown for a class, feature, enumeration value, operation,
	 * such as on the object action that runs it, or operation's parameter;
	 * {@code null} removes it.
	 */
	public static void setName(ENamedElement element, String name) {
		put(CodeNames.of(element, true).names, element, name);
	}

	/** Sets the plural name shown for a class; {@code null} removes it. */
	public static void setPlural(EClass eClass, String plural) {
		put(CodeNames.of(eClass, true).plurals, eClass, plural);
	}

	/** Sets the description of a class, feature or enumeration value; {@code null} removes it. */
	public static void setDescription(ENamedElement element, String description) {
		put(CodeNames.of(element, true).descriptions, element, description);
	}

	private static <K> void put(Map<K, String> map, K key, String text) {
		if (text == null || text.isBlank()) {
			map.remove(key);
		} else {
			map.put(key, text.strip());
		}
	}

	/**
	 * A generated item provider's string for an element, or {@code null}: the
	 * type text of a class, a feature's text or its description, or an
	 * enumeration value's text.
	 */
	private static String generated(ENamedElement element, String kind) {
		String key;
		EPackage ePackage;
		if (element instanceof EClass eClass) {
			key = "_UI_" + eClass.getName() + "_type";
			ePackage = eClass.getEPackage();
		} else if (element instanceof EStructuralFeature feature && feature.getEContainingClass() != null) {
			String base = "_UI_" + feature.getEContainingClass().getName() + "_" + feature.getName();
			key = kind.isEmpty() ? base + "_feature" : base + "_" + kind;
			ePackage = feature.getEContainingClass().getEPackage();
		} else if (element instanceof EEnumLiteral literal && literal.getEEnum() != null) {
			key = "_UI_" + literal.getEEnum().getName() + "_" + literal.getName() + "_literal";
			ePackage = literal.getEEnum().getEPackage();
		} else {
			return null;
		}
		ResourceLocator locator = ePackage == null ? null : locator(ePackage);
		if (locator == null) {
			return null;
		}
		try {
			return locator.getString(key);
		} catch (MissingResourceException e) {
			return null;
		}
	}

	/**
	 * The resource locator of a generated package's item providers, found
	 * through EMF's registry of item provider adapter factories. A dynamic
	 * package has none.
	 */
	private static ResourceLocator locator(EPackage ePackage) {
		if (ePackage.getClass() == EPackageImpl.class) {
			return null;
		}
		synchronized (LOCATORS) {
			return LOCATORS.computeIfAbsent(ePackage, p -> Optional.ofNullable(findLocator(p))).orElse(null);
		}
	}

	private static ResourceLocator findLocator(EPackage ePackage) {
		ComposedAdapterFactory factory = new ComposedAdapterFactory(
				ComposedAdapterFactory.Descriptor.Registry.INSTANCE);
		try {
			for (EClassifier classifier : ePackage.getEClassifiers()) {
				if (classifier instanceof EClass eClass && !eClass.isAbstract() && !eClass.isInterface()) {
					EObject sample;
					try {
						sample = EcoreUtil.create(eClass);
					} catch (RuntimeException e) {
						continue;
					}
					try {
						if (factory.adapt(sample, IItemLabelProvider.class) instanceof ItemProviderAdapter adapter) {
							return resourceLocator(adapter);
						}
					} finally {
						sample.eAdapters().clear();
					}
				}
			}
			return null;
		} finally {
			factory.dispose();
		}
	}

	/**
	 * Calls {@link ItemProviderAdapter}'s protected {@code getResourceLocator()},
	 * which generated item providers override to return their plug-in's strings.
	 */
	private static ResourceLocator resourceLocator(ItemProviderAdapter adapter) {
		try {
			Method method = ItemProviderAdapter.class.getDeclaredMethod("getResourceLocator");
			method.setAccessible(true);
			return method.invoke(adapter) instanceof ResourceLocator locator ? locator : null;
		} catch (ReflectiveOperationException | RuntimeException e) {
			return null;
		}
	}

	/** Names set in code, kept on the package they describe. */
	private static final class CodeNames extends AdapterImpl {
		final Map<ENamedElement, String> names = new HashMap<>();
		final Map<EClass, String> plurals = new HashMap<>();
		final Map<ENamedElement, String> descriptions = new HashMap<>();

		static CodeNames of(ENamedElement element, boolean create) {
			EPackage ePackage = packageOf(element);
			if (ePackage == null) {
				if (create) {
					throw new IllegalArgumentException(element.getName() + " belongs to no package");
				}
				return null;
			}
			synchronized (ePackage) {
				for (Object adapter : ePackage.eAdapters()) {
					if (adapter instanceof CodeNames names) {
						return names;
					}
				}
				if (!create) {
					return null;
				}
				CodeNames names = new CodeNames();
				ePackage.eAdapters().add(names);
				return names;
			}
		}

		private static EPackage packageOf(ENamedElement element) {
			if (element instanceof EClassifier classifier) {
				return classifier.getEPackage();
			}
			if (element instanceof EStructuralFeature feature && feature.getEContainingClass() != null) {
				return feature.getEContainingClass().getEPackage();
			}
			if (element instanceof EOperation operation && operation.getEContainingClass() != null) {
				return operation.getEContainingClass().getEPackage();
			}
			if (element instanceof EParameter parameter && parameter.getEOperation() != null) {
				return packageOf(parameter.getEOperation());
			}
			if (element instanceof EEnumLiteral literal && literal.getEEnum() != null) {
				return literal.getEEnum().getEPackage();
			}
			return null;
		}

		@Override
		public boolean isAdapterForType(Object type) {
			return type == CodeNames.class;
		}
	}
}

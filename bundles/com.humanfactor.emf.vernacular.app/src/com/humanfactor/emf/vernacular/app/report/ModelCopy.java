/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.app.report;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.UnaryOperator;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.impl.ResourceSetImpl;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.ecore.util.FeatureMapUtil;
import org.eclipse.emf.ecore.xmi.XMLResource;

import com.humanfactor.emf.vernacular.edit.Presentation;

/**
 * A copy of a model to look into a problem with, as a file. The values of
 * {@linkplain Presentation#isPrivate private} features can be replaced by
 * invented ones of the same kind, the same one everywhere: a text keeps its
 * length, and a date its year. The model itself isn't changed. Someone who
 * knows the people may still recognize them by what isn't private.
 */
public final class ModelCopy {

	private final EObject root;
	private final Presentation presentation;
	private final Set<EStructuralFeature> neverCopied = new HashSet<>();
	private final Set<EStructuralFeature> notWithInvented = new HashSet<>();
	private UnaryOperator<String> filter = UnaryOperator.identity();

	private ModelCopy(EObject root, Presentation presentation) {
		this.root = Objects.requireNonNull(root, "root");
		this.presentation = Objects.requireNonNull(presentation, "presentation");
	}

	/** A copy of an object and all it contains. References to anything else are left out. */
	public static ModelCopy of(EObject root, Presentation presentation) {
		return new ModelCopy(root, presentation);
	}

	/** Leaves features out of every copy, such as a password. */
	public ModelCopy leaveOut(EStructuralFeature... features) {
		neverCopied.addAll(List.of(features));
		return this;
	}

	/**
	 * Leaves features out of a copy with invented values, such as one that has a
	 * file in it: values in a form that can't be read here can't be replaced.
	 */
	public ModelCopy leaveOutOfInvented(EStructuralFeature... features) {
		notWithInvented.addAll(List.of(features));
		return this;
	}

	/** Changes every text in every copy, such as to take out sign-ins. */
	public ModelCopy filter(UnaryOperator<String> texts) {
		filter = Objects.requireNonNull(texts, "texts");
		return this;
	}

	/** The copy itself, in no resource. Call it on the thread the model changes on. */
	public EObject copy(boolean invented) {
		return copy(invented, new HashMap<>());
	}

	/**
	 * The copy as a file.
	 *
	 * @param invented whether private values are replaced
	 * @param uri      a name with the extension the application's models are saved with; nothing is written there
	 */
	public byte[] toBytes(boolean invented, URI uri) throws IOException {
		Map<EObject, EObject> copies = new HashMap<>();
		EObject copy = copy(invented, copies);
		Resource resource = new ResourceSetImpl().createResource(uri);
		if (resource == null) {
			throw new IOException("There is no way to save a ." + uri.fileExtension() + " file");
		}
		resource.getContents().add(copy);
		if (root.eResource() instanceof XMLResource from && resource instanceof XMLResource to) {
			copies.forEach((original, made) -> {
				String id = from.getID(original);
				if (id != null) {
					to.setID(made, id);
				}
			});
		}
		ByteArrayOutputStream bytes = new ByteArrayOutputStream();
		resource.save(bytes, Map.of());
		return bytes.toByteArray();
	}

	private EObject copy(boolean invented, Map<EObject, EObject> copies) {
		EcoreUtil.Copier copier = new EcoreUtil.Copier(true, false);
		EObject copy = copier.copy(root);
		copier.copyReferences();
		copies.putAll(copier);
		InventedValues values = new InventedValues();
		if (invented) {
			invent(copy, values, false);
		}
		PrivateValues known = invented ? PrivateValues.of(List.of(root), presentation) : PrivateValues.NONE;
		for (EObject each : copier.values()) {
			clean(each, invented, text -> filter.apply(known.replaceIn(text, whole -> {
				// One word, such as a last name, can be a town's or a club's too.
				return whole.chars().allMatch(Character::isLetterOrDigit) ? null : values.madeFor(whole);
			})));
		}
		return copy;
	}

	/** Replaces the private values of an object and all it contains. */
	private void invent(EObject object, InventedValues values, boolean all) {
		for (EStructuralFeature feature : object.eClass().getEAllStructuralFeatures()) {
			boolean isPrivate = all || presentation.isPrivate(feature);
			if (feature instanceof EReference reference) {
				if (reference.isContainment() && !reference.isDerived()) {
					for (Object child : each(object, reference)) {
						invent((EObject) child, values, isPrivate);
					}
				} else if (presentation.isPrivate(feature) && isKept(feature)) {
					object.eUnset(feature);
				}
			} else if (isPrivate && isKept(feature) && object.eIsSet(feature)) {
				if (FeatureMapUtil.isFeatureMap(feature)) {
					object.eUnset(feature);
				} else {
					replace(object, (EAttribute) feature, value -> values.inventFor(((EAttribute) feature).getEAttributeType(), value));
				}
			}
		}
	}

	private void clean(EObject object, boolean invented, UnaryOperator<String> texts) {
		for (EStructuralFeature feature : object.eClass().getEAllStructuralFeatures()) {
			if (!isKept(feature)) {
				continue;
			}
			if (neverCopied.contains(feature) || invented && notWithInvented.contains(feature)) {
				object.eUnset(feature);
			} else if (feature instanceof EAttribute attribute && !FeatureMapUtil.isFeatureMap(feature)
					&& attribute.getEAttributeType().getInstanceClass() == String.class && object.eIsSet(feature)) {
				replace(object, attribute, value -> value == null ? null : texts.apply((String) value));
			}
		}
	}

	private static void replace(EObject object, EAttribute attribute, UnaryOperator<Object> other) {
		if (attribute.isMany()) {
			List<Object> made = new ArrayList<>();
			for (Object value : each(object, attribute)) {
				Object with = value == null ? null : other.apply(value);
				if (with != null) {
					made.add(with);
				}
			}
			object.eSet(attribute, made);
			return;
		}
		Object value = object.eGet(attribute);
		Object with = value == null ? null : other.apply(value);
		if (with == null) {
			object.eUnset(attribute);
		} else if (!with.equals(value)) {
			object.eSet(attribute, with);
		}
	}

	private static boolean isKept(EStructuralFeature feature) {
		return feature.isChangeable() && !feature.isDerived() && !feature.isTransient();
	}

	private static List<Object> each(EObject object, EStructuralFeature feature) {
		Object value = object.eGet(feature);
		return value == null ? List.of() : value instanceof Collection<?> many ? new ArrayList<>(many) : List.of(value);
	}
}

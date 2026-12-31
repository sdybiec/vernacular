/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.validation.edit;

import java.util.Objects;

import org.eclipse.emf.common.notify.AdapterFactory;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.edit.provider.IItemLabelProvider;
import org.eclipse.emf.edit.provider.IItemPropertyDescriptor;
import org.eclipse.emf.edit.provider.IItemPropertySource;
import com.humanfactor.emf.vernacular.edit.DisplayNames;
import com.humanfactor.emf.vernacular.validation.Labels;

/**
 * {@link Labels} taken from item providers, so problem messages use the same
 * words as the navigator and property sheet: an object's label is its item
 * provider text, and a feature's label is its property descriptor's display
 * name, unless code or a Vernacular model file names the feature
 * ({@link DisplayNames}). Falls back to another {@link Labels} where an item
 * provider has nothing to say.
 */
public class ItemProviderLabels implements Labels {

	private final AdapterFactory adapterFactory;
	private final Labels fallback;

	public ItemProviderLabels(AdapterFactory adapterFactory) {
		this(adapterFactory, Labels.DEFAULT);
	}

	public ItemProviderLabels(AdapterFactory adapterFactory, Labels fallback) {
		this.adapterFactory = Objects.requireNonNull(adapterFactory, "adapterFactory");
		this.fallback = Objects.requireNonNull(fallback, "fallback");
	}

	@Override
	public String objectLabel(EObject object) {
		if (object != null
				&& adapterFactory.adapt(object, IItemLabelProvider.class) instanceof IItemLabelProvider provider) {
			String text = provider.getText(object);
			if (text != null && !text.isBlank()) {
				return text;
			}
			String className = DisplayNames.explicitName(object.eClass());
			if (className != null) {
				return className;
			}
		}
		return fallback.objectLabel(object);
	}

	@Override
	public String featureLabel(EObject owner, EStructuralFeature feature) {
		String explicit = feature == null ? null : DisplayNames.explicitName(feature);
		if (explicit != null) {
			return explicit;
		}
		if (owner != null
				&& adapterFactory.adapt(owner, IItemPropertySource.class) instanceof IItemPropertySource source) {
			var descriptors = source.getPropertyDescriptors(owner);
			if (descriptors != null) {
				for (IItemPropertyDescriptor descriptor : descriptors) {
					if (descriptor.getFeature(owner) == feature) {
						String name = descriptor.getDisplayName(owner);
						if (name != null && !name.isBlank()) {
							return name;
						}
					}
				}
			}
		}
		return feature != null && fallback == Labels.DEFAULT ? DisplayNames.name(feature)
				: fallback.featureLabel(owner, feature);
	}
}

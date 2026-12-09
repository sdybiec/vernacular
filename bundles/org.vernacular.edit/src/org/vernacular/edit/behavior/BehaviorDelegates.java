/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.vernacular.edit.behavior;

import java.util.Collection;
import java.util.Map;
import java.util.Objects;
import java.util.WeakHashMap;

import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.InternalEObject;
import org.eclipse.emf.ecore.util.BasicSettingDelegate;
import org.eclipse.emf.ecore.util.EcoreEList;

/**
 * EMF's setting delegate factory for {@value #URI}, registered with EMF by the
 * bundle, so a generated model's Ecore can declare it. Its delegates compute a
 * feature with the {@link Behavior} last installed for it. Applications use
 * {@link Behavior}, not this class.
 */
public final class BehaviorDelegates implements EStructuralFeature.Internal.SettingDelegate.Factory {

	/** The delegate URI. */
	public static final String URI = "http://www.vernacular.org/behavior";

	private static final Map<EStructuralFeature, Behavior> INSTALLED = new WeakHashMap<>();

	static {
		EStructuralFeature.Internal.SettingDelegate.Factory.Registry.INSTANCE.putIfAbsent(URI, new BehaviorDelegates());
	}

	/** For EMF's registry. */
	public BehaviorDelegates() {
	}

	@Override
	public EStructuralFeature.Internal.SettingDelegate createSettingDelegate(EStructuralFeature feature) {
		return new Delegate(feature);
	}

	static synchronized void register(EStructuralFeature feature, Behavior behavior) {
		INSTALLED.put(feature, behavior);
	}

	static synchronized Behavior installed(EStructuralFeature feature) {
		return INSTALLED.get(feature);
	}

	/** Gives a dynamic model's feature its delegate. */
	static void installDirectly(EStructuralFeature feature) {
		EStructuralFeature.Internal internal = (EStructuralFeature.Internal) feature;
		if (!(internal.getSettingDelegate() instanceof Delegate)) {
			internal.setSettingDelegate(new Delegate(feature));
		}
	}

	/** Computes a feature with the behavior installed for it. */
	private static final class Delegate extends BasicSettingDelegate.Stateless {

		Delegate(EStructuralFeature feature) {
			super(feature);
		}

		@Override
		protected Object get(InternalEObject owner, boolean resolve, boolean coreType) {
			Behavior behavior = installed(eStructuralFeature);
			if (behavior == null) {
				throw new IllegalStateException(
						"No behavior is installed for " + Behavior.name(eStructuralFeature));
			}
			Object value = behavior.value(owner, eStructuralFeature);
			if (!eStructuralFeature.isMany()) {
				return value;
			}
			Object[] values = value == null ? new Object[0] : ((Collection<?>) value).toArray();
			return new EcoreEList.UnmodifiableEList<>(owner, eStructuralFeature, values.length, values);
		}

		@Override
		protected boolean isSet(InternalEObject owner) {
			Object value = get(owner, false, false);
			return eStructuralFeature.isMany() ? !((Collection<?>) value).isEmpty()
					: !Objects.equals(value, eStructuralFeature.getDefaultValue());
		}
	}
}

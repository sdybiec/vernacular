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

import java.lang.reflect.InvocationTargetException;
import java.util.Collection;
import java.util.Map;
import java.util.Objects;
import java.util.WeakHashMap;

import org.eclipse.emf.common.util.EList;
import org.eclipse.emf.ecore.EOperation;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.InternalEObject;
import org.eclipse.emf.ecore.util.BasicSettingDelegate;
import org.eclipse.emf.ecore.util.EcoreEList;

/**
 * EMF's setting and invocation delegate factory for {@value #URI}, registered
 * with EMF by the bundle, so a generated model's Ecore can declare it. Its
 * delegates compute a feature, or run an operation, with the {@link Behavior}
 * last installed for it. Applications use {@link Behavior}, not this class.
 */
public final class BehaviorDelegates
		implements EStructuralFeature.Internal.SettingDelegate.Factory, EOperation.Internal.InvocationDelegate.Factory {

	/** The delegate URI. */
	public static final String URI = "http://www.vernacular.org/behavior";

	private static final Map<Object, Behavior> INSTALLED = new WeakHashMap<>();

	static {
		BehaviorDelegates factory = new BehaviorDelegates();
		EStructuralFeature.Internal.SettingDelegate.Factory.Registry.INSTANCE.putIfAbsent(URI, factory);
		EOperation.Internal.InvocationDelegate.Factory.Registry.INSTANCE.putIfAbsent(URI, factory);
	}

	/** For EMF's registry. */
	public BehaviorDelegates() {
	}

	@Override
	public EStructuralFeature.Internal.SettingDelegate createSettingDelegate(EStructuralFeature feature) {
		return new Delegate(feature);
	}

	@Override
	public EOperation.Internal.InvocationDelegate createInvocationDelegate(EOperation operation) {
		return new Invoker(operation);
	}

	static synchronized void register(Object featureOrOperation, Behavior behavior) {
		INSTALLED.put(featureOrOperation, behavior);
	}

	static synchronized Behavior installed(Object featureOrOperation) {
		return INSTALLED.get(featureOrOperation);
	}

	/** Gives a dynamic model's operation its delegate. */
	static void installDirectly(EOperation operation) {
		EOperation.Internal internal = (EOperation.Internal) operation;
		if (!(internal.getInvocationDelegate() instanceof Invoker)) {
			internal.setInvocationDelegate(new Invoker(operation));
		}
	}

	/** Runs an operation with the behavior installed for it. */
	private static final class Invoker implements EOperation.Internal.InvocationDelegate {

		private final EOperation operation;

		Invoker(EOperation operation) {
			this.operation = operation;
		}

		@Override
		public Object dynamicInvoke(InternalEObject target, EList<?> arguments) throws InvocationTargetException {
			Behavior behavior = installed(operation);
			if (behavior == null) {
				throw new IllegalStateException("No behavior is installed for " + Behavior.name(operation));
			}
			try {
				return behavior.invoke(target, operation, arguments);
			} catch (RuntimeException e) {
				throw new InvocationTargetException(e);
			}
		}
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

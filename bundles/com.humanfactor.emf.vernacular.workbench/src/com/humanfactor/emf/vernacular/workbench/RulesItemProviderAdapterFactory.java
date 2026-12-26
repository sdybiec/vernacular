/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.workbench;

import java.util.Collection;
import java.util.List;

import org.eclipse.emf.common.notify.Adapter;
import org.eclipse.emf.common.notify.Notification;
import org.eclipse.emf.common.notify.Notifier;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.edit.provider.ReflectiveItemProvider;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.eclipse.emf.edit.provider.ViewerNotification;

import com.humanfactor.emf.vernacular.workbench.rules.Rule;
import com.humanfactor.emf.vernacular.workbench.rules.RuledElement;
import com.humanfactor.emf.vernacular.workbench.rules.RulesPackage;

/**
 * Item providers for validation rules as objects. A class or feature offers the
 * kinds of rule it can have and doesn't yet; the model itself is fixed.
 */
public class RulesItemProviderAdapterFactory extends ReflectiveItemProviderAdapterFactory {

	private static final RulesPackage R = RulesPackage.eINSTANCE;

	private static final List<EStructuralFeature> CHILDREN = List.of(R.getRuledPackage_Types(),
			R.getRuledPackage_Packages(), R.getRuledElement_Rules(), R.getRuledFeature_KeyPolicy(),
			R.getRuledElement_Others(), R.getKeyPolicy_Others(), R.getRuledClass_Features());

	public RulesItemProviderAdapterFactory() {
		reflectiveItemProviderAdapter = new Provider(this);
	}

	@Override
	public boolean isFactoryForType(Object type) {
		return type == R || supportedTypes.contains(type);
	}

	@Override
	public Object adapt(Object object, Object type) {
		return object instanceof EObject eObject && eObject.eClass().getEPackage() == R ? super.adapt(object, type) : null;
	}

	@Override
	public Adapter adapt(Notifier notifier, Object type) {
		return notifier instanceof EObject eObject && eObject.eClass().getEPackage() == R ? super.adapt(notifier, type)
				: null;
	}

	private static final class Provider extends ReflectiveItemProvider {

		Provider(RulesItemProviderAdapterFactory adapterFactory) {
			super(adapterFactory);
		}

		@Override
		public Collection<? extends EStructuralFeature> getChildrenFeatures(Object object) {
			return CHILDREN.stream()
					.filter(feature -> feature.getEContainingClass().isSuperTypeOf(((EObject) object).eClass())).toList();
		}

		@Override
		protected void collectNewChildDescriptors(Collection<Object> newChildDescriptors, Object object) {
			if (object instanceof RuledElement element) {
				RulesDesign.newKinds(element).forEach(kind -> newChildDescriptors
						.add(createChildParameter(
								kind == R.getKeyPolicy() ? R.getRuledFeature_KeyPolicy() : R.getRuledElement_Rules(),
								EcoreUtil.create(kind))));
			}
		}

		@Override
		public void notifyChanged(Notification notification) {
			if (!notification.isTouch()) {
				fireNotifyChanged(new ViewerNotification(notification, notification.getNotifier(),
						CHILDREN.contains(notification.getFeature()), true));
				if (notification.getNotifier() instanceof Rule rule && rule.eContainer() != null) {
					// Its label has the rule in short. A path can't say so, since each kind of rule has attributes of its own.
					fireNotifyChanged(new ViewerNotification(notification, rule.eContainer(), false, true));
				}
			}
		}
	}
}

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

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import org.eclipse.emf.common.notify.Adapter;
import org.eclipse.emf.common.notify.Notification;
import org.eclipse.emf.common.notify.Notifier;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.edit.provider.ReflectiveItemProvider;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.eclipse.emf.edit.provider.ViewerNotification;

import com.humanfactor.emf.vernacular.workbench.design.DesignPackage;

/**
 * Item providers for the design-time objects. In a tree, a class has its
 * entries in the file and then its features below it, although the entries
 * are held by the file; nothing can be created below them, since they are the
 * model's own.
 */
public class DesignItemProviderAdapterFactory extends ReflectiveItemProviderAdapterFactory {

	private static final DesignPackage D = DesignPackage.eINSTANCE;

	private static final List<EStructuralFeature> CHILDREN = List.of(D.getDomainPackage_Types(),
			D.getApplication_Packages(), D.getDomainPackage_Preferences(), D.getDomainPackage_Unresolved(),
			D.getDomainElement_Entries(), D.getDomainClass_Features());

	public DesignItemProviderAdapterFactory() {
		reflectiveItemProviderAdapter = new Provider(this);
	}

	@Override
	public boolean isFactoryForType(Object type) {
		return type == D || supportedTypes.contains(type);
	}

	@Override
	public Object adapt(Object object, Object type) {
		return object instanceof EObject eObject && eObject.eClass().getEPackage() == D ? super.adapt(object, type) : null;
	}

	@Override
	public Adapter adapt(Notifier notifier, Object type) {
		return notifier instanceof EObject eObject && eObject.eClass().getEPackage() == D ? super.adapt(notifier, type)
				: null;
	}

	private static final class Provider extends ReflectiveItemProvider {

		Provider(DesignItemProviderAdapterFactory adapterFactory) {
			super(adapterFactory);
		}

		@Override
		public Collection<? extends EStructuralFeature> getChildrenFeatures(Object object) {
			return CHILDREN.stream()
					.filter(feature -> feature.getEContainingClass().isSuperTypeOf(((EObject) object).eClass())).toList();
		}

		/** Entries are shown as they are: they can be edited here as anywhere else. */
		@Override
		protected boolean isWrappingNeeded(Object object) {
			return false;
		}

		@Override
		protected void collectNewChildDescriptors(Collection<Object> newChildDescriptors, Object object) {
			// The model has what it has.
		}

		@Override
		public void notifyChanged(Notification notification) {
			if (notification.isTouch()) {
				return;
			}
			boolean children = CHILDREN.contains(notification.getFeature());
			fireNotifyChanged(new ViewerNotification(notification, notification.getNotifier(), children, true));
			EObject changed = (EObject) notification.getNotifier();
			if (notification.getFeature() == D.getDomainElement_Entries() && D.getDomainFeature().isInstance(changed)) {
				// Its class's entries hold it too, and a tree may show it only once.
				fireNotifyChanged(new ViewerNotification(notification, changed.eContainer(), true, false));
			}
		}

		@Override
		public Collection<?> getChildren(Object object) {
			return new ArrayList<>(super.getChildren(object));
		}
	}
}

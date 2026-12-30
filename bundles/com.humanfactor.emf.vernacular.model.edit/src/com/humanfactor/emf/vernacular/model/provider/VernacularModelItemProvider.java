/**
 * Copyright (c) 2026 Vernacular contributors.
 * 
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0.
 * 
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.model.provider;


import java.util.Collection;
import java.util.List;

import org.eclipse.emf.common.notify.AdapterFactory;
import org.eclipse.emf.common.notify.Notification;

import org.eclipse.emf.common.util.ResourceLocator;

import org.eclipse.emf.ecore.EStructuralFeature;

import org.eclipse.emf.edit.provider.ComposeableAdapterFactory;
import org.eclipse.emf.edit.provider.IEditingDomainItemProvider;
import org.eclipse.emf.edit.provider.IItemLabelProvider;
import org.eclipse.emf.edit.provider.IItemPropertyDescriptor;
import org.eclipse.emf.edit.provider.IItemPropertySource;
import org.eclipse.emf.edit.provider.IStructuredItemContentProvider;
import org.eclipse.emf.edit.provider.ITreeItemContentProvider;
import org.eclipse.emf.edit.provider.ItemPropertyDescriptor;
import org.eclipse.emf.edit.provider.ItemProviderAdapter;
import org.eclipse.emf.edit.provider.ViewerNotification;

import com.humanfactor.emf.vernacular.model.VernacularFactory;
import com.humanfactor.emf.vernacular.model.VernacularModel;
import com.humanfactor.emf.vernacular.model.VernacularPackage;

/**
 * This is the item provider adapter for a {@link com.humanfactor.emf.vernacular.model.VernacularModel} object.
 * <!-- begin-user-doc -->
 * <!-- end-user-doc -->
 * @generated
 */
public class VernacularModelItemProvider 
	extends ItemProviderAdapter
	implements
		IEditingDomainItemProvider,
		IStructuredItemContentProvider,
		ITreeItemContentProvider,
		IItemLabelProvider,
		IItemPropertySource {
	/**
	 * This constructs an instance from a factory and a notifier.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	public VernacularModelItemProvider(AdapterFactory adapterFactory) {
		super(adapterFactory);
	}

	/**
	 * This returns the property descriptors for the adapted class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public List<IItemPropertyDescriptor> getPropertyDescriptors(Object object) {
		if (itemPropertyDescriptors == null) {
			super.getPropertyDescriptors(object);

			addPackageURIPropertyDescriptor(object);
			addModelVersionPropertyDescriptor(object);
		}
		return itemPropertyDescriptors;
	}

	/**
	 * This adds a property descriptor for the Package URI feature.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	protected void addPackageURIPropertyDescriptor(Object object) {
		itemPropertyDescriptors.add
			(createItemPropertyDescriptor
				(((ComposeableAdapterFactory)adapterFactory).getRootAdapterFactory(),
				 getResourceLocator(),
				 getString("_UI_VernacularModel_packageURI_feature"),
				 getString("_UI_PropertyDescriptor_description", "_UI_VernacularModel_packageURI_feature", "_UI_VernacularModel_type"),
				 VernacularPackage.Literals.VERNACULAR_MODEL__PACKAGE_URI,
				 true,
				 false,
				 false,
				 ItemPropertyDescriptor.GENERIC_VALUE_IMAGE,
				 null,
				 null));
	}

	/**
	 * This adds a property descriptor for the Model Version feature.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	protected void addModelVersionPropertyDescriptor(Object object) {
		itemPropertyDescriptors.add
			(createItemPropertyDescriptor
				(((ComposeableAdapterFactory)adapterFactory).getRootAdapterFactory(),
				 getResourceLocator(),
				 getString("_UI_VernacularModel_modelVersion_feature"),
				 getString("_UI_PropertyDescriptor_description", "_UI_VernacularModel_modelVersion_feature", "_UI_VernacularModel_type"),
				 VernacularPackage.Literals.VERNACULAR_MODEL__MODEL_VERSION,
				 true,
				 false,
				 false,
				 ItemPropertyDescriptor.GENERIC_VALUE_IMAGE,
				 null,
				 null));
	}

	/**
	 * This specifies how to implement {@link #getChildren} and is used to deduce an appropriate feature for an
	 * {@link org.eclipse.emf.edit.command.AddCommand}, {@link org.eclipse.emf.edit.command.RemoveCommand} or
	 * {@link org.eclipse.emf.edit.command.MoveCommand} in {@link #createCommand}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public Collection<? extends EStructuralFeature> getChildrenFeatures(Object object) {
		if (childrenFeatures == null) {
			super.getChildrenFeatures(object);
			childrenFeatures.add(VernacularPackage.Literals.VERNACULAR_MODEL__LANGUAGE);
			childrenFeatures.add(VernacularPackage.Literals.VERNACULAR_MODEL__ENUMS);
			childrenFeatures.add(VernacularPackage.Literals.VERNACULAR_MODEL__ICONS);
			childrenFeatures.add(VernacularPackage.Literals.VERNACULAR_MODEL__NAVIGATION);
			childrenFeatures.add(VernacularPackage.Literals.VERNACULAR_MODEL__FORMS);
			childrenFeatures.add(VernacularPackage.Literals.VERNACULAR_MODEL__TABLES);
			childrenFeatures.add(VernacularPackage.Literals.VERNACULAR_MODEL__DIAGRAMS);
			childrenFeatures.add(VernacularPackage.Literals.VERNACULAR_MODEL__ACTIONS);
			childrenFeatures.add(VernacularPackage.Literals.VERNACULAR_MODEL__PRIVACY);
			childrenFeatures.add(VernacularPackage.Literals.VERNACULAR_MODEL__PREFERENCES);
			childrenFeatures.add(VernacularPackage.Literals.VERNACULAR_MODEL__PALETTE);
		}
		return childrenFeatures;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	protected EStructuralFeature getChildFeature(Object object, Object child) {
		// Check the type of the specified child object and return the proper feature to use for
		// adding (see {@link AddCommand}) it as a child.

		return super.getChildFeature(object, child);
	}

	/**
	 * This returns VernacularModel.gif.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public Object getImage(Object object) {
		return overlayImage(object, getResourceLocator().getImage("full/obj16/VernacularModel"));
	}

	/**
	 * This returns the label text for the adapted class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public String getText(Object object) {
		String label = ((VernacularModel)object).getPackageURI();
		return label == null || label.length() == 0 ?
			getString("_UI_VernacularModel_type") :
			getString("_UI_VernacularModel_type") + " " + label;
	}


	/**
	 * This handles model notifications by calling {@link #updateChildren} to update any cached
	 * children and by creating a viewer notification, which it passes to {@link #fireNotifyChanged}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void notifyChanged(Notification notification) {
		updateChildren(notification);

		switch (notification.getFeatureID(VernacularModel.class)) {
			case VernacularPackage.VERNACULAR_MODEL__PACKAGE_URI:
			case VernacularPackage.VERNACULAR_MODEL__MODEL_VERSION:
				fireNotifyChanged(new ViewerNotification(notification, notification.getNotifier(), false, true));
				return;
			case VernacularPackage.VERNACULAR_MODEL__LANGUAGE:
			case VernacularPackage.VERNACULAR_MODEL__ENUMS:
			case VernacularPackage.VERNACULAR_MODEL__ICONS:
			case VernacularPackage.VERNACULAR_MODEL__NAVIGATION:
			case VernacularPackage.VERNACULAR_MODEL__FORMS:
			case VernacularPackage.VERNACULAR_MODEL__TABLES:
			case VernacularPackage.VERNACULAR_MODEL__DIAGRAMS:
			case VernacularPackage.VERNACULAR_MODEL__ACTIONS:
			case VernacularPackage.VERNACULAR_MODEL__PRIVACY:
			case VernacularPackage.VERNACULAR_MODEL__PREFERENCES:
			case VernacularPackage.VERNACULAR_MODEL__PALETTE:
				fireNotifyChanged(new ViewerNotification(notification, notification.getNotifier(), true, false));
				return;
		}
		super.notifyChanged(notification);
	}

	/**
	 * This adds {@link org.eclipse.emf.edit.command.CommandParameter}s describing the children
	 * that can be created under this object.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	protected void collectNewChildDescriptors(Collection<Object> newChildDescriptors, Object object) {
		super.collectNewChildDescriptors(newChildDescriptors, object);

		newChildDescriptors.add
			(createChildParameter
				(VernacularPackage.Literals.VERNACULAR_MODEL__LANGUAGE,
				 VernacularFactory.eINSTANCE.createClassLanguage()));

		newChildDescriptors.add
			(createChildParameter
				(VernacularPackage.Literals.VERNACULAR_MODEL__ENUMS,
				 VernacularFactory.eINSTANCE.createEnumLanguage()));

		newChildDescriptors.add
			(createChildParameter
				(VernacularPackage.Literals.VERNACULAR_MODEL__ICONS,
				 VernacularFactory.eINSTANCE.createClassIcons()));

		newChildDescriptors.add
			(createChildParameter
				(VernacularPackage.Literals.VERNACULAR_MODEL__NAVIGATION,
				 VernacularFactory.eINSTANCE.createClassNavigation()));

		newChildDescriptors.add
			(createChildParameter
				(VernacularPackage.Literals.VERNACULAR_MODEL__FORMS,
				 VernacularFactory.eINSTANCE.createClassForms()));

		newChildDescriptors.add
			(createChildParameter
				(VernacularPackage.Literals.VERNACULAR_MODEL__TABLES,
				 VernacularFactory.eINSTANCE.createClassTables()));

		newChildDescriptors.add
			(createChildParameter
				(VernacularPackage.Literals.VERNACULAR_MODEL__DIAGRAMS,
				 VernacularFactory.eINSTANCE.createClassDiagrams()));

		newChildDescriptors.add
			(createChildParameter
				(VernacularPackage.Literals.VERNACULAR_MODEL__ACTIONS,
				 VernacularFactory.eINSTANCE.createClassActions()));

		newChildDescriptors.add
			(createChildParameter
				(VernacularPackage.Literals.VERNACULAR_MODEL__PRIVACY,
				 VernacularFactory.eINSTANCE.createClassPrivacy()));

		newChildDescriptors.add
			(createChildParameter
				(VernacularPackage.Literals.VERNACULAR_MODEL__PREFERENCES,
				 VernacularFactory.eINSTANCE.createPreferenceSettings()));

		newChildDescriptors.add
			(createChildParameter
				(VernacularPackage.Literals.VERNACULAR_MODEL__PALETTE,
				 VernacularFactory.eINSTANCE.createPalette()));
	}

	/**
	 * Return the resource locator for this item provider's resources.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public ResourceLocator getResourceLocator() {
		return VernacularEditPlugin.INSTANCE;
	}

}

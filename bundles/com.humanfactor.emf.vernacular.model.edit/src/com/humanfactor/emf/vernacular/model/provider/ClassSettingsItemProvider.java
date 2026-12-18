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

import com.humanfactor.emf.vernacular.model.ClassSettings;
import com.humanfactor.emf.vernacular.model.VernacularFactory;
import com.humanfactor.emf.vernacular.model.VernacularPackage;

/**
 * This is the item provider adapter for a {@link com.humanfactor.emf.vernacular.model.ClassSettings} object.
 * <!-- begin-user-doc -->
 * <!-- end-user-doc -->
 * @generated
 */
public class ClassSettingsItemProvider 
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
	public ClassSettingsItemProvider(AdapterFactory adapterFactory) {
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

			addNamePropertyDescriptor(object);
			addLabelPropertyDescriptor(object);
			addTooltipPropertyDescriptor(object);
			addImagePropertyDescriptor(object);
			addDisplayNamePropertyDescriptor(object);
			addPluralNamePropertyDescriptor(object);
			addDescriptionPropertyDescriptor(object);
			addHiddenPropertyDescriptor(object);
			addGroupReferencesPropertyDescriptor(object);
		}
		return itemPropertyDescriptors;
	}

	/**
	 * This adds a property descriptor for the Name feature.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	protected void addNamePropertyDescriptor(Object object) {
		itemPropertyDescriptors.add
			(createItemPropertyDescriptor
				(((ComposeableAdapterFactory)adapterFactory).getRootAdapterFactory(),
				 getResourceLocator(),
				 getString("_UI_ClassSettings_name_feature"),
				 getString("_UI_PropertyDescriptor_description", "_UI_ClassSettings_name_feature", "_UI_ClassSettings_type"),
				 VernacularPackage.Literals.CLASS_SETTINGS__NAME,
				 true,
				 false,
				 false,
				 ItemPropertyDescriptor.GENERIC_VALUE_IMAGE,
				 null,
				 null));
	}

	/**
	 * This adds a property descriptor for the Label feature.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	protected void addLabelPropertyDescriptor(Object object) {
		itemPropertyDescriptors.add
			(createItemPropertyDescriptor
				(((ComposeableAdapterFactory)adapterFactory).getRootAdapterFactory(),
				 getResourceLocator(),
				 getString("_UI_ClassSettings_label_feature"),
				 getString("_UI_PropertyDescriptor_description", "_UI_ClassSettings_label_feature", "_UI_ClassSettings_type"),
				 VernacularPackage.Literals.CLASS_SETTINGS__LABEL,
				 true,
				 false,
				 false,
				 ItemPropertyDescriptor.GENERIC_VALUE_IMAGE,
				 null,
				 null));
	}

	/**
	 * This adds a property descriptor for the Tooltip feature.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	protected void addTooltipPropertyDescriptor(Object object) {
		itemPropertyDescriptors.add
			(createItemPropertyDescriptor
				(((ComposeableAdapterFactory)adapterFactory).getRootAdapterFactory(),
				 getResourceLocator(),
				 getString("_UI_ClassSettings_tooltip_feature"),
				 getString("_UI_PropertyDescriptor_description", "_UI_ClassSettings_tooltip_feature", "_UI_ClassSettings_type"),
				 VernacularPackage.Literals.CLASS_SETTINGS__TOOLTIP,
				 true,
				 false,
				 false,
				 ItemPropertyDescriptor.GENERIC_VALUE_IMAGE,
				 null,
				 null));
	}

	/**
	 * This adds a property descriptor for the Image feature.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	protected void addImagePropertyDescriptor(Object object) {
		itemPropertyDescriptors.add
			(createItemPropertyDescriptor
				(((ComposeableAdapterFactory)adapterFactory).getRootAdapterFactory(),
				 getResourceLocator(),
				 getString("_UI_ClassSettings_image_feature"),
				 getString("_UI_PropertyDescriptor_description", "_UI_ClassSettings_image_feature", "_UI_ClassSettings_type"),
				 VernacularPackage.Literals.CLASS_SETTINGS__IMAGE,
				 true,
				 false,
				 false,
				 ItemPropertyDescriptor.GENERIC_VALUE_IMAGE,
				 null,
				 null));
	}

	/**
	 * This adds a property descriptor for the Display Name feature.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	protected void addDisplayNamePropertyDescriptor(Object object) {
		itemPropertyDescriptors.add
			(createItemPropertyDescriptor
				(((ComposeableAdapterFactory)adapterFactory).getRootAdapterFactory(),
				 getResourceLocator(),
				 getString("_UI_ClassSettings_displayName_feature"),
				 getString("_UI_PropertyDescriptor_description", "_UI_ClassSettings_displayName_feature", "_UI_ClassSettings_type"),
				 VernacularPackage.Literals.CLASS_SETTINGS__DISPLAY_NAME,
				 true,
				 false,
				 false,
				 ItemPropertyDescriptor.GENERIC_VALUE_IMAGE,
				 null,
				 null));
	}

	/**
	 * This adds a property descriptor for the Plural Name feature.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	protected void addPluralNamePropertyDescriptor(Object object) {
		itemPropertyDescriptors.add
			(createItemPropertyDescriptor
				(((ComposeableAdapterFactory)adapterFactory).getRootAdapterFactory(),
				 getResourceLocator(),
				 getString("_UI_ClassSettings_pluralName_feature"),
				 getString("_UI_PropertyDescriptor_description", "_UI_ClassSettings_pluralName_feature", "_UI_ClassSettings_type"),
				 VernacularPackage.Literals.CLASS_SETTINGS__PLURAL_NAME,
				 true,
				 false,
				 false,
				 ItemPropertyDescriptor.GENERIC_VALUE_IMAGE,
				 null,
				 null));
	}

	/**
	 * This adds a property descriptor for the Description feature.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	protected void addDescriptionPropertyDescriptor(Object object) {
		itemPropertyDescriptors.add
			(createItemPropertyDescriptor
				(((ComposeableAdapterFactory)adapterFactory).getRootAdapterFactory(),
				 getResourceLocator(),
				 getString("_UI_ClassSettings_description_feature"),
				 getString("_UI_PropertyDescriptor_description", "_UI_ClassSettings_description_feature", "_UI_ClassSettings_type"),
				 VernacularPackage.Literals.CLASS_SETTINGS__DESCRIPTION,
				 true,
				 false,
				 false,
				 ItemPropertyDescriptor.GENERIC_VALUE_IMAGE,
				 null,
				 null));
	}

	/**
	 * This adds a property descriptor for the Hidden feature.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	protected void addHiddenPropertyDescriptor(Object object) {
		itemPropertyDescriptors.add
			(createItemPropertyDescriptor
				(((ComposeableAdapterFactory)adapterFactory).getRootAdapterFactory(),
				 getResourceLocator(),
				 getString("_UI_ClassSettings_hidden_feature"),
				 getString("_UI_PropertyDescriptor_description", "_UI_ClassSettings_hidden_feature", "_UI_ClassSettings_type"),
				 VernacularPackage.Literals.CLASS_SETTINGS__HIDDEN,
				 true,
				 false,
				 false,
				 ItemPropertyDescriptor.GENERIC_VALUE_IMAGE,
				 null,
				 null));
	}

	/**
	 * This adds a property descriptor for the Group References feature.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	protected void addGroupReferencesPropertyDescriptor(Object object) {
		itemPropertyDescriptors.add
			(createItemPropertyDescriptor
				(((ComposeableAdapterFactory)adapterFactory).getRootAdapterFactory(),
				 getResourceLocator(),
				 getString("_UI_ClassSettings_groupReferences_feature"),
				 getString("_UI_PropertyDescriptor_description", "_UI_ClassSettings_groupReferences_feature", "_UI_ClassSettings_type"),
				 VernacularPackage.Literals.CLASS_SETTINGS__GROUP_REFERENCES,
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
			childrenFeatures.add(VernacularPackage.Literals.CLASS_SETTINGS__DECORATORS);
			childrenFeatures.add(VernacularPackage.Literals.CLASS_SETTINGS__FILTERS);
			childrenFeatures.add(VernacularPackage.Literals.CLASS_SETTINGS__ACTIONS);
			childrenFeatures.add(VernacularPackage.Literals.CLASS_SETTINGS__NAVIGATOR);
			childrenFeatures.add(VernacularPackage.Literals.CLASS_SETTINGS__COLUMNS);
			childrenFeatures.add(VernacularPackage.Literals.CLASS_SETTINGS__TREE_COLUMNS);
			childrenFeatures.add(VernacularPackage.Literals.CLASS_SETTINGS__WIZARD);
			childrenFeatures.add(VernacularPackage.Literals.CLASS_SETTINGS__FORM);
			childrenFeatures.add(VernacularPackage.Literals.CLASS_SETTINGS__DIAGRAMS);
			childrenFeatures.add(VernacularPackage.Literals.CLASS_SETTINGS__FEATURES);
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
	 * This returns ClassSettings.gif.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public Object getImage(Object object) {
		return overlayImage(object, getResourceLocator().getImage("full/obj16/ClassSettings"));
	}

	/**
	 * This returns the label text for the adapted class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public String getText(Object object) {
		String label = ((ClassSettings)object).getName();
		return label == null || label.length() == 0 ?
			getString("_UI_ClassSettings_type") :
			getString("_UI_ClassSettings_type") + " " + label;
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

		switch (notification.getFeatureID(ClassSettings.class)) {
			case VernacularPackage.CLASS_SETTINGS__NAME:
			case VernacularPackage.CLASS_SETTINGS__LABEL:
			case VernacularPackage.CLASS_SETTINGS__TOOLTIP:
			case VernacularPackage.CLASS_SETTINGS__IMAGE:
			case VernacularPackage.CLASS_SETTINGS__DISPLAY_NAME:
			case VernacularPackage.CLASS_SETTINGS__PLURAL_NAME:
			case VernacularPackage.CLASS_SETTINGS__DESCRIPTION:
			case VernacularPackage.CLASS_SETTINGS__HIDDEN:
			case VernacularPackage.CLASS_SETTINGS__GROUP_REFERENCES:
				fireNotifyChanged(new ViewerNotification(notification, notification.getNotifier(), false, true));
				return;
			case VernacularPackage.CLASS_SETTINGS__DECORATORS:
			case VernacularPackage.CLASS_SETTINGS__FILTERS:
			case VernacularPackage.CLASS_SETTINGS__ACTIONS:
			case VernacularPackage.CLASS_SETTINGS__NAVIGATOR:
			case VernacularPackage.CLASS_SETTINGS__COLUMNS:
			case VernacularPackage.CLASS_SETTINGS__TREE_COLUMNS:
			case VernacularPackage.CLASS_SETTINGS__WIZARD:
			case VernacularPackage.CLASS_SETTINGS__FORM:
			case VernacularPackage.CLASS_SETTINGS__DIAGRAMS:
			case VernacularPackage.CLASS_SETTINGS__FEATURES:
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
				(VernacularPackage.Literals.CLASS_SETTINGS__DECORATORS,
				 VernacularFactory.eINSTANCE.createDecoratorSettings()));

		newChildDescriptors.add
			(createChildParameter
				(VernacularPackage.Literals.CLASS_SETTINGS__FILTERS,
				 VernacularFactory.eINSTANCE.createFilterSettings()));

		newChildDescriptors.add
			(createChildParameter
				(VernacularPackage.Literals.CLASS_SETTINGS__ACTIONS,
				 VernacularFactory.eINSTANCE.createActionSettings()));

		newChildDescriptors.add
			(createChildParameter
				(VernacularPackage.Literals.CLASS_SETTINGS__NAVIGATOR,
				 VernacularFactory.eINSTANCE.createNavigatorTab()));

		newChildDescriptors.add
			(createChildParameter
				(VernacularPackage.Literals.CLASS_SETTINGS__COLUMNS,
				 VernacularFactory.eINSTANCE.createLabelColumn()));

		newChildDescriptors.add
			(createChildParameter
				(VernacularPackage.Literals.CLASS_SETTINGS__COLUMNS,
				 VernacularFactory.eINSTANCE.createFeatureColumn()));

		newChildDescriptors.add
			(createChildParameter
				(VernacularPackage.Literals.CLASS_SETTINGS__TREE_COLUMNS,
				 VernacularFactory.eINSTANCE.createLabelColumn()));

		newChildDescriptors.add
			(createChildParameter
				(VernacularPackage.Literals.CLASS_SETTINGS__TREE_COLUMNS,
				 VernacularFactory.eINSTANCE.createFeatureColumn()));

		newChildDescriptors.add
			(createChildParameter
				(VernacularPackage.Literals.CLASS_SETTINGS__WIZARD,
				 VernacularFactory.eINSTANCE.createWizardPage()));

		newChildDescriptors.add
			(createChildParameter
				(VernacularPackage.Literals.CLASS_SETTINGS__FORM,
				 VernacularFactory.eINSTANCE.createWizardPage()));

		newChildDescriptors.add
			(createChildParameter
				(VernacularPackage.Literals.CLASS_SETTINGS__DIAGRAMS,
				 VernacularFactory.eINSTANCE.createDiagramSettings()));

		newChildDescriptors.add
			(createChildParameter
				(VernacularPackage.Literals.CLASS_SETTINGS__FEATURES,
				 VernacularFactory.eINSTANCE.createFeatureSettings()));
	}

	/**
	 * This returns the label text for {@link org.eclipse.emf.edit.command.CreateChildCommand}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public String getCreateChildText(Object owner, Object feature, Object child, Collection<?> selection) {
		Object childFeature = feature;
		Object childObject = child;

		boolean qualify =
			childFeature == VernacularPackage.Literals.CLASS_SETTINGS__COLUMNS ||
			childFeature == VernacularPackage.Literals.CLASS_SETTINGS__TREE_COLUMNS ||
			childFeature == VernacularPackage.Literals.CLASS_SETTINGS__WIZARD ||
			childFeature == VernacularPackage.Literals.CLASS_SETTINGS__FORM;

		if (qualify) {
			return getString
				("_UI_CreateChild_text2",
				 new Object[] { getTypeText(childObject), getFeatureText(childFeature), getTypeText(owner) });
		}
		return super.getCreateChildText(owner, feature, child, selection);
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

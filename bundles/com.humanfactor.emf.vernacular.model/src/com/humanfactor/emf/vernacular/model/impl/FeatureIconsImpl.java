/**
 * Copyright (c) 2026 Vernacular contributors.
 * 
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0.
 * 
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.model.impl;

import com.humanfactor.emf.vernacular.model.DecoratorSettings;
import com.humanfactor.emf.vernacular.model.FeatureIcons;
import com.humanfactor.emf.vernacular.model.IconDesign;
import com.humanfactor.emf.vernacular.model.VernacularPackage;

import java.util.Collection;
import org.eclipse.emf.common.notify.Notification;
import org.eclipse.emf.common.notify.NotificationChain;

import org.eclipse.emf.common.util.EList;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.InternalEObject;

import org.eclipse.emf.ecore.impl.ENotificationImpl;
import org.eclipse.emf.ecore.util.EObjectContainmentEList;
import org.eclipse.emf.ecore.util.InternalEList;

/**
 * <!-- begin-user-doc -->
 * An implementation of the model object '<em><b>Feature Icons</b></em>'.
 * <!-- end-user-doc -->
 * <p>
 * The following features are implemented:
 * </p>
 * <ul>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.FeatureIconsImpl#getImage <em>Image</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.FeatureIconsImpl#getIcon <em>Icon</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.FeatureIconsImpl#getPartitionImage <em>Partition Image</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.FeatureIconsImpl#getPartitionIcon <em>Partition Icon</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.FeatureIconsImpl#getDecorators <em>Decorators</em>}</li>
 * </ul>
 *
 * @generated
 */
public class FeatureIconsImpl extends FeatureEntryImpl implements FeatureIcons {
	/**
	 * The default value of the '{@link #getImage() <em>Image</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getImage()
	 * @generated
	 * @ordered
	 */
	protected static final String IMAGE_EDEFAULT = null;

	/**
	 * The cached value of the '{@link #getImage() <em>Image</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getImage()
	 * @generated
	 * @ordered
	 */
	protected String image = IMAGE_EDEFAULT;

	/**
	 * The cached value of the '{@link #getIcon() <em>Icon</em>}' containment reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getIcon()
	 * @generated
	 * @ordered
	 */
	protected IconDesign icon;

	/**
	 * The default value of the '{@link #getPartitionImage() <em>Partition Image</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getPartitionImage()
	 * @generated
	 * @ordered
	 */
	protected static final String PARTITION_IMAGE_EDEFAULT = null;

	/**
	 * The cached value of the '{@link #getPartitionImage() <em>Partition Image</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getPartitionImage()
	 * @generated
	 * @ordered
	 */
	protected String partitionImage = PARTITION_IMAGE_EDEFAULT;

	/**
	 * The cached value of the '{@link #getPartitionIcon() <em>Partition Icon</em>}' containment reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getPartitionIcon()
	 * @generated
	 * @ordered
	 */
	protected IconDesign partitionIcon;

	/**
	 * The cached value of the '{@link #getDecorators() <em>Decorators</em>}' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getDecorators()
	 * @generated
	 * @ordered
	 */
	protected EList<DecoratorSettings> decorators;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	protected FeatureIconsImpl() {
		super();
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	protected EClass eStaticClass() {
		return VernacularPackage.Literals.FEATURE_ICONS;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public String getImage() {
		return image;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setImage(String newImage) {
		String oldImage = image;
		image = newImage;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, VernacularPackage.FEATURE_ICONS__IMAGE, oldImage, image));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public IconDesign getIcon() {
		return icon;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	public NotificationChain basicSetIcon(IconDesign newIcon, NotificationChain msgs) {
		IconDesign oldIcon = icon;
		icon = newIcon;
		if (eNotificationRequired()) {
			ENotificationImpl notification = new ENotificationImpl(this, Notification.SET, VernacularPackage.FEATURE_ICONS__ICON, oldIcon, newIcon);
			if (msgs == null) msgs = notification; else msgs.add(notification);
		}
		return msgs;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setIcon(IconDesign newIcon) {
		if (newIcon != icon) {
			NotificationChain msgs = null;
			if (icon != null)
				msgs = ((InternalEObject)icon).eInverseRemove(this, EOPPOSITE_FEATURE_BASE - VernacularPackage.FEATURE_ICONS__ICON, null, msgs);
			if (newIcon != null)
				msgs = ((InternalEObject)newIcon).eInverseAdd(this, EOPPOSITE_FEATURE_BASE - VernacularPackage.FEATURE_ICONS__ICON, null, msgs);
			msgs = basicSetIcon(newIcon, msgs);
			if (msgs != null) msgs.dispatch();
		}
		else if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, VernacularPackage.FEATURE_ICONS__ICON, newIcon, newIcon));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public String getPartitionImage() {
		return partitionImage;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setPartitionImage(String newPartitionImage) {
		String oldPartitionImage = partitionImage;
		partitionImage = newPartitionImage;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, VernacularPackage.FEATURE_ICONS__PARTITION_IMAGE, oldPartitionImage, partitionImage));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public IconDesign getPartitionIcon() {
		return partitionIcon;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	public NotificationChain basicSetPartitionIcon(IconDesign newPartitionIcon, NotificationChain msgs) {
		IconDesign oldPartitionIcon = partitionIcon;
		partitionIcon = newPartitionIcon;
		if (eNotificationRequired()) {
			ENotificationImpl notification = new ENotificationImpl(this, Notification.SET, VernacularPackage.FEATURE_ICONS__PARTITION_ICON, oldPartitionIcon, newPartitionIcon);
			if (msgs == null) msgs = notification; else msgs.add(notification);
		}
		return msgs;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setPartitionIcon(IconDesign newPartitionIcon) {
		if (newPartitionIcon != partitionIcon) {
			NotificationChain msgs = null;
			if (partitionIcon != null)
				msgs = ((InternalEObject)partitionIcon).eInverseRemove(this, EOPPOSITE_FEATURE_BASE - VernacularPackage.FEATURE_ICONS__PARTITION_ICON, null, msgs);
			if (newPartitionIcon != null)
				msgs = ((InternalEObject)newPartitionIcon).eInverseAdd(this, EOPPOSITE_FEATURE_BASE - VernacularPackage.FEATURE_ICONS__PARTITION_ICON, null, msgs);
			msgs = basicSetPartitionIcon(newPartitionIcon, msgs);
			if (msgs != null) msgs.dispatch();
		}
		else if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, VernacularPackage.FEATURE_ICONS__PARTITION_ICON, newPartitionIcon, newPartitionIcon));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EList<DecoratorSettings> getDecorators() {
		if (decorators == null) {
			decorators = new EObjectContainmentEList<DecoratorSettings>(DecoratorSettings.class, this, VernacularPackage.FEATURE_ICONS__DECORATORS);
		}
		return decorators;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public NotificationChain eInverseRemove(InternalEObject otherEnd, int featureID, NotificationChain msgs) {
		switch (featureID) {
			case VernacularPackage.FEATURE_ICONS__ICON:
				return basicSetIcon(null, msgs);
			case VernacularPackage.FEATURE_ICONS__PARTITION_ICON:
				return basicSetPartitionIcon(null, msgs);
			case VernacularPackage.FEATURE_ICONS__DECORATORS:
				return ((InternalEList<?>)getDecorators()).basicRemove(otherEnd, msgs);
		}
		return super.eInverseRemove(otherEnd, featureID, msgs);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public Object eGet(int featureID, boolean resolve, boolean coreType) {
		switch (featureID) {
			case VernacularPackage.FEATURE_ICONS__IMAGE:
				return getImage();
			case VernacularPackage.FEATURE_ICONS__ICON:
				return getIcon();
			case VernacularPackage.FEATURE_ICONS__PARTITION_IMAGE:
				return getPartitionImage();
			case VernacularPackage.FEATURE_ICONS__PARTITION_ICON:
				return getPartitionIcon();
			case VernacularPackage.FEATURE_ICONS__DECORATORS:
				return getDecorators();
		}
		return super.eGet(featureID, resolve, coreType);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@SuppressWarnings("unchecked")
	@Override
	public void eSet(int featureID, Object newValue) {
		switch (featureID) {
			case VernacularPackage.FEATURE_ICONS__IMAGE:
				setImage((String)newValue);
				return;
			case VernacularPackage.FEATURE_ICONS__ICON:
				setIcon((IconDesign)newValue);
				return;
			case VernacularPackage.FEATURE_ICONS__PARTITION_IMAGE:
				setPartitionImage((String)newValue);
				return;
			case VernacularPackage.FEATURE_ICONS__PARTITION_ICON:
				setPartitionIcon((IconDesign)newValue);
				return;
			case VernacularPackage.FEATURE_ICONS__DECORATORS:
				getDecorators().clear();
				getDecorators().addAll((Collection<? extends DecoratorSettings>)newValue);
				return;
		}
		super.eSet(featureID, newValue);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void eUnset(int featureID) {
		switch (featureID) {
			case VernacularPackage.FEATURE_ICONS__IMAGE:
				setImage(IMAGE_EDEFAULT);
				return;
			case VernacularPackage.FEATURE_ICONS__ICON:
				setIcon((IconDesign)null);
				return;
			case VernacularPackage.FEATURE_ICONS__PARTITION_IMAGE:
				setPartitionImage(PARTITION_IMAGE_EDEFAULT);
				return;
			case VernacularPackage.FEATURE_ICONS__PARTITION_ICON:
				setPartitionIcon((IconDesign)null);
				return;
			case VernacularPackage.FEATURE_ICONS__DECORATORS:
				getDecorators().clear();
				return;
		}
		super.eUnset(featureID);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public boolean eIsSet(int featureID) {
		switch (featureID) {
			case VernacularPackage.FEATURE_ICONS__IMAGE:
				return IMAGE_EDEFAULT == null ? image != null : !IMAGE_EDEFAULT.equals(image);
			case VernacularPackage.FEATURE_ICONS__ICON:
				return icon != null;
			case VernacularPackage.FEATURE_ICONS__PARTITION_IMAGE:
				return PARTITION_IMAGE_EDEFAULT == null ? partitionImage != null : !PARTITION_IMAGE_EDEFAULT.equals(partitionImage);
			case VernacularPackage.FEATURE_ICONS__PARTITION_ICON:
				return partitionIcon != null;
			case VernacularPackage.FEATURE_ICONS__DECORATORS:
				return decorators != null && !decorators.isEmpty();
		}
		return super.eIsSet(featureID);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public String toString() {
		if (eIsProxy()) return super.toString();

		StringBuilder result = new StringBuilder(super.toString());
		result.append(" (image: ");
		result.append(image);
		result.append(", partitionImage: ");
		result.append(partitionImage);
		result.append(')');
		return result.toString();
	}

} //FeatureIconsImpl

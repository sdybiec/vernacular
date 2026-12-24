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

import com.humanfactor.emf.vernacular.model.ClassIcons;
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
 * An implementation of the model object '<em><b>Class Icons</b></em>'.
 * <!-- end-user-doc -->
 * <p>
 * The following features are implemented:
 * </p>
 * <ul>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.ClassIconsImpl#getImage <em>Image</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.ClassIconsImpl#getDecorators <em>Decorators</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.ClassIconsImpl#getIcon <em>Icon</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.ClassIconsImpl#getFeatures <em>Features</em>}</li>
 * </ul>
 *
 * @generated
 */
public class ClassIconsImpl extends ClassEntryImpl implements ClassIcons {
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
	 * The cached value of the '{@link #getDecorators() <em>Decorators</em>}' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getDecorators()
	 * @generated
	 * @ordered
	 */
	protected EList<DecoratorSettings> decorators;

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
	 * The cached value of the '{@link #getFeatures() <em>Features</em>}' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getFeatures()
	 * @generated
	 * @ordered
	 */
	protected EList<FeatureIcons> features;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	protected ClassIconsImpl() {
		super();
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	protected EClass eStaticClass() {
		return VernacularPackage.Literals.CLASS_ICONS;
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
			eNotify(new ENotificationImpl(this, Notification.SET, VernacularPackage.CLASS_ICONS__IMAGE, oldImage, image));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EList<DecoratorSettings> getDecorators() {
		if (decorators == null) {
			decorators = new EObjectContainmentEList<DecoratorSettings>(DecoratorSettings.class, this, VernacularPackage.CLASS_ICONS__DECORATORS);
		}
		return decorators;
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
			ENotificationImpl notification = new ENotificationImpl(this, Notification.SET, VernacularPackage.CLASS_ICONS__ICON, oldIcon, newIcon);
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
				msgs = ((InternalEObject)icon).eInverseRemove(this, EOPPOSITE_FEATURE_BASE - VernacularPackage.CLASS_ICONS__ICON, null, msgs);
			if (newIcon != null)
				msgs = ((InternalEObject)newIcon).eInverseAdd(this, EOPPOSITE_FEATURE_BASE - VernacularPackage.CLASS_ICONS__ICON, null, msgs);
			msgs = basicSetIcon(newIcon, msgs);
			if (msgs != null) msgs.dispatch();
		}
		else if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, VernacularPackage.CLASS_ICONS__ICON, newIcon, newIcon));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EList<FeatureIcons> getFeatures() {
		if (features == null) {
			features = new EObjectContainmentEList<FeatureIcons>(FeatureIcons.class, this, VernacularPackage.CLASS_ICONS__FEATURES);
		}
		return features;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public NotificationChain eInverseRemove(InternalEObject otherEnd, int featureID, NotificationChain msgs) {
		switch (featureID) {
			case VernacularPackage.CLASS_ICONS__DECORATORS:
				return ((InternalEList<?>)getDecorators()).basicRemove(otherEnd, msgs);
			case VernacularPackage.CLASS_ICONS__ICON:
				return basicSetIcon(null, msgs);
			case VernacularPackage.CLASS_ICONS__FEATURES:
				return ((InternalEList<?>)getFeatures()).basicRemove(otherEnd, msgs);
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
			case VernacularPackage.CLASS_ICONS__IMAGE:
				return getImage();
			case VernacularPackage.CLASS_ICONS__DECORATORS:
				return getDecorators();
			case VernacularPackage.CLASS_ICONS__ICON:
				return getIcon();
			case VernacularPackage.CLASS_ICONS__FEATURES:
				return getFeatures();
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
			case VernacularPackage.CLASS_ICONS__IMAGE:
				setImage((String)newValue);
				return;
			case VernacularPackage.CLASS_ICONS__DECORATORS:
				getDecorators().clear();
				getDecorators().addAll((Collection<? extends DecoratorSettings>)newValue);
				return;
			case VernacularPackage.CLASS_ICONS__ICON:
				setIcon((IconDesign)newValue);
				return;
			case VernacularPackage.CLASS_ICONS__FEATURES:
				getFeatures().clear();
				getFeatures().addAll((Collection<? extends FeatureIcons>)newValue);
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
			case VernacularPackage.CLASS_ICONS__IMAGE:
				setImage(IMAGE_EDEFAULT);
				return;
			case VernacularPackage.CLASS_ICONS__DECORATORS:
				getDecorators().clear();
				return;
			case VernacularPackage.CLASS_ICONS__ICON:
				setIcon((IconDesign)null);
				return;
			case VernacularPackage.CLASS_ICONS__FEATURES:
				getFeatures().clear();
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
			case VernacularPackage.CLASS_ICONS__IMAGE:
				return IMAGE_EDEFAULT == null ? image != null : !IMAGE_EDEFAULT.equals(image);
			case VernacularPackage.CLASS_ICONS__DECORATORS:
				return decorators != null && !decorators.isEmpty();
			case VernacularPackage.CLASS_ICONS__ICON:
				return icon != null;
			case VernacularPackage.CLASS_ICONS__FEATURES:
				return features != null && !features.isEmpty();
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
		result.append(')');
		return result.toString();
	}

} //ClassIconsImpl

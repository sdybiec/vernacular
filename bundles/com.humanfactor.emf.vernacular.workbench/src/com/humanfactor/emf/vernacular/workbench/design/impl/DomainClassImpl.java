/**
 * Copyright (c) 2026 Vernacular contributors.
 * 
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0.
 * 
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.workbench.design.impl;

import com.humanfactor.emf.vernacular.workbench.design.DesignPackage;
import com.humanfactor.emf.vernacular.workbench.design.DomainClass;
import com.humanfactor.emf.vernacular.workbench.design.DomainFeature;

import java.util.Collection;

import org.eclipse.emf.common.notify.NotificationChain;

import org.eclipse.emf.common.util.EList;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.InternalEObject;

import org.eclipse.emf.ecore.util.EObjectContainmentEList;
import org.eclipse.emf.ecore.util.InternalEList;

/**
 * <!-- begin-user-doc -->
 * An implementation of the model object '<em><b>Domain Class</b></em>'.
 * <!-- end-user-doc -->
 * <p>
 * The following features are implemented:
 * </p>
 * <ul>
 *   <li>{@link com.humanfactor.emf.vernacular.workbench.design.impl.DomainClassImpl#getFeatures <em>Features</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.workbench.design.impl.DomainClassImpl#getSuperTypes <em>Super Types</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.workbench.design.impl.DomainClassImpl#getInherited <em>Inherited</em>}</li>
 * </ul>
 *
 * @generated
 */
public class DomainClassImpl extends DomainTypeImpl implements DomainClass {
	/**
	 * The cached value of the '{@link #getFeatures() <em>Features</em>}' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getFeatures()
	 * @generated
	 * @ordered
	 */
	protected EList<DomainFeature> features;

	/**
	 * The cached setting delegate for the '{@link #getSuperTypes() <em>Super Types</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getSuperTypes()
	 * @generated
	 * @ordered
	 */
	protected EStructuralFeature.Internal.SettingDelegate SUPER_TYPES__ESETTING_DELEGATE = ((EStructuralFeature.Internal)DesignPackage.Literals.DOMAIN_CLASS__SUPER_TYPES).getSettingDelegate();

	/**
	 * The cached setting delegate for the '{@link #getInherited() <em>Inherited</em>}' attribute list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getInherited()
	 * @generated
	 * @ordered
	 */
	protected EStructuralFeature.Internal.SettingDelegate INHERITED__ESETTING_DELEGATE = ((EStructuralFeature.Internal)DesignPackage.Literals.DOMAIN_CLASS__INHERITED).getSettingDelegate();

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	protected DomainClassImpl() {
		super();
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	protected EClass eStaticClass() {
		return DesignPackage.Literals.DOMAIN_CLASS;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EList<DomainFeature> getFeatures() {
		if (features == null) {
			features = new EObjectContainmentEList<DomainFeature>(DomainFeature.class, this, DesignPackage.DOMAIN_CLASS__FEATURES);
		}
		return features;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public String getSuperTypes() {
		return (String)SUPER_TYPES__ESETTING_DELEGATE.dynamicGet(this, null, 0, true, false);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setSuperTypes(String newSuperTypes) {
		SUPER_TYPES__ESETTING_DELEGATE.dynamicSet(this, null, 0, newSuperTypes);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@SuppressWarnings("unchecked")
	@Override
	public EList<String> getInherited() {
		return (EList<String>)INHERITED__ESETTING_DELEGATE.dynamicGet(this, null, 0, true, false);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public NotificationChain eInverseRemove(InternalEObject otherEnd, int featureID, NotificationChain msgs) {
		switch (featureID) {
			case DesignPackage.DOMAIN_CLASS__FEATURES:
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
			case DesignPackage.DOMAIN_CLASS__FEATURES:
				return getFeatures();
			case DesignPackage.DOMAIN_CLASS__SUPER_TYPES:
				return getSuperTypes();
			case DesignPackage.DOMAIN_CLASS__INHERITED:
				return getInherited();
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
			case DesignPackage.DOMAIN_CLASS__SUPER_TYPES:
				setSuperTypes((String)newValue);
				return;
			case DesignPackage.DOMAIN_CLASS__INHERITED:
				getInherited().clear();
				getInherited().addAll((Collection<? extends String>)newValue);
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
			case DesignPackage.DOMAIN_CLASS__SUPER_TYPES:
				SUPER_TYPES__ESETTING_DELEGATE.dynamicUnset(this, null, 0);
				return;
			case DesignPackage.DOMAIN_CLASS__INHERITED:
				getInherited().clear();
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
			case DesignPackage.DOMAIN_CLASS__FEATURES:
				return features != null && !features.isEmpty();
			case DesignPackage.DOMAIN_CLASS__SUPER_TYPES:
				return SUPER_TYPES__ESETTING_DELEGATE.dynamicIsSet(this, null, 0);
			case DesignPackage.DOMAIN_CLASS__INHERITED:
				return INHERITED__ESETTING_DELEGATE.dynamicIsSet(this, null, 0);
		}
		return super.eIsSet(featureID);
	}

} //DomainClassImpl

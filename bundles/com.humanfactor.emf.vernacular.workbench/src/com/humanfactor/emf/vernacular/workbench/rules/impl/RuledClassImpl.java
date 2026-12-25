/**
 * Copyright (c) 2026 Vernacular contributors.
 * 
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0.
 * 
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.workbench.rules.impl;

import com.humanfactor.emf.vernacular.workbench.rules.RuledClass;
import com.humanfactor.emf.vernacular.workbench.rules.RuledFeature;
import com.humanfactor.emf.vernacular.workbench.rules.RulesPackage;

import java.util.Collection;

import org.eclipse.emf.common.notify.NotificationChain;

import org.eclipse.emf.common.util.EList;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.InternalEObject;

import org.eclipse.emf.ecore.util.EObjectContainmentEList;
import org.eclipse.emf.ecore.util.EObjectEList;
import org.eclipse.emf.ecore.util.InternalEList;

/**
 * <!-- begin-user-doc -->
 * An implementation of the model object '<em><b>Ruled Class</b></em>'.
 * <!-- end-user-doc -->
 * <p>
 * The following features are implemented:
 * </p>
 * <ul>
 *   <li>{@link com.humanfactor.emf.vernacular.workbench.rules.impl.RuledClassImpl#getFeatures <em>Features</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.workbench.rules.impl.RuledClassImpl#getSuperTypes <em>Super Types</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.workbench.rules.impl.RuledClassImpl#getInherited <em>Inherited</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.workbench.rules.impl.RuledClassImpl#getSummary <em>Summary</em>}</li>
 * </ul>
 *
 * @generated
 */
public class RuledClassImpl extends RuledElementImpl implements RuledClass {
	/**
	 * The cached value of the '{@link #getFeatures() <em>Features</em>}' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getFeatures()
	 * @generated
	 * @ordered
	 */
	protected EList<RuledFeature> features;

	/**
	 * The cached value of the '{@link #getSuperTypes() <em>Super Types</em>}' reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getSuperTypes()
	 * @generated
	 * @ordered
	 */
	protected EList<RuledClass> superTypes;

	/**
	 * The cached setting delegate for the '{@link #getInherited() <em>Inherited</em>}' attribute list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getInherited()
	 * @generated
	 * @ordered
	 */
	protected EStructuralFeature.Internal.SettingDelegate INHERITED__ESETTING_DELEGATE = ((EStructuralFeature.Internal)RulesPackage.Literals.RULED_CLASS__INHERITED).getSettingDelegate();

	/**
	 * The cached setting delegate for the '{@link #getSummary() <em>Summary</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getSummary()
	 * @generated
	 * @ordered
	 */
	protected EStructuralFeature.Internal.SettingDelegate SUMMARY__ESETTING_DELEGATE = ((EStructuralFeature.Internal)RulesPackage.Literals.RULED_CLASS__SUMMARY).getSettingDelegate();

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	protected RuledClassImpl() {
		super();
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	protected EClass eStaticClass() {
		return RulesPackage.Literals.RULED_CLASS;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EList<RuledFeature> getFeatures() {
		if (features == null) {
			features = new EObjectContainmentEList<RuledFeature>(RuledFeature.class, this, RulesPackage.RULED_CLASS__FEATURES);
		}
		return features;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EList<RuledClass> getSuperTypes() {
		if (superTypes == null) {
			superTypes = new EObjectEList<RuledClass>(RuledClass.class, this, RulesPackage.RULED_CLASS__SUPER_TYPES);
		}
		return superTypes;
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
	public String getSummary() {
		return (String)SUMMARY__ESETTING_DELEGATE.dynamicGet(this, null, 0, true, false);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setSummary(String newSummary) {
		SUMMARY__ESETTING_DELEGATE.dynamicSet(this, null, 0, newSummary);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public NotificationChain eInverseRemove(InternalEObject otherEnd, int featureID, NotificationChain msgs) {
		switch (featureID) {
			case RulesPackage.RULED_CLASS__FEATURES:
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
			case RulesPackage.RULED_CLASS__FEATURES:
				return getFeatures();
			case RulesPackage.RULED_CLASS__SUPER_TYPES:
				return getSuperTypes();
			case RulesPackage.RULED_CLASS__INHERITED:
				return getInherited();
			case RulesPackage.RULED_CLASS__SUMMARY:
				return getSummary();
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
			case RulesPackage.RULED_CLASS__SUPER_TYPES:
				getSuperTypes().clear();
				getSuperTypes().addAll((Collection<? extends RuledClass>)newValue);
				return;
			case RulesPackage.RULED_CLASS__INHERITED:
				getInherited().clear();
				getInherited().addAll((Collection<? extends String>)newValue);
				return;
			case RulesPackage.RULED_CLASS__SUMMARY:
				setSummary((String)newValue);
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
			case RulesPackage.RULED_CLASS__SUPER_TYPES:
				getSuperTypes().clear();
				return;
			case RulesPackage.RULED_CLASS__INHERITED:
				getInherited().clear();
				return;
			case RulesPackage.RULED_CLASS__SUMMARY:
				SUMMARY__ESETTING_DELEGATE.dynamicUnset(this, null, 0);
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
			case RulesPackage.RULED_CLASS__FEATURES:
				return features != null && !features.isEmpty();
			case RulesPackage.RULED_CLASS__SUPER_TYPES:
				return superTypes != null && !superTypes.isEmpty();
			case RulesPackage.RULED_CLASS__INHERITED:
				return INHERITED__ESETTING_DELEGATE.dynamicIsSet(this, null, 0);
			case RulesPackage.RULED_CLASS__SUMMARY:
				return SUMMARY__ESETTING_DELEGATE.dynamicIsSet(this, null, 0);
		}
		return super.eIsSet(featureID);
	}

} //RuledClassImpl

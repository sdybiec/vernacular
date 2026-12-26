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

import com.humanfactor.emf.vernacular.workbench.rules.KeyPolicy;
import com.humanfactor.emf.vernacular.workbench.rules.RuledFeature;
import com.humanfactor.emf.vernacular.workbench.rules.RulesPackage;

import org.eclipse.emf.common.notify.Notification;
import org.eclipse.emf.common.notify.NotificationChain;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.InternalEObject;
import org.eclipse.emf.ecore.impl.ENotificationImpl;

/**
 * <!-- begin-user-doc -->
 * An implementation of the model object '<em><b>Ruled Feature</b></em>'.
 * <!-- end-user-doc -->
 * <p>
 * The following features are implemented:
 * </p>
 * <ul>
 *   <li>{@link com.humanfactor.emf.vernacular.workbench.rules.impl.RuledFeatureImpl#getKeyPolicy <em>Key Policy</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.workbench.rules.impl.RuledFeatureImpl#getSummary <em>Summary</em>}</li>
 * </ul>
 *
 * @generated
 */
public class RuledFeatureImpl extends RuledElementImpl implements RuledFeature {
	/**
	 * The cached value of the '{@link #getKeyPolicy() <em>Key Policy</em>}' containment reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getKeyPolicy()
	 * @generated
	 * @ordered
	 */
	protected KeyPolicy keyPolicy;
	/**
	 * The cached setting delegate for the '{@link #getSummary() <em>Summary</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getSummary()
	 * @generated
	 * @ordered
	 */
	protected EStructuralFeature.Internal.SettingDelegate SUMMARY__ESETTING_DELEGATE = ((EStructuralFeature.Internal)RulesPackage.Literals.RULED_FEATURE__SUMMARY).getSettingDelegate();

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	protected RuledFeatureImpl() {
		super();
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	protected EClass eStaticClass() {
		return RulesPackage.Literals.RULED_FEATURE;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public KeyPolicy getKeyPolicy() {
		return keyPolicy;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	public NotificationChain basicSetKeyPolicy(KeyPolicy newKeyPolicy, NotificationChain msgs) {
		KeyPolicy oldKeyPolicy = keyPolicy;
		keyPolicy = newKeyPolicy;
		if (eNotificationRequired()) {
			ENotificationImpl notification = new ENotificationImpl(this, Notification.SET, RulesPackage.RULED_FEATURE__KEY_POLICY, oldKeyPolicy, newKeyPolicy);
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
	public void setKeyPolicy(KeyPolicy newKeyPolicy) {
		if (newKeyPolicy != keyPolicy) {
			NotificationChain msgs = null;
			if (keyPolicy != null)
				msgs = ((InternalEObject)keyPolicy).eInverseRemove(this, EOPPOSITE_FEATURE_BASE - RulesPackage.RULED_FEATURE__KEY_POLICY, null, msgs);
			if (newKeyPolicy != null)
				msgs = ((InternalEObject)newKeyPolicy).eInverseAdd(this, EOPPOSITE_FEATURE_BASE - RulesPackage.RULED_FEATURE__KEY_POLICY, null, msgs);
			msgs = basicSetKeyPolicy(newKeyPolicy, msgs);
			if (msgs != null) msgs.dispatch();
		}
		else if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, RulesPackage.RULED_FEATURE__KEY_POLICY, newKeyPolicy, newKeyPolicy));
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
			case RulesPackage.RULED_FEATURE__KEY_POLICY:
				return basicSetKeyPolicy(null, msgs);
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
			case RulesPackage.RULED_FEATURE__KEY_POLICY:
				return getKeyPolicy();
			case RulesPackage.RULED_FEATURE__SUMMARY:
				return getSummary();
		}
		return super.eGet(featureID, resolve, coreType);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void eSet(int featureID, Object newValue) {
		switch (featureID) {
			case RulesPackage.RULED_FEATURE__KEY_POLICY:
				setKeyPolicy((KeyPolicy)newValue);
				return;
			case RulesPackage.RULED_FEATURE__SUMMARY:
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
			case RulesPackage.RULED_FEATURE__KEY_POLICY:
				setKeyPolicy((KeyPolicy)null);
				return;
			case RulesPackage.RULED_FEATURE__SUMMARY:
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
			case RulesPackage.RULED_FEATURE__KEY_POLICY:
				return keyPolicy != null;
			case RulesPackage.RULED_FEATURE__SUMMARY:
				return SUMMARY__ESETTING_DELEGATE.dynamicIsSet(this, null, 0);
		}
		return super.eIsSet(featureID);
	}

} //RuledFeatureImpl

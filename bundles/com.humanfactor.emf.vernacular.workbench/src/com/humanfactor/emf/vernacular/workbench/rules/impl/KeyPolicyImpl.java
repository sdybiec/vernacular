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

import com.humanfactor.emf.vernacular.workbench.rules.EmptyKeys;
import com.humanfactor.emf.vernacular.workbench.rules.KeyComparison;
import com.humanfactor.emf.vernacular.workbench.rules.KeyPolicy;
import com.humanfactor.emf.vernacular.workbench.rules.KeyScope;
import com.humanfactor.emf.vernacular.workbench.rules.OnDuplicate;
import com.humanfactor.emf.vernacular.workbench.rules.OtherDetail;
import com.humanfactor.emf.vernacular.workbench.rules.RulesPackage;

import java.util.Collection;

import org.eclipse.emf.common.notify.Notification;
import org.eclipse.emf.common.notify.NotificationChain;

import org.eclipse.emf.common.util.EList;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.InternalEObject;

import org.eclipse.emf.ecore.impl.ENotificationImpl;
import org.eclipse.emf.ecore.impl.MinimalEObjectImpl;

import org.eclipse.emf.ecore.util.EObjectContainmentEList;
import org.eclipse.emf.ecore.util.InternalEList;

/**
 * <!-- begin-user-doc -->
 * An implementation of the model object '<em><b>Key Policy</b></em>'.
 * <!-- end-user-doc -->
 * <p>
 * The following features are implemented:
 * </p>
 * <ul>
 *   <li>{@link com.humanfactor.emf.vernacular.workbench.rules.impl.KeyPolicyImpl#getKey <em>Key</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.workbench.rules.impl.KeyPolicyImpl#getEKeys <em>EKeys</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.workbench.rules.impl.KeyPolicyImpl#getSavedReferences <em>Saved References</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.workbench.rules.impl.KeyPolicyImpl#getOnDuplicate <em>On Duplicate</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.workbench.rules.impl.KeyPolicyImpl#getScope <em>Scope</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.workbench.rules.impl.KeyPolicyImpl#getComparison <em>Comparison</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.workbench.rules.impl.KeyPolicyImpl#getEmptyKeys <em>Empty Keys</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.workbench.rules.impl.KeyPolicyImpl#getOthers <em>Others</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.workbench.rules.impl.KeyPolicyImpl#getDescription <em>Description</em>}</li>
 * </ul>
 *
 * @generated
 */
public class KeyPolicyImpl extends MinimalEObjectImpl.Container implements KeyPolicy {
	/**
	 * The default value of the '{@link #getKey() <em>Key</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getKey()
	 * @generated
	 * @ordered
	 */
	protected static final String KEY_EDEFAULT = null;

	/**
	 * The cached value of the '{@link #getKey() <em>Key</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getKey()
	 * @generated
	 * @ordered
	 */
	protected String key = KEY_EDEFAULT;

	/**
	 * The default value of the '{@link #getEKeys() <em>EKeys</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getEKeys()
	 * @generated
	 * @ordered
	 */
	protected static final String EKEYS_EDEFAULT = null;

	/**
	 * The cached value of the '{@link #getEKeys() <em>EKeys</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getEKeys()
	 * @generated
	 * @ordered
	 */
	protected String eKeys = EKEYS_EDEFAULT;

	/**
	 * The cached setting delegate for the '{@link #getSavedReferences() <em>Saved References</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getSavedReferences()
	 * @generated
	 * @ordered
	 */
	protected EStructuralFeature.Internal.SettingDelegate SAVED_REFERENCES__ESETTING_DELEGATE = ((EStructuralFeature.Internal)RulesPackage.Literals.KEY_POLICY__SAVED_REFERENCES).getSettingDelegate();

	/**
	 * The default value of the '{@link #getOnDuplicate() <em>On Duplicate</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getOnDuplicate()
	 * @generated
	 * @ordered
	 */
	protected static final OnDuplicate ON_DUPLICATE_EDEFAULT = OnDuplicate.WARN;

	/**
	 * The cached value of the '{@link #getOnDuplicate() <em>On Duplicate</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getOnDuplicate()
	 * @generated
	 * @ordered
	 */
	protected OnDuplicate onDuplicate = ON_DUPLICATE_EDEFAULT;

	/**
	 * The default value of the '{@link #getScope() <em>Scope</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getScope()
	 * @generated
	 * @ordered
	 */
	protected static final KeyScope SCOPE_EDEFAULT = KeyScope.OWNER;

	/**
	 * The cached value of the '{@link #getScope() <em>Scope</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getScope()
	 * @generated
	 * @ordered
	 */
	protected KeyScope scope = SCOPE_EDEFAULT;

	/**
	 * The default value of the '{@link #getComparison() <em>Comparison</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getComparison()
	 * @generated
	 * @ordered
	 */
	protected static final KeyComparison COMPARISON_EDEFAULT = KeyComparison.EXACT;

	/**
	 * The cached value of the '{@link #getComparison() <em>Comparison</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getComparison()
	 * @generated
	 * @ordered
	 */
	protected KeyComparison comparison = COMPARISON_EDEFAULT;

	/**
	 * The default value of the '{@link #getEmptyKeys() <em>Empty Keys</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getEmptyKeys()
	 * @generated
	 * @ordered
	 */
	protected static final EmptyKeys EMPTY_KEYS_EDEFAULT = EmptyKeys.IGNORE;

	/**
	 * The cached value of the '{@link #getEmptyKeys() <em>Empty Keys</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getEmptyKeys()
	 * @generated
	 * @ordered
	 */
	protected EmptyKeys emptyKeys = EMPTY_KEYS_EDEFAULT;

	/**
	 * The cached value of the '{@link #getOthers() <em>Others</em>}' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getOthers()
	 * @generated
	 * @ordered
	 */
	protected EList<OtherDetail> others;

	/**
	 * The cached setting delegate for the '{@link #getDescription() <em>Description</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getDescription()
	 * @generated
	 * @ordered
	 */
	protected EStructuralFeature.Internal.SettingDelegate DESCRIPTION__ESETTING_DELEGATE = ((EStructuralFeature.Internal)RulesPackage.Literals.KEY_POLICY__DESCRIPTION).getSettingDelegate();

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	protected KeyPolicyImpl() {
		super();
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	protected EClass eStaticClass() {
		return RulesPackage.Literals.KEY_POLICY;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public String getKey() {
		return key;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setKey(String newKey) {
		String oldKey = key;
		key = newKey;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, RulesPackage.KEY_POLICY__KEY, oldKey, key));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public String getEKeys() {
		return eKeys;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setEKeys(String newEKeys) {
		String oldEKeys = eKeys;
		eKeys = newEKeys;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, RulesPackage.KEY_POLICY__EKEYS, oldEKeys, eKeys));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public String getSavedReferences() {
		return (String)SAVED_REFERENCES__ESETTING_DELEGATE.dynamicGet(this, null, 0, true, false);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setSavedReferences(String newSavedReferences) {
		SAVED_REFERENCES__ESETTING_DELEGATE.dynamicSet(this, null, 0, newSavedReferences);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public OnDuplicate getOnDuplicate() {
		return onDuplicate;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setOnDuplicate(OnDuplicate newOnDuplicate) {
		OnDuplicate oldOnDuplicate = onDuplicate;
		onDuplicate = newOnDuplicate == null ? ON_DUPLICATE_EDEFAULT : newOnDuplicate;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, RulesPackage.KEY_POLICY__ON_DUPLICATE, oldOnDuplicate, onDuplicate));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public KeyScope getScope() {
		return scope;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setScope(KeyScope newScope) {
		KeyScope oldScope = scope;
		scope = newScope == null ? SCOPE_EDEFAULT : newScope;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, RulesPackage.KEY_POLICY__SCOPE, oldScope, scope));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public KeyComparison getComparison() {
		return comparison;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setComparison(KeyComparison newComparison) {
		KeyComparison oldComparison = comparison;
		comparison = newComparison == null ? COMPARISON_EDEFAULT : newComparison;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, RulesPackage.KEY_POLICY__COMPARISON, oldComparison, comparison));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EmptyKeys getEmptyKeys() {
		return emptyKeys;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setEmptyKeys(EmptyKeys newEmptyKeys) {
		EmptyKeys oldEmptyKeys = emptyKeys;
		emptyKeys = newEmptyKeys == null ? EMPTY_KEYS_EDEFAULT : newEmptyKeys;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, RulesPackage.KEY_POLICY__EMPTY_KEYS, oldEmptyKeys, emptyKeys));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EList<OtherDetail> getOthers() {
		if (others == null) {
			others = new EObjectContainmentEList<OtherDetail>(OtherDetail.class, this, RulesPackage.KEY_POLICY__OTHERS);
		}
		return others;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public String getDescription() {
		return (String)DESCRIPTION__ESETTING_DELEGATE.dynamicGet(this, null, 0, true, false);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setDescription(String newDescription) {
		DESCRIPTION__ESETTING_DELEGATE.dynamicSet(this, null, 0, newDescription);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public NotificationChain eInverseRemove(InternalEObject otherEnd, int featureID, NotificationChain msgs) {
		switch (featureID) {
			case RulesPackage.KEY_POLICY__OTHERS:
				return ((InternalEList<?>)getOthers()).basicRemove(otherEnd, msgs);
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
			case RulesPackage.KEY_POLICY__KEY:
				return getKey();
			case RulesPackage.KEY_POLICY__EKEYS:
				return getEKeys();
			case RulesPackage.KEY_POLICY__SAVED_REFERENCES:
				return getSavedReferences();
			case RulesPackage.KEY_POLICY__ON_DUPLICATE:
				return getOnDuplicate();
			case RulesPackage.KEY_POLICY__SCOPE:
				return getScope();
			case RulesPackage.KEY_POLICY__COMPARISON:
				return getComparison();
			case RulesPackage.KEY_POLICY__EMPTY_KEYS:
				return getEmptyKeys();
			case RulesPackage.KEY_POLICY__OTHERS:
				return getOthers();
			case RulesPackage.KEY_POLICY__DESCRIPTION:
				return getDescription();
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
			case RulesPackage.KEY_POLICY__KEY:
				setKey((String)newValue);
				return;
			case RulesPackage.KEY_POLICY__EKEYS:
				setEKeys((String)newValue);
				return;
			case RulesPackage.KEY_POLICY__SAVED_REFERENCES:
				setSavedReferences((String)newValue);
				return;
			case RulesPackage.KEY_POLICY__ON_DUPLICATE:
				setOnDuplicate((OnDuplicate)newValue);
				return;
			case RulesPackage.KEY_POLICY__SCOPE:
				setScope((KeyScope)newValue);
				return;
			case RulesPackage.KEY_POLICY__COMPARISON:
				setComparison((KeyComparison)newValue);
				return;
			case RulesPackage.KEY_POLICY__EMPTY_KEYS:
				setEmptyKeys((EmptyKeys)newValue);
				return;
			case RulesPackage.KEY_POLICY__OTHERS:
				getOthers().clear();
				getOthers().addAll((Collection<? extends OtherDetail>)newValue);
				return;
			case RulesPackage.KEY_POLICY__DESCRIPTION:
				setDescription((String)newValue);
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
			case RulesPackage.KEY_POLICY__KEY:
				setKey(KEY_EDEFAULT);
				return;
			case RulesPackage.KEY_POLICY__EKEYS:
				setEKeys(EKEYS_EDEFAULT);
				return;
			case RulesPackage.KEY_POLICY__SAVED_REFERENCES:
				SAVED_REFERENCES__ESETTING_DELEGATE.dynamicUnset(this, null, 0);
				return;
			case RulesPackage.KEY_POLICY__ON_DUPLICATE:
				setOnDuplicate(ON_DUPLICATE_EDEFAULT);
				return;
			case RulesPackage.KEY_POLICY__SCOPE:
				setScope(SCOPE_EDEFAULT);
				return;
			case RulesPackage.KEY_POLICY__COMPARISON:
				setComparison(COMPARISON_EDEFAULT);
				return;
			case RulesPackage.KEY_POLICY__EMPTY_KEYS:
				setEmptyKeys(EMPTY_KEYS_EDEFAULT);
				return;
			case RulesPackage.KEY_POLICY__OTHERS:
				getOthers().clear();
				return;
			case RulesPackage.KEY_POLICY__DESCRIPTION:
				DESCRIPTION__ESETTING_DELEGATE.dynamicUnset(this, null, 0);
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
			case RulesPackage.KEY_POLICY__KEY:
				return KEY_EDEFAULT == null ? key != null : !KEY_EDEFAULT.equals(key);
			case RulesPackage.KEY_POLICY__EKEYS:
				return EKEYS_EDEFAULT == null ? eKeys != null : !EKEYS_EDEFAULT.equals(eKeys);
			case RulesPackage.KEY_POLICY__SAVED_REFERENCES:
				return SAVED_REFERENCES__ESETTING_DELEGATE.dynamicIsSet(this, null, 0);
			case RulesPackage.KEY_POLICY__ON_DUPLICATE:
				return onDuplicate != ON_DUPLICATE_EDEFAULT;
			case RulesPackage.KEY_POLICY__SCOPE:
				return scope != SCOPE_EDEFAULT;
			case RulesPackage.KEY_POLICY__COMPARISON:
				return comparison != COMPARISON_EDEFAULT;
			case RulesPackage.KEY_POLICY__EMPTY_KEYS:
				return emptyKeys != EMPTY_KEYS_EDEFAULT;
			case RulesPackage.KEY_POLICY__OTHERS:
				return others != null && !others.isEmpty();
			case RulesPackage.KEY_POLICY__DESCRIPTION:
				return DESCRIPTION__ESETTING_DELEGATE.dynamicIsSet(this, null, 0);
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
		result.append(" (key: ");
		result.append(key);
		result.append(", eKeys: ");
		result.append(eKeys);
		result.append(", onDuplicate: ");
		result.append(onDuplicate);
		result.append(", scope: ");
		result.append(scope);
		result.append(", comparison: ");
		result.append(comparison);
		result.append(", emptyKeys: ");
		result.append(emptyKeys);
		result.append(')');
		return result.toString();
	}

} //KeyPolicyImpl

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
import com.humanfactor.emf.vernacular.workbench.design.DomainElement;

import java.lang.reflect.InvocationTargetException;

import java.util.Collection;

import org.eclipse.emf.common.notify.Notification;

import org.eclipse.emf.common.util.EList;
import org.eclipse.emf.common.util.WrappedException;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.ENamedElement;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EOperation;
import org.eclipse.emf.ecore.EStructuralFeature;

import org.eclipse.emf.ecore.impl.ENotificationImpl;
import org.eclipse.emf.ecore.impl.MinimalEObjectImpl;

/**
 * <!-- begin-user-doc -->
 * An implementation of the model object '<em><b>Domain Element</b></em>'.
 * <!-- end-user-doc -->
 * <p>
 * The following features are implemented:
 * </p>
 * <ul>
 *   <li>{@link com.humanfactor.emf.vernacular.workbench.design.impl.DomainElementImpl#getElement <em>Element</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.workbench.design.impl.DomainElementImpl#getName <em>Name</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.workbench.design.impl.DomainElementImpl#isCustomized <em>Customized</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.workbench.design.impl.DomainElementImpl#getContexts <em>Contexts</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.workbench.design.impl.DomainElementImpl#getEntries <em>Entries</em>}</li>
 * </ul>
 *
 * @generated
 */
public abstract class DomainElementImpl extends MinimalEObjectImpl.Container implements DomainElement {
	/**
	 * The cached value of the '{@link #getElement() <em>Element</em>}' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getElement()
	 * @generated
	 * @ordered
	 */
	protected ENamedElement element;

	/**
	 * The cached setting delegate for the '{@link #getName() <em>Name</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getName()
	 * @generated
	 * @ordered
	 */
	protected EStructuralFeature.Internal.SettingDelegate NAME__ESETTING_DELEGATE = ((EStructuralFeature.Internal)DesignPackage.Literals.DOMAIN_ELEMENT__NAME).getSettingDelegate();

	/**
	 * The cached setting delegate for the '{@link #isCustomized() <em>Customized</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #isCustomized()
	 * @generated
	 * @ordered
	 */
	protected EStructuralFeature.Internal.SettingDelegate CUSTOMIZED__ESETTING_DELEGATE = ((EStructuralFeature.Internal)DesignPackage.Literals.DOMAIN_ELEMENT__CUSTOMIZED).getSettingDelegate();

	/**
	 * The cached setting delegate for the '{@link #getContexts() <em>Contexts</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getContexts()
	 * @generated
	 * @ordered
	 */
	protected EStructuralFeature.Internal.SettingDelegate CONTEXTS__ESETTING_DELEGATE = ((EStructuralFeature.Internal)DesignPackage.Literals.DOMAIN_ELEMENT__CONTEXTS).getSettingDelegate();

	/**
	 * The cached setting delegate for the '{@link #getEntries() <em>Entries</em>}' reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getEntries()
	 * @generated
	 * @ordered
	 */
	protected EStructuralFeature.Internal.SettingDelegate ENTRIES__ESETTING_DELEGATE = ((EStructuralFeature.Internal)DesignPackage.Literals.DOMAIN_ELEMENT__ENTRIES).getSettingDelegate();

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	protected DomainElementImpl() {
		super();
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	protected EClass eStaticClass() {
		return DesignPackage.Literals.DOMAIN_ELEMENT;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public ENamedElement getElement() {
		return element;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setElement(ENamedElement newElement) {
		ENamedElement oldElement = element;
		element = newElement;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, DesignPackage.DOMAIN_ELEMENT__ELEMENT, oldElement, element));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public String getName() {
		return (String)NAME__ESETTING_DELEGATE.dynamicGet(this, null, 0, true, false);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setName(String newName) {
		NAME__ESETTING_DELEGATE.dynamicSet(this, null, 0, newName);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public boolean isCustomized() {
		return (Boolean)CUSTOMIZED__ESETTING_DELEGATE.dynamicGet(this, null, 0, true, false);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setCustomized(boolean newCustomized) {
		CUSTOMIZED__ESETTING_DELEGATE.dynamicSet(this, null, 0, newCustomized);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public String getContexts() {
		return (String)CONTEXTS__ESETTING_DELEGATE.dynamicGet(this, null, 0, true, false);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setContexts(String newContexts) {
		CONTEXTS__ESETTING_DELEGATE.dynamicSet(this, null, 0, newContexts);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@SuppressWarnings("unchecked")
	@Override
	public EList<EObject> getEntries() {
		return (EList<EObject>)ENTRIES__ESETTING_DELEGATE.dynamicGet(this, null, 0, true, false);
	}

	/**
	 * The cached invocation delegate for the '{@link #resetToDefault() <em>Reset To Default</em>}' operation.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #resetToDefault()
	 * @generated
	 * @ordered
	 */
	protected static final EOperation.Internal.InvocationDelegate RESET_TO_DEFAULT__EINVOCATION_DELEGATE = ((EOperation.Internal)DesignPackage.Literals.DOMAIN_ELEMENT___RESET_TO_DEFAULT).getInvocationDelegate();

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void resetToDefault() {
		try {
			RESET_TO_DEFAULT__EINVOCATION_DELEGATE.dynamicInvoke(this, null);
		}
		catch (InvocationTargetException ite) {
			throw new WrappedException(ite);
		}
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public Object eGet(int featureID, boolean resolve, boolean coreType) {
		switch (featureID) {
			case DesignPackage.DOMAIN_ELEMENT__ELEMENT:
				return getElement();
			case DesignPackage.DOMAIN_ELEMENT__NAME:
				return getName();
			case DesignPackage.DOMAIN_ELEMENT__CUSTOMIZED:
				return isCustomized();
			case DesignPackage.DOMAIN_ELEMENT__CONTEXTS:
				return getContexts();
			case DesignPackage.DOMAIN_ELEMENT__ENTRIES:
				return getEntries();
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
			case DesignPackage.DOMAIN_ELEMENT__ELEMENT:
				setElement((ENamedElement)newValue);
				return;
			case DesignPackage.DOMAIN_ELEMENT__NAME:
				setName((String)newValue);
				return;
			case DesignPackage.DOMAIN_ELEMENT__CUSTOMIZED:
				setCustomized((Boolean)newValue);
				return;
			case DesignPackage.DOMAIN_ELEMENT__CONTEXTS:
				setContexts((String)newValue);
				return;
			case DesignPackage.DOMAIN_ELEMENT__ENTRIES:
				getEntries().clear();
				getEntries().addAll((Collection<? extends EObject>)newValue);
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
			case DesignPackage.DOMAIN_ELEMENT__ELEMENT:
				setElement((ENamedElement)null);
				return;
			case DesignPackage.DOMAIN_ELEMENT__NAME:
				NAME__ESETTING_DELEGATE.dynamicUnset(this, null, 0);
				return;
			case DesignPackage.DOMAIN_ELEMENT__CUSTOMIZED:
				CUSTOMIZED__ESETTING_DELEGATE.dynamicUnset(this, null, 0);
				return;
			case DesignPackage.DOMAIN_ELEMENT__CONTEXTS:
				CONTEXTS__ESETTING_DELEGATE.dynamicUnset(this, null, 0);
				return;
			case DesignPackage.DOMAIN_ELEMENT__ENTRIES:
				getEntries().clear();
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
			case DesignPackage.DOMAIN_ELEMENT__ELEMENT:
				return element != null;
			case DesignPackage.DOMAIN_ELEMENT__NAME:
				return NAME__ESETTING_DELEGATE.dynamicIsSet(this, null, 0);
			case DesignPackage.DOMAIN_ELEMENT__CUSTOMIZED:
				return CUSTOMIZED__ESETTING_DELEGATE.dynamicIsSet(this, null, 0);
			case DesignPackage.DOMAIN_ELEMENT__CONTEXTS:
				return CONTEXTS__ESETTING_DELEGATE.dynamicIsSet(this, null, 0);
			case DesignPackage.DOMAIN_ELEMENT__ENTRIES:
				return ENTRIES__ESETTING_DELEGATE.dynamicIsSet(this, null, 0);
		}
		return super.eIsSet(featureID);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public Object eInvoke(int operationID, EList<?> arguments) throws InvocationTargetException {
		switch (operationID) {
			case DesignPackage.DOMAIN_ELEMENT___RESET_TO_DEFAULT:
				resetToDefault();
				return null;
		}
		return super.eInvoke(operationID, arguments);
	}

} //DomainElementImpl

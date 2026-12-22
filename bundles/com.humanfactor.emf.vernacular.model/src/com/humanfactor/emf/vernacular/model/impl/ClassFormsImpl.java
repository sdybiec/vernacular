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

import com.humanfactor.emf.vernacular.model.ClassForms;
import com.humanfactor.emf.vernacular.model.FeatureForms;
import com.humanfactor.emf.vernacular.model.VernacularPackage;
import com.humanfactor.emf.vernacular.model.WizardPage;

import java.util.Collection;

import org.eclipse.emf.common.notify.NotificationChain;

import org.eclipse.emf.common.util.EList;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.InternalEObject;

import org.eclipse.emf.ecore.util.EObjectContainmentEList;
import org.eclipse.emf.ecore.util.InternalEList;

/**
 * <!-- begin-user-doc -->
 * An implementation of the model object '<em><b>Class Forms</b></em>'.
 * <!-- end-user-doc -->
 * <p>
 * The following features are implemented:
 * </p>
 * <ul>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.ClassFormsImpl#getWizard <em>Wizard</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.ClassFormsImpl#getForm <em>Form</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.ClassFormsImpl#getFeatures <em>Features</em>}</li>
 * </ul>
 *
 * @generated
 */
public class ClassFormsImpl extends ClassEntryImpl implements ClassForms {
	/**
	 * The cached value of the '{@link #getWizard() <em>Wizard</em>}' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getWizard()
	 * @generated
	 * @ordered
	 */
	protected EList<WizardPage> wizard;

	/**
	 * The cached value of the '{@link #getForm() <em>Form</em>}' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getForm()
	 * @generated
	 * @ordered
	 */
	protected EList<WizardPage> form;

	/**
	 * The cached value of the '{@link #getFeatures() <em>Features</em>}' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getFeatures()
	 * @generated
	 * @ordered
	 */
	protected EList<FeatureForms> features;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	protected ClassFormsImpl() {
		super();
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	protected EClass eStaticClass() {
		return VernacularPackage.Literals.CLASS_FORMS;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EList<WizardPage> getWizard() {
		if (wizard == null) {
			wizard = new EObjectContainmentEList<WizardPage>(WizardPage.class, this, VernacularPackage.CLASS_FORMS__WIZARD);
		}
		return wizard;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EList<WizardPage> getForm() {
		if (form == null) {
			form = new EObjectContainmentEList<WizardPage>(WizardPage.class, this, VernacularPackage.CLASS_FORMS__FORM);
		}
		return form;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EList<FeatureForms> getFeatures() {
		if (features == null) {
			features = new EObjectContainmentEList<FeatureForms>(FeatureForms.class, this, VernacularPackage.CLASS_FORMS__FEATURES);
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
			case VernacularPackage.CLASS_FORMS__WIZARD:
				return ((InternalEList<?>)getWizard()).basicRemove(otherEnd, msgs);
			case VernacularPackage.CLASS_FORMS__FORM:
				return ((InternalEList<?>)getForm()).basicRemove(otherEnd, msgs);
			case VernacularPackage.CLASS_FORMS__FEATURES:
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
			case VernacularPackage.CLASS_FORMS__WIZARD:
				return getWizard();
			case VernacularPackage.CLASS_FORMS__FORM:
				return getForm();
			case VernacularPackage.CLASS_FORMS__FEATURES:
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
			case VernacularPackage.CLASS_FORMS__WIZARD:
				getWizard().clear();
				getWizard().addAll((Collection<? extends WizardPage>)newValue);
				return;
			case VernacularPackage.CLASS_FORMS__FORM:
				getForm().clear();
				getForm().addAll((Collection<? extends WizardPage>)newValue);
				return;
			case VernacularPackage.CLASS_FORMS__FEATURES:
				getFeatures().clear();
				getFeatures().addAll((Collection<? extends FeatureForms>)newValue);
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
			case VernacularPackage.CLASS_FORMS__WIZARD:
				getWizard().clear();
				return;
			case VernacularPackage.CLASS_FORMS__FORM:
				getForm().clear();
				return;
			case VernacularPackage.CLASS_FORMS__FEATURES:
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
			case VernacularPackage.CLASS_FORMS__WIZARD:
				return wizard != null && !wizard.isEmpty();
			case VernacularPackage.CLASS_FORMS__FORM:
				return form != null && !form.isEmpty();
			case VernacularPackage.CLASS_FORMS__FEATURES:
				return features != null && !features.isEmpty();
		}
		return super.eIsSet(featureID);
	}

} //ClassFormsImpl

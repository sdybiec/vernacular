/**
 * Copyright (c) 2026 Vernacular contributors.
 * 
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0.
 * 
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.model;

import org.eclipse.emf.common.util.EList;

/**
 * <!-- begin-user-doc -->
 * A representation of the model object '<em><b>Class Forms</b></em>'.
 * <!-- end-user-doc -->
 *
 * <!-- begin-model-doc -->
 * How a class's objects are filled in.
 * <!-- end-model-doc -->
 *
 * <p>
 * The following features are supported:
 * </p>
 * <ul>
 *   <li>{@link com.humanfactor.emf.vernacular.model.ClassForms#getWizard <em>Wizard</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.ClassForms#getForm <em>Form</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.ClassForms#getFeatures <em>Features</em>}</li>
 * </ul>
 *
 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getClassForms()
 * @model
 * @generated
 */
public interface ClassForms extends ClassEntry {
	/**
	 * Returns the value of the '<em><b>Wizard</b></em>' containment reference list.
	 * The list contents are of type {@link com.humanfactor.emf.vernacular.model.WizardPage}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the value of the '<em>Wizard</em>' containment reference list.
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getClassForms_Wizard()
	 * @model containment="true"
	 * @generated
	 */
	EList<WizardPage> getWizard();

	/**
	 * Returns the value of the '<em><b>Form</b></em>' containment reference list.
	 * The list contents are of type {@link com.humanfactor.emf.vernacular.model.WizardPage}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The pages of the form for an existing object, such as in the Form view, when they should differ from its wizard's. Without them, the form uses the wizard's pages. Inherited by subclasses.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Form</em>' containment reference list.
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getClassForms_Form()
	 * @model containment="true"
	 * @generated
	 */
	EList<WizardPage> getForm();

	/**
	 * Returns the value of the '<em><b>Features</b></em>' containment reference list.
	 * The list contents are of type {@link com.humanfactor.emf.vernacular.model.FeatureForms}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * How the class's features are edited.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Features</em>' containment reference list.
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getClassForms_Features()
	 * @model containment="true"
	 * @generated
	 */
	EList<FeatureForms> getFeatures();

} // ClassForms

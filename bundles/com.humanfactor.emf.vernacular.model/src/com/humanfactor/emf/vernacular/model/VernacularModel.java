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

import org.eclipse.emf.ecore.EObject;

/**
 * <!-- begin-user-doc -->
 * A representation of the model object '<em><b>Model</b></em>'.
 * <!-- end-user-doc -->
 *
 * <!-- begin-model-doc -->
 * The root of a Vernacular model file.
 * <!-- end-model-doc -->
 *
 * <p>
 * The following features are supported:
 * </p>
 * <ul>
 *   <li>{@link com.humanfactor.emf.vernacular.model.VernacularModel#getPackageURI <em>Package URI</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.VernacularModel#getModelVersion <em>Model Version</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.VernacularModel#getClasses <em>Classes</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.VernacularModel#getEnums <em>Enums</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.VernacularModel#getPreferences <em>Preferences</em>}</li>
 * </ul>
 *
 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getVernacularModel()
 * @model
 * @generated
 */
public interface VernacularModel extends EObject {
	/**
	 * Returns the value of the '<em><b>Package URI</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The nsURI of the package the file describes, without the model version segment that Cambium adds.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Package URI</em>' attribute.
	 * @see #setPackageURI(String)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getVernacularModel_PackageURI()
	 * @model required="true"
	 * @generated
	 */
	String getPackageURI();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.VernacularModel#getPackageURI <em>Package URI</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Package URI</em>' attribute.
	 * @see #getPackageURI()
	 * @generated
	 */
	void setPackageURI(String value);

	/**
	 * Returns the value of the '<em><b>Model Version</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The model version the file was last checked against, such as 2.0.0.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Model Version</em>' attribute.
	 * @see #setModelVersion(String)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getVernacularModel_ModelVersion()
	 * @model
	 * @generated
	 */
	String getModelVersion();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.VernacularModel#getModelVersion <em>Model Version</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Model Version</em>' attribute.
	 * @see #getModelVersion()
	 * @generated
	 */
	void setModelVersion(String value);

	/**
	 * Returns the value of the '<em><b>Classes</b></em>' containment reference list.
	 * The list contents are of type {@link com.humanfactor.emf.vernacular.model.ClassSettings}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the value of the '<em>Classes</em>' containment reference list.
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getVernacularModel_Classes()
	 * @model containment="true"
	 * @generated
	 */
	EList<ClassSettings> getClasses();

	/**
	 * Returns the value of the '<em><b>Enums</b></em>' containment reference list.
	 * The list contents are of type {@link com.humanfactor.emf.vernacular.model.EnumSettings}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the value of the '<em>Enums</em>' containment reference list.
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getVernacularModel_Enums()
	 * @model containment="true"
	 * @generated
	 */
	EList<EnumSettings> getEnums();

	/**
	 * Returns the value of the '<em><b>Preferences</b></em>' containment reference list.
	 * The list contents are of type {@link com.humanfactor.emf.vernacular.model.PreferenceSettings}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The application's preferences, which its preference page shows and conditions and label templates read as $name.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Preferences</em>' containment reference list.
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getVernacularModel_Preferences()
	 * @model containment="true"
	 * @generated
	 */
	EList<PreferenceSettings> getPreferences();

} // VernacularModel

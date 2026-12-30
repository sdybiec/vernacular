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
 * The root of a Vernacular model file: a list for each context, whose entries name the class they are about.
 * <!-- end-model-doc -->
 *
 * <p>
 * The following features are supported:
 * </p>
 * <ul>
 *   <li>{@link com.humanfactor.emf.vernacular.model.VernacularModel#getPackageURI <em>Package URI</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.VernacularModel#getModelVersion <em>Model Version</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.VernacularModel#getLanguage <em>Language</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.VernacularModel#getEnums <em>Enums</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.VernacularModel#getIcons <em>Icons</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.VernacularModel#getNavigation <em>Navigation</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.VernacularModel#getForms <em>Forms</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.VernacularModel#getTables <em>Tables</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.VernacularModel#getDiagrams <em>Diagrams</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.VernacularModel#getActions <em>Actions</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.VernacularModel#getPrivacy <em>Privacy</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.VernacularModel#getPreferences <em>Preferences</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.VernacularModel#getPalette <em>Palette</em>}</li>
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
	 * Returns the value of the '<em><b>Language</b></em>' containment reference list.
	 * The list contents are of type {@link com.humanfactor.emf.vernacular.model.ClassLanguage}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * What classes and their features are called.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Language</em>' containment reference list.
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getVernacularModel_Language()
	 * @model containment="true"
	 * @generated
	 */
	EList<ClassLanguage> getLanguage();

	/**
	 * Returns the value of the '<em><b>Enums</b></em>' containment reference list.
	 * The list contents are of type {@link com.humanfactor.emf.vernacular.model.EnumLanguage}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * What enumerations' values are called.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Enums</em>' containment reference list.
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getVernacularModel_Enums()
	 * @model containment="true"
	 * @generated
	 */
	EList<EnumLanguage> getEnums();

	/**
	 * Returns the value of the '<em><b>Icons</b></em>' containment reference list.
	 * The list contents are of type {@link com.humanfactor.emf.vernacular.model.ClassIcons}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * What objects look like.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Icons</em>' containment reference list.
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getVernacularModel_Icons()
	 * @model containment="true"
	 * @generated
	 */
	EList<ClassIcons> getIcons();

	/**
	 * Returns the value of the '<em><b>Navigation</b></em>' containment reference list.
	 * The list contents are of type {@link com.humanfactor.emf.vernacular.model.ClassNavigation}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * How users find objects in the navigator.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Navigation</em>' containment reference list.
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getVernacularModel_Navigation()
	 * @model containment="true"
	 * @generated
	 */
	EList<ClassNavigation> getNavigation();

	/**
	 * Returns the value of the '<em><b>Forms</b></em>' containment reference list.
	 * The list contents are of type {@link com.humanfactor.emf.vernacular.model.ClassForms}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * How objects are filled in.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Forms</em>' containment reference list.
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getVernacularModel_Forms()
	 * @model containment="true"
	 * @generated
	 */
	EList<ClassForms> getForms();

	/**
	 * Returns the value of the '<em><b>Tables</b></em>' containment reference list.
	 * The list contents are of type {@link com.humanfactor.emf.vernacular.model.ClassTables}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * How objects are listed and compared.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Tables</em>' containment reference list.
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getVernacularModel_Tables()
	 * @model containment="true"
	 * @generated
	 */
	EList<ClassTables> getTables();

	/**
	 * Returns the value of the '<em><b>Diagrams</b></em>' containment reference list.
	 * The list contents are of type {@link com.humanfactor.emf.vernacular.model.ClassDiagrams}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * How objects are drawn.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Diagrams</em>' containment reference list.
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getVernacularModel_Diagrams()
	 * @model containment="true"
	 * @generated
	 */
	EList<ClassDiagrams> getDiagrams();

	/**
	 * Returns the value of the '<em><b>Actions</b></em>' containment reference list.
	 * The list contents are of type {@link com.humanfactor.emf.vernacular.model.ClassActions}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * What users can do to objects.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Actions</em>' containment reference list.
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getVernacularModel_Actions()
	 * @model containment="true"
	 * @generated
	 */
	EList<ClassActions> getActions();

	/**
	 * Returns the value of the '<em><b>Privacy</b></em>' containment reference list.
	 * The list contents are of type {@link com.humanfactor.emf.vernacular.model.ClassPrivacy}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * What is private about objects.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Privacy</em>' containment reference list.
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getVernacularModel_Privacy()
	 * @model containment="true"
	 * @generated
	 */
	EList<ClassPrivacy> getPrivacy();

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

	/**
	 * Returns the value of the '<em><b>Palette</b></em>' containment reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The application's colors, for its icons.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Palette</em>' containment reference.
	 * @see #setPalette(Palette)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getVernacularModel_Palette()
	 * @model containment="true"
	 * @generated
	 */
	Palette getPalette();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.VernacularModel#getPalette <em>Palette</em>}' containment reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Palette</em>' containment reference.
	 * @see #getPalette()
	 * @generated
	 */
	void setPalette(Palette value);

} // VernacularModel

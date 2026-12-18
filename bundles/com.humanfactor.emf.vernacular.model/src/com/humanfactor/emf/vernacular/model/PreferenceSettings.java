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
 * A representation of the model object '<em><b>Preference Settings</b></em>'.
 * <!-- end-user-doc -->
 *
 * <!-- begin-model-doc -->
 * A typed setting the user can change on the application's preference page.
 * <!-- end-model-doc -->
 *
 * <p>
 * The following features are supported:
 * </p>
 * <ul>
 *   <li>{@link com.humanfactor.emf.vernacular.model.PreferenceSettings#getName <em>Name</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.PreferenceSettings#getType <em>Type</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.PreferenceSettings#getDefaultValue <em>Default Value</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.PreferenceSettings#getLabel <em>Label</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.PreferenceSettings#getCategory <em>Category</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.PreferenceSettings#getChoices <em>Choices</em>}</li>
 * </ul>
 *
 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getPreferenceSettings()
 * @model
 * @generated
 */
public interface PreferenceSettings extends EObject {
	/**
	 * Returns the value of the '<em><b>Name</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The name conditions and label templates use, after $: a Java identifier.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Name</em>' attribute.
	 * @see #setName(String)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getPreferenceSettings_Name()
	 * @model required="true"
	 * @generated
	 */
	String getName();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.PreferenceSettings#getName <em>Name</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Name</em>' attribute.
	 * @see #getName()
	 * @generated
	 */
	void setName(String value);

	/**
	 * Returns the value of the '<em><b>Type</b></em>' attribute.
	 * The literals are from the enumeration {@link com.humanfactor.emf.vernacular.model.PreferenceKind}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the value of the '<em>Type</em>' attribute.
	 * @see com.humanfactor.emf.vernacular.model.PreferenceKind
	 * @see #setType(PreferenceKind)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getPreferenceSettings_Type()
	 * @model
	 * @generated
	 */
	PreferenceKind getType();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.PreferenceSettings#getType <em>Type</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Type</em>' attribute.
	 * @see com.humanfactor.emf.vernacular.model.PreferenceKind
	 * @see #getType()
	 * @generated
	 */
	void setType(PreferenceKind value);

	/**
	 * Returns the value of the '<em><b>Default Value</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * Its value until the user changes it, as text; unset means false, 0, empty or the first choice.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Default Value</em>' attribute.
	 * @see #setDefaultValue(String)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getPreferenceSettings_DefaultValue()
	 * @model
	 * @generated
	 */
	String getDefaultValue();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.PreferenceSettings#getDefaultValue <em>Default Value</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Default Value</em>' attribute.
	 * @see #getDefaultValue()
	 * @generated
	 */
	void setDefaultValue(String value);

	/**
	 * Returns the value of the '<em><b>Label</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * What the preference page calls it; unset, a name made from its name. A label starting with % is a key looked up in the properties file beside the Vernacular model file.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Label</em>' attribute.
	 * @see #setLabel(String)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getPreferenceSettings_Label()
	 * @model
	 * @generated
	 */
	String getLabel();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.PreferenceSettings#getLabel <em>Label</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Label</em>' attribute.
	 * @see #getLabel()
	 * @generated
	 */
	void setLabel(String value);

	/**
	 * Returns the value of the '<em><b>Category</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The preference page it is on; unset, the application's main page.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Category</em>' attribute.
	 * @see #setCategory(String)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getPreferenceSettings_Category()
	 * @model
	 * @generated
	 */
	String getCategory();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.PreferenceSettings#getCategory <em>Category</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Category</em>' attribute.
	 * @see #getCategory()
	 * @generated
	 */
	void setCategory(String value);

	/**
	 * Returns the value of the '<em><b>Choices</b></em>' attribute list.
	 * The list contents are of type {@link java.lang.String}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The values a choice offers.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Choices</em>' attribute list.
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getPreferenceSettings_Choices()
	 * @model
	 * @generated
	 */
	EList<String> getChoices();

} // PreferenceSettings

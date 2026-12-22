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


/**
 * <!-- begin-user-doc -->
 * A representation of the model object '<em><b>Feature Forms</b></em>'.
 * <!-- end-user-doc -->
 *
 * <!-- begin-model-doc -->
 * How a feature is edited, wherever it is: in forms, wizards, tables and the property sheet.
 * <!-- end-model-doc -->
 *
 * <p>
 * The following features are supported:
 * </p>
 * <ul>
 *   <li>{@link com.humanfactor.emf.vernacular.model.FeatureForms#getEditor <em>Editor</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.FeatureForms#getReadOnlyWhen <em>Read Only When</em>}</li>
 * </ul>
 *
 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getFeatureForms()
 * @model
 * @generated
 */
public interface FeatureForms extends FeatureEntry {
	/**
	 * Returns the value of the '<em><b>Editor</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The name of the property editor for the feature.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Editor</em>' attribute.
	 * @see #setEditor(String)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getFeatureForms_Editor()
	 * @model
	 * @generated
	 */
	String getEditor();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.FeatureForms#getEditor <em>Editor</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Editor</em>' attribute.
	 * @see #getEditor()
	 * @generated
	 */
	void setEditor(String value);

	/**
	 * Returns the value of the '<em><b>Read Only When</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * A condition of the object, as for decorators, under which the feature can't be changed, such as checkedOut or status = lost.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Read Only When</em>' attribute.
	 * @see #setReadOnlyWhen(String)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getFeatureForms_ReadOnlyWhen()
	 * @model
	 * @generated
	 */
	String getReadOnlyWhen();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.FeatureForms#getReadOnlyWhen <em>Read Only When</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Read Only When</em>' attribute.
	 * @see #getReadOnlyWhen()
	 * @generated
	 */
	void setReadOnlyWhen(String value);

} // FeatureForms

/**
 * Copyright (c) 2026 Vernacular contributors.
 * 
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0.
 * 
 * SPDX-License-Identifier: EPL-2.0
 */
package org.vernacular.model;

import org.eclipse.emf.ecore.EObject;

/**
 * <!-- begin-user-doc -->
 * A representation of the model object '<em><b>Feature Settings</b></em>'.
 * <!-- end-user-doc -->
 *
 * <!-- begin-model-doc -->
 * The settings for one feature that its class declares.
 * <!-- end-model-doc -->
 *
 * <p>
 * The following features are supported:
 * </p>
 * <ul>
 *   <li>{@link org.vernacular.model.FeatureSettings#getName <em>Name</em>}</li>
 *   <li>{@link org.vernacular.model.FeatureSettings#getGrouping <em>Grouping</em>}</li>
 *   <li>{@link org.vernacular.model.FeatureSettings#getPartitioning <em>Partitioning</em>}</li>
 *   <li>{@link org.vernacular.model.FeatureSettings#getEditor <em>Editor</em>}</li>
 * </ul>
 *
 * @see org.vernacular.model.VernacularPackage#getFeatureSettings()
 * @model
 * @generated
 */
public interface FeatureSettings extends EObject {
	/**
	 * Returns the value of the '<em><b>Name</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the value of the '<em>Name</em>' attribute.
	 * @see #setName(String)
	 * @see org.vernacular.model.VernacularPackage#getFeatureSettings_Name()
	 * @model required="true"
	 * @generated
	 */
	String getName();

	/**
	 * Sets the value of the '{@link org.vernacular.model.FeatureSettings#getName <em>Name</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Name</em>' attribute.
	 * @see #getName()
	 * @generated
	 */
	void setName(String value);

	/**
	 * Returns the value of the '<em><b>Grouping</b></em>' containment reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the value of the '<em>Grouping</em>' containment reference.
	 * @see #setGrouping(Grouping)
	 * @see org.vernacular.model.VernacularPackage#getFeatureSettings_Grouping()
	 * @model containment="true"
	 * @generated
	 */
	Grouping getGrouping();

	/**
	 * Sets the value of the '{@link org.vernacular.model.FeatureSettings#getGrouping <em>Grouping</em>}' containment reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Grouping</em>' containment reference.
	 * @see #getGrouping()
	 * @generated
	 */
	void setGrouping(Grouping value);

	/**
	 * Returns the value of the '<em><b>Partitioning</b></em>' containment reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the value of the '<em>Partitioning</em>' containment reference.
	 * @see #setPartitioning(Partitioning)
	 * @see org.vernacular.model.VernacularPackage#getFeatureSettings_Partitioning()
	 * @model containment="true"
	 * @generated
	 */
	Partitioning getPartitioning();

	/**
	 * Sets the value of the '{@link org.vernacular.model.FeatureSettings#getPartitioning <em>Partitioning</em>}' containment reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Partitioning</em>' containment reference.
	 * @see #getPartitioning()
	 * @generated
	 */
	void setPartitioning(Partitioning value);

	/**
	 * Returns the value of the '<em><b>Editor</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The name of the property editor for the feature.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Editor</em>' attribute.
	 * @see #setEditor(String)
	 * @see org.vernacular.model.VernacularPackage#getFeatureSettings_Editor()
	 * @model
	 * @generated
	 */
	String getEditor();

	/**
	 * Sets the value of the '{@link org.vernacular.model.FeatureSettings#getEditor <em>Editor</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Editor</em>' attribute.
	 * @see #getEditor()
	 * @generated
	 */
	void setEditor(String value);

} // FeatureSettings

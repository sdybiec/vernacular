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

import org.eclipse.emf.ecore.EStructuralFeature;


/**
 * <!-- begin-user-doc -->
 * A representation of the model object '<em><b>Feature Column</b></em>'.
 * <!-- end-user-doc -->
 *
 * <p>
 * The following features are supported:
 * </p>
 * <ul>
 *   <li>{@link com.humanfactor.emf.vernacular.model.FeatureColumn#getFeature <em>Feature</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.FeatureColumn#getTarget <em>Target</em>}</li>
 * </ul>
 *
 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getFeatureColumn()
 * @model
 * @generated
 */
public interface FeatureColumn extends Column {
	/**
	 * Returns the value of the '<em><b>Feature</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the value of the '<em>Feature</em>' attribute.
	 * @see #setFeature(String)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getFeatureColumn_Feature()
	 * @model required="true"
	 * @generated
	 */
	String getFeature();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.FeatureColumn#getFeature <em>Feature</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Feature</em>' attribute.
	 * @see #getFeature()
	 * @generated
	 */
	void setFeature(String value);

	/**
	 * Returns the value of the '<em><b>Target</b></em>' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The feature the column names, or none for a path. Found by the name and set by writing it.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Target</em>' reference.
	 * @see #setTarget(EStructuralFeature)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getFeatureColumn_Target()
	 * @model resolveProxies="false" transient="true" volatile="true" derived="true"
	 *        annotation="http://www.humanfactor.com/vernacular/behavior"
	 * @generated
	 */
	EStructuralFeature getTarget();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.FeatureColumn#getTarget <em>Target</em>}' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Target</em>' reference.
	 * @see #getTarget()
	 * @generated
	 */
	void setTarget(EStructuralFeature value);

} // FeatureColumn

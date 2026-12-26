/**
 * Copyright (c) 2026 Vernacular contributors.
 * 
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0.
 * 
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.workbench.rules;


/**
 * <!-- begin-user-doc -->
 * A representation of the model object '<em><b>Ruled Feature</b></em>'.
 * <!-- end-user-doc -->
 *
 * <!-- begin-model-doc -->
 * A feature that a class of the model declares.
 * <!-- end-model-doc -->
 *
 * <p>
 * The following features are supported:
 * </p>
 * <ul>
 *   <li>{@link com.humanfactor.emf.vernacular.workbench.rules.RuledFeature#getKeyPolicy <em>Key Policy</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.workbench.rules.RuledFeature#getSummary <em>Summary</em>}</li>
 * </ul>
 *
 * @see com.humanfactor.emf.vernacular.workbench.rules.RulesPackage#getRuledFeature()
 * @model
 * @generated
 */
public interface RuledFeature extends RuledElement {

	/**
	 * Returns the value of the '<em><b>Key Policy</b></em>' containment reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * What tells the objects in this list apart, and what to do about two that are the same, or none.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Key Policy</em>' containment reference.
	 * @see #setKeyPolicy(KeyPolicy)
	 * @see com.humanfactor.emf.vernacular.workbench.rules.RulesPackage#getRuledFeature_KeyPolicy()
	 * @model containment="true"
	 * @generated
	 */
	KeyPolicy getKeyPolicy();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.workbench.rules.RuledFeature#getKeyPolicy <em>Key Policy</em>}' containment reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Key Policy</em>' containment reference.
	 * @see #getKeyPolicy()
	 * @generated
	 */
	void setKeyPolicy(KeyPolicy value);

	/**
	 * Returns the value of the '<em><b>Summary</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The rules it declares, in short, or nothing if none.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Summary</em>' attribute.
	 * @see #setSummary(String)
	 * @see com.humanfactor.emf.vernacular.workbench.rules.RulesPackage#getRuledFeature_Summary()
	 * @model transient="true" volatile="true" derived="true"
	 *        annotation="http://www.humanfactor.com/vernacular/behavior"
	 * @generated
	 */
	String getSummary();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.workbench.rules.RuledFeature#getSummary <em>Summary</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Summary</em>' attribute.
	 * @see #getSummary()
	 * @generated
	 */
	void setSummary(String value);
} // RuledFeature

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

import org.eclipse.emf.common.util.EList;

/**
 * <!-- begin-user-doc -->
 * A representation of the model object '<em><b>Ruled Class</b></em>'.
 * <!-- end-user-doc -->
 *
 * <!-- begin-model-doc -->
 * A class of the model, whose own rules are conditions that each of its objects must meet.
 * <!-- end-model-doc -->
 *
 * <p>
 * The following features are supported:
 * </p>
 * <ul>
 *   <li>{@link com.humanfactor.emf.vernacular.workbench.rules.RuledClass#getFeatures <em>Features</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.workbench.rules.RuledClass#getSuperTypes <em>Super Types</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.workbench.rules.RuledClass#getInherited <em>Inherited</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.workbench.rules.RuledClass#getSummary <em>Summary</em>}</li>
 * </ul>
 *
 * @see com.humanfactor.emf.vernacular.workbench.rules.RulesPackage#getRuledClass()
 * @model
 * @generated
 */
public interface RuledClass extends RuledElement {
	/**
	 * Returns the value of the '<em><b>Features</b></em>' containment reference list.
	 * The list contents are of type {@link com.humanfactor.emf.vernacular.workbench.rules.RuledFeature}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The features the class declares.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Features</em>' containment reference list.
	 * @see com.humanfactor.emf.vernacular.workbench.rules.RulesPackage#getRuledClass_Features()
	 * @model containment="true" changeable="false"
	 * @generated
	 */
	EList<RuledFeature> getFeatures();

	/**
	 * Returns the value of the '<em><b>Super Types</b></em>' reference list.
	 * The list contents are of type {@link com.humanfactor.emf.vernacular.workbench.rules.RuledClass}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The classes it extends, directly or not, that are in the same file.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Super Types</em>' reference list.
	 * @see com.humanfactor.emf.vernacular.workbench.rules.RulesPackage#getRuledClass_SuperTypes()
	 * @model resolveProxies="false" transient="true"
	 * @generated
	 */
	EList<RuledClass> getSuperTypes();

	/**
	 * Returns the value of the '<em><b>Inherited</b></em>' attribute list.
	 * The list contents are of type {@link java.lang.String}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The rules of the classes it extends, which its objects must meet too.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Inherited</em>' attribute list.
	 * @see com.humanfactor.emf.vernacular.workbench.rules.RulesPackage#getRuledClass_Inherited()
	 * @model transient="true" volatile="true" derived="true"
	 *        annotation="http://www.humanfactor.com/vernacular/behavior"
	 * @generated
	 */
	EList<String> getInherited();

	/**
	 * Returns the value of the '<em><b>Summary</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * How many rules the class and its features declare, or nothing if none.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Summary</em>' attribute.
	 * @see #setSummary(String)
	 * @see com.humanfactor.emf.vernacular.workbench.rules.RulesPackage#getRuledClass_Summary()
	 * @model transient="true" volatile="true" derived="true"
	 *        annotation="http://www.humanfactor.com/vernacular/behavior"
	 * @generated
	 */
	String getSummary();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.workbench.rules.RuledClass#getSummary <em>Summary</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Summary</em>' attribute.
	 * @see #getSummary()
	 * @generated
	 */
	void setSummary(String value);

} // RuledClass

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

import org.eclipse.emf.ecore.ENamedElement;
import org.eclipse.emf.ecore.EObject;

/**
 * <!-- begin-user-doc -->
 * A representation of the model object '<em><b>Ruled Element</b></em>'.
 * <!-- end-user-doc -->
 *
 * <!-- begin-model-doc -->
 * A part of a model that can declare validation rules, and those it declares.
 * <!-- end-model-doc -->
 *
 * <p>
 * The following features are supported:
 * </p>
 * <ul>
 *   <li>{@link com.humanfactor.emf.vernacular.workbench.rules.RuledElement#getElement <em>Element</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.workbench.rules.RuledElement#getRules <em>Rules</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.workbench.rules.RuledElement#getOthers <em>Others</em>}</li>
 * </ul>
 *
 * @see com.humanfactor.emf.vernacular.workbench.rules.RulesPackage#getRuledElement()
 * @model abstract="true"
 * @generated
 */
public interface RuledElement extends EObject {
	/**
	 * Returns the value of the '<em><b>Element</b></em>' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The part of the model this stands for.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Element</em>' reference.
	 * @see #setElement(ENamedElement)
	 * @see com.humanfactor.emf.vernacular.workbench.rules.RulesPackage#getRuledElement_Element()
	 * @model resolveProxies="false" transient="true"
	 * @generated
	 */
	ENamedElement getElement();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.workbench.rules.RuledElement#getElement <em>Element</em>}' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Element</em>' reference.
	 * @see #getElement()
	 * @generated
	 */
	void setElement(ENamedElement value);

	/**
	 * Returns the value of the '<em><b>Rules</b></em>' containment reference list.
	 * The list contents are of type {@link com.humanfactor.emf.vernacular.workbench.rules.Rule}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The rules it declares, in order.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Rules</em>' containment reference list.
	 * @see com.humanfactor.emf.vernacular.workbench.rules.RulesPackage#getRuledElement_Rules()
	 * @model containment="true"
	 * @generated
	 */
	EList<Rule> getRules();

	/**
	 * Returns the value of the '<em><b>Others</b></em>' containment reference list.
	 * The list contents are of type {@link com.humanfactor.emf.vernacular.workbench.rules.OtherDetail}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * What its annotation says besides, such as a misspelled setting. It is kept as it is until it is deleted.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Others</em>' containment reference list.
	 * @see com.humanfactor.emf.vernacular.workbench.rules.RulesPackage#getRuledElement_Others()
	 * @model containment="true"
	 * @generated
	 */
	EList<OtherDetail> getOthers();

} // RuledElement

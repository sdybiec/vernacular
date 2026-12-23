/**
 * Copyright (c) 2026 Vernacular contributors.
 * 
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0.
 * 
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.workbench.design;

import org.eclipse.emf.common.util.EList;

import org.eclipse.emf.ecore.ENamedElement;
import org.eclipse.emf.ecore.EObject;

/**
 * <!-- begin-user-doc -->
 * A representation of the model object '<em><b>Domain Element</b></em>'.
 * <!-- end-user-doc -->
 *
 * <!-- begin-model-doc -->
 * A part of the application's model and what the file says about it.
 * <!-- end-model-doc -->
 *
 * <p>
 * The following features are supported:
 * </p>
 * <ul>
 *   <li>{@link com.humanfactor.emf.vernacular.workbench.design.DomainElement#getElement <em>Element</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.workbench.design.DomainElement#getName <em>Name</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.workbench.design.DomainElement#isCustomized <em>Customized</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.workbench.design.DomainElement#getContexts <em>Contexts</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.workbench.design.DomainElement#getEntries <em>Entries</em>}</li>
 * </ul>
 *
 * @see com.humanfactor.emf.vernacular.workbench.design.DesignPackage#getDomainElement()
 * @model abstract="true"
 * @generated
 */
public interface DomainElement extends EObject {
	/**
	 * Returns the value of the '<em><b>Element</b></em>' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The part of the model this stands for.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Element</em>' reference.
	 * @see #setElement(ENamedElement)
	 * @see com.humanfactor.emf.vernacular.workbench.design.DesignPackage#getDomainElement_Element()
	 * @model resolveProxies="false" transient="true"
	 * @generated
	 */
	ENamedElement getElement();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.workbench.design.DomainElement#getElement <em>Element</em>}' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Element</em>' reference.
	 * @see #getElement()
	 * @generated
	 */
	void setElement(ENamedElement value);

	/**
	 * Returns the value of the '<em><b>Name</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * Its name in the model.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Name</em>' attribute.
	 * @see #setName(String)
	 * @see com.humanfactor.emf.vernacular.workbench.design.DesignPackage#getDomainElement_Name()
	 * @model transient="true" volatile="true" derived="true"
	 *        annotation="http://www.humanfactor.com/vernacular/behavior"
	 * @generated
	 */
	String getName();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.workbench.design.DomainElement#getName <em>Name</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Name</em>' attribute.
	 * @see #getName()
	 * @generated
	 */
	void setName(String value);

	/**
	 * Returns the value of the '<em><b>Customized</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * Whether the file says anything about it.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Customized</em>' attribute.
	 * @see #setCustomized(boolean)
	 * @see com.humanfactor.emf.vernacular.workbench.design.DesignPackage#getDomainElement_Customized()
	 * @model transient="true" volatile="true" derived="true"
	 *        annotation="http://www.humanfactor.com/vernacular/behavior"
	 * @generated
	 */
	boolean isCustomized();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.workbench.design.DomainElement#isCustomized <em>Customized</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Customized</em>' attribute.
	 * @see #isCustomized()
	 * @generated
	 */
	void setCustomized(boolean value);

	/**
	 * Returns the value of the '<em><b>Contexts</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The contexts that customize it, such as Language, Forms.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Contexts</em>' attribute.
	 * @see #setContexts(String)
	 * @see com.humanfactor.emf.vernacular.workbench.design.DesignPackage#getDomainElement_Contexts()
	 * @model transient="true" volatile="true" derived="true"
	 *        annotation="http://www.humanfactor.com/vernacular/behavior"
	 * @generated
	 */
	String getContexts();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.workbench.design.DomainElement#getContexts <em>Contexts</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Contexts</em>' attribute.
	 * @see #getContexts()
	 * @generated
	 */
	void setContexts(String value);

	/**
	 * Returns the value of the '<em><b>Entries</b></em>' reference list.
	 * The list contents are of type {@link org.eclipse.emf.ecore.EObject}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * Its entries in the file, one for each context that customizes it.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Entries</em>' reference list.
	 * @see com.humanfactor.emf.vernacular.workbench.design.DesignPackage#getDomainElement_Entries()
	 * @model resolveProxies="false" transient="true" volatile="true" derived="true"
	 *        annotation="http://www.humanfactor.com/vernacular/behavior"
	 * @generated
	 */
	EList<EObject> getEntries();

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * Removes everything the file says about this part of the model, including a class's features, so it is presented as by default.
	 * <!-- end-model-doc -->
	 * @model annotation="http://www.humanfactor.com/vernacular/behavior"
	 * @generated
	 */
	void resetToDefault();

} // DomainElement

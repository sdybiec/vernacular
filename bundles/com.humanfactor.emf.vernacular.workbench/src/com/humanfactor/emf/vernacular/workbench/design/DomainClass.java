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

/**
 * <!-- begin-user-doc -->
 * A representation of the model object '<em><b>Domain Class</b></em>'.
 * <!-- end-user-doc -->
 *
 * <!-- begin-model-doc -->
 * A class of the application's model.
 * <!-- end-model-doc -->
 *
 * <p>
 * The following features are supported:
 * </p>
 * <ul>
 *   <li>{@link com.humanfactor.emf.vernacular.workbench.design.DomainClass#getFeatures <em>Features</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.workbench.design.DomainClass#getSuperTypes <em>Super Types</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.workbench.design.DomainClass#getInherited <em>Inherited</em>}</li>
 * </ul>
 *
 * @see com.humanfactor.emf.vernacular.workbench.design.DesignPackage#getDomainClass()
 * @model
 * @generated
 */
public interface DomainClass extends DomainType {
	/**
	 * Returns the value of the '<em><b>Features</b></em>' containment reference list.
	 * The list contents are of type {@link com.humanfactor.emf.vernacular.workbench.design.DomainFeature}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The features the class declares, customized or not.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Features</em>' containment reference list.
	 * @see com.humanfactor.emf.vernacular.workbench.design.DesignPackage#getDomainClass_Features()
	 * @model containment="true" changeable="false"
	 * @generated
	 */
	EList<DomainFeature> getFeatures();

	/**
	 * Returns the value of the '<em><b>Super Types</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The classes it extends.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Super Types</em>' attribute.
	 * @see #setSuperTypes(String)
	 * @see com.humanfactor.emf.vernacular.workbench.design.DesignPackage#getDomainClass_SuperTypes()
	 * @model transient="true" volatile="true" derived="true"
	 *        annotation="http://www.humanfactor.com/vernacular/behavior"
	 * @generated
	 */
	String getSuperTypes();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.workbench.design.DomainClass#getSuperTypes <em>Super Types</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Super Types</em>' attribute.
	 * @see #getSuperTypes()
	 * @generated
	 */
	void setSuperTypes(String value);

	/**
	 * Returns the value of the '<em><b>Inherited</b></em>' attribute list.
	 * The list contents are of type {@link java.lang.String}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * What the file sets for the classes it extends that applies to it too, because it has no setting of its own or adds to theirs.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Inherited</em>' attribute list.
	 * @see com.humanfactor.emf.vernacular.workbench.design.DesignPackage#getDomainClass_Inherited()
	 * @model transient="true" volatile="true" derived="true"
	 *        annotation="http://www.humanfactor.com/vernacular/behavior"
	 * @generated
	 */
	EList<String> getInherited();

} // DomainClass

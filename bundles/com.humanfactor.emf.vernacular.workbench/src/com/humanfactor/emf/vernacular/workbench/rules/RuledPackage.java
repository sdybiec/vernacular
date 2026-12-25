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

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;

/**
 * <!-- begin-user-doc -->
 * A representation of the model object '<em><b>Ruled Package</b></em>'.
 * <!-- end-user-doc -->
 *
 * <!-- begin-model-doc -->
 * The validation rules of an Ecore file, by the parts of its package. They are read from the annotations and written back to them.
 * <!-- end-model-doc -->
 *
 * <p>
 * The following features are supported:
 * </p>
 * <ul>
 *   <li>{@link com.humanfactor.emf.vernacular.workbench.rules.RuledPackage#getDescribed <em>Described</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.workbench.rules.RuledPackage#getTypes <em>Types</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.workbench.rules.RuledPackage#getPackages <em>Packages</em>}</li>
 * </ul>
 *
 * @see com.humanfactor.emf.vernacular.workbench.rules.RulesPackage#getRuledPackage()
 * @model
 * @generated
 */
public interface RuledPackage extends EObject {
	/**
	 * Returns the value of the '<em><b>Described</b></em>' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The package.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Described</em>' reference.
	 * @see #setDescribed(EPackage)
	 * @see com.humanfactor.emf.vernacular.workbench.rules.RulesPackage#getRuledPackage_Described()
	 * @model resolveProxies="false" transient="true"
	 * @generated
	 */
	EPackage getDescribed();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.workbench.rules.RuledPackage#getDescribed <em>Described</em>}' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Described</em>' reference.
	 * @see #getDescribed()
	 * @generated
	 */
	void setDescribed(EPackage value);

	/**
	 * Returns the value of the '<em><b>Types</b></em>' containment reference list.
	 * The list contents are of type {@link com.humanfactor.emf.vernacular.workbench.rules.RuledClass}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The classes of the package, in its order, with rules or not.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Types</em>' containment reference list.
	 * @see com.humanfactor.emf.vernacular.workbench.rules.RulesPackage#getRuledPackage_Types()
	 * @model containment="true" changeable="false"
	 * @generated
	 */
	EList<RuledClass> getTypes();

	/**
	 * Returns the value of the '<em><b>Packages</b></em>' containment reference list.
	 * The list contents are of type {@link com.humanfactor.emf.vernacular.workbench.rules.RuledPackage}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The packages nested in it, and any others in the same file.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Packages</em>' containment reference list.
	 * @see com.humanfactor.emf.vernacular.workbench.rules.RulesPackage#getRuledPackage_Packages()
	 * @model containment="true" changeable="false"
	 * @generated
	 */
	EList<RuledPackage> getPackages();

} // RuledPackage

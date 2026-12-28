/**
 * Copyright (c) 2026 Vernacular contributors.
 * 
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0.
 * 
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.examples.athenaeum.circulation;

import com.humanfactor.emf.vernacular.examples.athenaeum.people.Employee;

import org.eclipse.emf.common.util.EList;

import org.eclipse.emf.ecore.EObject;

/**
 * <!-- begin-user-doc -->
 * A representation of the model object '<em><b>Branch</b></em>'.
 * <!-- end-user-doc -->
 *
 * <!-- begin-model-doc -->
 * A building of the library, with its own copies and staff.
 * <!-- end-model-doc -->
 *
 * <p>
 * The following features are supported:
 * </p>
 * <ul>
 *   <li>{@link com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Branch#getName <em>Name</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Branch#getAddress <em>Address</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Branch#getManager <em>Manager</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Branch#getStaff <em>Staff</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Branch#getCopies <em>Copies</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Branch#getLoans <em>Loans</em>}</li>
 * </ul>
 *
 * @see com.humanfactor.emf.vernacular.examples.athenaeum.circulation.CirculationPackage#getBranch()
 * @model
 * @generated
 */
public interface Branch extends EObject {
	/**
	 * Returns the value of the '<em><b>Name</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * What the branch is called.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Name</em>' attribute.
	 * @see #setName(String)
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.circulation.CirculationPackage#getBranch_Name()
	 * @model annotation="http://www.humanfactor.com/vernacular/validation notBlank='true'"
	 * @generated
	 */
	String getName();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Branch#getName <em>Name</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Name</em>' attribute.
	 * @see #getName()
	 * @generated
	 */
	void setName(String value);

	/**
	 * Returns the value of the '<em><b>Address</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * Where it is.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Address</em>' attribute.
	 * @see #setAddress(String)
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.circulation.CirculationPackage#getBranch_Address()
	 * @model
	 * @generated
	 */
	String getAddress();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Branch#getAddress <em>Address</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Address</em>' attribute.
	 * @see #getAddress()
	 * @generated
	 */
	void setAddress(String value);

	/**
	 * Returns the value of the '<em><b>Manager</b></em>' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * Who runs the branch.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Manager</em>' reference.
	 * @see #setManager(Employee)
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.circulation.CirculationPackage#getBranch_Manager()
	 * @model
	 * @generated
	 */
	Employee getManager();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Branch#getManager <em>Manager</em>}' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Manager</em>' reference.
	 * @see #getManager()
	 * @generated
	 */
	void setManager(Employee value);

	/**
	 * Returns the value of the '<em><b>Staff</b></em>' reference list.
	 * The list contents are of type {@link com.humanfactor.emf.vernacular.examples.athenaeum.people.Employee}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * Who works there.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Staff</em>' reference list.
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.circulation.CirculationPackage#getBranch_Staff()
	 * @model
	 * @generated
	 */
	EList<Employee> getStaff();

	/**
	 * Returns the value of the '<em><b>Copies</b></em>' containment reference list.
	 * The list contents are of type {@link com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Copy}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The copies that belong to the branch.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Copies</em>' containment reference list.
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.circulation.CirculationPackage#getBranch_Copies()
	 * @model containment="true"
	 *        annotation="http://humanfactor.com/emf/conflict key='barcode' key.onDuplicate='conflict'"
	 * @generated
	 */
	EList<Copy> getCopies();

	/**
	 * Returns the value of the '<em><b>Loans</b></em>' containment reference list.
	 * The list contents are of type {@link com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Loan}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * What was borrowed there, now or earlier.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Loans</em>' containment reference list.
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.circulation.CirculationPackage#getBranch_Loans()
	 * @model containment="true"
	 * @generated
	 */
	EList<Loan> getLoans();

} // Branch

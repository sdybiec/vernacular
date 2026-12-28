/**
 * Copyright (c) 2026 Vernacular contributors.
 * 
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0.
 * 
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.examples.athenaeum;

import com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Book;
import com.humanfactor.emf.vernacular.examples.athenaeum.catalog.ReadingList;
import com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Recording;
import com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Writer;

import com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Branch;

import com.humanfactor.emf.vernacular.examples.athenaeum.people.Borrower;
import com.humanfactor.emf.vernacular.examples.athenaeum.people.Employee;

import org.eclipse.emf.common.util.EList;

import org.eclipse.emf.ecore.EObject;

/**
 * <!-- begin-user-doc -->
 * A representation of the model object '<em><b>Library</b></em>'.
 * <!-- end-user-doc -->
 *
 * <!-- begin-model-doc -->
 * A public library with several branches.
 * <!-- end-model-doc -->
 *
 * <p>
 * The following features are supported:
 * </p>
 * <ul>
 *   <li>{@link com.humanfactor.emf.vernacular.examples.athenaeum.Library#getName <em>Name</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.examples.athenaeum.Library#getBooks <em>Books</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.examples.athenaeum.Library#getRecordings <em>Recordings</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.examples.athenaeum.Library#getWriters <em>Writers</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.examples.athenaeum.Library#getReadingLists <em>Reading Lists</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.examples.athenaeum.Library#getEmployees <em>Employees</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.examples.athenaeum.Library#getBorrowers <em>Borrowers</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.examples.athenaeum.Library#getBranches <em>Branches</em>}</li>
 * </ul>
 *
 * @see com.humanfactor.emf.vernacular.examples.athenaeum.AthenaeumPackage#getLibrary()
 * @model
 * @generated
 */
public interface Library extends EObject {
	/**
	 * Returns the value of the '<em><b>Name</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * What the library is called.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Name</em>' attribute.
	 * @see #setName(String)
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.AthenaeumPackage#getLibrary_Name()
	 * @model annotation="http://www.humanfactor.com/vernacular/validation notBlank='true'"
	 * @generated
	 */
	String getName();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.examples.athenaeum.Library#getName <em>Name</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Name</em>' attribute.
	 * @see #getName()
	 * @generated
	 */
	void setName(String value);

	/**
	 * Returns the value of the '<em><b>Books</b></em>' containment reference list.
	 * The list contents are of type {@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Book}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The books of the catalog.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Books</em>' containment reference list.
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.AthenaeumPackage#getLibrary_Books()
	 * @model containment="true"
	 * @generated
	 */
	EList<Book> getBooks();

	/**
	 * Returns the value of the '<em><b>Recordings</b></em>' containment reference list.
	 * The list contents are of type {@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Recording}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The recordings of the catalog.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Recordings</em>' containment reference list.
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.AthenaeumPackage#getLibrary_Recordings()
	 * @model containment="true"
	 * @generated
	 */
	EList<Recording> getRecordings();

	/**
	 * Returns the value of the '<em><b>Writers</b></em>' containment reference list.
	 * The list contents are of type {@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Writer}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * Who wrote them.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Writers</em>' containment reference list.
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.AthenaeumPackage#getLibrary_Writers()
	 * @model containment="true"
	 * @generated
	 */
	EList<Writer> getWriters();

	/**
	 * Returns the value of the '<em><b>Reading Lists</b></em>' containment reference list.
	 * The list contents are of type {@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.ReadingList}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The lists that recommend them.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Reading Lists</em>' containment reference list.
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.AthenaeumPackage#getLibrary_ReadingLists()
	 * @model containment="true"
	 * @generated
	 */
	EList<ReadingList> getReadingLists();

	/**
	 * Returns the value of the '<em><b>Employees</b></em>' containment reference list.
	 * The list contents are of type {@link com.humanfactor.emf.vernacular.examples.athenaeum.people.Employee}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * Who works for the library.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Employees</em>' containment reference list.
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.AthenaeumPackage#getLibrary_Employees()
	 * @model containment="true"
	 * @generated
	 */
	EList<Employee> getEmployees();

	/**
	 * Returns the value of the '<em><b>Borrowers</b></em>' containment reference list.
	 * The list contents are of type {@link com.humanfactor.emf.vernacular.examples.athenaeum.people.Borrower}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * Who has a library card.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Borrowers</em>' containment reference list.
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.AthenaeumPackage#getLibrary_Borrowers()
	 * @model containment="true"
	 *        annotation="http://humanfactor.com/emf/conflict key='cardNumber' key.onDuplicate='conflict'"
	 * @generated
	 */
	EList<Borrower> getBorrowers();

	/**
	 * Returns the value of the '<em><b>Branches</b></em>' containment reference list.
	 * The list contents are of type {@link com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Branch}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The buildings of the library.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Branches</em>' containment reference list.
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.AthenaeumPackage#getLibrary_Branches()
	 * @model containment="true"
	 * @generated
	 */
	EList<Branch> getBranches();

} // Library

/**
 * Copyright (c) 2026 Vernacular contributors.
 * 
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0.
 * 
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.examples.athenaeum.catalog;

import com.humanfactor.emf.vernacular.examples.athenaeum.people.Employee;

import org.eclipse.emf.common.util.EList;

import org.eclipse.emf.ecore.EObject;

import org.eclipse.emf.ecore.util.FeatureMap;

/**
 * <!-- begin-user-doc -->
 * A representation of the model object '<em><b>Reading List</b></em>'.
 * <!-- end-user-doc -->
 *
 * <!-- begin-model-doc -->
 * Works that somebody recommends, in the order to take them.
 * <!-- end-model-doc -->
 *
 * <p>
 * The following features are supported:
 * </p>
 * <ul>
 *   <li>{@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.ReadingList#getTitle <em>Title</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.ReadingList#getCompiler <em>Compiler</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.ReadingList#getItems <em>Items</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.ReadingList#getBooks <em>Books</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.ReadingList#getRecordings <em>Recordings</em>}</li>
 * </ul>
 *
 * @see com.humanfactor.emf.vernacular.examples.athenaeum.catalog.CatalogPackage#getReadingList()
 * @model
 * @generated
 */
public interface ReadingList extends EObject {
	/**
	 * Returns the value of the '<em><b>Title</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * What the list is called.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Title</em>' attribute.
	 * @see #setTitle(String)
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.catalog.CatalogPackage#getReadingList_Title()
	 * @model annotation="http://www.humanfactor.com/vernacular/validation notBlank='true'"
	 * @generated
	 */
	String getTitle();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.ReadingList#getTitle <em>Title</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Title</em>' attribute.
	 * @see #getTitle()
	 * @generated
	 */
	void setTitle(String value);

	/**
	 * Returns the value of the '<em><b>Compiler</b></em>' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * Who put the list together.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Compiler</em>' reference.
	 * @see #setCompiler(Employee)
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.catalog.CatalogPackage#getReadingList_Compiler()
	 * @model
	 * @generated
	 */
	Employee getCompiler();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.ReadingList#getCompiler <em>Compiler</em>}' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Compiler</em>' reference.
	 * @see #getCompiler()
	 * @generated
	 */
	void setCompiler(Employee value);

	/**
	 * Returns the value of the '<em><b>Items</b></em>' attribute list.
	 * The list contents are of type {@link org.eclipse.emf.ecore.util.FeatureMap.Entry}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The books and the recordings, in one order.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Items</em>' attribute list.
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.catalog.CatalogPackage#getReadingList_Items()
	 * @model unique="false" dataType="org.eclipse.emf.ecore.EFeatureMapEntry" many="true"
	 *        extendedMetaData="kind='group' name='items:2'"
	 * @generated
	 */
	FeatureMap getItems();

	/**
	 * Returns the value of the '<em><b>Books</b></em>' reference list.
	 * The list contents are of type {@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Book}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The books among them.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Books</em>' reference list.
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.catalog.CatalogPackage#getReadingList_Books()
	 * @model transient="true" volatile="true" derived="true"
	 *        extendedMetaData="kind='element' name='books' group='#items:2'"
	 * @generated
	 */
	EList<Book> getBooks();

	/**
	 * Returns the value of the '<em><b>Recordings</b></em>' reference list.
	 * The list contents are of type {@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Recording}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The recordings among them.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Recordings</em>' reference list.
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.catalog.CatalogPackage#getReadingList_Recordings()
	 * @model transient="true" volatile="true" derived="true"
	 *        extendedMetaData="kind='element' name='recordings' group='#items:2'"
	 * @generated
	 */
	EList<Recording> getRecordings();

} // ReadingList

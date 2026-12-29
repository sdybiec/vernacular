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

import org.eclipse.emf.ecore.EObject;

/**
 * <!-- begin-user-doc -->
 * A representation of the model object '<em><b>Work</b></em>'.
 * <!-- end-user-doc -->
 *
 * <!-- begin-model-doc -->
 * Something that can be read or listened to.
 * <!-- end-model-doc -->
 *
 * <p>
 * The following features are supported:
 * </p>
 * <ul>
 *   <li>{@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Work#getTitle <em>Title</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Work#getYear <em>Year</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Work#getCategory <em>Category</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Work#isReferenceOnly <em>Reference Only</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Work#getWriter <em>Writer</em>}</li>
 * </ul>
 *
 * @see com.humanfactor.emf.vernacular.examples.athenaeum.catalog.CatalogPackage#getWork()
 * @model abstract="true"
 * @generated
 */
public interface Work extends EObject {
	/**
	 * Returns the value of the '<em><b>Title</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The title, with its article, as in The Time Machine.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Title</em>' attribute.
	 * @see #setTitle(String)
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.catalog.CatalogPackage#getWork_Title()
	 * @model annotation="http://www.humanfactor.com/vernacular/validation notBlank='true'"
	 * @generated
	 */
	String getTitle();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Work#getTitle <em>Title</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Title</em>' attribute.
	 * @see #getTitle()
	 * @generated
	 */
	void setTitle(String value);

	/**
	 * Returns the value of the '<em><b>Year</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The year it first came out. Empty if it isn't known.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Year</em>' attribute.
	 * @see #isSetYear()
	 * @see #unsetYear()
	 * @see #setYear(int)
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.catalog.CatalogPackage#getWork_Year()
	 * @model unsettable="true"
	 *        annotation="http://www.humanfactor.com/vernacular/validation min='0' max='2100'"
	 * @generated
	 */
	int getYear();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Work#getYear <em>Year</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Year</em>' attribute.
	 * @see #isSetYear()
	 * @see #unsetYear()
	 * @see #getYear()
	 * @generated
	 */
	void setYear(int value);

	/**
	 * Unsets the value of the '{@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Work#getYear <em>Year</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #isSetYear()
	 * @see #getYear()
	 * @see #setYear(int)
	 * @generated
	 */
	void unsetYear();

	/**
	 * Returns whether the value of the '{@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Work#getYear <em>Year</em>}' attribute is set.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return whether the value of the '<em>Year</em>' attribute is set.
	 * @see #unsetYear()
	 * @see #getYear()
	 * @see #setYear(int)
	 * @generated
	 */
	boolean isSetYear();

	/**
	 * Returns the value of the '<em><b>Category</b></em>' attribute.
	 * The literals are from the enumeration {@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Category}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * What it is about.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Category</em>' attribute.
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Category
	 * @see #setCategory(Category)
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.catalog.CatalogPackage#getWork_Category()
	 * @model
	 * @generated
	 */
	Category getCategory();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Work#getCategory <em>Category</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Category</em>' attribute.
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Category
	 * @see #getCategory()
	 * @generated
	 */
	void setCategory(Category value);

	/**
	 * Returns the value of the '<em><b>Reference Only</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * Whether it stays in the library, so that no copy can be lent.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Reference Only</em>' attribute.
	 * @see #setReferenceOnly(boolean)
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.catalog.CatalogPackage#getWork_ReferenceOnly()
	 * @model
	 * @generated
	 */
	boolean isReferenceOnly();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Work#isReferenceOnly <em>Reference Only</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Reference Only</em>' attribute.
	 * @see #isReferenceOnly()
	 * @generated
	 */
	void setReferenceOnly(boolean value);

	/**
	 * Returns the value of the '<em><b>Writer</b></em>' reference.
	 * It is bidirectional and its opposite is '{@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Writer#getWorks <em>Works</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * Who wrote it.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Writer</em>' reference.
	 * @see #setWriter(Writer)
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.catalog.CatalogPackage#getWork_Writer()
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Writer#getWorks
	 * @model opposite="works"
	 *        annotation="http://www.humanfactor.com/vernacular/model onDelete='restrict'"
	 * @generated
	 */
	Writer getWriter();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Work#getWriter <em>Writer</em>}' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Writer</em>' reference.
	 * @see #getWriter()
	 * @generated
	 */
	void setWriter(Writer value);

} // Work

/**
 * Copyright (c) 2026 Vernacular contributors.
 * 
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0.
 * 
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.examples.athenaeum.people;

import java.time.LocalDate;

/**
 * <!-- begin-user-doc -->
 * A representation of the model object '<em><b>Borrower</b></em>'.
 * <!-- end-user-doc -->
 *
 * <!-- begin-model-doc -->
 * Somebody with a library card.
 * <!-- end-model-doc -->
 *
 * <p>
 * The following features are supported:
 * </p>
 * <ul>
 *   <li>{@link com.humanfactor.emf.vernacular.examples.athenaeum.people.Borrower#getCardNumber <em>Card Number</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.examples.athenaeum.people.Borrower#getProfession <em>Profession</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.examples.athenaeum.people.Borrower#getJoined <em>Joined</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.examples.athenaeum.people.Borrower#isBlocked <em>Blocked</em>}</li>
 * </ul>
 *
 * @see com.humanfactor.emf.vernacular.examples.athenaeum.people.PeoplePackage#getBorrower()
 * @model
 * @generated
 */
public interface Borrower extends Person {
	/**
	 * Returns the value of the '<em><b>Card Number</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The number on the library card. No two borrowers share one.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Card Number</em>' attribute.
	 * @see #setCardNumber(String)
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.people.PeoplePackage#getBorrower_CardNumber()
	 * @model annotation="http://www.humanfactor.com/vernacular/validation notBlank='true' pattern='\\d{8}' pattern.message='{0} should be 8 digits.'"
	 * @generated
	 */
	String getCardNumber();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.examples.athenaeum.people.Borrower#getCardNumber <em>Card Number</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Card Number</em>' attribute.
	 * @see #getCardNumber()
	 * @generated
	 */
	void setCardNumber(String value);

	/**
	 * Returns the value of the '<em><b>Profession</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * What the borrower does for a living.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Profession</em>' attribute.
	 * @see #setProfession(String)
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.people.PeoplePackage#getBorrower_Profession()
	 * @model
	 * @generated
	 */
	String getProfession();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.examples.athenaeum.people.Borrower#getProfession <em>Profession</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Profession</em>' attribute.
	 * @see #getProfession()
	 * @generated
	 */
	void setProfession(String value);

	/**
	 * Returns the value of the '<em><b>Joined</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The day the card was issued.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Joined</em>' attribute.
	 * @see #setJoined(LocalDate)
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.people.PeoplePackage#getBorrower_Joined()
	 * @model dataType="com.humanfactor.emf.vernacular.examples.athenaeum.people.Date"
	 * @generated
	 */
	LocalDate getJoined();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.examples.athenaeum.people.Borrower#getJoined <em>Joined</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Joined</em>' attribute.
	 * @see #getJoined()
	 * @generated
	 */
	void setJoined(LocalDate value);

	/**
	 * Returns the value of the '<em><b>Blocked</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * Whether the borrower may not borrow for now.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Blocked</em>' attribute.
	 * @see #setBlocked(boolean)
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.people.PeoplePackage#getBorrower_Blocked()
	 * @model
	 * @generated
	 */
	boolean isBlocked();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.examples.athenaeum.people.Borrower#isBlocked <em>Blocked</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Blocked</em>' attribute.
	 * @see #isBlocked()
	 * @generated
	 */
	void setBlocked(boolean value);

} // Borrower

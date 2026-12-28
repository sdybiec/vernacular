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

import com.humanfactor.emf.vernacular.examples.athenaeum.people.Borrower;

import java.time.LocalDate;

import org.eclipse.emf.ecore.EObject;

/**
 * <!-- begin-user-doc -->
 * A representation of the model object '<em><b>Loan</b></em>'.
 * <!-- end-user-doc -->
 *
 * <!-- begin-model-doc -->
 * A copy that somebody borrowed.
 * <!-- end-model-doc -->
 *
 * <p>
 * The following features are supported:
 * </p>
 * <ul>
 *   <li>{@link com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Loan#getCopy <em>Copy</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Loan#getBorrower <em>Borrower</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Loan#getBorrowed <em>Borrowed</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Loan#getDue <em>Due</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Loan#getReturned <em>Returned</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Loan#isOverdue <em>Overdue</em>}</li>
 * </ul>
 *
 * @see com.humanfactor.emf.vernacular.examples.athenaeum.circulation.CirculationPackage#getLoan()
 * @model annotation="http://www.humanfactor.com/vernacular/validation mayBeLent='not copy.work.referenceOnly' mayBeLent.message='This work stays in the library, so {0} can\'t be a loan.' mayBeLent.feature='copy' borrowerMayBorrow='returned or not borrower.blocked' borrowerMayBorrow.message='The borrower of {0} may not borrow for now.' borrowerMayBorrow.severity='warning' borrowerMayBorrow.feature='borrower'"
 * @generated
 */
public interface Loan extends EObject {
	/**
	 * Returns the value of the '<em><b>Copy</b></em>' reference.
	 * It is bidirectional and its opposite is '{@link com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Copy#getLoans <em>Loans</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * What was borrowed.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Copy</em>' reference.
	 * @see #setCopy(Copy)
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.circulation.CirculationPackage#getLoan_Copy()
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Copy#getLoans
	 * @model opposite="loans" required="true"
	 *        annotation="http://www.humanfactor.com/vernacular/model onDelete='restrict'"
	 * @generated
	 */
	Copy getCopy();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Loan#getCopy <em>Copy</em>}' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Copy</em>' reference.
	 * @see #getCopy()
	 * @generated
	 */
	void setCopy(Copy value);

	/**
	 * Returns the value of the '<em><b>Borrower</b></em>' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * Who borrowed it.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Borrower</em>' reference.
	 * @see #setBorrower(Borrower)
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.circulation.CirculationPackage#getLoan_Borrower()
	 * @model required="true"
	 *        annotation="http://www.humanfactor.com/vernacular/model onDelete='restrict'"
	 * @generated
	 */
	Borrower getBorrower();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Loan#getBorrower <em>Borrower</em>}' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Borrower</em>' reference.
	 * @see #getBorrower()
	 * @generated
	 */
	void setBorrower(Borrower value);

	/**
	 * Returns the value of the '<em><b>Borrowed</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The day it was borrowed.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Borrowed</em>' attribute.
	 * @see #setBorrowed(LocalDate)
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.circulation.CirculationPackage#getLoan_Borrowed()
	 * @model dataType="com.humanfactor.emf.vernacular.examples.athenaeum.people.Date" required="true"
	 * @generated
	 */
	LocalDate getBorrowed();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Loan#getBorrowed <em>Borrowed</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Borrowed</em>' attribute.
	 * @see #getBorrowed()
	 * @generated
	 */
	void setBorrowed(LocalDate value);

	/**
	 * Returns the value of the '<em><b>Due</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The last day to return it.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Due</em>' attribute.
	 * @see #setDue(LocalDate)
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.circulation.CirculationPackage#getLoan_Due()
	 * @model dataType="com.humanfactor.emf.vernacular.examples.athenaeum.people.Date" required="true"
	 * @generated
	 */
	LocalDate getDue();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Loan#getDue <em>Due</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Due</em>' attribute.
	 * @see #getDue()
	 * @generated
	 */
	void setDue(LocalDate value);

	/**
	 * Returns the value of the '<em><b>Returned</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The day it came back. Empty while it is out.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Returned</em>' attribute.
	 * @see #setReturned(LocalDate)
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.circulation.CirculationPackage#getLoan_Returned()
	 * @model dataType="com.humanfactor.emf.vernacular.examples.athenaeum.people.Date"
	 * @generated
	 */
	LocalDate getReturned();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Loan#getReturned <em>Returned</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Returned</em>' attribute.
	 * @see #getReturned()
	 * @generated
	 */
	void setReturned(LocalDate value);

	/**
	 * Returns the value of the '<em><b>Overdue</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * Whether it should be back by now, and isn't.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Overdue</em>' attribute.
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.circulation.CirculationPackage#getLoan_Overdue()
	 * @model transient="true" changeable="false" volatile="true" derived="true"
	 *        annotation="http://www.humanfactor.com/vernacular/model dependsOn='due, returned'"
	 * @generated
	 */
	boolean isOverdue();

} // Loan

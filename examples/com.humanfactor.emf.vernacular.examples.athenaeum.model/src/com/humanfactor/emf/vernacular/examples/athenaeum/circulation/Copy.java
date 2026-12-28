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

import com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Work;

import org.eclipse.emf.common.util.EList;

import org.eclipse.emf.ecore.EObject;

/**
 * <!-- begin-user-doc -->
 * A representation of the model object '<em><b>Copy</b></em>'.
 * <!-- end-user-doc -->
 *
 * <!-- begin-model-doc -->
 * A book or a recording on a shelf, of which there may be several.
 * <!-- end-model-doc -->
 *
 * <p>
 * The following features are supported:
 * </p>
 * <ul>
 *   <li>{@link com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Copy#getBarcode <em>Barcode</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Copy#getWork <em>Work</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Copy#getCondition <em>Condition</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Copy#getLoans <em>Loans</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Copy#isOnLoan <em>On Loan</em>}</li>
 * </ul>
 *
 * @see com.humanfactor.emf.vernacular.examples.athenaeum.circulation.CirculationPackage#getCopy()
 * @model
 * @generated
 */
public interface Copy extends EObject {
	/**
	 * Returns the value of the '<em><b>Barcode</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The number on its label. No two copies of a branch share one.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Barcode</em>' attribute.
	 * @see #setBarcode(String)
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.circulation.CirculationPackage#getCopy_Barcode()
	 * @model annotation="http://www.humanfactor.com/vernacular/validation notBlank='true' pattern='\\d{10}' pattern.message='{0} should be 10 digits.'"
	 * @generated
	 */
	String getBarcode();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Copy#getBarcode <em>Barcode</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Barcode</em>' attribute.
	 * @see #getBarcode()
	 * @generated
	 */
	void setBarcode(String value);

	/**
	 * Returns the value of the '<em><b>Work</b></em>' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * What it is a copy of.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Work</em>' reference.
	 * @see #setWork(Work)
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.circulation.CirculationPackage#getCopy_Work()
	 * @model required="true"
	 *        annotation="http://www.humanfactor.com/vernacular/model onDelete='restrict'"
	 * @generated
	 */
	Work getWork();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Copy#getWork <em>Work</em>}' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Work</em>' reference.
	 * @see #getWork()
	 * @generated
	 */
	void setWork(Work value);

	/**
	 * Returns the value of the '<em><b>Condition</b></em>' attribute.
	 * The literals are from the enumeration {@link com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Condition}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * How worn it is.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Condition</em>' attribute.
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Condition
	 * @see #setCondition(Condition)
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.circulation.CirculationPackage#getCopy_Condition()
	 * @model
	 * @generated
	 */
	Condition getCondition();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Copy#getCondition <em>Condition</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Condition</em>' attribute.
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Condition
	 * @see #getCondition()
	 * @generated
	 */
	void setCondition(Condition value);

	/**
	 * Returns the value of the '<em><b>Loans</b></em>' reference list.
	 * The list contents are of type {@link com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Loan}.
	 * It is bidirectional and its opposite is '{@link com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Loan#getCopy <em>Copy</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * Each time it was lent. Choosing a loan's copy changes it.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Loans</em>' reference list.
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.circulation.CirculationPackage#getCopy_Loans()
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Loan#getCopy
	 * @model opposite="copy" transient="true" changeable="false"
	 * @generated
	 */
	EList<Loan> getLoans();

	/**
	 * Returns the value of the '<em><b>On Loan</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * Whether somebody has it now.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>On Loan</em>' attribute.
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.circulation.CirculationPackage#getCopy_OnLoan()
	 * @model transient="true" changeable="false" volatile="true" derived="true"
	 *        annotation="http://www.humanfactor.com/vernacular/model dependsOn='loans.returned'"
	 * @generated
	 */
	boolean isOnLoan();

} // Copy

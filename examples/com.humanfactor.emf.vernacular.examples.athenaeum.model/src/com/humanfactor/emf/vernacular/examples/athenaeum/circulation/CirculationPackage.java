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

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;

/**
 * <!-- begin-user-doc -->
 * The <b>Package</b> for the model.
 * It contains accessors for the meta objects to represent
 * <ul>
 *   <li>each class,</li>
 *   <li>each feature of each class,</li>
 *   <li>each operation of each class,</li>
 *   <li>each enum,</li>
 *   <li>and each data type</li>
 * </ul>
 * <!-- end-user-doc -->
 * <!-- begin-model-doc -->
 * Which copies there are, where they are, and who has them.
 * <!-- end-model-doc -->
 * @see com.humanfactor.emf.vernacular.examples.athenaeum.circulation.CirculationFactory
 * @model kind="package"
 * @generated
 */
public interface CirculationPackage extends EPackage {
	/**
	 * The package name.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	String eNAME = "circulation";

	/**
	 * The package namespace URI.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	String eNS_URI = "http://www.humanfactor.com/vernacular/athenaeum/circulation/1.0.0";

	/**
	 * The package namespace name.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	String eNS_PREFIX = "circulation";

	/**
	 * The singleton instance of the package.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	CirculationPackage eINSTANCE = com.humanfactor.emf.vernacular.examples.athenaeum.circulation.impl.CirculationPackageImpl.init();

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.examples.athenaeum.circulation.impl.BranchImpl <em>Branch</em>}' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.circulation.impl.BranchImpl
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.circulation.impl.CirculationPackageImpl#getBranch()
	 * @generated
	 */
	int BRANCH = 0;

	/**
	 * The feature id for the '<em><b>Name</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int BRANCH__NAME = 0;

	/**
	 * The feature id for the '<em><b>Address</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int BRANCH__ADDRESS = 1;

	/**
	 * The feature id for the '<em><b>Manager</b></em>' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int BRANCH__MANAGER = 2;

	/**
	 * The feature id for the '<em><b>Staff</b></em>' reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int BRANCH__STAFF = 3;

	/**
	 * The feature id for the '<em><b>Copies</b></em>' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int BRANCH__COPIES = 4;

	/**
	 * The feature id for the '<em><b>Loans</b></em>' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int BRANCH__LOANS = 5;

	/**
	 * The number of structural features of the '<em>Branch</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int BRANCH_FEATURE_COUNT = 6;

	/**
	 * The number of operations of the '<em>Branch</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int BRANCH_OPERATION_COUNT = 0;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.examples.athenaeum.circulation.impl.CopyImpl <em>Copy</em>}' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.circulation.impl.CopyImpl
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.circulation.impl.CirculationPackageImpl#getCopy()
	 * @generated
	 */
	int COPY = 1;

	/**
	 * The feature id for the '<em><b>Barcode</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int COPY__BARCODE = 0;

	/**
	 * The feature id for the '<em><b>Work</b></em>' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int COPY__WORK = 1;

	/**
	 * The feature id for the '<em><b>Condition</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int COPY__CONDITION = 2;

	/**
	 * The feature id for the '<em><b>Loans</b></em>' reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int COPY__LOANS = 3;

	/**
	 * The feature id for the '<em><b>On Loan</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int COPY__ON_LOAN = 4;

	/**
	 * The number of structural features of the '<em>Copy</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int COPY_FEATURE_COUNT = 5;

	/**
	 * The number of operations of the '<em>Copy</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int COPY_OPERATION_COUNT = 0;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.examples.athenaeum.circulation.impl.LoanImpl <em>Loan</em>}' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.circulation.impl.LoanImpl
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.circulation.impl.CirculationPackageImpl#getLoan()
	 * @generated
	 */
	int LOAN = 2;

	/**
	 * The feature id for the '<em><b>Copy</b></em>' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int LOAN__COPY = 0;

	/**
	 * The feature id for the '<em><b>Borrower</b></em>' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int LOAN__BORROWER = 1;

	/**
	 * The feature id for the '<em><b>Borrowed</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int LOAN__BORROWED = 2;

	/**
	 * The feature id for the '<em><b>Due</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int LOAN__DUE = 3;

	/**
	 * The feature id for the '<em><b>Returned</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int LOAN__RETURNED = 4;

	/**
	 * The feature id for the '<em><b>Overdue</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int LOAN__OVERDUE = 5;

	/**
	 * The number of structural features of the '<em>Loan</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int LOAN_FEATURE_COUNT = 6;

	/**
	 * The number of operations of the '<em>Loan</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int LOAN_OPERATION_COUNT = 0;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Condition <em>Condition</em>}' enum.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Condition
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.circulation.impl.CirculationPackageImpl#getCondition()
	 * @generated
	 */
	int CONDITION = 3;


	/**
	 * Returns the meta object for class '{@link com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Branch <em>Branch</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for class '<em>Branch</em>'.
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Branch
	 * @generated
	 */
	EClass getBranch();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Branch#getName <em>Name</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Name</em>'.
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Branch#getName()
	 * @see #getBranch()
	 * @generated
	 */
	EAttribute getBranch_Name();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Branch#getAddress <em>Address</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Address</em>'.
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Branch#getAddress()
	 * @see #getBranch()
	 * @generated
	 */
	EAttribute getBranch_Address();

	/**
	 * Returns the meta object for the reference '{@link com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Branch#getManager <em>Manager</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the reference '<em>Manager</em>'.
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Branch#getManager()
	 * @see #getBranch()
	 * @generated
	 */
	EReference getBranch_Manager();

	/**
	 * Returns the meta object for the reference list '{@link com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Branch#getStaff <em>Staff</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the reference list '<em>Staff</em>'.
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Branch#getStaff()
	 * @see #getBranch()
	 * @generated
	 */
	EReference getBranch_Staff();

	/**
	 * Returns the meta object for the containment reference list '{@link com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Branch#getCopies <em>Copies</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the containment reference list '<em>Copies</em>'.
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Branch#getCopies()
	 * @see #getBranch()
	 * @generated
	 */
	EReference getBranch_Copies();

	/**
	 * Returns the meta object for the containment reference list '{@link com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Branch#getLoans <em>Loans</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the containment reference list '<em>Loans</em>'.
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Branch#getLoans()
	 * @see #getBranch()
	 * @generated
	 */
	EReference getBranch_Loans();

	/**
	 * Returns the meta object for class '{@link com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Copy <em>Copy</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for class '<em>Copy</em>'.
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Copy
	 * @generated
	 */
	EClass getCopy();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Copy#getBarcode <em>Barcode</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Barcode</em>'.
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Copy#getBarcode()
	 * @see #getCopy()
	 * @generated
	 */
	EAttribute getCopy_Barcode();

	/**
	 * Returns the meta object for the reference '{@link com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Copy#getWork <em>Work</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the reference '<em>Work</em>'.
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Copy#getWork()
	 * @see #getCopy()
	 * @generated
	 */
	EReference getCopy_Work();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Copy#getCondition <em>Condition</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Condition</em>'.
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Copy#getCondition()
	 * @see #getCopy()
	 * @generated
	 */
	EAttribute getCopy_Condition();

	/**
	 * Returns the meta object for the reference list '{@link com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Copy#getLoans <em>Loans</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the reference list '<em>Loans</em>'.
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Copy#getLoans()
	 * @see #getCopy()
	 * @generated
	 */
	EReference getCopy_Loans();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Copy#isOnLoan <em>On Loan</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>On Loan</em>'.
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Copy#isOnLoan()
	 * @see #getCopy()
	 * @generated
	 */
	EAttribute getCopy_OnLoan();

	/**
	 * Returns the meta object for class '{@link com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Loan <em>Loan</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for class '<em>Loan</em>'.
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Loan
	 * @generated
	 */
	EClass getLoan();

	/**
	 * Returns the meta object for the reference '{@link com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Loan#getCopy <em>Copy</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the reference '<em>Copy</em>'.
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Loan#getCopy()
	 * @see #getLoan()
	 * @generated
	 */
	EReference getLoan_Copy();

	/**
	 * Returns the meta object for the reference '{@link com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Loan#getBorrower <em>Borrower</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the reference '<em>Borrower</em>'.
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Loan#getBorrower()
	 * @see #getLoan()
	 * @generated
	 */
	EReference getLoan_Borrower();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Loan#getBorrowed <em>Borrowed</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Borrowed</em>'.
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Loan#getBorrowed()
	 * @see #getLoan()
	 * @generated
	 */
	EAttribute getLoan_Borrowed();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Loan#getDue <em>Due</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Due</em>'.
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Loan#getDue()
	 * @see #getLoan()
	 * @generated
	 */
	EAttribute getLoan_Due();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Loan#getReturned <em>Returned</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Returned</em>'.
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Loan#getReturned()
	 * @see #getLoan()
	 * @generated
	 */
	EAttribute getLoan_Returned();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Loan#isOverdue <em>Overdue</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Overdue</em>'.
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Loan#isOverdue()
	 * @see #getLoan()
	 * @generated
	 */
	EAttribute getLoan_Overdue();

	/**
	 * Returns the meta object for enum '{@link com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Condition <em>Condition</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for enum '<em>Condition</em>'.
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Condition
	 * @generated
	 */
	EEnum getCondition();

	/**
	 * Returns the factory that creates the instances of the model.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the factory that creates the instances of the model.
	 * @generated
	 */
	CirculationFactory getCirculationFactory();

	/**
	 * <!-- begin-user-doc -->
	 * Defines literals for the meta objects that represent
	 * <ul>
	 *   <li>each class,</li>
	 *   <li>each feature of each class,</li>
	 *   <li>each operation of each class,</li>
	 *   <li>each enum,</li>
	 *   <li>and each data type</li>
	 * </ul>
	 * <!-- end-user-doc -->
	 * @generated
	 */
	interface Literals {
		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.examples.athenaeum.circulation.impl.BranchImpl <em>Branch</em>}' class.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.examples.athenaeum.circulation.impl.BranchImpl
		 * @see com.humanfactor.emf.vernacular.examples.athenaeum.circulation.impl.CirculationPackageImpl#getBranch()
		 * @generated
		 */
		EClass BRANCH = eINSTANCE.getBranch();

		/**
		 * The meta object literal for the '<em><b>Name</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute BRANCH__NAME = eINSTANCE.getBranch_Name();

		/**
		 * The meta object literal for the '<em><b>Address</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute BRANCH__ADDRESS = eINSTANCE.getBranch_Address();

		/**
		 * The meta object literal for the '<em><b>Manager</b></em>' reference feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference BRANCH__MANAGER = eINSTANCE.getBranch_Manager();

		/**
		 * The meta object literal for the '<em><b>Staff</b></em>' reference list feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference BRANCH__STAFF = eINSTANCE.getBranch_Staff();

		/**
		 * The meta object literal for the '<em><b>Copies</b></em>' containment reference list feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference BRANCH__COPIES = eINSTANCE.getBranch_Copies();

		/**
		 * The meta object literal for the '<em><b>Loans</b></em>' containment reference list feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference BRANCH__LOANS = eINSTANCE.getBranch_Loans();

		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.examples.athenaeum.circulation.impl.CopyImpl <em>Copy</em>}' class.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.examples.athenaeum.circulation.impl.CopyImpl
		 * @see com.humanfactor.emf.vernacular.examples.athenaeum.circulation.impl.CirculationPackageImpl#getCopy()
		 * @generated
		 */
		EClass COPY = eINSTANCE.getCopy();

		/**
		 * The meta object literal for the '<em><b>Barcode</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute COPY__BARCODE = eINSTANCE.getCopy_Barcode();

		/**
		 * The meta object literal for the '<em><b>Work</b></em>' reference feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference COPY__WORK = eINSTANCE.getCopy_Work();

		/**
		 * The meta object literal for the '<em><b>Condition</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute COPY__CONDITION = eINSTANCE.getCopy_Condition();

		/**
		 * The meta object literal for the '<em><b>Loans</b></em>' reference list feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference COPY__LOANS = eINSTANCE.getCopy_Loans();

		/**
		 * The meta object literal for the '<em><b>On Loan</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute COPY__ON_LOAN = eINSTANCE.getCopy_OnLoan();

		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.examples.athenaeum.circulation.impl.LoanImpl <em>Loan</em>}' class.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.examples.athenaeum.circulation.impl.LoanImpl
		 * @see com.humanfactor.emf.vernacular.examples.athenaeum.circulation.impl.CirculationPackageImpl#getLoan()
		 * @generated
		 */
		EClass LOAN = eINSTANCE.getLoan();

		/**
		 * The meta object literal for the '<em><b>Copy</b></em>' reference feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference LOAN__COPY = eINSTANCE.getLoan_Copy();

		/**
		 * The meta object literal for the '<em><b>Borrower</b></em>' reference feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference LOAN__BORROWER = eINSTANCE.getLoan_Borrower();

		/**
		 * The meta object literal for the '<em><b>Borrowed</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute LOAN__BORROWED = eINSTANCE.getLoan_Borrowed();

		/**
		 * The meta object literal for the '<em><b>Due</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute LOAN__DUE = eINSTANCE.getLoan_Due();

		/**
		 * The meta object literal for the '<em><b>Returned</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute LOAN__RETURNED = eINSTANCE.getLoan_Returned();

		/**
		 * The meta object literal for the '<em><b>Overdue</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute LOAN__OVERDUE = eINSTANCE.getLoan_Overdue();

		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Condition <em>Condition</em>}' enum.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Condition
		 * @see com.humanfactor.emf.vernacular.examples.athenaeum.circulation.impl.CirculationPackageImpl#getCondition()
		 * @generated
		 */
		EEnum CONDITION = eINSTANCE.getCondition();

	}

} //CirculationPackage

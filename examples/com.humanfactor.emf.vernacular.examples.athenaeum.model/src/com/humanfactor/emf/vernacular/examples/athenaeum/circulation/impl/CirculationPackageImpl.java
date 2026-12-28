/**
 * Copyright (c) 2026 Vernacular contributors.
 * 
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0.
 * 
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.examples.athenaeum.circulation.impl;

import com.humanfactor.emf.vernacular.examples.athenaeum.AthenaeumPackage;

import com.humanfactor.emf.vernacular.examples.athenaeum.catalog.CatalogPackage;

import com.humanfactor.emf.vernacular.examples.athenaeum.catalog.impl.CatalogPackageImpl;

import com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Branch;
import com.humanfactor.emf.vernacular.examples.athenaeum.circulation.CirculationFactory;
import com.humanfactor.emf.vernacular.examples.athenaeum.circulation.CirculationPackage;
import com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Condition;
import com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Copy;
import com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Loan;

import com.humanfactor.emf.vernacular.examples.athenaeum.impl.AthenaeumPackageImpl;

import com.humanfactor.emf.vernacular.examples.athenaeum.people.PeoplePackage;

import com.humanfactor.emf.vernacular.examples.athenaeum.people.impl.PeoplePackageImpl;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;

import org.eclipse.emf.ecore.impl.EPackageImpl;

/**
 * <!-- begin-user-doc -->
 * An implementation of the model <b>Package</b>.
 * <!-- end-user-doc -->
 * @generated
 */
public class CirculationPackageImpl extends EPackageImpl implements CirculationPackage {
	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass branchEClass = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass copyEClass = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass loanEClass = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EEnum conditionEEnum = null;

	/**
	 * Creates an instance of the model <b>Package</b>, registered with
	 * {@link org.eclipse.emf.ecore.EPackage.Registry EPackage.Registry} by the package
	 * package URI value.
	 * <p>Note: the correct way to create the package is via the static
	 * factory method {@link #init init()}, which also performs
	 * initialization of the package, or returns the registered package,
	 * if one already exists.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see org.eclipse.emf.ecore.EPackage.Registry
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.circulation.CirculationPackage#eNS_URI
	 * @see #init()
	 * @generated
	 */
	private CirculationPackageImpl() {
		super(eNS_URI, CirculationFactory.eINSTANCE);
	}
	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private static boolean isInited = false;

	/**
	 * Creates, registers, and initializes the <b>Package</b> for this model, and for any others upon which it depends.
	 *
	 * <p>This method is used to initialize {@link CirculationPackage#eINSTANCE} when that field is accessed.
	 * Clients should not invoke it directly. Instead, they should simply access that field to obtain the package.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #eNS_URI
	 * @see #createPackageContents()
	 * @see #initializePackageContents()
	 * @generated
	 */
	public static CirculationPackage init() {
		if (isInited) return (CirculationPackage)EPackage.Registry.INSTANCE.getEPackage(CirculationPackage.eNS_URI);

		// Obtain or create and register package
		Object registeredCirculationPackage = EPackage.Registry.INSTANCE.get(eNS_URI);
		CirculationPackageImpl theCirculationPackage = registeredCirculationPackage instanceof CirculationPackageImpl ? (CirculationPackageImpl)registeredCirculationPackage : new CirculationPackageImpl();

		isInited = true;

		// Obtain or create and register interdependencies
		Object registeredPackage = EPackage.Registry.INSTANCE.getEPackage(AthenaeumPackage.eNS_URI);
		AthenaeumPackageImpl theAthenaeumPackage = (AthenaeumPackageImpl)(registeredPackage instanceof AthenaeumPackageImpl ? registeredPackage : AthenaeumPackage.eINSTANCE);
		registeredPackage = EPackage.Registry.INSTANCE.getEPackage(CatalogPackage.eNS_URI);
		CatalogPackageImpl theCatalogPackage = (CatalogPackageImpl)(registeredPackage instanceof CatalogPackageImpl ? registeredPackage : CatalogPackage.eINSTANCE);
		registeredPackage = EPackage.Registry.INSTANCE.getEPackage(PeoplePackage.eNS_URI);
		PeoplePackageImpl thePeoplePackage = (PeoplePackageImpl)(registeredPackage instanceof PeoplePackageImpl ? registeredPackage : PeoplePackage.eINSTANCE);

		// Create package meta-data objects
		theCirculationPackage.createPackageContents();
		theAthenaeumPackage.createPackageContents();
		theCatalogPackage.createPackageContents();
		thePeoplePackage.createPackageContents();

		// Initialize created meta-data
		theCirculationPackage.initializePackageContents();
		theAthenaeumPackage.initializePackageContents();
		theCatalogPackage.initializePackageContents();
		thePeoplePackage.initializePackageContents();

		// Mark meta-data to indicate it can't be changed
		theCirculationPackage.freeze();

		// Update the registry and return the package
		EPackage.Registry.INSTANCE.put(CirculationPackage.eNS_URI, theCirculationPackage);
		return theCirculationPackage;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getBranch() {
		return branchEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getBranch_Name() {
		return (EAttribute)branchEClass.getEStructuralFeatures().get(0);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getBranch_Address() {
		return (EAttribute)branchEClass.getEStructuralFeatures().get(1);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getBranch_Manager() {
		return (EReference)branchEClass.getEStructuralFeatures().get(2);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getBranch_Staff() {
		return (EReference)branchEClass.getEStructuralFeatures().get(3);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getBranch_Copies() {
		return (EReference)branchEClass.getEStructuralFeatures().get(4);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getBranch_Loans() {
		return (EReference)branchEClass.getEStructuralFeatures().get(5);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getCopy() {
		return copyEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getCopy_Barcode() {
		return (EAttribute)copyEClass.getEStructuralFeatures().get(0);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getCopy_Work() {
		return (EReference)copyEClass.getEStructuralFeatures().get(1);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getCopy_Condition() {
		return (EAttribute)copyEClass.getEStructuralFeatures().get(2);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getCopy_Loans() {
		return (EReference)copyEClass.getEStructuralFeatures().get(3);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getCopy_OnLoan() {
		return (EAttribute)copyEClass.getEStructuralFeatures().get(4);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getLoan() {
		return loanEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getLoan_Copy() {
		return (EReference)loanEClass.getEStructuralFeatures().get(0);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getLoan_Borrower() {
		return (EReference)loanEClass.getEStructuralFeatures().get(1);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getLoan_Borrowed() {
		return (EAttribute)loanEClass.getEStructuralFeatures().get(2);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getLoan_Due() {
		return (EAttribute)loanEClass.getEStructuralFeatures().get(3);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getLoan_Returned() {
		return (EAttribute)loanEClass.getEStructuralFeatures().get(4);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getLoan_Overdue() {
		return (EAttribute)loanEClass.getEStructuralFeatures().get(5);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EEnum getCondition() {
		return conditionEEnum;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public CirculationFactory getCirculationFactory() {
		return (CirculationFactory)getEFactoryInstance();
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private boolean isCreated = false;

	/**
	 * Creates the meta-model objects for the package.  This method is
	 * guarded to have no affect on any invocation but its first.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	public void createPackageContents() {
		if (isCreated) return;
		isCreated = true;

		// Create classes and their features
		branchEClass = createEClass(BRANCH);
		createEAttribute(branchEClass, BRANCH__NAME);
		createEAttribute(branchEClass, BRANCH__ADDRESS);
		createEReference(branchEClass, BRANCH__MANAGER);
		createEReference(branchEClass, BRANCH__STAFF);
		createEReference(branchEClass, BRANCH__COPIES);
		createEReference(branchEClass, BRANCH__LOANS);

		copyEClass = createEClass(COPY);
		createEAttribute(copyEClass, COPY__BARCODE);
		createEReference(copyEClass, COPY__WORK);
		createEAttribute(copyEClass, COPY__CONDITION);
		createEReference(copyEClass, COPY__LOANS);
		createEAttribute(copyEClass, COPY__ON_LOAN);

		loanEClass = createEClass(LOAN);
		createEReference(loanEClass, LOAN__COPY);
		createEReference(loanEClass, LOAN__BORROWER);
		createEAttribute(loanEClass, LOAN__BORROWED);
		createEAttribute(loanEClass, LOAN__DUE);
		createEAttribute(loanEClass, LOAN__RETURNED);
		createEAttribute(loanEClass, LOAN__OVERDUE);

		// Create enums
		conditionEEnum = createEEnum(CONDITION);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private boolean isInitialized = false;

	/**
	 * Complete the initialization of the package and its meta-model.  This
	 * method is guarded to have no affect on any invocation but its first.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	public void initializePackageContents() {
		if (isInitialized) return;
		isInitialized = true;

		// Initialize package
		setName(eNAME);
		setNsPrefix(eNS_PREFIX);
		setNsURI(eNS_URI);

		// Obtain other dependent packages
		PeoplePackage thePeoplePackage = (PeoplePackage)EPackage.Registry.INSTANCE.getEPackage(PeoplePackage.eNS_URI);
		CatalogPackage theCatalogPackage = (CatalogPackage)EPackage.Registry.INSTANCE.getEPackage(CatalogPackage.eNS_URI);

		// Create type parameters

		// Set bounds for type parameters

		// Add supertypes to classes

		// Initialize classes, features, and operations; add parameters
		initEClass(branchEClass, Branch.class, "Branch", !IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);
		initEAttribute(getBranch_Name(), ecorePackage.getEString(), "name", null, 0, 1, Branch.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getBranch_Address(), ecorePackage.getEString(), "address", null, 0, 1, Branch.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEReference(getBranch_Manager(), thePeoplePackage.getEmployee(), null, "manager", null, 0, 1, Branch.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_COMPOSITE, IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEReference(getBranch_Staff(), thePeoplePackage.getEmployee(), null, "staff", null, 0, -1, Branch.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_COMPOSITE, IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEReference(getBranch_Copies(), this.getCopy(), null, "copies", null, 0, -1, Branch.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEReference(getBranch_Loans(), this.getLoan(), null, "loans", null, 0, -1, Branch.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);

		initEClass(copyEClass, Copy.class, "Copy", !IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);
		initEAttribute(getCopy_Barcode(), ecorePackage.getEString(), "barcode", null, 0, 1, Copy.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEReference(getCopy_Work(), theCatalogPackage.getWork(), null, "work", null, 1, 1, Copy.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_COMPOSITE, IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getCopy_Condition(), this.getCondition(), "condition", null, 0, 1, Copy.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEReference(getCopy_Loans(), this.getLoan(), this.getLoan_Copy(), "loans", null, 0, -1, Copy.class, IS_TRANSIENT, !IS_VOLATILE, !IS_CHANGEABLE, !IS_COMPOSITE, IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getCopy_OnLoan(), ecorePackage.getEBoolean(), "onLoan", null, 0, 1, Copy.class, IS_TRANSIENT, IS_VOLATILE, !IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, IS_DERIVED, IS_ORDERED);

		initEClass(loanEClass, Loan.class, "Loan", !IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);
		initEReference(getLoan_Copy(), this.getCopy(), this.getCopy_Loans(), "copy", null, 1, 1, Loan.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_COMPOSITE, IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEReference(getLoan_Borrower(), thePeoplePackage.getBorrower(), null, "borrower", null, 1, 1, Loan.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_COMPOSITE, IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getLoan_Borrowed(), thePeoplePackage.getDate(), "borrowed", null, 1, 1, Loan.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getLoan_Due(), thePeoplePackage.getDate(), "due", null, 1, 1, Loan.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getLoan_Returned(), thePeoplePackage.getDate(), "returned", null, 0, 1, Loan.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getLoan_Overdue(), ecorePackage.getEBoolean(), "overdue", null, 0, 1, Loan.class, IS_TRANSIENT, IS_VOLATILE, !IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, IS_DERIVED, IS_ORDERED);

		// Initialize enums and add enum literals
		initEEnum(conditionEEnum, Condition.class, "Condition");
		addEEnumLiteral(conditionEEnum, Condition.GOOD);
		addEEnumLiteral(conditionEEnum, Condition.WORN);
		addEEnumLiteral(conditionEEnum, Condition.DAMAGED);

		// Create resource
		createResource(eNS_URI);

		// Create annotations
		// http://www.eclipse.org/emf/2002/GenModel
		createGenModelAnnotations();
		// http://www.humanfactor.com/vernacular/validation
		createValidationAnnotations();
		// http://humanfactor.com/emf/conflict
		createConflictAnnotations();
		// http://www.humanfactor.com/vernacular/model
		createModelAnnotations();
	}

	/**
	 * Initializes the annotations for <b>http://www.eclipse.org/emf/2002/GenModel</b>.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	protected void createGenModelAnnotations() {
		String source = "http://www.eclipse.org/emf/2002/GenModel";
		addAnnotation
		  (this,
		   source,
		   new String[] {
			   "documentation", "Which copies there are, where they are, and who has them."
		   });
		addAnnotation
		  (conditionEEnum,
		   source,
		   new String[] {
			   "documentation", "How worn a copy is."
		   });
		addAnnotation
		  (branchEClass,
		   source,
		   new String[] {
			   "documentation", "A building of the library, with its own copies and staff."
		   });
		addAnnotation
		  (getBranch_Name(),
		   source,
		   new String[] {
			   "documentation", "What the branch is called."
		   });
		addAnnotation
		  (getBranch_Address(),
		   source,
		   new String[] {
			   "documentation", "Where it is."
		   });
		addAnnotation
		  (getBranch_Manager(),
		   source,
		   new String[] {
			   "documentation", "Who runs the branch."
		   });
		addAnnotation
		  (getBranch_Staff(),
		   source,
		   new String[] {
			   "documentation", "Who works there."
		   });
		addAnnotation
		  (getBranch_Copies(),
		   source,
		   new String[] {
			   "documentation", "The copies that belong to the branch."
		   });
		addAnnotation
		  (getBranch_Loans(),
		   source,
		   new String[] {
			   "documentation", "What was borrowed there, now or earlier."
		   });
		addAnnotation
		  (copyEClass,
		   source,
		   new String[] {
			   "documentation", "A book or a recording on a shelf, of which there may be several."
		   });
		addAnnotation
		  (getCopy_Barcode(),
		   source,
		   new String[] {
			   "documentation", "The number on its label. No two copies of a branch share one."
		   });
		addAnnotation
		  (getCopy_Work(),
		   source,
		   new String[] {
			   "documentation", "What it is a copy of."
		   });
		addAnnotation
		  (getCopy_Condition(),
		   source,
		   new String[] {
			   "documentation", "How worn it is."
		   });
		addAnnotation
		  (getCopy_Loans(),
		   source,
		   new String[] {
			   "documentation", "Each time it was lent. Choosing a loan\'s copy changes it."
		   });
		addAnnotation
		  (getCopy_OnLoan(),
		   source,
		   new String[] {
			   "documentation", "Whether somebody has it now."
		   });
		addAnnotation
		  (loanEClass,
		   source,
		   new String[] {
			   "documentation", "A copy that somebody borrowed."
		   });
		addAnnotation
		  (getLoan_Copy(),
		   source,
		   new String[] {
			   "documentation", "What was borrowed."
		   });
		addAnnotation
		  (getLoan_Borrower(),
		   source,
		   new String[] {
			   "documentation", "Who borrowed it."
		   });
		addAnnotation
		  (getLoan_Borrowed(),
		   source,
		   new String[] {
			   "documentation", "The day it was borrowed."
		   });
		addAnnotation
		  (getLoan_Due(),
		   source,
		   new String[] {
			   "documentation", "The last day to return it."
		   });
		addAnnotation
		  (getLoan_Returned(),
		   source,
		   new String[] {
			   "documentation", "The day it came back. Empty while it is out."
		   });
		addAnnotation
		  (getLoan_Overdue(),
		   source,
		   new String[] {
			   "documentation", "Whether it should be back by now, and isn\'t."
		   });
	}

	/**
	 * Initializes the annotations for <b>http://www.humanfactor.com/vernacular/validation</b>.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	protected void createValidationAnnotations() {
		String source = "http://www.humanfactor.com/vernacular/validation";
		addAnnotation
		  (getBranch_Name(),
		   source,
		   new String[] {
			   "notBlank", "true"
		   });
		addAnnotation
		  (getCopy_Barcode(),
		   source,
		   new String[] {
			   "notBlank", "true",
			   "pattern", "\\d{10}",
			   "pattern.message", "{0} should be 10 digits."
		   });
		addAnnotation
		  (loanEClass,
		   source,
		   new String[] {
			   "mayBeLent", "not copy.work.referenceOnly",
			   "mayBeLent.message", "This work stays in the library, so {0} can\'t be a loan.",
			   "mayBeLent.feature", "copy",
			   "borrowerMayBorrow", "returned or not borrower.blocked",
			   "borrowerMayBorrow.message", "The borrower of {0} may not borrow for now.",
			   "borrowerMayBorrow.severity", "warning",
			   "borrowerMayBorrow.feature", "borrower"
		   });
	}

	/**
	 * Initializes the annotations for <b>http://humanfactor.com/emf/conflict</b>.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	protected void createConflictAnnotations() {
		String source = "http://humanfactor.com/emf/conflict";
		addAnnotation
		  (getBranch_Copies(),
		   source,
		   new String[] {
			   "key", "barcode",
			   "key.onDuplicate", "conflict"
		   });
	}

	/**
	 * Initializes the annotations for <b>http://www.humanfactor.com/vernacular/model</b>.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	protected void createModelAnnotations() {
		String source = "http://www.humanfactor.com/vernacular/model";
		addAnnotation
		  (getCopy_Work(),
		   source,
		   new String[] {
			   "onDelete", "restrict"
		   });
		addAnnotation
		  (getCopy_OnLoan(),
		   source,
		   new String[] {
			   "dependsOn", "loans.returned"
		   });
		addAnnotation
		  (getLoan_Copy(),
		   source,
		   new String[] {
			   "onDelete", "restrict"
		   });
		addAnnotation
		  (getLoan_Borrower(),
		   source,
		   new String[] {
			   "onDelete", "restrict"
		   });
		addAnnotation
		  (getLoan_Overdue(),
		   source,
		   new String[] {
			   "dependsOn", "due, returned"
		   });
	}

} //CirculationPackageImpl

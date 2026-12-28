/**
 * Copyright (c) 2026 Vernacular contributors.
 * 
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0.
 * 
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.examples.athenaeum.people.impl;

import com.humanfactor.emf.vernacular.examples.athenaeum.AthenaeumPackage;

import com.humanfactor.emf.vernacular.examples.athenaeum.catalog.CatalogPackage;

import com.humanfactor.emf.vernacular.examples.athenaeum.catalog.impl.CatalogPackageImpl;

import com.humanfactor.emf.vernacular.examples.athenaeum.circulation.CirculationPackage;

import com.humanfactor.emf.vernacular.examples.athenaeum.circulation.impl.CirculationPackageImpl;

import com.humanfactor.emf.vernacular.examples.athenaeum.impl.AthenaeumPackageImpl;

import com.humanfactor.emf.vernacular.examples.athenaeum.people.Borrower;
import com.humanfactor.emf.vernacular.examples.athenaeum.people.Employee;
import com.humanfactor.emf.vernacular.examples.athenaeum.people.PeopleFactory;
import com.humanfactor.emf.vernacular.examples.athenaeum.people.PeoplePackage;
import com.humanfactor.emf.vernacular.examples.athenaeum.people.Person;

import java.time.LocalDate;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EDataType;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;

import org.eclipse.emf.ecore.impl.EPackageImpl;

/**
 * <!-- begin-user-doc -->
 * An implementation of the model <b>Package</b>.
 * <!-- end-user-doc -->
 * @generated
 */
public class PeoplePackageImpl extends EPackageImpl implements PeoplePackage {
	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass personEClass = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass employeeEClass = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass borrowerEClass = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EDataType dateEDataType = null;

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
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.people.PeoplePackage#eNS_URI
	 * @see #init()
	 * @generated
	 */
	private PeoplePackageImpl() {
		super(eNS_URI, PeopleFactory.eINSTANCE);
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
	 * <p>This method is used to initialize {@link PeoplePackage#eINSTANCE} when that field is accessed.
	 * Clients should not invoke it directly. Instead, they should simply access that field to obtain the package.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #eNS_URI
	 * @see #createPackageContents()
	 * @see #initializePackageContents()
	 * @generated
	 */
	public static PeoplePackage init() {
		if (isInited) return (PeoplePackage)EPackage.Registry.INSTANCE.getEPackage(PeoplePackage.eNS_URI);

		// Obtain or create and register package
		Object registeredPeoplePackage = EPackage.Registry.INSTANCE.get(eNS_URI);
		PeoplePackageImpl thePeoplePackage = registeredPeoplePackage instanceof PeoplePackageImpl ? (PeoplePackageImpl)registeredPeoplePackage : new PeoplePackageImpl();

		isInited = true;

		// Obtain or create and register interdependencies
		Object registeredPackage = EPackage.Registry.INSTANCE.getEPackage(AthenaeumPackage.eNS_URI);
		AthenaeumPackageImpl theAthenaeumPackage = (AthenaeumPackageImpl)(registeredPackage instanceof AthenaeumPackageImpl ? registeredPackage : AthenaeumPackage.eINSTANCE);
		registeredPackage = EPackage.Registry.INSTANCE.getEPackage(CatalogPackage.eNS_URI);
		CatalogPackageImpl theCatalogPackage = (CatalogPackageImpl)(registeredPackage instanceof CatalogPackageImpl ? registeredPackage : CatalogPackage.eINSTANCE);
		registeredPackage = EPackage.Registry.INSTANCE.getEPackage(CirculationPackage.eNS_URI);
		CirculationPackageImpl theCirculationPackage = (CirculationPackageImpl)(registeredPackage instanceof CirculationPackageImpl ? registeredPackage : CirculationPackage.eINSTANCE);

		// Create package meta-data objects
		thePeoplePackage.createPackageContents();
		theAthenaeumPackage.createPackageContents();
		theCatalogPackage.createPackageContents();
		theCirculationPackage.createPackageContents();

		// Initialize created meta-data
		thePeoplePackage.initializePackageContents();
		theAthenaeumPackage.initializePackageContents();
		theCatalogPackage.initializePackageContents();
		theCirculationPackage.initializePackageContents();

		// Mark meta-data to indicate it can't be changed
		thePeoplePackage.freeze();

		// Update the registry and return the package
		EPackage.Registry.INSTANCE.put(PeoplePackage.eNS_URI, thePeoplePackage);
		return thePeoplePackage;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getPerson() {
		return personEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getPerson_FirstName() {
		return (EAttribute)personEClass.getEStructuralFeatures().get(0);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getPerson_LastName() {
		return (EAttribute)personEClass.getEStructuralFeatures().get(1);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getEmployee() {
		return employeeEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getEmployee_JobTitle() {
		return (EAttribute)employeeEClass.getEStructuralFeatures().get(0);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getEmployee_Hired() {
		return (EAttribute)employeeEClass.getEStructuralFeatures().get(1);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getEmployee_Manager() {
		return (EReference)employeeEClass.getEStructuralFeatures().get(2);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getBorrower() {
		return borrowerEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getBorrower_CardNumber() {
		return (EAttribute)borrowerEClass.getEStructuralFeatures().get(0);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getBorrower_Profession() {
		return (EAttribute)borrowerEClass.getEStructuralFeatures().get(1);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getBorrower_Joined() {
		return (EAttribute)borrowerEClass.getEStructuralFeatures().get(2);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getBorrower_Blocked() {
		return (EAttribute)borrowerEClass.getEStructuralFeatures().get(3);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EDataType getDate() {
		return dateEDataType;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public PeopleFactory getPeopleFactory() {
		return (PeopleFactory)getEFactoryInstance();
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
		personEClass = createEClass(PERSON);
		createEAttribute(personEClass, PERSON__FIRST_NAME);
		createEAttribute(personEClass, PERSON__LAST_NAME);

		employeeEClass = createEClass(EMPLOYEE);
		createEAttribute(employeeEClass, EMPLOYEE__JOB_TITLE);
		createEAttribute(employeeEClass, EMPLOYEE__HIRED);
		createEReference(employeeEClass, EMPLOYEE__MANAGER);

		borrowerEClass = createEClass(BORROWER);
		createEAttribute(borrowerEClass, BORROWER__CARD_NUMBER);
		createEAttribute(borrowerEClass, BORROWER__PROFESSION);
		createEAttribute(borrowerEClass, BORROWER__JOINED);
		createEAttribute(borrowerEClass, BORROWER__BLOCKED);

		// Create data types
		dateEDataType = createEDataType(DATE);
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

		// Create type parameters

		// Set bounds for type parameters

		// Add supertypes to classes
		employeeEClass.getESuperTypes().add(this.getPerson());
		borrowerEClass.getESuperTypes().add(this.getPerson());

		// Initialize classes, features, and operations; add parameters
		initEClass(personEClass, Person.class, "Person", IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);
		initEAttribute(getPerson_FirstName(), ecorePackage.getEString(), "firstName", null, 0, 1, Person.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getPerson_LastName(), ecorePackage.getEString(), "lastName", null, 0, 1, Person.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);

		initEClass(employeeEClass, Employee.class, "Employee", !IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);
		initEAttribute(getEmployee_JobTitle(), ecorePackage.getEString(), "jobTitle", null, 0, 1, Employee.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getEmployee_Hired(), this.getDate(), "hired", null, 0, 1, Employee.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEReference(getEmployee_Manager(), this.getEmployee(), null, "manager", null, 0, 1, Employee.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_COMPOSITE, IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);

		initEClass(borrowerEClass, Borrower.class, "Borrower", !IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);
		initEAttribute(getBorrower_CardNumber(), ecorePackage.getEString(), "cardNumber", null, 0, 1, Borrower.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getBorrower_Profession(), ecorePackage.getEString(), "profession", null, 0, 1, Borrower.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getBorrower_Joined(), this.getDate(), "joined", null, 0, 1, Borrower.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getBorrower_Blocked(), ecorePackage.getEBoolean(), "blocked", null, 0, 1, Borrower.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);

		// Initialize data types
		initEDataType(dateEDataType, LocalDate.class, "Date", IS_SERIALIZABLE, !IS_GENERATED_INSTANCE_CLASS);

		// Create resource
		createResource(eNS_URI);

		// Create annotations
		// http://www.eclipse.org/emf/2002/GenModel
		createGenModelAnnotations();
		// http://www.humanfactor.com/vernacular/validation
		createValidationAnnotations();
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
			   "documentation", "The people a library deals with: its staff and its borrowers. Writers, in the catalog, are people too."
		   });
		addAnnotation
		  (dateEDataType,
		   source,
		   new String[] {
			   "documentation", "A day, stored as in 2026-03-14."
		   });
		addAnnotation
		  (personEClass,
		   source,
		   new String[] {
			   "documentation", "Somebody with a name."
		   });
		addAnnotation
		  (getPerson_FirstName(),
		   source,
		   new String[] {
			   "documentation", "The names before the last name. Empty for those known by one name."
		   });
		addAnnotation
		  (getPerson_LastName(),
		   source,
		   new String[] {
			   "documentation", "The name that lists are sorted by."
		   });
		addAnnotation
		  (employeeEClass,
		   source,
		   new String[] {
			   "documentation", "Somebody who works for the library."
		   });
		addAnnotation
		  (getEmployee_JobTitle(),
		   source,
		   new String[] {
			   "documentation", "What the employee does."
		   });
		addAnnotation
		  (getEmployee_Hired(),
		   source,
		   new String[] {
			   "documentation", "The first day of work."
		   });
		addAnnotation
		  (getEmployee_Manager(),
		   source,
		   new String[] {
			   "documentation", "Whom the employee reports to. Empty for the director."
		   });
		addAnnotation
		  (borrowerEClass,
		   source,
		   new String[] {
			   "documentation", "Somebody with a library card."
		   });
		addAnnotation
		  (getBorrower_CardNumber(),
		   source,
		   new String[] {
			   "documentation", "The number on the library card. No two borrowers share one."
		   });
		addAnnotation
		  (getBorrower_Profession(),
		   source,
		   new String[] {
			   "documentation", "What the borrower does for a living."
		   });
		addAnnotation
		  (getBorrower_Joined(),
		   source,
		   new String[] {
			   "documentation", "The day the card was issued."
		   });
		addAnnotation
		  (getBorrower_Blocked(),
		   source,
		   new String[] {
			   "documentation", "Whether the borrower may not borrow for now."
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
		  (getPerson_LastName(),
		   source,
		   new String[] {
			   "notBlank", "true"
		   });
		addAnnotation
		  (getBorrower_CardNumber(),
		   source,
		   new String[] {
			   "notBlank", "true",
			   "pattern", "\\d{8}",
			   "pattern.message", "{0} should be 8 digits."
		   });
	}

} //PeoplePackageImpl

/**
 * Copyright (c) 2026 Vernacular contributors.
 * 
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0.
 * 
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.examples.athenaeum.impl;

import com.humanfactor.emf.vernacular.examples.athenaeum.AthenaeumFactory;
import com.humanfactor.emf.vernacular.examples.athenaeum.AthenaeumPackage;
import com.humanfactor.emf.vernacular.examples.athenaeum.Library;

import com.humanfactor.emf.vernacular.examples.athenaeum.catalog.CatalogPackage;

import com.humanfactor.emf.vernacular.examples.athenaeum.catalog.impl.CatalogPackageImpl;

import com.humanfactor.emf.vernacular.examples.athenaeum.circulation.CirculationPackage;

import com.humanfactor.emf.vernacular.examples.athenaeum.circulation.impl.CirculationPackageImpl;

import com.humanfactor.emf.vernacular.examples.athenaeum.people.PeoplePackage;

import com.humanfactor.emf.vernacular.examples.athenaeum.people.impl.PeoplePackageImpl;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;

import org.eclipse.emf.ecore.impl.EPackageImpl;

/**
 * <!-- begin-user-doc -->
 * An implementation of the model <b>Package</b>.
 * <!-- end-user-doc -->
 * @generated
 */
public class AthenaeumPackageImpl extends EPackageImpl implements AthenaeumPackage {
	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass libraryEClass = null;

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
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.AthenaeumPackage#eNS_URI
	 * @see #init()
	 * @generated
	 */
	private AthenaeumPackageImpl() {
		super(eNS_URI, AthenaeumFactory.eINSTANCE);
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
	 * <p>This method is used to initialize {@link AthenaeumPackage#eINSTANCE} when that field is accessed.
	 * Clients should not invoke it directly. Instead, they should simply access that field to obtain the package.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #eNS_URI
	 * @see #createPackageContents()
	 * @see #initializePackageContents()
	 * @generated
	 */
	public static AthenaeumPackage init() {
		if (isInited) return (AthenaeumPackage)EPackage.Registry.INSTANCE.getEPackage(AthenaeumPackage.eNS_URI);

		// Obtain or create and register package
		Object registeredAthenaeumPackage = EPackage.Registry.INSTANCE.get(eNS_URI);
		AthenaeumPackageImpl theAthenaeumPackage = registeredAthenaeumPackage instanceof AthenaeumPackageImpl ? (AthenaeumPackageImpl)registeredAthenaeumPackage : new AthenaeumPackageImpl();

		isInited = true;

		// Obtain or create and register interdependencies
		Object registeredPackage = EPackage.Registry.INSTANCE.getEPackage(CatalogPackage.eNS_URI);
		CatalogPackageImpl theCatalogPackage = (CatalogPackageImpl)(registeredPackage instanceof CatalogPackageImpl ? registeredPackage : CatalogPackage.eINSTANCE);
		registeredPackage = EPackage.Registry.INSTANCE.getEPackage(PeoplePackage.eNS_URI);
		PeoplePackageImpl thePeoplePackage = (PeoplePackageImpl)(registeredPackage instanceof PeoplePackageImpl ? registeredPackage : PeoplePackage.eINSTANCE);
		registeredPackage = EPackage.Registry.INSTANCE.getEPackage(CirculationPackage.eNS_URI);
		CirculationPackageImpl theCirculationPackage = (CirculationPackageImpl)(registeredPackage instanceof CirculationPackageImpl ? registeredPackage : CirculationPackage.eINSTANCE);

		// Create package meta-data objects
		theAthenaeumPackage.createPackageContents();
		theCatalogPackage.createPackageContents();
		thePeoplePackage.createPackageContents();
		theCirculationPackage.createPackageContents();

		// Initialize created meta-data
		theAthenaeumPackage.initializePackageContents();
		theCatalogPackage.initializePackageContents();
		thePeoplePackage.initializePackageContents();
		theCirculationPackage.initializePackageContents();

		// Mark meta-data to indicate it can't be changed
		theAthenaeumPackage.freeze();

		// Update the registry and return the package
		EPackage.Registry.INSTANCE.put(AthenaeumPackage.eNS_URI, theAthenaeumPackage);
		return theAthenaeumPackage;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getLibrary() {
		return libraryEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getLibrary_Name() {
		return (EAttribute)libraryEClass.getEStructuralFeatures().get(0);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getLibrary_Books() {
		return (EReference)libraryEClass.getEStructuralFeatures().get(1);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getLibrary_Recordings() {
		return (EReference)libraryEClass.getEStructuralFeatures().get(2);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getLibrary_Writers() {
		return (EReference)libraryEClass.getEStructuralFeatures().get(3);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getLibrary_ReadingLists() {
		return (EReference)libraryEClass.getEStructuralFeatures().get(4);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getLibrary_Employees() {
		return (EReference)libraryEClass.getEStructuralFeatures().get(5);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getLibrary_Borrowers() {
		return (EReference)libraryEClass.getEStructuralFeatures().get(6);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getLibrary_Branches() {
		return (EReference)libraryEClass.getEStructuralFeatures().get(7);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public AthenaeumFactory getAthenaeumFactory() {
		return (AthenaeumFactory)getEFactoryInstance();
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
		libraryEClass = createEClass(LIBRARY);
		createEAttribute(libraryEClass, LIBRARY__NAME);
		createEReference(libraryEClass, LIBRARY__BOOKS);
		createEReference(libraryEClass, LIBRARY__RECORDINGS);
		createEReference(libraryEClass, LIBRARY__WRITERS);
		createEReference(libraryEClass, LIBRARY__READING_LISTS);
		createEReference(libraryEClass, LIBRARY__EMPLOYEES);
		createEReference(libraryEClass, LIBRARY__BORROWERS);
		createEReference(libraryEClass, LIBRARY__BRANCHES);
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
		CatalogPackage theCatalogPackage = (CatalogPackage)EPackage.Registry.INSTANCE.getEPackage(CatalogPackage.eNS_URI);
		PeoplePackage thePeoplePackage = (PeoplePackage)EPackage.Registry.INSTANCE.getEPackage(PeoplePackage.eNS_URI);
		CirculationPackage theCirculationPackage = (CirculationPackage)EPackage.Registry.INSTANCE.getEPackage(CirculationPackage.eNS_URI);

		// Create type parameters

		// Set bounds for type parameters

		// Add supertypes to classes

		// Initialize classes, features, and operations; add parameters
		initEClass(libraryEClass, Library.class, "Library", !IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);
		initEAttribute(getLibrary_Name(), ecorePackage.getEString(), "name", null, 0, 1, Library.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEReference(getLibrary_Books(), theCatalogPackage.getBook(), null, "books", null, 0, -1, Library.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEReference(getLibrary_Recordings(), theCatalogPackage.getRecording(), null, "recordings", null, 0, -1, Library.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEReference(getLibrary_Writers(), theCatalogPackage.getWriter(), null, "writers", null, 0, -1, Library.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEReference(getLibrary_ReadingLists(), theCatalogPackage.getReadingList(), null, "readingLists", null, 0, -1, Library.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEReference(getLibrary_Employees(), thePeoplePackage.getEmployee(), null, "employees", null, 0, -1, Library.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEReference(getLibrary_Borrowers(), thePeoplePackage.getBorrower(), null, "borrowers", null, 0, -1, Library.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEReference(getLibrary_Branches(), theCirculationPackage.getBranch(), null, "branches", null, 0, -1, Library.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);

		// Create resource
		createResource(eNS_URI);

		// Create annotations
		// http://www.eclipse.org/emf/2002/GenModel
		createGenModelAnnotations();
		// http://www.humanfactor.com/vernacular/validation
		createValidationAnnotations();
		// http://humanfactor.com/emf/conflict
		createConflictAnnotations();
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
			   "documentation", "A public library: what its catalog, its people and its branches hold."
		   });
		addAnnotation
		  (libraryEClass,
		   source,
		   new String[] {
			   "documentation", "A public library with several branches."
		   });
		addAnnotation
		  (getLibrary_Name(),
		   source,
		   new String[] {
			   "documentation", "What the library is called."
		   });
		addAnnotation
		  (getLibrary_Books(),
		   source,
		   new String[] {
			   "documentation", "The books of the catalog."
		   });
		addAnnotation
		  (getLibrary_Recordings(),
		   source,
		   new String[] {
			   "documentation", "The recordings of the catalog."
		   });
		addAnnotation
		  (getLibrary_Writers(),
		   source,
		   new String[] {
			   "documentation", "Who wrote them."
		   });
		addAnnotation
		  (getLibrary_ReadingLists(),
		   source,
		   new String[] {
			   "documentation", "The lists that recommend them."
		   });
		addAnnotation
		  (getLibrary_Employees(),
		   source,
		   new String[] {
			   "documentation", "Who works for the library."
		   });
		addAnnotation
		  (getLibrary_Borrowers(),
		   source,
		   new String[] {
			   "documentation", "Who has a library card."
		   });
		addAnnotation
		  (getLibrary_Branches(),
		   source,
		   new String[] {
			   "documentation", "The buildings of the library."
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
		  (getLibrary_Name(),
		   source,
		   new String[] {
			   "notBlank", "true"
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
		  (getLibrary_Borrowers(),
		   source,
		   new String[] {
			   "key", "cardNumber",
			   "key.onDuplicate", "conflict"
		   });
	}

} //AthenaeumPackageImpl

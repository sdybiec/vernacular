/**
 * Copyright (c) 2026 Vernacular contributors.
 * 
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0.
 * 
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.examples.athenaeum.catalog.impl;

import com.humanfactor.emf.vernacular.examples.athenaeum.AthenaeumPackage;

import com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Book;
import com.humanfactor.emf.vernacular.examples.athenaeum.catalog.CatalogFactory;
import com.humanfactor.emf.vernacular.examples.athenaeum.catalog.CatalogPackage;
import com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Category;
import com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Medium;
import com.humanfactor.emf.vernacular.examples.athenaeum.catalog.ReadingList;
import com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Recording;
import com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Work;
import com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Writer;

import com.humanfactor.emf.vernacular.examples.athenaeum.circulation.CirculationPackage;

import com.humanfactor.emf.vernacular.examples.athenaeum.circulation.impl.CirculationPackageImpl;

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
public class CatalogPackageImpl extends EPackageImpl implements CatalogPackage {
	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass workEClass = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass bookEClass = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass recordingEClass = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass writerEClass = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass readingListEClass = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EEnum categoryEEnum = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EEnum mediumEEnum = null;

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
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.catalog.CatalogPackage#eNS_URI
	 * @see #init()
	 * @generated
	 */
	private CatalogPackageImpl() {
		super(eNS_URI, CatalogFactory.eINSTANCE);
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
	 * <p>This method is used to initialize {@link CatalogPackage#eINSTANCE} when that field is accessed.
	 * Clients should not invoke it directly. Instead, they should simply access that field to obtain the package.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #eNS_URI
	 * @see #createPackageContents()
	 * @see #initializePackageContents()
	 * @generated
	 */
	public static CatalogPackage init() {
		if (isInited) return (CatalogPackage)EPackage.Registry.INSTANCE.getEPackage(CatalogPackage.eNS_URI);

		// Obtain or create and register package
		Object registeredCatalogPackage = EPackage.Registry.INSTANCE.get(eNS_URI);
		CatalogPackageImpl theCatalogPackage = registeredCatalogPackage instanceof CatalogPackageImpl ? (CatalogPackageImpl)registeredCatalogPackage : new CatalogPackageImpl();

		isInited = true;

		// Obtain or create and register interdependencies
		Object registeredPackage = EPackage.Registry.INSTANCE.getEPackage(AthenaeumPackage.eNS_URI);
		AthenaeumPackageImpl theAthenaeumPackage = (AthenaeumPackageImpl)(registeredPackage instanceof AthenaeumPackageImpl ? registeredPackage : AthenaeumPackage.eINSTANCE);
		registeredPackage = EPackage.Registry.INSTANCE.getEPackage(PeoplePackage.eNS_URI);
		PeoplePackageImpl thePeoplePackage = (PeoplePackageImpl)(registeredPackage instanceof PeoplePackageImpl ? registeredPackage : PeoplePackage.eINSTANCE);
		registeredPackage = EPackage.Registry.INSTANCE.getEPackage(CirculationPackage.eNS_URI);
		CirculationPackageImpl theCirculationPackage = (CirculationPackageImpl)(registeredPackage instanceof CirculationPackageImpl ? registeredPackage : CirculationPackage.eINSTANCE);

		// Create package meta-data objects
		theCatalogPackage.createPackageContents();
		theAthenaeumPackage.createPackageContents();
		thePeoplePackage.createPackageContents();
		theCirculationPackage.createPackageContents();

		// Initialize created meta-data
		theCatalogPackage.initializePackageContents();
		theAthenaeumPackage.initializePackageContents();
		thePeoplePackage.initializePackageContents();
		theCirculationPackage.initializePackageContents();

		// Mark meta-data to indicate it can't be changed
		theCatalogPackage.freeze();

		// Update the registry and return the package
		EPackage.Registry.INSTANCE.put(CatalogPackage.eNS_URI, theCatalogPackage);
		return theCatalogPackage;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getWork() {
		return workEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getWork_Title() {
		return (EAttribute)workEClass.getEStructuralFeatures().get(0);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getWork_Year() {
		return (EAttribute)workEClass.getEStructuralFeatures().get(1);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getWork_Category() {
		return (EAttribute)workEClass.getEStructuralFeatures().get(2);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getWork_ReferenceOnly() {
		return (EAttribute)workEClass.getEStructuralFeatures().get(3);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getWork_Writer() {
		return (EReference)workEClass.getEStructuralFeatures().get(4);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getBook() {
		return bookEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getBook_Pages() {
		return (EAttribute)bookEClass.getEStructuralFeatures().get(0);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getRecording() {
		return recordingEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getRecording_Minutes() {
		return (EAttribute)recordingEClass.getEStructuralFeatures().get(0);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getRecording_Medium() {
		return (EAttribute)recordingEClass.getEStructuralFeatures().get(1);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getWriter() {
		return writerEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getWriter_Born() {
		return (EAttribute)writerEClass.getEStructuralFeatures().get(0);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getWriter_Died() {
		return (EAttribute)writerEClass.getEStructuralFeatures().get(1);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getWriter_Works() {
		return (EReference)writerEClass.getEStructuralFeatures().get(2);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getWriter_WorkCount() {
		return (EAttribute)writerEClass.getEStructuralFeatures().get(3);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getReadingList() {
		return readingListEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getReadingList_Title() {
		return (EAttribute)readingListEClass.getEStructuralFeatures().get(0);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getReadingList_Compiler() {
		return (EReference)readingListEClass.getEStructuralFeatures().get(1);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getReadingList_Items() {
		return (EAttribute)readingListEClass.getEStructuralFeatures().get(2);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getReadingList_Books() {
		return (EReference)readingListEClass.getEStructuralFeatures().get(3);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getReadingList_Recordings() {
		return (EReference)readingListEClass.getEStructuralFeatures().get(4);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EEnum getCategory() {
		return categoryEEnum;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EEnum getMedium() {
		return mediumEEnum;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public CatalogFactory getCatalogFactory() {
		return (CatalogFactory)getEFactoryInstance();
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
		workEClass = createEClass(WORK);
		createEAttribute(workEClass, WORK__TITLE);
		createEAttribute(workEClass, WORK__YEAR);
		createEAttribute(workEClass, WORK__CATEGORY);
		createEAttribute(workEClass, WORK__REFERENCE_ONLY);
		createEReference(workEClass, WORK__WRITER);

		bookEClass = createEClass(BOOK);
		createEAttribute(bookEClass, BOOK__PAGES);

		recordingEClass = createEClass(RECORDING);
		createEAttribute(recordingEClass, RECORDING__MINUTES);
		createEAttribute(recordingEClass, RECORDING__MEDIUM);

		writerEClass = createEClass(WRITER);
		createEAttribute(writerEClass, WRITER__BORN);
		createEAttribute(writerEClass, WRITER__DIED);
		createEReference(writerEClass, WRITER__WORKS);
		createEAttribute(writerEClass, WRITER__WORK_COUNT);

		readingListEClass = createEClass(READING_LIST);
		createEAttribute(readingListEClass, READING_LIST__TITLE);
		createEReference(readingListEClass, READING_LIST__COMPILER);
		createEAttribute(readingListEClass, READING_LIST__ITEMS);
		createEReference(readingListEClass, READING_LIST__BOOKS);
		createEReference(readingListEClass, READING_LIST__RECORDINGS);

		// Create enums
		categoryEEnum = createEEnum(CATEGORY);
		mediumEEnum = createEEnum(MEDIUM);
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

		// Create type parameters

		// Set bounds for type parameters

		// Add supertypes to classes
		bookEClass.getESuperTypes().add(this.getWork());
		recordingEClass.getESuperTypes().add(this.getWork());
		writerEClass.getESuperTypes().add(thePeoplePackage.getPerson());

		// Initialize classes, features, and operations; add parameters
		initEClass(workEClass, Work.class, "Work", IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);
		initEAttribute(getWork_Title(), ecorePackage.getEString(), "title", null, 0, 1, Work.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getWork_Year(), ecorePackage.getEInt(), "year", null, 0, 1, Work.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getWork_Category(), this.getCategory(), "category", null, 0, 1, Work.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getWork_ReferenceOnly(), ecorePackage.getEBoolean(), "referenceOnly", null, 0, 1, Work.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEReference(getWork_Writer(), this.getWriter(), this.getWriter_Works(), "writer", null, 0, 1, Work.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_COMPOSITE, IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);

		initEClass(bookEClass, Book.class, "Book", !IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);
		initEAttribute(getBook_Pages(), ecorePackage.getEInt(), "pages", null, 0, 1, Book.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);

		initEClass(recordingEClass, Recording.class, "Recording", !IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);
		initEAttribute(getRecording_Minutes(), ecorePackage.getEInt(), "minutes", null, 0, 1, Recording.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getRecording_Medium(), this.getMedium(), "medium", null, 0, 1, Recording.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);

		initEClass(writerEClass, Writer.class, "Writer", !IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);
		initEAttribute(getWriter_Born(), ecorePackage.getEInt(), "born", null, 0, 1, Writer.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getWriter_Died(), ecorePackage.getEInt(), "died", null, 0, 1, Writer.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEReference(getWriter_Works(), this.getWork(), this.getWork_Writer(), "works", null, 0, -1, Writer.class, IS_TRANSIENT, !IS_VOLATILE, !IS_CHANGEABLE, !IS_COMPOSITE, IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getWriter_WorkCount(), ecorePackage.getEInt(), "workCount", null, 0, 1, Writer.class, IS_TRANSIENT, IS_VOLATILE, !IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, IS_DERIVED, IS_ORDERED);

		initEClass(readingListEClass, ReadingList.class, "ReadingList", !IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);
		initEAttribute(getReadingList_Title(), ecorePackage.getEString(), "title", null, 0, 1, ReadingList.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEReference(getReadingList_Compiler(), thePeoplePackage.getEmployee(), null, "compiler", null, 0, 1, ReadingList.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_COMPOSITE, IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getReadingList_Items(), ecorePackage.getEFeatureMapEntry(), "items", null, 0, -1, ReadingList.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, !IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEReference(getReadingList_Books(), this.getBook(), null, "books", null, 0, -1, ReadingList.class, IS_TRANSIENT, IS_VOLATILE, IS_CHANGEABLE, !IS_COMPOSITE, IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, IS_DERIVED, IS_ORDERED);
		initEReference(getReadingList_Recordings(), this.getRecording(), null, "recordings", null, 0, -1, ReadingList.class, IS_TRANSIENT, IS_VOLATILE, IS_CHANGEABLE, !IS_COMPOSITE, IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, IS_DERIVED, IS_ORDERED);

		// Initialize enums and add enum literals
		initEEnum(categoryEEnum, Category.class, "Category");
		addEEnumLiteral(categoryEEnum, Category.FICTION);
		addEEnumLiteral(categoryEEnum, Category.MYSTERY);
		addEEnumLiteral(categoryEEnum, Category.SCIENCE_FICTION);
		addEEnumLiteral(categoryEEnum, Category.POETRY);
		addEEnumLiteral(categoryEEnum, Category.BIOGRAPHY);
		addEEnumLiteral(categoryEEnum, Category.HISTORY);
		addEEnumLiteral(categoryEEnum, Category.SCIENCE);
		addEEnumLiteral(categoryEEnum, Category.TRAVEL);

		initEEnum(mediumEEnum, Medium.class, "Medium");
		addEEnumLiteral(mediumEEnum, Medium.DISC);
		addEEnumLiteral(mediumEEnum, Medium.TAPE);
		addEEnumLiteral(mediumEEnum, Medium.VINYL);
		addEEnumLiteral(mediumEEnum, Medium.DOWNLOAD);

		// Create resource
		createResource(eNS_URI);

		// Create annotations
		// http://www.eclipse.org/emf/2002/GenModel
		createGenModelAnnotations();
		// http://www.humanfactor.com/vernacular/validation
		createValidationAnnotations();
		// http://www.humanfactor.com/vernacular/model
		createModelAnnotations();
		// http:///org/eclipse/emf/ecore/util/ExtendedMetaData
		createExtendedMetaDataAnnotations();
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
			   "documentation", "What the library knows of: works, who wrote them, and lists that recommend them. Whether there is a copy to borrow is the circulation\'s business."
		   });
		addAnnotation
		  (categoryEEnum,
		   source,
		   new String[] {
			   "documentation", "What a work is about."
		   });
		addAnnotation
		  (mediumEEnum,
		   source,
		   new String[] {
			   "documentation", "What a recording is on."
		   });
		addAnnotation
		  (workEClass,
		   source,
		   new String[] {
			   "documentation", "Something that can be read or listened to."
		   });
		addAnnotation
		  (getWork_Title(),
		   source,
		   new String[] {
			   "documentation", "The title, with its article, as in The Time Machine."
		   });
		addAnnotation
		  (getWork_Year(),
		   source,
		   new String[] {
			   "documentation", "The year it first came out. Empty if it isn\'t known."
		   });
		addAnnotation
		  (getWork_Category(),
		   source,
		   new String[] {
			   "documentation", "What it is about."
		   });
		addAnnotation
		  (getWork_ReferenceOnly(),
		   source,
		   new String[] {
			   "documentation", "Whether it stays in the library, so that no copy can be lent."
		   });
		addAnnotation
		  (getWork_Writer(),
		   source,
		   new String[] {
			   "documentation", "Who wrote it."
		   });
		addAnnotation
		  (bookEClass,
		   source,
		   new String[] {
			   "documentation", "A work to read."
		   });
		addAnnotation
		  (getBook_Pages(),
		   source,
		   new String[] {
			   "documentation", "How many pages it has. Empty if it isn\'t known."
		   });
		addAnnotation
		  (recordingEClass,
		   source,
		   new String[] {
			   "documentation", "A work to listen to."
		   });
		addAnnotation
		  (getRecording_Minutes(),
		   source,
		   new String[] {
			   "documentation", "How long it plays. Empty if it isn\'t known."
		   });
		addAnnotation
		  (getRecording_Medium(),
		   source,
		   new String[] {
			   "documentation", "What it is on."
		   });
		addAnnotation
		  (writerEClass,
		   source,
		   new String[] {
			   "documentation", "Somebody who wrote a work in the catalog."
		   });
		addAnnotation
		  (getWriter_Born(),
		   source,
		   new String[] {
			   "documentation", "The year of birth. Empty if it isn\'t known."
		   });
		addAnnotation
		  (getWriter_Died(),
		   source,
		   new String[] {
			   "documentation", "The year of death. Empty if the writer is alive or it isn\'t known."
		   });
		addAnnotation
		  (getWriter_Works(),
		   source,
		   new String[] {
			   "documentation", "What the writer wrote. Choosing a work\'s writer changes it."
		   });
		addAnnotation
		  (getWriter_WorkCount(),
		   source,
		   new String[] {
			   "documentation", "How many works the catalog has by the writer."
		   });
		addAnnotation
		  (readingListEClass,
		   source,
		   new String[] {
			   "documentation", "Works that somebody recommends, in the order to take them."
		   });
		addAnnotation
		  (getReadingList_Title(),
		   source,
		   new String[] {
			   "documentation", "What the list is called."
		   });
		addAnnotation
		  (getReadingList_Compiler(),
		   source,
		   new String[] {
			   "documentation", "Who put the list together."
		   });
		addAnnotation
		  (getReadingList_Items(),
		   source,
		   new String[] {
			   "documentation", "The books and the recordings, in one order."
		   });
		addAnnotation
		  (getReadingList_Books(),
		   source,
		   new String[] {
			   "documentation", "The books among them."
		   });
		addAnnotation
		  (getReadingList_Recordings(),
		   source,
		   new String[] {
			   "documentation", "The recordings among them."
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
		  (getWork_Title(),
		   source,
		   new String[] {
			   "notBlank", "true"
		   });
		addAnnotation
		  (getWork_Year(),
		   source,
		   new String[] {
			   "min", "0",
			   "max", "2100"
		   });
		addAnnotation
		  (getBook_Pages(),
		   source,
		   new String[] {
			   "min", "0",
			   "max", "10000"
		   });
		addAnnotation
		  (getRecording_Minutes(),
		   source,
		   new String[] {
			   "min", "0",
			   "max", "10000"
		   });
		addAnnotation
		  (getReadingList_Title(),
		   source,
		   new String[] {
			   "notBlank", "true"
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
		  (getWork_Writer(),
		   source,
		   new String[] {
			   "onDelete", "restrict"
		   });
		addAnnotation
		  (getWriter_WorkCount(),
		   source,
		   new String[] {
			   "dependsOn", "works"
		   });
	}

	/**
	 * Initializes the annotations for <b>http:///org/eclipse/emf/ecore/util/ExtendedMetaData</b>.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	protected void createExtendedMetaDataAnnotations() {
		String source = "http:///org/eclipse/emf/ecore/util/ExtendedMetaData";
		addAnnotation
		  (getReadingList_Items(),
		   source,
		   new String[] {
			   "kind", "group",
			   "name", "items:2"
		   });
		addAnnotation
		  (getReadingList_Books(),
		   source,
		   new String[] {
			   "kind", "element",
			   "name", "books",
			   "group", "#items:2"
		   });
		addAnnotation
		  (getReadingList_Recordings(),
		   source,
		   new String[] {
			   "kind", "element",
			   "name", "recordings",
			   "group", "#items:2"
		   });
	}

} //CatalogPackageImpl

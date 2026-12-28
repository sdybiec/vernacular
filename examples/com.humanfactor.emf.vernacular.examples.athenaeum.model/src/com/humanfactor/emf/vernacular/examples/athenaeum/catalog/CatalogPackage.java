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

import com.humanfactor.emf.vernacular.examples.athenaeum.people.PeoplePackage;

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
 * What the library knows of: works, who wrote them, and lists that recommend them. Whether there is a copy to borrow is the circulation's business.
 * <!-- end-model-doc -->
 * @see com.humanfactor.emf.vernacular.examples.athenaeum.catalog.CatalogFactory
 * @model kind="package"
 * @generated
 */
public interface CatalogPackage extends EPackage {
	/**
	 * The package name.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	String eNAME = "catalog";

	/**
	 * The package namespace URI.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	String eNS_URI = "http://www.humanfactor.com/vernacular/athenaeum/catalog/1.0.0";

	/**
	 * The package namespace name.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	String eNS_PREFIX = "catalog";

	/**
	 * The singleton instance of the package.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	CatalogPackage eINSTANCE = com.humanfactor.emf.vernacular.examples.athenaeum.catalog.impl.CatalogPackageImpl.init();

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.impl.WorkImpl <em>Work</em>}' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.catalog.impl.WorkImpl
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.catalog.impl.CatalogPackageImpl#getWork()
	 * @generated
	 */
	int WORK = 0;

	/**
	 * The feature id for the '<em><b>Title</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int WORK__TITLE = 0;

	/**
	 * The feature id for the '<em><b>Year</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int WORK__YEAR = 1;

	/**
	 * The feature id for the '<em><b>Category</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int WORK__CATEGORY = 2;

	/**
	 * The feature id for the '<em><b>Reference Only</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int WORK__REFERENCE_ONLY = 3;

	/**
	 * The feature id for the '<em><b>Writer</b></em>' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int WORK__WRITER = 4;

	/**
	 * The number of structural features of the '<em>Work</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int WORK_FEATURE_COUNT = 5;

	/**
	 * The number of operations of the '<em>Work</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int WORK_OPERATION_COUNT = 0;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.impl.BookImpl <em>Book</em>}' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.catalog.impl.BookImpl
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.catalog.impl.CatalogPackageImpl#getBook()
	 * @generated
	 */
	int BOOK = 1;

	/**
	 * The feature id for the '<em><b>Title</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int BOOK__TITLE = WORK__TITLE;

	/**
	 * The feature id for the '<em><b>Year</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int BOOK__YEAR = WORK__YEAR;

	/**
	 * The feature id for the '<em><b>Category</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int BOOK__CATEGORY = WORK__CATEGORY;

	/**
	 * The feature id for the '<em><b>Reference Only</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int BOOK__REFERENCE_ONLY = WORK__REFERENCE_ONLY;

	/**
	 * The feature id for the '<em><b>Writer</b></em>' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int BOOK__WRITER = WORK__WRITER;

	/**
	 * The feature id for the '<em><b>Pages</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int BOOK__PAGES = WORK_FEATURE_COUNT + 0;

	/**
	 * The number of structural features of the '<em>Book</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int BOOK_FEATURE_COUNT = WORK_FEATURE_COUNT + 1;

	/**
	 * The number of operations of the '<em>Book</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int BOOK_OPERATION_COUNT = WORK_OPERATION_COUNT + 0;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.impl.RecordingImpl <em>Recording</em>}' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.catalog.impl.RecordingImpl
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.catalog.impl.CatalogPackageImpl#getRecording()
	 * @generated
	 */
	int RECORDING = 2;

	/**
	 * The feature id for the '<em><b>Title</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int RECORDING__TITLE = WORK__TITLE;

	/**
	 * The feature id for the '<em><b>Year</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int RECORDING__YEAR = WORK__YEAR;

	/**
	 * The feature id for the '<em><b>Category</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int RECORDING__CATEGORY = WORK__CATEGORY;

	/**
	 * The feature id for the '<em><b>Reference Only</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int RECORDING__REFERENCE_ONLY = WORK__REFERENCE_ONLY;

	/**
	 * The feature id for the '<em><b>Writer</b></em>' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int RECORDING__WRITER = WORK__WRITER;

	/**
	 * The feature id for the '<em><b>Minutes</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int RECORDING__MINUTES = WORK_FEATURE_COUNT + 0;

	/**
	 * The feature id for the '<em><b>Medium</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int RECORDING__MEDIUM = WORK_FEATURE_COUNT + 1;

	/**
	 * The number of structural features of the '<em>Recording</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int RECORDING_FEATURE_COUNT = WORK_FEATURE_COUNT + 2;

	/**
	 * The number of operations of the '<em>Recording</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int RECORDING_OPERATION_COUNT = WORK_OPERATION_COUNT + 0;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.impl.WriterImpl <em>Writer</em>}' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.catalog.impl.WriterImpl
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.catalog.impl.CatalogPackageImpl#getWriter()
	 * @generated
	 */
	int WRITER = 3;

	/**
	 * The feature id for the '<em><b>First Name</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int WRITER__FIRST_NAME = PeoplePackage.PERSON__FIRST_NAME;

	/**
	 * The feature id for the '<em><b>Last Name</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int WRITER__LAST_NAME = PeoplePackage.PERSON__LAST_NAME;

	/**
	 * The feature id for the '<em><b>Born</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int WRITER__BORN = PeoplePackage.PERSON_FEATURE_COUNT + 0;

	/**
	 * The feature id for the '<em><b>Died</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int WRITER__DIED = PeoplePackage.PERSON_FEATURE_COUNT + 1;

	/**
	 * The feature id for the '<em><b>Works</b></em>' reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int WRITER__WORKS = PeoplePackage.PERSON_FEATURE_COUNT + 2;

	/**
	 * The feature id for the '<em><b>Work Count</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int WRITER__WORK_COUNT = PeoplePackage.PERSON_FEATURE_COUNT + 3;

	/**
	 * The number of structural features of the '<em>Writer</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int WRITER_FEATURE_COUNT = PeoplePackage.PERSON_FEATURE_COUNT + 4;

	/**
	 * The number of operations of the '<em>Writer</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int WRITER_OPERATION_COUNT = PeoplePackage.PERSON_OPERATION_COUNT + 0;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.impl.ReadingListImpl <em>Reading List</em>}' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.catalog.impl.ReadingListImpl
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.catalog.impl.CatalogPackageImpl#getReadingList()
	 * @generated
	 */
	int READING_LIST = 4;

	/**
	 * The feature id for the '<em><b>Title</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int READING_LIST__TITLE = 0;

	/**
	 * The feature id for the '<em><b>Compiler</b></em>' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int READING_LIST__COMPILER = 1;

	/**
	 * The feature id for the '<em><b>Items</b></em>' attribute list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int READING_LIST__ITEMS = 2;

	/**
	 * The feature id for the '<em><b>Books</b></em>' reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int READING_LIST__BOOKS = 3;

	/**
	 * The feature id for the '<em><b>Recordings</b></em>' reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int READING_LIST__RECORDINGS = 4;

	/**
	 * The number of structural features of the '<em>Reading List</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int READING_LIST_FEATURE_COUNT = 5;

	/**
	 * The number of operations of the '<em>Reading List</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int READING_LIST_OPERATION_COUNT = 0;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Category <em>Category</em>}' enum.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Category
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.catalog.impl.CatalogPackageImpl#getCategory()
	 * @generated
	 */
	int CATEGORY = 5;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Medium <em>Medium</em>}' enum.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Medium
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.catalog.impl.CatalogPackageImpl#getMedium()
	 * @generated
	 */
	int MEDIUM = 6;


	/**
	 * Returns the meta object for class '{@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Work <em>Work</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for class '<em>Work</em>'.
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Work
	 * @generated
	 */
	EClass getWork();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Work#getTitle <em>Title</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Title</em>'.
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Work#getTitle()
	 * @see #getWork()
	 * @generated
	 */
	EAttribute getWork_Title();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Work#getYear <em>Year</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Year</em>'.
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Work#getYear()
	 * @see #getWork()
	 * @generated
	 */
	EAttribute getWork_Year();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Work#getCategory <em>Category</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Category</em>'.
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Work#getCategory()
	 * @see #getWork()
	 * @generated
	 */
	EAttribute getWork_Category();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Work#isReferenceOnly <em>Reference Only</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Reference Only</em>'.
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Work#isReferenceOnly()
	 * @see #getWork()
	 * @generated
	 */
	EAttribute getWork_ReferenceOnly();

	/**
	 * Returns the meta object for the reference '{@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Work#getWriter <em>Writer</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the reference '<em>Writer</em>'.
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Work#getWriter()
	 * @see #getWork()
	 * @generated
	 */
	EReference getWork_Writer();

	/**
	 * Returns the meta object for class '{@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Book <em>Book</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for class '<em>Book</em>'.
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Book
	 * @generated
	 */
	EClass getBook();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Book#getPages <em>Pages</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Pages</em>'.
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Book#getPages()
	 * @see #getBook()
	 * @generated
	 */
	EAttribute getBook_Pages();

	/**
	 * Returns the meta object for class '{@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Recording <em>Recording</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for class '<em>Recording</em>'.
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Recording
	 * @generated
	 */
	EClass getRecording();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Recording#getMinutes <em>Minutes</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Minutes</em>'.
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Recording#getMinutes()
	 * @see #getRecording()
	 * @generated
	 */
	EAttribute getRecording_Minutes();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Recording#getMedium <em>Medium</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Medium</em>'.
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Recording#getMedium()
	 * @see #getRecording()
	 * @generated
	 */
	EAttribute getRecording_Medium();

	/**
	 * Returns the meta object for class '{@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Writer <em>Writer</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for class '<em>Writer</em>'.
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Writer
	 * @generated
	 */
	EClass getWriter();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Writer#getBorn <em>Born</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Born</em>'.
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Writer#getBorn()
	 * @see #getWriter()
	 * @generated
	 */
	EAttribute getWriter_Born();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Writer#getDied <em>Died</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Died</em>'.
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Writer#getDied()
	 * @see #getWriter()
	 * @generated
	 */
	EAttribute getWriter_Died();

	/**
	 * Returns the meta object for the reference list '{@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Writer#getWorks <em>Works</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the reference list '<em>Works</em>'.
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Writer#getWorks()
	 * @see #getWriter()
	 * @generated
	 */
	EReference getWriter_Works();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Writer#getWorkCount <em>Work Count</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Work Count</em>'.
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Writer#getWorkCount()
	 * @see #getWriter()
	 * @generated
	 */
	EAttribute getWriter_WorkCount();

	/**
	 * Returns the meta object for class '{@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.ReadingList <em>Reading List</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for class '<em>Reading List</em>'.
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.catalog.ReadingList
	 * @generated
	 */
	EClass getReadingList();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.ReadingList#getTitle <em>Title</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Title</em>'.
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.catalog.ReadingList#getTitle()
	 * @see #getReadingList()
	 * @generated
	 */
	EAttribute getReadingList_Title();

	/**
	 * Returns the meta object for the reference '{@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.ReadingList#getCompiler <em>Compiler</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the reference '<em>Compiler</em>'.
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.catalog.ReadingList#getCompiler()
	 * @see #getReadingList()
	 * @generated
	 */
	EReference getReadingList_Compiler();

	/**
	 * Returns the meta object for the attribute list '{@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.ReadingList#getItems <em>Items</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute list '<em>Items</em>'.
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.catalog.ReadingList#getItems()
	 * @see #getReadingList()
	 * @generated
	 */
	EAttribute getReadingList_Items();

	/**
	 * Returns the meta object for the reference list '{@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.ReadingList#getBooks <em>Books</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the reference list '<em>Books</em>'.
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.catalog.ReadingList#getBooks()
	 * @see #getReadingList()
	 * @generated
	 */
	EReference getReadingList_Books();

	/**
	 * Returns the meta object for the reference list '{@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.ReadingList#getRecordings <em>Recordings</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the reference list '<em>Recordings</em>'.
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.catalog.ReadingList#getRecordings()
	 * @see #getReadingList()
	 * @generated
	 */
	EReference getReadingList_Recordings();

	/**
	 * Returns the meta object for enum '{@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Category <em>Category</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for enum '<em>Category</em>'.
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Category
	 * @generated
	 */
	EEnum getCategory();

	/**
	 * Returns the meta object for enum '{@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Medium <em>Medium</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for enum '<em>Medium</em>'.
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Medium
	 * @generated
	 */
	EEnum getMedium();

	/**
	 * Returns the factory that creates the instances of the model.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the factory that creates the instances of the model.
	 * @generated
	 */
	CatalogFactory getCatalogFactory();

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
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.impl.WorkImpl <em>Work</em>}' class.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.examples.athenaeum.catalog.impl.WorkImpl
		 * @see com.humanfactor.emf.vernacular.examples.athenaeum.catalog.impl.CatalogPackageImpl#getWork()
		 * @generated
		 */
		EClass WORK = eINSTANCE.getWork();

		/**
		 * The meta object literal for the '<em><b>Title</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute WORK__TITLE = eINSTANCE.getWork_Title();

		/**
		 * The meta object literal for the '<em><b>Year</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute WORK__YEAR = eINSTANCE.getWork_Year();

		/**
		 * The meta object literal for the '<em><b>Category</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute WORK__CATEGORY = eINSTANCE.getWork_Category();

		/**
		 * The meta object literal for the '<em><b>Reference Only</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute WORK__REFERENCE_ONLY = eINSTANCE.getWork_ReferenceOnly();

		/**
		 * The meta object literal for the '<em><b>Writer</b></em>' reference feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference WORK__WRITER = eINSTANCE.getWork_Writer();

		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.impl.BookImpl <em>Book</em>}' class.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.examples.athenaeum.catalog.impl.BookImpl
		 * @see com.humanfactor.emf.vernacular.examples.athenaeum.catalog.impl.CatalogPackageImpl#getBook()
		 * @generated
		 */
		EClass BOOK = eINSTANCE.getBook();

		/**
		 * The meta object literal for the '<em><b>Pages</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute BOOK__PAGES = eINSTANCE.getBook_Pages();

		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.impl.RecordingImpl <em>Recording</em>}' class.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.examples.athenaeum.catalog.impl.RecordingImpl
		 * @see com.humanfactor.emf.vernacular.examples.athenaeum.catalog.impl.CatalogPackageImpl#getRecording()
		 * @generated
		 */
		EClass RECORDING = eINSTANCE.getRecording();

		/**
		 * The meta object literal for the '<em><b>Minutes</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute RECORDING__MINUTES = eINSTANCE.getRecording_Minutes();

		/**
		 * The meta object literal for the '<em><b>Medium</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute RECORDING__MEDIUM = eINSTANCE.getRecording_Medium();

		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.impl.WriterImpl <em>Writer</em>}' class.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.examples.athenaeum.catalog.impl.WriterImpl
		 * @see com.humanfactor.emf.vernacular.examples.athenaeum.catalog.impl.CatalogPackageImpl#getWriter()
		 * @generated
		 */
		EClass WRITER = eINSTANCE.getWriter();

		/**
		 * The meta object literal for the '<em><b>Born</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute WRITER__BORN = eINSTANCE.getWriter_Born();

		/**
		 * The meta object literal for the '<em><b>Died</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute WRITER__DIED = eINSTANCE.getWriter_Died();

		/**
		 * The meta object literal for the '<em><b>Works</b></em>' reference list feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference WRITER__WORKS = eINSTANCE.getWriter_Works();

		/**
		 * The meta object literal for the '<em><b>Work Count</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute WRITER__WORK_COUNT = eINSTANCE.getWriter_WorkCount();

		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.impl.ReadingListImpl <em>Reading List</em>}' class.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.examples.athenaeum.catalog.impl.ReadingListImpl
		 * @see com.humanfactor.emf.vernacular.examples.athenaeum.catalog.impl.CatalogPackageImpl#getReadingList()
		 * @generated
		 */
		EClass READING_LIST = eINSTANCE.getReadingList();

		/**
		 * The meta object literal for the '<em><b>Title</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute READING_LIST__TITLE = eINSTANCE.getReadingList_Title();

		/**
		 * The meta object literal for the '<em><b>Compiler</b></em>' reference feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference READING_LIST__COMPILER = eINSTANCE.getReadingList_Compiler();

		/**
		 * The meta object literal for the '<em><b>Items</b></em>' attribute list feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute READING_LIST__ITEMS = eINSTANCE.getReadingList_Items();

		/**
		 * The meta object literal for the '<em><b>Books</b></em>' reference list feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference READING_LIST__BOOKS = eINSTANCE.getReadingList_Books();

		/**
		 * The meta object literal for the '<em><b>Recordings</b></em>' reference list feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference READING_LIST__RECORDINGS = eINSTANCE.getReadingList_Recordings();

		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Category <em>Category</em>}' enum.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Category
		 * @see com.humanfactor.emf.vernacular.examples.athenaeum.catalog.impl.CatalogPackageImpl#getCategory()
		 * @generated
		 */
		EEnum CATEGORY = eINSTANCE.getCategory();

		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Medium <em>Medium</em>}' enum.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Medium
		 * @see com.humanfactor.emf.vernacular.examples.athenaeum.catalog.impl.CatalogPackageImpl#getMedium()
		 * @generated
		 */
		EEnum MEDIUM = eINSTANCE.getMedium();

	}

} //CatalogPackage

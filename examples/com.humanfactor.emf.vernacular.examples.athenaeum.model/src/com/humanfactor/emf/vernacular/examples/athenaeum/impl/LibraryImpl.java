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

import com.humanfactor.emf.vernacular.examples.athenaeum.AthenaeumPackage;
import com.humanfactor.emf.vernacular.examples.athenaeum.Library;

import com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Book;
import com.humanfactor.emf.vernacular.examples.athenaeum.catalog.ReadingList;
import com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Recording;
import com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Writer;

import com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Branch;

import com.humanfactor.emf.vernacular.examples.athenaeum.people.Borrower;
import com.humanfactor.emf.vernacular.examples.athenaeum.people.Employee;

import java.util.Collection;

import org.eclipse.emf.common.notify.Notification;
import org.eclipse.emf.common.notify.NotificationChain;

import org.eclipse.emf.common.util.EList;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.InternalEObject;

import org.eclipse.emf.ecore.impl.ENotificationImpl;
import org.eclipse.emf.ecore.impl.MinimalEObjectImpl;

import org.eclipse.emf.ecore.util.EObjectContainmentEList;
import org.eclipse.emf.ecore.util.InternalEList;

/**
 * <!-- begin-user-doc -->
 * An implementation of the model object '<em><b>Library</b></em>'.
 * <!-- end-user-doc -->
 * <p>
 * The following features are implemented:
 * </p>
 * <ul>
 *   <li>{@link com.humanfactor.emf.vernacular.examples.athenaeum.impl.LibraryImpl#getName <em>Name</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.examples.athenaeum.impl.LibraryImpl#getBooks <em>Books</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.examples.athenaeum.impl.LibraryImpl#getRecordings <em>Recordings</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.examples.athenaeum.impl.LibraryImpl#getWriters <em>Writers</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.examples.athenaeum.impl.LibraryImpl#getReadingLists <em>Reading Lists</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.examples.athenaeum.impl.LibraryImpl#getEmployees <em>Employees</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.examples.athenaeum.impl.LibraryImpl#getBorrowers <em>Borrowers</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.examples.athenaeum.impl.LibraryImpl#getBranches <em>Branches</em>}</li>
 * </ul>
 *
 * @generated
 */
public class LibraryImpl extends MinimalEObjectImpl.Container implements Library {
	/**
	 * The default value of the '{@link #getName() <em>Name</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getName()
	 * @generated
	 * @ordered
	 */
	protected static final String NAME_EDEFAULT = null;

	/**
	 * The cached value of the '{@link #getName() <em>Name</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getName()
	 * @generated
	 * @ordered
	 */
	protected String name = NAME_EDEFAULT;

	/**
	 * The cached value of the '{@link #getBooks() <em>Books</em>}' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getBooks()
	 * @generated
	 * @ordered
	 */
	protected EList<Book> books;

	/**
	 * The cached value of the '{@link #getRecordings() <em>Recordings</em>}' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getRecordings()
	 * @generated
	 * @ordered
	 */
	protected EList<Recording> recordings;

	/**
	 * The cached value of the '{@link #getWriters() <em>Writers</em>}' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getWriters()
	 * @generated
	 * @ordered
	 */
	protected EList<Writer> writers;

	/**
	 * The cached value of the '{@link #getReadingLists() <em>Reading Lists</em>}' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getReadingLists()
	 * @generated
	 * @ordered
	 */
	protected EList<ReadingList> readingLists;

	/**
	 * The cached value of the '{@link #getEmployees() <em>Employees</em>}' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getEmployees()
	 * @generated
	 * @ordered
	 */
	protected EList<Employee> employees;

	/**
	 * The cached value of the '{@link #getBorrowers() <em>Borrowers</em>}' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getBorrowers()
	 * @generated
	 * @ordered
	 */
	protected EList<Borrower> borrowers;

	/**
	 * The cached value of the '{@link #getBranches() <em>Branches</em>}' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getBranches()
	 * @generated
	 * @ordered
	 */
	protected EList<Branch> branches;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	protected LibraryImpl() {
		super();
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	protected EClass eStaticClass() {
		return AthenaeumPackage.Literals.LIBRARY;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public String getName() {
		return name;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setName(String newName) {
		String oldName = name;
		name = newName;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, AthenaeumPackage.LIBRARY__NAME, oldName, name));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EList<Book> getBooks() {
		if (books == null) {
			books = new EObjectContainmentEList<Book>(Book.class, this, AthenaeumPackage.LIBRARY__BOOKS);
		}
		return books;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EList<Recording> getRecordings() {
		if (recordings == null) {
			recordings = new EObjectContainmentEList<Recording>(Recording.class, this, AthenaeumPackage.LIBRARY__RECORDINGS);
		}
		return recordings;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EList<Writer> getWriters() {
		if (writers == null) {
			writers = new EObjectContainmentEList<Writer>(Writer.class, this, AthenaeumPackage.LIBRARY__WRITERS);
		}
		return writers;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EList<ReadingList> getReadingLists() {
		if (readingLists == null) {
			readingLists = new EObjectContainmentEList<ReadingList>(ReadingList.class, this, AthenaeumPackage.LIBRARY__READING_LISTS);
		}
		return readingLists;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EList<Employee> getEmployees() {
		if (employees == null) {
			employees = new EObjectContainmentEList<Employee>(Employee.class, this, AthenaeumPackage.LIBRARY__EMPLOYEES);
		}
		return employees;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EList<Borrower> getBorrowers() {
		if (borrowers == null) {
			borrowers = new EObjectContainmentEList<Borrower>(Borrower.class, this, AthenaeumPackage.LIBRARY__BORROWERS);
		}
		return borrowers;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EList<Branch> getBranches() {
		if (branches == null) {
			branches = new EObjectContainmentEList<Branch>(Branch.class, this, AthenaeumPackage.LIBRARY__BRANCHES);
		}
		return branches;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public NotificationChain eInverseRemove(InternalEObject otherEnd, int featureID, NotificationChain msgs) {
		switch (featureID) {
			case AthenaeumPackage.LIBRARY__BOOKS:
				return ((InternalEList<?>)getBooks()).basicRemove(otherEnd, msgs);
			case AthenaeumPackage.LIBRARY__RECORDINGS:
				return ((InternalEList<?>)getRecordings()).basicRemove(otherEnd, msgs);
			case AthenaeumPackage.LIBRARY__WRITERS:
				return ((InternalEList<?>)getWriters()).basicRemove(otherEnd, msgs);
			case AthenaeumPackage.LIBRARY__READING_LISTS:
				return ((InternalEList<?>)getReadingLists()).basicRemove(otherEnd, msgs);
			case AthenaeumPackage.LIBRARY__EMPLOYEES:
				return ((InternalEList<?>)getEmployees()).basicRemove(otherEnd, msgs);
			case AthenaeumPackage.LIBRARY__BORROWERS:
				return ((InternalEList<?>)getBorrowers()).basicRemove(otherEnd, msgs);
			case AthenaeumPackage.LIBRARY__BRANCHES:
				return ((InternalEList<?>)getBranches()).basicRemove(otherEnd, msgs);
		}
		return super.eInverseRemove(otherEnd, featureID, msgs);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public Object eGet(int featureID, boolean resolve, boolean coreType) {
		switch (featureID) {
			case AthenaeumPackage.LIBRARY__NAME:
				return getName();
			case AthenaeumPackage.LIBRARY__BOOKS:
				return getBooks();
			case AthenaeumPackage.LIBRARY__RECORDINGS:
				return getRecordings();
			case AthenaeumPackage.LIBRARY__WRITERS:
				return getWriters();
			case AthenaeumPackage.LIBRARY__READING_LISTS:
				return getReadingLists();
			case AthenaeumPackage.LIBRARY__EMPLOYEES:
				return getEmployees();
			case AthenaeumPackage.LIBRARY__BORROWERS:
				return getBorrowers();
			case AthenaeumPackage.LIBRARY__BRANCHES:
				return getBranches();
		}
		return super.eGet(featureID, resolve, coreType);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@SuppressWarnings("unchecked")
	@Override
	public void eSet(int featureID, Object newValue) {
		switch (featureID) {
			case AthenaeumPackage.LIBRARY__NAME:
				setName((String)newValue);
				return;
			case AthenaeumPackage.LIBRARY__BOOKS:
				getBooks().clear();
				getBooks().addAll((Collection<? extends Book>)newValue);
				return;
			case AthenaeumPackage.LIBRARY__RECORDINGS:
				getRecordings().clear();
				getRecordings().addAll((Collection<? extends Recording>)newValue);
				return;
			case AthenaeumPackage.LIBRARY__WRITERS:
				getWriters().clear();
				getWriters().addAll((Collection<? extends Writer>)newValue);
				return;
			case AthenaeumPackage.LIBRARY__READING_LISTS:
				getReadingLists().clear();
				getReadingLists().addAll((Collection<? extends ReadingList>)newValue);
				return;
			case AthenaeumPackage.LIBRARY__EMPLOYEES:
				getEmployees().clear();
				getEmployees().addAll((Collection<? extends Employee>)newValue);
				return;
			case AthenaeumPackage.LIBRARY__BORROWERS:
				getBorrowers().clear();
				getBorrowers().addAll((Collection<? extends Borrower>)newValue);
				return;
			case AthenaeumPackage.LIBRARY__BRANCHES:
				getBranches().clear();
				getBranches().addAll((Collection<? extends Branch>)newValue);
				return;
		}
		super.eSet(featureID, newValue);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void eUnset(int featureID) {
		switch (featureID) {
			case AthenaeumPackage.LIBRARY__NAME:
				setName(NAME_EDEFAULT);
				return;
			case AthenaeumPackage.LIBRARY__BOOKS:
				getBooks().clear();
				return;
			case AthenaeumPackage.LIBRARY__RECORDINGS:
				getRecordings().clear();
				return;
			case AthenaeumPackage.LIBRARY__WRITERS:
				getWriters().clear();
				return;
			case AthenaeumPackage.LIBRARY__READING_LISTS:
				getReadingLists().clear();
				return;
			case AthenaeumPackage.LIBRARY__EMPLOYEES:
				getEmployees().clear();
				return;
			case AthenaeumPackage.LIBRARY__BORROWERS:
				getBorrowers().clear();
				return;
			case AthenaeumPackage.LIBRARY__BRANCHES:
				getBranches().clear();
				return;
		}
		super.eUnset(featureID);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public boolean eIsSet(int featureID) {
		switch (featureID) {
			case AthenaeumPackage.LIBRARY__NAME:
				return NAME_EDEFAULT == null ? name != null : !NAME_EDEFAULT.equals(name);
			case AthenaeumPackage.LIBRARY__BOOKS:
				return books != null && !books.isEmpty();
			case AthenaeumPackage.LIBRARY__RECORDINGS:
				return recordings != null && !recordings.isEmpty();
			case AthenaeumPackage.LIBRARY__WRITERS:
				return writers != null && !writers.isEmpty();
			case AthenaeumPackage.LIBRARY__READING_LISTS:
				return readingLists != null && !readingLists.isEmpty();
			case AthenaeumPackage.LIBRARY__EMPLOYEES:
				return employees != null && !employees.isEmpty();
			case AthenaeumPackage.LIBRARY__BORROWERS:
				return borrowers != null && !borrowers.isEmpty();
			case AthenaeumPackage.LIBRARY__BRANCHES:
				return branches != null && !branches.isEmpty();
		}
		return super.eIsSet(featureID);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public String toString() {
		if (eIsProxy()) return super.toString();

		StringBuilder result = new StringBuilder(super.toString());
		result.append(" (name: ");
		result.append(name);
		result.append(')');
		return result.toString();
	}

} //LibraryImpl

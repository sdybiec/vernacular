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

import com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Book;
import com.humanfactor.emf.vernacular.examples.athenaeum.catalog.CatalogPackage;
import com.humanfactor.emf.vernacular.examples.athenaeum.catalog.ReadingList;
import com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Recording;

import com.humanfactor.emf.vernacular.examples.athenaeum.people.Employee;

import java.util.Collection;

import org.eclipse.emf.common.notify.Notification;
import org.eclipse.emf.common.notify.NotificationChain;

import org.eclipse.emf.common.util.EList;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.InternalEObject;

import org.eclipse.emf.ecore.impl.ENotificationImpl;
import org.eclipse.emf.ecore.impl.MinimalEObjectImpl;

import org.eclipse.emf.ecore.util.BasicFeatureMap;
import org.eclipse.emf.ecore.util.FeatureMap;
import org.eclipse.emf.ecore.util.InternalEList;

/**
 * <!-- begin-user-doc -->
 * An implementation of the model object '<em><b>Reading List</b></em>'.
 * <!-- end-user-doc -->
 * <p>
 * The following features are implemented:
 * </p>
 * <ul>
 *   <li>{@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.impl.ReadingListImpl#getTitle <em>Title</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.impl.ReadingListImpl#getCompiler <em>Compiler</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.impl.ReadingListImpl#getItems <em>Items</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.impl.ReadingListImpl#getBooks <em>Books</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.impl.ReadingListImpl#getRecordings <em>Recordings</em>}</li>
 * </ul>
 *
 * @generated
 */
public class ReadingListImpl extends MinimalEObjectImpl.Container implements ReadingList {
	/**
	 * The default value of the '{@link #getTitle() <em>Title</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getTitle()
	 * @generated
	 * @ordered
	 */
	protected static final String TITLE_EDEFAULT = null;

	/**
	 * The cached value of the '{@link #getTitle() <em>Title</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getTitle()
	 * @generated
	 * @ordered
	 */
	protected String title = TITLE_EDEFAULT;

	/**
	 * The cached value of the '{@link #getCompiler() <em>Compiler</em>}' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getCompiler()
	 * @generated
	 * @ordered
	 */
	protected Employee compiler;

	/**
	 * The cached value of the '{@link #getItems() <em>Items</em>}' attribute list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getItems()
	 * @generated
	 * @ordered
	 */
	protected FeatureMap items;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	protected ReadingListImpl() {
		super();
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	protected EClass eStaticClass() {
		return CatalogPackage.Literals.READING_LIST;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public String getTitle() {
		return title;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setTitle(String newTitle) {
		String oldTitle = title;
		title = newTitle;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, CatalogPackage.READING_LIST__TITLE, oldTitle, title));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public Employee getCompiler() {
		if (compiler != null && compiler.eIsProxy()) {
			InternalEObject oldCompiler = (InternalEObject)compiler;
			compiler = (Employee)eResolveProxy(oldCompiler);
			if (compiler != oldCompiler) {
				if (eNotificationRequired())
					eNotify(new ENotificationImpl(this, Notification.RESOLVE, CatalogPackage.READING_LIST__COMPILER, oldCompiler, compiler));
			}
		}
		return compiler;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	public Employee basicGetCompiler() {
		return compiler;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setCompiler(Employee newCompiler) {
		Employee oldCompiler = compiler;
		compiler = newCompiler;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, CatalogPackage.READING_LIST__COMPILER, oldCompiler, compiler));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public FeatureMap getItems() {
		if (items == null) {
			items = new BasicFeatureMap(this, CatalogPackage.READING_LIST__ITEMS);
		}
		return items;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EList<Book> getBooks() {
		return getItems().list(CatalogPackage.Literals.READING_LIST__BOOKS);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EList<Recording> getRecordings() {
		return getItems().list(CatalogPackage.Literals.READING_LIST__RECORDINGS);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public NotificationChain eInverseRemove(InternalEObject otherEnd, int featureID, NotificationChain msgs) {
		switch (featureID) {
			case CatalogPackage.READING_LIST__ITEMS:
				return ((InternalEList<?>)getItems()).basicRemove(otherEnd, msgs);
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
			case CatalogPackage.READING_LIST__TITLE:
				return getTitle();
			case CatalogPackage.READING_LIST__COMPILER:
				if (resolve) return getCompiler();
				return basicGetCompiler();
			case CatalogPackage.READING_LIST__ITEMS:
				if (coreType) return getItems();
				return ((FeatureMap.Internal)getItems()).getWrapper();
			case CatalogPackage.READING_LIST__BOOKS:
				return getBooks();
			case CatalogPackage.READING_LIST__RECORDINGS:
				return getRecordings();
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
			case CatalogPackage.READING_LIST__TITLE:
				setTitle((String)newValue);
				return;
			case CatalogPackage.READING_LIST__COMPILER:
				setCompiler((Employee)newValue);
				return;
			case CatalogPackage.READING_LIST__ITEMS:
				((FeatureMap.Internal)getItems()).set(newValue);
				return;
			case CatalogPackage.READING_LIST__BOOKS:
				getBooks().clear();
				getBooks().addAll((Collection<? extends Book>)newValue);
				return;
			case CatalogPackage.READING_LIST__RECORDINGS:
				getRecordings().clear();
				getRecordings().addAll((Collection<? extends Recording>)newValue);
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
			case CatalogPackage.READING_LIST__TITLE:
				setTitle(TITLE_EDEFAULT);
				return;
			case CatalogPackage.READING_LIST__COMPILER:
				setCompiler((Employee)null);
				return;
			case CatalogPackage.READING_LIST__ITEMS:
				getItems().clear();
				return;
			case CatalogPackage.READING_LIST__BOOKS:
				getBooks().clear();
				return;
			case CatalogPackage.READING_LIST__RECORDINGS:
				getRecordings().clear();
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
			case CatalogPackage.READING_LIST__TITLE:
				return TITLE_EDEFAULT == null ? title != null : !TITLE_EDEFAULT.equals(title);
			case CatalogPackage.READING_LIST__COMPILER:
				return compiler != null;
			case CatalogPackage.READING_LIST__ITEMS:
				return items != null && !items.isEmpty();
			case CatalogPackage.READING_LIST__BOOKS:
				return !getBooks().isEmpty();
			case CatalogPackage.READING_LIST__RECORDINGS:
				return !getRecordings().isEmpty();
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
		result.append(" (title: ");
		result.append(title);
		result.append(", items: ");
		result.append(items);
		result.append(')');
		return result.toString();
	}

} //ReadingListImpl

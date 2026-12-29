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

import com.humanfactor.emf.vernacular.examples.athenaeum.catalog.CatalogPackage;
import com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Category;
import com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Work;
import com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Writer;

import org.eclipse.emf.common.notify.Notification;
import org.eclipse.emf.common.notify.NotificationChain;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.InternalEObject;

import org.eclipse.emf.ecore.impl.ENotificationImpl;
import org.eclipse.emf.ecore.impl.MinimalEObjectImpl;

/**
 * <!-- begin-user-doc -->
 * An implementation of the model object '<em><b>Work</b></em>'.
 * <!-- end-user-doc -->
 * <p>
 * The following features are implemented:
 * </p>
 * <ul>
 *   <li>{@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.impl.WorkImpl#getTitle <em>Title</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.impl.WorkImpl#getYear <em>Year</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.impl.WorkImpl#getCategory <em>Category</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.impl.WorkImpl#isReferenceOnly <em>Reference Only</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.impl.WorkImpl#getWriter <em>Writer</em>}</li>
 * </ul>
 *
 * @generated
 */
public abstract class WorkImpl extends MinimalEObjectImpl.Container implements Work {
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
	 * The default value of the '{@link #getYear() <em>Year</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getYear()
	 * @generated
	 * @ordered
	 */
	protected static final int YEAR_EDEFAULT = 0;

	/**
	 * The cached value of the '{@link #getYear() <em>Year</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getYear()
	 * @generated
	 * @ordered
	 */
	protected int year = YEAR_EDEFAULT;

	/**
	 * This is true if the Year attribute has been set.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	protected boolean yearESet;

	/**
	 * The default value of the '{@link #getCategory() <em>Category</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getCategory()
	 * @generated
	 * @ordered
	 */
	protected static final Category CATEGORY_EDEFAULT = Category.FICTION;

	/**
	 * The cached value of the '{@link #getCategory() <em>Category</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getCategory()
	 * @generated
	 * @ordered
	 */
	protected Category category = CATEGORY_EDEFAULT;

	/**
	 * The default value of the '{@link #isReferenceOnly() <em>Reference Only</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #isReferenceOnly()
	 * @generated
	 * @ordered
	 */
	protected static final boolean REFERENCE_ONLY_EDEFAULT = false;

	/**
	 * The cached value of the '{@link #isReferenceOnly() <em>Reference Only</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #isReferenceOnly()
	 * @generated
	 * @ordered
	 */
	protected boolean referenceOnly = REFERENCE_ONLY_EDEFAULT;

	/**
	 * The cached value of the '{@link #getWriter() <em>Writer</em>}' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getWriter()
	 * @generated
	 * @ordered
	 */
	protected Writer writer;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	protected WorkImpl() {
		super();
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	protected EClass eStaticClass() {
		return CatalogPackage.Literals.WORK;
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
			eNotify(new ENotificationImpl(this, Notification.SET, CatalogPackage.WORK__TITLE, oldTitle, title));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public int getYear() {
		return year;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setYear(int newYear) {
		int oldYear = year;
		year = newYear;
		boolean oldYearESet = yearESet;
		yearESet = true;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, CatalogPackage.WORK__YEAR, oldYear, year, !oldYearESet));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void unsetYear() {
		int oldYear = year;
		boolean oldYearESet = yearESet;
		year = YEAR_EDEFAULT;
		yearESet = false;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.UNSET, CatalogPackage.WORK__YEAR, oldYear, YEAR_EDEFAULT, oldYearESet));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public boolean isSetYear() {
		return yearESet;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public Category getCategory() {
		return category;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setCategory(Category newCategory) {
		Category oldCategory = category;
		category = newCategory == null ? CATEGORY_EDEFAULT : newCategory;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, CatalogPackage.WORK__CATEGORY, oldCategory, category));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public boolean isReferenceOnly() {
		return referenceOnly;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setReferenceOnly(boolean newReferenceOnly) {
		boolean oldReferenceOnly = referenceOnly;
		referenceOnly = newReferenceOnly;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, CatalogPackage.WORK__REFERENCE_ONLY, oldReferenceOnly, referenceOnly));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public Writer getWriter() {
		if (writer != null && writer.eIsProxy()) {
			InternalEObject oldWriter = (InternalEObject)writer;
			writer = (Writer)eResolveProxy(oldWriter);
			if (writer != oldWriter) {
				if (eNotificationRequired())
					eNotify(new ENotificationImpl(this, Notification.RESOLVE, CatalogPackage.WORK__WRITER, oldWriter, writer));
			}
		}
		return writer;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	public Writer basicGetWriter() {
		return writer;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	public NotificationChain basicSetWriter(Writer newWriter, NotificationChain msgs) {
		Writer oldWriter = writer;
		writer = newWriter;
		if (eNotificationRequired()) {
			ENotificationImpl notification = new ENotificationImpl(this, Notification.SET, CatalogPackage.WORK__WRITER, oldWriter, newWriter);
			if (msgs == null) msgs = notification; else msgs.add(notification);
		}
		return msgs;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setWriter(Writer newWriter) {
		if (newWriter != writer) {
			NotificationChain msgs = null;
			if (writer != null)
				msgs = ((InternalEObject)writer).eInverseRemove(this, CatalogPackage.WRITER__WORKS, Writer.class, msgs);
			if (newWriter != null)
				msgs = ((InternalEObject)newWriter).eInverseAdd(this, CatalogPackage.WRITER__WORKS, Writer.class, msgs);
			msgs = basicSetWriter(newWriter, msgs);
			if (msgs != null) msgs.dispatch();
		}
		else if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, CatalogPackage.WORK__WRITER, newWriter, newWriter));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public NotificationChain eInverseAdd(InternalEObject otherEnd, int featureID, NotificationChain msgs) {
		switch (featureID) {
			case CatalogPackage.WORK__WRITER:
				if (writer != null)
					msgs = ((InternalEObject)writer).eInverseRemove(this, CatalogPackage.WRITER__WORKS, Writer.class, msgs);
				return basicSetWriter((Writer)otherEnd, msgs);
		}
		return super.eInverseAdd(otherEnd, featureID, msgs);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public NotificationChain eInverseRemove(InternalEObject otherEnd, int featureID, NotificationChain msgs) {
		switch (featureID) {
			case CatalogPackage.WORK__WRITER:
				return basicSetWriter(null, msgs);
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
			case CatalogPackage.WORK__TITLE:
				return getTitle();
			case CatalogPackage.WORK__YEAR:
				return getYear();
			case CatalogPackage.WORK__CATEGORY:
				return getCategory();
			case CatalogPackage.WORK__REFERENCE_ONLY:
				return isReferenceOnly();
			case CatalogPackage.WORK__WRITER:
				if (resolve) return getWriter();
				return basicGetWriter();
		}
		return super.eGet(featureID, resolve, coreType);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void eSet(int featureID, Object newValue) {
		switch (featureID) {
			case CatalogPackage.WORK__TITLE:
				setTitle((String)newValue);
				return;
			case CatalogPackage.WORK__YEAR:
				setYear((Integer)newValue);
				return;
			case CatalogPackage.WORK__CATEGORY:
				setCategory((Category)newValue);
				return;
			case CatalogPackage.WORK__REFERENCE_ONLY:
				setReferenceOnly((Boolean)newValue);
				return;
			case CatalogPackage.WORK__WRITER:
				setWriter((Writer)newValue);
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
			case CatalogPackage.WORK__TITLE:
				setTitle(TITLE_EDEFAULT);
				return;
			case CatalogPackage.WORK__YEAR:
				unsetYear();
				return;
			case CatalogPackage.WORK__CATEGORY:
				setCategory(CATEGORY_EDEFAULT);
				return;
			case CatalogPackage.WORK__REFERENCE_ONLY:
				setReferenceOnly(REFERENCE_ONLY_EDEFAULT);
				return;
			case CatalogPackage.WORK__WRITER:
				setWriter((Writer)null);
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
			case CatalogPackage.WORK__TITLE:
				return TITLE_EDEFAULT == null ? title != null : !TITLE_EDEFAULT.equals(title);
			case CatalogPackage.WORK__YEAR:
				return isSetYear();
			case CatalogPackage.WORK__CATEGORY:
				return category != CATEGORY_EDEFAULT;
			case CatalogPackage.WORK__REFERENCE_ONLY:
				return referenceOnly != REFERENCE_ONLY_EDEFAULT;
			case CatalogPackage.WORK__WRITER:
				return writer != null;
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
		result.append(", year: ");
		if (yearESet) result.append(year); else result.append("<unset>");
		result.append(", category: ");
		result.append(category);
		result.append(", referenceOnly: ");
		result.append(referenceOnly);
		result.append(')');
		return result.toString();
	}

} //WorkImpl

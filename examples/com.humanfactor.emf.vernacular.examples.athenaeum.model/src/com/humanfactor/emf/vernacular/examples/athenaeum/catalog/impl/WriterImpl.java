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
import com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Work;
import com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Writer;

import com.humanfactor.emf.vernacular.examples.athenaeum.people.impl.PersonImpl;

import org.eclipse.emf.common.notify.Notification;
import org.eclipse.emf.common.notify.NotificationChain;

import org.eclipse.emf.common.util.EList;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.InternalEObject;

import org.eclipse.emf.ecore.impl.ENotificationImpl;

import org.eclipse.emf.ecore.util.EObjectWithInverseResolvingEList;
import org.eclipse.emf.ecore.util.InternalEList;

/**
 * <!-- begin-user-doc -->
 * An implementation of the model object '<em><b>Writer</b></em>'.
 * <!-- end-user-doc -->
 * <p>
 * The following features are implemented:
 * </p>
 * <ul>
 *   <li>{@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.impl.WriterImpl#getBorn <em>Born</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.impl.WriterImpl#getDied <em>Died</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.impl.WriterImpl#getWorks <em>Works</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.impl.WriterImpl#getWorkCount <em>Work Count</em>}</li>
 * </ul>
 *
 * @generated
 */
public class WriterImpl extends PersonImpl implements Writer {
	/**
	 * The default value of the '{@link #getBorn() <em>Born</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getBorn()
	 * @generated
	 * @ordered
	 */
	protected static final int BORN_EDEFAULT = 0;

	/**
	 * The cached value of the '{@link #getBorn() <em>Born</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getBorn()
	 * @generated
	 * @ordered
	 */
	protected int born = BORN_EDEFAULT;

	/**
	 * This is true if the Born attribute has been set.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	protected boolean bornESet;

	/**
	 * The default value of the '{@link #getDied() <em>Died</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getDied()
	 * @generated
	 * @ordered
	 */
	protected static final int DIED_EDEFAULT = 0;

	/**
	 * The cached value of the '{@link #getDied() <em>Died</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getDied()
	 * @generated
	 * @ordered
	 */
	protected int died = DIED_EDEFAULT;

	/**
	 * This is true if the Died attribute has been set.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	protected boolean diedESet;

	/**
	 * The cached value of the '{@link #getWorks() <em>Works</em>}' reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getWorks()
	 * @generated
	 * @ordered
	 */
	protected EList<Work> works;

	/**
	 * The default value of the '{@link #getWorkCount() <em>Work Count</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getWorkCount()
	 * @generated
	 * @ordered
	 */
	protected static final int WORK_COUNT_EDEFAULT = 0;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	protected WriterImpl() {
		super();
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	protected EClass eStaticClass() {
		return CatalogPackage.Literals.WRITER;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public int getBorn() {
		return born;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setBorn(int newBorn) {
		int oldBorn = born;
		born = newBorn;
		boolean oldBornESet = bornESet;
		bornESet = true;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, CatalogPackage.WRITER__BORN, oldBorn, born, !oldBornESet));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void unsetBorn() {
		int oldBorn = born;
		boolean oldBornESet = bornESet;
		born = BORN_EDEFAULT;
		bornESet = false;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.UNSET, CatalogPackage.WRITER__BORN, oldBorn, BORN_EDEFAULT, oldBornESet));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public boolean isSetBorn() {
		return bornESet;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public int getDied() {
		return died;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setDied(int newDied) {
		int oldDied = died;
		died = newDied;
		boolean oldDiedESet = diedESet;
		diedESet = true;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, CatalogPackage.WRITER__DIED, oldDied, died, !oldDiedESet));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void unsetDied() {
		int oldDied = died;
		boolean oldDiedESet = diedESet;
		died = DIED_EDEFAULT;
		diedESet = false;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.UNSET, CatalogPackage.WRITER__DIED, oldDied, DIED_EDEFAULT, oldDiedESet));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public boolean isSetDied() {
		return diedESet;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EList<Work> getWorks() {
		if (works == null) {
			works = new EObjectWithInverseResolvingEList<Work>(Work.class, this, CatalogPackage.WRITER__WORKS, CatalogPackage.WORK__WRITER);
		}
		return works;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated NOT
	 */
	@Override
	public int getWorkCount() {
		return getWorks().size();
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@SuppressWarnings("unchecked")
	@Override
	public NotificationChain eInverseAdd(InternalEObject otherEnd, int featureID, NotificationChain msgs) {
		switch (featureID) {
			case CatalogPackage.WRITER__WORKS:
				return ((InternalEList<InternalEObject>)(InternalEList<?>)getWorks()).basicAdd(otherEnd, msgs);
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
			case CatalogPackage.WRITER__WORKS:
				return ((InternalEList<?>)getWorks()).basicRemove(otherEnd, msgs);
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
			case CatalogPackage.WRITER__BORN:
				return getBorn();
			case CatalogPackage.WRITER__DIED:
				return getDied();
			case CatalogPackage.WRITER__WORKS:
				return getWorks();
			case CatalogPackage.WRITER__WORK_COUNT:
				return getWorkCount();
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
			case CatalogPackage.WRITER__BORN:
				setBorn((Integer)newValue);
				return;
			case CatalogPackage.WRITER__DIED:
				setDied((Integer)newValue);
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
			case CatalogPackage.WRITER__BORN:
				unsetBorn();
				return;
			case CatalogPackage.WRITER__DIED:
				unsetDied();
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
			case CatalogPackage.WRITER__BORN:
				return isSetBorn();
			case CatalogPackage.WRITER__DIED:
				return isSetDied();
			case CatalogPackage.WRITER__WORKS:
				return works != null && !works.isEmpty();
			case CatalogPackage.WRITER__WORK_COUNT:
				return getWorkCount() != WORK_COUNT_EDEFAULT;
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
		result.append(" (born: ");
		if (bornESet) result.append(born); else result.append("<unset>");
		result.append(", died: ");
		if (diedESet) result.append(died); else result.append("<unset>");
		result.append(')');
		return result.toString();
	}

} //WriterImpl

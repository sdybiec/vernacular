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

import com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Work;

import com.humanfactor.emf.vernacular.examples.athenaeum.circulation.CirculationPackage;
import com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Condition;
import com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Copy;
import com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Loan;

import org.eclipse.emf.common.notify.Notification;
import org.eclipse.emf.common.notify.NotificationChain;

import org.eclipse.emf.common.util.EList;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.InternalEObject;

import org.eclipse.emf.ecore.impl.ENotificationImpl;
import org.eclipse.emf.ecore.impl.MinimalEObjectImpl;

import org.eclipse.emf.ecore.util.EObjectWithInverseResolvingEList;
import org.eclipse.emf.ecore.util.InternalEList;

/**
 * <!-- begin-user-doc -->
 * An implementation of the model object '<em><b>Copy</b></em>'.
 * <!-- end-user-doc -->
 * <p>
 * The following features are implemented:
 * </p>
 * <ul>
 *   <li>{@link com.humanfactor.emf.vernacular.examples.athenaeum.circulation.impl.CopyImpl#getBarcode <em>Barcode</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.examples.athenaeum.circulation.impl.CopyImpl#getWork <em>Work</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.examples.athenaeum.circulation.impl.CopyImpl#getCondition <em>Condition</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.examples.athenaeum.circulation.impl.CopyImpl#getLoans <em>Loans</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.examples.athenaeum.circulation.impl.CopyImpl#isOnLoan <em>On Loan</em>}</li>
 * </ul>
 *
 * @generated
 */
public class CopyImpl extends MinimalEObjectImpl.Container implements Copy {
	/**
	 * The default value of the '{@link #getBarcode() <em>Barcode</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getBarcode()
	 * @generated
	 * @ordered
	 */
	protected static final String BARCODE_EDEFAULT = null;

	/**
	 * The cached value of the '{@link #getBarcode() <em>Barcode</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getBarcode()
	 * @generated
	 * @ordered
	 */
	protected String barcode = BARCODE_EDEFAULT;

	/**
	 * The cached value of the '{@link #getWork() <em>Work</em>}' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getWork()
	 * @generated
	 * @ordered
	 */
	protected Work work;

	/**
	 * The default value of the '{@link #getCondition() <em>Condition</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getCondition()
	 * @generated
	 * @ordered
	 */
	protected static final Condition CONDITION_EDEFAULT = Condition.GOOD;

	/**
	 * The cached value of the '{@link #getCondition() <em>Condition</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getCondition()
	 * @generated
	 * @ordered
	 */
	protected Condition condition = CONDITION_EDEFAULT;

	/**
	 * The cached value of the '{@link #getLoans() <em>Loans</em>}' reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getLoans()
	 * @generated
	 * @ordered
	 */
	protected EList<Loan> loans;

	/**
	 * The default value of the '{@link #isOnLoan() <em>On Loan</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #isOnLoan()
	 * @generated
	 * @ordered
	 */
	protected static final boolean ON_LOAN_EDEFAULT = false;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	protected CopyImpl() {
		super();
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	protected EClass eStaticClass() {
		return CirculationPackage.Literals.COPY;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public String getBarcode() {
		return barcode;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setBarcode(String newBarcode) {
		String oldBarcode = barcode;
		barcode = newBarcode;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, CirculationPackage.COPY__BARCODE, oldBarcode, barcode));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public Work getWork() {
		if (work != null && work.eIsProxy()) {
			InternalEObject oldWork = (InternalEObject)work;
			work = (Work)eResolveProxy(oldWork);
			if (work != oldWork) {
				if (eNotificationRequired())
					eNotify(new ENotificationImpl(this, Notification.RESOLVE, CirculationPackage.COPY__WORK, oldWork, work));
			}
		}
		return work;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	public Work basicGetWork() {
		return work;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setWork(Work newWork) {
		Work oldWork = work;
		work = newWork;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, CirculationPackage.COPY__WORK, oldWork, work));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public Condition getCondition() {
		return condition;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setCondition(Condition newCondition) {
		Condition oldCondition = condition;
		condition = newCondition == null ? CONDITION_EDEFAULT : newCondition;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, CirculationPackage.COPY__CONDITION, oldCondition, condition));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EList<Loan> getLoans() {
		if (loans == null) {
			loans = new EObjectWithInverseResolvingEList<Loan>(Loan.class, this, CirculationPackage.COPY__LOANS, CirculationPackage.LOAN__COPY);
		}
		return loans;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated NOT
	 */
	@Override
	public boolean isOnLoan() {
		return getLoans().stream().anyMatch(loan -> loan.getReturned() == null);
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
			case CirculationPackage.COPY__LOANS:
				return ((InternalEList<InternalEObject>)(InternalEList<?>)getLoans()).basicAdd(otherEnd, msgs);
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
			case CirculationPackage.COPY__LOANS:
				return ((InternalEList<?>)getLoans()).basicRemove(otherEnd, msgs);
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
			case CirculationPackage.COPY__BARCODE:
				return getBarcode();
			case CirculationPackage.COPY__WORK:
				if (resolve) return getWork();
				return basicGetWork();
			case CirculationPackage.COPY__CONDITION:
				return getCondition();
			case CirculationPackage.COPY__LOANS:
				return getLoans();
			case CirculationPackage.COPY__ON_LOAN:
				return isOnLoan();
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
			case CirculationPackage.COPY__BARCODE:
				setBarcode((String)newValue);
				return;
			case CirculationPackage.COPY__WORK:
				setWork((Work)newValue);
				return;
			case CirculationPackage.COPY__CONDITION:
				setCondition((Condition)newValue);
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
			case CirculationPackage.COPY__BARCODE:
				setBarcode(BARCODE_EDEFAULT);
				return;
			case CirculationPackage.COPY__WORK:
				setWork((Work)null);
				return;
			case CirculationPackage.COPY__CONDITION:
				setCondition(CONDITION_EDEFAULT);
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
			case CirculationPackage.COPY__BARCODE:
				return BARCODE_EDEFAULT == null ? barcode != null : !BARCODE_EDEFAULT.equals(barcode);
			case CirculationPackage.COPY__WORK:
				return work != null;
			case CirculationPackage.COPY__CONDITION:
				return condition != CONDITION_EDEFAULT;
			case CirculationPackage.COPY__LOANS:
				return loans != null && !loans.isEmpty();
			case CirculationPackage.COPY__ON_LOAN:
				return isOnLoan() != ON_LOAN_EDEFAULT;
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
		result.append(" (barcode: ");
		result.append(barcode);
		result.append(", condition: ");
		result.append(condition);
		result.append(')');
		return result.toString();
	}

} //CopyImpl

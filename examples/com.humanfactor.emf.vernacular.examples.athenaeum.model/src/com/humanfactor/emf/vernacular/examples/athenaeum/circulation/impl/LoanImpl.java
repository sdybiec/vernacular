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

import com.humanfactor.emf.vernacular.examples.athenaeum.circulation.CirculationPackage;
import com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Copy;
import com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Loan;

import com.humanfactor.emf.vernacular.examples.athenaeum.people.Borrower;

import java.time.LocalDate;

import org.eclipse.emf.common.notify.Notification;
import org.eclipse.emf.common.notify.NotificationChain;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.InternalEObject;

import org.eclipse.emf.ecore.impl.ENotificationImpl;
import org.eclipse.emf.ecore.impl.MinimalEObjectImpl;

/**
 * <!-- begin-user-doc -->
 * An implementation of the model object '<em><b>Loan</b></em>'.
 * <!-- end-user-doc -->
 * <p>
 * The following features are implemented:
 * </p>
 * <ul>
 *   <li>{@link com.humanfactor.emf.vernacular.examples.athenaeum.circulation.impl.LoanImpl#getCopy <em>Copy</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.examples.athenaeum.circulation.impl.LoanImpl#getBorrower <em>Borrower</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.examples.athenaeum.circulation.impl.LoanImpl#getBorrowed <em>Borrowed</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.examples.athenaeum.circulation.impl.LoanImpl#getDue <em>Due</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.examples.athenaeum.circulation.impl.LoanImpl#getReturned <em>Returned</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.examples.athenaeum.circulation.impl.LoanImpl#isOverdue <em>Overdue</em>}</li>
 * </ul>
 *
 * @generated
 */
public class LoanImpl extends MinimalEObjectImpl.Container implements Loan {
	/**
	 * The cached value of the '{@link #getCopy() <em>Copy</em>}' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getCopy()
	 * @generated
	 * @ordered
	 */
	protected Copy copy;

	/**
	 * The cached value of the '{@link #getBorrower() <em>Borrower</em>}' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getBorrower()
	 * @generated
	 * @ordered
	 */
	protected Borrower borrower;

	/**
	 * The default value of the '{@link #getBorrowed() <em>Borrowed</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getBorrowed()
	 * @generated
	 * @ordered
	 */
	protected static final LocalDate BORROWED_EDEFAULT = null;

	/**
	 * The cached value of the '{@link #getBorrowed() <em>Borrowed</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getBorrowed()
	 * @generated
	 * @ordered
	 */
	protected LocalDate borrowed = BORROWED_EDEFAULT;

	/**
	 * The default value of the '{@link #getDue() <em>Due</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getDue()
	 * @generated
	 * @ordered
	 */
	protected static final LocalDate DUE_EDEFAULT = null;

	/**
	 * The cached value of the '{@link #getDue() <em>Due</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getDue()
	 * @generated
	 * @ordered
	 */
	protected LocalDate due = DUE_EDEFAULT;

	/**
	 * The default value of the '{@link #getReturned() <em>Returned</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getReturned()
	 * @generated
	 * @ordered
	 */
	protected static final LocalDate RETURNED_EDEFAULT = null;

	/**
	 * The cached value of the '{@link #getReturned() <em>Returned</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getReturned()
	 * @generated
	 * @ordered
	 */
	protected LocalDate returned = RETURNED_EDEFAULT;

	/**
	 * The default value of the '{@link #isOverdue() <em>Overdue</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #isOverdue()
	 * @generated
	 * @ordered
	 */
	protected static final boolean OVERDUE_EDEFAULT = false;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	protected LoanImpl() {
		super();
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	protected EClass eStaticClass() {
		return CirculationPackage.Literals.LOAN;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public Copy getCopy() {
		if (copy != null && copy.eIsProxy()) {
			InternalEObject oldCopy = (InternalEObject)copy;
			copy = (Copy)eResolveProxy(oldCopy);
			if (copy != oldCopy) {
				if (eNotificationRequired())
					eNotify(new ENotificationImpl(this, Notification.RESOLVE, CirculationPackage.LOAN__COPY, oldCopy, copy));
			}
		}
		return copy;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	public Copy basicGetCopy() {
		return copy;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	public NotificationChain basicSetCopy(Copy newCopy, NotificationChain msgs) {
		Copy oldCopy = copy;
		copy = newCopy;
		if (eNotificationRequired()) {
			ENotificationImpl notification = new ENotificationImpl(this, Notification.SET, CirculationPackage.LOAN__COPY, oldCopy, newCopy);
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
	public void setCopy(Copy newCopy) {
		if (newCopy != copy) {
			NotificationChain msgs = null;
			if (copy != null)
				msgs = ((InternalEObject)copy).eInverseRemove(this, CirculationPackage.COPY__LOANS, Copy.class, msgs);
			if (newCopy != null)
				msgs = ((InternalEObject)newCopy).eInverseAdd(this, CirculationPackage.COPY__LOANS, Copy.class, msgs);
			msgs = basicSetCopy(newCopy, msgs);
			if (msgs != null) msgs.dispatch();
		}
		else if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, CirculationPackage.LOAN__COPY, newCopy, newCopy));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public Borrower getBorrower() {
		if (borrower != null && borrower.eIsProxy()) {
			InternalEObject oldBorrower = (InternalEObject)borrower;
			borrower = (Borrower)eResolveProxy(oldBorrower);
			if (borrower != oldBorrower) {
				if (eNotificationRequired())
					eNotify(new ENotificationImpl(this, Notification.RESOLVE, CirculationPackage.LOAN__BORROWER, oldBorrower, borrower));
			}
		}
		return borrower;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	public Borrower basicGetBorrower() {
		return borrower;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setBorrower(Borrower newBorrower) {
		Borrower oldBorrower = borrower;
		borrower = newBorrower;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, CirculationPackage.LOAN__BORROWER, oldBorrower, borrower));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public LocalDate getBorrowed() {
		return borrowed;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setBorrowed(LocalDate newBorrowed) {
		LocalDate oldBorrowed = borrowed;
		borrowed = newBorrowed;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, CirculationPackage.LOAN__BORROWED, oldBorrowed, borrowed));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public LocalDate getDue() {
		return due;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setDue(LocalDate newDue) {
		LocalDate oldDue = due;
		due = newDue;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, CirculationPackage.LOAN__DUE, oldDue, due));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public LocalDate getReturned() {
		return returned;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setReturned(LocalDate newReturned) {
		LocalDate oldReturned = returned;
		returned = newReturned;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, CirculationPackage.LOAN__RETURNED, oldReturned, returned));
	}

	/**
	 * <!-- begin-user-doc -->
	 * Today decides, so the value changes overnight without a notification.
	 * <!-- end-user-doc -->
	 * @generated NOT
	 */
	@Override
	public boolean isOverdue() {
		return getReturned() == null && getDue() != null && getDue().isBefore(LocalDate.now());
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public NotificationChain eInverseAdd(InternalEObject otherEnd, int featureID, NotificationChain msgs) {
		switch (featureID) {
			case CirculationPackage.LOAN__COPY:
				if (copy != null)
					msgs = ((InternalEObject)copy).eInverseRemove(this, CirculationPackage.COPY__LOANS, Copy.class, msgs);
				return basicSetCopy((Copy)otherEnd, msgs);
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
			case CirculationPackage.LOAN__COPY:
				return basicSetCopy(null, msgs);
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
			case CirculationPackage.LOAN__COPY:
				if (resolve) return getCopy();
				return basicGetCopy();
			case CirculationPackage.LOAN__BORROWER:
				if (resolve) return getBorrower();
				return basicGetBorrower();
			case CirculationPackage.LOAN__BORROWED:
				return getBorrowed();
			case CirculationPackage.LOAN__DUE:
				return getDue();
			case CirculationPackage.LOAN__RETURNED:
				return getReturned();
			case CirculationPackage.LOAN__OVERDUE:
				return isOverdue();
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
			case CirculationPackage.LOAN__COPY:
				setCopy((Copy)newValue);
				return;
			case CirculationPackage.LOAN__BORROWER:
				setBorrower((Borrower)newValue);
				return;
			case CirculationPackage.LOAN__BORROWED:
				setBorrowed((LocalDate)newValue);
				return;
			case CirculationPackage.LOAN__DUE:
				setDue((LocalDate)newValue);
				return;
			case CirculationPackage.LOAN__RETURNED:
				setReturned((LocalDate)newValue);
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
			case CirculationPackage.LOAN__COPY:
				setCopy((Copy)null);
				return;
			case CirculationPackage.LOAN__BORROWER:
				setBorrower((Borrower)null);
				return;
			case CirculationPackage.LOAN__BORROWED:
				setBorrowed(BORROWED_EDEFAULT);
				return;
			case CirculationPackage.LOAN__DUE:
				setDue(DUE_EDEFAULT);
				return;
			case CirculationPackage.LOAN__RETURNED:
				setReturned(RETURNED_EDEFAULT);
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
			case CirculationPackage.LOAN__COPY:
				return copy != null;
			case CirculationPackage.LOAN__BORROWER:
				return borrower != null;
			case CirculationPackage.LOAN__BORROWED:
				return BORROWED_EDEFAULT == null ? borrowed != null : !BORROWED_EDEFAULT.equals(borrowed);
			case CirculationPackage.LOAN__DUE:
				return DUE_EDEFAULT == null ? due != null : !DUE_EDEFAULT.equals(due);
			case CirculationPackage.LOAN__RETURNED:
				return RETURNED_EDEFAULT == null ? returned != null : !RETURNED_EDEFAULT.equals(returned);
			case CirculationPackage.LOAN__OVERDUE:
				return isOverdue() != OVERDUE_EDEFAULT;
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
		result.append(" (borrowed: ");
		result.append(borrowed);
		result.append(", due: ");
		result.append(due);
		result.append(", returned: ");
		result.append(returned);
		result.append(')');
		return result.toString();
	}

} //LoanImpl

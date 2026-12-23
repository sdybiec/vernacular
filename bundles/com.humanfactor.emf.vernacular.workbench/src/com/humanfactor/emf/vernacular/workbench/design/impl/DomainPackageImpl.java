/**
 * Copyright (c) 2026 Vernacular contributors.
 * 
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0.
 * 
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.workbench.design.impl;

import com.humanfactor.emf.vernacular.model.PreferenceSettings;
import com.humanfactor.emf.vernacular.model.VernacularModel;

import com.humanfactor.emf.vernacular.workbench.design.DesignPackage;
import com.humanfactor.emf.vernacular.workbench.design.DomainPackage;
import com.humanfactor.emf.vernacular.workbench.design.DomainType;

import java.util.Collection;

import org.eclipse.emf.common.notify.Notification;
import org.eclipse.emf.common.notify.NotificationChain;

import org.eclipse.emf.common.util.EList;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.InternalEObject;

import org.eclipse.emf.ecore.impl.ENotificationImpl;
import org.eclipse.emf.ecore.impl.MinimalEObjectImpl;

import org.eclipse.emf.ecore.util.EObjectContainmentEList;
import org.eclipse.emf.ecore.util.InternalEList;

/**
 * <!-- begin-user-doc -->
 * An implementation of the model object '<em><b>Domain Package</b></em>'.
 * <!-- end-user-doc -->
 * <p>
 * The following features are implemented:
 * </p>
 * <ul>
 *   <li>{@link com.humanfactor.emf.vernacular.workbench.design.impl.DomainPackageImpl#getName <em>Name</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.workbench.design.impl.DomainPackageImpl#getDescribed <em>Described</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.workbench.design.impl.DomainPackageImpl#getFile <em>File</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.workbench.design.impl.DomainPackageImpl#getFileName <em>File Name</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.workbench.design.impl.DomainPackageImpl#getTypes <em>Types</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.workbench.design.impl.DomainPackageImpl#getPreferences <em>Preferences</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.workbench.design.impl.DomainPackageImpl#getUnresolved <em>Unresolved</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.workbench.design.impl.DomainPackageImpl#getIndex <em>Index</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.workbench.design.impl.DomainPackageImpl#getInheritable <em>Inheritable</em>}</li>
 * </ul>
 *
 * @generated
 */
public class DomainPackageImpl extends MinimalEObjectImpl.Container implements DomainPackage {
	/**
	 * The cached setting delegate for the '{@link #getName() <em>Name</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getName()
	 * @generated
	 * @ordered
	 */
	protected EStructuralFeature.Internal.SettingDelegate NAME__ESETTING_DELEGATE = ((EStructuralFeature.Internal)DesignPackage.Literals.DOMAIN_PACKAGE__NAME).getSettingDelegate();

	/**
	 * The cached value of the '{@link #getDescribed() <em>Described</em>}' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getDescribed()
	 * @generated
	 * @ordered
	 */
	protected EPackage described;

	/**
	 * The cached value of the '{@link #getFile() <em>File</em>}' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getFile()
	 * @generated
	 * @ordered
	 */
	protected VernacularModel file;

	/**
	 * The cached setting delegate for the '{@link #getFileName() <em>File Name</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getFileName()
	 * @generated
	 * @ordered
	 */
	protected EStructuralFeature.Internal.SettingDelegate FILE_NAME__ESETTING_DELEGATE = ((EStructuralFeature.Internal)DesignPackage.Literals.DOMAIN_PACKAGE__FILE_NAME).getSettingDelegate();

	/**
	 * The cached value of the '{@link #getTypes() <em>Types</em>}' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getTypes()
	 * @generated
	 * @ordered
	 */
	protected EList<DomainType> types;

	/**
	 * The cached setting delegate for the '{@link #getPreferences() <em>Preferences</em>}' reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getPreferences()
	 * @generated
	 * @ordered
	 */
	protected EStructuralFeature.Internal.SettingDelegate PREFERENCES__ESETTING_DELEGATE = ((EStructuralFeature.Internal)DesignPackage.Literals.DOMAIN_PACKAGE__PREFERENCES).getSettingDelegate();

	/**
	 * The cached setting delegate for the '{@link #getUnresolved() <em>Unresolved</em>}' reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getUnresolved()
	 * @generated
	 * @ordered
	 */
	protected EStructuralFeature.Internal.SettingDelegate UNRESOLVED__ESETTING_DELEGATE = ((EStructuralFeature.Internal)DesignPackage.Literals.DOMAIN_PACKAGE__UNRESOLVED).getSettingDelegate();

	/**
	 * The cached setting delegate for the '{@link #getIndex() <em>Index</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getIndex()
	 * @generated
	 * @ordered
	 */
	protected EStructuralFeature.Internal.SettingDelegate INDEX__ESETTING_DELEGATE = ((EStructuralFeature.Internal)DesignPackage.Literals.DOMAIN_PACKAGE__INDEX).getSettingDelegate();

	/**
	 * The cached setting delegate for the '{@link #getInheritable() <em>Inheritable</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getInheritable()
	 * @generated
	 * @ordered
	 */
	protected EStructuralFeature.Internal.SettingDelegate INHERITABLE__ESETTING_DELEGATE = ((EStructuralFeature.Internal)DesignPackage.Literals.DOMAIN_PACKAGE__INHERITABLE).getSettingDelegate();

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	protected DomainPackageImpl() {
		super();
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	protected EClass eStaticClass() {
		return DesignPackage.Literals.DOMAIN_PACKAGE;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public String getName() {
		return (String)NAME__ESETTING_DELEGATE.dynamicGet(this, null, 0, true, false);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setName(String newName) {
		NAME__ESETTING_DELEGATE.dynamicSet(this, null, 0, newName);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EPackage getDescribed() {
		return described;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setDescribed(EPackage newDescribed) {
		EPackage oldDescribed = described;
		described = newDescribed;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, DesignPackage.DOMAIN_PACKAGE__DESCRIBED, oldDescribed, described));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public VernacularModel getFile() {
		return file;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setFile(VernacularModel newFile) {
		VernacularModel oldFile = file;
		file = newFile;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, DesignPackage.DOMAIN_PACKAGE__FILE, oldFile, file));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public String getFileName() {
		return (String)FILE_NAME__ESETTING_DELEGATE.dynamicGet(this, null, 0, true, false);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setFileName(String newFileName) {
		FILE_NAME__ESETTING_DELEGATE.dynamicSet(this, null, 0, newFileName);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EList<DomainType> getTypes() {
		if (types == null) {
			types = new EObjectContainmentEList<DomainType>(DomainType.class, this, DesignPackage.DOMAIN_PACKAGE__TYPES);
		}
		return types;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@SuppressWarnings("unchecked")
	@Override
	public EList<PreferenceSettings> getPreferences() {
		return (EList<PreferenceSettings>)PREFERENCES__ESETTING_DELEGATE.dynamicGet(this, null, 0, true, false);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@SuppressWarnings("unchecked")
	@Override
	public EList<EObject> getUnresolved() {
		return (EList<EObject>)UNRESOLVED__ESETTING_DELEGATE.dynamicGet(this, null, 0, true, false);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public Object getIndex() {
		return (Object)INDEX__ESETTING_DELEGATE.dynamicGet(this, null, 0, true, false);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setIndex(Object newIndex) {
		INDEX__ESETTING_DELEGATE.dynamicSet(this, null, 0, newIndex);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public Object getInheritable() {
		return (Object)INHERITABLE__ESETTING_DELEGATE.dynamicGet(this, null, 0, true, false);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setInheritable(Object newInheritable) {
		INHERITABLE__ESETTING_DELEGATE.dynamicSet(this, null, 0, newInheritable);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public NotificationChain eInverseRemove(InternalEObject otherEnd, int featureID, NotificationChain msgs) {
		switch (featureID) {
			case DesignPackage.DOMAIN_PACKAGE__TYPES:
				return ((InternalEList<?>)getTypes()).basicRemove(otherEnd, msgs);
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
			case DesignPackage.DOMAIN_PACKAGE__NAME:
				return getName();
			case DesignPackage.DOMAIN_PACKAGE__DESCRIBED:
				return getDescribed();
			case DesignPackage.DOMAIN_PACKAGE__FILE:
				return getFile();
			case DesignPackage.DOMAIN_PACKAGE__FILE_NAME:
				return getFileName();
			case DesignPackage.DOMAIN_PACKAGE__TYPES:
				return getTypes();
			case DesignPackage.DOMAIN_PACKAGE__PREFERENCES:
				return getPreferences();
			case DesignPackage.DOMAIN_PACKAGE__UNRESOLVED:
				return getUnresolved();
			case DesignPackage.DOMAIN_PACKAGE__INDEX:
				return getIndex();
			case DesignPackage.DOMAIN_PACKAGE__INHERITABLE:
				return getInheritable();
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
			case DesignPackage.DOMAIN_PACKAGE__NAME:
				setName((String)newValue);
				return;
			case DesignPackage.DOMAIN_PACKAGE__DESCRIBED:
				setDescribed((EPackage)newValue);
				return;
			case DesignPackage.DOMAIN_PACKAGE__FILE:
				setFile((VernacularModel)newValue);
				return;
			case DesignPackage.DOMAIN_PACKAGE__FILE_NAME:
				setFileName((String)newValue);
				return;
			case DesignPackage.DOMAIN_PACKAGE__PREFERENCES:
				getPreferences().clear();
				getPreferences().addAll((Collection<? extends PreferenceSettings>)newValue);
				return;
			case DesignPackage.DOMAIN_PACKAGE__UNRESOLVED:
				getUnresolved().clear();
				getUnresolved().addAll((Collection<? extends EObject>)newValue);
				return;
			case DesignPackage.DOMAIN_PACKAGE__INDEX:
				setIndex(newValue);
				return;
			case DesignPackage.DOMAIN_PACKAGE__INHERITABLE:
				setInheritable(newValue);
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
			case DesignPackage.DOMAIN_PACKAGE__NAME:
				NAME__ESETTING_DELEGATE.dynamicUnset(this, null, 0);
				return;
			case DesignPackage.DOMAIN_PACKAGE__DESCRIBED:
				setDescribed((EPackage)null);
				return;
			case DesignPackage.DOMAIN_PACKAGE__FILE:
				setFile((VernacularModel)null);
				return;
			case DesignPackage.DOMAIN_PACKAGE__FILE_NAME:
				FILE_NAME__ESETTING_DELEGATE.dynamicUnset(this, null, 0);
				return;
			case DesignPackage.DOMAIN_PACKAGE__PREFERENCES:
				getPreferences().clear();
				return;
			case DesignPackage.DOMAIN_PACKAGE__UNRESOLVED:
				getUnresolved().clear();
				return;
			case DesignPackage.DOMAIN_PACKAGE__INDEX:
				INDEX__ESETTING_DELEGATE.dynamicUnset(this, null, 0);
				return;
			case DesignPackage.DOMAIN_PACKAGE__INHERITABLE:
				INHERITABLE__ESETTING_DELEGATE.dynamicUnset(this, null, 0);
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
			case DesignPackage.DOMAIN_PACKAGE__NAME:
				return NAME__ESETTING_DELEGATE.dynamicIsSet(this, null, 0);
			case DesignPackage.DOMAIN_PACKAGE__DESCRIBED:
				return described != null;
			case DesignPackage.DOMAIN_PACKAGE__FILE:
				return file != null;
			case DesignPackage.DOMAIN_PACKAGE__FILE_NAME:
				return FILE_NAME__ESETTING_DELEGATE.dynamicIsSet(this, null, 0);
			case DesignPackage.DOMAIN_PACKAGE__TYPES:
				return types != null && !types.isEmpty();
			case DesignPackage.DOMAIN_PACKAGE__PREFERENCES:
				return PREFERENCES__ESETTING_DELEGATE.dynamicIsSet(this, null, 0);
			case DesignPackage.DOMAIN_PACKAGE__UNRESOLVED:
				return UNRESOLVED__ESETTING_DELEGATE.dynamicIsSet(this, null, 0);
			case DesignPackage.DOMAIN_PACKAGE__INDEX:
				return INDEX__ESETTING_DELEGATE.dynamicIsSet(this, null, 0);
			case DesignPackage.DOMAIN_PACKAGE__INHERITABLE:
				return INHERITABLE__ESETTING_DELEGATE.dynamicIsSet(this, null, 0);
		}
		return super.eIsSet(featureID);
	}

} //DomainPackageImpl

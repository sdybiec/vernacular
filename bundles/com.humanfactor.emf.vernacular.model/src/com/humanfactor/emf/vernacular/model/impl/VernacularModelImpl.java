/**
 * Copyright (c) 2026 Vernacular contributors.
 * 
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0.
 * 
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.model.impl;

import com.humanfactor.emf.vernacular.model.ClassActions;
import com.humanfactor.emf.vernacular.model.ClassDiagrams;
import com.humanfactor.emf.vernacular.model.ClassForms;
import com.humanfactor.emf.vernacular.model.ClassIcons;
import com.humanfactor.emf.vernacular.model.ClassLanguage;
import com.humanfactor.emf.vernacular.model.ClassNavigation;
import com.humanfactor.emf.vernacular.model.ClassPrivacy;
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

import com.humanfactor.emf.vernacular.model.ClassTables;
import com.humanfactor.emf.vernacular.model.EnumLanguage;
import com.humanfactor.emf.vernacular.model.Palette;
import com.humanfactor.emf.vernacular.model.PreferenceSettings;
import com.humanfactor.emf.vernacular.model.VernacularModel;
import com.humanfactor.emf.vernacular.model.VernacularPackage;

/**
 * <!-- begin-user-doc -->
 * An implementation of the model object '<em><b>Model</b></em>'.
 * <!-- end-user-doc -->
 * <p>
 * The following features are implemented:
 * </p>
 * <ul>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.VernacularModelImpl#getPackageURI <em>Package URI</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.VernacularModelImpl#getModelVersion <em>Model Version</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.VernacularModelImpl#getLanguage <em>Language</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.VernacularModelImpl#getEnums <em>Enums</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.VernacularModelImpl#getIcons <em>Icons</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.VernacularModelImpl#getNavigation <em>Navigation</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.VernacularModelImpl#getForms <em>Forms</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.VernacularModelImpl#getTables <em>Tables</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.VernacularModelImpl#getDiagrams <em>Diagrams</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.VernacularModelImpl#getActions <em>Actions</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.VernacularModelImpl#getPrivacy <em>Privacy</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.VernacularModelImpl#getPreferences <em>Preferences</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.VernacularModelImpl#getPalette <em>Palette</em>}</li>
 * </ul>
 *
 * @generated
 */
public class VernacularModelImpl extends MinimalEObjectImpl.Container implements VernacularModel {
	/**
	 * The default value of the '{@link #getPackageURI() <em>Package URI</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getPackageURI()
	 * @generated
	 * @ordered
	 */
	protected static final String PACKAGE_URI_EDEFAULT = null;

	/**
	 * The cached value of the '{@link #getPackageURI() <em>Package URI</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getPackageURI()
	 * @generated
	 * @ordered
	 */
	protected String packageURI = PACKAGE_URI_EDEFAULT;

	/**
	 * The default value of the '{@link #getModelVersion() <em>Model Version</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getModelVersion()
	 * @generated
	 * @ordered
	 */
	protected static final String MODEL_VERSION_EDEFAULT = null;

	/**
	 * The cached value of the '{@link #getModelVersion() <em>Model Version</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getModelVersion()
	 * @generated
	 * @ordered
	 */
	protected String modelVersion = MODEL_VERSION_EDEFAULT;

	/**
	 * The cached value of the '{@link #getLanguage() <em>Language</em>}' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getLanguage()
	 * @generated
	 * @ordered
	 */
	protected EList<ClassLanguage> language;

	/**
	 * The cached value of the '{@link #getEnums() <em>Enums</em>}' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getEnums()
	 * @generated
	 * @ordered
	 */
	protected EList<EnumLanguage> enums;

	/**
	 * The cached value of the '{@link #getIcons() <em>Icons</em>}' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getIcons()
	 * @generated
	 * @ordered
	 */
	protected EList<ClassIcons> icons;

	/**
	 * The cached value of the '{@link #getNavigation() <em>Navigation</em>}' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getNavigation()
	 * @generated
	 * @ordered
	 */
	protected EList<ClassNavigation> navigation;

	/**
	 * The cached value of the '{@link #getForms() <em>Forms</em>}' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getForms()
	 * @generated
	 * @ordered
	 */
	protected EList<ClassForms> forms;

	/**
	 * The cached value of the '{@link #getTables() <em>Tables</em>}' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getTables()
	 * @generated
	 * @ordered
	 */
	protected EList<ClassTables> tables;

	/**
	 * The cached value of the '{@link #getDiagrams() <em>Diagrams</em>}' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getDiagrams()
	 * @generated
	 * @ordered
	 */
	protected EList<ClassDiagrams> diagrams;

	/**
	 * The cached value of the '{@link #getActions() <em>Actions</em>}' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getActions()
	 * @generated
	 * @ordered
	 */
	protected EList<ClassActions> actions;

	/**
	 * The cached value of the '{@link #getPrivacy() <em>Privacy</em>}' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getPrivacy()
	 * @generated
	 * @ordered
	 */
	protected EList<ClassPrivacy> privacy;

	/**
	 * The cached value of the '{@link #getPreferences() <em>Preferences</em>}' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getPreferences()
	 * @generated
	 * @ordered
	 */
	protected EList<PreferenceSettings> preferences;

	/**
	 * The cached value of the '{@link #getPalette() <em>Palette</em>}' containment reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getPalette()
	 * @generated
	 * @ordered
	 */
	protected Palette palette;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	protected VernacularModelImpl() {
		super();
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	protected EClass eStaticClass() {
		return VernacularPackage.Literals.VERNACULAR_MODEL;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public String getPackageURI() {
		return packageURI;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setPackageURI(String newPackageURI) {
		String oldPackageURI = packageURI;
		packageURI = newPackageURI;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, VernacularPackage.VERNACULAR_MODEL__PACKAGE_URI, oldPackageURI, packageURI));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public String getModelVersion() {
		return modelVersion;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setModelVersion(String newModelVersion) {
		String oldModelVersion = modelVersion;
		modelVersion = newModelVersion;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, VernacularPackage.VERNACULAR_MODEL__MODEL_VERSION, oldModelVersion, modelVersion));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EList<ClassLanguage> getLanguage() {
		if (language == null) {
			language = new EObjectContainmentEList<ClassLanguage>(ClassLanguage.class, this, VernacularPackage.VERNACULAR_MODEL__LANGUAGE);
		}
		return language;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EList<EnumLanguage> getEnums() {
		if (enums == null) {
			enums = new EObjectContainmentEList<EnumLanguage>(EnumLanguage.class, this, VernacularPackage.VERNACULAR_MODEL__ENUMS);
		}
		return enums;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EList<ClassIcons> getIcons() {
		if (icons == null) {
			icons = new EObjectContainmentEList<ClassIcons>(ClassIcons.class, this, VernacularPackage.VERNACULAR_MODEL__ICONS);
		}
		return icons;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EList<ClassNavigation> getNavigation() {
		if (navigation == null) {
			navigation = new EObjectContainmentEList<ClassNavigation>(ClassNavigation.class, this, VernacularPackage.VERNACULAR_MODEL__NAVIGATION);
		}
		return navigation;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EList<ClassForms> getForms() {
		if (forms == null) {
			forms = new EObjectContainmentEList<ClassForms>(ClassForms.class, this, VernacularPackage.VERNACULAR_MODEL__FORMS);
		}
		return forms;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EList<ClassTables> getTables() {
		if (tables == null) {
			tables = new EObjectContainmentEList<ClassTables>(ClassTables.class, this, VernacularPackage.VERNACULAR_MODEL__TABLES);
		}
		return tables;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EList<ClassDiagrams> getDiagrams() {
		if (diagrams == null) {
			diagrams = new EObjectContainmentEList<ClassDiagrams>(ClassDiagrams.class, this, VernacularPackage.VERNACULAR_MODEL__DIAGRAMS);
		}
		return diagrams;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EList<ClassActions> getActions() {
		if (actions == null) {
			actions = new EObjectContainmentEList<ClassActions>(ClassActions.class, this, VernacularPackage.VERNACULAR_MODEL__ACTIONS);
		}
		return actions;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EList<ClassPrivacy> getPrivacy() {
		if (privacy == null) {
			privacy = new EObjectContainmentEList<ClassPrivacy>(ClassPrivacy.class, this, VernacularPackage.VERNACULAR_MODEL__PRIVACY);
		}
		return privacy;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EList<PreferenceSettings> getPreferences() {
		if (preferences == null) {
			preferences = new EObjectContainmentEList<PreferenceSettings>(PreferenceSettings.class, this, VernacularPackage.VERNACULAR_MODEL__PREFERENCES);
		}
		return preferences;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public Palette getPalette() {
		return palette;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	public NotificationChain basicSetPalette(Palette newPalette, NotificationChain msgs) {
		Palette oldPalette = palette;
		palette = newPalette;
		if (eNotificationRequired()) {
			ENotificationImpl notification = new ENotificationImpl(this, Notification.SET, VernacularPackage.VERNACULAR_MODEL__PALETTE, oldPalette, newPalette);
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
	public void setPalette(Palette newPalette) {
		if (newPalette != palette) {
			NotificationChain msgs = null;
			if (palette != null)
				msgs = ((InternalEObject)palette).eInverseRemove(this, EOPPOSITE_FEATURE_BASE - VernacularPackage.VERNACULAR_MODEL__PALETTE, null, msgs);
			if (newPalette != null)
				msgs = ((InternalEObject)newPalette).eInverseAdd(this, EOPPOSITE_FEATURE_BASE - VernacularPackage.VERNACULAR_MODEL__PALETTE, null, msgs);
			msgs = basicSetPalette(newPalette, msgs);
			if (msgs != null) msgs.dispatch();
		}
		else if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, VernacularPackage.VERNACULAR_MODEL__PALETTE, newPalette, newPalette));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public NotificationChain eInverseRemove(InternalEObject otherEnd, int featureID, NotificationChain msgs) {
		switch (featureID) {
			case VernacularPackage.VERNACULAR_MODEL__LANGUAGE:
				return ((InternalEList<?>)getLanguage()).basicRemove(otherEnd, msgs);
			case VernacularPackage.VERNACULAR_MODEL__ENUMS:
				return ((InternalEList<?>)getEnums()).basicRemove(otherEnd, msgs);
			case VernacularPackage.VERNACULAR_MODEL__ICONS:
				return ((InternalEList<?>)getIcons()).basicRemove(otherEnd, msgs);
			case VernacularPackage.VERNACULAR_MODEL__NAVIGATION:
				return ((InternalEList<?>)getNavigation()).basicRemove(otherEnd, msgs);
			case VernacularPackage.VERNACULAR_MODEL__FORMS:
				return ((InternalEList<?>)getForms()).basicRemove(otherEnd, msgs);
			case VernacularPackage.VERNACULAR_MODEL__TABLES:
				return ((InternalEList<?>)getTables()).basicRemove(otherEnd, msgs);
			case VernacularPackage.VERNACULAR_MODEL__DIAGRAMS:
				return ((InternalEList<?>)getDiagrams()).basicRemove(otherEnd, msgs);
			case VernacularPackage.VERNACULAR_MODEL__ACTIONS:
				return ((InternalEList<?>)getActions()).basicRemove(otherEnd, msgs);
			case VernacularPackage.VERNACULAR_MODEL__PRIVACY:
				return ((InternalEList<?>)getPrivacy()).basicRemove(otherEnd, msgs);
			case VernacularPackage.VERNACULAR_MODEL__PREFERENCES:
				return ((InternalEList<?>)getPreferences()).basicRemove(otherEnd, msgs);
			case VernacularPackage.VERNACULAR_MODEL__PALETTE:
				return basicSetPalette(null, msgs);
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
			case VernacularPackage.VERNACULAR_MODEL__PACKAGE_URI:
				return getPackageURI();
			case VernacularPackage.VERNACULAR_MODEL__MODEL_VERSION:
				return getModelVersion();
			case VernacularPackage.VERNACULAR_MODEL__LANGUAGE:
				return getLanguage();
			case VernacularPackage.VERNACULAR_MODEL__ENUMS:
				return getEnums();
			case VernacularPackage.VERNACULAR_MODEL__ICONS:
				return getIcons();
			case VernacularPackage.VERNACULAR_MODEL__NAVIGATION:
				return getNavigation();
			case VernacularPackage.VERNACULAR_MODEL__FORMS:
				return getForms();
			case VernacularPackage.VERNACULAR_MODEL__TABLES:
				return getTables();
			case VernacularPackage.VERNACULAR_MODEL__DIAGRAMS:
				return getDiagrams();
			case VernacularPackage.VERNACULAR_MODEL__ACTIONS:
				return getActions();
			case VernacularPackage.VERNACULAR_MODEL__PRIVACY:
				return getPrivacy();
			case VernacularPackage.VERNACULAR_MODEL__PREFERENCES:
				return getPreferences();
			case VernacularPackage.VERNACULAR_MODEL__PALETTE:
				return getPalette();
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
			case VernacularPackage.VERNACULAR_MODEL__PACKAGE_URI:
				setPackageURI((String)newValue);
				return;
			case VernacularPackage.VERNACULAR_MODEL__MODEL_VERSION:
				setModelVersion((String)newValue);
				return;
			case VernacularPackage.VERNACULAR_MODEL__LANGUAGE:
				getLanguage().clear();
				getLanguage().addAll((Collection<? extends ClassLanguage>)newValue);
				return;
			case VernacularPackage.VERNACULAR_MODEL__ENUMS:
				getEnums().clear();
				getEnums().addAll((Collection<? extends EnumLanguage>)newValue);
				return;
			case VernacularPackage.VERNACULAR_MODEL__ICONS:
				getIcons().clear();
				getIcons().addAll((Collection<? extends ClassIcons>)newValue);
				return;
			case VernacularPackage.VERNACULAR_MODEL__NAVIGATION:
				getNavigation().clear();
				getNavigation().addAll((Collection<? extends ClassNavigation>)newValue);
				return;
			case VernacularPackage.VERNACULAR_MODEL__FORMS:
				getForms().clear();
				getForms().addAll((Collection<? extends ClassForms>)newValue);
				return;
			case VernacularPackage.VERNACULAR_MODEL__TABLES:
				getTables().clear();
				getTables().addAll((Collection<? extends ClassTables>)newValue);
				return;
			case VernacularPackage.VERNACULAR_MODEL__DIAGRAMS:
				getDiagrams().clear();
				getDiagrams().addAll((Collection<? extends ClassDiagrams>)newValue);
				return;
			case VernacularPackage.VERNACULAR_MODEL__ACTIONS:
				getActions().clear();
				getActions().addAll((Collection<? extends ClassActions>)newValue);
				return;
			case VernacularPackage.VERNACULAR_MODEL__PRIVACY:
				getPrivacy().clear();
				getPrivacy().addAll((Collection<? extends ClassPrivacy>)newValue);
				return;
			case VernacularPackage.VERNACULAR_MODEL__PREFERENCES:
				getPreferences().clear();
				getPreferences().addAll((Collection<? extends PreferenceSettings>)newValue);
				return;
			case VernacularPackage.VERNACULAR_MODEL__PALETTE:
				setPalette((Palette)newValue);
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
			case VernacularPackage.VERNACULAR_MODEL__PACKAGE_URI:
				setPackageURI(PACKAGE_URI_EDEFAULT);
				return;
			case VernacularPackage.VERNACULAR_MODEL__MODEL_VERSION:
				setModelVersion(MODEL_VERSION_EDEFAULT);
				return;
			case VernacularPackage.VERNACULAR_MODEL__LANGUAGE:
				getLanguage().clear();
				return;
			case VernacularPackage.VERNACULAR_MODEL__ENUMS:
				getEnums().clear();
				return;
			case VernacularPackage.VERNACULAR_MODEL__ICONS:
				getIcons().clear();
				return;
			case VernacularPackage.VERNACULAR_MODEL__NAVIGATION:
				getNavigation().clear();
				return;
			case VernacularPackage.VERNACULAR_MODEL__FORMS:
				getForms().clear();
				return;
			case VernacularPackage.VERNACULAR_MODEL__TABLES:
				getTables().clear();
				return;
			case VernacularPackage.VERNACULAR_MODEL__DIAGRAMS:
				getDiagrams().clear();
				return;
			case VernacularPackage.VERNACULAR_MODEL__ACTIONS:
				getActions().clear();
				return;
			case VernacularPackage.VERNACULAR_MODEL__PRIVACY:
				getPrivacy().clear();
				return;
			case VernacularPackage.VERNACULAR_MODEL__PREFERENCES:
				getPreferences().clear();
				return;
			case VernacularPackage.VERNACULAR_MODEL__PALETTE:
				setPalette((Palette)null);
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
			case VernacularPackage.VERNACULAR_MODEL__PACKAGE_URI:
				return PACKAGE_URI_EDEFAULT == null ? packageURI != null : !PACKAGE_URI_EDEFAULT.equals(packageURI);
			case VernacularPackage.VERNACULAR_MODEL__MODEL_VERSION:
				return MODEL_VERSION_EDEFAULT == null ? modelVersion != null : !MODEL_VERSION_EDEFAULT.equals(modelVersion);
			case VernacularPackage.VERNACULAR_MODEL__LANGUAGE:
				return language != null && !language.isEmpty();
			case VernacularPackage.VERNACULAR_MODEL__ENUMS:
				return enums != null && !enums.isEmpty();
			case VernacularPackage.VERNACULAR_MODEL__ICONS:
				return icons != null && !icons.isEmpty();
			case VernacularPackage.VERNACULAR_MODEL__NAVIGATION:
				return navigation != null && !navigation.isEmpty();
			case VernacularPackage.VERNACULAR_MODEL__FORMS:
				return forms != null && !forms.isEmpty();
			case VernacularPackage.VERNACULAR_MODEL__TABLES:
				return tables != null && !tables.isEmpty();
			case VernacularPackage.VERNACULAR_MODEL__DIAGRAMS:
				return diagrams != null && !diagrams.isEmpty();
			case VernacularPackage.VERNACULAR_MODEL__ACTIONS:
				return actions != null && !actions.isEmpty();
			case VernacularPackage.VERNACULAR_MODEL__PRIVACY:
				return privacy != null && !privacy.isEmpty();
			case VernacularPackage.VERNACULAR_MODEL__PREFERENCES:
				return preferences != null && !preferences.isEmpty();
			case VernacularPackage.VERNACULAR_MODEL__PALETTE:
				return palette != null;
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
		result.append(" (packageURI: ");
		result.append(packageURI);
		result.append(", modelVersion: ");
		result.append(modelVersion);
		result.append(')');
		return result.toString();
	}

} //VernacularModelImpl

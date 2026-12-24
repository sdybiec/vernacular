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

import com.humanfactor.emf.vernacular.model.ClassNavigation;
import com.humanfactor.emf.vernacular.model.FeatureNavigation;
import com.humanfactor.emf.vernacular.model.FilterSettings;
import com.humanfactor.emf.vernacular.model.NavigatorTab;
import com.humanfactor.emf.vernacular.model.VernacularPackage;

import java.util.Collection;

import org.eclipse.emf.common.notify.Notification;
import org.eclipse.emf.common.notify.NotificationChain;

import org.eclipse.emf.common.util.EList;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.InternalEObject;

import org.eclipse.emf.ecore.impl.ENotificationImpl;

import org.eclipse.emf.ecore.util.EObjectContainmentEList;
import org.eclipse.emf.ecore.util.InternalEList;

/**
 * <!-- begin-user-doc -->
 * An implementation of the model object '<em><b>Class Navigation</b></em>'.
 * <!-- end-user-doc -->
 * <p>
 * The following features are implemented:
 * </p>
 * <ul>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.ClassNavigationImpl#getHidden <em>Hidden</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.ClassNavigationImpl#getFilters <em>Filters</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.ClassNavigationImpl#getGroupReferences <em>Group References</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.ClassNavigationImpl#getTabs <em>Tabs</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.ClassNavigationImpl#getFeatures <em>Features</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.ClassNavigationImpl#getShowRoot <em>Show Root</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.ClassNavigationImpl#getHideEmptyGroups <em>Hide Empty Groups</em>}</li>
 * </ul>
 *
 * @generated
 */
public class ClassNavigationImpl extends ClassEntryImpl implements ClassNavigation {
	/**
	 * The default value of the '{@link #getHidden() <em>Hidden</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getHidden()
	 * @generated
	 * @ordered
	 */
	protected static final Boolean HIDDEN_EDEFAULT = null;

	/**
	 * The cached value of the '{@link #getHidden() <em>Hidden</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getHidden()
	 * @generated
	 * @ordered
	 */
	protected Boolean hidden = HIDDEN_EDEFAULT;

	/**
	 * The cached value of the '{@link #getFilters() <em>Filters</em>}' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getFilters()
	 * @generated
	 * @ordered
	 */
	protected EList<FilterSettings> filters;

	/**
	 * The default value of the '{@link #getGroupReferences() <em>Group References</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getGroupReferences()
	 * @generated
	 * @ordered
	 */
	protected static final Boolean GROUP_REFERENCES_EDEFAULT = null;

	/**
	 * The cached value of the '{@link #getGroupReferences() <em>Group References</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getGroupReferences()
	 * @generated
	 * @ordered
	 */
	protected Boolean groupReferences = GROUP_REFERENCES_EDEFAULT;

	/**
	 * The cached value of the '{@link #getTabs() <em>Tabs</em>}' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getTabs()
	 * @generated
	 * @ordered
	 */
	protected EList<NavigatorTab> tabs;

	/**
	 * The cached value of the '{@link #getFeatures() <em>Features</em>}' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getFeatures()
	 * @generated
	 * @ordered
	 */
	protected EList<FeatureNavigation> features;

	/**
	 * The default value of the '{@link #getShowRoot() <em>Show Root</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getShowRoot()
	 * @generated
	 * @ordered
	 */
	protected static final Boolean SHOW_ROOT_EDEFAULT = null;

	/**
	 * The cached value of the '{@link #getShowRoot() <em>Show Root</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getShowRoot()
	 * @generated
	 * @ordered
	 */
	protected Boolean showRoot = SHOW_ROOT_EDEFAULT;

	/**
	 * The default value of the '{@link #getHideEmptyGroups() <em>Hide Empty Groups</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getHideEmptyGroups()
	 * @generated
	 * @ordered
	 */
	protected static final Boolean HIDE_EMPTY_GROUPS_EDEFAULT = null;

	/**
	 * The cached value of the '{@link #getHideEmptyGroups() <em>Hide Empty Groups</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getHideEmptyGroups()
	 * @generated
	 * @ordered
	 */
	protected Boolean hideEmptyGroups = HIDE_EMPTY_GROUPS_EDEFAULT;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	protected ClassNavigationImpl() {
		super();
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	protected EClass eStaticClass() {
		return VernacularPackage.Literals.CLASS_NAVIGATION;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public Boolean getHidden() {
		return hidden;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setHidden(Boolean newHidden) {
		Boolean oldHidden = hidden;
		hidden = newHidden;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, VernacularPackage.CLASS_NAVIGATION__HIDDEN, oldHidden, hidden));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EList<FilterSettings> getFilters() {
		if (filters == null) {
			filters = new EObjectContainmentEList<FilterSettings>(FilterSettings.class, this, VernacularPackage.CLASS_NAVIGATION__FILTERS);
		}
		return filters;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public Boolean getGroupReferences() {
		return groupReferences;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setGroupReferences(Boolean newGroupReferences) {
		Boolean oldGroupReferences = groupReferences;
		groupReferences = newGroupReferences;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, VernacularPackage.CLASS_NAVIGATION__GROUP_REFERENCES, oldGroupReferences, groupReferences));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EList<NavigatorTab> getTabs() {
		if (tabs == null) {
			tabs = new EObjectContainmentEList<NavigatorTab>(NavigatorTab.class, this, VernacularPackage.CLASS_NAVIGATION__TABS);
		}
		return tabs;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EList<FeatureNavigation> getFeatures() {
		if (features == null) {
			features = new EObjectContainmentEList<FeatureNavigation>(FeatureNavigation.class, this, VernacularPackage.CLASS_NAVIGATION__FEATURES);
		}
		return features;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public Boolean getShowRoot() {
		return showRoot;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setShowRoot(Boolean newShowRoot) {
		Boolean oldShowRoot = showRoot;
		showRoot = newShowRoot;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, VernacularPackage.CLASS_NAVIGATION__SHOW_ROOT, oldShowRoot, showRoot));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public Boolean getHideEmptyGroups() {
		return hideEmptyGroups;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setHideEmptyGroups(Boolean newHideEmptyGroups) {
		Boolean oldHideEmptyGroups = hideEmptyGroups;
		hideEmptyGroups = newHideEmptyGroups;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, VernacularPackage.CLASS_NAVIGATION__HIDE_EMPTY_GROUPS, oldHideEmptyGroups, hideEmptyGroups));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public NotificationChain eInverseRemove(InternalEObject otherEnd, int featureID, NotificationChain msgs) {
		switch (featureID) {
			case VernacularPackage.CLASS_NAVIGATION__FILTERS:
				return ((InternalEList<?>)getFilters()).basicRemove(otherEnd, msgs);
			case VernacularPackage.CLASS_NAVIGATION__TABS:
				return ((InternalEList<?>)getTabs()).basicRemove(otherEnd, msgs);
			case VernacularPackage.CLASS_NAVIGATION__FEATURES:
				return ((InternalEList<?>)getFeatures()).basicRemove(otherEnd, msgs);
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
			case VernacularPackage.CLASS_NAVIGATION__HIDDEN:
				return getHidden();
			case VernacularPackage.CLASS_NAVIGATION__FILTERS:
				return getFilters();
			case VernacularPackage.CLASS_NAVIGATION__GROUP_REFERENCES:
				return getGroupReferences();
			case VernacularPackage.CLASS_NAVIGATION__TABS:
				return getTabs();
			case VernacularPackage.CLASS_NAVIGATION__FEATURES:
				return getFeatures();
			case VernacularPackage.CLASS_NAVIGATION__SHOW_ROOT:
				return getShowRoot();
			case VernacularPackage.CLASS_NAVIGATION__HIDE_EMPTY_GROUPS:
				return getHideEmptyGroups();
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
			case VernacularPackage.CLASS_NAVIGATION__HIDDEN:
				setHidden((Boolean)newValue);
				return;
			case VernacularPackage.CLASS_NAVIGATION__FILTERS:
				getFilters().clear();
				getFilters().addAll((Collection<? extends FilterSettings>)newValue);
				return;
			case VernacularPackage.CLASS_NAVIGATION__GROUP_REFERENCES:
				setGroupReferences((Boolean)newValue);
				return;
			case VernacularPackage.CLASS_NAVIGATION__TABS:
				getTabs().clear();
				getTabs().addAll((Collection<? extends NavigatorTab>)newValue);
				return;
			case VernacularPackage.CLASS_NAVIGATION__FEATURES:
				getFeatures().clear();
				getFeatures().addAll((Collection<? extends FeatureNavigation>)newValue);
				return;
			case VernacularPackage.CLASS_NAVIGATION__SHOW_ROOT:
				setShowRoot((Boolean)newValue);
				return;
			case VernacularPackage.CLASS_NAVIGATION__HIDE_EMPTY_GROUPS:
				setHideEmptyGroups((Boolean)newValue);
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
			case VernacularPackage.CLASS_NAVIGATION__HIDDEN:
				setHidden(HIDDEN_EDEFAULT);
				return;
			case VernacularPackage.CLASS_NAVIGATION__FILTERS:
				getFilters().clear();
				return;
			case VernacularPackage.CLASS_NAVIGATION__GROUP_REFERENCES:
				setGroupReferences(GROUP_REFERENCES_EDEFAULT);
				return;
			case VernacularPackage.CLASS_NAVIGATION__TABS:
				getTabs().clear();
				return;
			case VernacularPackage.CLASS_NAVIGATION__FEATURES:
				getFeatures().clear();
				return;
			case VernacularPackage.CLASS_NAVIGATION__SHOW_ROOT:
				setShowRoot(SHOW_ROOT_EDEFAULT);
				return;
			case VernacularPackage.CLASS_NAVIGATION__HIDE_EMPTY_GROUPS:
				setHideEmptyGroups(HIDE_EMPTY_GROUPS_EDEFAULT);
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
			case VernacularPackage.CLASS_NAVIGATION__HIDDEN:
				return HIDDEN_EDEFAULT == null ? hidden != null : !HIDDEN_EDEFAULT.equals(hidden);
			case VernacularPackage.CLASS_NAVIGATION__FILTERS:
				return filters != null && !filters.isEmpty();
			case VernacularPackage.CLASS_NAVIGATION__GROUP_REFERENCES:
				return GROUP_REFERENCES_EDEFAULT == null ? groupReferences != null : !GROUP_REFERENCES_EDEFAULT.equals(groupReferences);
			case VernacularPackage.CLASS_NAVIGATION__TABS:
				return tabs != null && !tabs.isEmpty();
			case VernacularPackage.CLASS_NAVIGATION__FEATURES:
				return features != null && !features.isEmpty();
			case VernacularPackage.CLASS_NAVIGATION__SHOW_ROOT:
				return SHOW_ROOT_EDEFAULT == null ? showRoot != null : !SHOW_ROOT_EDEFAULT.equals(showRoot);
			case VernacularPackage.CLASS_NAVIGATION__HIDE_EMPTY_GROUPS:
				return HIDE_EMPTY_GROUPS_EDEFAULT == null ? hideEmptyGroups != null : !HIDE_EMPTY_GROUPS_EDEFAULT.equals(hideEmptyGroups);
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
		result.append(" (hidden: ");
		result.append(hidden);
		result.append(", groupReferences: ");
		result.append(groupReferences);
		result.append(", showRoot: ");
		result.append(showRoot);
		result.append(", hideEmptyGroups: ");
		result.append(hideEmptyGroups);
		result.append(')');
		return result.toString();
	}

} //ClassNavigationImpl

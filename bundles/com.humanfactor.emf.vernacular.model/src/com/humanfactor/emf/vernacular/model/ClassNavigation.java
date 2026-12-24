/**
 * Copyright (c) 2026 Vernacular contributors.
 * 
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0.
 * 
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.model;

import org.eclipse.emf.common.util.EList;

/**
 * <!-- begin-user-doc -->
 * A representation of the model object '<em><b>Class Navigation</b></em>'.
 * <!-- end-user-doc -->
 *
 * <!-- begin-model-doc -->
 * How a class's objects are found in the navigator.
 * <!-- end-model-doc -->
 *
 * <p>
 * The following features are supported:
 * </p>
 * <ul>
 *   <li>{@link com.humanfactor.emf.vernacular.model.ClassNavigation#getHidden <em>Hidden</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.ClassNavigation#getFilters <em>Filters</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.ClassNavigation#getGroupReferences <em>Group References</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.ClassNavigation#getTabs <em>Tabs</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.ClassNavigation#getFeatures <em>Features</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.ClassNavigation#getShowRoot <em>Show Root</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.ClassNavigation#getHideEmptyGroups <em>Hide Empty Groups</em>}</li>
 * </ul>
 *
 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getClassNavigation()
 * @model
 * @generated
 */
public interface ClassNavigation extends ClassEntry {
	/**
	 * Returns the value of the '<em><b>Hidden</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * Whether objects of the class and its subclasses are left out of the navigator. Counts, deletion and the model still see them.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Hidden</em>' attribute.
	 * @see #setHidden(Boolean)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getClassNavigation_Hidden()
	 * @model
	 * @generated
	 */
	Boolean getHidden();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.ClassNavigation#getHidden <em>Hidden</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Hidden</em>' attribute.
	 * @see #getHidden()
	 * @generated
	 */
	void setHidden(Boolean value);

	/**
	 * Returns the value of the '<em><b>Filters</b></em>' containment reference list.
	 * The list contents are of type {@link com.humanfactor.emf.vernacular.model.FilterSettings}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * Filters the user can switch in the navigator, hiding objects of the class and its subclasses that meet a condition.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Filters</em>' containment reference list.
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getClassNavigation_Filters()
	 * @model containment="true"
	 * @generated
	 */
	EList<FilterSettings> getFilters();

	/**
	 * Returns the value of the '<em><b>Group References</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * Whether the class groups those of its many-valued containment references that have no grouping of their own.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Group References</em>' attribute.
	 * @see #setGroupReferences(Boolean)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getClassNavigation_GroupReferences()
	 * @model
	 * @generated
	 */
	Boolean getGroupReferences();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.ClassNavigation#getGroupReferences <em>Group References</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Group References</em>' attribute.
	 * @see #getGroupReferences()
	 * @generated
	 */
	void setGroupReferences(Boolean value);

	/**
	 * Returns the value of the '<em><b>Tabs</b></em>' containment reference list.
	 * The list contents are of type {@link com.humanfactor.emf.vernacular.model.NavigatorTab}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the value of the '<em>Tabs</em>' containment reference list.
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getClassNavigation_Tabs()
	 * @model containment="true"
	 * @generated
	 */
	EList<NavigatorTab> getTabs();

	/**
	 * Returns the value of the '<em><b>Features</b></em>' containment reference list.
	 * The list contents are of type {@link com.humanfactor.emf.vernacular.model.FeatureNavigation}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * How the values of the class's references are arranged.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Features</em>' containment reference list.
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getClassNavigation_Features()
	 * @model containment="true"
	 * @generated
	 */
	EList<FeatureNavigation> getFeatures();

	/**
	 * Returns the value of the '<em><b>Show Root</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * Whether each navigator tab shows the root object itself at the top, with the tab's lists below it, so its own menu is at hand. Without it, a tab shows only what is in the root.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Show Root</em>' attribute.
	 * @see #setShowRoot(Boolean)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getClassNavigation_ShowRoot()
	 * @model
	 * @generated
	 */
	Boolean getShowRoot();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.ClassNavigation#getShowRoot <em>Show Root</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Show Root</em>' attribute.
	 * @see #getShowRoot()
	 * @generated
	 */
	void setShowRoot(Boolean value);

	/**
	 * Returns the value of the '<em><b>Hide Empty Groups</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * Whether the group of a list with nothing to show is left out of the tree until it has something. New Child on the object still offers what the group would. Subclasses inherit it. Without it, empty groups show.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Hide Empty Groups</em>' attribute.
	 * @see #setHideEmptyGroups(Boolean)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getClassNavigation_HideEmptyGroups()
	 * @model
	 * @generated
	 */
	Boolean getHideEmptyGroups();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.ClassNavigation#getHideEmptyGroups <em>Hide Empty Groups</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Hide Empty Groups</em>' attribute.
	 * @see #getHideEmptyGroups()
	 * @generated
	 */
	void setHideEmptyGroups(Boolean value);

} // ClassNavigation

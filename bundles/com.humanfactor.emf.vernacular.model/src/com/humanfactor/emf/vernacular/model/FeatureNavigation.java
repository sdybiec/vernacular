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


/**
 * <!-- begin-user-doc -->
 * A representation of the model object '<em><b>Feature Navigation</b></em>'.
 * <!-- end-user-doc -->
 *
 * <!-- begin-model-doc -->
 * How a reference's values are arranged in the navigator.
 * <!-- end-model-doc -->
 *
 * <p>
 * The following features are supported:
 * </p>
 * <ul>
 *   <li>{@link com.humanfactor.emf.vernacular.model.FeatureNavigation#getGrouping <em>Grouping</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.FeatureNavigation#getPartitioning <em>Partitioning</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.FeatureNavigation#getOrder <em>Order</em>}</li>
 * </ul>
 *
 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getFeatureNavigation()
 * @model
 * @generated
 */
public interface FeatureNavigation extends FeatureEntry {
	/**
	 * Returns the value of the '<em><b>Grouping</b></em>' containment reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the value of the '<em>Grouping</em>' containment reference.
	 * @see #setGrouping(Grouping)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getFeatureNavigation_Grouping()
	 * @model containment="true"
	 * @generated
	 */
	Grouping getGrouping();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.FeatureNavigation#getGrouping <em>Grouping</em>}' containment reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Grouping</em>' containment reference.
	 * @see #getGrouping()
	 * @generated
	 */
	void setGrouping(Grouping value);

	/**
	 * Returns the value of the '<em><b>Partitioning</b></em>' containment reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the value of the '<em>Partitioning</em>' containment reference.
	 * @see #setPartitioning(Partitioning)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getFeatureNavigation_Partitioning()
	 * @model containment="true"
	 * @generated
	 */
	Partitioning getPartitioning();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.FeatureNavigation#getPartitioning <em>Partitioning</em>}' containment reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Partitioning</em>' containment reference.
	 * @see #getPartitioning()
	 * @generated
	 */
	void setPartitioning(Partitioning value);

	/**
	 * Returns the value of the '<em><b>Order</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * How the navigator orders a reference's values: label, or a path such as title, optionally followed by descending. The model keeps its own order.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Order</em>' attribute.
	 * @see #setOrder(String)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getFeatureNavigation_Order()
	 * @model
	 * @generated
	 */
	String getOrder();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.FeatureNavigation#getOrder <em>Order</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Order</em>' attribute.
	 * @see #getOrder()
	 * @generated
	 */
	void setOrder(String value);

} // FeatureNavigation

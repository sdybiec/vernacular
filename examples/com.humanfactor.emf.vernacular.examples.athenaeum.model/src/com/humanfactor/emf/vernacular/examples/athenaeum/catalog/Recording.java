/**
 * Copyright (c) 2026 Vernacular contributors.
 * 
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0.
 * 
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.examples.athenaeum.catalog;


/**
 * <!-- begin-user-doc -->
 * A representation of the model object '<em><b>Recording</b></em>'.
 * <!-- end-user-doc -->
 *
 * <!-- begin-model-doc -->
 * A work to listen to.
 * <!-- end-model-doc -->
 *
 * <p>
 * The following features are supported:
 * </p>
 * <ul>
 *   <li>{@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Recording#getMinutes <em>Minutes</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Recording#getMedium <em>Medium</em>}</li>
 * </ul>
 *
 * @see com.humanfactor.emf.vernacular.examples.athenaeum.catalog.CatalogPackage#getRecording()
 * @model
 * @generated
 */
public interface Recording extends Work {
	/**
	 * Returns the value of the '<em><b>Minutes</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * How long it plays. Empty if it isn't known.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Minutes</em>' attribute.
	 * @see #isSetMinutes()
	 * @see #unsetMinutes()
	 * @see #setMinutes(int)
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.catalog.CatalogPackage#getRecording_Minutes()
	 * @model unsettable="true"
	 *        annotation="http://www.humanfactor.com/vernacular/validation min='0' max='10000'"
	 * @generated
	 */
	int getMinutes();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Recording#getMinutes <em>Minutes</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Minutes</em>' attribute.
	 * @see #isSetMinutes()
	 * @see #unsetMinutes()
	 * @see #getMinutes()
	 * @generated
	 */
	void setMinutes(int value);

	/**
	 * Unsets the value of the '{@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Recording#getMinutes <em>Minutes</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #isSetMinutes()
	 * @see #getMinutes()
	 * @see #setMinutes(int)
	 * @generated
	 */
	void unsetMinutes();

	/**
	 * Returns whether the value of the '{@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Recording#getMinutes <em>Minutes</em>}' attribute is set.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return whether the value of the '<em>Minutes</em>' attribute is set.
	 * @see #unsetMinutes()
	 * @see #getMinutes()
	 * @see #setMinutes(int)
	 * @generated
	 */
	boolean isSetMinutes();

	/**
	 * Returns the value of the '<em><b>Medium</b></em>' attribute.
	 * The literals are from the enumeration {@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Medium}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * What it is on.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Medium</em>' attribute.
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Medium
	 * @see #setMedium(Medium)
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.catalog.CatalogPackage#getRecording_Medium()
	 * @model
	 * @generated
	 */
	Medium getMedium();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Recording#getMedium <em>Medium</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Medium</em>' attribute.
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Medium
	 * @see #getMedium()
	 * @generated
	 */
	void setMedium(Medium value);

} // Recording

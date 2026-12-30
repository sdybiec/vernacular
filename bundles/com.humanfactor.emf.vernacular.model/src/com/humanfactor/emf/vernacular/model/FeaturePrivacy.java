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
 * A representation of the model object '<em><b>Feature Privacy</b></em>'.
 * <!-- end-user-doc -->
 *
 * <!-- begin-model-doc -->
 * Whether a feature is private.
 * <!-- end-model-doc -->
 *
 * <p>
 * The following features are supported:
 * </p>
 * <ul>
 *   <li>{@link com.humanfactor.emf.vernacular.model.FeaturePrivacy#getPrivate <em>Private</em>}</li>
 * </ul>
 *
 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getFeaturePrivacy()
 * @model
 * @generated
 */
public interface FeaturePrivacy extends FeatureEntry {
	/**
	 * Returns the value of the '<em><b>Private</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * Whether the feature's values are about someone, and stay out of what leaves the application for another purpose, such as a problem report. They are unless this is false. Of a containment reference, everything in the objects it holds is private too.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Private</em>' attribute.
	 * @see #setPrivate(Boolean)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getFeaturePrivacy_Private()
	 * @model
	 * @generated
	 */
	Boolean getPrivate();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.FeaturePrivacy#getPrivate <em>Private</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Private</em>' attribute.
	 * @see #getPrivate()
	 * @generated
	 */
	void setPrivate(Boolean value);

} // FeaturePrivacy

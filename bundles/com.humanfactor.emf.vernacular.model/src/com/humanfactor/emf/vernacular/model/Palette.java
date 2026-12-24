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

import org.eclipse.emf.ecore.EObject;

/**
 * <!-- begin-user-doc -->
 * A representation of the model object '<em><b>Palette</b></em>'.
 * <!-- end-user-doc -->
 *
 * <!-- begin-model-doc -->
 * The application's colors, which its icon designs name.
 * <!-- end-model-doc -->
 *
 * <p>
 * The following features are supported:
 * </p>
 * <ul>
 *   <li>{@link com.humanfactor.emf.vernacular.model.Palette#getColors <em>Colors</em>}</li>
 * </ul>
 *
 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getPalette()
 * @model
 * @generated
 */
public interface Palette extends EObject {
	/**
	 * Returns the value of the '<em><b>Colors</b></em>' containment reference list.
	 * The list contents are of type {@link com.humanfactor.emf.vernacular.model.PaletteColor}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The colors, in the order that generated designs take them.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Colors</em>' containment reference list.
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getPalette_Colors()
	 * @model containment="true"
	 * @generated
	 */
	EList<PaletteColor> getColors();

} // Palette

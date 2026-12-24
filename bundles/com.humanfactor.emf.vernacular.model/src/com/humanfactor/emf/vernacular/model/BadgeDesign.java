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

import org.eclipse.emf.ecore.EObject;

/**
 * <!-- begin-user-doc -->
 * A representation of the model object '<em><b>Badge Design</b></em>'.
 * <!-- end-user-doc -->
 *
 * <!-- begin-model-doc -->
 * A small figure in a corner of an icon.
 * <!-- end-model-doc -->
 *
 * <p>
 * The following features are supported:
 * </p>
 * <ul>
 *   <li>{@link com.humanfactor.emf.vernacular.model.BadgeDesign#getCorner <em>Corner</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.BadgeDesign#getFigure <em>Figure</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.BadgeDesign#getColor <em>Color</em>}</li>
 * </ul>
 *
 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getBadgeDesign()
 * @model
 * @generated
 */
public interface BadgeDesign extends EObject {
	/**
	 * Returns the value of the '<em><b>Corner</b></em>' attribute.
	 * The default value is <code>"topRight"</code>.
	 * The literals are from the enumeration {@link com.humanfactor.emf.vernacular.model.Corner}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * Which corner.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Corner</em>' attribute.
	 * @see com.humanfactor.emf.vernacular.model.Corner
	 * @see #setCorner(Corner)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getBadgeDesign_Corner()
	 * @model default="topRight"
	 * @generated
	 */
	Corner getCorner();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.BadgeDesign#getCorner <em>Corner</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Corner</em>' attribute.
	 * @see com.humanfactor.emf.vernacular.model.Corner
	 * @see #getCorner()
	 * @generated
	 */
	void setCorner(Corner value);

	/**
	 * Returns the value of the '<em><b>Figure</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The figure, as SET/NAME, such as fontawesome/star.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Figure</em>' attribute.
	 * @see #setFigure(String)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getBadgeDesign_Figure()
	 * @model required="true"
	 * @generated
	 */
	String getFigure();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.BadgeDesign#getFigure <em>Figure</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Figure</em>' attribute.
	 * @see #getFigure()
	 * @generated
	 */
	void setFigure(String value);

	/**
	 * Returns the value of the '<em><b>Color</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * Its color: a color of the palette by name, or #rrggbb.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Color</em>' attribute.
	 * @see #setColor(String)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getBadgeDesign_Color()
	 * @model required="true"
	 * @generated
	 */
	String getColor();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.BadgeDesign#getColor <em>Color</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Color</em>' attribute.
	 * @see #getColor()
	 * @generated
	 */
	void setColor(String value);

} // BadgeDesign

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
 * A representation of the model object '<em><b>Shape Design</b></em>'.
 * <!-- end-user-doc -->
 *
 * <!-- begin-model-doc -->
 * The shape of an icon.
 * <!-- end-model-doc -->
 *
 * <p>
 * The following features are supported:
 * </p>
 * <ul>
 *   <li>{@link com.humanfactor.emf.vernacular.model.ShapeDesign#getKind <em>Kind</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.ShapeDesign#getFill <em>Fill</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.ShapeDesign#getTint <em>Tint</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.ShapeDesign#getGradient <em>Gradient</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.ShapeDesign#getStroke <em>Stroke</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.ShapeDesign#getStrokeWidth <em>Stroke Width</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.ShapeDesign#getCornerRadius <em>Corner Radius</em>}</li>
 * </ul>
 *
 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getShapeDesign()
 * @model
 * @generated
 */
public interface ShapeDesign extends EObject {
	/**
	 * Returns the value of the '<em><b>Kind</b></em>' attribute.
	 * The literals are from the enumeration {@link com.humanfactor.emf.vernacular.model.IconShape}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * Which shape.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Kind</em>' attribute.
	 * @see com.humanfactor.emf.vernacular.model.IconShape
	 * @see #setKind(IconShape)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getShapeDesign_Kind()
	 * @model
	 * @generated
	 */
	IconShape getKind();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.ShapeDesign#getKind <em>Kind</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Kind</em>' attribute.
	 * @see com.humanfactor.emf.vernacular.model.IconShape
	 * @see #getKind()
	 * @generated
	 */
	void setKind(IconShape value);

	/**
	 * Returns the value of the '<em><b>Fill</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * Its color: a color of the palette by name, or #rrggbb.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Fill</em>' attribute.
	 * @see #setFill(String)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getShapeDesign_Fill()
	 * @model required="true"
	 * @generated
	 */
	String getFill();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.ShapeDesign#getFill <em>Fill</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Fill</em>' attribute.
	 * @see #getFill()
	 * @generated
	 */
	void setFill(String value);

	/**
	 * Returns the value of the '<em><b>Tint</b></em>' attribute.
	 * The default value is <code>"0"</code>.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * How much lighter (up to 1) or darker (down to -1) than the fill the shape is, so related icons can share a color.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Tint</em>' attribute.
	 * @see #setTint(double)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getShapeDesign_Tint()
	 * @model default="0"
	 * @generated
	 */
	double getTint();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.ShapeDesign#getTint <em>Tint</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Tint</em>' attribute.
	 * @see #getTint()
	 * @generated
	 */
	void setTint(double value);

	/**
	 * Returns the value of the '<em><b>Gradient</b></em>' attribute.
	 * The default value is <code>"0.2"</code>.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * How much lighter the top and darker the bottom is than the middle, from 0 for a plain color to 1.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Gradient</em>' attribute.
	 * @see #setGradient(double)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getShapeDesign_Gradient()
	 * @model default="0.2"
	 * @generated
	 */
	double getGradient();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.ShapeDesign#getGradient <em>Gradient</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Gradient</em>' attribute.
	 * @see #getGradient()
	 * @generated
	 */
	void setGradient(double value);

	/**
	 * Returns the value of the '<em><b>Stroke</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The color of its outline: a color of the palette by name, or #rrggbb. A darker fill when unset.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Stroke</em>' attribute.
	 * @see #setStroke(String)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getShapeDesign_Stroke()
	 * @model
	 * @generated
	 */
	String getStroke();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.ShapeDesign#getStroke <em>Stroke</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Stroke</em>' attribute.
	 * @see #getStroke()
	 * @generated
	 */
	void setStroke(String value);

	/**
	 * Returns the value of the '<em><b>Stroke Width</b></em>' attribute.
	 * The default value is <code>"5"</code>.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The width of its outline, as a percentage of the icon.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Stroke Width</em>' attribute.
	 * @see #setStrokeWidth(double)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getShapeDesign_StrokeWidth()
	 * @model default="5"
	 * @generated
	 */
	double getStrokeWidth();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.ShapeDesign#getStrokeWidth <em>Stroke Width</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Stroke Width</em>' attribute.
	 * @see #getStrokeWidth()
	 * @generated
	 */
	void setStrokeWidth(double value);

	/**
	 * Returns the value of the '<em><b>Corner Radius</b></em>' attribute.
	 * The default value is <code>"5"</code>.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * How round the corners of a square are, as a percentage of the icon.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Corner Radius</em>' attribute.
	 * @see #setCornerRadius(double)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getShapeDesign_CornerRadius()
	 * @model default="5"
	 * @generated
	 */
	double getCornerRadius();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.ShapeDesign#getCornerRadius <em>Corner Radius</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Corner Radius</em>' attribute.
	 * @see #getCornerRadius()
	 * @generated
	 */
	void setCornerRadius(double value);

} // ShapeDesign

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
 * A representation of the model object '<em><b>Figure Design</b></em>'.
 * <!-- end-user-doc -->
 *
 * <!-- begin-model-doc -->
 * What an icon shows: letters, or a figure from a set.
 * <!-- end-model-doc -->
 *
 * <p>
 * The following features are supported:
 * </p>
 * <ul>
 *   <li>{@link com.humanfactor.emf.vernacular.model.FigureDesign#getText <em>Text</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.FigureDesign#getFont <em>Font</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.FigureDesign#getFigure <em>Figure</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.FigureDesign#getColor <em>Color</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.FigureDesign#getScale <em>Scale</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.FigureDesign#getOffsetX <em>Offset X</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.FigureDesign#getOffsetY <em>Offset Y</em>}</li>
 * </ul>
 *
 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getFigureDesign()
 * @model
 * @generated
 */
public interface FigureDesign extends EObject {
	/**
	 * Returns the value of the '<em><b>Text</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * One or two letters or digits.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Text</em>' attribute.
	 * @see #setText(String)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getFigureDesign_Text()
	 * @model
	 * @generated
	 */
	String getText();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.FigureDesign#getText <em>Text</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Text</em>' attribute.
	 * @see #getText()
	 * @generated
	 */
	void setText(String value);

	/**
	 * Returns the value of the '<em><b>Font</b></em>' attribute.
	 * The literals are from the enumeration {@link com.humanfactor.emf.vernacular.model.FigureFont}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * What the letters look like.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Font</em>' attribute.
	 * @see com.humanfactor.emf.vernacular.model.FigureFont
	 * @see #setFont(FigureFont)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getFigureDesign_Font()
	 * @model
	 * @generated
	 */
	FigureFont getFont();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.FigureDesign#getFont <em>Font</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Font</em>' attribute.
	 * @see com.humanfactor.emf.vernacular.model.FigureFont
	 * @see #getFont()
	 * @generated
	 */
	void setFont(FigureFont value);

	/**
	 * Returns the value of the '<em><b>Figure</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * A figure instead of letters, as SET/NAME, such as fontawesome/book.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Figure</em>' attribute.
	 * @see #setFigure(String)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getFigureDesign_Figure()
	 * @model
	 * @generated
	 */
	String getFigure();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.FigureDesign#getFigure <em>Figure</em>}' attribute.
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
	 * Its color: a color of the palette by name, or #rrggbb. When unset, white, or black on a light shape.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Color</em>' attribute.
	 * @see #setColor(String)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getFigureDesign_Color()
	 * @model
	 * @generated
	 */
	String getColor();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.FigureDesign#getColor <em>Color</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Color</em>' attribute.
	 * @see #getColor()
	 * @generated
	 */
	void setColor(String value);

	/**
	 * Returns the value of the '<em><b>Scale</b></em>' attribute.
	 * The default value is <code>"1"</code>.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * How large it is, compared with the size that fits its shape.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Scale</em>' attribute.
	 * @see #setScale(double)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getFigureDesign_Scale()
	 * @model default="1"
	 * @generated
	 */
	double getScale();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.FigureDesign#getScale <em>Scale</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Scale</em>' attribute.
	 * @see #getScale()
	 * @generated
	 */
	void setScale(double value);

	/**
	 * Returns the value of the '<em><b>Offset X</b></em>' attribute.
	 * The default value is <code>"0"</code>.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * How far right of the middle it is, as a percentage of the icon.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Offset X</em>' attribute.
	 * @see #setOffsetX(double)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getFigureDesign_OffsetX()
	 * @model default="0"
	 * @generated
	 */
	double getOffsetX();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.FigureDesign#getOffsetX <em>Offset X</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Offset X</em>' attribute.
	 * @see #getOffsetX()
	 * @generated
	 */
	void setOffsetX(double value);

	/**
	 * Returns the value of the '<em><b>Offset Y</b></em>' attribute.
	 * The default value is <code>"0"</code>.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * How far below the middle it is, as a percentage of the icon.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Offset Y</em>' attribute.
	 * @see #setOffsetY(double)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getFigureDesign_OffsetY()
	 * @model default="0"
	 * @generated
	 */
	double getOffsetY();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.FigureDesign#getOffsetY <em>Offset Y</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Offset Y</em>' attribute.
	 * @see #getOffsetY()
	 * @generated
	 */
	void setOffsetY(double value);

} // FigureDesign

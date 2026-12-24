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
 * A representation of the model object '<em><b>Icon Design</b></em>'.
 * <!-- end-user-doc -->
 *
 * <!-- begin-model-doc -->
 * How an icon is drawn: a figure on a shape, with badges in its corners. The image is made from it, as SVG.
 * <!-- end-model-doc -->
 *
 * <p>
 * The following features are supported:
 * </p>
 * <ul>
 *   <li>{@link com.humanfactor.emf.vernacular.model.IconDesign#isGenerated <em>Generated</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.IconDesign#getMargin <em>Margin</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.IconDesign#getShape <em>Shape</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.IconDesign#getFigure <em>Figure</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.IconDesign#getBadges <em>Badges</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.IconDesign#getLibrary <em>Library</em>}</li>
 * </ul>
 *
 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getIconDesign()
 * @model
 * @generated
 */
public interface IconDesign extends EObject {
	/**
	 * Returns the value of the '<em><b>Generated</b></em>' attribute.
	 * The default value is <code>"false"</code>.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * Whether the design was generated and nobody has changed it since. Generating again changes only these.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Generated</em>' attribute.
	 * @see #setGenerated(boolean)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getIconDesign_Generated()
	 * @model default="false"
	 * @generated
	 */
	boolean isGenerated();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.IconDesign#isGenerated <em>Generated</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Generated</em>' attribute.
	 * @see #isGenerated()
	 * @generated
	 */
	void setGenerated(boolean value);

	/**
	 * Returns the value of the '<em><b>Margin</b></em>' attribute.
	 * The default value is <code>"6.25"</code>.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The space around the shape, as a percentage of the icon.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Margin</em>' attribute.
	 * @see #setMargin(double)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getIconDesign_Margin()
	 * @model default="6.25"
	 * @generated
	 */
	double getMargin();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.IconDesign#getMargin <em>Margin</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Margin</em>' attribute.
	 * @see #getMargin()
	 * @generated
	 */
	void setMargin(double value);

	/**
	 * Returns the value of the '<em><b>Shape</b></em>' containment reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The shape behind the figure; none for a figure alone.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Shape</em>' containment reference.
	 * @see #setShape(ShapeDesign)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getIconDesign_Shape()
	 * @model containment="true"
	 * @generated
	 */
	ShapeDesign getShape();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.IconDesign#getShape <em>Shape</em>}' containment reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Shape</em>' containment reference.
	 * @see #getShape()
	 * @generated
	 */
	void setShape(ShapeDesign value);

	/**
	 * Returns the value of the '<em><b>Figure</b></em>' containment reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The letters or picture on the shape.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Figure</em>' containment reference.
	 * @see #setFigure(FigureDesign)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getIconDesign_Figure()
	 * @model containment="true"
	 * @generated
	 */
	FigureDesign getFigure();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.IconDesign#getFigure <em>Figure</em>}' containment reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Figure</em>' containment reference.
	 * @see #getFigure()
	 * @generated
	 */
	void setFigure(FigureDesign value);

	/**
	 * Returns the value of the '<em><b>Badges</b></em>' containment reference list.
	 * The list contents are of type {@link com.humanfactor.emf.vernacular.model.BadgeDesign}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * Small figures in the corners, which are always there; a decorator depends on a condition.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Badges</em>' containment reference list.
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getIconDesign_Badges()
	 * @model containment="true"
	 * @generated
	 */
	EList<BadgeDesign> getBadges();

	/**
	 * Returns the value of the '<em><b>Library</b></em>' containment reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * Where the image comes from, when it is a copy of an icon in a library instead of made from a shape and a figure.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Library</em>' containment reference.
	 * @see #setLibrary(LibraryIcon)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getIconDesign_Library()
	 * @model containment="true"
	 * @generated
	 */
	LibraryIcon getLibrary();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.IconDesign#getLibrary <em>Library</em>}' containment reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Library</em>' containment reference.
	 * @see #getLibrary()
	 * @generated
	 */
	void setLibrary(LibraryIcon value);

} // IconDesign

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
 * A representation of the model object '<em><b>Column</b></em>'.
 * <!-- end-user-doc -->
 *
 * <p>
 * The following features are supported:
 * </p>
 * <ul>
 *   <li>{@link com.humanfactor.emf.vernacular.model.Column#getWidth <em>Width</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.Column#getAlignment <em>Alignment</em>}</li>
 * </ul>
 *
 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getColumn()
 * @model abstract="true"
 * @generated
 */
public interface Column extends EObject {

	/**
	 * Returns the value of the '<em><b>Width</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * How wide the column is at first, in pixels, or 0 for the usual width. A width that the user gives it comes first.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Width</em>' attribute.
	 * @see #setWidth(int)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getColumn_Width()
	 * @model
	 * @generated
	 */
	int getWidth();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.Column#getWidth <em>Width</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Width</em>' attribute.
	 * @see #getWidth()
	 * @generated
	 */
	void setWidth(int value);

	/**
	 * Returns the value of the '<em><b>Alignment</b></em>' attribute.
	 * The literals are from the enumeration {@link com.humanfactor.emf.vernacular.model.ColumnAlignment}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * How the column's header and cells are aligned. The first column of a tree-table holds the tree and stays left-aligned.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Alignment</em>' attribute.
	 * @see com.humanfactor.emf.vernacular.model.ColumnAlignment
	 * @see #setAlignment(ColumnAlignment)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getColumn_Alignment()
	 * @model
	 * @generated
	 */
	ColumnAlignment getAlignment();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.Column#getAlignment <em>Alignment</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Alignment</em>' attribute.
	 * @see com.humanfactor.emf.vernacular.model.ColumnAlignment
	 * @see #getAlignment()
	 * @generated
	 */
	void setAlignment(ColumnAlignment value);
} // Column

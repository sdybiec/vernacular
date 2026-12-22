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
 * A representation of the model object '<em><b>Class Tables</b></em>'.
 * <!-- end-user-doc -->
 *
 * <!-- begin-model-doc -->
 * How a class's objects are listed in tables, and what is below them in tree-tables.
 * <!-- end-model-doc -->
 *
 * <p>
 * The following features are supported:
 * </p>
 * <ul>
 *   <li>{@link com.humanfactor.emf.vernacular.model.ClassTables#getColumns <em>Columns</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.ClassTables#getTreeColumns <em>Tree Columns</em>}</li>
 * </ul>
 *
 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getClassTables()
 * @model
 * @generated
 */
public interface ClassTables extends ClassEntry {
	/**
	 * Returns the value of the '<em><b>Columns</b></em>' containment reference list.
	 * The list contents are of type {@link com.humanfactor.emf.vernacular.model.Column}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the value of the '<em>Columns</em>' containment reference list.
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getClassTables_Columns()
	 * @model containment="true"
	 * @generated
	 */
	EList<Column> getColumns();

	/**
	 * Returns the value of the '<em><b>Tree Columns</b></em>' containment reference list.
	 * The list contents are of type {@link com.humanfactor.emf.vernacular.model.Column}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the value of the '<em>Tree Columns</em>' containment reference list.
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getClassTables_TreeColumns()
	 * @model containment="true"
	 * @generated
	 */
	EList<Column> getTreeColumns();

} // ClassTables

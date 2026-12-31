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
 * A representation of the model object '<em><b>Grouping</b></em>'.
 * <!-- end-user-doc -->
 *
 * <!-- begin-model-doc -->
 * Whether a many-valued containment reference's values are shown under a group node.
 * <!-- end-model-doc -->
 *
 * <p>
 * The following features are supported:
 * </p>
 * <ul>
 *   <li>{@link com.humanfactor.emf.vernacular.model.Grouping#isGrouped <em>Grouped</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.Grouping#getLabel <em>Label</em>}</li>
 * </ul>
 *
 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getGrouping()
 * @model
 * @generated
 */
public interface Grouping extends EObject {
	/**
	 * Returns the value of the '<em><b>Grouped</b></em>' attribute.
	 * The default value is <code>"true"</code>.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the value of the '<em>Grouped</em>' attribute.
	 * @see #setGrouped(boolean)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getGrouping_Grouped()
	 * @model default="true"
	 * @generated
	 */
	boolean isGrouped();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.Grouping#isGrouped <em>Grouped</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Grouped</em>' attribute.
	 * @see #isGrouped()
	 * @generated
	 */
	void setGrouped(boolean value);

	/**
	 * Returns the value of the '<em><b>Label</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The group node's name, or a label template on its owner, such as Books ({books#}); the reference's name when unset. Text starting with % is a key looked up in the properties file beside the Vernacular model file.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Label</em>' attribute.
	 * @see #setLabel(String)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getGrouping_Label()
	 * @model
	 * @generated
	 */
	String getLabel();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.Grouping#getLabel <em>Label</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Label</em>' attribute.
	 * @see #getLabel()
	 * @generated
	 */
	void setLabel(String value);

} // Grouping

/**
 * Copyright (c) 2026 Vernacular contributors.
 * 
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0.
 * 
 * SPDX-License-Identifier: EPL-2.0
 */
package org.vernacular.model;


/**
 * <!-- begin-user-doc -->
 * A representation of the model object '<em><b>Classified Partitions</b></em>'.
 * <!-- end-user-doc -->
 *
 * <p>
 * The following features are supported:
 * </p>
 * <ul>
 *   <li>{@link org.vernacular.model.ClassifiedPartitions#getClassifier <em>Classifier</em>}</li>
 * </ul>
 *
 * @see org.vernacular.model.VernacularPackage#getClassifiedPartitions()
 * @model
 * @generated
 */
public interface ClassifiedPartitions extends Partitioning {
	/**
	 * Returns the value of the '<em><b>Classifier</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the value of the '<em>Classifier</em>' attribute.
	 * @see #setClassifier(String)
	 * @see org.vernacular.model.VernacularPackage#getClassifiedPartitions_Classifier()
	 * @model required="true"
	 * @generated
	 */
	String getClassifier();

	/**
	 * Sets the value of the '{@link org.vernacular.model.ClassifiedPartitions#getClassifier <em>Classifier</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Classifier</em>' attribute.
	 * @see #getClassifier()
	 * @generated
	 */
	void setClassifier(String value);

} // ClassifiedPartitions

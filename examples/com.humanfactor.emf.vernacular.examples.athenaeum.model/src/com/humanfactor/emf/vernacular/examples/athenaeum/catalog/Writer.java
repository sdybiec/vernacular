/**
 * Copyright (c) 2026 Vernacular contributors.
 * 
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0.
 * 
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.examples.athenaeum.catalog;

import com.humanfactor.emf.vernacular.examples.athenaeum.people.Person;

import org.eclipse.emf.common.util.EList;

/**
 * <!-- begin-user-doc -->
 * A representation of the model object '<em><b>Writer</b></em>'.
 * <!-- end-user-doc -->
 *
 * <!-- begin-model-doc -->
 * Somebody who wrote a work in the catalog.
 * <!-- end-model-doc -->
 *
 * <p>
 * The following features are supported:
 * </p>
 * <ul>
 *   <li>{@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Writer#getBorn <em>Born</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Writer#getDied <em>Died</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Writer#getWorks <em>Works</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Writer#getWorkCount <em>Work Count</em>}</li>
 * </ul>
 *
 * @see com.humanfactor.emf.vernacular.examples.athenaeum.catalog.CatalogPackage#getWriter()
 * @model
 * @generated
 */
public interface Writer extends Person {
	/**
	 * Returns the value of the '<em><b>Born</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The year of birth. 0 if it isn't known.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Born</em>' attribute.
	 * @see #setBorn(int)
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.catalog.CatalogPackage#getWriter_Born()
	 * @model
	 * @generated
	 */
	int getBorn();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Writer#getBorn <em>Born</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Born</em>' attribute.
	 * @see #getBorn()
	 * @generated
	 */
	void setBorn(int value);

	/**
	 * Returns the value of the '<em><b>Died</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The year of death. 0 if the writer is alive or it isn't known.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Died</em>' attribute.
	 * @see #setDied(int)
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.catalog.CatalogPackage#getWriter_Died()
	 * @model
	 * @generated
	 */
	int getDied();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Writer#getDied <em>Died</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Died</em>' attribute.
	 * @see #getDied()
	 * @generated
	 */
	void setDied(int value);

	/**
	 * Returns the value of the '<em><b>Works</b></em>' reference list.
	 * The list contents are of type {@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Work}.
	 * It is bidirectional and its opposite is '{@link com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Work#getWriter <em>Writer</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * What the writer wrote. Choosing a work's writer changes it.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Works</em>' reference list.
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.catalog.CatalogPackage#getWriter_Works()
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Work#getWriter
	 * @model opposite="writer" transient="true" changeable="false"
	 * @generated
	 */
	EList<Work> getWorks();

	/**
	 * Returns the value of the '<em><b>Work Count</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * How many works the catalog has by the writer.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Work Count</em>' attribute.
	 * @see com.humanfactor.emf.vernacular.examples.athenaeum.catalog.CatalogPackage#getWriter_WorkCount()
	 * @model transient="true" changeable="false" volatile="true" derived="true"
	 *        annotation="http://www.humanfactor.com/vernacular/model dependsOn='works'"
	 * @generated
	 */
	int getWorkCount();

} // Writer

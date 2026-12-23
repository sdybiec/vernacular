/**
 * Copyright (c) 2026 Vernacular contributors.
 * 
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0.
 * 
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.workbench.design;

import com.humanfactor.emf.vernacular.model.PreferenceSettings;
import com.humanfactor.emf.vernacular.model.VernacularModel;

import org.eclipse.emf.common.util.EList;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;

/**
 * <!-- begin-user-doc -->
 * A representation of the model object '<em><b>Application</b></em>'.
 * <!-- end-user-doc -->
 *
 * <!-- begin-model-doc -->
 * An application being designed: the package its Vernacular model file describes, and the other packages of its model, each with a file of its own.
 * <!-- end-model-doc -->
 *
 * <p>
 * The following features are supported:
 * </p>
 * <ul>
 *   <li>{@link com.humanfactor.emf.vernacular.workbench.design.Application#getPackages <em>Packages</em>}</li>
 * </ul>
 *
 * @see com.humanfactor.emf.vernacular.workbench.design.DesignPackage#getApplication()
 * @model
 * @generated
 */
public interface Application extends DomainPackage {
	/**
	 * Returns the value of the '<em><b>Packages</b></em>' containment reference list.
	 * The list contents are of type {@link com.humanfactor.emf.vernacular.workbench.design.DomainPackage}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The model's other packages: those nested in the same Ecore file, and those its classes refer to or extend in others.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Packages</em>' containment reference list.
	 * @see com.humanfactor.emf.vernacular.workbench.design.DesignPackage#getApplication_Packages()
	 * @model containment="true" changeable="false"
	 * @generated
	 */
	EList<DomainPackage> getPackages();

} // Application

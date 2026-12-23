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
 * An application being designed: the model it presents and what its Vernacular model file says about each part of it. These design-time objects are computed from the two and never saved.
 * <!-- end-model-doc -->
 *
 * <p>
 * The following features are supported:
 * </p>
 * <ul>
 *   <li>{@link com.humanfactor.emf.vernacular.workbench.design.Application#getName <em>Name</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.workbench.design.Application#getDescribed <em>Described</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.workbench.design.Application#getFile <em>File</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.workbench.design.Application#getTypes <em>Types</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.workbench.design.Application#getPreferences <em>Preferences</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.workbench.design.Application#getUnresolved <em>Unresolved</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.workbench.design.Application#getIndex <em>Index</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.workbench.design.Application#getInheritable <em>Inheritable</em>}</li>
 * </ul>
 *
 * @see com.humanfactor.emf.vernacular.workbench.design.DesignPackage#getApplication()
 * @model
 * @generated
 */
public interface Application extends EObject {
	/**
	 * Returns the value of the '<em><b>Name</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The name of the application's model.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Name</em>' attribute.
	 * @see #setName(String)
	 * @see com.humanfactor.emf.vernacular.workbench.design.DesignPackage#getApplication_Name()
	 * @model transient="true" volatile="true" derived="true"
	 *        annotation="http://www.humanfactor.com/vernacular/behavior"
	 * @generated
	 */
	String getName();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.workbench.design.Application#getName <em>Name</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Name</em>' attribute.
	 * @see #getName()
	 * @generated
	 */
	void setName(String value);

	/**
	 * Returns the value of the '<em><b>Described</b></em>' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The package the file describes.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Described</em>' reference.
	 * @see #setDescribed(EPackage)
	 * @see com.humanfactor.emf.vernacular.workbench.design.DesignPackage#getApplication_Described()
	 * @model resolveProxies="false" transient="true"
	 * @generated
	 */
	EPackage getDescribed();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.workbench.design.Application#getDescribed <em>Described</em>}' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Described</em>' reference.
	 * @see #getDescribed()
	 * @generated
	 */
	void setDescribed(EPackage value);

	/**
	 * Returns the value of the '<em><b>File</b></em>' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The Vernacular model file being edited.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>File</em>' reference.
	 * @see #setFile(VernacularModel)
	 * @see com.humanfactor.emf.vernacular.workbench.design.DesignPackage#getApplication_File()
	 * @model resolveProxies="false" transient="true"
	 * @generated
	 */
	VernacularModel getFile();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.workbench.design.Application#getFile <em>File</em>}' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>File</em>' reference.
	 * @see #getFile()
	 * @generated
	 */
	void setFile(VernacularModel value);

	/**
	 * Returns the value of the '<em><b>Types</b></em>' containment reference list.
	 * The list contents are of type {@link com.humanfactor.emf.vernacular.workbench.design.DomainType}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The classes and enumerations of the model, in its order, customized or not.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Types</em>' containment reference list.
	 * @see com.humanfactor.emf.vernacular.workbench.design.DesignPackage#getApplication_Types()
	 * @model containment="true" changeable="false"
	 * @generated
	 */
	EList<DomainType> getTypes();

	/**
	 * Returns the value of the '<em><b>Preferences</b></em>' reference list.
	 * The list contents are of type {@link com.humanfactor.emf.vernacular.model.PreferenceSettings}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The application's preferences.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Preferences</em>' reference list.
	 * @see com.humanfactor.emf.vernacular.workbench.design.DesignPackage#getApplication_Preferences()
	 * @model resolveProxies="false" transient="true" volatile="true" derived="true"
	 *        annotation="http://www.humanfactor.com/vernacular/behavior"
	 * @generated
	 */
	EList<PreferenceSettings> getPreferences();

	/**
	 * Returns the value of the '<em><b>Unresolved</b></em>' reference list.
	 * The list contents are of type {@link org.eclipse.emf.ecore.EObject}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The entries for classes and enumerations that the model doesn't have, such as after one is renamed.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Unresolved</em>' reference list.
	 * @see com.humanfactor.emf.vernacular.workbench.design.DesignPackage#getApplication_Unresolved()
	 * @model resolveProxies="false" transient="true" volatile="true" derived="true"
	 *        annotation="http://www.humanfactor.com/vernacular/behavior"
	 * @generated
	 */
	EList<EObject> getUnresolved();

	/**
	 * Returns the value of the '<em><b>Index</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The entries by the class, feature or enumeration they name, which the design-time objects look theirs up in. For the behavior only.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Index</em>' attribute.
	 * @see #setIndex(Object)
	 * @see com.humanfactor.emf.vernacular.workbench.design.DesignPackage#getApplication_Index()
	 * @model transient="true" volatile="true" derived="true"
	 *        annotation="http://www.humanfactor.com/vernacular/behavior"
	 * @generated
	 */
	Object getIndex();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.workbench.design.Application#getIndex <em>Index</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Index</em>' attribute.
	 * @see #getIndex()
	 * @generated
	 */
	void setIndex(Object value);

	/**
	 * Returns the value of the '<em><b>Inheritable</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The settings that subclasses take over, by class. For the behavior only.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Inheritable</em>' attribute.
	 * @see #setInheritable(Object)
	 * @see com.humanfactor.emf.vernacular.workbench.design.DesignPackage#getApplication_Inheritable()
	 * @model transient="true" volatile="true" derived="true"
	 *        annotation="http://www.humanfactor.com/vernacular/behavior"
	 * @generated
	 */
	Object getInheritable();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.workbench.design.Application#getInheritable <em>Inheritable</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Inheritable</em>' attribute.
	 * @see #getInheritable()
	 * @generated
	 */
	void setInheritable(Object value);

} // Application

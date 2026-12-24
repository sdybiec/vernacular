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
 * A representation of the model object '<em><b>Class Icons</b></em>'.
 * <!-- end-user-doc -->
 *
 * <!-- begin-model-doc -->
 * What a class's objects look like.
 * <!-- end-model-doc -->
 *
 * <p>
 * The following features are supported:
 * </p>
 * <ul>
 *   <li>{@link com.humanfactor.emf.vernacular.model.ClassIcons#getImage <em>Image</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.ClassIcons#getDecorators <em>Decorators</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.ClassIcons#getIcon <em>Icon</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.ClassIcons#getFeatures <em>Features</em>}</li>
 * </ul>
 *
 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getClassIcons()
 * @model
 * @generated
 */
public interface ClassIcons extends ClassEntry {
	/**
	 * Returns the value of the '<em><b>Image</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The icon for the class and its subclasses, as a path relative to the Vernacular model file or a URI.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Image</em>' attribute.
	 * @see #setImage(String)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getClassIcons_Image()
	 * @model
	 * @generated
	 */
	String getImage();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.ClassIcons#getImage <em>Image</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Image</em>' attribute.
	 * @see #getImage()
	 * @generated
	 */
	void setImage(String value);

	/**
	 * Returns the value of the '<em><b>Decorators</b></em>' containment reference list.
	 * The list contents are of type {@link com.humanfactor.emf.vernacular.model.DecoratorSettings}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * Images drawn in a corner of the icon of the class and its subclasses while a condition holds; the subclasses add their own.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Decorators</em>' containment reference list.
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getClassIcons_Decorators()
	 * @model containment="true"
	 * @generated
	 */
	EList<DecoratorSettings> getDecorators();

	/**
	 * Returns the value of the '<em><b>Icon</b></em>' containment reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The design that the image is made from. An image without one was made elsewhere.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Icon</em>' containment reference.
	 * @see #setIcon(IconDesign)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getClassIcons_Icon()
	 * @model containment="true"
	 * @generated
	 */
	IconDesign getIcon();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.ClassIcons#getIcon <em>Icon</em>}' containment reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Icon</em>' containment reference.
	 * @see #getIcon()
	 * @generated
	 */
	void setIcon(IconDesign value);

	/**
	 * Returns the value of the '<em><b>Features</b></em>' containment reference list.
	 * The list contents are of type {@link com.humanfactor.emf.vernacular.model.FeatureIcons}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * What the group and partition nodes of the class's references look like.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Features</em>' containment reference list.
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getClassIcons_Features()
	 * @model containment="true"
	 * @generated
	 */
	EList<FeatureIcons> getFeatures();

} // ClassIcons

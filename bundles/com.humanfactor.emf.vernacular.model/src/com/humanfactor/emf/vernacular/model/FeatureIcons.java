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
 * A representation of the model object '<em><b>Feature Icons</b></em>'.
 * <!-- end-user-doc -->
 *
 * <!-- begin-model-doc -->
 * What the nodes that hold a many-valued containment reference's values look like in the navigator.
 * <!-- end-model-doc -->
 *
 * <p>
 * The following features are supported:
 * </p>
 * <ul>
 *   <li>{@link com.humanfactor.emf.vernacular.model.FeatureIcons#getImage <em>Image</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.FeatureIcons#getIcon <em>Icon</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.FeatureIcons#getPartitionImage <em>Partition Image</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.FeatureIcons#getPartitionIcon <em>Partition Icon</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.FeatureIcons#getDecorators <em>Decorators</em>}</li>
 * </ul>
 *
 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getFeatureIcons()
 * @model
 * @generated
 */
public interface FeatureIcons extends FeatureEntry {
	/**
	 * Returns the value of the '<em><b>Image</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The icon of the reference's group node, as a path relative to the Vernacular model file or a URI.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Image</em>' attribute.
	 * @see #setImage(String)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getFeatureIcons_Image()
	 * @model
	 * @generated
	 */
	String getImage();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.FeatureIcons#getImage <em>Image</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Image</em>' attribute.
	 * @see #getImage()
	 * @generated
	 */
	void setImage(String value);

	/**
	 * Returns the value of the '<em><b>Icon</b></em>' containment reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The design that the image is made from. An image without one was made elsewhere.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Icon</em>' containment reference.
	 * @see #setIcon(IconDesign)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getFeatureIcons_Icon()
	 * @model containment="true"
	 * @generated
	 */
	IconDesign getIcon();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.FeatureIcons#getIcon <em>Icon</em>}' containment reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Icon</em>' containment reference.
	 * @see #getIcon()
	 * @generated
	 */
	void setIcon(IconDesign value);

	/**
	 * Returns the value of the '<em><b>Partition Image</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The icon of the partitions the reference's values are split into, as a path relative to the Vernacular model file or a URI.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Partition Image</em>' attribute.
	 * @see #setPartitionImage(String)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getFeatureIcons_PartitionImage()
	 * @model
	 * @generated
	 */
	String getPartitionImage();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.FeatureIcons#getPartitionImage <em>Partition Image</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Partition Image</em>' attribute.
	 * @see #getPartitionImage()
	 * @generated
	 */
	void setPartitionImage(String value);

	/**
	 * Returns the value of the '<em><b>Partition Icon</b></em>' containment reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The design that the partitions' image is made from. An image without one was made elsewhere.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Partition Icon</em>' containment reference.
	 * @see #setPartitionIcon(IconDesign)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getFeatureIcons_PartitionIcon()
	 * @model containment="true"
	 * @generated
	 */
	IconDesign getPartitionIcon();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.FeatureIcons#getPartitionIcon <em>Partition Icon</em>}' containment reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Partition Icon</em>' containment reference.
	 * @see #getPartitionIcon()
	 * @generated
	 */
	void setPartitionIcon(IconDesign value);

	/**
	 * Returns the value of the '<em><b>Decorators</b></em>' containment reference list.
	 * The list contents are of type {@link com.humanfactor.emf.vernacular.model.DecoratorSettings}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * Images drawn in a corner of the reference's group node while a condition on the object that has the reference holds.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Decorators</em>' containment reference list.
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getFeatureIcons_Decorators()
	 * @model containment="true"
	 * @generated
	 */
	EList<DecoratorSettings> getDecorators();

} // FeatureIcons

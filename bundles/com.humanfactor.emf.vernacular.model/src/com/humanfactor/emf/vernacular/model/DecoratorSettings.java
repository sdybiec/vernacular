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
 * A representation of the model object '<em><b>Decorator Settings</b></em>'.
 * <!-- end-user-doc -->
 *
 * <!-- begin-model-doc -->
 * An image drawn in a corner of an icon while a condition holds. Of the decorators whose conditions hold, the one with the highest priority is drawn in each corner.
 * <!-- end-model-doc -->
 *
 * <p>
 * The following features are supported:
 * </p>
 * <ul>
 *   <li>{@link com.humanfactor.emf.vernacular.model.DecoratorSettings#getCondition <em>Condition</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.DecoratorSettings#getImage <em>Image</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.DecoratorSettings#getCorner <em>Corner</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.DecoratorSettings#getPriority <em>Priority</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.DecoratorSettings#getIcon <em>Icon</em>}</li>
 * </ul>
 *
 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getDecoratorSettings()
 * @model
 * @generated
 */
public interface DecoratorSettings extends EObject {
	/**
	 * Returns the value of the '<em><b>Condition</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * When the image is drawn: PATH (a boolean is true or a value is set), no PATH, PATH = LITERAL, or any PATH: CONDITION.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Condition</em>' attribute.
	 * @see #setCondition(String)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getDecoratorSettings_Condition()
	 * @model required="true"
	 * @generated
	 */
	String getCondition();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.DecoratorSettings#getCondition <em>Condition</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Condition</em>' attribute.
	 * @see #getCondition()
	 * @generated
	 */
	void setCondition(String value);

	/**
	 * Returns the value of the '<em><b>Image</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The image, as a path relative to the Vernacular model file or a URI.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Image</em>' attribute.
	 * @see #setImage(String)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getDecoratorSettings_Image()
	 * @model required="true"
	 * @generated
	 */
	String getImage();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.DecoratorSettings#getImage <em>Image</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Image</em>' attribute.
	 * @see #getImage()
	 * @generated
	 */
	void setImage(String value);

	/**
	 * Returns the value of the '<em><b>Corner</b></em>' attribute.
	 * The default value is <code>"topRight"</code>.
	 * The literals are from the enumeration {@link com.humanfactor.emf.vernacular.model.Corner}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the value of the '<em>Corner</em>' attribute.
	 * @see com.humanfactor.emf.vernacular.model.Corner
	 * @see #setCorner(Corner)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getDecoratorSettings_Corner()
	 * @model default="topRight"
	 * @generated
	 */
	Corner getCorner();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.DecoratorSettings#getCorner <em>Corner</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Corner</em>' attribute.
	 * @see com.humanfactor.emf.vernacular.model.Corner
	 * @see #getCorner()
	 * @generated
	 */
	void setCorner(Corner value);

	/**
	 * Returns the value of the '<em><b>Priority</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the value of the '<em>Priority</em>' attribute.
	 * @see #setPriority(int)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getDecoratorSettings_Priority()
	 * @model
	 * @generated
	 */
	int getPriority();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.DecoratorSettings#getPriority <em>Priority</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Priority</em>' attribute.
	 * @see #getPriority()
	 * @generated
	 */
	void setPriority(int value);

	/**
	 * Returns the value of the '<em><b>Icon</b></em>' containment reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The design that the image is made from. An image without one was made elsewhere.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Icon</em>' containment reference.
	 * @see #setIcon(IconDesign)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getDecoratorSettings_Icon()
	 * @model containment="true"
	 * @generated
	 */
	IconDesign getIcon();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.DecoratorSettings#getIcon <em>Icon</em>}' containment reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Icon</em>' containment reference.
	 * @see #getIcon()
	 * @generated
	 */
	void setIcon(IconDesign value);

} // DecoratorSettings

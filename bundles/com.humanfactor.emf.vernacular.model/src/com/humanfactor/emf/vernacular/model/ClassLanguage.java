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
 * A representation of the model object '<em><b>Class Language</b></em>'.
 * <!-- end-user-doc -->
 *
 * <!-- begin-model-doc -->
 * What a class and its features are called: labels, names and descriptions.
 * <!-- end-model-doc -->
 *
 * <p>
 * The following features are supported:
 * </p>
 * <ul>
 *   <li>{@link com.humanfactor.emf.vernacular.model.ClassLanguage#getLabel <em>Label</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.ClassLanguage#getTooltip <em>Tooltip</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.ClassLanguage#getDisplayName <em>Display Name</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.ClassLanguage#getPluralName <em>Plural Name</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.ClassLanguage#getDescription <em>Description</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.ClassLanguage#getFeatures <em>Features</em>}</li>
 * </ul>
 *
 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getClassLanguage()
 * @model
 * @generated
 */
public interface ClassLanguage extends ClassEntry {
	/**
	 * Returns the value of the '<em><b>Label</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The label template for the class and its subclasses. Text starting with % is a key looked up in the properties file beside the Vernacular model file.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Label</em>' attribute.
	 * @see #setLabel(String)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getClassLanguage_Label()
	 * @model
	 * @generated
	 */
	String getLabel();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.ClassLanguage#getLabel <em>Label</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Label</em>' attribute.
	 * @see #getLabel()
	 * @generated
	 */
	void setLabel(String value);

	/**
	 * Returns the value of the '<em><b>Tooltip</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The tooltip template for the class and its subclasses: the text shown when the pointer rests on one of its objects. Text starting with % is a key looked up in the properties file beside the Vernacular model file.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Tooltip</em>' attribute.
	 * @see #setTooltip(String)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getClassLanguage_Tooltip()
	 * @model
	 * @generated
	 */
	String getTooltip();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.ClassLanguage#getTooltip <em>Tooltip</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Tooltip</em>' attribute.
	 * @see #getTooltip()
	 * @generated
	 */
	void setTooltip(String value);

	/**
	 * Returns the value of the '<em><b>Display Name</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The singular name shown for the class, such as in wizards and New Child menus. A name starting with % is a key looked up in the properties file beside the Vernacular model file.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Display Name</em>' attribute.
	 * @see #setDisplayName(String)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getClassLanguage_DisplayName()
	 * @model
	 * @generated
	 */
	String getDisplayName();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.ClassLanguage#getDisplayName <em>Display Name</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Display Name</em>' attribute.
	 * @see #getDisplayName()
	 * @generated
	 */
	void setDisplayName(String value);

	/**
	 * Returns the value of the '<em><b>Plural Name</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The plural name shown for the class, such as on group nodes. A name starting with % is a key looked up in the properties file beside the Vernacular model file.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Plural Name</em>' attribute.
	 * @see #setPluralName(String)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getClassLanguage_PluralName()
	 * @model
	 * @generated
	 */
	String getPluralName();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.ClassLanguage#getPluralName <em>Plural Name</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Plural Name</em>' attribute.
	 * @see #getPluralName()
	 * @generated
	 */
	void setPluralName(String value);

	/**
	 * Returns the value of the '<em><b>Description</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * Help text describing it, shown in wizards and the property sheet. A description starting with % is a key looked up in the properties file beside the Vernacular model file.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Description</em>' attribute.
	 * @see #setDescription(String)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getClassLanguage_Description()
	 * @model
	 * @generated
	 */
	String getDescription();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.ClassLanguage#getDescription <em>Description</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Description</em>' attribute.
	 * @see #getDescription()
	 * @generated
	 */
	void setDescription(String value);

	/**
	 * Returns the value of the '<em><b>Features</b></em>' containment reference list.
	 * The list contents are of type {@link com.humanfactor.emf.vernacular.model.FeatureLanguage}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * What the class's features are called.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Features</em>' containment reference list.
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getClassLanguage_Features()
	 * @model containment="true"
	 * @generated
	 */
	EList<FeatureLanguage> getFeatures();

} // ClassLanguage

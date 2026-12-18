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

import org.eclipse.emf.ecore.EObject;

/**
 * <!-- begin-user-doc -->
 * A representation of the model object '<em><b>Class Settings</b></em>'.
 * <!-- end-user-doc -->
 *
 * <!-- begin-model-doc -->
 * The settings for one class of the described package. A setting left unset leaves the class as declarations elsewhere make it.
 * <!-- end-model-doc -->
 *
 * <p>
 * The following features are supported:
 * </p>
 * <ul>
 *   <li>{@link com.humanfactor.emf.vernacular.model.ClassSettings#getName <em>Name</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.ClassSettings#getLabel <em>Label</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.ClassSettings#getTooltip <em>Tooltip</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.ClassSettings#getImage <em>Image</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.ClassSettings#getDecorators <em>Decorators</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.ClassSettings#getDisplayName <em>Display Name</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.ClassSettings#getPluralName <em>Plural Name</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.ClassSettings#getDescription <em>Description</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.ClassSettings#getHidden <em>Hidden</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.ClassSettings#getFilters <em>Filters</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.ClassSettings#getActions <em>Actions</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.ClassSettings#getGroupReferences <em>Group References</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.ClassSettings#getNavigator <em>Navigator</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.ClassSettings#getColumns <em>Columns</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.ClassSettings#getTreeColumns <em>Tree Columns</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.ClassSettings#getWizard <em>Wizard</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.ClassSettings#getForm <em>Form</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.ClassSettings#getDiagrams <em>Diagrams</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.ClassSettings#getFeatures <em>Features</em>}</li>
 * </ul>
 *
 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getClassSettings()
 * @model
 * @generated
 */
public interface ClassSettings extends EObject {
	/**
	 * Returns the value of the '<em><b>Name</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the value of the '<em>Name</em>' attribute.
	 * @see #setName(String)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getClassSettings_Name()
	 * @model required="true"
	 * @generated
	 */
	String getName();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.ClassSettings#getName <em>Name</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Name</em>' attribute.
	 * @see #getName()
	 * @generated
	 */
	void setName(String value);

	/**
	 * Returns the value of the '<em><b>Label</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The label template for the class and its subclasses.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Label</em>' attribute.
	 * @see #setLabel(String)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getClassSettings_Label()
	 * @model
	 * @generated
	 */
	String getLabel();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.ClassSettings#getLabel <em>Label</em>}' attribute.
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
	 * The tooltip template for the class and its subclasses: the text shown when the pointer rests on one of its objects.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Tooltip</em>' attribute.
	 * @see #setTooltip(String)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getClassSettings_Tooltip()
	 * @model
	 * @generated
	 */
	String getTooltip();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.ClassSettings#getTooltip <em>Tooltip</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Tooltip</em>' attribute.
	 * @see #getTooltip()
	 * @generated
	 */
	void setTooltip(String value);

	/**
	 * Returns the value of the '<em><b>Image</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The icon for the class and its subclasses, as a path relative to the Vernacular model file or a URI.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Image</em>' attribute.
	 * @see #setImage(String)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getClassSettings_Image()
	 * @model
	 * @generated
	 */
	String getImage();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.ClassSettings#getImage <em>Image</em>}' attribute.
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
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getClassSettings_Decorators()
	 * @model containment="true"
	 * @generated
	 */
	EList<DecoratorSettings> getDecorators();

	/**
	 * Returns the value of the '<em><b>Display Name</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The singular name shown for the class, such as in wizards and New Child menus. A name starting with % is a key looked up in the properties file beside the Vernacular model file.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Display Name</em>' attribute.
	 * @see #setDisplayName(String)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getClassSettings_DisplayName()
	 * @model
	 * @generated
	 */
	String getDisplayName();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.ClassSettings#getDisplayName <em>Display Name</em>}' attribute.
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
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getClassSettings_PluralName()
	 * @model
	 * @generated
	 */
	String getPluralName();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.ClassSettings#getPluralName <em>Plural Name</em>}' attribute.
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
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getClassSettings_Description()
	 * @model
	 * @generated
	 */
	String getDescription();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.ClassSettings#getDescription <em>Description</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Description</em>' attribute.
	 * @see #getDescription()
	 * @generated
	 */
	void setDescription(String value);

	/**
	 * Returns the value of the '<em><b>Hidden</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * Whether objects of the class and its subclasses are left out of the navigator. Counts, deletion and the model still see them.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Hidden</em>' attribute.
	 * @see #setHidden(Boolean)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getClassSettings_Hidden()
	 * @model
	 * @generated
	 */
	Boolean getHidden();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.ClassSettings#getHidden <em>Hidden</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Hidden</em>' attribute.
	 * @see #getHidden()
	 * @generated
	 */
	void setHidden(Boolean value);

	/**
	 * Returns the value of the '<em><b>Filters</b></em>' containment reference list.
	 * The list contents are of type {@link com.humanfactor.emf.vernacular.model.FilterSettings}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * Filters the user can switch in the navigator, hiding objects of the class and its subclasses that meet a condition.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Filters</em>' containment reference list.
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getClassSettings_Filters()
	 * @model containment="true"
	 * @generated
	 */
	EList<FilterSettings> getFilters();

	/**
	 * Returns the value of the '<em><b>Actions</b></em>' containment reference list.
	 * The list contents are of type {@link com.humanfactor.emf.vernacular.model.ActionSettings}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * Actions offered in context menus for objects of the class and its subclasses, each setting attributes to fixed values.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Actions</em>' containment reference list.
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getClassSettings_Actions()
	 * @model containment="true"
	 * @generated
	 */
	EList<ActionSettings> getActions();

	/**
	 * Returns the value of the '<em><b>Group References</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * Whether the class groups those of its many-valued containment references that have no grouping of their own.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Group References</em>' attribute.
	 * @see #setGroupReferences(Boolean)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getClassSettings_GroupReferences()
	 * @model
	 * @generated
	 */
	Boolean getGroupReferences();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.ClassSettings#getGroupReferences <em>Group References</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Group References</em>' attribute.
	 * @see #getGroupReferences()
	 * @generated
	 */
	void setGroupReferences(Boolean value);

	/**
	 * Returns the value of the '<em><b>Navigator</b></em>' containment reference list.
	 * The list contents are of type {@link com.humanfactor.emf.vernacular.model.NavigatorTab}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the value of the '<em>Navigator</em>' containment reference list.
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getClassSettings_Navigator()
	 * @model containment="true"
	 * @generated
	 */
	EList<NavigatorTab> getNavigator();

	/**
	 * Returns the value of the '<em><b>Columns</b></em>' containment reference list.
	 * The list contents are of type {@link com.humanfactor.emf.vernacular.model.Column}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the value of the '<em>Columns</em>' containment reference list.
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getClassSettings_Columns()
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
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getClassSettings_TreeColumns()
	 * @model containment="true"
	 * @generated
	 */
	EList<Column> getTreeColumns();

	/**
	 * Returns the value of the '<em><b>Wizard</b></em>' containment reference list.
	 * The list contents are of type {@link com.humanfactor.emf.vernacular.model.WizardPage}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the value of the '<em>Wizard</em>' containment reference list.
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getClassSettings_Wizard()
	 * @model containment="true"
	 * @generated
	 */
	EList<WizardPage> getWizard();

	/**
	 * Returns the value of the '<em><b>Form</b></em>' containment reference list.
	 * The list contents are of type {@link com.humanfactor.emf.vernacular.model.WizardPage}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The pages of the form for an existing object, such as in the Form view, when they should differ from its wizard's. Without them, the form uses the wizard's pages. Inherited by subclasses.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Form</em>' containment reference list.
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getClassSettings_Form()
	 * @model containment="true"
	 * @generated
	 */
	EList<WizardPage> getForm();

	/**
	 * Returns the value of the '<em><b>Diagrams</b></em>' containment reference list.
	 * The list contents are of type {@link com.humanfactor.emf.vernacular.model.DiagramSettings}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The diagrams that objects of the class, and of its subclasses, can be opened as.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Diagrams</em>' containment reference list.
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getClassSettings_Diagrams()
	 * @model containment="true"
	 * @generated
	 */
	EList<DiagramSettings> getDiagrams();

	/**
	 * Returns the value of the '<em><b>Features</b></em>' containment reference list.
	 * The list contents are of type {@link com.humanfactor.emf.vernacular.model.FeatureSettings}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the value of the '<em>Features</em>' containment reference list.
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getClassSettings_Features()
	 * @model containment="true"
	 * @generated
	 */
	EList<FeatureSettings> getFeatures();

} // ClassSettings

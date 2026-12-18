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

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;

/**
 * <!-- begin-user-doc -->
 * The <b>Package</b> for the model.
 * It contains accessors for the meta objects to represent
 * <ul>
 *   <li>each class,</li>
 *   <li>each feature of each class,</li>
 *   <li>each operation of each class,</li>
 *   <li>each enum,</li>
 *   <li>and each data type</li>
 * </ul>
 * <!-- end-user-doc -->
 * <!-- begin-model-doc -->
 * A Vernacular model file: how an application presents a domain model and how users interact with it, kept apart from the model's .ecore. Classes and features are named within the described package, so a new model version only breaks the file if names change.
 * <!-- end-model-doc -->
 * @see com.humanfactor.emf.vernacular.model.VernacularFactory
 * @model kind="package"
 * @generated
 */
public interface VernacularPackage extends EPackage {
	/**
	 * The package name.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	String eNAME = "model";

	/**
	 * The package namespace URI.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	String eNS_URI = "http://www.humanfactor.com/vernacular/file/1.0";

	/**
	 * The package namespace name.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	String eNS_PREFIX = "vernacular";

	/**
	 * The singleton instance of the package.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	VernacularPackage eINSTANCE = com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl.init();

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.model.impl.VernacularModelImpl <em>Model</em>}' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.model.impl.VernacularModelImpl
	 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getVernacularModel()
	 * @generated
	 */
	int VERNACULAR_MODEL = 0;

	/**
	 * The feature id for the '<em><b>Package URI</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int VERNACULAR_MODEL__PACKAGE_URI = 0;

	/**
	 * The feature id for the '<em><b>Model Version</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int VERNACULAR_MODEL__MODEL_VERSION = 1;

	/**
	 * The feature id for the '<em><b>Classes</b></em>' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int VERNACULAR_MODEL__CLASSES = 2;

	/**
	 * The feature id for the '<em><b>Enums</b></em>' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int VERNACULAR_MODEL__ENUMS = 3;

	/**
	 * The feature id for the '<em><b>Preferences</b></em>' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int VERNACULAR_MODEL__PREFERENCES = 4;

	/**
	 * The number of structural features of the '<em>Model</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int VERNACULAR_MODEL_FEATURE_COUNT = 5;

	/**
	 * The number of operations of the '<em>Model</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int VERNACULAR_MODEL_OPERATION_COUNT = 0;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.model.impl.ClassSettingsImpl <em>Class Settings</em>}' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.model.impl.ClassSettingsImpl
	 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getClassSettings()
	 * @generated
	 */
	int CLASS_SETTINGS = 1;

	/**
	 * The feature id for the '<em><b>Name</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CLASS_SETTINGS__NAME = 0;

	/**
	 * The feature id for the '<em><b>Label</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CLASS_SETTINGS__LABEL = 1;

	/**
	 * The feature id for the '<em><b>Tooltip</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CLASS_SETTINGS__TOOLTIP = 2;

	/**
	 * The feature id for the '<em><b>Image</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CLASS_SETTINGS__IMAGE = 3;

	/**
	 * The feature id for the '<em><b>Decorators</b></em>' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CLASS_SETTINGS__DECORATORS = 4;

	/**
	 * The feature id for the '<em><b>Display Name</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CLASS_SETTINGS__DISPLAY_NAME = 5;

	/**
	 * The feature id for the '<em><b>Plural Name</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CLASS_SETTINGS__PLURAL_NAME = 6;

	/**
	 * The feature id for the '<em><b>Description</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CLASS_SETTINGS__DESCRIPTION = 7;

	/**
	 * The feature id for the '<em><b>Hidden</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CLASS_SETTINGS__HIDDEN = 8;

	/**
	 * The feature id for the '<em><b>Filters</b></em>' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CLASS_SETTINGS__FILTERS = 9;

	/**
	 * The feature id for the '<em><b>Actions</b></em>' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CLASS_SETTINGS__ACTIONS = 10;

	/**
	 * The feature id for the '<em><b>Group References</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CLASS_SETTINGS__GROUP_REFERENCES = 11;

	/**
	 * The feature id for the '<em><b>Navigator</b></em>' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CLASS_SETTINGS__NAVIGATOR = 12;

	/**
	 * The feature id for the '<em><b>Columns</b></em>' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CLASS_SETTINGS__COLUMNS = 13;

	/**
	 * The feature id for the '<em><b>Tree Columns</b></em>' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CLASS_SETTINGS__TREE_COLUMNS = 14;

	/**
	 * The feature id for the '<em><b>Wizard</b></em>' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CLASS_SETTINGS__WIZARD = 15;

	/**
	 * The feature id for the '<em><b>Form</b></em>' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CLASS_SETTINGS__FORM = 16;

	/**
	 * The feature id for the '<em><b>Diagrams</b></em>' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CLASS_SETTINGS__DIAGRAMS = 17;

	/**
	 * The feature id for the '<em><b>Features</b></em>' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CLASS_SETTINGS__FEATURES = 18;

	/**
	 * The number of structural features of the '<em>Class Settings</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CLASS_SETTINGS_FEATURE_COUNT = 19;

	/**
	 * The number of operations of the '<em>Class Settings</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CLASS_SETTINGS_OPERATION_COUNT = 0;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.model.impl.DecoratorSettingsImpl <em>Decorator Settings</em>}' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.model.impl.DecoratorSettingsImpl
	 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getDecoratorSettings()
	 * @generated
	 */
	int DECORATOR_SETTINGS = 2;

	/**
	 * The feature id for the '<em><b>Condition</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int DECORATOR_SETTINGS__CONDITION = 0;

	/**
	 * The feature id for the '<em><b>Image</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int DECORATOR_SETTINGS__IMAGE = 1;

	/**
	 * The feature id for the '<em><b>Corner</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int DECORATOR_SETTINGS__CORNER = 2;

	/**
	 * The feature id for the '<em><b>Priority</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int DECORATOR_SETTINGS__PRIORITY = 3;

	/**
	 * The number of structural features of the '<em>Decorator Settings</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int DECORATOR_SETTINGS_FEATURE_COUNT = 4;

	/**
	 * The number of operations of the '<em>Decorator Settings</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int DECORATOR_SETTINGS_OPERATION_COUNT = 0;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.model.impl.ActionSettingsImpl <em>Action Settings</em>}' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.model.impl.ActionSettingsImpl
	 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getActionSettings()
	 * @generated
	 */
	int ACTION_SETTINGS = 3;

	/**
	 * The feature id for the '<em><b>Id</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int ACTION_SETTINGS__ID = 0;

	/**
	 * The feature id for the '<em><b>Label</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int ACTION_SETTINGS__LABEL = 1;

	/**
	 * The feature id for the '<em><b>Values</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int ACTION_SETTINGS__VALUES = 2;

	/**
	 * The feature id for the '<em><b>Condition</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int ACTION_SETTINGS__CONDITION = 3;

	/**
	 * The number of structural features of the '<em>Action Settings</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int ACTION_SETTINGS_FEATURE_COUNT = 4;

	/**
	 * The number of operations of the '<em>Action Settings</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int ACTION_SETTINGS_OPERATION_COUNT = 0;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.model.impl.FilterSettingsImpl <em>Filter Settings</em>}' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.model.impl.FilterSettingsImpl
	 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getFilterSettings()
	 * @generated
	 */
	int FILTER_SETTINGS = 4;

	/**
	 * The feature id for the '<em><b>Name</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FILTER_SETTINGS__NAME = 0;

	/**
	 * The feature id for the '<em><b>Condition</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FILTER_SETTINGS__CONDITION = 1;

	/**
	 * The feature id for the '<em><b>On</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FILTER_SETTINGS__ON = 2;

	/**
	 * The number of structural features of the '<em>Filter Settings</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FILTER_SETTINGS_FEATURE_COUNT = 3;

	/**
	 * The number of operations of the '<em>Filter Settings</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FILTER_SETTINGS_OPERATION_COUNT = 0;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.model.impl.NavigatorTabImpl <em>Navigator Tab</em>}' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.model.impl.NavigatorTabImpl
	 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getNavigatorTab()
	 * @generated
	 */
	int NAVIGATOR_TAB = 5;

	/**
	 * The feature id for the '<em><b>Title</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int NAVIGATOR_TAB__TITLE = 0;

	/**
	 * The feature id for the '<em><b>References</b></em>' attribute list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int NAVIGATOR_TAB__REFERENCES = 1;

	/**
	 * The number of structural features of the '<em>Navigator Tab</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int NAVIGATOR_TAB_FEATURE_COUNT = 2;

	/**
	 * The number of operations of the '<em>Navigator Tab</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int NAVIGATOR_TAB_OPERATION_COUNT = 0;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.model.impl.ColumnImpl <em>Column</em>}' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.model.impl.ColumnImpl
	 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getColumn()
	 * @generated
	 */
	int COLUMN = 6;

	/**
	 * The number of structural features of the '<em>Column</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int COLUMN_FEATURE_COUNT = 0;

	/**
	 * The number of operations of the '<em>Column</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int COLUMN_OPERATION_COUNT = 0;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.model.impl.LabelColumnImpl <em>Label Column</em>}' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.model.impl.LabelColumnImpl
	 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getLabelColumn()
	 * @generated
	 */
	int LABEL_COLUMN = 7;

	/**
	 * The number of structural features of the '<em>Label Column</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int LABEL_COLUMN_FEATURE_COUNT = COLUMN_FEATURE_COUNT + 0;

	/**
	 * The number of operations of the '<em>Label Column</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int LABEL_COLUMN_OPERATION_COUNT = COLUMN_OPERATION_COUNT + 0;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.model.impl.FeatureColumnImpl <em>Feature Column</em>}' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.model.impl.FeatureColumnImpl
	 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getFeatureColumn()
	 * @generated
	 */
	int FEATURE_COLUMN = 8;

	/**
	 * The feature id for the '<em><b>Feature</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FEATURE_COLUMN__FEATURE = COLUMN_FEATURE_COUNT + 0;

	/**
	 * The number of structural features of the '<em>Feature Column</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FEATURE_COLUMN_FEATURE_COUNT = COLUMN_FEATURE_COUNT + 1;

	/**
	 * The number of operations of the '<em>Feature Column</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FEATURE_COLUMN_OPERATION_COUNT = COLUMN_OPERATION_COUNT + 0;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.model.impl.WizardPageImpl <em>Wizard Page</em>}' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.model.impl.WizardPageImpl
	 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getWizardPage()
	 * @generated
	 */
	int WIZARD_PAGE = 9;

	/**
	 * The feature id for the '<em><b>Title</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int WIZARD_PAGE__TITLE = 0;

	/**
	 * The feature id for the '<em><b>Features</b></em>' attribute list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int WIZARD_PAGE__FEATURES = 1;

	/**
	 * The feature id for the '<em><b>Sections</b></em>' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int WIZARD_PAGE__SECTIONS = 2;

	/**
	 * The feature id for the '<em><b>Condition</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int WIZARD_PAGE__CONDITION = 3;

	/**
	 * The number of structural features of the '<em>Wizard Page</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int WIZARD_PAGE_FEATURE_COUNT = 4;

	/**
	 * The number of operations of the '<em>Wizard Page</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int WIZARD_PAGE_OPERATION_COUNT = 0;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.model.impl.SectionImpl <em>Section</em>}' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.model.impl.SectionImpl
	 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getSection()
	 * @generated
	 */
	int SECTION = 10;

	/**
	 * The feature id for the '<em><b>Title</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int SECTION__TITLE = 0;

	/**
	 * The feature id for the '<em><b>Columns</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int SECTION__COLUMNS = 1;

	/**
	 * The feature id for the '<em><b>Fields</b></em>' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int SECTION__FIELDS = 2;

	/**
	 * The feature id for the '<em><b>Condition</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int SECTION__CONDITION = 3;

	/**
	 * The number of structural features of the '<em>Section</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int SECTION_FEATURE_COUNT = 4;

	/**
	 * The number of operations of the '<em>Section</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int SECTION_OPERATION_COUNT = 0;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.model.impl.FieldImpl <em>Field</em>}' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.model.impl.FieldImpl
	 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getField()
	 * @generated
	 */
	int FIELD = 11;

	/**
	 * The feature id for the '<em><b>Feature</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FIELD__FEATURE = 0;

	/**
	 * The feature id for the '<em><b>Widget</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FIELD__WIDGET = 1;

	/**
	 * The feature id for the '<em><b>Label</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FIELD__LABEL = 2;

	/**
	 * The feature id for the '<em><b>Help</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FIELD__HELP = 3;

	/**
	 * The feature id for the '<em><b>Condition</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FIELD__CONDITION = 4;

	/**
	 * The feature id for the '<em><b>Enabled When</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FIELD__ENABLED_WHEN = 5;

	/**
	 * The number of structural features of the '<em>Field</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FIELD_FEATURE_COUNT = 6;

	/**
	 * The number of operations of the '<em>Field</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FIELD_OPERATION_COUNT = 0;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.model.impl.FeatureSettingsImpl <em>Feature Settings</em>}' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.model.impl.FeatureSettingsImpl
	 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getFeatureSettings()
	 * @generated
	 */
	int FEATURE_SETTINGS = 12;

	/**
	 * The feature id for the '<em><b>Name</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FEATURE_SETTINGS__NAME = 0;

	/**
	 * The feature id for the '<em><b>Display Name</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FEATURE_SETTINGS__DISPLAY_NAME = 1;

	/**
	 * The feature id for the '<em><b>Description</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FEATURE_SETTINGS__DESCRIPTION = 2;

	/**
	 * The feature id for the '<em><b>Grouping</b></em>' containment reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FEATURE_SETTINGS__GROUPING = 3;

	/**
	 * The feature id for the '<em><b>Partitioning</b></em>' containment reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FEATURE_SETTINGS__PARTITIONING = 4;

	/**
	 * The feature id for the '<em><b>Editor</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FEATURE_SETTINGS__EDITOR = 5;

	/**
	 * The feature id for the '<em><b>Order</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FEATURE_SETTINGS__ORDER = 6;

	/**
	 * The feature id for the '<em><b>Read Only When</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FEATURE_SETTINGS__READ_ONLY_WHEN = 7;

	/**
	 * The number of structural features of the '<em>Feature Settings</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FEATURE_SETTINGS_FEATURE_COUNT = 8;

	/**
	 * The number of operations of the '<em>Feature Settings</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FEATURE_SETTINGS_OPERATION_COUNT = 0;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.model.impl.GroupingImpl <em>Grouping</em>}' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.model.impl.GroupingImpl
	 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getGrouping()
	 * @generated
	 */
	int GROUPING = 13;

	/**
	 * The feature id for the '<em><b>Grouped</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int GROUPING__GROUPED = 0;

	/**
	 * The feature id for the '<em><b>Label</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int GROUPING__LABEL = 1;

	/**
	 * The number of structural features of the '<em>Grouping</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int GROUPING_FEATURE_COUNT = 2;

	/**
	 * The number of operations of the '<em>Grouping</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int GROUPING_OPERATION_COUNT = 0;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.model.impl.PartitioningImpl <em>Partitioning</em>}' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.model.impl.PartitioningImpl
	 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getPartitioning()
	 * @generated
	 */
	int PARTITIONING = 14;

	/**
	 * The number of structural features of the '<em>Partitioning</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int PARTITIONING_FEATURE_COUNT = 0;

	/**
	 * The number of operations of the '<em>Partitioning</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int PARTITIONING_OPERATION_COUNT = 0;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.model.impl.NoPartitionsImpl <em>No Partitions</em>}' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.model.impl.NoPartitionsImpl
	 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getNoPartitions()
	 * @generated
	 */
	int NO_PARTITIONS = 15;

	/**
	 * The number of structural features of the '<em>No Partitions</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int NO_PARTITIONS_FEATURE_COUNT = PARTITIONING_FEATURE_COUNT + 0;

	/**
	 * The number of operations of the '<em>No Partitions</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int NO_PARTITIONS_OPERATION_COUNT = PARTITIONING_OPERATION_COUNT + 0;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.model.impl.FixedSizePartitionsImpl <em>Fixed Size Partitions</em>}' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.model.impl.FixedSizePartitionsImpl
	 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getFixedSizePartitions()
	 * @generated
	 */
	int FIXED_SIZE_PARTITIONS = 16;

	/**
	 * The feature id for the '<em><b>Size</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FIXED_SIZE_PARTITIONS__SIZE = PARTITIONING_FEATURE_COUNT + 0;

	/**
	 * The number of structural features of the '<em>Fixed Size Partitions</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FIXED_SIZE_PARTITIONS_FEATURE_COUNT = PARTITIONING_FEATURE_COUNT + 1;

	/**
	 * The number of operations of the '<em>Fixed Size Partitions</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FIXED_SIZE_PARTITIONS_OPERATION_COUNT = PARTITIONING_OPERATION_COUNT + 0;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.model.impl.ClassifiedPartitionsImpl <em>Classified Partitions</em>}' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.model.impl.ClassifiedPartitionsImpl
	 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getClassifiedPartitions()
	 * @generated
	 */
	int CLASSIFIED_PARTITIONS = 17;

	/**
	 * The feature id for the '<em><b>Classifier</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CLASSIFIED_PARTITIONS__CLASSIFIER = PARTITIONING_FEATURE_COUNT + 0;

	/**
	 * The number of structural features of the '<em>Classified Partitions</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CLASSIFIED_PARTITIONS_FEATURE_COUNT = PARTITIONING_FEATURE_COUNT + 1;

	/**
	 * The number of operations of the '<em>Classified Partitions</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CLASSIFIED_PARTITIONS_OPERATION_COUNT = PARTITIONING_OPERATION_COUNT + 0;


	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.model.impl.EnumSettingsImpl <em>Enum Settings</em>}' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.model.impl.EnumSettingsImpl
	 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getEnumSettings()
	 * @generated
	 */
	int ENUM_SETTINGS = 18;

	/**
	 * The feature id for the '<em><b>Name</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int ENUM_SETTINGS__NAME = 0;

	/**
	 * The feature id for the '<em><b>Literals</b></em>' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int ENUM_SETTINGS__LITERALS = 1;

	/**
	 * The number of structural features of the '<em>Enum Settings</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int ENUM_SETTINGS_FEATURE_COUNT = 2;

	/**
	 * The number of operations of the '<em>Enum Settings</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int ENUM_SETTINGS_OPERATION_COUNT = 0;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.model.impl.LiteralSettingsImpl <em>Literal Settings</em>}' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.model.impl.LiteralSettingsImpl
	 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getLiteralSettings()
	 * @generated
	 */
	int LITERAL_SETTINGS = 19;

	/**
	 * The feature id for the '<em><b>Name</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int LITERAL_SETTINGS__NAME = 0;

	/**
	 * The feature id for the '<em><b>Display Name</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int LITERAL_SETTINGS__DISPLAY_NAME = 1;

	/**
	 * The feature id for the '<em><b>Description</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int LITERAL_SETTINGS__DESCRIPTION = 2;

	/**
	 * The number of structural features of the '<em>Literal Settings</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int LITERAL_SETTINGS_FEATURE_COUNT = 3;

	/**
	 * The number of operations of the '<em>Literal Settings</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int LITERAL_SETTINGS_OPERATION_COUNT = 0;


	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.model.impl.PreferenceSettingsImpl <em>Preference Settings</em>}' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.model.impl.PreferenceSettingsImpl
	 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getPreferenceSettings()
	 * @generated
	 */
	int PREFERENCE_SETTINGS = 20;

	/**
	 * The feature id for the '<em><b>Name</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int PREFERENCE_SETTINGS__NAME = 0;

	/**
	 * The feature id for the '<em><b>Type</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int PREFERENCE_SETTINGS__TYPE = 1;

	/**
	 * The feature id for the '<em><b>Default Value</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int PREFERENCE_SETTINGS__DEFAULT_VALUE = 2;

	/**
	 * The feature id for the '<em><b>Label</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int PREFERENCE_SETTINGS__LABEL = 3;

	/**
	 * The feature id for the '<em><b>Category</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int PREFERENCE_SETTINGS__CATEGORY = 4;

	/**
	 * The feature id for the '<em><b>Choices</b></em>' attribute list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int PREFERENCE_SETTINGS__CHOICES = 5;

	/**
	 * The number of structural features of the '<em>Preference Settings</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int PREFERENCE_SETTINGS_FEATURE_COUNT = 6;

	/**
	 * The number of operations of the '<em>Preference Settings</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int PREFERENCE_SETTINGS_OPERATION_COUNT = 0;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.model.impl.DiagramSettingsImpl <em>Diagram Settings</em>}' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.model.impl.DiagramSettingsImpl
	 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getDiagramSettings()
	 * @generated
	 */
	int DIAGRAM_SETTINGS = 21;

	/**
	 * The feature id for the '<em><b>Name</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int DIAGRAM_SETTINGS__NAME = 0;

	/**
	 * The feature id for the '<em><b>Layout</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int DIAGRAM_SETTINGS__LAYOUT = 1;

	/**
	 * The feature id for the '<em><b>Nodes</b></em>' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int DIAGRAM_SETTINGS__NODES = 2;

	/**
	 * The feature id for the '<em><b>Edges</b></em>' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int DIAGRAM_SETTINGS__EDGES = 3;

	/**
	 * The number of structural features of the '<em>Diagram Settings</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int DIAGRAM_SETTINGS_FEATURE_COUNT = 4;

	/**
	 * The number of operations of the '<em>Diagram Settings</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int DIAGRAM_SETTINGS_OPERATION_COUNT = 0;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.model.impl.NodeSettingsImpl <em>Node Settings</em>}' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.model.impl.NodeSettingsImpl
	 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getNodeSettings()
	 * @generated
	 */
	int NODE_SETTINGS = 22;

	/**
	 * The feature id for the '<em><b>Path</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int NODE_SETTINGS__PATH = 0;

	/**
	 * The feature id for the '<em><b>Type</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int NODE_SETTINGS__TYPE = 1;

	/**
	 * The feature id for the '<em><b>Tool</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int NODE_SETTINGS__TOOL = 2;

	/**
	 * The feature id for the '<em><b>Shape</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int NODE_SETTINGS__SHAPE = 3;

	/**
	 * The feature id for the '<em><b>Width</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int NODE_SETTINGS__WIDTH = 4;

	/**
	 * The feature id for the '<em><b>Height</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int NODE_SETTINGS__HEIGHT = 5;

	/**
	 * The feature id for the '<em><b>Foreground</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int NODE_SETTINGS__FOREGROUND = 6;

	/**
	 * The feature id for the '<em><b>Background</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int NODE_SETTINGS__BACKGROUND = 7;

	/**
	 * The feature id for the '<em><b>Styles</b></em>' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int NODE_SETTINGS__STYLES = 8;

	/**
	 * The feature id for the '<em><b>Nodes</b></em>' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int NODE_SETTINGS__NODES = 9;

	/**
	 * The number of structural features of the '<em>Node Settings</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int NODE_SETTINGS_FEATURE_COUNT = 10;

	/**
	 * The number of operations of the '<em>Node Settings</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int NODE_SETTINGS_OPERATION_COUNT = 0;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.model.impl.EdgeSettingsImpl <em>Edge Settings</em>}' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.model.impl.EdgeSettingsImpl
	 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getEdgeSettings()
	 * @generated
	 */
	int EDGE_SETTINGS = 23;

	/**
	 * The feature id for the '<em><b>Source</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int EDGE_SETTINGS__SOURCE = 0;

	/**
	 * The feature id for the '<em><b>Reference</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int EDGE_SETTINGS__REFERENCE = 1;

	/**
	 * The feature id for the '<em><b>Tool</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int EDGE_SETTINGS__TOOL = 2;

	/**
	 * The feature id for the '<em><b>Line Style</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int EDGE_SETTINGS__LINE_STYLE = 3;

	/**
	 * The feature id for the '<em><b>Line Width</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int EDGE_SETTINGS__LINE_WIDTH = 4;

	/**
	 * The feature id for the '<em><b>Arrow</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int EDGE_SETTINGS__ARROW = 5;

	/**
	 * The feature id for the '<em><b>Foreground</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int EDGE_SETTINGS__FOREGROUND = 6;

	/**
	 * The feature id for the '<em><b>Styles</b></em>' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int EDGE_SETTINGS__STYLES = 7;

	/**
	 * The number of structural features of the '<em>Edge Settings</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int EDGE_SETTINGS_FEATURE_COUNT = 8;

	/**
	 * The number of operations of the '<em>Edge Settings</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int EDGE_SETTINGS_OPERATION_COUNT = 0;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.model.impl.StyleSettingsImpl <em>Style Settings</em>}' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.model.impl.StyleSettingsImpl
	 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getStyleSettings()
	 * @generated
	 */
	int STYLE_SETTINGS = 24;

	/**
	 * The feature id for the '<em><b>Condition</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int STYLE_SETTINGS__CONDITION = 0;

	/**
	 * The feature id for the '<em><b>Shape</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int STYLE_SETTINGS__SHAPE = 1;

	/**
	 * The feature id for the '<em><b>Foreground</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int STYLE_SETTINGS__FOREGROUND = 2;

	/**
	 * The feature id for the '<em><b>Background</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int STYLE_SETTINGS__BACKGROUND = 3;

	/**
	 * The feature id for the '<em><b>Line Style</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int STYLE_SETTINGS__LINE_STYLE = 4;

	/**
	 * The feature id for the '<em><b>Line Width</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int STYLE_SETTINGS__LINE_WIDTH = 5;

	/**
	 * The number of structural features of the '<em>Style Settings</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int STYLE_SETTINGS_FEATURE_COUNT = 6;

	/**
	 * The number of operations of the '<em>Style Settings</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int STYLE_SETTINGS_OPERATION_COUNT = 0;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.model.Corner <em>Corner</em>}' enum.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.model.Corner
	 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getCorner()
	 * @generated
	 */
	int CORNER = 25;


	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.model.PreferenceKind <em>Preference Kind</em>}' enum.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.model.PreferenceKind
	 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getPreferenceKind()
	 * @generated
	 */
	int PREFERENCE_KIND = 26;


	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.model.DiagramLayout <em>Diagram Layout</em>}' enum.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.model.DiagramLayout
	 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getDiagramLayout()
	 * @generated
	 */
	int DIAGRAM_LAYOUT = 27;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.model.NodeShape <em>Node Shape</em>}' enum.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.model.NodeShape
	 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getNodeShape()
	 * @generated
	 */
	int NODE_SHAPE = 28;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.model.LineStyle <em>Line Style</em>}' enum.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.model.LineStyle
	 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getLineStyle()
	 * @generated
	 */
	int LINE_STYLE = 29;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.model.ArrowStyle <em>Arrow Style</em>}' enum.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.model.ArrowStyle
	 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getArrowStyle()
	 * @generated
	 */
	int ARROW_STYLE = 30;


	/**
	 * Returns the meta object for class '{@link com.humanfactor.emf.vernacular.model.VernacularModel <em>Model</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for class '<em>Model</em>'.
	 * @see com.humanfactor.emf.vernacular.model.VernacularModel
	 * @generated
	 */
	EClass getVernacularModel();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.VernacularModel#getPackageURI <em>Package URI</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Package URI</em>'.
	 * @see com.humanfactor.emf.vernacular.model.VernacularModel#getPackageURI()
	 * @see #getVernacularModel()
	 * @generated
	 */
	EAttribute getVernacularModel_PackageURI();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.VernacularModel#getModelVersion <em>Model Version</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Model Version</em>'.
	 * @see com.humanfactor.emf.vernacular.model.VernacularModel#getModelVersion()
	 * @see #getVernacularModel()
	 * @generated
	 */
	EAttribute getVernacularModel_ModelVersion();

	/**
	 * Returns the meta object for the containment reference list '{@link com.humanfactor.emf.vernacular.model.VernacularModel#getClasses <em>Classes</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the containment reference list '<em>Classes</em>'.
	 * @see com.humanfactor.emf.vernacular.model.VernacularModel#getClasses()
	 * @see #getVernacularModel()
	 * @generated
	 */
	EReference getVernacularModel_Classes();

	/**
	 * Returns the meta object for the containment reference list '{@link com.humanfactor.emf.vernacular.model.VernacularModel#getEnums <em>Enums</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the containment reference list '<em>Enums</em>'.
	 * @see com.humanfactor.emf.vernacular.model.VernacularModel#getEnums()
	 * @see #getVernacularModel()
	 * @generated
	 */
	EReference getVernacularModel_Enums();

	/**
	 * Returns the meta object for the containment reference list '{@link com.humanfactor.emf.vernacular.model.VernacularModel#getPreferences <em>Preferences</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the containment reference list '<em>Preferences</em>'.
	 * @see com.humanfactor.emf.vernacular.model.VernacularModel#getPreferences()
	 * @see #getVernacularModel()
	 * @generated
	 */
	EReference getVernacularModel_Preferences();

	/**
	 * Returns the meta object for class '{@link com.humanfactor.emf.vernacular.model.ClassSettings <em>Class Settings</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for class '<em>Class Settings</em>'.
	 * @see com.humanfactor.emf.vernacular.model.ClassSettings
	 * @generated
	 */
	EClass getClassSettings();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.ClassSettings#getName <em>Name</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Name</em>'.
	 * @see com.humanfactor.emf.vernacular.model.ClassSettings#getName()
	 * @see #getClassSettings()
	 * @generated
	 */
	EAttribute getClassSettings_Name();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.ClassSettings#getLabel <em>Label</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Label</em>'.
	 * @see com.humanfactor.emf.vernacular.model.ClassSettings#getLabel()
	 * @see #getClassSettings()
	 * @generated
	 */
	EAttribute getClassSettings_Label();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.ClassSettings#getTooltip <em>Tooltip</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Tooltip</em>'.
	 * @see com.humanfactor.emf.vernacular.model.ClassSettings#getTooltip()
	 * @see #getClassSettings()
	 * @generated
	 */
	EAttribute getClassSettings_Tooltip();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.ClassSettings#getImage <em>Image</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Image</em>'.
	 * @see com.humanfactor.emf.vernacular.model.ClassSettings#getImage()
	 * @see #getClassSettings()
	 * @generated
	 */
	EAttribute getClassSettings_Image();

	/**
	 * Returns the meta object for the containment reference list '{@link com.humanfactor.emf.vernacular.model.ClassSettings#getDecorators <em>Decorators</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the containment reference list '<em>Decorators</em>'.
	 * @see com.humanfactor.emf.vernacular.model.ClassSettings#getDecorators()
	 * @see #getClassSettings()
	 * @generated
	 */
	EReference getClassSettings_Decorators();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.ClassSettings#getDisplayName <em>Display Name</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Display Name</em>'.
	 * @see com.humanfactor.emf.vernacular.model.ClassSettings#getDisplayName()
	 * @see #getClassSettings()
	 * @generated
	 */
	EAttribute getClassSettings_DisplayName();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.ClassSettings#getPluralName <em>Plural Name</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Plural Name</em>'.
	 * @see com.humanfactor.emf.vernacular.model.ClassSettings#getPluralName()
	 * @see #getClassSettings()
	 * @generated
	 */
	EAttribute getClassSettings_PluralName();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.ClassSettings#getDescription <em>Description</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Description</em>'.
	 * @see com.humanfactor.emf.vernacular.model.ClassSettings#getDescription()
	 * @see #getClassSettings()
	 * @generated
	 */
	EAttribute getClassSettings_Description();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.ClassSettings#getHidden <em>Hidden</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Hidden</em>'.
	 * @see com.humanfactor.emf.vernacular.model.ClassSettings#getHidden()
	 * @see #getClassSettings()
	 * @generated
	 */
	EAttribute getClassSettings_Hidden();

	/**
	 * Returns the meta object for the containment reference list '{@link com.humanfactor.emf.vernacular.model.ClassSettings#getFilters <em>Filters</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the containment reference list '<em>Filters</em>'.
	 * @see com.humanfactor.emf.vernacular.model.ClassSettings#getFilters()
	 * @see #getClassSettings()
	 * @generated
	 */
	EReference getClassSettings_Filters();

	/**
	 * Returns the meta object for the containment reference list '{@link com.humanfactor.emf.vernacular.model.ClassSettings#getActions <em>Actions</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the containment reference list '<em>Actions</em>'.
	 * @see com.humanfactor.emf.vernacular.model.ClassSettings#getActions()
	 * @see #getClassSettings()
	 * @generated
	 */
	EReference getClassSettings_Actions();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.ClassSettings#getGroupReferences <em>Group References</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Group References</em>'.
	 * @see com.humanfactor.emf.vernacular.model.ClassSettings#getGroupReferences()
	 * @see #getClassSettings()
	 * @generated
	 */
	EAttribute getClassSettings_GroupReferences();

	/**
	 * Returns the meta object for the containment reference list '{@link com.humanfactor.emf.vernacular.model.ClassSettings#getNavigator <em>Navigator</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the containment reference list '<em>Navigator</em>'.
	 * @see com.humanfactor.emf.vernacular.model.ClassSettings#getNavigator()
	 * @see #getClassSettings()
	 * @generated
	 */
	EReference getClassSettings_Navigator();

	/**
	 * Returns the meta object for the containment reference list '{@link com.humanfactor.emf.vernacular.model.ClassSettings#getColumns <em>Columns</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the containment reference list '<em>Columns</em>'.
	 * @see com.humanfactor.emf.vernacular.model.ClassSettings#getColumns()
	 * @see #getClassSettings()
	 * @generated
	 */
	EReference getClassSettings_Columns();

	/**
	 * Returns the meta object for the containment reference list '{@link com.humanfactor.emf.vernacular.model.ClassSettings#getTreeColumns <em>Tree Columns</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the containment reference list '<em>Tree Columns</em>'.
	 * @see com.humanfactor.emf.vernacular.model.ClassSettings#getTreeColumns()
	 * @see #getClassSettings()
	 * @generated
	 */
	EReference getClassSettings_TreeColumns();

	/**
	 * Returns the meta object for the containment reference list '{@link com.humanfactor.emf.vernacular.model.ClassSettings#getWizard <em>Wizard</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the containment reference list '<em>Wizard</em>'.
	 * @see com.humanfactor.emf.vernacular.model.ClassSettings#getWizard()
	 * @see #getClassSettings()
	 * @generated
	 */
	EReference getClassSettings_Wizard();

	/**
	 * Returns the meta object for the containment reference list '{@link com.humanfactor.emf.vernacular.model.ClassSettings#getForm <em>Form</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the containment reference list '<em>Form</em>'.
	 * @see com.humanfactor.emf.vernacular.model.ClassSettings#getForm()
	 * @see #getClassSettings()
	 * @generated
	 */
	EReference getClassSettings_Form();

	/**
	 * Returns the meta object for the containment reference list '{@link com.humanfactor.emf.vernacular.model.ClassSettings#getDiagrams <em>Diagrams</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the containment reference list '<em>Diagrams</em>'.
	 * @see com.humanfactor.emf.vernacular.model.ClassSettings#getDiagrams()
	 * @see #getClassSettings()
	 * @generated
	 */
	EReference getClassSettings_Diagrams();

	/**
	 * Returns the meta object for the containment reference list '{@link com.humanfactor.emf.vernacular.model.ClassSettings#getFeatures <em>Features</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the containment reference list '<em>Features</em>'.
	 * @see com.humanfactor.emf.vernacular.model.ClassSettings#getFeatures()
	 * @see #getClassSettings()
	 * @generated
	 */
	EReference getClassSettings_Features();

	/**
	 * Returns the meta object for class '{@link com.humanfactor.emf.vernacular.model.DecoratorSettings <em>Decorator Settings</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for class '<em>Decorator Settings</em>'.
	 * @see com.humanfactor.emf.vernacular.model.DecoratorSettings
	 * @generated
	 */
	EClass getDecoratorSettings();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.DecoratorSettings#getCondition <em>Condition</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Condition</em>'.
	 * @see com.humanfactor.emf.vernacular.model.DecoratorSettings#getCondition()
	 * @see #getDecoratorSettings()
	 * @generated
	 */
	EAttribute getDecoratorSettings_Condition();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.DecoratorSettings#getImage <em>Image</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Image</em>'.
	 * @see com.humanfactor.emf.vernacular.model.DecoratorSettings#getImage()
	 * @see #getDecoratorSettings()
	 * @generated
	 */
	EAttribute getDecoratorSettings_Image();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.DecoratorSettings#getCorner <em>Corner</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Corner</em>'.
	 * @see com.humanfactor.emf.vernacular.model.DecoratorSettings#getCorner()
	 * @see #getDecoratorSettings()
	 * @generated
	 */
	EAttribute getDecoratorSettings_Corner();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.DecoratorSettings#getPriority <em>Priority</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Priority</em>'.
	 * @see com.humanfactor.emf.vernacular.model.DecoratorSettings#getPriority()
	 * @see #getDecoratorSettings()
	 * @generated
	 */
	EAttribute getDecoratorSettings_Priority();

	/**
	 * Returns the meta object for class '{@link com.humanfactor.emf.vernacular.model.ActionSettings <em>Action Settings</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for class '<em>Action Settings</em>'.
	 * @see com.humanfactor.emf.vernacular.model.ActionSettings
	 * @generated
	 */
	EClass getActionSettings();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.ActionSettings#getId <em>Id</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Id</em>'.
	 * @see com.humanfactor.emf.vernacular.model.ActionSettings#getId()
	 * @see #getActionSettings()
	 * @generated
	 */
	EAttribute getActionSettings_Id();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.ActionSettings#getLabel <em>Label</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Label</em>'.
	 * @see com.humanfactor.emf.vernacular.model.ActionSettings#getLabel()
	 * @see #getActionSettings()
	 * @generated
	 */
	EAttribute getActionSettings_Label();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.ActionSettings#getValues <em>Values</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Values</em>'.
	 * @see com.humanfactor.emf.vernacular.model.ActionSettings#getValues()
	 * @see #getActionSettings()
	 * @generated
	 */
	EAttribute getActionSettings_Values();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.ActionSettings#getCondition <em>Condition</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Condition</em>'.
	 * @see com.humanfactor.emf.vernacular.model.ActionSettings#getCondition()
	 * @see #getActionSettings()
	 * @generated
	 */
	EAttribute getActionSettings_Condition();

	/**
	 * Returns the meta object for class '{@link com.humanfactor.emf.vernacular.model.FilterSettings <em>Filter Settings</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for class '<em>Filter Settings</em>'.
	 * @see com.humanfactor.emf.vernacular.model.FilterSettings
	 * @generated
	 */
	EClass getFilterSettings();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.FilterSettings#getName <em>Name</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Name</em>'.
	 * @see com.humanfactor.emf.vernacular.model.FilterSettings#getName()
	 * @see #getFilterSettings()
	 * @generated
	 */
	EAttribute getFilterSettings_Name();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.FilterSettings#getCondition <em>Condition</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Condition</em>'.
	 * @see com.humanfactor.emf.vernacular.model.FilterSettings#getCondition()
	 * @see #getFilterSettings()
	 * @generated
	 */
	EAttribute getFilterSettings_Condition();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.FilterSettings#isOn <em>On</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>On</em>'.
	 * @see com.humanfactor.emf.vernacular.model.FilterSettings#isOn()
	 * @see #getFilterSettings()
	 * @generated
	 */
	EAttribute getFilterSettings_On();

	/**
	 * Returns the meta object for class '{@link com.humanfactor.emf.vernacular.model.NavigatorTab <em>Navigator Tab</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for class '<em>Navigator Tab</em>'.
	 * @see com.humanfactor.emf.vernacular.model.NavigatorTab
	 * @generated
	 */
	EClass getNavigatorTab();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.NavigatorTab#getTitle <em>Title</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Title</em>'.
	 * @see com.humanfactor.emf.vernacular.model.NavigatorTab#getTitle()
	 * @see #getNavigatorTab()
	 * @generated
	 */
	EAttribute getNavigatorTab_Title();

	/**
	 * Returns the meta object for the attribute list '{@link com.humanfactor.emf.vernacular.model.NavigatorTab#getReferences <em>References</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute list '<em>References</em>'.
	 * @see com.humanfactor.emf.vernacular.model.NavigatorTab#getReferences()
	 * @see #getNavigatorTab()
	 * @generated
	 */
	EAttribute getNavigatorTab_References();

	/**
	 * Returns the meta object for class '{@link com.humanfactor.emf.vernacular.model.Column <em>Column</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for class '<em>Column</em>'.
	 * @see com.humanfactor.emf.vernacular.model.Column
	 * @generated
	 */
	EClass getColumn();

	/**
	 * Returns the meta object for class '{@link com.humanfactor.emf.vernacular.model.LabelColumn <em>Label Column</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for class '<em>Label Column</em>'.
	 * @see com.humanfactor.emf.vernacular.model.LabelColumn
	 * @generated
	 */
	EClass getLabelColumn();

	/**
	 * Returns the meta object for class '{@link com.humanfactor.emf.vernacular.model.FeatureColumn <em>Feature Column</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for class '<em>Feature Column</em>'.
	 * @see com.humanfactor.emf.vernacular.model.FeatureColumn
	 * @generated
	 */
	EClass getFeatureColumn();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.FeatureColumn#getFeature <em>Feature</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Feature</em>'.
	 * @see com.humanfactor.emf.vernacular.model.FeatureColumn#getFeature()
	 * @see #getFeatureColumn()
	 * @generated
	 */
	EAttribute getFeatureColumn_Feature();

	/**
	 * Returns the meta object for class '{@link com.humanfactor.emf.vernacular.model.WizardPage <em>Wizard Page</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for class '<em>Wizard Page</em>'.
	 * @see com.humanfactor.emf.vernacular.model.WizardPage
	 * @generated
	 */
	EClass getWizardPage();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.WizardPage#getTitle <em>Title</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Title</em>'.
	 * @see com.humanfactor.emf.vernacular.model.WizardPage#getTitle()
	 * @see #getWizardPage()
	 * @generated
	 */
	EAttribute getWizardPage_Title();

	/**
	 * Returns the meta object for the attribute list '{@link com.humanfactor.emf.vernacular.model.WizardPage#getFeatures <em>Features</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute list '<em>Features</em>'.
	 * @see com.humanfactor.emf.vernacular.model.WizardPage#getFeatures()
	 * @see #getWizardPage()
	 * @generated
	 */
	EAttribute getWizardPage_Features();

	/**
	 * Returns the meta object for the containment reference list '{@link com.humanfactor.emf.vernacular.model.WizardPage#getSections <em>Sections</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the containment reference list '<em>Sections</em>'.
	 * @see com.humanfactor.emf.vernacular.model.WizardPage#getSections()
	 * @see #getWizardPage()
	 * @generated
	 */
	EReference getWizardPage_Sections();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.WizardPage#getCondition <em>Condition</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Condition</em>'.
	 * @see com.humanfactor.emf.vernacular.model.WizardPage#getCondition()
	 * @see #getWizardPage()
	 * @generated
	 */
	EAttribute getWizardPage_Condition();

	/**
	 * Returns the meta object for class '{@link com.humanfactor.emf.vernacular.model.Section <em>Section</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for class '<em>Section</em>'.
	 * @see com.humanfactor.emf.vernacular.model.Section
	 * @generated
	 */
	EClass getSection();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.Section#getTitle <em>Title</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Title</em>'.
	 * @see com.humanfactor.emf.vernacular.model.Section#getTitle()
	 * @see #getSection()
	 * @generated
	 */
	EAttribute getSection_Title();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.Section#getColumns <em>Columns</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Columns</em>'.
	 * @see com.humanfactor.emf.vernacular.model.Section#getColumns()
	 * @see #getSection()
	 * @generated
	 */
	EAttribute getSection_Columns();

	/**
	 * Returns the meta object for the containment reference list '{@link com.humanfactor.emf.vernacular.model.Section#getFields <em>Fields</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the containment reference list '<em>Fields</em>'.
	 * @see com.humanfactor.emf.vernacular.model.Section#getFields()
	 * @see #getSection()
	 * @generated
	 */
	EReference getSection_Fields();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.Section#getCondition <em>Condition</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Condition</em>'.
	 * @see com.humanfactor.emf.vernacular.model.Section#getCondition()
	 * @see #getSection()
	 * @generated
	 */
	EAttribute getSection_Condition();

	/**
	 * Returns the meta object for class '{@link com.humanfactor.emf.vernacular.model.Field <em>Field</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for class '<em>Field</em>'.
	 * @see com.humanfactor.emf.vernacular.model.Field
	 * @generated
	 */
	EClass getField();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.Field#getFeature <em>Feature</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Feature</em>'.
	 * @see com.humanfactor.emf.vernacular.model.Field#getFeature()
	 * @see #getField()
	 * @generated
	 */
	EAttribute getField_Feature();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.Field#getWidget <em>Widget</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Widget</em>'.
	 * @see com.humanfactor.emf.vernacular.model.Field#getWidget()
	 * @see #getField()
	 * @generated
	 */
	EAttribute getField_Widget();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.Field#getLabel <em>Label</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Label</em>'.
	 * @see com.humanfactor.emf.vernacular.model.Field#getLabel()
	 * @see #getField()
	 * @generated
	 */
	EAttribute getField_Label();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.Field#getHelp <em>Help</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Help</em>'.
	 * @see com.humanfactor.emf.vernacular.model.Field#getHelp()
	 * @see #getField()
	 * @generated
	 */
	EAttribute getField_Help();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.Field#getCondition <em>Condition</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Condition</em>'.
	 * @see com.humanfactor.emf.vernacular.model.Field#getCondition()
	 * @see #getField()
	 * @generated
	 */
	EAttribute getField_Condition();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.Field#getEnabledWhen <em>Enabled When</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Enabled When</em>'.
	 * @see com.humanfactor.emf.vernacular.model.Field#getEnabledWhen()
	 * @see #getField()
	 * @generated
	 */
	EAttribute getField_EnabledWhen();

	/**
	 * Returns the meta object for class '{@link com.humanfactor.emf.vernacular.model.FeatureSettings <em>Feature Settings</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for class '<em>Feature Settings</em>'.
	 * @see com.humanfactor.emf.vernacular.model.FeatureSettings
	 * @generated
	 */
	EClass getFeatureSettings();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.FeatureSettings#getName <em>Name</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Name</em>'.
	 * @see com.humanfactor.emf.vernacular.model.FeatureSettings#getName()
	 * @see #getFeatureSettings()
	 * @generated
	 */
	EAttribute getFeatureSettings_Name();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.FeatureSettings#getDisplayName <em>Display Name</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Display Name</em>'.
	 * @see com.humanfactor.emf.vernacular.model.FeatureSettings#getDisplayName()
	 * @see #getFeatureSettings()
	 * @generated
	 */
	EAttribute getFeatureSettings_DisplayName();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.FeatureSettings#getDescription <em>Description</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Description</em>'.
	 * @see com.humanfactor.emf.vernacular.model.FeatureSettings#getDescription()
	 * @see #getFeatureSettings()
	 * @generated
	 */
	EAttribute getFeatureSettings_Description();

	/**
	 * Returns the meta object for the containment reference '{@link com.humanfactor.emf.vernacular.model.FeatureSettings#getGrouping <em>Grouping</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the containment reference '<em>Grouping</em>'.
	 * @see com.humanfactor.emf.vernacular.model.FeatureSettings#getGrouping()
	 * @see #getFeatureSettings()
	 * @generated
	 */
	EReference getFeatureSettings_Grouping();

	/**
	 * Returns the meta object for the containment reference '{@link com.humanfactor.emf.vernacular.model.FeatureSettings#getPartitioning <em>Partitioning</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the containment reference '<em>Partitioning</em>'.
	 * @see com.humanfactor.emf.vernacular.model.FeatureSettings#getPartitioning()
	 * @see #getFeatureSettings()
	 * @generated
	 */
	EReference getFeatureSettings_Partitioning();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.FeatureSettings#getEditor <em>Editor</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Editor</em>'.
	 * @see com.humanfactor.emf.vernacular.model.FeatureSettings#getEditor()
	 * @see #getFeatureSettings()
	 * @generated
	 */
	EAttribute getFeatureSettings_Editor();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.FeatureSettings#getOrder <em>Order</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Order</em>'.
	 * @see com.humanfactor.emf.vernacular.model.FeatureSettings#getOrder()
	 * @see #getFeatureSettings()
	 * @generated
	 */
	EAttribute getFeatureSettings_Order();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.FeatureSettings#getReadOnlyWhen <em>Read Only When</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Read Only When</em>'.
	 * @see com.humanfactor.emf.vernacular.model.FeatureSettings#getReadOnlyWhen()
	 * @see #getFeatureSettings()
	 * @generated
	 */
	EAttribute getFeatureSettings_ReadOnlyWhen();

	/**
	 * Returns the meta object for class '{@link com.humanfactor.emf.vernacular.model.Grouping <em>Grouping</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for class '<em>Grouping</em>'.
	 * @see com.humanfactor.emf.vernacular.model.Grouping
	 * @generated
	 */
	EClass getGrouping();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.Grouping#isGrouped <em>Grouped</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Grouped</em>'.
	 * @see com.humanfactor.emf.vernacular.model.Grouping#isGrouped()
	 * @see #getGrouping()
	 * @generated
	 */
	EAttribute getGrouping_Grouped();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.Grouping#getLabel <em>Label</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Label</em>'.
	 * @see com.humanfactor.emf.vernacular.model.Grouping#getLabel()
	 * @see #getGrouping()
	 * @generated
	 */
	EAttribute getGrouping_Label();

	/**
	 * Returns the meta object for class '{@link com.humanfactor.emf.vernacular.model.Partitioning <em>Partitioning</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for class '<em>Partitioning</em>'.
	 * @see com.humanfactor.emf.vernacular.model.Partitioning
	 * @generated
	 */
	EClass getPartitioning();

	/**
	 * Returns the meta object for class '{@link com.humanfactor.emf.vernacular.model.NoPartitions <em>No Partitions</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for class '<em>No Partitions</em>'.
	 * @see com.humanfactor.emf.vernacular.model.NoPartitions
	 * @generated
	 */
	EClass getNoPartitions();

	/**
	 * Returns the meta object for class '{@link com.humanfactor.emf.vernacular.model.FixedSizePartitions <em>Fixed Size Partitions</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for class '<em>Fixed Size Partitions</em>'.
	 * @see com.humanfactor.emf.vernacular.model.FixedSizePartitions
	 * @generated
	 */
	EClass getFixedSizePartitions();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.FixedSizePartitions#getSize <em>Size</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Size</em>'.
	 * @see com.humanfactor.emf.vernacular.model.FixedSizePartitions#getSize()
	 * @see #getFixedSizePartitions()
	 * @generated
	 */
	EAttribute getFixedSizePartitions_Size();

	/**
	 * Returns the meta object for class '{@link com.humanfactor.emf.vernacular.model.ClassifiedPartitions <em>Classified Partitions</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for class '<em>Classified Partitions</em>'.
	 * @see com.humanfactor.emf.vernacular.model.ClassifiedPartitions
	 * @generated
	 */
	EClass getClassifiedPartitions();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.ClassifiedPartitions#getClassifier <em>Classifier</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Classifier</em>'.
	 * @see com.humanfactor.emf.vernacular.model.ClassifiedPartitions#getClassifier()
	 * @see #getClassifiedPartitions()
	 * @generated
	 */
	EAttribute getClassifiedPartitions_Classifier();

	/**
	 * Returns the meta object for class '{@link com.humanfactor.emf.vernacular.model.EnumSettings <em>Enum Settings</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for class '<em>Enum Settings</em>'.
	 * @see com.humanfactor.emf.vernacular.model.EnumSettings
	 * @generated
	 */
	EClass getEnumSettings();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.EnumSettings#getName <em>Name</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Name</em>'.
	 * @see com.humanfactor.emf.vernacular.model.EnumSettings#getName()
	 * @see #getEnumSettings()
	 * @generated
	 */
	EAttribute getEnumSettings_Name();

	/**
	 * Returns the meta object for the containment reference list '{@link com.humanfactor.emf.vernacular.model.EnumSettings#getLiterals <em>Literals</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the containment reference list '<em>Literals</em>'.
	 * @see com.humanfactor.emf.vernacular.model.EnumSettings#getLiterals()
	 * @see #getEnumSettings()
	 * @generated
	 */
	EReference getEnumSettings_Literals();

	/**
	 * Returns the meta object for class '{@link com.humanfactor.emf.vernacular.model.LiteralSettings <em>Literal Settings</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for class '<em>Literal Settings</em>'.
	 * @see com.humanfactor.emf.vernacular.model.LiteralSettings
	 * @generated
	 */
	EClass getLiteralSettings();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.LiteralSettings#getName <em>Name</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Name</em>'.
	 * @see com.humanfactor.emf.vernacular.model.LiteralSettings#getName()
	 * @see #getLiteralSettings()
	 * @generated
	 */
	EAttribute getLiteralSettings_Name();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.LiteralSettings#getDisplayName <em>Display Name</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Display Name</em>'.
	 * @see com.humanfactor.emf.vernacular.model.LiteralSettings#getDisplayName()
	 * @see #getLiteralSettings()
	 * @generated
	 */
	EAttribute getLiteralSettings_DisplayName();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.LiteralSettings#getDescription <em>Description</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Description</em>'.
	 * @see com.humanfactor.emf.vernacular.model.LiteralSettings#getDescription()
	 * @see #getLiteralSettings()
	 * @generated
	 */
	EAttribute getLiteralSettings_Description();

	/**
	 * Returns the meta object for class '{@link com.humanfactor.emf.vernacular.model.PreferenceSettings <em>Preference Settings</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for class '<em>Preference Settings</em>'.
	 * @see com.humanfactor.emf.vernacular.model.PreferenceSettings
	 * @generated
	 */
	EClass getPreferenceSettings();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.PreferenceSettings#getName <em>Name</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Name</em>'.
	 * @see com.humanfactor.emf.vernacular.model.PreferenceSettings#getName()
	 * @see #getPreferenceSettings()
	 * @generated
	 */
	EAttribute getPreferenceSettings_Name();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.PreferenceSettings#getType <em>Type</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Type</em>'.
	 * @see com.humanfactor.emf.vernacular.model.PreferenceSettings#getType()
	 * @see #getPreferenceSettings()
	 * @generated
	 */
	EAttribute getPreferenceSettings_Type();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.PreferenceSettings#getDefaultValue <em>Default Value</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Default Value</em>'.
	 * @see com.humanfactor.emf.vernacular.model.PreferenceSettings#getDefaultValue()
	 * @see #getPreferenceSettings()
	 * @generated
	 */
	EAttribute getPreferenceSettings_DefaultValue();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.PreferenceSettings#getLabel <em>Label</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Label</em>'.
	 * @see com.humanfactor.emf.vernacular.model.PreferenceSettings#getLabel()
	 * @see #getPreferenceSettings()
	 * @generated
	 */
	EAttribute getPreferenceSettings_Label();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.PreferenceSettings#getCategory <em>Category</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Category</em>'.
	 * @see com.humanfactor.emf.vernacular.model.PreferenceSettings#getCategory()
	 * @see #getPreferenceSettings()
	 * @generated
	 */
	EAttribute getPreferenceSettings_Category();

	/**
	 * Returns the meta object for the attribute list '{@link com.humanfactor.emf.vernacular.model.PreferenceSettings#getChoices <em>Choices</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute list '<em>Choices</em>'.
	 * @see com.humanfactor.emf.vernacular.model.PreferenceSettings#getChoices()
	 * @see #getPreferenceSettings()
	 * @generated
	 */
	EAttribute getPreferenceSettings_Choices();

	/**
	 * Returns the meta object for class '{@link com.humanfactor.emf.vernacular.model.DiagramSettings <em>Diagram Settings</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for class '<em>Diagram Settings</em>'.
	 * @see com.humanfactor.emf.vernacular.model.DiagramSettings
	 * @generated
	 */
	EClass getDiagramSettings();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.DiagramSettings#getName <em>Name</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Name</em>'.
	 * @see com.humanfactor.emf.vernacular.model.DiagramSettings#getName()
	 * @see #getDiagramSettings()
	 * @generated
	 */
	EAttribute getDiagramSettings_Name();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.DiagramSettings#getLayout <em>Layout</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Layout</em>'.
	 * @see com.humanfactor.emf.vernacular.model.DiagramSettings#getLayout()
	 * @see #getDiagramSettings()
	 * @generated
	 */
	EAttribute getDiagramSettings_Layout();

	/**
	 * Returns the meta object for the containment reference list '{@link com.humanfactor.emf.vernacular.model.DiagramSettings#getNodes <em>Nodes</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the containment reference list '<em>Nodes</em>'.
	 * @see com.humanfactor.emf.vernacular.model.DiagramSettings#getNodes()
	 * @see #getDiagramSettings()
	 * @generated
	 */
	EReference getDiagramSettings_Nodes();

	/**
	 * Returns the meta object for the containment reference list '{@link com.humanfactor.emf.vernacular.model.DiagramSettings#getEdges <em>Edges</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the containment reference list '<em>Edges</em>'.
	 * @see com.humanfactor.emf.vernacular.model.DiagramSettings#getEdges()
	 * @see #getDiagramSettings()
	 * @generated
	 */
	EReference getDiagramSettings_Edges();

	/**
	 * Returns the meta object for class '{@link com.humanfactor.emf.vernacular.model.NodeSettings <em>Node Settings</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for class '<em>Node Settings</em>'.
	 * @see com.humanfactor.emf.vernacular.model.NodeSettings
	 * @generated
	 */
	EClass getNodeSettings();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.NodeSettings#getPath <em>Path</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Path</em>'.
	 * @see com.humanfactor.emf.vernacular.model.NodeSettings#getPath()
	 * @see #getNodeSettings()
	 * @generated
	 */
	EAttribute getNodeSettings_Path();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.NodeSettings#getType <em>Type</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Type</em>'.
	 * @see com.humanfactor.emf.vernacular.model.NodeSettings#getType()
	 * @see #getNodeSettings()
	 * @generated
	 */
	EAttribute getNodeSettings_Type();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.NodeSettings#getTool <em>Tool</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Tool</em>'.
	 * @see com.humanfactor.emf.vernacular.model.NodeSettings#getTool()
	 * @see #getNodeSettings()
	 * @generated
	 */
	EAttribute getNodeSettings_Tool();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.NodeSettings#getShape <em>Shape</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Shape</em>'.
	 * @see com.humanfactor.emf.vernacular.model.NodeSettings#getShape()
	 * @see #getNodeSettings()
	 * @generated
	 */
	EAttribute getNodeSettings_Shape();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.NodeSettings#getWidth <em>Width</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Width</em>'.
	 * @see com.humanfactor.emf.vernacular.model.NodeSettings#getWidth()
	 * @see #getNodeSettings()
	 * @generated
	 */
	EAttribute getNodeSettings_Width();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.NodeSettings#getHeight <em>Height</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Height</em>'.
	 * @see com.humanfactor.emf.vernacular.model.NodeSettings#getHeight()
	 * @see #getNodeSettings()
	 * @generated
	 */
	EAttribute getNodeSettings_Height();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.NodeSettings#getForeground <em>Foreground</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Foreground</em>'.
	 * @see com.humanfactor.emf.vernacular.model.NodeSettings#getForeground()
	 * @see #getNodeSettings()
	 * @generated
	 */
	EAttribute getNodeSettings_Foreground();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.NodeSettings#getBackground <em>Background</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Background</em>'.
	 * @see com.humanfactor.emf.vernacular.model.NodeSettings#getBackground()
	 * @see #getNodeSettings()
	 * @generated
	 */
	EAttribute getNodeSettings_Background();

	/**
	 * Returns the meta object for the containment reference list '{@link com.humanfactor.emf.vernacular.model.NodeSettings#getStyles <em>Styles</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the containment reference list '<em>Styles</em>'.
	 * @see com.humanfactor.emf.vernacular.model.NodeSettings#getStyles()
	 * @see #getNodeSettings()
	 * @generated
	 */
	EReference getNodeSettings_Styles();

	/**
	 * Returns the meta object for the containment reference list '{@link com.humanfactor.emf.vernacular.model.NodeSettings#getNodes <em>Nodes</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the containment reference list '<em>Nodes</em>'.
	 * @see com.humanfactor.emf.vernacular.model.NodeSettings#getNodes()
	 * @see #getNodeSettings()
	 * @generated
	 */
	EReference getNodeSettings_Nodes();

	/**
	 * Returns the meta object for class '{@link com.humanfactor.emf.vernacular.model.EdgeSettings <em>Edge Settings</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for class '<em>Edge Settings</em>'.
	 * @see com.humanfactor.emf.vernacular.model.EdgeSettings
	 * @generated
	 */
	EClass getEdgeSettings();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.EdgeSettings#getSource <em>Source</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Source</em>'.
	 * @see com.humanfactor.emf.vernacular.model.EdgeSettings#getSource()
	 * @see #getEdgeSettings()
	 * @generated
	 */
	EAttribute getEdgeSettings_Source();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.EdgeSettings#getReference <em>Reference</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Reference</em>'.
	 * @see com.humanfactor.emf.vernacular.model.EdgeSettings#getReference()
	 * @see #getEdgeSettings()
	 * @generated
	 */
	EAttribute getEdgeSettings_Reference();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.EdgeSettings#getTool <em>Tool</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Tool</em>'.
	 * @see com.humanfactor.emf.vernacular.model.EdgeSettings#getTool()
	 * @see #getEdgeSettings()
	 * @generated
	 */
	EAttribute getEdgeSettings_Tool();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.EdgeSettings#getLineStyle <em>Line Style</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Line Style</em>'.
	 * @see com.humanfactor.emf.vernacular.model.EdgeSettings#getLineStyle()
	 * @see #getEdgeSettings()
	 * @generated
	 */
	EAttribute getEdgeSettings_LineStyle();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.EdgeSettings#getLineWidth <em>Line Width</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Line Width</em>'.
	 * @see com.humanfactor.emf.vernacular.model.EdgeSettings#getLineWidth()
	 * @see #getEdgeSettings()
	 * @generated
	 */
	EAttribute getEdgeSettings_LineWidth();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.EdgeSettings#getArrow <em>Arrow</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Arrow</em>'.
	 * @see com.humanfactor.emf.vernacular.model.EdgeSettings#getArrow()
	 * @see #getEdgeSettings()
	 * @generated
	 */
	EAttribute getEdgeSettings_Arrow();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.EdgeSettings#getForeground <em>Foreground</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Foreground</em>'.
	 * @see com.humanfactor.emf.vernacular.model.EdgeSettings#getForeground()
	 * @see #getEdgeSettings()
	 * @generated
	 */
	EAttribute getEdgeSettings_Foreground();

	/**
	 * Returns the meta object for the containment reference list '{@link com.humanfactor.emf.vernacular.model.EdgeSettings#getStyles <em>Styles</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the containment reference list '<em>Styles</em>'.
	 * @see com.humanfactor.emf.vernacular.model.EdgeSettings#getStyles()
	 * @see #getEdgeSettings()
	 * @generated
	 */
	EReference getEdgeSettings_Styles();

	/**
	 * Returns the meta object for class '{@link com.humanfactor.emf.vernacular.model.StyleSettings <em>Style Settings</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for class '<em>Style Settings</em>'.
	 * @see com.humanfactor.emf.vernacular.model.StyleSettings
	 * @generated
	 */
	EClass getStyleSettings();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.StyleSettings#getCondition <em>Condition</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Condition</em>'.
	 * @see com.humanfactor.emf.vernacular.model.StyleSettings#getCondition()
	 * @see #getStyleSettings()
	 * @generated
	 */
	EAttribute getStyleSettings_Condition();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.StyleSettings#getShape <em>Shape</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Shape</em>'.
	 * @see com.humanfactor.emf.vernacular.model.StyleSettings#getShape()
	 * @see #getStyleSettings()
	 * @generated
	 */
	EAttribute getStyleSettings_Shape();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.StyleSettings#getForeground <em>Foreground</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Foreground</em>'.
	 * @see com.humanfactor.emf.vernacular.model.StyleSettings#getForeground()
	 * @see #getStyleSettings()
	 * @generated
	 */
	EAttribute getStyleSettings_Foreground();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.StyleSettings#getBackground <em>Background</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Background</em>'.
	 * @see com.humanfactor.emf.vernacular.model.StyleSettings#getBackground()
	 * @see #getStyleSettings()
	 * @generated
	 */
	EAttribute getStyleSettings_Background();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.StyleSettings#getLineStyle <em>Line Style</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Line Style</em>'.
	 * @see com.humanfactor.emf.vernacular.model.StyleSettings#getLineStyle()
	 * @see #getStyleSettings()
	 * @generated
	 */
	EAttribute getStyleSettings_LineStyle();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.StyleSettings#getLineWidth <em>Line Width</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Line Width</em>'.
	 * @see com.humanfactor.emf.vernacular.model.StyleSettings#getLineWidth()
	 * @see #getStyleSettings()
	 * @generated
	 */
	EAttribute getStyleSettings_LineWidth();

	/**
	 * Returns the meta object for enum '{@link com.humanfactor.emf.vernacular.model.Corner <em>Corner</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for enum '<em>Corner</em>'.
	 * @see com.humanfactor.emf.vernacular.model.Corner
	 * @generated
	 */
	EEnum getCorner();

	/**
	 * Returns the meta object for enum '{@link com.humanfactor.emf.vernacular.model.PreferenceKind <em>Preference Kind</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for enum '<em>Preference Kind</em>'.
	 * @see com.humanfactor.emf.vernacular.model.PreferenceKind
	 * @generated
	 */
	EEnum getPreferenceKind();

	/**
	 * Returns the meta object for enum '{@link com.humanfactor.emf.vernacular.model.DiagramLayout <em>Diagram Layout</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for enum '<em>Diagram Layout</em>'.
	 * @see com.humanfactor.emf.vernacular.model.DiagramLayout
	 * @generated
	 */
	EEnum getDiagramLayout();

	/**
	 * Returns the meta object for enum '{@link com.humanfactor.emf.vernacular.model.NodeShape <em>Node Shape</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for enum '<em>Node Shape</em>'.
	 * @see com.humanfactor.emf.vernacular.model.NodeShape
	 * @generated
	 */
	EEnum getNodeShape();

	/**
	 * Returns the meta object for enum '{@link com.humanfactor.emf.vernacular.model.LineStyle <em>Line Style</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for enum '<em>Line Style</em>'.
	 * @see com.humanfactor.emf.vernacular.model.LineStyle
	 * @generated
	 */
	EEnum getLineStyle();

	/**
	 * Returns the meta object for enum '{@link com.humanfactor.emf.vernacular.model.ArrowStyle <em>Arrow Style</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for enum '<em>Arrow Style</em>'.
	 * @see com.humanfactor.emf.vernacular.model.ArrowStyle
	 * @generated
	 */
	EEnum getArrowStyle();

	/**
	 * Returns the factory that creates the instances of the model.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the factory that creates the instances of the model.
	 * @generated
	 */
	VernacularFactory getVernacularFactory();

	/**
	 * <!-- begin-user-doc -->
	 * Defines literals for the meta objects that represent
	 * <ul>
	 *   <li>each class,</li>
	 *   <li>each feature of each class,</li>
	 *   <li>each operation of each class,</li>
	 *   <li>each enum,</li>
	 *   <li>and each data type</li>
	 * </ul>
	 * <!-- end-user-doc -->
	 * @generated
	 */
	interface Literals {
		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.model.impl.VernacularModelImpl <em>Model</em>}' class.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.model.impl.VernacularModelImpl
		 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getVernacularModel()
		 * @generated
		 */
		EClass VERNACULAR_MODEL = eINSTANCE.getVernacularModel();

		/**
		 * The meta object literal for the '<em><b>Package URI</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute VERNACULAR_MODEL__PACKAGE_URI = eINSTANCE.getVernacularModel_PackageURI();

		/**
		 * The meta object literal for the '<em><b>Model Version</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute VERNACULAR_MODEL__MODEL_VERSION = eINSTANCE.getVernacularModel_ModelVersion();

		/**
		 * The meta object literal for the '<em><b>Classes</b></em>' containment reference list feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference VERNACULAR_MODEL__CLASSES = eINSTANCE.getVernacularModel_Classes();

		/**
		 * The meta object literal for the '<em><b>Enums</b></em>' containment reference list feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference VERNACULAR_MODEL__ENUMS = eINSTANCE.getVernacularModel_Enums();

		/**
		 * The meta object literal for the '<em><b>Preferences</b></em>' containment reference list feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference VERNACULAR_MODEL__PREFERENCES = eINSTANCE.getVernacularModel_Preferences();

		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.model.impl.ClassSettingsImpl <em>Class Settings</em>}' class.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.model.impl.ClassSettingsImpl
		 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getClassSettings()
		 * @generated
		 */
		EClass CLASS_SETTINGS = eINSTANCE.getClassSettings();

		/**
		 * The meta object literal for the '<em><b>Name</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute CLASS_SETTINGS__NAME = eINSTANCE.getClassSettings_Name();

		/**
		 * The meta object literal for the '<em><b>Label</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute CLASS_SETTINGS__LABEL = eINSTANCE.getClassSettings_Label();

		/**
		 * The meta object literal for the '<em><b>Tooltip</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute CLASS_SETTINGS__TOOLTIP = eINSTANCE.getClassSettings_Tooltip();

		/**
		 * The meta object literal for the '<em><b>Image</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute CLASS_SETTINGS__IMAGE = eINSTANCE.getClassSettings_Image();

		/**
		 * The meta object literal for the '<em><b>Decorators</b></em>' containment reference list feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference CLASS_SETTINGS__DECORATORS = eINSTANCE.getClassSettings_Decorators();

		/**
		 * The meta object literal for the '<em><b>Display Name</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute CLASS_SETTINGS__DISPLAY_NAME = eINSTANCE.getClassSettings_DisplayName();

		/**
		 * The meta object literal for the '<em><b>Plural Name</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute CLASS_SETTINGS__PLURAL_NAME = eINSTANCE.getClassSettings_PluralName();

		/**
		 * The meta object literal for the '<em><b>Description</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute CLASS_SETTINGS__DESCRIPTION = eINSTANCE.getClassSettings_Description();

		/**
		 * The meta object literal for the '<em><b>Hidden</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute CLASS_SETTINGS__HIDDEN = eINSTANCE.getClassSettings_Hidden();

		/**
		 * The meta object literal for the '<em><b>Filters</b></em>' containment reference list feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference CLASS_SETTINGS__FILTERS = eINSTANCE.getClassSettings_Filters();

		/**
		 * The meta object literal for the '<em><b>Actions</b></em>' containment reference list feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference CLASS_SETTINGS__ACTIONS = eINSTANCE.getClassSettings_Actions();

		/**
		 * The meta object literal for the '<em><b>Group References</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute CLASS_SETTINGS__GROUP_REFERENCES = eINSTANCE.getClassSettings_GroupReferences();

		/**
		 * The meta object literal for the '<em><b>Navigator</b></em>' containment reference list feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference CLASS_SETTINGS__NAVIGATOR = eINSTANCE.getClassSettings_Navigator();

		/**
		 * The meta object literal for the '<em><b>Columns</b></em>' containment reference list feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference CLASS_SETTINGS__COLUMNS = eINSTANCE.getClassSettings_Columns();

		/**
		 * The meta object literal for the '<em><b>Tree Columns</b></em>' containment reference list feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference CLASS_SETTINGS__TREE_COLUMNS = eINSTANCE.getClassSettings_TreeColumns();

		/**
		 * The meta object literal for the '<em><b>Wizard</b></em>' containment reference list feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference CLASS_SETTINGS__WIZARD = eINSTANCE.getClassSettings_Wizard();

		/**
		 * The meta object literal for the '<em><b>Form</b></em>' containment reference list feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference CLASS_SETTINGS__FORM = eINSTANCE.getClassSettings_Form();

		/**
		 * The meta object literal for the '<em><b>Diagrams</b></em>' containment reference list feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference CLASS_SETTINGS__DIAGRAMS = eINSTANCE.getClassSettings_Diagrams();

		/**
		 * The meta object literal for the '<em><b>Features</b></em>' containment reference list feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference CLASS_SETTINGS__FEATURES = eINSTANCE.getClassSettings_Features();

		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.model.impl.DecoratorSettingsImpl <em>Decorator Settings</em>}' class.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.model.impl.DecoratorSettingsImpl
		 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getDecoratorSettings()
		 * @generated
		 */
		EClass DECORATOR_SETTINGS = eINSTANCE.getDecoratorSettings();

		/**
		 * The meta object literal for the '<em><b>Condition</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute DECORATOR_SETTINGS__CONDITION = eINSTANCE.getDecoratorSettings_Condition();

		/**
		 * The meta object literal for the '<em><b>Image</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute DECORATOR_SETTINGS__IMAGE = eINSTANCE.getDecoratorSettings_Image();

		/**
		 * The meta object literal for the '<em><b>Corner</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute DECORATOR_SETTINGS__CORNER = eINSTANCE.getDecoratorSettings_Corner();

		/**
		 * The meta object literal for the '<em><b>Priority</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute DECORATOR_SETTINGS__PRIORITY = eINSTANCE.getDecoratorSettings_Priority();

		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.model.impl.ActionSettingsImpl <em>Action Settings</em>}' class.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.model.impl.ActionSettingsImpl
		 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getActionSettings()
		 * @generated
		 */
		EClass ACTION_SETTINGS = eINSTANCE.getActionSettings();

		/**
		 * The meta object literal for the '<em><b>Id</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute ACTION_SETTINGS__ID = eINSTANCE.getActionSettings_Id();

		/**
		 * The meta object literal for the '<em><b>Label</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute ACTION_SETTINGS__LABEL = eINSTANCE.getActionSettings_Label();

		/**
		 * The meta object literal for the '<em><b>Values</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute ACTION_SETTINGS__VALUES = eINSTANCE.getActionSettings_Values();

		/**
		 * The meta object literal for the '<em><b>Condition</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute ACTION_SETTINGS__CONDITION = eINSTANCE.getActionSettings_Condition();

		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.model.impl.FilterSettingsImpl <em>Filter Settings</em>}' class.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.model.impl.FilterSettingsImpl
		 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getFilterSettings()
		 * @generated
		 */
		EClass FILTER_SETTINGS = eINSTANCE.getFilterSettings();

		/**
		 * The meta object literal for the '<em><b>Name</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute FILTER_SETTINGS__NAME = eINSTANCE.getFilterSettings_Name();

		/**
		 * The meta object literal for the '<em><b>Condition</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute FILTER_SETTINGS__CONDITION = eINSTANCE.getFilterSettings_Condition();

		/**
		 * The meta object literal for the '<em><b>On</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute FILTER_SETTINGS__ON = eINSTANCE.getFilterSettings_On();

		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.model.impl.NavigatorTabImpl <em>Navigator Tab</em>}' class.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.model.impl.NavigatorTabImpl
		 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getNavigatorTab()
		 * @generated
		 */
		EClass NAVIGATOR_TAB = eINSTANCE.getNavigatorTab();

		/**
		 * The meta object literal for the '<em><b>Title</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute NAVIGATOR_TAB__TITLE = eINSTANCE.getNavigatorTab_Title();

		/**
		 * The meta object literal for the '<em><b>References</b></em>' attribute list feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute NAVIGATOR_TAB__REFERENCES = eINSTANCE.getNavigatorTab_References();

		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.model.impl.ColumnImpl <em>Column</em>}' class.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.model.impl.ColumnImpl
		 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getColumn()
		 * @generated
		 */
		EClass COLUMN = eINSTANCE.getColumn();

		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.model.impl.LabelColumnImpl <em>Label Column</em>}' class.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.model.impl.LabelColumnImpl
		 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getLabelColumn()
		 * @generated
		 */
		EClass LABEL_COLUMN = eINSTANCE.getLabelColumn();

		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.model.impl.FeatureColumnImpl <em>Feature Column</em>}' class.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.model.impl.FeatureColumnImpl
		 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getFeatureColumn()
		 * @generated
		 */
		EClass FEATURE_COLUMN = eINSTANCE.getFeatureColumn();

		/**
		 * The meta object literal for the '<em><b>Feature</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute FEATURE_COLUMN__FEATURE = eINSTANCE.getFeatureColumn_Feature();

		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.model.impl.WizardPageImpl <em>Wizard Page</em>}' class.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.model.impl.WizardPageImpl
		 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getWizardPage()
		 * @generated
		 */
		EClass WIZARD_PAGE = eINSTANCE.getWizardPage();

		/**
		 * The meta object literal for the '<em><b>Title</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute WIZARD_PAGE__TITLE = eINSTANCE.getWizardPage_Title();

		/**
		 * The meta object literal for the '<em><b>Features</b></em>' attribute list feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute WIZARD_PAGE__FEATURES = eINSTANCE.getWizardPage_Features();

		/**
		 * The meta object literal for the '<em><b>Sections</b></em>' containment reference list feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference WIZARD_PAGE__SECTIONS = eINSTANCE.getWizardPage_Sections();

		/**
		 * The meta object literal for the '<em><b>Condition</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute WIZARD_PAGE__CONDITION = eINSTANCE.getWizardPage_Condition();

		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.model.impl.SectionImpl <em>Section</em>}' class.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.model.impl.SectionImpl
		 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getSection()
		 * @generated
		 */
		EClass SECTION = eINSTANCE.getSection();

		/**
		 * The meta object literal for the '<em><b>Title</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute SECTION__TITLE = eINSTANCE.getSection_Title();

		/**
		 * The meta object literal for the '<em><b>Columns</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute SECTION__COLUMNS = eINSTANCE.getSection_Columns();

		/**
		 * The meta object literal for the '<em><b>Fields</b></em>' containment reference list feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference SECTION__FIELDS = eINSTANCE.getSection_Fields();

		/**
		 * The meta object literal for the '<em><b>Condition</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute SECTION__CONDITION = eINSTANCE.getSection_Condition();

		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.model.impl.FieldImpl <em>Field</em>}' class.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.model.impl.FieldImpl
		 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getField()
		 * @generated
		 */
		EClass FIELD = eINSTANCE.getField();

		/**
		 * The meta object literal for the '<em><b>Feature</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute FIELD__FEATURE = eINSTANCE.getField_Feature();

		/**
		 * The meta object literal for the '<em><b>Widget</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute FIELD__WIDGET = eINSTANCE.getField_Widget();

		/**
		 * The meta object literal for the '<em><b>Label</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute FIELD__LABEL = eINSTANCE.getField_Label();

		/**
		 * The meta object literal for the '<em><b>Help</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute FIELD__HELP = eINSTANCE.getField_Help();

		/**
		 * The meta object literal for the '<em><b>Condition</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute FIELD__CONDITION = eINSTANCE.getField_Condition();

		/**
		 * The meta object literal for the '<em><b>Enabled When</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute FIELD__ENABLED_WHEN = eINSTANCE.getField_EnabledWhen();

		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.model.impl.FeatureSettingsImpl <em>Feature Settings</em>}' class.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.model.impl.FeatureSettingsImpl
		 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getFeatureSettings()
		 * @generated
		 */
		EClass FEATURE_SETTINGS = eINSTANCE.getFeatureSettings();

		/**
		 * The meta object literal for the '<em><b>Name</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute FEATURE_SETTINGS__NAME = eINSTANCE.getFeatureSettings_Name();

		/**
		 * The meta object literal for the '<em><b>Display Name</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute FEATURE_SETTINGS__DISPLAY_NAME = eINSTANCE.getFeatureSettings_DisplayName();

		/**
		 * The meta object literal for the '<em><b>Description</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute FEATURE_SETTINGS__DESCRIPTION = eINSTANCE.getFeatureSettings_Description();

		/**
		 * The meta object literal for the '<em><b>Grouping</b></em>' containment reference feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference FEATURE_SETTINGS__GROUPING = eINSTANCE.getFeatureSettings_Grouping();

		/**
		 * The meta object literal for the '<em><b>Partitioning</b></em>' containment reference feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference FEATURE_SETTINGS__PARTITIONING = eINSTANCE.getFeatureSettings_Partitioning();

		/**
		 * The meta object literal for the '<em><b>Editor</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute FEATURE_SETTINGS__EDITOR = eINSTANCE.getFeatureSettings_Editor();

		/**
		 * The meta object literal for the '<em><b>Order</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute FEATURE_SETTINGS__ORDER = eINSTANCE.getFeatureSettings_Order();

		/**
		 * The meta object literal for the '<em><b>Read Only When</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute FEATURE_SETTINGS__READ_ONLY_WHEN = eINSTANCE.getFeatureSettings_ReadOnlyWhen();

		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.model.impl.GroupingImpl <em>Grouping</em>}' class.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.model.impl.GroupingImpl
		 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getGrouping()
		 * @generated
		 */
		EClass GROUPING = eINSTANCE.getGrouping();

		/**
		 * The meta object literal for the '<em><b>Grouped</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute GROUPING__GROUPED = eINSTANCE.getGrouping_Grouped();

		/**
		 * The meta object literal for the '<em><b>Label</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute GROUPING__LABEL = eINSTANCE.getGrouping_Label();

		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.model.impl.PartitioningImpl <em>Partitioning</em>}' class.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.model.impl.PartitioningImpl
		 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getPartitioning()
		 * @generated
		 */
		EClass PARTITIONING = eINSTANCE.getPartitioning();

		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.model.impl.NoPartitionsImpl <em>No Partitions</em>}' class.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.model.impl.NoPartitionsImpl
		 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getNoPartitions()
		 * @generated
		 */
		EClass NO_PARTITIONS = eINSTANCE.getNoPartitions();

		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.model.impl.FixedSizePartitionsImpl <em>Fixed Size Partitions</em>}' class.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.model.impl.FixedSizePartitionsImpl
		 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getFixedSizePartitions()
		 * @generated
		 */
		EClass FIXED_SIZE_PARTITIONS = eINSTANCE.getFixedSizePartitions();

		/**
		 * The meta object literal for the '<em><b>Size</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute FIXED_SIZE_PARTITIONS__SIZE = eINSTANCE.getFixedSizePartitions_Size();

		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.model.impl.ClassifiedPartitionsImpl <em>Classified Partitions</em>}' class.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.model.impl.ClassifiedPartitionsImpl
		 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getClassifiedPartitions()
		 * @generated
		 */
		EClass CLASSIFIED_PARTITIONS = eINSTANCE.getClassifiedPartitions();

		/**
		 * The meta object literal for the '<em><b>Classifier</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute CLASSIFIED_PARTITIONS__CLASSIFIER = eINSTANCE.getClassifiedPartitions_Classifier();

		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.model.impl.EnumSettingsImpl <em>Enum Settings</em>}' class.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.model.impl.EnumSettingsImpl
		 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getEnumSettings()
		 * @generated
		 */
		EClass ENUM_SETTINGS = eINSTANCE.getEnumSettings();

		/**
		 * The meta object literal for the '<em><b>Name</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute ENUM_SETTINGS__NAME = eINSTANCE.getEnumSettings_Name();

		/**
		 * The meta object literal for the '<em><b>Literals</b></em>' containment reference list feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference ENUM_SETTINGS__LITERALS = eINSTANCE.getEnumSettings_Literals();

		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.model.impl.LiteralSettingsImpl <em>Literal Settings</em>}' class.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.model.impl.LiteralSettingsImpl
		 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getLiteralSettings()
		 * @generated
		 */
		EClass LITERAL_SETTINGS = eINSTANCE.getLiteralSettings();

		/**
		 * The meta object literal for the '<em><b>Name</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute LITERAL_SETTINGS__NAME = eINSTANCE.getLiteralSettings_Name();

		/**
		 * The meta object literal for the '<em><b>Display Name</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute LITERAL_SETTINGS__DISPLAY_NAME = eINSTANCE.getLiteralSettings_DisplayName();

		/**
		 * The meta object literal for the '<em><b>Description</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute LITERAL_SETTINGS__DESCRIPTION = eINSTANCE.getLiteralSettings_Description();

		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.model.impl.PreferenceSettingsImpl <em>Preference Settings</em>}' class.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.model.impl.PreferenceSettingsImpl
		 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getPreferenceSettings()
		 * @generated
		 */
		EClass PREFERENCE_SETTINGS = eINSTANCE.getPreferenceSettings();

		/**
		 * The meta object literal for the '<em><b>Name</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute PREFERENCE_SETTINGS__NAME = eINSTANCE.getPreferenceSettings_Name();

		/**
		 * The meta object literal for the '<em><b>Type</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute PREFERENCE_SETTINGS__TYPE = eINSTANCE.getPreferenceSettings_Type();

		/**
		 * The meta object literal for the '<em><b>Default Value</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute PREFERENCE_SETTINGS__DEFAULT_VALUE = eINSTANCE.getPreferenceSettings_DefaultValue();

		/**
		 * The meta object literal for the '<em><b>Label</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute PREFERENCE_SETTINGS__LABEL = eINSTANCE.getPreferenceSettings_Label();

		/**
		 * The meta object literal for the '<em><b>Category</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute PREFERENCE_SETTINGS__CATEGORY = eINSTANCE.getPreferenceSettings_Category();

		/**
		 * The meta object literal for the '<em><b>Choices</b></em>' attribute list feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute PREFERENCE_SETTINGS__CHOICES = eINSTANCE.getPreferenceSettings_Choices();

		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.model.impl.DiagramSettingsImpl <em>Diagram Settings</em>}' class.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.model.impl.DiagramSettingsImpl
		 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getDiagramSettings()
		 * @generated
		 */
		EClass DIAGRAM_SETTINGS = eINSTANCE.getDiagramSettings();

		/**
		 * The meta object literal for the '<em><b>Name</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute DIAGRAM_SETTINGS__NAME = eINSTANCE.getDiagramSettings_Name();

		/**
		 * The meta object literal for the '<em><b>Layout</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute DIAGRAM_SETTINGS__LAYOUT = eINSTANCE.getDiagramSettings_Layout();

		/**
		 * The meta object literal for the '<em><b>Nodes</b></em>' containment reference list feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference DIAGRAM_SETTINGS__NODES = eINSTANCE.getDiagramSettings_Nodes();

		/**
		 * The meta object literal for the '<em><b>Edges</b></em>' containment reference list feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference DIAGRAM_SETTINGS__EDGES = eINSTANCE.getDiagramSettings_Edges();

		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.model.impl.NodeSettingsImpl <em>Node Settings</em>}' class.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.model.impl.NodeSettingsImpl
		 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getNodeSettings()
		 * @generated
		 */
		EClass NODE_SETTINGS = eINSTANCE.getNodeSettings();

		/**
		 * The meta object literal for the '<em><b>Path</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute NODE_SETTINGS__PATH = eINSTANCE.getNodeSettings_Path();

		/**
		 * The meta object literal for the '<em><b>Type</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute NODE_SETTINGS__TYPE = eINSTANCE.getNodeSettings_Type();

		/**
		 * The meta object literal for the '<em><b>Tool</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute NODE_SETTINGS__TOOL = eINSTANCE.getNodeSettings_Tool();

		/**
		 * The meta object literal for the '<em><b>Shape</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute NODE_SETTINGS__SHAPE = eINSTANCE.getNodeSettings_Shape();

		/**
		 * The meta object literal for the '<em><b>Width</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute NODE_SETTINGS__WIDTH = eINSTANCE.getNodeSettings_Width();

		/**
		 * The meta object literal for the '<em><b>Height</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute NODE_SETTINGS__HEIGHT = eINSTANCE.getNodeSettings_Height();

		/**
		 * The meta object literal for the '<em><b>Foreground</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute NODE_SETTINGS__FOREGROUND = eINSTANCE.getNodeSettings_Foreground();

		/**
		 * The meta object literal for the '<em><b>Background</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute NODE_SETTINGS__BACKGROUND = eINSTANCE.getNodeSettings_Background();

		/**
		 * The meta object literal for the '<em><b>Styles</b></em>' containment reference list feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference NODE_SETTINGS__STYLES = eINSTANCE.getNodeSettings_Styles();

		/**
		 * The meta object literal for the '<em><b>Nodes</b></em>' containment reference list feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference NODE_SETTINGS__NODES = eINSTANCE.getNodeSettings_Nodes();

		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.model.impl.EdgeSettingsImpl <em>Edge Settings</em>}' class.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.model.impl.EdgeSettingsImpl
		 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getEdgeSettings()
		 * @generated
		 */
		EClass EDGE_SETTINGS = eINSTANCE.getEdgeSettings();

		/**
		 * The meta object literal for the '<em><b>Source</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute EDGE_SETTINGS__SOURCE = eINSTANCE.getEdgeSettings_Source();

		/**
		 * The meta object literal for the '<em><b>Reference</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute EDGE_SETTINGS__REFERENCE = eINSTANCE.getEdgeSettings_Reference();

		/**
		 * The meta object literal for the '<em><b>Tool</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute EDGE_SETTINGS__TOOL = eINSTANCE.getEdgeSettings_Tool();

		/**
		 * The meta object literal for the '<em><b>Line Style</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute EDGE_SETTINGS__LINE_STYLE = eINSTANCE.getEdgeSettings_LineStyle();

		/**
		 * The meta object literal for the '<em><b>Line Width</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute EDGE_SETTINGS__LINE_WIDTH = eINSTANCE.getEdgeSettings_LineWidth();

		/**
		 * The meta object literal for the '<em><b>Arrow</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute EDGE_SETTINGS__ARROW = eINSTANCE.getEdgeSettings_Arrow();

		/**
		 * The meta object literal for the '<em><b>Foreground</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute EDGE_SETTINGS__FOREGROUND = eINSTANCE.getEdgeSettings_Foreground();

		/**
		 * The meta object literal for the '<em><b>Styles</b></em>' containment reference list feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference EDGE_SETTINGS__STYLES = eINSTANCE.getEdgeSettings_Styles();

		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.model.impl.StyleSettingsImpl <em>Style Settings</em>}' class.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.model.impl.StyleSettingsImpl
		 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getStyleSettings()
		 * @generated
		 */
		EClass STYLE_SETTINGS = eINSTANCE.getStyleSettings();

		/**
		 * The meta object literal for the '<em><b>Condition</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute STYLE_SETTINGS__CONDITION = eINSTANCE.getStyleSettings_Condition();

		/**
		 * The meta object literal for the '<em><b>Shape</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute STYLE_SETTINGS__SHAPE = eINSTANCE.getStyleSettings_Shape();

		/**
		 * The meta object literal for the '<em><b>Foreground</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute STYLE_SETTINGS__FOREGROUND = eINSTANCE.getStyleSettings_Foreground();

		/**
		 * The meta object literal for the '<em><b>Background</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute STYLE_SETTINGS__BACKGROUND = eINSTANCE.getStyleSettings_Background();

		/**
		 * The meta object literal for the '<em><b>Line Style</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute STYLE_SETTINGS__LINE_STYLE = eINSTANCE.getStyleSettings_LineStyle();

		/**
		 * The meta object literal for the '<em><b>Line Width</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute STYLE_SETTINGS__LINE_WIDTH = eINSTANCE.getStyleSettings_LineWidth();

		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.model.Corner <em>Corner</em>}' enum.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.model.Corner
		 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getCorner()
		 * @generated
		 */
		EEnum CORNER = eINSTANCE.getCorner();

		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.model.PreferenceKind <em>Preference Kind</em>}' enum.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.model.PreferenceKind
		 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getPreferenceKind()
		 * @generated
		 */
		EEnum PREFERENCE_KIND = eINSTANCE.getPreferenceKind();

		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.model.DiagramLayout <em>Diagram Layout</em>}' enum.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.model.DiagramLayout
		 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getDiagramLayout()
		 * @generated
		 */
		EEnum DIAGRAM_LAYOUT = eINSTANCE.getDiagramLayout();

		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.model.NodeShape <em>Node Shape</em>}' enum.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.model.NodeShape
		 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getNodeShape()
		 * @generated
		 */
		EEnum NODE_SHAPE = eINSTANCE.getNodeShape();

		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.model.LineStyle <em>Line Style</em>}' enum.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.model.LineStyle
		 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getLineStyle()
		 * @generated
		 */
		EEnum LINE_STYLE = eINSTANCE.getLineStyle();

		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.model.ArrowStyle <em>Arrow Style</em>}' enum.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.model.ArrowStyle
		 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getArrowStyle()
		 * @generated
		 */
		EEnum ARROW_STYLE = eINSTANCE.getArrowStyle();

	}

} //VernacularPackage

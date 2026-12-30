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
 *        annotation="http://www.eclipse.org/emf/2002/Ecore settingDelegates='http://www.humanfactor.com/vernacular/behavior'"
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
	 * The feature id for the '<em><b>Language</b></em>' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int VERNACULAR_MODEL__LANGUAGE = 2;

	/**
	 * The feature id for the '<em><b>Enums</b></em>' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int VERNACULAR_MODEL__ENUMS = 3;

	/**
	 * The feature id for the '<em><b>Icons</b></em>' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int VERNACULAR_MODEL__ICONS = 4;

	/**
	 * The feature id for the '<em><b>Navigation</b></em>' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int VERNACULAR_MODEL__NAVIGATION = 5;

	/**
	 * The feature id for the '<em><b>Forms</b></em>' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int VERNACULAR_MODEL__FORMS = 6;

	/**
	 * The feature id for the '<em><b>Tables</b></em>' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int VERNACULAR_MODEL__TABLES = 7;

	/**
	 * The feature id for the '<em><b>Diagrams</b></em>' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int VERNACULAR_MODEL__DIAGRAMS = 8;

	/**
	 * The feature id for the '<em><b>Actions</b></em>' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int VERNACULAR_MODEL__ACTIONS = 9;

	/**
	 * The feature id for the '<em><b>Privacy</b></em>' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int VERNACULAR_MODEL__PRIVACY = 10;

	/**
	 * The feature id for the '<em><b>Preferences</b></em>' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int VERNACULAR_MODEL__PREFERENCES = 11;

	/**
	 * The feature id for the '<em><b>Palette</b></em>' containment reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int VERNACULAR_MODEL__PALETTE = 12;

	/**
	 * The number of structural features of the '<em>Model</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int VERNACULAR_MODEL_FEATURE_COUNT = 13;

	/**
	 * The number of operations of the '<em>Model</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int VERNACULAR_MODEL_OPERATION_COUNT = 0;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.model.impl.ClassEntryImpl <em>Class Entry</em>}' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.model.impl.ClassEntryImpl
	 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getClassEntry()
	 * @generated
	 */
	int CLASS_ENTRY = 1;

	/**
	 * The feature id for the '<em><b>Name</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CLASS_ENTRY__NAME = 0;

	/**
	 * The feature id for the '<em><b>Target</b></em>' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CLASS_ENTRY__TARGET = 1;

	/**
	 * The number of structural features of the '<em>Class Entry</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CLASS_ENTRY_FEATURE_COUNT = 2;

	/**
	 * The number of operations of the '<em>Class Entry</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CLASS_ENTRY_OPERATION_COUNT = 0;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.model.impl.FeatureEntryImpl <em>Feature Entry</em>}' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.model.impl.FeatureEntryImpl
	 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getFeatureEntry()
	 * @generated
	 */
	int FEATURE_ENTRY = 2;

	/**
	 * The feature id for the '<em><b>Name</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FEATURE_ENTRY__NAME = 0;

	/**
	 * The feature id for the '<em><b>Target</b></em>' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FEATURE_ENTRY__TARGET = 1;

	/**
	 * The number of structural features of the '<em>Feature Entry</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FEATURE_ENTRY_FEATURE_COUNT = 2;

	/**
	 * The number of operations of the '<em>Feature Entry</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FEATURE_ENTRY_OPERATION_COUNT = 0;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.model.impl.ClassLanguageImpl <em>Class Language</em>}' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.model.impl.ClassLanguageImpl
	 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getClassLanguage()
	 * @generated
	 */
	int CLASS_LANGUAGE = 3;

	/**
	 * The feature id for the '<em><b>Name</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CLASS_LANGUAGE__NAME = CLASS_ENTRY__NAME;

	/**
	 * The feature id for the '<em><b>Target</b></em>' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CLASS_LANGUAGE__TARGET = CLASS_ENTRY__TARGET;

	/**
	 * The feature id for the '<em><b>Label</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CLASS_LANGUAGE__LABEL = CLASS_ENTRY_FEATURE_COUNT + 0;

	/**
	 * The feature id for the '<em><b>Tooltip</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CLASS_LANGUAGE__TOOLTIP = CLASS_ENTRY_FEATURE_COUNT + 1;

	/**
	 * The feature id for the '<em><b>Display Name</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CLASS_LANGUAGE__DISPLAY_NAME = CLASS_ENTRY_FEATURE_COUNT + 2;

	/**
	 * The feature id for the '<em><b>Plural Name</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CLASS_LANGUAGE__PLURAL_NAME = CLASS_ENTRY_FEATURE_COUNT + 3;

	/**
	 * The feature id for the '<em><b>Description</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CLASS_LANGUAGE__DESCRIPTION = CLASS_ENTRY_FEATURE_COUNT + 4;

	/**
	 * The feature id for the '<em><b>Features</b></em>' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CLASS_LANGUAGE__FEATURES = CLASS_ENTRY_FEATURE_COUNT + 5;

	/**
	 * The number of structural features of the '<em>Class Language</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CLASS_LANGUAGE_FEATURE_COUNT = CLASS_ENTRY_FEATURE_COUNT + 6;

	/**
	 * The number of operations of the '<em>Class Language</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CLASS_LANGUAGE_OPERATION_COUNT = CLASS_ENTRY_OPERATION_COUNT + 0;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.model.impl.FeatureLanguageImpl <em>Feature Language</em>}' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.model.impl.FeatureLanguageImpl
	 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getFeatureLanguage()
	 * @generated
	 */
	int FEATURE_LANGUAGE = 4;

	/**
	 * The feature id for the '<em><b>Name</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FEATURE_LANGUAGE__NAME = FEATURE_ENTRY__NAME;

	/**
	 * The feature id for the '<em><b>Target</b></em>' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FEATURE_LANGUAGE__TARGET = FEATURE_ENTRY__TARGET;

	/**
	 * The feature id for the '<em><b>Display Name</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FEATURE_LANGUAGE__DISPLAY_NAME = FEATURE_ENTRY_FEATURE_COUNT + 0;

	/**
	 * The feature id for the '<em><b>Description</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FEATURE_LANGUAGE__DESCRIPTION = FEATURE_ENTRY_FEATURE_COUNT + 1;

	/**
	 * The number of structural features of the '<em>Feature Language</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FEATURE_LANGUAGE_FEATURE_COUNT = FEATURE_ENTRY_FEATURE_COUNT + 2;

	/**
	 * The number of operations of the '<em>Feature Language</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FEATURE_LANGUAGE_OPERATION_COUNT = FEATURE_ENTRY_OPERATION_COUNT + 0;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.model.impl.ClassIconsImpl <em>Class Icons</em>}' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.model.impl.ClassIconsImpl
	 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getClassIcons()
	 * @generated
	 */
	int CLASS_ICONS = 5;

	/**
	 * The feature id for the '<em><b>Name</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CLASS_ICONS__NAME = CLASS_ENTRY__NAME;

	/**
	 * The feature id for the '<em><b>Target</b></em>' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CLASS_ICONS__TARGET = CLASS_ENTRY__TARGET;

	/**
	 * The feature id for the '<em><b>Image</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CLASS_ICONS__IMAGE = CLASS_ENTRY_FEATURE_COUNT + 0;

	/**
	 * The feature id for the '<em><b>Decorators</b></em>' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CLASS_ICONS__DECORATORS = CLASS_ENTRY_FEATURE_COUNT + 1;

	/**
	 * The feature id for the '<em><b>Icon</b></em>' containment reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CLASS_ICONS__ICON = CLASS_ENTRY_FEATURE_COUNT + 2;

	/**
	 * The feature id for the '<em><b>Features</b></em>' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CLASS_ICONS__FEATURES = CLASS_ENTRY_FEATURE_COUNT + 3;

	/**
	 * The number of structural features of the '<em>Class Icons</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CLASS_ICONS_FEATURE_COUNT = CLASS_ENTRY_FEATURE_COUNT + 4;

	/**
	 * The number of operations of the '<em>Class Icons</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CLASS_ICONS_OPERATION_COUNT = CLASS_ENTRY_OPERATION_COUNT + 0;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.model.impl.FeatureIconsImpl <em>Feature Icons</em>}' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.model.impl.FeatureIconsImpl
	 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getFeatureIcons()
	 * @generated
	 */
	int FEATURE_ICONS = 6;

	/**
	 * The feature id for the '<em><b>Name</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FEATURE_ICONS__NAME = FEATURE_ENTRY__NAME;

	/**
	 * The feature id for the '<em><b>Target</b></em>' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FEATURE_ICONS__TARGET = FEATURE_ENTRY__TARGET;

	/**
	 * The feature id for the '<em><b>Image</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FEATURE_ICONS__IMAGE = FEATURE_ENTRY_FEATURE_COUNT + 0;

	/**
	 * The feature id for the '<em><b>Icon</b></em>' containment reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FEATURE_ICONS__ICON = FEATURE_ENTRY_FEATURE_COUNT + 1;

	/**
	 * The feature id for the '<em><b>Partition Image</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FEATURE_ICONS__PARTITION_IMAGE = FEATURE_ENTRY_FEATURE_COUNT + 2;

	/**
	 * The feature id for the '<em><b>Partition Icon</b></em>' containment reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FEATURE_ICONS__PARTITION_ICON = FEATURE_ENTRY_FEATURE_COUNT + 3;

	/**
	 * The feature id for the '<em><b>Decorators</b></em>' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FEATURE_ICONS__DECORATORS = FEATURE_ENTRY_FEATURE_COUNT + 4;

	/**
	 * The number of structural features of the '<em>Feature Icons</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FEATURE_ICONS_FEATURE_COUNT = FEATURE_ENTRY_FEATURE_COUNT + 5;

	/**
	 * The number of operations of the '<em>Feature Icons</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FEATURE_ICONS_OPERATION_COUNT = FEATURE_ENTRY_OPERATION_COUNT + 0;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.model.impl.ClassNavigationImpl <em>Class Navigation</em>}' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.model.impl.ClassNavigationImpl
	 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getClassNavigation()
	 * @generated
	 */
	int CLASS_NAVIGATION = 7;

	/**
	 * The feature id for the '<em><b>Name</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CLASS_NAVIGATION__NAME = CLASS_ENTRY__NAME;

	/**
	 * The feature id for the '<em><b>Target</b></em>' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CLASS_NAVIGATION__TARGET = CLASS_ENTRY__TARGET;

	/**
	 * The feature id for the '<em><b>Hidden</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CLASS_NAVIGATION__HIDDEN = CLASS_ENTRY_FEATURE_COUNT + 0;

	/**
	 * The feature id for the '<em><b>Filters</b></em>' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CLASS_NAVIGATION__FILTERS = CLASS_ENTRY_FEATURE_COUNT + 1;

	/**
	 * The feature id for the '<em><b>Group References</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CLASS_NAVIGATION__GROUP_REFERENCES = CLASS_ENTRY_FEATURE_COUNT + 2;

	/**
	 * The feature id for the '<em><b>Tabs</b></em>' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CLASS_NAVIGATION__TABS = CLASS_ENTRY_FEATURE_COUNT + 3;

	/**
	 * The feature id for the '<em><b>Features</b></em>' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CLASS_NAVIGATION__FEATURES = CLASS_ENTRY_FEATURE_COUNT + 4;

	/**
	 * The feature id for the '<em><b>Show Root</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CLASS_NAVIGATION__SHOW_ROOT = CLASS_ENTRY_FEATURE_COUNT + 5;

	/**
	 * The feature id for the '<em><b>Hide Empty Groups</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CLASS_NAVIGATION__HIDE_EMPTY_GROUPS = CLASS_ENTRY_FEATURE_COUNT + 6;

	/**
	 * The number of structural features of the '<em>Class Navigation</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CLASS_NAVIGATION_FEATURE_COUNT = CLASS_ENTRY_FEATURE_COUNT + 7;

	/**
	 * The number of operations of the '<em>Class Navigation</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CLASS_NAVIGATION_OPERATION_COUNT = CLASS_ENTRY_OPERATION_COUNT + 0;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.model.impl.FeatureNavigationImpl <em>Feature Navigation</em>}' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.model.impl.FeatureNavigationImpl
	 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getFeatureNavigation()
	 * @generated
	 */
	int FEATURE_NAVIGATION = 8;

	/**
	 * The feature id for the '<em><b>Name</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FEATURE_NAVIGATION__NAME = FEATURE_ENTRY__NAME;

	/**
	 * The feature id for the '<em><b>Target</b></em>' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FEATURE_NAVIGATION__TARGET = FEATURE_ENTRY__TARGET;

	/**
	 * The feature id for the '<em><b>Grouping</b></em>' containment reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FEATURE_NAVIGATION__GROUPING = FEATURE_ENTRY_FEATURE_COUNT + 0;

	/**
	 * The feature id for the '<em><b>Partitioning</b></em>' containment reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FEATURE_NAVIGATION__PARTITIONING = FEATURE_ENTRY_FEATURE_COUNT + 1;

	/**
	 * The feature id for the '<em><b>Order</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FEATURE_NAVIGATION__ORDER = FEATURE_ENTRY_FEATURE_COUNT + 2;

	/**
	 * The number of structural features of the '<em>Feature Navigation</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FEATURE_NAVIGATION_FEATURE_COUNT = FEATURE_ENTRY_FEATURE_COUNT + 3;

	/**
	 * The number of operations of the '<em>Feature Navigation</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FEATURE_NAVIGATION_OPERATION_COUNT = FEATURE_ENTRY_OPERATION_COUNT + 0;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.model.impl.ClassFormsImpl <em>Class Forms</em>}' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.model.impl.ClassFormsImpl
	 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getClassForms()
	 * @generated
	 */
	int CLASS_FORMS = 9;

	/**
	 * The feature id for the '<em><b>Name</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CLASS_FORMS__NAME = CLASS_ENTRY__NAME;

	/**
	 * The feature id for the '<em><b>Target</b></em>' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CLASS_FORMS__TARGET = CLASS_ENTRY__TARGET;

	/**
	 * The feature id for the '<em><b>Wizard</b></em>' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CLASS_FORMS__WIZARD = CLASS_ENTRY_FEATURE_COUNT + 0;

	/**
	 * The feature id for the '<em><b>Form</b></em>' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CLASS_FORMS__FORM = CLASS_ENTRY_FEATURE_COUNT + 1;

	/**
	 * The feature id for the '<em><b>Features</b></em>' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CLASS_FORMS__FEATURES = CLASS_ENTRY_FEATURE_COUNT + 2;

	/**
	 * The number of structural features of the '<em>Class Forms</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CLASS_FORMS_FEATURE_COUNT = CLASS_ENTRY_FEATURE_COUNT + 3;

	/**
	 * The number of operations of the '<em>Class Forms</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CLASS_FORMS_OPERATION_COUNT = CLASS_ENTRY_OPERATION_COUNT + 0;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.model.impl.FeatureFormsImpl <em>Feature Forms</em>}' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.model.impl.FeatureFormsImpl
	 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getFeatureForms()
	 * @generated
	 */
	int FEATURE_FORMS = 10;

	/**
	 * The feature id for the '<em><b>Name</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FEATURE_FORMS__NAME = FEATURE_ENTRY__NAME;

	/**
	 * The feature id for the '<em><b>Target</b></em>' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FEATURE_FORMS__TARGET = FEATURE_ENTRY__TARGET;

	/**
	 * The feature id for the '<em><b>Editor</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FEATURE_FORMS__EDITOR = FEATURE_ENTRY_FEATURE_COUNT + 0;

	/**
	 * The feature id for the '<em><b>Read Only When</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FEATURE_FORMS__READ_ONLY_WHEN = FEATURE_ENTRY_FEATURE_COUNT + 1;

	/**
	 * The number of structural features of the '<em>Feature Forms</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FEATURE_FORMS_FEATURE_COUNT = FEATURE_ENTRY_FEATURE_COUNT + 2;

	/**
	 * The number of operations of the '<em>Feature Forms</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FEATURE_FORMS_OPERATION_COUNT = FEATURE_ENTRY_OPERATION_COUNT + 0;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.model.impl.ClassTablesImpl <em>Class Tables</em>}' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.model.impl.ClassTablesImpl
	 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getClassTables()
	 * @generated
	 */
	int CLASS_TABLES = 11;

	/**
	 * The feature id for the '<em><b>Name</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CLASS_TABLES__NAME = CLASS_ENTRY__NAME;

	/**
	 * The feature id for the '<em><b>Target</b></em>' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CLASS_TABLES__TARGET = CLASS_ENTRY__TARGET;

	/**
	 * The feature id for the '<em><b>Columns</b></em>' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CLASS_TABLES__COLUMNS = CLASS_ENTRY_FEATURE_COUNT + 0;

	/**
	 * The feature id for the '<em><b>Tree Columns</b></em>' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CLASS_TABLES__TREE_COLUMNS = CLASS_ENTRY_FEATURE_COUNT + 1;

	/**
	 * The number of structural features of the '<em>Class Tables</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CLASS_TABLES_FEATURE_COUNT = CLASS_ENTRY_FEATURE_COUNT + 2;

	/**
	 * The number of operations of the '<em>Class Tables</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CLASS_TABLES_OPERATION_COUNT = CLASS_ENTRY_OPERATION_COUNT + 0;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.model.impl.ClassDiagramsImpl <em>Class Diagrams</em>}' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.model.impl.ClassDiagramsImpl
	 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getClassDiagrams()
	 * @generated
	 */
	int CLASS_DIAGRAMS = 12;

	/**
	 * The feature id for the '<em><b>Name</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CLASS_DIAGRAMS__NAME = CLASS_ENTRY__NAME;

	/**
	 * The feature id for the '<em><b>Target</b></em>' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CLASS_DIAGRAMS__TARGET = CLASS_ENTRY__TARGET;

	/**
	 * The feature id for the '<em><b>Diagrams</b></em>' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CLASS_DIAGRAMS__DIAGRAMS = CLASS_ENTRY_FEATURE_COUNT + 0;

	/**
	 * The number of structural features of the '<em>Class Diagrams</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CLASS_DIAGRAMS_FEATURE_COUNT = CLASS_ENTRY_FEATURE_COUNT + 1;

	/**
	 * The number of operations of the '<em>Class Diagrams</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CLASS_DIAGRAMS_OPERATION_COUNT = CLASS_ENTRY_OPERATION_COUNT + 0;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.model.impl.ClassActionsImpl <em>Class Actions</em>}' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.model.impl.ClassActionsImpl
	 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getClassActions()
	 * @generated
	 */
	int CLASS_ACTIONS = 13;

	/**
	 * The feature id for the '<em><b>Name</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CLASS_ACTIONS__NAME = CLASS_ENTRY__NAME;

	/**
	 * The feature id for the '<em><b>Target</b></em>' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CLASS_ACTIONS__TARGET = CLASS_ENTRY__TARGET;

	/**
	 * The feature id for the '<em><b>Actions</b></em>' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CLASS_ACTIONS__ACTIONS = CLASS_ENTRY_FEATURE_COUNT + 0;

	/**
	 * The number of structural features of the '<em>Class Actions</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CLASS_ACTIONS_FEATURE_COUNT = CLASS_ENTRY_FEATURE_COUNT + 1;

	/**
	 * The number of operations of the '<em>Class Actions</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CLASS_ACTIONS_OPERATION_COUNT = CLASS_ENTRY_OPERATION_COUNT + 0;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.model.impl.ClassPrivacyImpl <em>Class Privacy</em>}' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.model.impl.ClassPrivacyImpl
	 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getClassPrivacy()
	 * @generated
	 */
	int CLASS_PRIVACY = 14;

	/**
	 * The feature id for the '<em><b>Name</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CLASS_PRIVACY__NAME = CLASS_ENTRY__NAME;

	/**
	 * The feature id for the '<em><b>Target</b></em>' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CLASS_PRIVACY__TARGET = CLASS_ENTRY__TARGET;

	/**
	 * The feature id for the '<em><b>Features</b></em>' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CLASS_PRIVACY__FEATURES = CLASS_ENTRY_FEATURE_COUNT + 0;

	/**
	 * The number of structural features of the '<em>Class Privacy</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CLASS_PRIVACY_FEATURE_COUNT = CLASS_ENTRY_FEATURE_COUNT + 1;

	/**
	 * The number of operations of the '<em>Class Privacy</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CLASS_PRIVACY_OPERATION_COUNT = CLASS_ENTRY_OPERATION_COUNT + 0;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.model.impl.FeaturePrivacyImpl <em>Feature Privacy</em>}' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.model.impl.FeaturePrivacyImpl
	 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getFeaturePrivacy()
	 * @generated
	 */
	int FEATURE_PRIVACY = 15;

	/**
	 * The feature id for the '<em><b>Name</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FEATURE_PRIVACY__NAME = FEATURE_ENTRY__NAME;

	/**
	 * The feature id for the '<em><b>Target</b></em>' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FEATURE_PRIVACY__TARGET = FEATURE_ENTRY__TARGET;

	/**
	 * The feature id for the '<em><b>Private</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FEATURE_PRIVACY__PRIVATE = FEATURE_ENTRY_FEATURE_COUNT + 0;

	/**
	 * The number of structural features of the '<em>Feature Privacy</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FEATURE_PRIVACY_FEATURE_COUNT = FEATURE_ENTRY_FEATURE_COUNT + 1;

	/**
	 * The number of operations of the '<em>Feature Privacy</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FEATURE_PRIVACY_OPERATION_COUNT = FEATURE_ENTRY_OPERATION_COUNT + 0;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.model.impl.DecoratorSettingsImpl <em>Decorator Settings</em>}' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.model.impl.DecoratorSettingsImpl
	 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getDecoratorSettings()
	 * @generated
	 */
	int DECORATOR_SETTINGS = 16;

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
	 * The feature id for the '<em><b>Icon</b></em>' containment reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int DECORATOR_SETTINGS__ICON = 4;

	/**
	 * The number of structural features of the '<em>Decorator Settings</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int DECORATOR_SETTINGS_FEATURE_COUNT = 5;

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
	int ACTION_SETTINGS = 17;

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
	 * The feature id for the '<em><b>Image</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int ACTION_SETTINGS__IMAGE = 4;

	/**
	 * The feature id for the '<em><b>Icon</b></em>' containment reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int ACTION_SETTINGS__ICON = 5;

	/**
	 * The number of structural features of the '<em>Action Settings</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int ACTION_SETTINGS_FEATURE_COUNT = 6;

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
	int FILTER_SETTINGS = 18;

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
	int NAVIGATOR_TAB = 19;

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
	 * The feature id for the '<em><b>Targets</b></em>' reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int NAVIGATOR_TAB__TARGETS = 2;

	/**
	 * The number of structural features of the '<em>Navigator Tab</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int NAVIGATOR_TAB_FEATURE_COUNT = 3;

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
	int COLUMN = 20;

	/**
	 * The feature id for the '<em><b>Width</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int COLUMN__WIDTH = 0;

	/**
	 * The feature id for the '<em><b>Alignment</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int COLUMN__ALIGNMENT = 1;

	/**
	 * The number of structural features of the '<em>Column</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int COLUMN_FEATURE_COUNT = 2;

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
	int LABEL_COLUMN = 21;

	/**
	 * The feature id for the '<em><b>Width</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int LABEL_COLUMN__WIDTH = COLUMN__WIDTH;

	/**
	 * The feature id for the '<em><b>Alignment</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int LABEL_COLUMN__ALIGNMENT = COLUMN__ALIGNMENT;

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
	int FEATURE_COLUMN = 22;

	/**
	 * The feature id for the '<em><b>Width</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FEATURE_COLUMN__WIDTH = COLUMN__WIDTH;

	/**
	 * The feature id for the '<em><b>Alignment</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FEATURE_COLUMN__ALIGNMENT = COLUMN__ALIGNMENT;

	/**
	 * The feature id for the '<em><b>Feature</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FEATURE_COLUMN__FEATURE = COLUMN_FEATURE_COUNT + 0;

	/**
	 * The feature id for the '<em><b>Target</b></em>' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FEATURE_COLUMN__TARGET = COLUMN_FEATURE_COUNT + 1;

	/**
	 * The number of structural features of the '<em>Feature Column</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FEATURE_COLUMN_FEATURE_COUNT = COLUMN_FEATURE_COUNT + 2;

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
	int WIZARD_PAGE = 23;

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
	 * The feature id for the '<em><b>Targets</b></em>' reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int WIZARD_PAGE__TARGETS = 2;

	/**
	 * The feature id for the '<em><b>Sections</b></em>' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int WIZARD_PAGE__SECTIONS = 3;

	/**
	 * The feature id for the '<em><b>Condition</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int WIZARD_PAGE__CONDITION = 4;

	/**
	 * The number of structural features of the '<em>Wizard Page</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int WIZARD_PAGE_FEATURE_COUNT = 5;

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
	int SECTION = 24;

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
	int FIELD = 25;

	/**
	 * The feature id for the '<em><b>Feature</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FIELD__FEATURE = 0;

	/**
	 * The feature id for the '<em><b>Target</b></em>' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FIELD__TARGET = 1;

	/**
	 * The feature id for the '<em><b>Widget</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FIELD__WIDGET = 2;

	/**
	 * The feature id for the '<em><b>Label</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FIELD__LABEL = 3;

	/**
	 * The feature id for the '<em><b>Help</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FIELD__HELP = 4;

	/**
	 * The feature id for the '<em><b>Condition</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FIELD__CONDITION = 5;

	/**
	 * The feature id for the '<em><b>Enabled When</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FIELD__ENABLED_WHEN = 6;

	/**
	 * The number of structural features of the '<em>Field</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FIELD_FEATURE_COUNT = 7;

	/**
	 * The number of operations of the '<em>Field</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FIELD_OPERATION_COUNT = 0;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.model.impl.GroupingImpl <em>Grouping</em>}' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.model.impl.GroupingImpl
	 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getGrouping()
	 * @generated
	 */
	int GROUPING = 26;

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
	int PARTITIONING = 27;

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
	int NO_PARTITIONS = 28;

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
	int FIXED_SIZE_PARTITIONS = 29;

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
	int CLASSIFIED_PARTITIONS = 30;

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
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.model.impl.EnumLanguageImpl <em>Enum Language</em>}' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.model.impl.EnumLanguageImpl
	 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getEnumLanguage()
	 * @generated
	 */
	int ENUM_LANGUAGE = 31;

	/**
	 * The feature id for the '<em><b>Name</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int ENUM_LANGUAGE__NAME = 0;

	/**
	 * The feature id for the '<em><b>Target</b></em>' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int ENUM_LANGUAGE__TARGET = 1;

	/**
	 * The feature id for the '<em><b>Literals</b></em>' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int ENUM_LANGUAGE__LITERALS = 2;

	/**
	 * The number of structural features of the '<em>Enum Language</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int ENUM_LANGUAGE_FEATURE_COUNT = 3;

	/**
	 * The number of operations of the '<em>Enum Language</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int ENUM_LANGUAGE_OPERATION_COUNT = 0;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.model.impl.LiteralLanguageImpl <em>Literal Language</em>}' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.model.impl.LiteralLanguageImpl
	 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getLiteralLanguage()
	 * @generated
	 */
	int LITERAL_LANGUAGE = 32;

	/**
	 * The feature id for the '<em><b>Name</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int LITERAL_LANGUAGE__NAME = 0;

	/**
	 * The feature id for the '<em><b>Target</b></em>' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int LITERAL_LANGUAGE__TARGET = 1;

	/**
	 * The feature id for the '<em><b>Display Name</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int LITERAL_LANGUAGE__DISPLAY_NAME = 2;

	/**
	 * The feature id for the '<em><b>Description</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int LITERAL_LANGUAGE__DESCRIPTION = 3;

	/**
	 * The number of structural features of the '<em>Literal Language</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int LITERAL_LANGUAGE_FEATURE_COUNT = 4;

	/**
	 * The number of operations of the '<em>Literal Language</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int LITERAL_LANGUAGE_OPERATION_COUNT = 0;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.model.impl.PreferenceSettingsImpl <em>Preference Settings</em>}' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.model.impl.PreferenceSettingsImpl
	 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getPreferenceSettings()
	 * @generated
	 */
	int PREFERENCE_SETTINGS = 33;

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
	int DIAGRAM_SETTINGS = 34;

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
	int NODE_SETTINGS = 35;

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
	 * The feature id for the '<em><b>Type Target</b></em>' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int NODE_SETTINGS__TYPE_TARGET = 2;

	/**
	 * The feature id for the '<em><b>Tool</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int NODE_SETTINGS__TOOL = 3;

	/**
	 * The feature id for the '<em><b>Shape</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int NODE_SETTINGS__SHAPE = 4;

	/**
	 * The feature id for the '<em><b>Width</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int NODE_SETTINGS__WIDTH = 5;

	/**
	 * The feature id for the '<em><b>Height</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int NODE_SETTINGS__HEIGHT = 6;

	/**
	 * The feature id for the '<em><b>Foreground</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int NODE_SETTINGS__FOREGROUND = 7;

	/**
	 * The feature id for the '<em><b>Dark Foreground</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int NODE_SETTINGS__DARK_FOREGROUND = 8;

	/**
	 * The feature id for the '<em><b>Background</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int NODE_SETTINGS__BACKGROUND = 9;

	/**
	 * The feature id for the '<em><b>Dark Background</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int NODE_SETTINGS__DARK_BACKGROUND = 10;

	/**
	 * The feature id for the '<em><b>Styles</b></em>' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int NODE_SETTINGS__STYLES = 11;

	/**
	 * The feature id for the '<em><b>Nodes</b></em>' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int NODE_SETTINGS__NODES = 12;

	/**
	 * The feature id for the '<em><b>Tool Label</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int NODE_SETTINGS__TOOL_LABEL = 13;

	/**
	 * The feature id for the '<em><b>Tool Image</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int NODE_SETTINGS__TOOL_IMAGE = 14;

	/**
	 * The feature id for the '<em><b>Tool Icon</b></em>' containment reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int NODE_SETTINGS__TOOL_ICON = 15;

	/**
	 * The number of structural features of the '<em>Node Settings</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int NODE_SETTINGS_FEATURE_COUNT = 16;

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
	int EDGE_SETTINGS = 36;

	/**
	 * The feature id for the '<em><b>Source</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int EDGE_SETTINGS__SOURCE = 0;

	/**
	 * The feature id for the '<em><b>Source Target</b></em>' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int EDGE_SETTINGS__SOURCE_TARGET = 1;

	/**
	 * The feature id for the '<em><b>Reference</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int EDGE_SETTINGS__REFERENCE = 2;

	/**
	 * The feature id for the '<em><b>Reference Target</b></em>' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int EDGE_SETTINGS__REFERENCE_TARGET = 3;

	/**
	 * The feature id for the '<em><b>Tool</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int EDGE_SETTINGS__TOOL = 4;

	/**
	 * The feature id for the '<em><b>Line Style</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int EDGE_SETTINGS__LINE_STYLE = 5;

	/**
	 * The feature id for the '<em><b>Line Width</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int EDGE_SETTINGS__LINE_WIDTH = 6;

	/**
	 * The feature id for the '<em><b>Arrow</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int EDGE_SETTINGS__ARROW = 7;

	/**
	 * The feature id for the '<em><b>Foreground</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int EDGE_SETTINGS__FOREGROUND = 8;

	/**
	 * The feature id for the '<em><b>Dark Foreground</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int EDGE_SETTINGS__DARK_FOREGROUND = 9;

	/**
	 * The feature id for the '<em><b>Styles</b></em>' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int EDGE_SETTINGS__STYLES = 10;

	/**
	 * The feature id for the '<em><b>Tool Label</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int EDGE_SETTINGS__TOOL_LABEL = 11;

	/**
	 * The feature id for the '<em><b>Tool Image</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int EDGE_SETTINGS__TOOL_IMAGE = 12;

	/**
	 * The feature id for the '<em><b>Tool Icon</b></em>' containment reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int EDGE_SETTINGS__TOOL_ICON = 13;

	/**
	 * The number of structural features of the '<em>Edge Settings</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int EDGE_SETTINGS_FEATURE_COUNT = 14;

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
	int STYLE_SETTINGS = 37;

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
	 * The feature id for the '<em><b>Dark Foreground</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int STYLE_SETTINGS__DARK_FOREGROUND = 3;

	/**
	 * The feature id for the '<em><b>Background</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int STYLE_SETTINGS__BACKGROUND = 4;

	/**
	 * The feature id for the '<em><b>Dark Background</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int STYLE_SETTINGS__DARK_BACKGROUND = 5;

	/**
	 * The feature id for the '<em><b>Line Style</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int STYLE_SETTINGS__LINE_STYLE = 6;

	/**
	 * The feature id for the '<em><b>Line Width</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int STYLE_SETTINGS__LINE_WIDTH = 7;

	/**
	 * The number of structural features of the '<em>Style Settings</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int STYLE_SETTINGS_FEATURE_COUNT = 8;

	/**
	 * The number of operations of the '<em>Style Settings</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int STYLE_SETTINGS_OPERATION_COUNT = 0;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.model.impl.PaletteImpl <em>Palette</em>}' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.model.impl.PaletteImpl
	 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getPalette()
	 * @generated
	 */
	int PALETTE = 38;

	/**
	 * The feature id for the '<em><b>Colors</b></em>' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int PALETTE__COLORS = 0;

	/**
	 * The number of structural features of the '<em>Palette</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int PALETTE_FEATURE_COUNT = 1;

	/**
	 * The number of operations of the '<em>Palette</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int PALETTE_OPERATION_COUNT = 0;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.model.impl.PaletteColorImpl <em>Palette Color</em>}' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.model.impl.PaletteColorImpl
	 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getPaletteColor()
	 * @generated
	 */
	int PALETTE_COLOR = 39;

	/**
	 * The feature id for the '<em><b>Name</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int PALETTE_COLOR__NAME = 0;

	/**
	 * The feature id for the '<em><b>Value</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int PALETTE_COLOR__VALUE = 1;

	/**
	 * The number of structural features of the '<em>Palette Color</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int PALETTE_COLOR_FEATURE_COUNT = 2;

	/**
	 * The number of operations of the '<em>Palette Color</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int PALETTE_COLOR_OPERATION_COUNT = 0;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.model.impl.IconDesignImpl <em>Icon Design</em>}' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.model.impl.IconDesignImpl
	 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getIconDesign()
	 * @generated
	 */
	int ICON_DESIGN = 40;

	/**
	 * The feature id for the '<em><b>Generated</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int ICON_DESIGN__GENERATED = 0;

	/**
	 * The feature id for the '<em><b>Margin</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int ICON_DESIGN__MARGIN = 1;

	/**
	 * The feature id for the '<em><b>Shape</b></em>' containment reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int ICON_DESIGN__SHAPE = 2;

	/**
	 * The feature id for the '<em><b>Figure</b></em>' containment reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int ICON_DESIGN__FIGURE = 3;

	/**
	 * The feature id for the '<em><b>Badges</b></em>' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int ICON_DESIGN__BADGES = 4;

	/**
	 * The feature id for the '<em><b>Library</b></em>' containment reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int ICON_DESIGN__LIBRARY = 5;

	/**
	 * The number of structural features of the '<em>Icon Design</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int ICON_DESIGN_FEATURE_COUNT = 6;

	/**
	 * The number of operations of the '<em>Icon Design</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int ICON_DESIGN_OPERATION_COUNT = 0;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.model.impl.LibraryIconImpl <em>Library Icon</em>}' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.model.impl.LibraryIconImpl
	 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getLibraryIcon()
	 * @generated
	 */
	int LIBRARY_ICON = 41;

	/**
	 * The feature id for the '<em><b>Path</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int LIBRARY_ICON__PATH = 0;

	/**
	 * The feature id for the '<em><b>Source</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int LIBRARY_ICON__SOURCE = 1;

	/**
	 * The feature id for the '<em><b>License</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int LIBRARY_ICON__LICENSE = 2;

	/**
	 * The number of structural features of the '<em>Library Icon</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int LIBRARY_ICON_FEATURE_COUNT = 3;

	/**
	 * The number of operations of the '<em>Library Icon</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int LIBRARY_ICON_OPERATION_COUNT = 0;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.model.impl.ShapeDesignImpl <em>Shape Design</em>}' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.model.impl.ShapeDesignImpl
	 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getShapeDesign()
	 * @generated
	 */
	int SHAPE_DESIGN = 42;

	/**
	 * The feature id for the '<em><b>Kind</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int SHAPE_DESIGN__KIND = 0;

	/**
	 * The feature id for the '<em><b>Fill</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int SHAPE_DESIGN__FILL = 1;

	/**
	 * The feature id for the '<em><b>Tint</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int SHAPE_DESIGN__TINT = 2;

	/**
	 * The feature id for the '<em><b>Gradient</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int SHAPE_DESIGN__GRADIENT = 3;

	/**
	 * The feature id for the '<em><b>Stroke</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int SHAPE_DESIGN__STROKE = 4;

	/**
	 * The feature id for the '<em><b>Stroke Width</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int SHAPE_DESIGN__STROKE_WIDTH = 5;

	/**
	 * The feature id for the '<em><b>Corner Radius</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int SHAPE_DESIGN__CORNER_RADIUS = 6;

	/**
	 * The number of structural features of the '<em>Shape Design</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int SHAPE_DESIGN_FEATURE_COUNT = 7;

	/**
	 * The number of operations of the '<em>Shape Design</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int SHAPE_DESIGN_OPERATION_COUNT = 0;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.model.impl.FigureDesignImpl <em>Figure Design</em>}' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.model.impl.FigureDesignImpl
	 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getFigureDesign()
	 * @generated
	 */
	int FIGURE_DESIGN = 43;

	/**
	 * The feature id for the '<em><b>Text</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FIGURE_DESIGN__TEXT = 0;

	/**
	 * The feature id for the '<em><b>Font</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FIGURE_DESIGN__FONT = 1;

	/**
	 * The feature id for the '<em><b>Figure</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FIGURE_DESIGN__FIGURE = 2;

	/**
	 * The feature id for the '<em><b>Color</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FIGURE_DESIGN__COLOR = 3;

	/**
	 * The feature id for the '<em><b>Scale</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FIGURE_DESIGN__SCALE = 4;

	/**
	 * The feature id for the '<em><b>Offset X</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FIGURE_DESIGN__OFFSET_X = 5;

	/**
	 * The feature id for the '<em><b>Offset Y</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FIGURE_DESIGN__OFFSET_Y = 6;

	/**
	 * The number of structural features of the '<em>Figure Design</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FIGURE_DESIGN_FEATURE_COUNT = 7;

	/**
	 * The number of operations of the '<em>Figure Design</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int FIGURE_DESIGN_OPERATION_COUNT = 0;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.model.impl.BadgeDesignImpl <em>Badge Design</em>}' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.model.impl.BadgeDesignImpl
	 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getBadgeDesign()
	 * @generated
	 */
	int BADGE_DESIGN = 44;

	/**
	 * The feature id for the '<em><b>Corner</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int BADGE_DESIGN__CORNER = 0;

	/**
	 * The feature id for the '<em><b>Figure</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int BADGE_DESIGN__FIGURE = 1;

	/**
	 * The feature id for the '<em><b>Color</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int BADGE_DESIGN__COLOR = 2;

	/**
	 * The number of structural features of the '<em>Badge Design</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int BADGE_DESIGN_FEATURE_COUNT = 3;

	/**
	 * The number of operations of the '<em>Badge Design</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int BADGE_DESIGN_OPERATION_COUNT = 0;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.model.Corner <em>Corner</em>}' enum.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.model.Corner
	 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getCorner()
	 * @generated
	 */
	int CORNER = 45;


	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.model.ColumnAlignment <em>Column Alignment</em>}' enum.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.model.ColumnAlignment
	 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getColumnAlignment()
	 * @generated
	 */
	int COLUMN_ALIGNMENT = 46;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.model.PreferenceKind <em>Preference Kind</em>}' enum.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.model.PreferenceKind
	 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getPreferenceKind()
	 * @generated
	 */
	int PREFERENCE_KIND = 47;


	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.model.DiagramLayout <em>Diagram Layout</em>}' enum.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.model.DiagramLayout
	 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getDiagramLayout()
	 * @generated
	 */
	int DIAGRAM_LAYOUT = 48;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.model.NodeShape <em>Node Shape</em>}' enum.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.model.NodeShape
	 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getNodeShape()
	 * @generated
	 */
	int NODE_SHAPE = 49;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.model.LineStyle <em>Line Style</em>}' enum.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.model.LineStyle
	 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getLineStyle()
	 * @generated
	 */
	int LINE_STYLE = 50;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.model.ArrowStyle <em>Arrow Style</em>}' enum.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.model.ArrowStyle
	 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getArrowStyle()
	 * @generated
	 */
	int ARROW_STYLE = 51;


	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.model.IconShape <em>Icon Shape</em>}' enum.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.model.IconShape
	 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getIconShape()
	 * @generated
	 */
	int ICON_SHAPE = 52;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.model.FigureFont <em>Figure Font</em>}' enum.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.model.FigureFont
	 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getFigureFont()
	 * @generated
	 */
	int FIGURE_FONT = 53;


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
	 * Returns the meta object for the containment reference list '{@link com.humanfactor.emf.vernacular.model.VernacularModel#getLanguage <em>Language</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the containment reference list '<em>Language</em>'.
	 * @see com.humanfactor.emf.vernacular.model.VernacularModel#getLanguage()
	 * @see #getVernacularModel()
	 * @generated
	 */
	EReference getVernacularModel_Language();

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
	 * Returns the meta object for the containment reference list '{@link com.humanfactor.emf.vernacular.model.VernacularModel#getIcons <em>Icons</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the containment reference list '<em>Icons</em>'.
	 * @see com.humanfactor.emf.vernacular.model.VernacularModel#getIcons()
	 * @see #getVernacularModel()
	 * @generated
	 */
	EReference getVernacularModel_Icons();

	/**
	 * Returns the meta object for the containment reference list '{@link com.humanfactor.emf.vernacular.model.VernacularModel#getNavigation <em>Navigation</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the containment reference list '<em>Navigation</em>'.
	 * @see com.humanfactor.emf.vernacular.model.VernacularModel#getNavigation()
	 * @see #getVernacularModel()
	 * @generated
	 */
	EReference getVernacularModel_Navigation();

	/**
	 * Returns the meta object for the containment reference list '{@link com.humanfactor.emf.vernacular.model.VernacularModel#getForms <em>Forms</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the containment reference list '<em>Forms</em>'.
	 * @see com.humanfactor.emf.vernacular.model.VernacularModel#getForms()
	 * @see #getVernacularModel()
	 * @generated
	 */
	EReference getVernacularModel_Forms();

	/**
	 * Returns the meta object for the containment reference list '{@link com.humanfactor.emf.vernacular.model.VernacularModel#getTables <em>Tables</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the containment reference list '<em>Tables</em>'.
	 * @see com.humanfactor.emf.vernacular.model.VernacularModel#getTables()
	 * @see #getVernacularModel()
	 * @generated
	 */
	EReference getVernacularModel_Tables();

	/**
	 * Returns the meta object for the containment reference list '{@link com.humanfactor.emf.vernacular.model.VernacularModel#getDiagrams <em>Diagrams</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the containment reference list '<em>Diagrams</em>'.
	 * @see com.humanfactor.emf.vernacular.model.VernacularModel#getDiagrams()
	 * @see #getVernacularModel()
	 * @generated
	 */
	EReference getVernacularModel_Diagrams();

	/**
	 * Returns the meta object for the containment reference list '{@link com.humanfactor.emf.vernacular.model.VernacularModel#getActions <em>Actions</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the containment reference list '<em>Actions</em>'.
	 * @see com.humanfactor.emf.vernacular.model.VernacularModel#getActions()
	 * @see #getVernacularModel()
	 * @generated
	 */
	EReference getVernacularModel_Actions();

	/**
	 * Returns the meta object for the containment reference list '{@link com.humanfactor.emf.vernacular.model.VernacularModel#getPrivacy <em>Privacy</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the containment reference list '<em>Privacy</em>'.
	 * @see com.humanfactor.emf.vernacular.model.VernacularModel#getPrivacy()
	 * @see #getVernacularModel()
	 * @generated
	 */
	EReference getVernacularModel_Privacy();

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
	 * Returns the meta object for the containment reference '{@link com.humanfactor.emf.vernacular.model.VernacularModel#getPalette <em>Palette</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the containment reference '<em>Palette</em>'.
	 * @see com.humanfactor.emf.vernacular.model.VernacularModel#getPalette()
	 * @see #getVernacularModel()
	 * @generated
	 */
	EReference getVernacularModel_Palette();

	/**
	 * Returns the meta object for class '{@link com.humanfactor.emf.vernacular.model.ClassEntry <em>Class Entry</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for class '<em>Class Entry</em>'.
	 * @see com.humanfactor.emf.vernacular.model.ClassEntry
	 * @generated
	 */
	EClass getClassEntry();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.ClassEntry#getName <em>Name</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Name</em>'.
	 * @see com.humanfactor.emf.vernacular.model.ClassEntry#getName()
	 * @see #getClassEntry()
	 * @generated
	 */
	EAttribute getClassEntry_Name();

	/**
	 * Returns the meta object for the reference '{@link com.humanfactor.emf.vernacular.model.ClassEntry#getTarget <em>Target</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the reference '<em>Target</em>'.
	 * @see com.humanfactor.emf.vernacular.model.ClassEntry#getTarget()
	 * @see #getClassEntry()
	 * @generated
	 */
	EReference getClassEntry_Target();

	/**
	 * Returns the meta object for class '{@link com.humanfactor.emf.vernacular.model.FeatureEntry <em>Feature Entry</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for class '<em>Feature Entry</em>'.
	 * @see com.humanfactor.emf.vernacular.model.FeatureEntry
	 * @generated
	 */
	EClass getFeatureEntry();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.FeatureEntry#getName <em>Name</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Name</em>'.
	 * @see com.humanfactor.emf.vernacular.model.FeatureEntry#getName()
	 * @see #getFeatureEntry()
	 * @generated
	 */
	EAttribute getFeatureEntry_Name();

	/**
	 * Returns the meta object for the reference '{@link com.humanfactor.emf.vernacular.model.FeatureEntry#getTarget <em>Target</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the reference '<em>Target</em>'.
	 * @see com.humanfactor.emf.vernacular.model.FeatureEntry#getTarget()
	 * @see #getFeatureEntry()
	 * @generated
	 */
	EReference getFeatureEntry_Target();

	/**
	 * Returns the meta object for class '{@link com.humanfactor.emf.vernacular.model.ClassLanguage <em>Class Language</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for class '<em>Class Language</em>'.
	 * @see com.humanfactor.emf.vernacular.model.ClassLanguage
	 * @generated
	 */
	EClass getClassLanguage();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.ClassLanguage#getLabel <em>Label</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Label</em>'.
	 * @see com.humanfactor.emf.vernacular.model.ClassLanguage#getLabel()
	 * @see #getClassLanguage()
	 * @generated
	 */
	EAttribute getClassLanguage_Label();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.ClassLanguage#getTooltip <em>Tooltip</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Tooltip</em>'.
	 * @see com.humanfactor.emf.vernacular.model.ClassLanguage#getTooltip()
	 * @see #getClassLanguage()
	 * @generated
	 */
	EAttribute getClassLanguage_Tooltip();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.ClassLanguage#getDisplayName <em>Display Name</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Display Name</em>'.
	 * @see com.humanfactor.emf.vernacular.model.ClassLanguage#getDisplayName()
	 * @see #getClassLanguage()
	 * @generated
	 */
	EAttribute getClassLanguage_DisplayName();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.ClassLanguage#getPluralName <em>Plural Name</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Plural Name</em>'.
	 * @see com.humanfactor.emf.vernacular.model.ClassLanguage#getPluralName()
	 * @see #getClassLanguage()
	 * @generated
	 */
	EAttribute getClassLanguage_PluralName();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.ClassLanguage#getDescription <em>Description</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Description</em>'.
	 * @see com.humanfactor.emf.vernacular.model.ClassLanguage#getDescription()
	 * @see #getClassLanguage()
	 * @generated
	 */
	EAttribute getClassLanguage_Description();

	/**
	 * Returns the meta object for the containment reference list '{@link com.humanfactor.emf.vernacular.model.ClassLanguage#getFeatures <em>Features</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the containment reference list '<em>Features</em>'.
	 * @see com.humanfactor.emf.vernacular.model.ClassLanguage#getFeatures()
	 * @see #getClassLanguage()
	 * @generated
	 */
	EReference getClassLanguage_Features();

	/**
	 * Returns the meta object for class '{@link com.humanfactor.emf.vernacular.model.FeatureLanguage <em>Feature Language</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for class '<em>Feature Language</em>'.
	 * @see com.humanfactor.emf.vernacular.model.FeatureLanguage
	 * @generated
	 */
	EClass getFeatureLanguage();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.FeatureLanguage#getDisplayName <em>Display Name</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Display Name</em>'.
	 * @see com.humanfactor.emf.vernacular.model.FeatureLanguage#getDisplayName()
	 * @see #getFeatureLanguage()
	 * @generated
	 */
	EAttribute getFeatureLanguage_DisplayName();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.FeatureLanguage#getDescription <em>Description</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Description</em>'.
	 * @see com.humanfactor.emf.vernacular.model.FeatureLanguage#getDescription()
	 * @see #getFeatureLanguage()
	 * @generated
	 */
	EAttribute getFeatureLanguage_Description();

	/**
	 * Returns the meta object for class '{@link com.humanfactor.emf.vernacular.model.ClassIcons <em>Class Icons</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for class '<em>Class Icons</em>'.
	 * @see com.humanfactor.emf.vernacular.model.ClassIcons
	 * @generated
	 */
	EClass getClassIcons();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.ClassIcons#getImage <em>Image</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Image</em>'.
	 * @see com.humanfactor.emf.vernacular.model.ClassIcons#getImage()
	 * @see #getClassIcons()
	 * @generated
	 */
	EAttribute getClassIcons_Image();

	/**
	 * Returns the meta object for the containment reference list '{@link com.humanfactor.emf.vernacular.model.ClassIcons#getDecorators <em>Decorators</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the containment reference list '<em>Decorators</em>'.
	 * @see com.humanfactor.emf.vernacular.model.ClassIcons#getDecorators()
	 * @see #getClassIcons()
	 * @generated
	 */
	EReference getClassIcons_Decorators();

	/**
	 * Returns the meta object for the containment reference '{@link com.humanfactor.emf.vernacular.model.ClassIcons#getIcon <em>Icon</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the containment reference '<em>Icon</em>'.
	 * @see com.humanfactor.emf.vernacular.model.ClassIcons#getIcon()
	 * @see #getClassIcons()
	 * @generated
	 */
	EReference getClassIcons_Icon();

	/**
	 * Returns the meta object for the containment reference list '{@link com.humanfactor.emf.vernacular.model.ClassIcons#getFeatures <em>Features</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the containment reference list '<em>Features</em>'.
	 * @see com.humanfactor.emf.vernacular.model.ClassIcons#getFeatures()
	 * @see #getClassIcons()
	 * @generated
	 */
	EReference getClassIcons_Features();

	/**
	 * Returns the meta object for class '{@link com.humanfactor.emf.vernacular.model.FeatureIcons <em>Feature Icons</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for class '<em>Feature Icons</em>'.
	 * @see com.humanfactor.emf.vernacular.model.FeatureIcons
	 * @generated
	 */
	EClass getFeatureIcons();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.FeatureIcons#getImage <em>Image</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Image</em>'.
	 * @see com.humanfactor.emf.vernacular.model.FeatureIcons#getImage()
	 * @see #getFeatureIcons()
	 * @generated
	 */
	EAttribute getFeatureIcons_Image();

	/**
	 * Returns the meta object for the containment reference '{@link com.humanfactor.emf.vernacular.model.FeatureIcons#getIcon <em>Icon</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the containment reference '<em>Icon</em>'.
	 * @see com.humanfactor.emf.vernacular.model.FeatureIcons#getIcon()
	 * @see #getFeatureIcons()
	 * @generated
	 */
	EReference getFeatureIcons_Icon();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.FeatureIcons#getPartitionImage <em>Partition Image</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Partition Image</em>'.
	 * @see com.humanfactor.emf.vernacular.model.FeatureIcons#getPartitionImage()
	 * @see #getFeatureIcons()
	 * @generated
	 */
	EAttribute getFeatureIcons_PartitionImage();

	/**
	 * Returns the meta object for the containment reference '{@link com.humanfactor.emf.vernacular.model.FeatureIcons#getPartitionIcon <em>Partition Icon</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the containment reference '<em>Partition Icon</em>'.
	 * @see com.humanfactor.emf.vernacular.model.FeatureIcons#getPartitionIcon()
	 * @see #getFeatureIcons()
	 * @generated
	 */
	EReference getFeatureIcons_PartitionIcon();

	/**
	 * Returns the meta object for the containment reference list '{@link com.humanfactor.emf.vernacular.model.FeatureIcons#getDecorators <em>Decorators</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the containment reference list '<em>Decorators</em>'.
	 * @see com.humanfactor.emf.vernacular.model.FeatureIcons#getDecorators()
	 * @see #getFeatureIcons()
	 * @generated
	 */
	EReference getFeatureIcons_Decorators();

	/**
	 * Returns the meta object for class '{@link com.humanfactor.emf.vernacular.model.ClassNavigation <em>Class Navigation</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for class '<em>Class Navigation</em>'.
	 * @see com.humanfactor.emf.vernacular.model.ClassNavigation
	 * @generated
	 */
	EClass getClassNavigation();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.ClassNavigation#getHidden <em>Hidden</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Hidden</em>'.
	 * @see com.humanfactor.emf.vernacular.model.ClassNavigation#getHidden()
	 * @see #getClassNavigation()
	 * @generated
	 */
	EAttribute getClassNavigation_Hidden();

	/**
	 * Returns the meta object for the containment reference list '{@link com.humanfactor.emf.vernacular.model.ClassNavigation#getFilters <em>Filters</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the containment reference list '<em>Filters</em>'.
	 * @see com.humanfactor.emf.vernacular.model.ClassNavigation#getFilters()
	 * @see #getClassNavigation()
	 * @generated
	 */
	EReference getClassNavigation_Filters();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.ClassNavigation#getGroupReferences <em>Group References</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Group References</em>'.
	 * @see com.humanfactor.emf.vernacular.model.ClassNavigation#getGroupReferences()
	 * @see #getClassNavigation()
	 * @generated
	 */
	EAttribute getClassNavigation_GroupReferences();

	/**
	 * Returns the meta object for the containment reference list '{@link com.humanfactor.emf.vernacular.model.ClassNavigation#getTabs <em>Tabs</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the containment reference list '<em>Tabs</em>'.
	 * @see com.humanfactor.emf.vernacular.model.ClassNavigation#getTabs()
	 * @see #getClassNavigation()
	 * @generated
	 */
	EReference getClassNavigation_Tabs();

	/**
	 * Returns the meta object for the containment reference list '{@link com.humanfactor.emf.vernacular.model.ClassNavigation#getFeatures <em>Features</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the containment reference list '<em>Features</em>'.
	 * @see com.humanfactor.emf.vernacular.model.ClassNavigation#getFeatures()
	 * @see #getClassNavigation()
	 * @generated
	 */
	EReference getClassNavigation_Features();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.ClassNavigation#getShowRoot <em>Show Root</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Show Root</em>'.
	 * @see com.humanfactor.emf.vernacular.model.ClassNavigation#getShowRoot()
	 * @see #getClassNavigation()
	 * @generated
	 */
	EAttribute getClassNavigation_ShowRoot();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.ClassNavigation#getHideEmptyGroups <em>Hide Empty Groups</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Hide Empty Groups</em>'.
	 * @see com.humanfactor.emf.vernacular.model.ClassNavigation#getHideEmptyGroups()
	 * @see #getClassNavigation()
	 * @generated
	 */
	EAttribute getClassNavigation_HideEmptyGroups();

	/**
	 * Returns the meta object for class '{@link com.humanfactor.emf.vernacular.model.FeatureNavigation <em>Feature Navigation</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for class '<em>Feature Navigation</em>'.
	 * @see com.humanfactor.emf.vernacular.model.FeatureNavigation
	 * @generated
	 */
	EClass getFeatureNavigation();

	/**
	 * Returns the meta object for the containment reference '{@link com.humanfactor.emf.vernacular.model.FeatureNavigation#getGrouping <em>Grouping</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the containment reference '<em>Grouping</em>'.
	 * @see com.humanfactor.emf.vernacular.model.FeatureNavigation#getGrouping()
	 * @see #getFeatureNavigation()
	 * @generated
	 */
	EReference getFeatureNavigation_Grouping();

	/**
	 * Returns the meta object for the containment reference '{@link com.humanfactor.emf.vernacular.model.FeatureNavigation#getPartitioning <em>Partitioning</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the containment reference '<em>Partitioning</em>'.
	 * @see com.humanfactor.emf.vernacular.model.FeatureNavigation#getPartitioning()
	 * @see #getFeatureNavigation()
	 * @generated
	 */
	EReference getFeatureNavigation_Partitioning();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.FeatureNavigation#getOrder <em>Order</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Order</em>'.
	 * @see com.humanfactor.emf.vernacular.model.FeatureNavigation#getOrder()
	 * @see #getFeatureNavigation()
	 * @generated
	 */
	EAttribute getFeatureNavigation_Order();

	/**
	 * Returns the meta object for class '{@link com.humanfactor.emf.vernacular.model.ClassForms <em>Class Forms</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for class '<em>Class Forms</em>'.
	 * @see com.humanfactor.emf.vernacular.model.ClassForms
	 * @generated
	 */
	EClass getClassForms();

	/**
	 * Returns the meta object for the containment reference list '{@link com.humanfactor.emf.vernacular.model.ClassForms#getWizard <em>Wizard</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the containment reference list '<em>Wizard</em>'.
	 * @see com.humanfactor.emf.vernacular.model.ClassForms#getWizard()
	 * @see #getClassForms()
	 * @generated
	 */
	EReference getClassForms_Wizard();

	/**
	 * Returns the meta object for the containment reference list '{@link com.humanfactor.emf.vernacular.model.ClassForms#getForm <em>Form</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the containment reference list '<em>Form</em>'.
	 * @see com.humanfactor.emf.vernacular.model.ClassForms#getForm()
	 * @see #getClassForms()
	 * @generated
	 */
	EReference getClassForms_Form();

	/**
	 * Returns the meta object for the containment reference list '{@link com.humanfactor.emf.vernacular.model.ClassForms#getFeatures <em>Features</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the containment reference list '<em>Features</em>'.
	 * @see com.humanfactor.emf.vernacular.model.ClassForms#getFeatures()
	 * @see #getClassForms()
	 * @generated
	 */
	EReference getClassForms_Features();

	/**
	 * Returns the meta object for class '{@link com.humanfactor.emf.vernacular.model.FeatureForms <em>Feature Forms</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for class '<em>Feature Forms</em>'.
	 * @see com.humanfactor.emf.vernacular.model.FeatureForms
	 * @generated
	 */
	EClass getFeatureForms();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.FeatureForms#getEditor <em>Editor</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Editor</em>'.
	 * @see com.humanfactor.emf.vernacular.model.FeatureForms#getEditor()
	 * @see #getFeatureForms()
	 * @generated
	 */
	EAttribute getFeatureForms_Editor();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.FeatureForms#getReadOnlyWhen <em>Read Only When</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Read Only When</em>'.
	 * @see com.humanfactor.emf.vernacular.model.FeatureForms#getReadOnlyWhen()
	 * @see #getFeatureForms()
	 * @generated
	 */
	EAttribute getFeatureForms_ReadOnlyWhen();

	/**
	 * Returns the meta object for class '{@link com.humanfactor.emf.vernacular.model.ClassTables <em>Class Tables</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for class '<em>Class Tables</em>'.
	 * @see com.humanfactor.emf.vernacular.model.ClassTables
	 * @generated
	 */
	EClass getClassTables();

	/**
	 * Returns the meta object for the containment reference list '{@link com.humanfactor.emf.vernacular.model.ClassTables#getColumns <em>Columns</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the containment reference list '<em>Columns</em>'.
	 * @see com.humanfactor.emf.vernacular.model.ClassTables#getColumns()
	 * @see #getClassTables()
	 * @generated
	 */
	EReference getClassTables_Columns();

	/**
	 * Returns the meta object for the containment reference list '{@link com.humanfactor.emf.vernacular.model.ClassTables#getTreeColumns <em>Tree Columns</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the containment reference list '<em>Tree Columns</em>'.
	 * @see com.humanfactor.emf.vernacular.model.ClassTables#getTreeColumns()
	 * @see #getClassTables()
	 * @generated
	 */
	EReference getClassTables_TreeColumns();

	/**
	 * Returns the meta object for class '{@link com.humanfactor.emf.vernacular.model.ClassDiagrams <em>Class Diagrams</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for class '<em>Class Diagrams</em>'.
	 * @see com.humanfactor.emf.vernacular.model.ClassDiagrams
	 * @generated
	 */
	EClass getClassDiagrams();

	/**
	 * Returns the meta object for the containment reference list '{@link com.humanfactor.emf.vernacular.model.ClassDiagrams#getDiagrams <em>Diagrams</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the containment reference list '<em>Diagrams</em>'.
	 * @see com.humanfactor.emf.vernacular.model.ClassDiagrams#getDiagrams()
	 * @see #getClassDiagrams()
	 * @generated
	 */
	EReference getClassDiagrams_Diagrams();

	/**
	 * Returns the meta object for class '{@link com.humanfactor.emf.vernacular.model.ClassActions <em>Class Actions</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for class '<em>Class Actions</em>'.
	 * @see com.humanfactor.emf.vernacular.model.ClassActions
	 * @generated
	 */
	EClass getClassActions();

	/**
	 * Returns the meta object for the containment reference list '{@link com.humanfactor.emf.vernacular.model.ClassActions#getActions <em>Actions</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the containment reference list '<em>Actions</em>'.
	 * @see com.humanfactor.emf.vernacular.model.ClassActions#getActions()
	 * @see #getClassActions()
	 * @generated
	 */
	EReference getClassActions_Actions();

	/**
	 * Returns the meta object for class '{@link com.humanfactor.emf.vernacular.model.ClassPrivacy <em>Class Privacy</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for class '<em>Class Privacy</em>'.
	 * @see com.humanfactor.emf.vernacular.model.ClassPrivacy
	 * @generated
	 */
	EClass getClassPrivacy();

	/**
	 * Returns the meta object for the containment reference list '{@link com.humanfactor.emf.vernacular.model.ClassPrivacy#getFeatures <em>Features</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the containment reference list '<em>Features</em>'.
	 * @see com.humanfactor.emf.vernacular.model.ClassPrivacy#getFeatures()
	 * @see #getClassPrivacy()
	 * @generated
	 */
	EReference getClassPrivacy_Features();

	/**
	 * Returns the meta object for class '{@link com.humanfactor.emf.vernacular.model.FeaturePrivacy <em>Feature Privacy</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for class '<em>Feature Privacy</em>'.
	 * @see com.humanfactor.emf.vernacular.model.FeaturePrivacy
	 * @generated
	 */
	EClass getFeaturePrivacy();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.FeaturePrivacy#getPrivate <em>Private</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Private</em>'.
	 * @see com.humanfactor.emf.vernacular.model.FeaturePrivacy#getPrivate()
	 * @see #getFeaturePrivacy()
	 * @generated
	 */
	EAttribute getFeaturePrivacy_Private();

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
	 * Returns the meta object for the containment reference '{@link com.humanfactor.emf.vernacular.model.DecoratorSettings#getIcon <em>Icon</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the containment reference '<em>Icon</em>'.
	 * @see com.humanfactor.emf.vernacular.model.DecoratorSettings#getIcon()
	 * @see #getDecoratorSettings()
	 * @generated
	 */
	EReference getDecoratorSettings_Icon();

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
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.ActionSettings#getImage <em>Image</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Image</em>'.
	 * @see com.humanfactor.emf.vernacular.model.ActionSettings#getImage()
	 * @see #getActionSettings()
	 * @generated
	 */
	EAttribute getActionSettings_Image();

	/**
	 * Returns the meta object for the containment reference '{@link com.humanfactor.emf.vernacular.model.ActionSettings#getIcon <em>Icon</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the containment reference '<em>Icon</em>'.
	 * @see com.humanfactor.emf.vernacular.model.ActionSettings#getIcon()
	 * @see #getActionSettings()
	 * @generated
	 */
	EReference getActionSettings_Icon();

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
	 * Returns the meta object for the reference list '{@link com.humanfactor.emf.vernacular.model.NavigatorTab#getTargets <em>Targets</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the reference list '<em>Targets</em>'.
	 * @see com.humanfactor.emf.vernacular.model.NavigatorTab#getTargets()
	 * @see #getNavigatorTab()
	 * @generated
	 */
	EReference getNavigatorTab_Targets();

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
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.Column#getWidth <em>Width</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Width</em>'.
	 * @see com.humanfactor.emf.vernacular.model.Column#getWidth()
	 * @see #getColumn()
	 * @generated
	 */
	EAttribute getColumn_Width();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.Column#getAlignment <em>Alignment</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Alignment</em>'.
	 * @see com.humanfactor.emf.vernacular.model.Column#getAlignment()
	 * @see #getColumn()
	 * @generated
	 */
	EAttribute getColumn_Alignment();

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
	 * Returns the meta object for the reference '{@link com.humanfactor.emf.vernacular.model.FeatureColumn#getTarget <em>Target</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the reference '<em>Target</em>'.
	 * @see com.humanfactor.emf.vernacular.model.FeatureColumn#getTarget()
	 * @see #getFeatureColumn()
	 * @generated
	 */
	EReference getFeatureColumn_Target();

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
	 * Returns the meta object for the reference list '{@link com.humanfactor.emf.vernacular.model.WizardPage#getTargets <em>Targets</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the reference list '<em>Targets</em>'.
	 * @see com.humanfactor.emf.vernacular.model.WizardPage#getTargets()
	 * @see #getWizardPage()
	 * @generated
	 */
	EReference getWizardPage_Targets();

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
	 * Returns the meta object for the reference '{@link com.humanfactor.emf.vernacular.model.Field#getTarget <em>Target</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the reference '<em>Target</em>'.
	 * @see com.humanfactor.emf.vernacular.model.Field#getTarget()
	 * @see #getField()
	 * @generated
	 */
	EReference getField_Target();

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
	 * Returns the meta object for class '{@link com.humanfactor.emf.vernacular.model.EnumLanguage <em>Enum Language</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for class '<em>Enum Language</em>'.
	 * @see com.humanfactor.emf.vernacular.model.EnumLanguage
	 * @generated
	 */
	EClass getEnumLanguage();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.EnumLanguage#getName <em>Name</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Name</em>'.
	 * @see com.humanfactor.emf.vernacular.model.EnumLanguage#getName()
	 * @see #getEnumLanguage()
	 * @generated
	 */
	EAttribute getEnumLanguage_Name();

	/**
	 * Returns the meta object for the reference '{@link com.humanfactor.emf.vernacular.model.EnumLanguage#getTarget <em>Target</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the reference '<em>Target</em>'.
	 * @see com.humanfactor.emf.vernacular.model.EnumLanguage#getTarget()
	 * @see #getEnumLanguage()
	 * @generated
	 */
	EReference getEnumLanguage_Target();

	/**
	 * Returns the meta object for the containment reference list '{@link com.humanfactor.emf.vernacular.model.EnumLanguage#getLiterals <em>Literals</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the containment reference list '<em>Literals</em>'.
	 * @see com.humanfactor.emf.vernacular.model.EnumLanguage#getLiterals()
	 * @see #getEnumLanguage()
	 * @generated
	 */
	EReference getEnumLanguage_Literals();

	/**
	 * Returns the meta object for class '{@link com.humanfactor.emf.vernacular.model.LiteralLanguage <em>Literal Language</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for class '<em>Literal Language</em>'.
	 * @see com.humanfactor.emf.vernacular.model.LiteralLanguage
	 * @generated
	 */
	EClass getLiteralLanguage();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.LiteralLanguage#getName <em>Name</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Name</em>'.
	 * @see com.humanfactor.emf.vernacular.model.LiteralLanguage#getName()
	 * @see #getLiteralLanguage()
	 * @generated
	 */
	EAttribute getLiteralLanguage_Name();

	/**
	 * Returns the meta object for the reference '{@link com.humanfactor.emf.vernacular.model.LiteralLanguage#getTarget <em>Target</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the reference '<em>Target</em>'.
	 * @see com.humanfactor.emf.vernacular.model.LiteralLanguage#getTarget()
	 * @see #getLiteralLanguage()
	 * @generated
	 */
	EReference getLiteralLanguage_Target();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.LiteralLanguage#getDisplayName <em>Display Name</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Display Name</em>'.
	 * @see com.humanfactor.emf.vernacular.model.LiteralLanguage#getDisplayName()
	 * @see #getLiteralLanguage()
	 * @generated
	 */
	EAttribute getLiteralLanguage_DisplayName();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.LiteralLanguage#getDescription <em>Description</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Description</em>'.
	 * @see com.humanfactor.emf.vernacular.model.LiteralLanguage#getDescription()
	 * @see #getLiteralLanguage()
	 * @generated
	 */
	EAttribute getLiteralLanguage_Description();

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
	 * Returns the meta object for the reference '{@link com.humanfactor.emf.vernacular.model.NodeSettings#getTypeTarget <em>Type Target</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the reference '<em>Type Target</em>'.
	 * @see com.humanfactor.emf.vernacular.model.NodeSettings#getTypeTarget()
	 * @see #getNodeSettings()
	 * @generated
	 */
	EReference getNodeSettings_TypeTarget();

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
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.NodeSettings#getDarkForeground <em>Dark Foreground</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Dark Foreground</em>'.
	 * @see com.humanfactor.emf.vernacular.model.NodeSettings#getDarkForeground()
	 * @see #getNodeSettings()
	 * @generated
	 */
	EAttribute getNodeSettings_DarkForeground();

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
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.NodeSettings#getDarkBackground <em>Dark Background</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Dark Background</em>'.
	 * @see com.humanfactor.emf.vernacular.model.NodeSettings#getDarkBackground()
	 * @see #getNodeSettings()
	 * @generated
	 */
	EAttribute getNodeSettings_DarkBackground();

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
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.NodeSettings#getToolLabel <em>Tool Label</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Tool Label</em>'.
	 * @see com.humanfactor.emf.vernacular.model.NodeSettings#getToolLabel()
	 * @see #getNodeSettings()
	 * @generated
	 */
	EAttribute getNodeSettings_ToolLabel();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.NodeSettings#getToolImage <em>Tool Image</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Tool Image</em>'.
	 * @see com.humanfactor.emf.vernacular.model.NodeSettings#getToolImage()
	 * @see #getNodeSettings()
	 * @generated
	 */
	EAttribute getNodeSettings_ToolImage();

	/**
	 * Returns the meta object for the containment reference '{@link com.humanfactor.emf.vernacular.model.NodeSettings#getToolIcon <em>Tool Icon</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the containment reference '<em>Tool Icon</em>'.
	 * @see com.humanfactor.emf.vernacular.model.NodeSettings#getToolIcon()
	 * @see #getNodeSettings()
	 * @generated
	 */
	EReference getNodeSettings_ToolIcon();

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
	 * Returns the meta object for the reference '{@link com.humanfactor.emf.vernacular.model.EdgeSettings#getSourceTarget <em>Source Target</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the reference '<em>Source Target</em>'.
	 * @see com.humanfactor.emf.vernacular.model.EdgeSettings#getSourceTarget()
	 * @see #getEdgeSettings()
	 * @generated
	 */
	EReference getEdgeSettings_SourceTarget();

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
	 * Returns the meta object for the reference '{@link com.humanfactor.emf.vernacular.model.EdgeSettings#getReferenceTarget <em>Reference Target</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the reference '<em>Reference Target</em>'.
	 * @see com.humanfactor.emf.vernacular.model.EdgeSettings#getReferenceTarget()
	 * @see #getEdgeSettings()
	 * @generated
	 */
	EReference getEdgeSettings_ReferenceTarget();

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
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.EdgeSettings#getDarkForeground <em>Dark Foreground</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Dark Foreground</em>'.
	 * @see com.humanfactor.emf.vernacular.model.EdgeSettings#getDarkForeground()
	 * @see #getEdgeSettings()
	 * @generated
	 */
	EAttribute getEdgeSettings_DarkForeground();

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
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.EdgeSettings#getToolLabel <em>Tool Label</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Tool Label</em>'.
	 * @see com.humanfactor.emf.vernacular.model.EdgeSettings#getToolLabel()
	 * @see #getEdgeSettings()
	 * @generated
	 */
	EAttribute getEdgeSettings_ToolLabel();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.EdgeSettings#getToolImage <em>Tool Image</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Tool Image</em>'.
	 * @see com.humanfactor.emf.vernacular.model.EdgeSettings#getToolImage()
	 * @see #getEdgeSettings()
	 * @generated
	 */
	EAttribute getEdgeSettings_ToolImage();

	/**
	 * Returns the meta object for the containment reference '{@link com.humanfactor.emf.vernacular.model.EdgeSettings#getToolIcon <em>Tool Icon</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the containment reference '<em>Tool Icon</em>'.
	 * @see com.humanfactor.emf.vernacular.model.EdgeSettings#getToolIcon()
	 * @see #getEdgeSettings()
	 * @generated
	 */
	EReference getEdgeSettings_ToolIcon();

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
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.StyleSettings#getDarkForeground <em>Dark Foreground</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Dark Foreground</em>'.
	 * @see com.humanfactor.emf.vernacular.model.StyleSettings#getDarkForeground()
	 * @see #getStyleSettings()
	 * @generated
	 */
	EAttribute getStyleSettings_DarkForeground();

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
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.StyleSettings#getDarkBackground <em>Dark Background</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Dark Background</em>'.
	 * @see com.humanfactor.emf.vernacular.model.StyleSettings#getDarkBackground()
	 * @see #getStyleSettings()
	 * @generated
	 */
	EAttribute getStyleSettings_DarkBackground();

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
	 * Returns the meta object for class '{@link com.humanfactor.emf.vernacular.model.Palette <em>Palette</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for class '<em>Palette</em>'.
	 * @see com.humanfactor.emf.vernacular.model.Palette
	 * @generated
	 */
	EClass getPalette();

	/**
	 * Returns the meta object for the containment reference list '{@link com.humanfactor.emf.vernacular.model.Palette#getColors <em>Colors</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the containment reference list '<em>Colors</em>'.
	 * @see com.humanfactor.emf.vernacular.model.Palette#getColors()
	 * @see #getPalette()
	 * @generated
	 */
	EReference getPalette_Colors();

	/**
	 * Returns the meta object for class '{@link com.humanfactor.emf.vernacular.model.PaletteColor <em>Palette Color</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for class '<em>Palette Color</em>'.
	 * @see com.humanfactor.emf.vernacular.model.PaletteColor
	 * @generated
	 */
	EClass getPaletteColor();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.PaletteColor#getName <em>Name</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Name</em>'.
	 * @see com.humanfactor.emf.vernacular.model.PaletteColor#getName()
	 * @see #getPaletteColor()
	 * @generated
	 */
	EAttribute getPaletteColor_Name();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.PaletteColor#getValue <em>Value</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Value</em>'.
	 * @see com.humanfactor.emf.vernacular.model.PaletteColor#getValue()
	 * @see #getPaletteColor()
	 * @generated
	 */
	EAttribute getPaletteColor_Value();

	/**
	 * Returns the meta object for class '{@link com.humanfactor.emf.vernacular.model.IconDesign <em>Icon Design</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for class '<em>Icon Design</em>'.
	 * @see com.humanfactor.emf.vernacular.model.IconDesign
	 * @generated
	 */
	EClass getIconDesign();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.IconDesign#isGenerated <em>Generated</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Generated</em>'.
	 * @see com.humanfactor.emf.vernacular.model.IconDesign#isGenerated()
	 * @see #getIconDesign()
	 * @generated
	 */
	EAttribute getIconDesign_Generated();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.IconDesign#getMargin <em>Margin</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Margin</em>'.
	 * @see com.humanfactor.emf.vernacular.model.IconDesign#getMargin()
	 * @see #getIconDesign()
	 * @generated
	 */
	EAttribute getIconDesign_Margin();

	/**
	 * Returns the meta object for the containment reference '{@link com.humanfactor.emf.vernacular.model.IconDesign#getShape <em>Shape</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the containment reference '<em>Shape</em>'.
	 * @see com.humanfactor.emf.vernacular.model.IconDesign#getShape()
	 * @see #getIconDesign()
	 * @generated
	 */
	EReference getIconDesign_Shape();

	/**
	 * Returns the meta object for the containment reference '{@link com.humanfactor.emf.vernacular.model.IconDesign#getFigure <em>Figure</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the containment reference '<em>Figure</em>'.
	 * @see com.humanfactor.emf.vernacular.model.IconDesign#getFigure()
	 * @see #getIconDesign()
	 * @generated
	 */
	EReference getIconDesign_Figure();

	/**
	 * Returns the meta object for the containment reference list '{@link com.humanfactor.emf.vernacular.model.IconDesign#getBadges <em>Badges</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the containment reference list '<em>Badges</em>'.
	 * @see com.humanfactor.emf.vernacular.model.IconDesign#getBadges()
	 * @see #getIconDesign()
	 * @generated
	 */
	EReference getIconDesign_Badges();

	/**
	 * Returns the meta object for the containment reference '{@link com.humanfactor.emf.vernacular.model.IconDesign#getLibrary <em>Library</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the containment reference '<em>Library</em>'.
	 * @see com.humanfactor.emf.vernacular.model.IconDesign#getLibrary()
	 * @see #getIconDesign()
	 * @generated
	 */
	EReference getIconDesign_Library();

	/**
	 * Returns the meta object for class '{@link com.humanfactor.emf.vernacular.model.LibraryIcon <em>Library Icon</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for class '<em>Library Icon</em>'.
	 * @see com.humanfactor.emf.vernacular.model.LibraryIcon
	 * @generated
	 */
	EClass getLibraryIcon();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.LibraryIcon#getPath <em>Path</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Path</em>'.
	 * @see com.humanfactor.emf.vernacular.model.LibraryIcon#getPath()
	 * @see #getLibraryIcon()
	 * @generated
	 */
	EAttribute getLibraryIcon_Path();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.LibraryIcon#getSource <em>Source</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Source</em>'.
	 * @see com.humanfactor.emf.vernacular.model.LibraryIcon#getSource()
	 * @see #getLibraryIcon()
	 * @generated
	 */
	EAttribute getLibraryIcon_Source();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.LibraryIcon#getLicense <em>License</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>License</em>'.
	 * @see com.humanfactor.emf.vernacular.model.LibraryIcon#getLicense()
	 * @see #getLibraryIcon()
	 * @generated
	 */
	EAttribute getLibraryIcon_License();

	/**
	 * Returns the meta object for class '{@link com.humanfactor.emf.vernacular.model.ShapeDesign <em>Shape Design</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for class '<em>Shape Design</em>'.
	 * @see com.humanfactor.emf.vernacular.model.ShapeDesign
	 * @generated
	 */
	EClass getShapeDesign();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.ShapeDesign#getKind <em>Kind</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Kind</em>'.
	 * @see com.humanfactor.emf.vernacular.model.ShapeDesign#getKind()
	 * @see #getShapeDesign()
	 * @generated
	 */
	EAttribute getShapeDesign_Kind();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.ShapeDesign#getFill <em>Fill</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Fill</em>'.
	 * @see com.humanfactor.emf.vernacular.model.ShapeDesign#getFill()
	 * @see #getShapeDesign()
	 * @generated
	 */
	EAttribute getShapeDesign_Fill();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.ShapeDesign#getTint <em>Tint</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Tint</em>'.
	 * @see com.humanfactor.emf.vernacular.model.ShapeDesign#getTint()
	 * @see #getShapeDesign()
	 * @generated
	 */
	EAttribute getShapeDesign_Tint();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.ShapeDesign#getGradient <em>Gradient</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Gradient</em>'.
	 * @see com.humanfactor.emf.vernacular.model.ShapeDesign#getGradient()
	 * @see #getShapeDesign()
	 * @generated
	 */
	EAttribute getShapeDesign_Gradient();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.ShapeDesign#getStroke <em>Stroke</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Stroke</em>'.
	 * @see com.humanfactor.emf.vernacular.model.ShapeDesign#getStroke()
	 * @see #getShapeDesign()
	 * @generated
	 */
	EAttribute getShapeDesign_Stroke();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.ShapeDesign#getStrokeWidth <em>Stroke Width</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Stroke Width</em>'.
	 * @see com.humanfactor.emf.vernacular.model.ShapeDesign#getStrokeWidth()
	 * @see #getShapeDesign()
	 * @generated
	 */
	EAttribute getShapeDesign_StrokeWidth();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.ShapeDesign#getCornerRadius <em>Corner Radius</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Corner Radius</em>'.
	 * @see com.humanfactor.emf.vernacular.model.ShapeDesign#getCornerRadius()
	 * @see #getShapeDesign()
	 * @generated
	 */
	EAttribute getShapeDesign_CornerRadius();

	/**
	 * Returns the meta object for class '{@link com.humanfactor.emf.vernacular.model.FigureDesign <em>Figure Design</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for class '<em>Figure Design</em>'.
	 * @see com.humanfactor.emf.vernacular.model.FigureDesign
	 * @generated
	 */
	EClass getFigureDesign();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.FigureDesign#getText <em>Text</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Text</em>'.
	 * @see com.humanfactor.emf.vernacular.model.FigureDesign#getText()
	 * @see #getFigureDesign()
	 * @generated
	 */
	EAttribute getFigureDesign_Text();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.FigureDesign#getFont <em>Font</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Font</em>'.
	 * @see com.humanfactor.emf.vernacular.model.FigureDesign#getFont()
	 * @see #getFigureDesign()
	 * @generated
	 */
	EAttribute getFigureDesign_Font();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.FigureDesign#getFigure <em>Figure</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Figure</em>'.
	 * @see com.humanfactor.emf.vernacular.model.FigureDesign#getFigure()
	 * @see #getFigureDesign()
	 * @generated
	 */
	EAttribute getFigureDesign_Figure();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.FigureDesign#getColor <em>Color</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Color</em>'.
	 * @see com.humanfactor.emf.vernacular.model.FigureDesign#getColor()
	 * @see #getFigureDesign()
	 * @generated
	 */
	EAttribute getFigureDesign_Color();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.FigureDesign#getScale <em>Scale</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Scale</em>'.
	 * @see com.humanfactor.emf.vernacular.model.FigureDesign#getScale()
	 * @see #getFigureDesign()
	 * @generated
	 */
	EAttribute getFigureDesign_Scale();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.FigureDesign#getOffsetX <em>Offset X</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Offset X</em>'.
	 * @see com.humanfactor.emf.vernacular.model.FigureDesign#getOffsetX()
	 * @see #getFigureDesign()
	 * @generated
	 */
	EAttribute getFigureDesign_OffsetX();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.FigureDesign#getOffsetY <em>Offset Y</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Offset Y</em>'.
	 * @see com.humanfactor.emf.vernacular.model.FigureDesign#getOffsetY()
	 * @see #getFigureDesign()
	 * @generated
	 */
	EAttribute getFigureDesign_OffsetY();

	/**
	 * Returns the meta object for class '{@link com.humanfactor.emf.vernacular.model.BadgeDesign <em>Badge Design</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for class '<em>Badge Design</em>'.
	 * @see com.humanfactor.emf.vernacular.model.BadgeDesign
	 * @generated
	 */
	EClass getBadgeDesign();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.BadgeDesign#getCorner <em>Corner</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Corner</em>'.
	 * @see com.humanfactor.emf.vernacular.model.BadgeDesign#getCorner()
	 * @see #getBadgeDesign()
	 * @generated
	 */
	EAttribute getBadgeDesign_Corner();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.BadgeDesign#getFigure <em>Figure</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Figure</em>'.
	 * @see com.humanfactor.emf.vernacular.model.BadgeDesign#getFigure()
	 * @see #getBadgeDesign()
	 * @generated
	 */
	EAttribute getBadgeDesign_Figure();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.model.BadgeDesign#getColor <em>Color</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Color</em>'.
	 * @see com.humanfactor.emf.vernacular.model.BadgeDesign#getColor()
	 * @see #getBadgeDesign()
	 * @generated
	 */
	EAttribute getBadgeDesign_Color();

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
	 * Returns the meta object for enum '{@link com.humanfactor.emf.vernacular.model.ColumnAlignment <em>Column Alignment</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for enum '<em>Column Alignment</em>'.
	 * @see com.humanfactor.emf.vernacular.model.ColumnAlignment
	 * @generated
	 */
	EEnum getColumnAlignment();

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
	 * Returns the meta object for enum '{@link com.humanfactor.emf.vernacular.model.IconShape <em>Icon Shape</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for enum '<em>Icon Shape</em>'.
	 * @see com.humanfactor.emf.vernacular.model.IconShape
	 * @generated
	 */
	EEnum getIconShape();

	/**
	 * Returns the meta object for enum '{@link com.humanfactor.emf.vernacular.model.FigureFont <em>Figure Font</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for enum '<em>Figure Font</em>'.
	 * @see com.humanfactor.emf.vernacular.model.FigureFont
	 * @generated
	 */
	EEnum getFigureFont();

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
		 * The meta object literal for the '<em><b>Language</b></em>' containment reference list feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference VERNACULAR_MODEL__LANGUAGE = eINSTANCE.getVernacularModel_Language();

		/**
		 * The meta object literal for the '<em><b>Enums</b></em>' containment reference list feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference VERNACULAR_MODEL__ENUMS = eINSTANCE.getVernacularModel_Enums();

		/**
		 * The meta object literal for the '<em><b>Icons</b></em>' containment reference list feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference VERNACULAR_MODEL__ICONS = eINSTANCE.getVernacularModel_Icons();

		/**
		 * The meta object literal for the '<em><b>Navigation</b></em>' containment reference list feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference VERNACULAR_MODEL__NAVIGATION = eINSTANCE.getVernacularModel_Navigation();

		/**
		 * The meta object literal for the '<em><b>Forms</b></em>' containment reference list feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference VERNACULAR_MODEL__FORMS = eINSTANCE.getVernacularModel_Forms();

		/**
		 * The meta object literal for the '<em><b>Tables</b></em>' containment reference list feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference VERNACULAR_MODEL__TABLES = eINSTANCE.getVernacularModel_Tables();

		/**
		 * The meta object literal for the '<em><b>Diagrams</b></em>' containment reference list feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference VERNACULAR_MODEL__DIAGRAMS = eINSTANCE.getVernacularModel_Diagrams();

		/**
		 * The meta object literal for the '<em><b>Actions</b></em>' containment reference list feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference VERNACULAR_MODEL__ACTIONS = eINSTANCE.getVernacularModel_Actions();

		/**
		 * The meta object literal for the '<em><b>Privacy</b></em>' containment reference list feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference VERNACULAR_MODEL__PRIVACY = eINSTANCE.getVernacularModel_Privacy();

		/**
		 * The meta object literal for the '<em><b>Preferences</b></em>' containment reference list feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference VERNACULAR_MODEL__PREFERENCES = eINSTANCE.getVernacularModel_Preferences();

		/**
		 * The meta object literal for the '<em><b>Palette</b></em>' containment reference feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference VERNACULAR_MODEL__PALETTE = eINSTANCE.getVernacularModel_Palette();

		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.model.impl.ClassEntryImpl <em>Class Entry</em>}' class.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.model.impl.ClassEntryImpl
		 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getClassEntry()
		 * @generated
		 */
		EClass CLASS_ENTRY = eINSTANCE.getClassEntry();

		/**
		 * The meta object literal for the '<em><b>Name</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute CLASS_ENTRY__NAME = eINSTANCE.getClassEntry_Name();

		/**
		 * The meta object literal for the '<em><b>Target</b></em>' reference feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference CLASS_ENTRY__TARGET = eINSTANCE.getClassEntry_Target();

		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.model.impl.FeatureEntryImpl <em>Feature Entry</em>}' class.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.model.impl.FeatureEntryImpl
		 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getFeatureEntry()
		 * @generated
		 */
		EClass FEATURE_ENTRY = eINSTANCE.getFeatureEntry();

		/**
		 * The meta object literal for the '<em><b>Name</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute FEATURE_ENTRY__NAME = eINSTANCE.getFeatureEntry_Name();

		/**
		 * The meta object literal for the '<em><b>Target</b></em>' reference feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference FEATURE_ENTRY__TARGET = eINSTANCE.getFeatureEntry_Target();

		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.model.impl.ClassLanguageImpl <em>Class Language</em>}' class.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.model.impl.ClassLanguageImpl
		 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getClassLanguage()
		 * @generated
		 */
		EClass CLASS_LANGUAGE = eINSTANCE.getClassLanguage();

		/**
		 * The meta object literal for the '<em><b>Label</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute CLASS_LANGUAGE__LABEL = eINSTANCE.getClassLanguage_Label();

		/**
		 * The meta object literal for the '<em><b>Tooltip</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute CLASS_LANGUAGE__TOOLTIP = eINSTANCE.getClassLanguage_Tooltip();

		/**
		 * The meta object literal for the '<em><b>Display Name</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute CLASS_LANGUAGE__DISPLAY_NAME = eINSTANCE.getClassLanguage_DisplayName();

		/**
		 * The meta object literal for the '<em><b>Plural Name</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute CLASS_LANGUAGE__PLURAL_NAME = eINSTANCE.getClassLanguage_PluralName();

		/**
		 * The meta object literal for the '<em><b>Description</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute CLASS_LANGUAGE__DESCRIPTION = eINSTANCE.getClassLanguage_Description();

		/**
		 * The meta object literal for the '<em><b>Features</b></em>' containment reference list feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference CLASS_LANGUAGE__FEATURES = eINSTANCE.getClassLanguage_Features();

		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.model.impl.FeatureLanguageImpl <em>Feature Language</em>}' class.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.model.impl.FeatureLanguageImpl
		 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getFeatureLanguage()
		 * @generated
		 */
		EClass FEATURE_LANGUAGE = eINSTANCE.getFeatureLanguage();

		/**
		 * The meta object literal for the '<em><b>Display Name</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute FEATURE_LANGUAGE__DISPLAY_NAME = eINSTANCE.getFeatureLanguage_DisplayName();

		/**
		 * The meta object literal for the '<em><b>Description</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute FEATURE_LANGUAGE__DESCRIPTION = eINSTANCE.getFeatureLanguage_Description();

		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.model.impl.ClassIconsImpl <em>Class Icons</em>}' class.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.model.impl.ClassIconsImpl
		 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getClassIcons()
		 * @generated
		 */
		EClass CLASS_ICONS = eINSTANCE.getClassIcons();

		/**
		 * The meta object literal for the '<em><b>Image</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute CLASS_ICONS__IMAGE = eINSTANCE.getClassIcons_Image();

		/**
		 * The meta object literal for the '<em><b>Decorators</b></em>' containment reference list feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference CLASS_ICONS__DECORATORS = eINSTANCE.getClassIcons_Decorators();

		/**
		 * The meta object literal for the '<em><b>Icon</b></em>' containment reference feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference CLASS_ICONS__ICON = eINSTANCE.getClassIcons_Icon();

		/**
		 * The meta object literal for the '<em><b>Features</b></em>' containment reference list feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference CLASS_ICONS__FEATURES = eINSTANCE.getClassIcons_Features();

		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.model.impl.FeatureIconsImpl <em>Feature Icons</em>}' class.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.model.impl.FeatureIconsImpl
		 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getFeatureIcons()
		 * @generated
		 */
		EClass FEATURE_ICONS = eINSTANCE.getFeatureIcons();

		/**
		 * The meta object literal for the '<em><b>Image</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute FEATURE_ICONS__IMAGE = eINSTANCE.getFeatureIcons_Image();

		/**
		 * The meta object literal for the '<em><b>Icon</b></em>' containment reference feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference FEATURE_ICONS__ICON = eINSTANCE.getFeatureIcons_Icon();

		/**
		 * The meta object literal for the '<em><b>Partition Image</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute FEATURE_ICONS__PARTITION_IMAGE = eINSTANCE.getFeatureIcons_PartitionImage();

		/**
		 * The meta object literal for the '<em><b>Partition Icon</b></em>' containment reference feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference FEATURE_ICONS__PARTITION_ICON = eINSTANCE.getFeatureIcons_PartitionIcon();

		/**
		 * The meta object literal for the '<em><b>Decorators</b></em>' containment reference list feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference FEATURE_ICONS__DECORATORS = eINSTANCE.getFeatureIcons_Decorators();

		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.model.impl.ClassNavigationImpl <em>Class Navigation</em>}' class.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.model.impl.ClassNavigationImpl
		 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getClassNavigation()
		 * @generated
		 */
		EClass CLASS_NAVIGATION = eINSTANCE.getClassNavigation();

		/**
		 * The meta object literal for the '<em><b>Hidden</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute CLASS_NAVIGATION__HIDDEN = eINSTANCE.getClassNavigation_Hidden();

		/**
		 * The meta object literal for the '<em><b>Filters</b></em>' containment reference list feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference CLASS_NAVIGATION__FILTERS = eINSTANCE.getClassNavigation_Filters();

		/**
		 * The meta object literal for the '<em><b>Group References</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute CLASS_NAVIGATION__GROUP_REFERENCES = eINSTANCE.getClassNavigation_GroupReferences();

		/**
		 * The meta object literal for the '<em><b>Tabs</b></em>' containment reference list feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference CLASS_NAVIGATION__TABS = eINSTANCE.getClassNavigation_Tabs();

		/**
		 * The meta object literal for the '<em><b>Features</b></em>' containment reference list feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference CLASS_NAVIGATION__FEATURES = eINSTANCE.getClassNavigation_Features();

		/**
		 * The meta object literal for the '<em><b>Show Root</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute CLASS_NAVIGATION__SHOW_ROOT = eINSTANCE.getClassNavigation_ShowRoot();

		/**
		 * The meta object literal for the '<em><b>Hide Empty Groups</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute CLASS_NAVIGATION__HIDE_EMPTY_GROUPS = eINSTANCE.getClassNavigation_HideEmptyGroups();

		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.model.impl.FeatureNavigationImpl <em>Feature Navigation</em>}' class.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.model.impl.FeatureNavigationImpl
		 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getFeatureNavigation()
		 * @generated
		 */
		EClass FEATURE_NAVIGATION = eINSTANCE.getFeatureNavigation();

		/**
		 * The meta object literal for the '<em><b>Grouping</b></em>' containment reference feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference FEATURE_NAVIGATION__GROUPING = eINSTANCE.getFeatureNavigation_Grouping();

		/**
		 * The meta object literal for the '<em><b>Partitioning</b></em>' containment reference feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference FEATURE_NAVIGATION__PARTITIONING = eINSTANCE.getFeatureNavigation_Partitioning();

		/**
		 * The meta object literal for the '<em><b>Order</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute FEATURE_NAVIGATION__ORDER = eINSTANCE.getFeatureNavigation_Order();

		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.model.impl.ClassFormsImpl <em>Class Forms</em>}' class.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.model.impl.ClassFormsImpl
		 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getClassForms()
		 * @generated
		 */
		EClass CLASS_FORMS = eINSTANCE.getClassForms();

		/**
		 * The meta object literal for the '<em><b>Wizard</b></em>' containment reference list feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference CLASS_FORMS__WIZARD = eINSTANCE.getClassForms_Wizard();

		/**
		 * The meta object literal for the '<em><b>Form</b></em>' containment reference list feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference CLASS_FORMS__FORM = eINSTANCE.getClassForms_Form();

		/**
		 * The meta object literal for the '<em><b>Features</b></em>' containment reference list feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference CLASS_FORMS__FEATURES = eINSTANCE.getClassForms_Features();

		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.model.impl.FeatureFormsImpl <em>Feature Forms</em>}' class.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.model.impl.FeatureFormsImpl
		 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getFeatureForms()
		 * @generated
		 */
		EClass FEATURE_FORMS = eINSTANCE.getFeatureForms();

		/**
		 * The meta object literal for the '<em><b>Editor</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute FEATURE_FORMS__EDITOR = eINSTANCE.getFeatureForms_Editor();

		/**
		 * The meta object literal for the '<em><b>Read Only When</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute FEATURE_FORMS__READ_ONLY_WHEN = eINSTANCE.getFeatureForms_ReadOnlyWhen();

		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.model.impl.ClassTablesImpl <em>Class Tables</em>}' class.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.model.impl.ClassTablesImpl
		 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getClassTables()
		 * @generated
		 */
		EClass CLASS_TABLES = eINSTANCE.getClassTables();

		/**
		 * The meta object literal for the '<em><b>Columns</b></em>' containment reference list feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference CLASS_TABLES__COLUMNS = eINSTANCE.getClassTables_Columns();

		/**
		 * The meta object literal for the '<em><b>Tree Columns</b></em>' containment reference list feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference CLASS_TABLES__TREE_COLUMNS = eINSTANCE.getClassTables_TreeColumns();

		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.model.impl.ClassDiagramsImpl <em>Class Diagrams</em>}' class.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.model.impl.ClassDiagramsImpl
		 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getClassDiagrams()
		 * @generated
		 */
		EClass CLASS_DIAGRAMS = eINSTANCE.getClassDiagrams();

		/**
		 * The meta object literal for the '<em><b>Diagrams</b></em>' containment reference list feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference CLASS_DIAGRAMS__DIAGRAMS = eINSTANCE.getClassDiagrams_Diagrams();

		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.model.impl.ClassActionsImpl <em>Class Actions</em>}' class.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.model.impl.ClassActionsImpl
		 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getClassActions()
		 * @generated
		 */
		EClass CLASS_ACTIONS = eINSTANCE.getClassActions();

		/**
		 * The meta object literal for the '<em><b>Actions</b></em>' containment reference list feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference CLASS_ACTIONS__ACTIONS = eINSTANCE.getClassActions_Actions();

		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.model.impl.ClassPrivacyImpl <em>Class Privacy</em>}' class.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.model.impl.ClassPrivacyImpl
		 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getClassPrivacy()
		 * @generated
		 */
		EClass CLASS_PRIVACY = eINSTANCE.getClassPrivacy();

		/**
		 * The meta object literal for the '<em><b>Features</b></em>' containment reference list feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference CLASS_PRIVACY__FEATURES = eINSTANCE.getClassPrivacy_Features();

		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.model.impl.FeaturePrivacyImpl <em>Feature Privacy</em>}' class.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.model.impl.FeaturePrivacyImpl
		 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getFeaturePrivacy()
		 * @generated
		 */
		EClass FEATURE_PRIVACY = eINSTANCE.getFeaturePrivacy();

		/**
		 * The meta object literal for the '<em><b>Private</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute FEATURE_PRIVACY__PRIVATE = eINSTANCE.getFeaturePrivacy_Private();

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
		 * The meta object literal for the '<em><b>Icon</b></em>' containment reference feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference DECORATOR_SETTINGS__ICON = eINSTANCE.getDecoratorSettings_Icon();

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
		 * The meta object literal for the '<em><b>Image</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute ACTION_SETTINGS__IMAGE = eINSTANCE.getActionSettings_Image();

		/**
		 * The meta object literal for the '<em><b>Icon</b></em>' containment reference feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference ACTION_SETTINGS__ICON = eINSTANCE.getActionSettings_Icon();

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
		 * The meta object literal for the '<em><b>Targets</b></em>' reference list feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference NAVIGATOR_TAB__TARGETS = eINSTANCE.getNavigatorTab_Targets();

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
		 * The meta object literal for the '<em><b>Width</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute COLUMN__WIDTH = eINSTANCE.getColumn_Width();

		/**
		 * The meta object literal for the '<em><b>Alignment</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute COLUMN__ALIGNMENT = eINSTANCE.getColumn_Alignment();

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
		 * The meta object literal for the '<em><b>Target</b></em>' reference feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference FEATURE_COLUMN__TARGET = eINSTANCE.getFeatureColumn_Target();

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
		 * The meta object literal for the '<em><b>Targets</b></em>' reference list feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference WIZARD_PAGE__TARGETS = eINSTANCE.getWizardPage_Targets();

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
		 * The meta object literal for the '<em><b>Target</b></em>' reference feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference FIELD__TARGET = eINSTANCE.getField_Target();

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
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.model.impl.EnumLanguageImpl <em>Enum Language</em>}' class.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.model.impl.EnumLanguageImpl
		 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getEnumLanguage()
		 * @generated
		 */
		EClass ENUM_LANGUAGE = eINSTANCE.getEnumLanguage();

		/**
		 * The meta object literal for the '<em><b>Name</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute ENUM_LANGUAGE__NAME = eINSTANCE.getEnumLanguage_Name();

		/**
		 * The meta object literal for the '<em><b>Target</b></em>' reference feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference ENUM_LANGUAGE__TARGET = eINSTANCE.getEnumLanguage_Target();

		/**
		 * The meta object literal for the '<em><b>Literals</b></em>' containment reference list feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference ENUM_LANGUAGE__LITERALS = eINSTANCE.getEnumLanguage_Literals();

		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.model.impl.LiteralLanguageImpl <em>Literal Language</em>}' class.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.model.impl.LiteralLanguageImpl
		 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getLiteralLanguage()
		 * @generated
		 */
		EClass LITERAL_LANGUAGE = eINSTANCE.getLiteralLanguage();

		/**
		 * The meta object literal for the '<em><b>Name</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute LITERAL_LANGUAGE__NAME = eINSTANCE.getLiteralLanguage_Name();

		/**
		 * The meta object literal for the '<em><b>Target</b></em>' reference feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference LITERAL_LANGUAGE__TARGET = eINSTANCE.getLiteralLanguage_Target();

		/**
		 * The meta object literal for the '<em><b>Display Name</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute LITERAL_LANGUAGE__DISPLAY_NAME = eINSTANCE.getLiteralLanguage_DisplayName();

		/**
		 * The meta object literal for the '<em><b>Description</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute LITERAL_LANGUAGE__DESCRIPTION = eINSTANCE.getLiteralLanguage_Description();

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
		 * The meta object literal for the '<em><b>Type Target</b></em>' reference feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference NODE_SETTINGS__TYPE_TARGET = eINSTANCE.getNodeSettings_TypeTarget();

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
		 * The meta object literal for the '<em><b>Dark Foreground</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute NODE_SETTINGS__DARK_FOREGROUND = eINSTANCE.getNodeSettings_DarkForeground();

		/**
		 * The meta object literal for the '<em><b>Background</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute NODE_SETTINGS__BACKGROUND = eINSTANCE.getNodeSettings_Background();

		/**
		 * The meta object literal for the '<em><b>Dark Background</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute NODE_SETTINGS__DARK_BACKGROUND = eINSTANCE.getNodeSettings_DarkBackground();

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
		 * The meta object literal for the '<em><b>Tool Label</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute NODE_SETTINGS__TOOL_LABEL = eINSTANCE.getNodeSettings_ToolLabel();

		/**
		 * The meta object literal for the '<em><b>Tool Image</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute NODE_SETTINGS__TOOL_IMAGE = eINSTANCE.getNodeSettings_ToolImage();

		/**
		 * The meta object literal for the '<em><b>Tool Icon</b></em>' containment reference feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference NODE_SETTINGS__TOOL_ICON = eINSTANCE.getNodeSettings_ToolIcon();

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
		 * The meta object literal for the '<em><b>Source Target</b></em>' reference feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference EDGE_SETTINGS__SOURCE_TARGET = eINSTANCE.getEdgeSettings_SourceTarget();

		/**
		 * The meta object literal for the '<em><b>Reference</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute EDGE_SETTINGS__REFERENCE = eINSTANCE.getEdgeSettings_Reference();

		/**
		 * The meta object literal for the '<em><b>Reference Target</b></em>' reference feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference EDGE_SETTINGS__REFERENCE_TARGET = eINSTANCE.getEdgeSettings_ReferenceTarget();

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
		 * The meta object literal for the '<em><b>Dark Foreground</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute EDGE_SETTINGS__DARK_FOREGROUND = eINSTANCE.getEdgeSettings_DarkForeground();

		/**
		 * The meta object literal for the '<em><b>Styles</b></em>' containment reference list feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference EDGE_SETTINGS__STYLES = eINSTANCE.getEdgeSettings_Styles();

		/**
		 * The meta object literal for the '<em><b>Tool Label</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute EDGE_SETTINGS__TOOL_LABEL = eINSTANCE.getEdgeSettings_ToolLabel();

		/**
		 * The meta object literal for the '<em><b>Tool Image</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute EDGE_SETTINGS__TOOL_IMAGE = eINSTANCE.getEdgeSettings_ToolImage();

		/**
		 * The meta object literal for the '<em><b>Tool Icon</b></em>' containment reference feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference EDGE_SETTINGS__TOOL_ICON = eINSTANCE.getEdgeSettings_ToolIcon();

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
		 * The meta object literal for the '<em><b>Dark Foreground</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute STYLE_SETTINGS__DARK_FOREGROUND = eINSTANCE.getStyleSettings_DarkForeground();

		/**
		 * The meta object literal for the '<em><b>Background</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute STYLE_SETTINGS__BACKGROUND = eINSTANCE.getStyleSettings_Background();

		/**
		 * The meta object literal for the '<em><b>Dark Background</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute STYLE_SETTINGS__DARK_BACKGROUND = eINSTANCE.getStyleSettings_DarkBackground();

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
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.model.impl.PaletteImpl <em>Palette</em>}' class.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.model.impl.PaletteImpl
		 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getPalette()
		 * @generated
		 */
		EClass PALETTE = eINSTANCE.getPalette();

		/**
		 * The meta object literal for the '<em><b>Colors</b></em>' containment reference list feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference PALETTE__COLORS = eINSTANCE.getPalette_Colors();

		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.model.impl.PaletteColorImpl <em>Palette Color</em>}' class.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.model.impl.PaletteColorImpl
		 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getPaletteColor()
		 * @generated
		 */
		EClass PALETTE_COLOR = eINSTANCE.getPaletteColor();

		/**
		 * The meta object literal for the '<em><b>Name</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute PALETTE_COLOR__NAME = eINSTANCE.getPaletteColor_Name();

		/**
		 * The meta object literal for the '<em><b>Value</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute PALETTE_COLOR__VALUE = eINSTANCE.getPaletteColor_Value();

		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.model.impl.IconDesignImpl <em>Icon Design</em>}' class.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.model.impl.IconDesignImpl
		 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getIconDesign()
		 * @generated
		 */
		EClass ICON_DESIGN = eINSTANCE.getIconDesign();

		/**
		 * The meta object literal for the '<em><b>Generated</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute ICON_DESIGN__GENERATED = eINSTANCE.getIconDesign_Generated();

		/**
		 * The meta object literal for the '<em><b>Margin</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute ICON_DESIGN__MARGIN = eINSTANCE.getIconDesign_Margin();

		/**
		 * The meta object literal for the '<em><b>Shape</b></em>' containment reference feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference ICON_DESIGN__SHAPE = eINSTANCE.getIconDesign_Shape();

		/**
		 * The meta object literal for the '<em><b>Figure</b></em>' containment reference feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference ICON_DESIGN__FIGURE = eINSTANCE.getIconDesign_Figure();

		/**
		 * The meta object literal for the '<em><b>Badges</b></em>' containment reference list feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference ICON_DESIGN__BADGES = eINSTANCE.getIconDesign_Badges();

		/**
		 * The meta object literal for the '<em><b>Library</b></em>' containment reference feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference ICON_DESIGN__LIBRARY = eINSTANCE.getIconDesign_Library();

		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.model.impl.LibraryIconImpl <em>Library Icon</em>}' class.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.model.impl.LibraryIconImpl
		 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getLibraryIcon()
		 * @generated
		 */
		EClass LIBRARY_ICON = eINSTANCE.getLibraryIcon();

		/**
		 * The meta object literal for the '<em><b>Path</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute LIBRARY_ICON__PATH = eINSTANCE.getLibraryIcon_Path();

		/**
		 * The meta object literal for the '<em><b>Source</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute LIBRARY_ICON__SOURCE = eINSTANCE.getLibraryIcon_Source();

		/**
		 * The meta object literal for the '<em><b>License</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute LIBRARY_ICON__LICENSE = eINSTANCE.getLibraryIcon_License();

		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.model.impl.ShapeDesignImpl <em>Shape Design</em>}' class.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.model.impl.ShapeDesignImpl
		 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getShapeDesign()
		 * @generated
		 */
		EClass SHAPE_DESIGN = eINSTANCE.getShapeDesign();

		/**
		 * The meta object literal for the '<em><b>Kind</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute SHAPE_DESIGN__KIND = eINSTANCE.getShapeDesign_Kind();

		/**
		 * The meta object literal for the '<em><b>Fill</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute SHAPE_DESIGN__FILL = eINSTANCE.getShapeDesign_Fill();

		/**
		 * The meta object literal for the '<em><b>Tint</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute SHAPE_DESIGN__TINT = eINSTANCE.getShapeDesign_Tint();

		/**
		 * The meta object literal for the '<em><b>Gradient</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute SHAPE_DESIGN__GRADIENT = eINSTANCE.getShapeDesign_Gradient();

		/**
		 * The meta object literal for the '<em><b>Stroke</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute SHAPE_DESIGN__STROKE = eINSTANCE.getShapeDesign_Stroke();

		/**
		 * The meta object literal for the '<em><b>Stroke Width</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute SHAPE_DESIGN__STROKE_WIDTH = eINSTANCE.getShapeDesign_StrokeWidth();

		/**
		 * The meta object literal for the '<em><b>Corner Radius</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute SHAPE_DESIGN__CORNER_RADIUS = eINSTANCE.getShapeDesign_CornerRadius();

		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.model.impl.FigureDesignImpl <em>Figure Design</em>}' class.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.model.impl.FigureDesignImpl
		 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getFigureDesign()
		 * @generated
		 */
		EClass FIGURE_DESIGN = eINSTANCE.getFigureDesign();

		/**
		 * The meta object literal for the '<em><b>Text</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute FIGURE_DESIGN__TEXT = eINSTANCE.getFigureDesign_Text();

		/**
		 * The meta object literal for the '<em><b>Font</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute FIGURE_DESIGN__FONT = eINSTANCE.getFigureDesign_Font();

		/**
		 * The meta object literal for the '<em><b>Figure</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute FIGURE_DESIGN__FIGURE = eINSTANCE.getFigureDesign_Figure();

		/**
		 * The meta object literal for the '<em><b>Color</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute FIGURE_DESIGN__COLOR = eINSTANCE.getFigureDesign_Color();

		/**
		 * The meta object literal for the '<em><b>Scale</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute FIGURE_DESIGN__SCALE = eINSTANCE.getFigureDesign_Scale();

		/**
		 * The meta object literal for the '<em><b>Offset X</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute FIGURE_DESIGN__OFFSET_X = eINSTANCE.getFigureDesign_OffsetX();

		/**
		 * The meta object literal for the '<em><b>Offset Y</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute FIGURE_DESIGN__OFFSET_Y = eINSTANCE.getFigureDesign_OffsetY();

		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.model.impl.BadgeDesignImpl <em>Badge Design</em>}' class.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.model.impl.BadgeDesignImpl
		 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getBadgeDesign()
		 * @generated
		 */
		EClass BADGE_DESIGN = eINSTANCE.getBadgeDesign();

		/**
		 * The meta object literal for the '<em><b>Corner</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute BADGE_DESIGN__CORNER = eINSTANCE.getBadgeDesign_Corner();

		/**
		 * The meta object literal for the '<em><b>Figure</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute BADGE_DESIGN__FIGURE = eINSTANCE.getBadgeDesign_Figure();

		/**
		 * The meta object literal for the '<em><b>Color</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute BADGE_DESIGN__COLOR = eINSTANCE.getBadgeDesign_Color();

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
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.model.ColumnAlignment <em>Column Alignment</em>}' enum.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.model.ColumnAlignment
		 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getColumnAlignment()
		 * @generated
		 */
		EEnum COLUMN_ALIGNMENT = eINSTANCE.getColumnAlignment();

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

		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.model.IconShape <em>Icon Shape</em>}' enum.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.model.IconShape
		 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getIconShape()
		 * @generated
		 */
		EEnum ICON_SHAPE = eINSTANCE.getIconShape();

		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.model.FigureFont <em>Figure Font</em>}' enum.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.model.FigureFont
		 * @see com.humanfactor.emf.vernacular.model.impl.VernacularPackageImpl#getFigureFont()
		 * @generated
		 */
		EEnum FIGURE_FONT = eINSTANCE.getFigureFont();

	}

} //VernacularPackage

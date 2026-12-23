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

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EOperation;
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
 * The Vernacular Workbench's view of an application being designed: every part of its model, with what the Vernacular model file says about it.
 * <!-- end-model-doc -->
 * @see com.humanfactor.emf.vernacular.workbench.design.DesignFactory
 * @model kind="package"
 *        annotation="http://www.eclipse.org/emf/2002/Ecore settingDelegates='http://www.humanfactor.com/vernacular/behavior' invocationDelegates='http://www.humanfactor.com/vernacular/behavior'"
 * @generated
 */
public interface DesignPackage extends EPackage {
	/**
	 * The package name.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	String eNAME = "design";

	/**
	 * The package namespace URI.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	String eNS_URI = "http://www.humanfactor.com/vernacular/workbench/1.0";

	/**
	 * The package namespace name.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	String eNS_PREFIX = "design";

	/**
	 * The singleton instance of the package.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	DesignPackage eINSTANCE = com.humanfactor.emf.vernacular.workbench.design.impl.DesignPackageImpl.init();

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.workbench.design.impl.DomainPackageImpl <em>Domain Package</em>}' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.workbench.design.impl.DomainPackageImpl
	 * @see com.humanfactor.emf.vernacular.workbench.design.impl.DesignPackageImpl#getDomainPackage()
	 * @generated
	 */
	int DOMAIN_PACKAGE = 0;

	/**
	 * The feature id for the '<em><b>Name</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int DOMAIN_PACKAGE__NAME = 0;

	/**
	 * The feature id for the '<em><b>Described</b></em>' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int DOMAIN_PACKAGE__DESCRIBED = 1;

	/**
	 * The feature id for the '<em><b>File</b></em>' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int DOMAIN_PACKAGE__FILE = 2;

	/**
	 * The feature id for the '<em><b>File Name</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int DOMAIN_PACKAGE__FILE_NAME = 3;

	/**
	 * The feature id for the '<em><b>Types</b></em>' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int DOMAIN_PACKAGE__TYPES = 4;

	/**
	 * The feature id for the '<em><b>Preferences</b></em>' reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int DOMAIN_PACKAGE__PREFERENCES = 5;

	/**
	 * The feature id for the '<em><b>Unresolved</b></em>' reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int DOMAIN_PACKAGE__UNRESOLVED = 6;

	/**
	 * The feature id for the '<em><b>Index</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int DOMAIN_PACKAGE__INDEX = 7;

	/**
	 * The feature id for the '<em><b>Inheritable</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int DOMAIN_PACKAGE__INHERITABLE = 8;

	/**
	 * The number of structural features of the '<em>Domain Package</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int DOMAIN_PACKAGE_FEATURE_COUNT = 9;

	/**
	 * The number of operations of the '<em>Domain Package</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int DOMAIN_PACKAGE_OPERATION_COUNT = 0;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.workbench.design.impl.ApplicationImpl <em>Application</em>}' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.workbench.design.impl.ApplicationImpl
	 * @see com.humanfactor.emf.vernacular.workbench.design.impl.DesignPackageImpl#getApplication()
	 * @generated
	 */
	int APPLICATION = 1;

	/**
	 * The feature id for the '<em><b>Name</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int APPLICATION__NAME = DOMAIN_PACKAGE__NAME;

	/**
	 * The feature id for the '<em><b>Described</b></em>' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int APPLICATION__DESCRIBED = DOMAIN_PACKAGE__DESCRIBED;

	/**
	 * The feature id for the '<em><b>File</b></em>' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int APPLICATION__FILE = DOMAIN_PACKAGE__FILE;

	/**
	 * The feature id for the '<em><b>File Name</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int APPLICATION__FILE_NAME = DOMAIN_PACKAGE__FILE_NAME;

	/**
	 * The feature id for the '<em><b>Types</b></em>' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int APPLICATION__TYPES = DOMAIN_PACKAGE__TYPES;

	/**
	 * The feature id for the '<em><b>Preferences</b></em>' reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int APPLICATION__PREFERENCES = DOMAIN_PACKAGE__PREFERENCES;

	/**
	 * The feature id for the '<em><b>Unresolved</b></em>' reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int APPLICATION__UNRESOLVED = DOMAIN_PACKAGE__UNRESOLVED;

	/**
	 * The feature id for the '<em><b>Index</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int APPLICATION__INDEX = DOMAIN_PACKAGE__INDEX;

	/**
	 * The feature id for the '<em><b>Inheritable</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int APPLICATION__INHERITABLE = DOMAIN_PACKAGE__INHERITABLE;

	/**
	 * The feature id for the '<em><b>Packages</b></em>' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int APPLICATION__PACKAGES = DOMAIN_PACKAGE_FEATURE_COUNT + 0;

	/**
	 * The number of structural features of the '<em>Application</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int APPLICATION_FEATURE_COUNT = DOMAIN_PACKAGE_FEATURE_COUNT + 1;

	/**
	 * The number of operations of the '<em>Application</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int APPLICATION_OPERATION_COUNT = DOMAIN_PACKAGE_OPERATION_COUNT + 0;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.workbench.design.impl.DomainElementImpl <em>Domain Element</em>}' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.workbench.design.impl.DomainElementImpl
	 * @see com.humanfactor.emf.vernacular.workbench.design.impl.DesignPackageImpl#getDomainElement()
	 * @generated
	 */
	int DOMAIN_ELEMENT = 2;

	/**
	 * The feature id for the '<em><b>Element</b></em>' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int DOMAIN_ELEMENT__ELEMENT = 0;

	/**
	 * The feature id for the '<em><b>Name</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int DOMAIN_ELEMENT__NAME = 1;

	/**
	 * The feature id for the '<em><b>Customized</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int DOMAIN_ELEMENT__CUSTOMIZED = 2;

	/**
	 * The feature id for the '<em><b>Contexts</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int DOMAIN_ELEMENT__CONTEXTS = 3;

	/**
	 * The feature id for the '<em><b>Entries</b></em>' reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int DOMAIN_ELEMENT__ENTRIES = 4;

	/**
	 * The number of structural features of the '<em>Domain Element</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int DOMAIN_ELEMENT_FEATURE_COUNT = 5;

	/**
	 * The operation id for the '<em>Reset To Default</em>' operation.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int DOMAIN_ELEMENT___RESET_TO_DEFAULT = 0;

	/**
	 * The number of operations of the '<em>Domain Element</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int DOMAIN_ELEMENT_OPERATION_COUNT = 1;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.workbench.design.impl.DomainTypeImpl <em>Domain Type</em>}' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.workbench.design.impl.DomainTypeImpl
	 * @see com.humanfactor.emf.vernacular.workbench.design.impl.DesignPackageImpl#getDomainType()
	 * @generated
	 */
	int DOMAIN_TYPE = 3;

	/**
	 * The feature id for the '<em><b>Element</b></em>' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int DOMAIN_TYPE__ELEMENT = DOMAIN_ELEMENT__ELEMENT;

	/**
	 * The feature id for the '<em><b>Name</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int DOMAIN_TYPE__NAME = DOMAIN_ELEMENT__NAME;

	/**
	 * The feature id for the '<em><b>Customized</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int DOMAIN_TYPE__CUSTOMIZED = DOMAIN_ELEMENT__CUSTOMIZED;

	/**
	 * The feature id for the '<em><b>Contexts</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int DOMAIN_TYPE__CONTEXTS = DOMAIN_ELEMENT__CONTEXTS;

	/**
	 * The feature id for the '<em><b>Entries</b></em>' reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int DOMAIN_TYPE__ENTRIES = DOMAIN_ELEMENT__ENTRIES;

	/**
	 * The number of structural features of the '<em>Domain Type</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int DOMAIN_TYPE_FEATURE_COUNT = DOMAIN_ELEMENT_FEATURE_COUNT + 0;

	/**
	 * The operation id for the '<em>Reset To Default</em>' operation.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int DOMAIN_TYPE___RESET_TO_DEFAULT = DOMAIN_ELEMENT___RESET_TO_DEFAULT;

	/**
	 * The number of operations of the '<em>Domain Type</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int DOMAIN_TYPE_OPERATION_COUNT = DOMAIN_ELEMENT_OPERATION_COUNT + 0;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.workbench.design.impl.DomainClassImpl <em>Domain Class</em>}' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.workbench.design.impl.DomainClassImpl
	 * @see com.humanfactor.emf.vernacular.workbench.design.impl.DesignPackageImpl#getDomainClass()
	 * @generated
	 */
	int DOMAIN_CLASS = 4;

	/**
	 * The feature id for the '<em><b>Element</b></em>' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int DOMAIN_CLASS__ELEMENT = DOMAIN_TYPE__ELEMENT;

	/**
	 * The feature id for the '<em><b>Name</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int DOMAIN_CLASS__NAME = DOMAIN_TYPE__NAME;

	/**
	 * The feature id for the '<em><b>Customized</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int DOMAIN_CLASS__CUSTOMIZED = DOMAIN_TYPE__CUSTOMIZED;

	/**
	 * The feature id for the '<em><b>Contexts</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int DOMAIN_CLASS__CONTEXTS = DOMAIN_TYPE__CONTEXTS;

	/**
	 * The feature id for the '<em><b>Entries</b></em>' reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int DOMAIN_CLASS__ENTRIES = DOMAIN_TYPE__ENTRIES;

	/**
	 * The feature id for the '<em><b>Features</b></em>' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int DOMAIN_CLASS__FEATURES = DOMAIN_TYPE_FEATURE_COUNT + 0;

	/**
	 * The feature id for the '<em><b>Super Types</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int DOMAIN_CLASS__SUPER_TYPES = DOMAIN_TYPE_FEATURE_COUNT + 1;

	/**
	 * The feature id for the '<em><b>Inherited</b></em>' attribute list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int DOMAIN_CLASS__INHERITED = DOMAIN_TYPE_FEATURE_COUNT + 2;

	/**
	 * The number of structural features of the '<em>Domain Class</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int DOMAIN_CLASS_FEATURE_COUNT = DOMAIN_TYPE_FEATURE_COUNT + 3;

	/**
	 * The operation id for the '<em>Reset To Default</em>' operation.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int DOMAIN_CLASS___RESET_TO_DEFAULT = DOMAIN_TYPE___RESET_TO_DEFAULT;

	/**
	 * The number of operations of the '<em>Domain Class</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int DOMAIN_CLASS_OPERATION_COUNT = DOMAIN_TYPE_OPERATION_COUNT + 0;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.workbench.design.impl.DomainFeatureImpl <em>Domain Feature</em>}' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.workbench.design.impl.DomainFeatureImpl
	 * @see com.humanfactor.emf.vernacular.workbench.design.impl.DesignPackageImpl#getDomainFeature()
	 * @generated
	 */
	int DOMAIN_FEATURE = 5;

	/**
	 * The feature id for the '<em><b>Element</b></em>' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int DOMAIN_FEATURE__ELEMENT = DOMAIN_ELEMENT__ELEMENT;

	/**
	 * The feature id for the '<em><b>Name</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int DOMAIN_FEATURE__NAME = DOMAIN_ELEMENT__NAME;

	/**
	 * The feature id for the '<em><b>Customized</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int DOMAIN_FEATURE__CUSTOMIZED = DOMAIN_ELEMENT__CUSTOMIZED;

	/**
	 * The feature id for the '<em><b>Contexts</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int DOMAIN_FEATURE__CONTEXTS = DOMAIN_ELEMENT__CONTEXTS;

	/**
	 * The feature id for the '<em><b>Entries</b></em>' reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int DOMAIN_FEATURE__ENTRIES = DOMAIN_ELEMENT__ENTRIES;

	/**
	 * The feature id for the '<em><b>Type</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int DOMAIN_FEATURE__TYPE = DOMAIN_ELEMENT_FEATURE_COUNT + 0;

	/**
	 * The number of structural features of the '<em>Domain Feature</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int DOMAIN_FEATURE_FEATURE_COUNT = DOMAIN_ELEMENT_FEATURE_COUNT + 1;

	/**
	 * The operation id for the '<em>Reset To Default</em>' operation.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int DOMAIN_FEATURE___RESET_TO_DEFAULT = DOMAIN_ELEMENT___RESET_TO_DEFAULT;

	/**
	 * The number of operations of the '<em>Domain Feature</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int DOMAIN_FEATURE_OPERATION_COUNT = DOMAIN_ELEMENT_OPERATION_COUNT + 0;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.workbench.design.impl.DomainEnumImpl <em>Domain Enum</em>}' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.workbench.design.impl.DomainEnumImpl
	 * @see com.humanfactor.emf.vernacular.workbench.design.impl.DesignPackageImpl#getDomainEnum()
	 * @generated
	 */
	int DOMAIN_ENUM = 6;

	/**
	 * The feature id for the '<em><b>Element</b></em>' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int DOMAIN_ENUM__ELEMENT = DOMAIN_TYPE__ELEMENT;

	/**
	 * The feature id for the '<em><b>Name</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int DOMAIN_ENUM__NAME = DOMAIN_TYPE__NAME;

	/**
	 * The feature id for the '<em><b>Customized</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int DOMAIN_ENUM__CUSTOMIZED = DOMAIN_TYPE__CUSTOMIZED;

	/**
	 * The feature id for the '<em><b>Contexts</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int DOMAIN_ENUM__CONTEXTS = DOMAIN_TYPE__CONTEXTS;

	/**
	 * The feature id for the '<em><b>Entries</b></em>' reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int DOMAIN_ENUM__ENTRIES = DOMAIN_TYPE__ENTRIES;

	/**
	 * The feature id for the '<em><b>Values</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int DOMAIN_ENUM__VALUES = DOMAIN_TYPE_FEATURE_COUNT + 0;

	/**
	 * The number of structural features of the '<em>Domain Enum</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int DOMAIN_ENUM_FEATURE_COUNT = DOMAIN_TYPE_FEATURE_COUNT + 1;

	/**
	 * The operation id for the '<em>Reset To Default</em>' operation.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int DOMAIN_ENUM___RESET_TO_DEFAULT = DOMAIN_TYPE___RESET_TO_DEFAULT;

	/**
	 * The number of operations of the '<em>Domain Enum</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int DOMAIN_ENUM_OPERATION_COUNT = DOMAIN_TYPE_OPERATION_COUNT + 0;


	/**
	 * Returns the meta object for class '{@link com.humanfactor.emf.vernacular.workbench.design.DomainPackage <em>Domain Package</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for class '<em>Domain Package</em>'.
	 * @see com.humanfactor.emf.vernacular.workbench.design.DomainPackage
	 * @generated
	 */
	EClass getDomainPackage();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.workbench.design.DomainPackage#getName <em>Name</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Name</em>'.
	 * @see com.humanfactor.emf.vernacular.workbench.design.DomainPackage#getName()
	 * @see #getDomainPackage()
	 * @generated
	 */
	EAttribute getDomainPackage_Name();

	/**
	 * Returns the meta object for the reference '{@link com.humanfactor.emf.vernacular.workbench.design.DomainPackage#getDescribed <em>Described</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the reference '<em>Described</em>'.
	 * @see com.humanfactor.emf.vernacular.workbench.design.DomainPackage#getDescribed()
	 * @see #getDomainPackage()
	 * @generated
	 */
	EReference getDomainPackage_Described();

	/**
	 * Returns the meta object for the reference '{@link com.humanfactor.emf.vernacular.workbench.design.DomainPackage#getFile <em>File</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the reference '<em>File</em>'.
	 * @see com.humanfactor.emf.vernacular.workbench.design.DomainPackage#getFile()
	 * @see #getDomainPackage()
	 * @generated
	 */
	EReference getDomainPackage_File();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.workbench.design.DomainPackage#getFileName <em>File Name</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>File Name</em>'.
	 * @see com.humanfactor.emf.vernacular.workbench.design.DomainPackage#getFileName()
	 * @see #getDomainPackage()
	 * @generated
	 */
	EAttribute getDomainPackage_FileName();

	/**
	 * Returns the meta object for the containment reference list '{@link com.humanfactor.emf.vernacular.workbench.design.DomainPackage#getTypes <em>Types</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the containment reference list '<em>Types</em>'.
	 * @see com.humanfactor.emf.vernacular.workbench.design.DomainPackage#getTypes()
	 * @see #getDomainPackage()
	 * @generated
	 */
	EReference getDomainPackage_Types();

	/**
	 * Returns the meta object for the reference list '{@link com.humanfactor.emf.vernacular.workbench.design.DomainPackage#getPreferences <em>Preferences</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the reference list '<em>Preferences</em>'.
	 * @see com.humanfactor.emf.vernacular.workbench.design.DomainPackage#getPreferences()
	 * @see #getDomainPackage()
	 * @generated
	 */
	EReference getDomainPackage_Preferences();

	/**
	 * Returns the meta object for the reference list '{@link com.humanfactor.emf.vernacular.workbench.design.DomainPackage#getUnresolved <em>Unresolved</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the reference list '<em>Unresolved</em>'.
	 * @see com.humanfactor.emf.vernacular.workbench.design.DomainPackage#getUnresolved()
	 * @see #getDomainPackage()
	 * @generated
	 */
	EReference getDomainPackage_Unresolved();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.workbench.design.DomainPackage#getIndex <em>Index</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Index</em>'.
	 * @see com.humanfactor.emf.vernacular.workbench.design.DomainPackage#getIndex()
	 * @see #getDomainPackage()
	 * @generated
	 */
	EAttribute getDomainPackage_Index();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.workbench.design.DomainPackage#getInheritable <em>Inheritable</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Inheritable</em>'.
	 * @see com.humanfactor.emf.vernacular.workbench.design.DomainPackage#getInheritable()
	 * @see #getDomainPackage()
	 * @generated
	 */
	EAttribute getDomainPackage_Inheritable();

	/**
	 * Returns the meta object for class '{@link com.humanfactor.emf.vernacular.workbench.design.Application <em>Application</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for class '<em>Application</em>'.
	 * @see com.humanfactor.emf.vernacular.workbench.design.Application
	 * @generated
	 */
	EClass getApplication();

	/**
	 * Returns the meta object for the containment reference list '{@link com.humanfactor.emf.vernacular.workbench.design.Application#getPackages <em>Packages</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the containment reference list '<em>Packages</em>'.
	 * @see com.humanfactor.emf.vernacular.workbench.design.Application#getPackages()
	 * @see #getApplication()
	 * @generated
	 */
	EReference getApplication_Packages();

	/**
	 * Returns the meta object for class '{@link com.humanfactor.emf.vernacular.workbench.design.DomainElement <em>Domain Element</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for class '<em>Domain Element</em>'.
	 * @see com.humanfactor.emf.vernacular.workbench.design.DomainElement
	 * @generated
	 */
	EClass getDomainElement();

	/**
	 * Returns the meta object for the reference '{@link com.humanfactor.emf.vernacular.workbench.design.DomainElement#getElement <em>Element</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the reference '<em>Element</em>'.
	 * @see com.humanfactor.emf.vernacular.workbench.design.DomainElement#getElement()
	 * @see #getDomainElement()
	 * @generated
	 */
	EReference getDomainElement_Element();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.workbench.design.DomainElement#getName <em>Name</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Name</em>'.
	 * @see com.humanfactor.emf.vernacular.workbench.design.DomainElement#getName()
	 * @see #getDomainElement()
	 * @generated
	 */
	EAttribute getDomainElement_Name();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.workbench.design.DomainElement#isCustomized <em>Customized</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Customized</em>'.
	 * @see com.humanfactor.emf.vernacular.workbench.design.DomainElement#isCustomized()
	 * @see #getDomainElement()
	 * @generated
	 */
	EAttribute getDomainElement_Customized();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.workbench.design.DomainElement#getContexts <em>Contexts</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Contexts</em>'.
	 * @see com.humanfactor.emf.vernacular.workbench.design.DomainElement#getContexts()
	 * @see #getDomainElement()
	 * @generated
	 */
	EAttribute getDomainElement_Contexts();

	/**
	 * Returns the meta object for the reference list '{@link com.humanfactor.emf.vernacular.workbench.design.DomainElement#getEntries <em>Entries</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the reference list '<em>Entries</em>'.
	 * @see com.humanfactor.emf.vernacular.workbench.design.DomainElement#getEntries()
	 * @see #getDomainElement()
	 * @generated
	 */
	EReference getDomainElement_Entries();

	/**
	 * Returns the meta object for the '{@link com.humanfactor.emf.vernacular.workbench.design.DomainElement#resetToDefault() <em>Reset To Default</em>}' operation.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the '<em>Reset To Default</em>' operation.
	 * @see com.humanfactor.emf.vernacular.workbench.design.DomainElement#resetToDefault()
	 * @generated
	 */
	EOperation getDomainElement__ResetToDefault();

	/**
	 * Returns the meta object for class '{@link com.humanfactor.emf.vernacular.workbench.design.DomainType <em>Domain Type</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for class '<em>Domain Type</em>'.
	 * @see com.humanfactor.emf.vernacular.workbench.design.DomainType
	 * @generated
	 */
	EClass getDomainType();

	/**
	 * Returns the meta object for class '{@link com.humanfactor.emf.vernacular.workbench.design.DomainClass <em>Domain Class</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for class '<em>Domain Class</em>'.
	 * @see com.humanfactor.emf.vernacular.workbench.design.DomainClass
	 * @generated
	 */
	EClass getDomainClass();

	/**
	 * Returns the meta object for the containment reference list '{@link com.humanfactor.emf.vernacular.workbench.design.DomainClass#getFeatures <em>Features</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the containment reference list '<em>Features</em>'.
	 * @see com.humanfactor.emf.vernacular.workbench.design.DomainClass#getFeatures()
	 * @see #getDomainClass()
	 * @generated
	 */
	EReference getDomainClass_Features();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.workbench.design.DomainClass#getSuperTypes <em>Super Types</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Super Types</em>'.
	 * @see com.humanfactor.emf.vernacular.workbench.design.DomainClass#getSuperTypes()
	 * @see #getDomainClass()
	 * @generated
	 */
	EAttribute getDomainClass_SuperTypes();

	/**
	 * Returns the meta object for the attribute list '{@link com.humanfactor.emf.vernacular.workbench.design.DomainClass#getInherited <em>Inherited</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute list '<em>Inherited</em>'.
	 * @see com.humanfactor.emf.vernacular.workbench.design.DomainClass#getInherited()
	 * @see #getDomainClass()
	 * @generated
	 */
	EAttribute getDomainClass_Inherited();

	/**
	 * Returns the meta object for class '{@link com.humanfactor.emf.vernacular.workbench.design.DomainFeature <em>Domain Feature</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for class '<em>Domain Feature</em>'.
	 * @see com.humanfactor.emf.vernacular.workbench.design.DomainFeature
	 * @generated
	 */
	EClass getDomainFeature();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.workbench.design.DomainFeature#getType <em>Type</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Type</em>'.
	 * @see com.humanfactor.emf.vernacular.workbench.design.DomainFeature#getType()
	 * @see #getDomainFeature()
	 * @generated
	 */
	EAttribute getDomainFeature_Type();

	/**
	 * Returns the meta object for class '{@link com.humanfactor.emf.vernacular.workbench.design.DomainEnum <em>Domain Enum</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for class '<em>Domain Enum</em>'.
	 * @see com.humanfactor.emf.vernacular.workbench.design.DomainEnum
	 * @generated
	 */
	EClass getDomainEnum();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.workbench.design.DomainEnum#getValues <em>Values</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Values</em>'.
	 * @see com.humanfactor.emf.vernacular.workbench.design.DomainEnum#getValues()
	 * @see #getDomainEnum()
	 * @generated
	 */
	EAttribute getDomainEnum_Values();

	/**
	 * Returns the factory that creates the instances of the model.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the factory that creates the instances of the model.
	 * @generated
	 */
	DesignFactory getDesignFactory();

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
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.workbench.design.impl.DomainPackageImpl <em>Domain Package</em>}' class.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.workbench.design.impl.DomainPackageImpl
		 * @see com.humanfactor.emf.vernacular.workbench.design.impl.DesignPackageImpl#getDomainPackage()
		 * @generated
		 */
		EClass DOMAIN_PACKAGE = eINSTANCE.getDomainPackage();

		/**
		 * The meta object literal for the '<em><b>Name</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute DOMAIN_PACKAGE__NAME = eINSTANCE.getDomainPackage_Name();

		/**
		 * The meta object literal for the '<em><b>Described</b></em>' reference feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference DOMAIN_PACKAGE__DESCRIBED = eINSTANCE.getDomainPackage_Described();

		/**
		 * The meta object literal for the '<em><b>File</b></em>' reference feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference DOMAIN_PACKAGE__FILE = eINSTANCE.getDomainPackage_File();

		/**
		 * The meta object literal for the '<em><b>File Name</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute DOMAIN_PACKAGE__FILE_NAME = eINSTANCE.getDomainPackage_FileName();

		/**
		 * The meta object literal for the '<em><b>Types</b></em>' containment reference list feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference DOMAIN_PACKAGE__TYPES = eINSTANCE.getDomainPackage_Types();

		/**
		 * The meta object literal for the '<em><b>Preferences</b></em>' reference list feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference DOMAIN_PACKAGE__PREFERENCES = eINSTANCE.getDomainPackage_Preferences();

		/**
		 * The meta object literal for the '<em><b>Unresolved</b></em>' reference list feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference DOMAIN_PACKAGE__UNRESOLVED = eINSTANCE.getDomainPackage_Unresolved();

		/**
		 * The meta object literal for the '<em><b>Index</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute DOMAIN_PACKAGE__INDEX = eINSTANCE.getDomainPackage_Index();

		/**
		 * The meta object literal for the '<em><b>Inheritable</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute DOMAIN_PACKAGE__INHERITABLE = eINSTANCE.getDomainPackage_Inheritable();

		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.workbench.design.impl.ApplicationImpl <em>Application</em>}' class.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.workbench.design.impl.ApplicationImpl
		 * @see com.humanfactor.emf.vernacular.workbench.design.impl.DesignPackageImpl#getApplication()
		 * @generated
		 */
		EClass APPLICATION = eINSTANCE.getApplication();

		/**
		 * The meta object literal for the '<em><b>Packages</b></em>' containment reference list feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference APPLICATION__PACKAGES = eINSTANCE.getApplication_Packages();

		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.workbench.design.impl.DomainElementImpl <em>Domain Element</em>}' class.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.workbench.design.impl.DomainElementImpl
		 * @see com.humanfactor.emf.vernacular.workbench.design.impl.DesignPackageImpl#getDomainElement()
		 * @generated
		 */
		EClass DOMAIN_ELEMENT = eINSTANCE.getDomainElement();

		/**
		 * The meta object literal for the '<em><b>Element</b></em>' reference feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference DOMAIN_ELEMENT__ELEMENT = eINSTANCE.getDomainElement_Element();

		/**
		 * The meta object literal for the '<em><b>Name</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute DOMAIN_ELEMENT__NAME = eINSTANCE.getDomainElement_Name();

		/**
		 * The meta object literal for the '<em><b>Customized</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute DOMAIN_ELEMENT__CUSTOMIZED = eINSTANCE.getDomainElement_Customized();

		/**
		 * The meta object literal for the '<em><b>Contexts</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute DOMAIN_ELEMENT__CONTEXTS = eINSTANCE.getDomainElement_Contexts();

		/**
		 * The meta object literal for the '<em><b>Entries</b></em>' reference list feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference DOMAIN_ELEMENT__ENTRIES = eINSTANCE.getDomainElement_Entries();

		/**
		 * The meta object literal for the '<em><b>Reset To Default</b></em>' operation.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EOperation DOMAIN_ELEMENT___RESET_TO_DEFAULT = eINSTANCE.getDomainElement__ResetToDefault();

		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.workbench.design.impl.DomainTypeImpl <em>Domain Type</em>}' class.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.workbench.design.impl.DomainTypeImpl
		 * @see com.humanfactor.emf.vernacular.workbench.design.impl.DesignPackageImpl#getDomainType()
		 * @generated
		 */
		EClass DOMAIN_TYPE = eINSTANCE.getDomainType();

		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.workbench.design.impl.DomainClassImpl <em>Domain Class</em>}' class.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.workbench.design.impl.DomainClassImpl
		 * @see com.humanfactor.emf.vernacular.workbench.design.impl.DesignPackageImpl#getDomainClass()
		 * @generated
		 */
		EClass DOMAIN_CLASS = eINSTANCE.getDomainClass();

		/**
		 * The meta object literal for the '<em><b>Features</b></em>' containment reference list feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference DOMAIN_CLASS__FEATURES = eINSTANCE.getDomainClass_Features();

		/**
		 * The meta object literal for the '<em><b>Super Types</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute DOMAIN_CLASS__SUPER_TYPES = eINSTANCE.getDomainClass_SuperTypes();

		/**
		 * The meta object literal for the '<em><b>Inherited</b></em>' attribute list feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute DOMAIN_CLASS__INHERITED = eINSTANCE.getDomainClass_Inherited();

		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.workbench.design.impl.DomainFeatureImpl <em>Domain Feature</em>}' class.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.workbench.design.impl.DomainFeatureImpl
		 * @see com.humanfactor.emf.vernacular.workbench.design.impl.DesignPackageImpl#getDomainFeature()
		 * @generated
		 */
		EClass DOMAIN_FEATURE = eINSTANCE.getDomainFeature();

		/**
		 * The meta object literal for the '<em><b>Type</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute DOMAIN_FEATURE__TYPE = eINSTANCE.getDomainFeature_Type();

		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.workbench.design.impl.DomainEnumImpl <em>Domain Enum</em>}' class.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.workbench.design.impl.DomainEnumImpl
		 * @see com.humanfactor.emf.vernacular.workbench.design.impl.DesignPackageImpl#getDomainEnum()
		 * @generated
		 */
		EClass DOMAIN_ENUM = eINSTANCE.getDomainEnum();

		/**
		 * The meta object literal for the '<em><b>Values</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute DOMAIN_ENUM__VALUES = eINSTANCE.getDomainEnum_Values();

	}

} //DesignPackage

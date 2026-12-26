/**
 * Copyright (c) 2026 Vernacular contributors.
 * 
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0.
 * 
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.workbench.rules;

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
 * The validation rules that an Ecore model declares, as objects that the Vernacular Workbench edits.
 * <!-- end-model-doc -->
 * @see com.humanfactor.emf.vernacular.workbench.rules.RulesFactory
 * @model kind="package"
 *        annotation="http://www.eclipse.org/emf/2002/Ecore settingDelegates='http://www.humanfactor.com/vernacular/behavior'"
 * @generated
 */
public interface RulesPackage extends EPackage {
	/**
	 * The package name.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	String eNAME = "rules";

	/**
	 * The package namespace URI.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	String eNS_URI = "http://www.humanfactor.com/vernacular/rules/1.0";

	/**
	 * The package namespace name.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	String eNS_PREFIX = "rules";

	/**
	 * The singleton instance of the package.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	RulesPackage eINSTANCE = com.humanfactor.emf.vernacular.workbench.rules.impl.RulesPackageImpl.init();

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.workbench.rules.impl.RuledElementImpl <em>Ruled Element</em>}' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.workbench.rules.impl.RuledElementImpl
	 * @see com.humanfactor.emf.vernacular.workbench.rules.impl.RulesPackageImpl#getRuledElement()
	 * @generated
	 */
	int RULED_ELEMENT = 0;

	/**
	 * The feature id for the '<em><b>Element</b></em>' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int RULED_ELEMENT__ELEMENT = 0;

	/**
	 * The feature id for the '<em><b>Rules</b></em>' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int RULED_ELEMENT__RULES = 1;

	/**
	 * The feature id for the '<em><b>Others</b></em>' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int RULED_ELEMENT__OTHERS = 2;

	/**
	 * The number of structural features of the '<em>Ruled Element</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int RULED_ELEMENT_FEATURE_COUNT = 3;

	/**
	 * The number of operations of the '<em>Ruled Element</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int RULED_ELEMENT_OPERATION_COUNT = 0;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.workbench.rules.impl.RuledPackageImpl <em>Ruled Package</em>}' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.workbench.rules.impl.RuledPackageImpl
	 * @see com.humanfactor.emf.vernacular.workbench.rules.impl.RulesPackageImpl#getRuledPackage()
	 * @generated
	 */
	int RULED_PACKAGE = 1;

	/**
	 * The feature id for the '<em><b>Described</b></em>' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int RULED_PACKAGE__DESCRIBED = 0;

	/**
	 * The feature id for the '<em><b>Types</b></em>' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int RULED_PACKAGE__TYPES = 1;

	/**
	 * The feature id for the '<em><b>Packages</b></em>' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int RULED_PACKAGE__PACKAGES = 2;

	/**
	 * The number of structural features of the '<em>Ruled Package</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int RULED_PACKAGE_FEATURE_COUNT = 3;

	/**
	 * The number of operations of the '<em>Ruled Package</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int RULED_PACKAGE_OPERATION_COUNT = 0;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.workbench.rules.impl.RuledClassImpl <em>Ruled Class</em>}' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.workbench.rules.impl.RuledClassImpl
	 * @see com.humanfactor.emf.vernacular.workbench.rules.impl.RulesPackageImpl#getRuledClass()
	 * @generated
	 */
	int RULED_CLASS = 2;

	/**
	 * The feature id for the '<em><b>Element</b></em>' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int RULED_CLASS__ELEMENT = RULED_ELEMENT__ELEMENT;

	/**
	 * The feature id for the '<em><b>Rules</b></em>' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int RULED_CLASS__RULES = RULED_ELEMENT__RULES;

	/**
	 * The feature id for the '<em><b>Others</b></em>' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int RULED_CLASS__OTHERS = RULED_ELEMENT__OTHERS;

	/**
	 * The feature id for the '<em><b>Features</b></em>' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int RULED_CLASS__FEATURES = RULED_ELEMENT_FEATURE_COUNT + 0;

	/**
	 * The feature id for the '<em><b>Super Types</b></em>' reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int RULED_CLASS__SUPER_TYPES = RULED_ELEMENT_FEATURE_COUNT + 1;

	/**
	 * The feature id for the '<em><b>Inherited</b></em>' attribute list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int RULED_CLASS__INHERITED = RULED_ELEMENT_FEATURE_COUNT + 2;

	/**
	 * The feature id for the '<em><b>Summary</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int RULED_CLASS__SUMMARY = RULED_ELEMENT_FEATURE_COUNT + 3;

	/**
	 * The number of structural features of the '<em>Ruled Class</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int RULED_CLASS_FEATURE_COUNT = RULED_ELEMENT_FEATURE_COUNT + 4;

	/**
	 * The number of operations of the '<em>Ruled Class</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int RULED_CLASS_OPERATION_COUNT = RULED_ELEMENT_OPERATION_COUNT + 0;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.workbench.rules.impl.RuledFeatureImpl <em>Ruled Feature</em>}' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.workbench.rules.impl.RuledFeatureImpl
	 * @see com.humanfactor.emf.vernacular.workbench.rules.impl.RulesPackageImpl#getRuledFeature()
	 * @generated
	 */
	int RULED_FEATURE = 3;

	/**
	 * The feature id for the '<em><b>Element</b></em>' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int RULED_FEATURE__ELEMENT = RULED_ELEMENT__ELEMENT;

	/**
	 * The feature id for the '<em><b>Rules</b></em>' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int RULED_FEATURE__RULES = RULED_ELEMENT__RULES;

	/**
	 * The feature id for the '<em><b>Others</b></em>' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int RULED_FEATURE__OTHERS = RULED_ELEMENT__OTHERS;

	/**
	 * The feature id for the '<em><b>Key Policy</b></em>' containment reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int RULED_FEATURE__KEY_POLICY = RULED_ELEMENT_FEATURE_COUNT + 0;

	/**
	 * The feature id for the '<em><b>Summary</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int RULED_FEATURE__SUMMARY = RULED_ELEMENT_FEATURE_COUNT + 1;

	/**
	 * The number of structural features of the '<em>Ruled Feature</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int RULED_FEATURE_FEATURE_COUNT = RULED_ELEMENT_FEATURE_COUNT + 2;

	/**
	 * The number of operations of the '<em>Ruled Feature</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int RULED_FEATURE_OPERATION_COUNT = RULED_ELEMENT_OPERATION_COUNT + 0;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.workbench.rules.impl.RuleImpl <em>Rule</em>}' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.workbench.rules.impl.RuleImpl
	 * @see com.humanfactor.emf.vernacular.workbench.rules.impl.RulesPackageImpl#getRule()
	 * @generated
	 */
	int RULE = 4;

	/**
	 * The feature id for the '<em><b>Severity</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int RULE__SEVERITY = 0;

	/**
	 * The feature id for the '<em><b>Message</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int RULE__MESSAGE = 1;

	/**
	 * The feature id for the '<em><b>Description</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int RULE__DESCRIPTION = 2;

	/**
	 * The number of structural features of the '<em>Rule</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int RULE_FEATURE_COUNT = 3;

	/**
	 * The number of operations of the '<em>Rule</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int RULE_OPERATION_COUNT = 0;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.workbench.rules.impl.NotBlankRuleImpl <em>Not Blank Rule</em>}' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.workbench.rules.impl.NotBlankRuleImpl
	 * @see com.humanfactor.emf.vernacular.workbench.rules.impl.RulesPackageImpl#getNotBlankRule()
	 * @generated
	 */
	int NOT_BLANK_RULE = 5;

	/**
	 * The feature id for the '<em><b>Severity</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int NOT_BLANK_RULE__SEVERITY = RULE__SEVERITY;

	/**
	 * The feature id for the '<em><b>Message</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int NOT_BLANK_RULE__MESSAGE = RULE__MESSAGE;

	/**
	 * The feature id for the '<em><b>Description</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int NOT_BLANK_RULE__DESCRIPTION = RULE__DESCRIPTION;

	/**
	 * The number of structural features of the '<em>Not Blank Rule</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int NOT_BLANK_RULE_FEATURE_COUNT = RULE_FEATURE_COUNT + 0;

	/**
	 * The number of operations of the '<em>Not Blank Rule</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int NOT_BLANK_RULE_OPERATION_COUNT = RULE_OPERATION_COUNT + 0;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.workbench.rules.impl.PatternRuleImpl <em>Pattern Rule</em>}' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.workbench.rules.impl.PatternRuleImpl
	 * @see com.humanfactor.emf.vernacular.workbench.rules.impl.RulesPackageImpl#getPatternRule()
	 * @generated
	 */
	int PATTERN_RULE = 6;

	/**
	 * The feature id for the '<em><b>Severity</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int PATTERN_RULE__SEVERITY = RULE__SEVERITY;

	/**
	 * The feature id for the '<em><b>Message</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int PATTERN_RULE__MESSAGE = RULE__MESSAGE;

	/**
	 * The feature id for the '<em><b>Description</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int PATTERN_RULE__DESCRIPTION = RULE__DESCRIPTION;

	/**
	 * The feature id for the '<em><b>Pattern</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int PATTERN_RULE__PATTERN = RULE_FEATURE_COUNT + 0;

	/**
	 * The number of structural features of the '<em>Pattern Rule</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int PATTERN_RULE_FEATURE_COUNT = RULE_FEATURE_COUNT + 1;

	/**
	 * The number of operations of the '<em>Pattern Rule</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int PATTERN_RULE_OPERATION_COUNT = RULE_OPERATION_COUNT + 0;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.workbench.rules.impl.RangeRuleImpl <em>Range Rule</em>}' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.workbench.rules.impl.RangeRuleImpl
	 * @see com.humanfactor.emf.vernacular.workbench.rules.impl.RulesPackageImpl#getRangeRule()
	 * @generated
	 */
	int RANGE_RULE = 7;

	/**
	 * The feature id for the '<em><b>Severity</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int RANGE_RULE__SEVERITY = RULE__SEVERITY;

	/**
	 * The feature id for the '<em><b>Message</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int RANGE_RULE__MESSAGE = RULE__MESSAGE;

	/**
	 * The feature id for the '<em><b>Description</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int RANGE_RULE__DESCRIPTION = RULE__DESCRIPTION;

	/**
	 * The feature id for the '<em><b>Min</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int RANGE_RULE__MIN = RULE_FEATURE_COUNT + 0;

	/**
	 * The feature id for the '<em><b>Max</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int RANGE_RULE__MAX = RULE_FEATURE_COUNT + 1;

	/**
	 * The number of structural features of the '<em>Range Rule</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int RANGE_RULE_FEATURE_COUNT = RULE_FEATURE_COUNT + 2;

	/**
	 * The number of operations of the '<em>Range Rule</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int RANGE_RULE_OPERATION_COUNT = RULE_OPERATION_COUNT + 0;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.workbench.rules.impl.UniqueRuleImpl <em>Unique Rule</em>}' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.workbench.rules.impl.UniqueRuleImpl
	 * @see com.humanfactor.emf.vernacular.workbench.rules.impl.RulesPackageImpl#getUniqueRule()
	 * @generated
	 */
	int UNIQUE_RULE = 8;

	/**
	 * The feature id for the '<em><b>Severity</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int UNIQUE_RULE__SEVERITY = RULE__SEVERITY;

	/**
	 * The feature id for the '<em><b>Message</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int UNIQUE_RULE__MESSAGE = RULE__MESSAGE;

	/**
	 * The feature id for the '<em><b>Description</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int UNIQUE_RULE__DESCRIPTION = RULE__DESCRIPTION;

	/**
	 * The feature id for the '<em><b>Key</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int UNIQUE_RULE__KEY = RULE_FEATURE_COUNT + 0;

	/**
	 * The number of structural features of the '<em>Unique Rule</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int UNIQUE_RULE_FEATURE_COUNT = RULE_FEATURE_COUNT + 1;

	/**
	 * The number of operations of the '<em>Unique Rule</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int UNIQUE_RULE_OPERATION_COUNT = RULE_OPERATION_COUNT + 0;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.workbench.rules.impl.ConditionRuleImpl <em>Condition Rule</em>}' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.workbench.rules.impl.ConditionRuleImpl
	 * @see com.humanfactor.emf.vernacular.workbench.rules.impl.RulesPackageImpl#getConditionRule()
	 * @generated
	 */
	int CONDITION_RULE = 9;

	/**
	 * The feature id for the '<em><b>Severity</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CONDITION_RULE__SEVERITY = RULE__SEVERITY;

	/**
	 * The feature id for the '<em><b>Message</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CONDITION_RULE__MESSAGE = RULE__MESSAGE;

	/**
	 * The feature id for the '<em><b>Description</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CONDITION_RULE__DESCRIPTION = RULE__DESCRIPTION;

	/**
	 * The feature id for the '<em><b>Name</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CONDITION_RULE__NAME = RULE_FEATURE_COUNT + 0;

	/**
	 * The feature id for the '<em><b>Condition</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CONDITION_RULE__CONDITION = RULE_FEATURE_COUNT + 1;

	/**
	 * The feature id for the '<em><b>Feature</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CONDITION_RULE__FEATURE = RULE_FEATURE_COUNT + 2;

	/**
	 * The number of structural features of the '<em>Condition Rule</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CONDITION_RULE_FEATURE_COUNT = RULE_FEATURE_COUNT + 3;

	/**
	 * The number of operations of the '<em>Condition Rule</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CONDITION_RULE_OPERATION_COUNT = RULE_OPERATION_COUNT + 0;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.workbench.rules.impl.KeyPolicyImpl <em>Key Policy</em>}' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.workbench.rules.impl.KeyPolicyImpl
	 * @see com.humanfactor.emf.vernacular.workbench.rules.impl.RulesPackageImpl#getKeyPolicy()
	 * @generated
	 */
	int KEY_POLICY = 10;

	/**
	 * The feature id for the '<em><b>Key</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int KEY_POLICY__KEY = 0;

	/**
	 * The feature id for the '<em><b>EKeys</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int KEY_POLICY__EKEYS = 1;

	/**
	 * The feature id for the '<em><b>Saved References</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int KEY_POLICY__SAVED_REFERENCES = 2;

	/**
	 * The feature id for the '<em><b>On Duplicate</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int KEY_POLICY__ON_DUPLICATE = 3;

	/**
	 * The feature id for the '<em><b>Scope</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int KEY_POLICY__SCOPE = 4;

	/**
	 * The feature id for the '<em><b>Comparison</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int KEY_POLICY__COMPARISON = 5;

	/**
	 * The feature id for the '<em><b>Empty Keys</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int KEY_POLICY__EMPTY_KEYS = 6;

	/**
	 * The feature id for the '<em><b>Others</b></em>' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int KEY_POLICY__OTHERS = 7;

	/**
	 * The feature id for the '<em><b>Description</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int KEY_POLICY__DESCRIPTION = 8;

	/**
	 * The number of structural features of the '<em>Key Policy</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int KEY_POLICY_FEATURE_COUNT = 9;

	/**
	 * The number of operations of the '<em>Key Policy</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int KEY_POLICY_OPERATION_COUNT = 0;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.workbench.rules.impl.OtherDetailImpl <em>Other Detail</em>}' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.workbench.rules.impl.OtherDetailImpl
	 * @see com.humanfactor.emf.vernacular.workbench.rules.impl.RulesPackageImpl#getOtherDetail()
	 * @generated
	 */
	int OTHER_DETAIL = 11;

	/**
	 * The feature id for the '<em><b>Key</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int OTHER_DETAIL__KEY = 0;

	/**
	 * The feature id for the '<em><b>Value</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int OTHER_DETAIL__VALUE = 1;

	/**
	 * The number of structural features of the '<em>Other Detail</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int OTHER_DETAIL_FEATURE_COUNT = 2;

	/**
	 * The number of operations of the '<em>Other Detail</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int OTHER_DETAIL_OPERATION_COUNT = 0;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.workbench.rules.Severity <em>Severity</em>}' enum.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.workbench.rules.Severity
	 * @see com.humanfactor.emf.vernacular.workbench.rules.impl.RulesPackageImpl#getSeverity()
	 * @generated
	 */
	int SEVERITY = 12;


	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.workbench.rules.OnDuplicate <em>On Duplicate</em>}' enum.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.workbench.rules.OnDuplicate
	 * @see com.humanfactor.emf.vernacular.workbench.rules.impl.RulesPackageImpl#getOnDuplicate()
	 * @generated
	 */
	int ON_DUPLICATE = 13;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.workbench.rules.KeyScope <em>Key Scope</em>}' enum.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.workbench.rules.KeyScope
	 * @see com.humanfactor.emf.vernacular.workbench.rules.impl.RulesPackageImpl#getKeyScope()
	 * @generated
	 */
	int KEY_SCOPE = 14;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.workbench.rules.KeyComparison <em>Key Comparison</em>}' enum.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.workbench.rules.KeyComparison
	 * @see com.humanfactor.emf.vernacular.workbench.rules.impl.RulesPackageImpl#getKeyComparison()
	 * @generated
	 */
	int KEY_COMPARISON = 15;

	/**
	 * The meta object id for the '{@link com.humanfactor.emf.vernacular.workbench.rules.EmptyKeys <em>Empty Keys</em>}' enum.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see com.humanfactor.emf.vernacular.workbench.rules.EmptyKeys
	 * @see com.humanfactor.emf.vernacular.workbench.rules.impl.RulesPackageImpl#getEmptyKeys()
	 * @generated
	 */
	int EMPTY_KEYS = 16;


	/**
	 * Returns the meta object for class '{@link com.humanfactor.emf.vernacular.workbench.rules.RuledElement <em>Ruled Element</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for class '<em>Ruled Element</em>'.
	 * @see com.humanfactor.emf.vernacular.workbench.rules.RuledElement
	 * @generated
	 */
	EClass getRuledElement();

	/**
	 * Returns the meta object for the reference '{@link com.humanfactor.emf.vernacular.workbench.rules.RuledElement#getElement <em>Element</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the reference '<em>Element</em>'.
	 * @see com.humanfactor.emf.vernacular.workbench.rules.RuledElement#getElement()
	 * @see #getRuledElement()
	 * @generated
	 */
	EReference getRuledElement_Element();

	/**
	 * Returns the meta object for the containment reference list '{@link com.humanfactor.emf.vernacular.workbench.rules.RuledElement#getRules <em>Rules</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the containment reference list '<em>Rules</em>'.
	 * @see com.humanfactor.emf.vernacular.workbench.rules.RuledElement#getRules()
	 * @see #getRuledElement()
	 * @generated
	 */
	EReference getRuledElement_Rules();

	/**
	 * Returns the meta object for the containment reference list '{@link com.humanfactor.emf.vernacular.workbench.rules.RuledElement#getOthers <em>Others</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the containment reference list '<em>Others</em>'.
	 * @see com.humanfactor.emf.vernacular.workbench.rules.RuledElement#getOthers()
	 * @see #getRuledElement()
	 * @generated
	 */
	EReference getRuledElement_Others();

	/**
	 * Returns the meta object for class '{@link com.humanfactor.emf.vernacular.workbench.rules.RuledPackage <em>Ruled Package</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for class '<em>Ruled Package</em>'.
	 * @see com.humanfactor.emf.vernacular.workbench.rules.RuledPackage
	 * @generated
	 */
	EClass getRuledPackage();

	/**
	 * Returns the meta object for the reference '{@link com.humanfactor.emf.vernacular.workbench.rules.RuledPackage#getDescribed <em>Described</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the reference '<em>Described</em>'.
	 * @see com.humanfactor.emf.vernacular.workbench.rules.RuledPackage#getDescribed()
	 * @see #getRuledPackage()
	 * @generated
	 */
	EReference getRuledPackage_Described();

	/**
	 * Returns the meta object for the containment reference list '{@link com.humanfactor.emf.vernacular.workbench.rules.RuledPackage#getTypes <em>Types</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the containment reference list '<em>Types</em>'.
	 * @see com.humanfactor.emf.vernacular.workbench.rules.RuledPackage#getTypes()
	 * @see #getRuledPackage()
	 * @generated
	 */
	EReference getRuledPackage_Types();

	/**
	 * Returns the meta object for the containment reference list '{@link com.humanfactor.emf.vernacular.workbench.rules.RuledPackage#getPackages <em>Packages</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the containment reference list '<em>Packages</em>'.
	 * @see com.humanfactor.emf.vernacular.workbench.rules.RuledPackage#getPackages()
	 * @see #getRuledPackage()
	 * @generated
	 */
	EReference getRuledPackage_Packages();

	/**
	 * Returns the meta object for class '{@link com.humanfactor.emf.vernacular.workbench.rules.RuledClass <em>Ruled Class</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for class '<em>Ruled Class</em>'.
	 * @see com.humanfactor.emf.vernacular.workbench.rules.RuledClass
	 * @generated
	 */
	EClass getRuledClass();

	/**
	 * Returns the meta object for the containment reference list '{@link com.humanfactor.emf.vernacular.workbench.rules.RuledClass#getFeatures <em>Features</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the containment reference list '<em>Features</em>'.
	 * @see com.humanfactor.emf.vernacular.workbench.rules.RuledClass#getFeatures()
	 * @see #getRuledClass()
	 * @generated
	 */
	EReference getRuledClass_Features();

	/**
	 * Returns the meta object for the reference list '{@link com.humanfactor.emf.vernacular.workbench.rules.RuledClass#getSuperTypes <em>Super Types</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the reference list '<em>Super Types</em>'.
	 * @see com.humanfactor.emf.vernacular.workbench.rules.RuledClass#getSuperTypes()
	 * @see #getRuledClass()
	 * @generated
	 */
	EReference getRuledClass_SuperTypes();

	/**
	 * Returns the meta object for the attribute list '{@link com.humanfactor.emf.vernacular.workbench.rules.RuledClass#getInherited <em>Inherited</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute list '<em>Inherited</em>'.
	 * @see com.humanfactor.emf.vernacular.workbench.rules.RuledClass#getInherited()
	 * @see #getRuledClass()
	 * @generated
	 */
	EAttribute getRuledClass_Inherited();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.workbench.rules.RuledClass#getSummary <em>Summary</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Summary</em>'.
	 * @see com.humanfactor.emf.vernacular.workbench.rules.RuledClass#getSummary()
	 * @see #getRuledClass()
	 * @generated
	 */
	EAttribute getRuledClass_Summary();

	/**
	 * Returns the meta object for class '{@link com.humanfactor.emf.vernacular.workbench.rules.RuledFeature <em>Ruled Feature</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for class '<em>Ruled Feature</em>'.
	 * @see com.humanfactor.emf.vernacular.workbench.rules.RuledFeature
	 * @generated
	 */
	EClass getRuledFeature();

	/**
	 * Returns the meta object for the containment reference '{@link com.humanfactor.emf.vernacular.workbench.rules.RuledFeature#getKeyPolicy <em>Key Policy</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the containment reference '<em>Key Policy</em>'.
	 * @see com.humanfactor.emf.vernacular.workbench.rules.RuledFeature#getKeyPolicy()
	 * @see #getRuledFeature()
	 * @generated
	 */
	EReference getRuledFeature_KeyPolicy();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.workbench.rules.RuledFeature#getSummary <em>Summary</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Summary</em>'.
	 * @see com.humanfactor.emf.vernacular.workbench.rules.RuledFeature#getSummary()
	 * @see #getRuledFeature()
	 * @generated
	 */
	EAttribute getRuledFeature_Summary();

	/**
	 * Returns the meta object for class '{@link com.humanfactor.emf.vernacular.workbench.rules.Rule <em>Rule</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for class '<em>Rule</em>'.
	 * @see com.humanfactor.emf.vernacular.workbench.rules.Rule
	 * @generated
	 */
	EClass getRule();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.workbench.rules.Rule#getSeverity <em>Severity</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Severity</em>'.
	 * @see com.humanfactor.emf.vernacular.workbench.rules.Rule#getSeverity()
	 * @see #getRule()
	 * @generated
	 */
	EAttribute getRule_Severity();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.workbench.rules.Rule#getMessage <em>Message</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Message</em>'.
	 * @see com.humanfactor.emf.vernacular.workbench.rules.Rule#getMessage()
	 * @see #getRule()
	 * @generated
	 */
	EAttribute getRule_Message();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.workbench.rules.Rule#getDescription <em>Description</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Description</em>'.
	 * @see com.humanfactor.emf.vernacular.workbench.rules.Rule#getDescription()
	 * @see #getRule()
	 * @generated
	 */
	EAttribute getRule_Description();

	/**
	 * Returns the meta object for class '{@link com.humanfactor.emf.vernacular.workbench.rules.NotBlankRule <em>Not Blank Rule</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for class '<em>Not Blank Rule</em>'.
	 * @see com.humanfactor.emf.vernacular.workbench.rules.NotBlankRule
	 * @generated
	 */
	EClass getNotBlankRule();

	/**
	 * Returns the meta object for class '{@link com.humanfactor.emf.vernacular.workbench.rules.PatternRule <em>Pattern Rule</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for class '<em>Pattern Rule</em>'.
	 * @see com.humanfactor.emf.vernacular.workbench.rules.PatternRule
	 * @generated
	 */
	EClass getPatternRule();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.workbench.rules.PatternRule#getPattern <em>Pattern</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Pattern</em>'.
	 * @see com.humanfactor.emf.vernacular.workbench.rules.PatternRule#getPattern()
	 * @see #getPatternRule()
	 * @generated
	 */
	EAttribute getPatternRule_Pattern();

	/**
	 * Returns the meta object for class '{@link com.humanfactor.emf.vernacular.workbench.rules.RangeRule <em>Range Rule</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for class '<em>Range Rule</em>'.
	 * @see com.humanfactor.emf.vernacular.workbench.rules.RangeRule
	 * @generated
	 */
	EClass getRangeRule();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.workbench.rules.RangeRule#getMin <em>Min</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Min</em>'.
	 * @see com.humanfactor.emf.vernacular.workbench.rules.RangeRule#getMin()
	 * @see #getRangeRule()
	 * @generated
	 */
	EAttribute getRangeRule_Min();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.workbench.rules.RangeRule#getMax <em>Max</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Max</em>'.
	 * @see com.humanfactor.emf.vernacular.workbench.rules.RangeRule#getMax()
	 * @see #getRangeRule()
	 * @generated
	 */
	EAttribute getRangeRule_Max();

	/**
	 * Returns the meta object for class '{@link com.humanfactor.emf.vernacular.workbench.rules.UniqueRule <em>Unique Rule</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for class '<em>Unique Rule</em>'.
	 * @see com.humanfactor.emf.vernacular.workbench.rules.UniqueRule
	 * @generated
	 */
	EClass getUniqueRule();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.workbench.rules.UniqueRule#getKey <em>Key</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Key</em>'.
	 * @see com.humanfactor.emf.vernacular.workbench.rules.UniqueRule#getKey()
	 * @see #getUniqueRule()
	 * @generated
	 */
	EAttribute getUniqueRule_Key();

	/**
	 * Returns the meta object for class '{@link com.humanfactor.emf.vernacular.workbench.rules.ConditionRule <em>Condition Rule</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for class '<em>Condition Rule</em>'.
	 * @see com.humanfactor.emf.vernacular.workbench.rules.ConditionRule
	 * @generated
	 */
	EClass getConditionRule();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.workbench.rules.ConditionRule#getName <em>Name</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Name</em>'.
	 * @see com.humanfactor.emf.vernacular.workbench.rules.ConditionRule#getName()
	 * @see #getConditionRule()
	 * @generated
	 */
	EAttribute getConditionRule_Name();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.workbench.rules.ConditionRule#getCondition <em>Condition</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Condition</em>'.
	 * @see com.humanfactor.emf.vernacular.workbench.rules.ConditionRule#getCondition()
	 * @see #getConditionRule()
	 * @generated
	 */
	EAttribute getConditionRule_Condition();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.workbench.rules.ConditionRule#getFeature <em>Feature</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Feature</em>'.
	 * @see com.humanfactor.emf.vernacular.workbench.rules.ConditionRule#getFeature()
	 * @see #getConditionRule()
	 * @generated
	 */
	EAttribute getConditionRule_Feature();

	/**
	 * Returns the meta object for class '{@link com.humanfactor.emf.vernacular.workbench.rules.KeyPolicy <em>Key Policy</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for class '<em>Key Policy</em>'.
	 * @see com.humanfactor.emf.vernacular.workbench.rules.KeyPolicy
	 * @generated
	 */
	EClass getKeyPolicy();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.workbench.rules.KeyPolicy#getKey <em>Key</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Key</em>'.
	 * @see com.humanfactor.emf.vernacular.workbench.rules.KeyPolicy#getKey()
	 * @see #getKeyPolicy()
	 * @generated
	 */
	EAttribute getKeyPolicy_Key();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.workbench.rules.KeyPolicy#getEKeys <em>EKeys</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>EKeys</em>'.
	 * @see com.humanfactor.emf.vernacular.workbench.rules.KeyPolicy#getEKeys()
	 * @see #getKeyPolicy()
	 * @generated
	 */
	EAttribute getKeyPolicy_EKeys();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.workbench.rules.KeyPolicy#getSavedReferences <em>Saved References</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Saved References</em>'.
	 * @see com.humanfactor.emf.vernacular.workbench.rules.KeyPolicy#getSavedReferences()
	 * @see #getKeyPolicy()
	 * @generated
	 */
	EAttribute getKeyPolicy_SavedReferences();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.workbench.rules.KeyPolicy#getOnDuplicate <em>On Duplicate</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>On Duplicate</em>'.
	 * @see com.humanfactor.emf.vernacular.workbench.rules.KeyPolicy#getOnDuplicate()
	 * @see #getKeyPolicy()
	 * @generated
	 */
	EAttribute getKeyPolicy_OnDuplicate();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.workbench.rules.KeyPolicy#getScope <em>Scope</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Scope</em>'.
	 * @see com.humanfactor.emf.vernacular.workbench.rules.KeyPolicy#getScope()
	 * @see #getKeyPolicy()
	 * @generated
	 */
	EAttribute getKeyPolicy_Scope();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.workbench.rules.KeyPolicy#getComparison <em>Comparison</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Comparison</em>'.
	 * @see com.humanfactor.emf.vernacular.workbench.rules.KeyPolicy#getComparison()
	 * @see #getKeyPolicy()
	 * @generated
	 */
	EAttribute getKeyPolicy_Comparison();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.workbench.rules.KeyPolicy#getEmptyKeys <em>Empty Keys</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Empty Keys</em>'.
	 * @see com.humanfactor.emf.vernacular.workbench.rules.KeyPolicy#getEmptyKeys()
	 * @see #getKeyPolicy()
	 * @generated
	 */
	EAttribute getKeyPolicy_EmptyKeys();

	/**
	 * Returns the meta object for the containment reference list '{@link com.humanfactor.emf.vernacular.workbench.rules.KeyPolicy#getOthers <em>Others</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the containment reference list '<em>Others</em>'.
	 * @see com.humanfactor.emf.vernacular.workbench.rules.KeyPolicy#getOthers()
	 * @see #getKeyPolicy()
	 * @generated
	 */
	EReference getKeyPolicy_Others();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.workbench.rules.KeyPolicy#getDescription <em>Description</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Description</em>'.
	 * @see com.humanfactor.emf.vernacular.workbench.rules.KeyPolicy#getDescription()
	 * @see #getKeyPolicy()
	 * @generated
	 */
	EAttribute getKeyPolicy_Description();

	/**
	 * Returns the meta object for class '{@link com.humanfactor.emf.vernacular.workbench.rules.OtherDetail <em>Other Detail</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for class '<em>Other Detail</em>'.
	 * @see com.humanfactor.emf.vernacular.workbench.rules.OtherDetail
	 * @generated
	 */
	EClass getOtherDetail();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.workbench.rules.OtherDetail#getKey <em>Key</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Key</em>'.
	 * @see com.humanfactor.emf.vernacular.workbench.rules.OtherDetail#getKey()
	 * @see #getOtherDetail()
	 * @generated
	 */
	EAttribute getOtherDetail_Key();

	/**
	 * Returns the meta object for the attribute '{@link com.humanfactor.emf.vernacular.workbench.rules.OtherDetail#getValue <em>Value</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>Value</em>'.
	 * @see com.humanfactor.emf.vernacular.workbench.rules.OtherDetail#getValue()
	 * @see #getOtherDetail()
	 * @generated
	 */
	EAttribute getOtherDetail_Value();

	/**
	 * Returns the meta object for enum '{@link com.humanfactor.emf.vernacular.workbench.rules.Severity <em>Severity</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for enum '<em>Severity</em>'.
	 * @see com.humanfactor.emf.vernacular.workbench.rules.Severity
	 * @generated
	 */
	EEnum getSeverity();

	/**
	 * Returns the meta object for enum '{@link com.humanfactor.emf.vernacular.workbench.rules.OnDuplicate <em>On Duplicate</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for enum '<em>On Duplicate</em>'.
	 * @see com.humanfactor.emf.vernacular.workbench.rules.OnDuplicate
	 * @generated
	 */
	EEnum getOnDuplicate();

	/**
	 * Returns the meta object for enum '{@link com.humanfactor.emf.vernacular.workbench.rules.KeyScope <em>Key Scope</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for enum '<em>Key Scope</em>'.
	 * @see com.humanfactor.emf.vernacular.workbench.rules.KeyScope
	 * @generated
	 */
	EEnum getKeyScope();

	/**
	 * Returns the meta object for enum '{@link com.humanfactor.emf.vernacular.workbench.rules.KeyComparison <em>Key Comparison</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for enum '<em>Key Comparison</em>'.
	 * @see com.humanfactor.emf.vernacular.workbench.rules.KeyComparison
	 * @generated
	 */
	EEnum getKeyComparison();

	/**
	 * Returns the meta object for enum '{@link com.humanfactor.emf.vernacular.workbench.rules.EmptyKeys <em>Empty Keys</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for enum '<em>Empty Keys</em>'.
	 * @see com.humanfactor.emf.vernacular.workbench.rules.EmptyKeys
	 * @generated
	 */
	EEnum getEmptyKeys();

	/**
	 * Returns the factory that creates the instances of the model.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the factory that creates the instances of the model.
	 * @generated
	 */
	RulesFactory getRulesFactory();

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
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.workbench.rules.impl.RuledElementImpl <em>Ruled Element</em>}' class.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.workbench.rules.impl.RuledElementImpl
		 * @see com.humanfactor.emf.vernacular.workbench.rules.impl.RulesPackageImpl#getRuledElement()
		 * @generated
		 */
		EClass RULED_ELEMENT = eINSTANCE.getRuledElement();

		/**
		 * The meta object literal for the '<em><b>Element</b></em>' reference feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference RULED_ELEMENT__ELEMENT = eINSTANCE.getRuledElement_Element();

		/**
		 * The meta object literal for the '<em><b>Rules</b></em>' containment reference list feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference RULED_ELEMENT__RULES = eINSTANCE.getRuledElement_Rules();

		/**
		 * The meta object literal for the '<em><b>Others</b></em>' containment reference list feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference RULED_ELEMENT__OTHERS = eINSTANCE.getRuledElement_Others();

		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.workbench.rules.impl.RuledPackageImpl <em>Ruled Package</em>}' class.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.workbench.rules.impl.RuledPackageImpl
		 * @see com.humanfactor.emf.vernacular.workbench.rules.impl.RulesPackageImpl#getRuledPackage()
		 * @generated
		 */
		EClass RULED_PACKAGE = eINSTANCE.getRuledPackage();

		/**
		 * The meta object literal for the '<em><b>Described</b></em>' reference feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference RULED_PACKAGE__DESCRIBED = eINSTANCE.getRuledPackage_Described();

		/**
		 * The meta object literal for the '<em><b>Types</b></em>' containment reference list feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference RULED_PACKAGE__TYPES = eINSTANCE.getRuledPackage_Types();

		/**
		 * The meta object literal for the '<em><b>Packages</b></em>' containment reference list feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference RULED_PACKAGE__PACKAGES = eINSTANCE.getRuledPackage_Packages();

		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.workbench.rules.impl.RuledClassImpl <em>Ruled Class</em>}' class.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.workbench.rules.impl.RuledClassImpl
		 * @see com.humanfactor.emf.vernacular.workbench.rules.impl.RulesPackageImpl#getRuledClass()
		 * @generated
		 */
		EClass RULED_CLASS = eINSTANCE.getRuledClass();

		/**
		 * The meta object literal for the '<em><b>Features</b></em>' containment reference list feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference RULED_CLASS__FEATURES = eINSTANCE.getRuledClass_Features();

		/**
		 * The meta object literal for the '<em><b>Super Types</b></em>' reference list feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference RULED_CLASS__SUPER_TYPES = eINSTANCE.getRuledClass_SuperTypes();

		/**
		 * The meta object literal for the '<em><b>Inherited</b></em>' attribute list feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute RULED_CLASS__INHERITED = eINSTANCE.getRuledClass_Inherited();

		/**
		 * The meta object literal for the '<em><b>Summary</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute RULED_CLASS__SUMMARY = eINSTANCE.getRuledClass_Summary();

		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.workbench.rules.impl.RuledFeatureImpl <em>Ruled Feature</em>}' class.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.workbench.rules.impl.RuledFeatureImpl
		 * @see com.humanfactor.emf.vernacular.workbench.rules.impl.RulesPackageImpl#getRuledFeature()
		 * @generated
		 */
		EClass RULED_FEATURE = eINSTANCE.getRuledFeature();

		/**
		 * The meta object literal for the '<em><b>Key Policy</b></em>' containment reference feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference RULED_FEATURE__KEY_POLICY = eINSTANCE.getRuledFeature_KeyPolicy();

		/**
		 * The meta object literal for the '<em><b>Summary</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute RULED_FEATURE__SUMMARY = eINSTANCE.getRuledFeature_Summary();

		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.workbench.rules.impl.RuleImpl <em>Rule</em>}' class.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.workbench.rules.impl.RuleImpl
		 * @see com.humanfactor.emf.vernacular.workbench.rules.impl.RulesPackageImpl#getRule()
		 * @generated
		 */
		EClass RULE = eINSTANCE.getRule();

		/**
		 * The meta object literal for the '<em><b>Severity</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute RULE__SEVERITY = eINSTANCE.getRule_Severity();

		/**
		 * The meta object literal for the '<em><b>Message</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute RULE__MESSAGE = eINSTANCE.getRule_Message();

		/**
		 * The meta object literal for the '<em><b>Description</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute RULE__DESCRIPTION = eINSTANCE.getRule_Description();

		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.workbench.rules.impl.NotBlankRuleImpl <em>Not Blank Rule</em>}' class.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.workbench.rules.impl.NotBlankRuleImpl
		 * @see com.humanfactor.emf.vernacular.workbench.rules.impl.RulesPackageImpl#getNotBlankRule()
		 * @generated
		 */
		EClass NOT_BLANK_RULE = eINSTANCE.getNotBlankRule();

		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.workbench.rules.impl.PatternRuleImpl <em>Pattern Rule</em>}' class.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.workbench.rules.impl.PatternRuleImpl
		 * @see com.humanfactor.emf.vernacular.workbench.rules.impl.RulesPackageImpl#getPatternRule()
		 * @generated
		 */
		EClass PATTERN_RULE = eINSTANCE.getPatternRule();

		/**
		 * The meta object literal for the '<em><b>Pattern</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute PATTERN_RULE__PATTERN = eINSTANCE.getPatternRule_Pattern();

		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.workbench.rules.impl.RangeRuleImpl <em>Range Rule</em>}' class.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.workbench.rules.impl.RangeRuleImpl
		 * @see com.humanfactor.emf.vernacular.workbench.rules.impl.RulesPackageImpl#getRangeRule()
		 * @generated
		 */
		EClass RANGE_RULE = eINSTANCE.getRangeRule();

		/**
		 * The meta object literal for the '<em><b>Min</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute RANGE_RULE__MIN = eINSTANCE.getRangeRule_Min();

		/**
		 * The meta object literal for the '<em><b>Max</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute RANGE_RULE__MAX = eINSTANCE.getRangeRule_Max();

		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.workbench.rules.impl.UniqueRuleImpl <em>Unique Rule</em>}' class.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.workbench.rules.impl.UniqueRuleImpl
		 * @see com.humanfactor.emf.vernacular.workbench.rules.impl.RulesPackageImpl#getUniqueRule()
		 * @generated
		 */
		EClass UNIQUE_RULE = eINSTANCE.getUniqueRule();

		/**
		 * The meta object literal for the '<em><b>Key</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute UNIQUE_RULE__KEY = eINSTANCE.getUniqueRule_Key();

		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.workbench.rules.impl.ConditionRuleImpl <em>Condition Rule</em>}' class.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.workbench.rules.impl.ConditionRuleImpl
		 * @see com.humanfactor.emf.vernacular.workbench.rules.impl.RulesPackageImpl#getConditionRule()
		 * @generated
		 */
		EClass CONDITION_RULE = eINSTANCE.getConditionRule();

		/**
		 * The meta object literal for the '<em><b>Name</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute CONDITION_RULE__NAME = eINSTANCE.getConditionRule_Name();

		/**
		 * The meta object literal for the '<em><b>Condition</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute CONDITION_RULE__CONDITION = eINSTANCE.getConditionRule_Condition();

		/**
		 * The meta object literal for the '<em><b>Feature</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute CONDITION_RULE__FEATURE = eINSTANCE.getConditionRule_Feature();

		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.workbench.rules.impl.KeyPolicyImpl <em>Key Policy</em>}' class.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.workbench.rules.impl.KeyPolicyImpl
		 * @see com.humanfactor.emf.vernacular.workbench.rules.impl.RulesPackageImpl#getKeyPolicy()
		 * @generated
		 */
		EClass KEY_POLICY = eINSTANCE.getKeyPolicy();

		/**
		 * The meta object literal for the '<em><b>Key</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute KEY_POLICY__KEY = eINSTANCE.getKeyPolicy_Key();

		/**
		 * The meta object literal for the '<em><b>EKeys</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute KEY_POLICY__EKEYS = eINSTANCE.getKeyPolicy_EKeys();

		/**
		 * The meta object literal for the '<em><b>Saved References</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute KEY_POLICY__SAVED_REFERENCES = eINSTANCE.getKeyPolicy_SavedReferences();

		/**
		 * The meta object literal for the '<em><b>On Duplicate</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute KEY_POLICY__ON_DUPLICATE = eINSTANCE.getKeyPolicy_OnDuplicate();

		/**
		 * The meta object literal for the '<em><b>Scope</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute KEY_POLICY__SCOPE = eINSTANCE.getKeyPolicy_Scope();

		/**
		 * The meta object literal for the '<em><b>Comparison</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute KEY_POLICY__COMPARISON = eINSTANCE.getKeyPolicy_Comparison();

		/**
		 * The meta object literal for the '<em><b>Empty Keys</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute KEY_POLICY__EMPTY_KEYS = eINSTANCE.getKeyPolicy_EmptyKeys();

		/**
		 * The meta object literal for the '<em><b>Others</b></em>' containment reference list feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference KEY_POLICY__OTHERS = eINSTANCE.getKeyPolicy_Others();

		/**
		 * The meta object literal for the '<em><b>Description</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute KEY_POLICY__DESCRIPTION = eINSTANCE.getKeyPolicy_Description();

		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.workbench.rules.impl.OtherDetailImpl <em>Other Detail</em>}' class.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.workbench.rules.impl.OtherDetailImpl
		 * @see com.humanfactor.emf.vernacular.workbench.rules.impl.RulesPackageImpl#getOtherDetail()
		 * @generated
		 */
		EClass OTHER_DETAIL = eINSTANCE.getOtherDetail();

		/**
		 * The meta object literal for the '<em><b>Key</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute OTHER_DETAIL__KEY = eINSTANCE.getOtherDetail_Key();

		/**
		 * The meta object literal for the '<em><b>Value</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute OTHER_DETAIL__VALUE = eINSTANCE.getOtherDetail_Value();

		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.workbench.rules.Severity <em>Severity</em>}' enum.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.workbench.rules.Severity
		 * @see com.humanfactor.emf.vernacular.workbench.rules.impl.RulesPackageImpl#getSeverity()
		 * @generated
		 */
		EEnum SEVERITY = eINSTANCE.getSeverity();

		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.workbench.rules.OnDuplicate <em>On Duplicate</em>}' enum.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.workbench.rules.OnDuplicate
		 * @see com.humanfactor.emf.vernacular.workbench.rules.impl.RulesPackageImpl#getOnDuplicate()
		 * @generated
		 */
		EEnum ON_DUPLICATE = eINSTANCE.getOnDuplicate();

		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.workbench.rules.KeyScope <em>Key Scope</em>}' enum.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.workbench.rules.KeyScope
		 * @see com.humanfactor.emf.vernacular.workbench.rules.impl.RulesPackageImpl#getKeyScope()
		 * @generated
		 */
		EEnum KEY_SCOPE = eINSTANCE.getKeyScope();

		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.workbench.rules.KeyComparison <em>Key Comparison</em>}' enum.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.workbench.rules.KeyComparison
		 * @see com.humanfactor.emf.vernacular.workbench.rules.impl.RulesPackageImpl#getKeyComparison()
		 * @generated
		 */
		EEnum KEY_COMPARISON = eINSTANCE.getKeyComparison();

		/**
		 * The meta object literal for the '{@link com.humanfactor.emf.vernacular.workbench.rules.EmptyKeys <em>Empty Keys</em>}' enum.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see com.humanfactor.emf.vernacular.workbench.rules.EmptyKeys
		 * @see com.humanfactor.emf.vernacular.workbench.rules.impl.RulesPackageImpl#getEmptyKeys()
		 * @generated
		 */
		EEnum EMPTY_KEYS = eINSTANCE.getEmptyKeys();

	}

} //RulesPackage

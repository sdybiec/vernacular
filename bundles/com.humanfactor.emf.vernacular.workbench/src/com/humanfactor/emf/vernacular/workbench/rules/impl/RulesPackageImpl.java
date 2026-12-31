/**
 * Copyright (c) 2026 Vernacular contributors.
 * 
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0.
 * 
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.workbench.rules.impl;

import com.humanfactor.emf.vernacular.model.VernacularPackage;

import com.humanfactor.emf.vernacular.workbench.design.DesignPackage;

import com.humanfactor.emf.vernacular.workbench.design.impl.DesignPackageImpl;

import com.humanfactor.emf.vernacular.workbench.rules.ConditionRule;
import com.humanfactor.emf.vernacular.workbench.rules.EmptyKeys;
import com.humanfactor.emf.vernacular.workbench.rules.KeyComparison;
import com.humanfactor.emf.vernacular.workbench.rules.KeyPolicy;
import com.humanfactor.emf.vernacular.workbench.rules.KeyScope;
import com.humanfactor.emf.vernacular.workbench.rules.NotBlankRule;
import com.humanfactor.emf.vernacular.workbench.rules.OnDuplicate;
import com.humanfactor.emf.vernacular.workbench.rules.OtherDetail;
import com.humanfactor.emf.vernacular.workbench.rules.PatternRule;
import com.humanfactor.emf.vernacular.workbench.rules.RangeRule;
import com.humanfactor.emf.vernacular.workbench.rules.Rule;
import com.humanfactor.emf.vernacular.workbench.rules.RuledClass;
import com.humanfactor.emf.vernacular.workbench.rules.RuledElement;
import com.humanfactor.emf.vernacular.workbench.rules.RuledFeature;
import com.humanfactor.emf.vernacular.workbench.rules.RuledPackage;
import com.humanfactor.emf.vernacular.workbench.rules.RulesFactory;
import com.humanfactor.emf.vernacular.workbench.rules.RulesPackage;
import com.humanfactor.emf.vernacular.workbench.rules.Severity;
import com.humanfactor.emf.vernacular.workbench.rules.UniqueRule;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;

import org.eclipse.emf.ecore.impl.EPackageImpl;

/**
 * <!-- begin-user-doc -->
 * An implementation of the model <b>Package</b>.
 * <!-- end-user-doc -->
 * @generated
 */
public class RulesPackageImpl extends EPackageImpl implements RulesPackage {
	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass ruledElementEClass = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass ruledPackageEClass = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass ruledClassEClass = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass ruledFeatureEClass = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass ruleEClass = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass notBlankRuleEClass = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass patternRuleEClass = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass rangeRuleEClass = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass uniqueRuleEClass = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass conditionRuleEClass = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass keyPolicyEClass = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass otherDetailEClass = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EEnum severityEEnum = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EEnum onDuplicateEEnum = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EEnum keyScopeEEnum = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EEnum keyComparisonEEnum = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EEnum emptyKeysEEnum = null;

	/**
	 * Creates an instance of the model <b>Package</b>, registered with
	 * {@link org.eclipse.emf.ecore.EPackage.Registry EPackage.Registry} by the package
	 * package URI value.
	 * <p>Note: the correct way to create the package is via the static
	 * factory method {@link #init init()}, which also performs
	 * initialization of the package, or returns the registered package,
	 * if one already exists.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see org.eclipse.emf.ecore.EPackage.Registry
	 * @see com.humanfactor.emf.vernacular.workbench.rules.RulesPackage#eNS_URI
	 * @see #init()
	 * @generated
	 */
	private RulesPackageImpl() {
		super(eNS_URI, RulesFactory.eINSTANCE);
	}
	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private static boolean isInited = false;

	/**
	 * Creates, registers, and initializes the <b>Package</b> for this model, and for any others upon which it depends.
	 *
	 * <p>This method is used to initialize {@link RulesPackage#eINSTANCE} when that field is accessed.
	 * Clients should not invoke it directly. Instead, they should simply access that field to obtain the package.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #eNS_URI
	 * @see #createPackageContents()
	 * @see #initializePackageContents()
	 * @generated
	 */
	public static RulesPackage init() {
		if (isInited) return (RulesPackage)EPackage.Registry.INSTANCE.getEPackage(RulesPackage.eNS_URI);

		// Obtain or create and register package
		Object registeredRulesPackage = EPackage.Registry.INSTANCE.get(eNS_URI);
		RulesPackageImpl theRulesPackage = registeredRulesPackage instanceof RulesPackageImpl ? (RulesPackageImpl)registeredRulesPackage : new RulesPackageImpl();

		isInited = true;

		// Initialize simple dependencies
		VernacularPackage.eINSTANCE.eClass();

		// Obtain or create and register interdependencies
		Object registeredPackage = EPackage.Registry.INSTANCE.getEPackage(DesignPackage.eNS_URI);
		DesignPackageImpl theDesignPackage = (DesignPackageImpl)(registeredPackage instanceof DesignPackageImpl ? registeredPackage : DesignPackage.eINSTANCE);

		// Create package meta-data objects
		theRulesPackage.createPackageContents();
		theDesignPackage.createPackageContents();

		// Initialize created meta-data
		theRulesPackage.initializePackageContents();
		theDesignPackage.initializePackageContents();

		// Mark meta-data to indicate it can't be changed
		theRulesPackage.freeze();

		// Update the registry and return the package
		EPackage.Registry.INSTANCE.put(RulesPackage.eNS_URI, theRulesPackage);
		return theRulesPackage;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getRuledElement() {
		return ruledElementEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getRuledElement_Element() {
		return (EReference)ruledElementEClass.getEStructuralFeatures().get(0);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getRuledElement_Rules() {
		return (EReference)ruledElementEClass.getEStructuralFeatures().get(1);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getRuledElement_Others() {
		return (EReference)ruledElementEClass.getEStructuralFeatures().get(2);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getRuledPackage() {
		return ruledPackageEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getRuledPackage_Described() {
		return (EReference)ruledPackageEClass.getEStructuralFeatures().get(0);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getRuledPackage_Types() {
		return (EReference)ruledPackageEClass.getEStructuralFeatures().get(1);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getRuledPackage_Packages() {
		return (EReference)ruledPackageEClass.getEStructuralFeatures().get(2);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getRuledClass() {
		return ruledClassEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getRuledClass_Features() {
		return (EReference)ruledClassEClass.getEStructuralFeatures().get(0);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getRuledClass_SuperTypes() {
		return (EReference)ruledClassEClass.getEStructuralFeatures().get(1);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getRuledClass_Inherited() {
		return (EAttribute)ruledClassEClass.getEStructuralFeatures().get(2);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getRuledClass_Summary() {
		return (EAttribute)ruledClassEClass.getEStructuralFeatures().get(3);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getRuledFeature() {
		return ruledFeatureEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getRuledFeature_KeyPolicy() {
		return (EReference)ruledFeatureEClass.getEStructuralFeatures().get(0);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getRuledFeature_Summary() {
		return (EAttribute)ruledFeatureEClass.getEStructuralFeatures().get(1);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getRule() {
		return ruleEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getRule_Severity() {
		return (EAttribute)ruleEClass.getEStructuralFeatures().get(0);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getRule_Message() {
		return (EAttribute)ruleEClass.getEStructuralFeatures().get(1);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getRule_Description() {
		return (EAttribute)ruleEClass.getEStructuralFeatures().get(2);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getNotBlankRule() {
		return notBlankRuleEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getPatternRule() {
		return patternRuleEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getPatternRule_Pattern() {
		return (EAttribute)patternRuleEClass.getEStructuralFeatures().get(0);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getRangeRule() {
		return rangeRuleEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getRangeRule_Min() {
		return (EAttribute)rangeRuleEClass.getEStructuralFeatures().get(0);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getRangeRule_Max() {
		return (EAttribute)rangeRuleEClass.getEStructuralFeatures().get(1);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getUniqueRule() {
		return uniqueRuleEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getUniqueRule_Key() {
		return (EAttribute)uniqueRuleEClass.getEStructuralFeatures().get(0);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getConditionRule() {
		return conditionRuleEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getConditionRule_Name() {
		return (EAttribute)conditionRuleEClass.getEStructuralFeatures().get(0);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getConditionRule_Condition() {
		return (EAttribute)conditionRuleEClass.getEStructuralFeatures().get(1);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getConditionRule_Feature() {
		return (EAttribute)conditionRuleEClass.getEStructuralFeatures().get(2);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getKeyPolicy() {
		return keyPolicyEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getKeyPolicy_Key() {
		return (EAttribute)keyPolicyEClass.getEStructuralFeatures().get(0);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getKeyPolicy_EKeys() {
		return (EAttribute)keyPolicyEClass.getEStructuralFeatures().get(1);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getKeyPolicy_SavedReferences() {
		return (EAttribute)keyPolicyEClass.getEStructuralFeatures().get(2);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getKeyPolicy_OnDuplicate() {
		return (EAttribute)keyPolicyEClass.getEStructuralFeatures().get(3);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getKeyPolicy_Scope() {
		return (EAttribute)keyPolicyEClass.getEStructuralFeatures().get(4);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getKeyPolicy_Comparison() {
		return (EAttribute)keyPolicyEClass.getEStructuralFeatures().get(5);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getKeyPolicy_EmptyKeys() {
		return (EAttribute)keyPolicyEClass.getEStructuralFeatures().get(6);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getKeyPolicy_Others() {
		return (EReference)keyPolicyEClass.getEStructuralFeatures().get(7);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getKeyPolicy_Description() {
		return (EAttribute)keyPolicyEClass.getEStructuralFeatures().get(8);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getOtherDetail() {
		return otherDetailEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getOtherDetail_Key() {
		return (EAttribute)otherDetailEClass.getEStructuralFeatures().get(0);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getOtherDetail_Value() {
		return (EAttribute)otherDetailEClass.getEStructuralFeatures().get(1);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EEnum getSeverity() {
		return severityEEnum;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EEnum getOnDuplicate() {
		return onDuplicateEEnum;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EEnum getKeyScope() {
		return keyScopeEEnum;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EEnum getKeyComparison() {
		return keyComparisonEEnum;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EEnum getEmptyKeys() {
		return emptyKeysEEnum;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public RulesFactory getRulesFactory() {
		return (RulesFactory)getEFactoryInstance();
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private boolean isCreated = false;

	/**
	 * Creates the meta-model objects for the package.  This method is
	 * guarded to have no affect on any invocation but its first.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	public void createPackageContents() {
		if (isCreated) return;
		isCreated = true;

		// Create classes and their features
		ruledElementEClass = createEClass(RULED_ELEMENT);
		createEReference(ruledElementEClass, RULED_ELEMENT__ELEMENT);
		createEReference(ruledElementEClass, RULED_ELEMENT__RULES);
		createEReference(ruledElementEClass, RULED_ELEMENT__OTHERS);

		ruledPackageEClass = createEClass(RULED_PACKAGE);
		createEReference(ruledPackageEClass, RULED_PACKAGE__DESCRIBED);
		createEReference(ruledPackageEClass, RULED_PACKAGE__TYPES);
		createEReference(ruledPackageEClass, RULED_PACKAGE__PACKAGES);

		ruledClassEClass = createEClass(RULED_CLASS);
		createEReference(ruledClassEClass, RULED_CLASS__FEATURES);
		createEReference(ruledClassEClass, RULED_CLASS__SUPER_TYPES);
		createEAttribute(ruledClassEClass, RULED_CLASS__INHERITED);
		createEAttribute(ruledClassEClass, RULED_CLASS__SUMMARY);

		ruledFeatureEClass = createEClass(RULED_FEATURE);
		createEReference(ruledFeatureEClass, RULED_FEATURE__KEY_POLICY);
		createEAttribute(ruledFeatureEClass, RULED_FEATURE__SUMMARY);

		ruleEClass = createEClass(RULE);
		createEAttribute(ruleEClass, RULE__SEVERITY);
		createEAttribute(ruleEClass, RULE__MESSAGE);
		createEAttribute(ruleEClass, RULE__DESCRIPTION);

		notBlankRuleEClass = createEClass(NOT_BLANK_RULE);

		patternRuleEClass = createEClass(PATTERN_RULE);
		createEAttribute(patternRuleEClass, PATTERN_RULE__PATTERN);

		rangeRuleEClass = createEClass(RANGE_RULE);
		createEAttribute(rangeRuleEClass, RANGE_RULE__MIN);
		createEAttribute(rangeRuleEClass, RANGE_RULE__MAX);

		uniqueRuleEClass = createEClass(UNIQUE_RULE);
		createEAttribute(uniqueRuleEClass, UNIQUE_RULE__KEY);

		conditionRuleEClass = createEClass(CONDITION_RULE);
		createEAttribute(conditionRuleEClass, CONDITION_RULE__NAME);
		createEAttribute(conditionRuleEClass, CONDITION_RULE__CONDITION);
		createEAttribute(conditionRuleEClass, CONDITION_RULE__FEATURE);

		keyPolicyEClass = createEClass(KEY_POLICY);
		createEAttribute(keyPolicyEClass, KEY_POLICY__KEY);
		createEAttribute(keyPolicyEClass, KEY_POLICY__EKEYS);
		createEAttribute(keyPolicyEClass, KEY_POLICY__SAVED_REFERENCES);
		createEAttribute(keyPolicyEClass, KEY_POLICY__ON_DUPLICATE);
		createEAttribute(keyPolicyEClass, KEY_POLICY__SCOPE);
		createEAttribute(keyPolicyEClass, KEY_POLICY__COMPARISON);
		createEAttribute(keyPolicyEClass, KEY_POLICY__EMPTY_KEYS);
		createEReference(keyPolicyEClass, KEY_POLICY__OTHERS);
		createEAttribute(keyPolicyEClass, KEY_POLICY__DESCRIPTION);

		otherDetailEClass = createEClass(OTHER_DETAIL);
		createEAttribute(otherDetailEClass, OTHER_DETAIL__KEY);
		createEAttribute(otherDetailEClass, OTHER_DETAIL__VALUE);

		// Create enums
		severityEEnum = createEEnum(SEVERITY);
		onDuplicateEEnum = createEEnum(ON_DUPLICATE);
		keyScopeEEnum = createEEnum(KEY_SCOPE);
		keyComparisonEEnum = createEEnum(KEY_COMPARISON);
		emptyKeysEEnum = createEEnum(EMPTY_KEYS);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private boolean isInitialized = false;

	/**
	 * Complete the initialization of the package and its meta-model.  This
	 * method is guarded to have no affect on any invocation but its first.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	public void initializePackageContents() {
		if (isInitialized) return;
		isInitialized = true;

		// Initialize package
		setName(eNAME);
		setNsPrefix(eNS_PREFIX);
		setNsURI(eNS_URI);

		// Create type parameters

		// Set bounds for type parameters

		// Add supertypes to classes
		ruledClassEClass.getESuperTypes().add(this.getRuledElement());
		ruledFeatureEClass.getESuperTypes().add(this.getRuledElement());
		notBlankRuleEClass.getESuperTypes().add(this.getRule());
		patternRuleEClass.getESuperTypes().add(this.getRule());
		rangeRuleEClass.getESuperTypes().add(this.getRule());
		uniqueRuleEClass.getESuperTypes().add(this.getRule());
		conditionRuleEClass.getESuperTypes().add(this.getRule());

		// Initialize classes, features, and operations; add parameters
		initEClass(ruledElementEClass, RuledElement.class, "RuledElement", IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);
		initEReference(getRuledElement_Element(), ecorePackage.getENamedElement(), null, "element", null, 0, 1, RuledElement.class, IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEReference(getRuledElement_Rules(), this.getRule(), null, "rules", null, 0, -1, RuledElement.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEReference(getRuledElement_Others(), this.getOtherDetail(), null, "others", null, 0, -1, RuledElement.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);

		initEClass(ruledPackageEClass, RuledPackage.class, "RuledPackage", !IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);
		initEReference(getRuledPackage_Described(), ecorePackage.getEPackage(), null, "described", null, 0, 1, RuledPackage.class, IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEReference(getRuledPackage_Types(), this.getRuledClass(), null, "types", null, 0, -1, RuledPackage.class, !IS_TRANSIENT, !IS_VOLATILE, !IS_CHANGEABLE, IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEReference(getRuledPackage_Packages(), this.getRuledPackage(), null, "packages", null, 0, -1, RuledPackage.class, !IS_TRANSIENT, !IS_VOLATILE, !IS_CHANGEABLE, IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);

		initEClass(ruledClassEClass, RuledClass.class, "RuledClass", !IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);
		initEReference(getRuledClass_Features(), this.getRuledFeature(), null, "features", null, 0, -1, RuledClass.class, !IS_TRANSIENT, !IS_VOLATILE, !IS_CHANGEABLE, IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEReference(getRuledClass_SuperTypes(), this.getRuledClass(), null, "superTypes", null, 0, -1, RuledClass.class, IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getRuledClass_Inherited(), ecorePackage.getEString(), "inherited", null, 0, -1, RuledClass.class, IS_TRANSIENT, IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, IS_DERIVED, IS_ORDERED);
		initEAttribute(getRuledClass_Summary(), ecorePackage.getEString(), "summary", null, 0, 1, RuledClass.class, IS_TRANSIENT, IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, IS_DERIVED, IS_ORDERED);

		initEClass(ruledFeatureEClass, RuledFeature.class, "RuledFeature", !IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);
		initEReference(getRuledFeature_KeyPolicy(), this.getKeyPolicy(), null, "keyPolicy", null, 0, 1, RuledFeature.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getRuledFeature_Summary(), ecorePackage.getEString(), "summary", null, 0, 1, RuledFeature.class, IS_TRANSIENT, IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, IS_DERIVED, IS_ORDERED);

		initEClass(ruleEClass, Rule.class, "Rule", IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);
		initEAttribute(getRule_Severity(), this.getSeverity(), "severity", null, 0, 1, Rule.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getRule_Message(), ecorePackage.getEString(), "message", null, 0, 1, Rule.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getRule_Description(), ecorePackage.getEString(), "description", null, 0, 1, Rule.class, IS_TRANSIENT, IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, IS_DERIVED, IS_ORDERED);

		initEClass(notBlankRuleEClass, NotBlankRule.class, "NotBlankRule", !IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);

		initEClass(patternRuleEClass, PatternRule.class, "PatternRule", !IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);
		initEAttribute(getPatternRule_Pattern(), ecorePackage.getEString(), "pattern", null, 0, 1, PatternRule.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);

		initEClass(rangeRuleEClass, RangeRule.class, "RangeRule", !IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);
		initEAttribute(getRangeRule_Min(), ecorePackage.getEString(), "min", null, 0, 1, RangeRule.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getRangeRule_Max(), ecorePackage.getEString(), "max", null, 0, 1, RangeRule.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);

		initEClass(uniqueRuleEClass, UniqueRule.class, "UniqueRule", !IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);
		initEAttribute(getUniqueRule_Key(), ecorePackage.getEString(), "key", null, 0, 1, UniqueRule.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);

		initEClass(conditionRuleEClass, ConditionRule.class, "ConditionRule", !IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);
		initEAttribute(getConditionRule_Name(), ecorePackage.getEString(), "name", null, 0, 1, ConditionRule.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getConditionRule_Condition(), ecorePackage.getEString(), "condition", null, 0, 1, ConditionRule.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getConditionRule_Feature(), ecorePackage.getEString(), "feature", null, 0, 1, ConditionRule.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);

		initEClass(keyPolicyEClass, KeyPolicy.class, "KeyPolicy", !IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);
		initEAttribute(getKeyPolicy_Key(), ecorePackage.getEString(), "key", null, 0, 1, KeyPolicy.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getKeyPolicy_EKeys(), ecorePackage.getEString(), "eKeys", null, 0, 1, KeyPolicy.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getKeyPolicy_SavedReferences(), ecorePackage.getEString(), "savedReferences", null, 0, 1, KeyPolicy.class, IS_TRANSIENT, IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, IS_DERIVED, IS_ORDERED);
		initEAttribute(getKeyPolicy_OnDuplicate(), this.getOnDuplicate(), "onDuplicate", null, 0, 1, KeyPolicy.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getKeyPolicy_Scope(), this.getKeyScope(), "scope", null, 0, 1, KeyPolicy.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getKeyPolicy_Comparison(), this.getKeyComparison(), "comparison", null, 0, 1, KeyPolicy.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getKeyPolicy_EmptyKeys(), this.getEmptyKeys(), "emptyKeys", null, 0, 1, KeyPolicy.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEReference(getKeyPolicy_Others(), this.getOtherDetail(), null, "others", null, 0, -1, KeyPolicy.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getKeyPolicy_Description(), ecorePackage.getEString(), "description", null, 0, 1, KeyPolicy.class, IS_TRANSIENT, IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, IS_DERIVED, IS_ORDERED);

		initEClass(otherDetailEClass, OtherDetail.class, "OtherDetail", !IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);
		initEAttribute(getOtherDetail_Key(), ecorePackage.getEString(), "key", null, 0, 1, OtherDetail.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getOtherDetail_Value(), ecorePackage.getEString(), "value", null, 0, 1, OtherDetail.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);

		// Initialize enums and add enum literals
		initEEnum(severityEEnum, Severity.class, "Severity");
		addEEnumLiteral(severityEEnum, Severity.ERROR);
		addEEnumLiteral(severityEEnum, Severity.WARNING);
		addEEnumLiteral(severityEEnum, Severity.INFO);

		initEEnum(onDuplicateEEnum, OnDuplicate.class, "OnDuplicate");
		addEEnumLiteral(onDuplicateEEnum, OnDuplicate.WARN);
		addEEnumLiteral(onDuplicateEEnum, OnDuplicate.ALLOW);
		addEEnumLiteral(onDuplicateEEnum, OnDuplicate.CONFLICT);
		addEEnumLiteral(onDuplicateEEnum, OnDuplicate.REJECT);

		initEEnum(keyScopeEEnum, KeyScope.class, "KeyScope");
		addEEnumLiteral(keyScopeEEnum, KeyScope.OWNER);
		addEEnumLiteral(keyScopeEEnum, KeyScope.DOCUMENT);

		initEEnum(keyComparisonEEnum, KeyComparison.class, "KeyComparison");
		addEEnumLiteral(keyComparisonEEnum, KeyComparison.EXACT);
		addEEnumLiteral(keyComparisonEEnum, KeyComparison.IGNORE_CASE);
		addEEnumLiteral(keyComparisonEEnum, KeyComparison.NORMALIZED);

		initEEnum(emptyKeysEEnum, EmptyKeys.class, "EmptyKeys");
		addEEnumLiteral(emptyKeysEEnum, EmptyKeys.IGNORE);
		addEEnumLiteral(emptyKeysEEnum, EmptyKeys.COMPARE);

		// Create resource
		createResource(eNS_URI);

		// Create annotations
		// http://www.eclipse.org/emf/2002/Ecore
		createEcoreAnnotations();
		// http://www.eclipse.org/emf/2002/GenModel
		createGenModelAnnotations();
		// http://www.humanfactor.com/vernacular/behavior
		createBehaviorAnnotations();
	}

	/**
	 * Initializes the annotations for <b>http://www.eclipse.org/emf/2002/Ecore</b>.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	protected void createEcoreAnnotations() {
		String source = "http://www.eclipse.org/emf/2002/Ecore";
		addAnnotation
		  (this,
		   source,
		   new String[] {
			   "settingDelegates", "http://www.humanfactor.com/vernacular/behavior"
		   });
	}

	/**
	 * Initializes the annotations for <b>http://www.eclipse.org/emf/2002/GenModel</b>.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	protected void createGenModelAnnotations() {
		String source = "http://www.eclipse.org/emf/2002/GenModel";
		addAnnotation
		  (this,
		   source,
		   new String[] {
			   "documentation", "The validation rules that an Ecore model declares, as objects that the Vernacular Workbench edits."
		   });
		addAnnotation
		  (ruledElementEClass,
		   source,
		   new String[] {
			   "documentation", "A part of a model that can declare validation rules, and those it declares."
		   });
		addAnnotation
		  (getRuledElement_Element(),
		   source,
		   new String[] {
			   "documentation", "The part of the model this stands for."
		   });
		addAnnotation
		  (getRuledElement_Rules(),
		   source,
		   new String[] {
			   "documentation", "The rules it declares, in order."
		   });
		addAnnotation
		  (getRuledElement_Others(),
		   source,
		   new String[] {
			   "documentation", "What its annotation says besides, such as a misspelled setting. It is kept as it is until it is deleted."
		   });
		addAnnotation
		  (ruledPackageEClass,
		   source,
		   new String[] {
			   "documentation", "The validation rules of an Ecore file, by the parts of its package. They are read from the annotations and written back to them."
		   });
		addAnnotation
		  (getRuledPackage_Described(),
		   source,
		   new String[] {
			   "documentation", "The package."
		   });
		addAnnotation
		  (getRuledPackage_Types(),
		   source,
		   new String[] {
			   "documentation", "The classes of the package, in its order, with rules or not."
		   });
		addAnnotation
		  (getRuledPackage_Packages(),
		   source,
		   new String[] {
			   "documentation", "The packages nested in it, and any others in the same file."
		   });
		addAnnotation
		  (ruledClassEClass,
		   source,
		   new String[] {
			   "documentation", "A class of the model, whose own rules are conditions that each of its objects must meet."
		   });
		addAnnotation
		  (getRuledClass_Features(),
		   source,
		   new String[] {
			   "documentation", "The features the class declares."
		   });
		addAnnotation
		  (getRuledClass_SuperTypes(),
		   source,
		   new String[] {
			   "documentation", "The classes it extends, directly or not, that are in the same file."
		   });
		addAnnotation
		  (getRuledClass_Inherited(),
		   source,
		   new String[] {
			   "documentation", "The rules of the classes it extends, which its objects must meet too."
		   });
		addAnnotation
		  (getRuledClass_Summary(),
		   source,
		   new String[] {
			   "documentation", "How many rules the class and its features declare, or nothing if none."
		   });
		addAnnotation
		  (ruledFeatureEClass,
		   source,
		   new String[] {
			   "documentation", "A feature that a class of the model declares."
		   });
		addAnnotation
		  (getRuledFeature_KeyPolicy(),
		   source,
		   new String[] {
			   "documentation", "What tells the objects in this list apart, and what to do about two that are the same, or none."
		   });
		addAnnotation
		  (getRuledFeature_Summary(),
		   source,
		   new String[] {
			   "documentation", "The rules it declares, in short, or nothing if none."
		   });
		addAnnotation
		  (ruleEClass,
		   source,
		   new String[] {
			   "documentation", "A rule for the values of a feature, or for the objects of a class."
		   });
		addAnnotation
		  (getRule_Severity(),
		   source,
		   new String[] {
			   "documentation", "How serious it is when the rule is broken."
		   });
		addAnnotation
		  (getRule_Message(),
		   source,
		   new String[] {
			   "documentation", "What to tell the user when the rule is broken. For a condition, which needs one, {0} is the object\'s label. For a rule on a feature, {0} is the feature\'s name and {1} the value; without a message, it has one of its own. To translate it, give a key, such as %isbn.pattern, whose text is in the properties files beside the Vernacular model file."
		   });
		addAnnotation
		  (getRule_Description(),
		   source,
		   new String[] {
			   "documentation", "What the rule says, in short."
		   });
		addAnnotation
		  (notBlankRuleEClass,
		   source,
		   new String[] {
			   "documentation", "The value must be there, and not only white space."
		   });
		addAnnotation
		  (patternRuleEClass,
		   source,
		   new String[] {
			   "documentation", "Each value must match a regular expression."
		   });
		addAnnotation
		  (getPatternRule_Pattern(),
		   source,
		   new String[] {
			   "documentation", "The regular expression, in Java\'s syntax, that a whole value must match."
		   });
		addAnnotation
		  (rangeRuleEClass,
		   source,
		   new String[] {
			   "documentation", "A number must be within bounds."
		   });
		addAnnotation
		  (getRangeRule_Min(),
		   source,
		   new String[] {
			   "documentation", "The least value allowed, or none."
		   });
		addAnnotation
		  (getRangeRule_Max(),
		   source,
		   new String[] {
			   "documentation", "The greatest value allowed, or none."
		   });
		addAnnotation
		  (uniqueRuleEClass,
		   source,
		   new String[] {
			   "documentation", "No two of the objects referred to may have the same value."
		   });
		addAnnotation
		  (getUniqueRule_Key(),
		   source,
		   new String[] {
			   "documentation", "The attribute of those objects that must be unique, such as isbn."
		   });
		addAnnotation
		  (conditionRuleEClass,
		   source,
		   new String[] {
			   "documentation", "A condition that each object of the class must meet."
		   });
		addAnnotation
		  (getConditionRule_Name(),
		   source,
		   new String[] {
			   "documentation", "The rule\'s name, by which its problems are known."
		   });
		addAnnotation
		  (getConditionRule_Condition(),
		   source,
		   new String[] {
			   "documentation", "What must hold, such as: author or anthology. It can\'t read preferences."
		   });
		addAnnotation
		  (getConditionRule_Feature(),
		   source,
		   new String[] {
			   "documentation", "The feature whose field shows the problem. Without one, it is the object\'s."
		   });
		addAnnotation
		  (keyPolicyEClass,
		   source,
		   new String[] {
			   "documentation", "What tells the objects in a list apart, such as a book\'s ISBN. When two people work on a shared document, it finds what both added."
		   });
		addAnnotation
		  (getKeyPolicy_Key(),
		   source,
		   new String[] {
			   "documentation", "The attributes that tell two objects of the list apart, together, separated by spaces, such as isbn. They are written in an annotation, and saved documents stay as they are."
		   });
		addAnnotation
		  (getKeyPolicy_EKeys(),
		   source,
		   new String[] {
			   "documentation", "Ecore\'s own keys (eKeys), separated by spaces, which count where no key is given above. EMF also writes references in saved documents by them."
		   });
		addAnnotation
		  (getKeyPolicy_SavedReferences(),
		   source,
		   new String[] {
			   "documentation", "What EMF writes in a saved document to refer to an object of the list."
		   });
		addAnnotation
		  (getKeyPolicy_OnDuplicate(),
		   source,
		   new String[] {
			   "documentation", "What two objects with the same key mean."
		   });
		addAnnotation
		  (getKeyPolicy_Scope(),
		   source,
		   new String[] {
			   "documentation", "Which objects are compared with each other."
		   });
		addAnnotation
		  (getKeyPolicy_Comparison(),
		   source,
		   new String[] {
			   "documentation", "When two texts are the same. Other values are always compared exactly."
		   });
		addAnnotation
		  (getKeyPolicy_EmptyKeys(),
		   source,
		   new String[] {
			   "documentation", "Whether objects with none of the key filled in are compared."
		   });
		addAnnotation
		  (getKeyPolicy_Others(),
		   source,
		   new String[] {
			   "documentation", "What the annotation says about keys besides, such as a misspelled setting. It is kept as it is until it is deleted."
		   });
		addAnnotation
		  (getKeyPolicy_Description(),
		   source,
		   new String[] {
			   "documentation", "What the key is, in short."
		   });
		addAnnotation
		  (otherDetailEClass,
		   source,
		   new String[] {
			   "documentation", "Something an annotation says that isn\'t a rule or part of one."
		   });
		addAnnotation
		  (getOtherDetail_Key(),
		   source,
		   new String[] {
			   "documentation", "Its key."
		   });
		addAnnotation
		  (getOtherDetail_Value(),
		   source,
		   new String[] {
			   "documentation", "Its value."
		   });
		addAnnotation
		  (severityEEnum,
		   source,
		   new String[] {
			   "documentation", "How serious a problem is."
		   });
		addAnnotation
		  (onDuplicateEEnum,
		   source,
		   new String[] {
			   "documentation", "What two objects with the same key mean."
		   });
		addAnnotation
		  (onDuplicateEEnum.getELiterals().get(0),
		   source,
		   new String[] {
			   "documentation", "A warning. The document can be saved and committed."
		   });
		addAnnotation
		  (onDuplicateEEnum.getELiterals().get(1),
		   source,
		   new String[] {
			   "documentation", "Nothing."
		   });
		addAnnotation
		  (onDuplicateEEnum.getELiterals().get(2),
		   source,
		   new String[] {
			   "documentation", "An error. In a shared document, the user decides which to keep before it can be committed."
		   });
		addAnnotation
		  (onDuplicateEEnum.getELiterals().get(3),
		   source,
		   new String[] {
			   "documentation", "An error. A shared document with one can\'t be committed."
		   });
		addAnnotation
		  (keyScopeEEnum,
		   source,
		   new String[] {
			   "documentation", "Which objects are compared by their keys."
		   });
		addAnnotation
		  (keyScopeEEnum.getELiterals().get(0),
		   source,
		   new String[] {
			   "documentation", "Those in the list of one object."
		   });
		addAnnotation
		  (keyScopeEEnum.getELiterals().get(1),
		   source,
		   new String[] {
			   "documentation", "Those in every such list of the document."
		   });
		addAnnotation
		  (keyComparisonEEnum,
		   source,
		   new String[] {
			   "documentation", "When two texts in a key are the same."
		   });
		addAnnotation
		  (keyComparisonEEnum.getELiterals().get(0),
		   source,
		   new String[] {
			   "documentation", "When they are exactly the same."
		   });
		addAnnotation
		  (keyComparisonEEnum.getELiterals().get(1),
		   source,
		   new String[] {
			   "documentation", "Whatever their case."
		   });
		addAnnotation
		  (keyComparisonEEnum.getELiterals().get(2),
		   source,
		   new String[] {
			   "documentation", "Whatever their case and extra spaces."
		   });
		addAnnotation
		  (emptyKeysEEnum,
		   source,
		   new String[] {
			   "documentation", "Whether objects with none of their key filled in are compared."
		   });
		addAnnotation
		  (emptyKeysEEnum.getELiterals().get(0),
		   source,
		   new String[] {
			   "documentation", "They are left out."
		   });
		addAnnotation
		  (emptyKeysEEnum.getELiterals().get(1),
		   source,
		   new String[] {
			   "documentation", "They are all the same."
		   });
	}

	/**
	 * Initializes the annotations for <b>http://www.humanfactor.com/vernacular/behavior</b>.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	protected void createBehaviorAnnotations() {
		String source = "http://www.humanfactor.com/vernacular/behavior";
		addAnnotation
		  (getRuledClass_Inherited(),
		   source,
		   new String[] {
		   });
		addAnnotation
		  (getRuledClass_Summary(),
		   source,
		   new String[] {
		   });
		addAnnotation
		  (getRuledFeature_Summary(),
		   source,
		   new String[] {
		   });
		addAnnotation
		  (getRule_Description(),
		   source,
		   new String[] {
		   });
		addAnnotation
		  (getKeyPolicy_SavedReferences(),
		   source,
		   new String[] {
		   });
		addAnnotation
		  (getKeyPolicy_Description(),
		   source,
		   new String[] {
		   });
	}

} //RulesPackageImpl

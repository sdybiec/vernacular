/**
 * Copyright (c) 2026 Vernacular contributors.
 * 
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0.
 * 
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.workbench.rules.util;

import com.humanfactor.emf.vernacular.workbench.rules.*;

import org.eclipse.emf.common.notify.Adapter;
import org.eclipse.emf.common.notify.Notifier;

import org.eclipse.emf.common.notify.impl.AdapterFactoryImpl;

import org.eclipse.emf.ecore.EObject;

/**
 * <!-- begin-user-doc -->
 * The <b>Adapter Factory</b> for the model.
 * It provides an adapter <code>createXXX</code> method for each class of the model.
 * <!-- end-user-doc -->
 * @see com.humanfactor.emf.vernacular.workbench.rules.RulesPackage
 * @generated
 */
public class RulesAdapterFactory extends AdapterFactoryImpl {
	/**
	 * The cached model package.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	protected static RulesPackage modelPackage;

	/**
	 * Creates an instance of the adapter factory.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	public RulesAdapterFactory() {
		if (modelPackage == null) {
			modelPackage = RulesPackage.eINSTANCE;
		}
	}

	/**
	 * Returns whether this factory is applicable for the type of the object.
	 * <!-- begin-user-doc -->
	 * This implementation returns <code>true</code> if the object is either the model's package or is an instance object of the model.
	 * <!-- end-user-doc -->
	 * @return whether this factory is applicable for the type of the object.
	 * @generated
	 */
	@Override
	public boolean isFactoryForType(Object object) {
		if (object == modelPackage) {
			return true;
		}
		if (object instanceof EObject) {
			return ((EObject)object).eClass().getEPackage() == modelPackage;
		}
		return false;
	}

	/**
	 * The switch that delegates to the <code>createXXX</code> methods.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	protected RulesSwitch<Adapter> modelSwitch =
		new RulesSwitch<Adapter>() {
			@Override
			public Adapter caseRuledElement(RuledElement object) {
				return createRuledElementAdapter();
			}
			@Override
			public Adapter caseRuledPackage(RuledPackage object) {
				return createRuledPackageAdapter();
			}
			@Override
			public Adapter caseRuledClass(RuledClass object) {
				return createRuledClassAdapter();
			}
			@Override
			public Adapter caseRuledFeature(RuledFeature object) {
				return createRuledFeatureAdapter();
			}
			@Override
			public Adapter caseRule(Rule object) {
				return createRuleAdapter();
			}
			@Override
			public Adapter caseNotBlankRule(NotBlankRule object) {
				return createNotBlankRuleAdapter();
			}
			@Override
			public Adapter casePatternRule(PatternRule object) {
				return createPatternRuleAdapter();
			}
			@Override
			public Adapter caseRangeRule(RangeRule object) {
				return createRangeRuleAdapter();
			}
			@Override
			public Adapter caseUniqueRule(UniqueRule object) {
				return createUniqueRuleAdapter();
			}
			@Override
			public Adapter caseConditionRule(ConditionRule object) {
				return createConditionRuleAdapter();
			}
			@Override
			public Adapter caseKeyPolicy(KeyPolicy object) {
				return createKeyPolicyAdapter();
			}
			@Override
			public Adapter caseOtherDetail(OtherDetail object) {
				return createOtherDetailAdapter();
			}
			@Override
			public Adapter defaultCase(EObject object) {
				return createEObjectAdapter();
			}
		};

	/**
	 * Creates an adapter for the <code>target</code>.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param target the object to adapt.
	 * @return the adapter for the <code>target</code>.
	 * @generated
	 */
	@Override
	public Adapter createAdapter(Notifier target) {
		return modelSwitch.doSwitch((EObject)target);
	}


	/**
	 * Creates a new adapter for an object of class '{@link com.humanfactor.emf.vernacular.workbench.rules.RuledElement <em>Ruled Element</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see com.humanfactor.emf.vernacular.workbench.rules.RuledElement
	 * @generated
	 */
	public Adapter createRuledElementAdapter() {
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link com.humanfactor.emf.vernacular.workbench.rules.RuledPackage <em>Ruled Package</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see com.humanfactor.emf.vernacular.workbench.rules.RuledPackage
	 * @generated
	 */
	public Adapter createRuledPackageAdapter() {
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link com.humanfactor.emf.vernacular.workbench.rules.RuledClass <em>Ruled Class</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see com.humanfactor.emf.vernacular.workbench.rules.RuledClass
	 * @generated
	 */
	public Adapter createRuledClassAdapter() {
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link com.humanfactor.emf.vernacular.workbench.rules.RuledFeature <em>Ruled Feature</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see com.humanfactor.emf.vernacular.workbench.rules.RuledFeature
	 * @generated
	 */
	public Adapter createRuledFeatureAdapter() {
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link com.humanfactor.emf.vernacular.workbench.rules.Rule <em>Rule</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see com.humanfactor.emf.vernacular.workbench.rules.Rule
	 * @generated
	 */
	public Adapter createRuleAdapter() {
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link com.humanfactor.emf.vernacular.workbench.rules.NotBlankRule <em>Not Blank Rule</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see com.humanfactor.emf.vernacular.workbench.rules.NotBlankRule
	 * @generated
	 */
	public Adapter createNotBlankRuleAdapter() {
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link com.humanfactor.emf.vernacular.workbench.rules.PatternRule <em>Pattern Rule</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see com.humanfactor.emf.vernacular.workbench.rules.PatternRule
	 * @generated
	 */
	public Adapter createPatternRuleAdapter() {
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link com.humanfactor.emf.vernacular.workbench.rules.RangeRule <em>Range Rule</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see com.humanfactor.emf.vernacular.workbench.rules.RangeRule
	 * @generated
	 */
	public Adapter createRangeRuleAdapter() {
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link com.humanfactor.emf.vernacular.workbench.rules.UniqueRule <em>Unique Rule</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see com.humanfactor.emf.vernacular.workbench.rules.UniqueRule
	 * @generated
	 */
	public Adapter createUniqueRuleAdapter() {
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link com.humanfactor.emf.vernacular.workbench.rules.ConditionRule <em>Condition Rule</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see com.humanfactor.emf.vernacular.workbench.rules.ConditionRule
	 * @generated
	 */
	public Adapter createConditionRuleAdapter() {
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link com.humanfactor.emf.vernacular.workbench.rules.KeyPolicy <em>Key Policy</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see com.humanfactor.emf.vernacular.workbench.rules.KeyPolicy
	 * @generated
	 */
	public Adapter createKeyPolicyAdapter() {
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link com.humanfactor.emf.vernacular.workbench.rules.OtherDetail <em>Other Detail</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see com.humanfactor.emf.vernacular.workbench.rules.OtherDetail
	 * @generated
	 */
	public Adapter createOtherDetailAdapter() {
		return null;
	}

	/**
	 * Creates a new adapter for the default case.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @generated
	 */
	public Adapter createEObjectAdapter() {
		return null;
	}

} //RulesAdapterFactory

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

import org.eclipse.emf.ecore.EFactory;

/**
 * <!-- begin-user-doc -->
 * The <b>Factory</b> for the model.
 * It provides a create method for each non-abstract class of the model.
 * <!-- end-user-doc -->
 * @see com.humanfactor.emf.vernacular.workbench.rules.RulesPackage
 * @generated
 */
public interface RulesFactory extends EFactory {
	/**
	 * The singleton instance of the factory.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	RulesFactory eINSTANCE = com.humanfactor.emf.vernacular.workbench.rules.impl.RulesFactoryImpl.init();

	/**
	 * Returns a new object of class '<em>Ruled Package</em>'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return a new object of class '<em>Ruled Package</em>'.
	 * @generated
	 */
	RuledPackage createRuledPackage();

	/**
	 * Returns a new object of class '<em>Ruled Class</em>'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return a new object of class '<em>Ruled Class</em>'.
	 * @generated
	 */
	RuledClass createRuledClass();

	/**
	 * Returns a new object of class '<em>Ruled Feature</em>'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return a new object of class '<em>Ruled Feature</em>'.
	 * @generated
	 */
	RuledFeature createRuledFeature();

	/**
	 * Returns a new object of class '<em>Not Blank Rule</em>'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return a new object of class '<em>Not Blank Rule</em>'.
	 * @generated
	 */
	NotBlankRule createNotBlankRule();

	/**
	 * Returns a new object of class '<em>Pattern Rule</em>'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return a new object of class '<em>Pattern Rule</em>'.
	 * @generated
	 */
	PatternRule createPatternRule();

	/**
	 * Returns a new object of class '<em>Range Rule</em>'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return a new object of class '<em>Range Rule</em>'.
	 * @generated
	 */
	RangeRule createRangeRule();

	/**
	 * Returns a new object of class '<em>Unique Rule</em>'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return a new object of class '<em>Unique Rule</em>'.
	 * @generated
	 */
	UniqueRule createUniqueRule();

	/**
	 * Returns a new object of class '<em>Condition Rule</em>'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return a new object of class '<em>Condition Rule</em>'.
	 * @generated
	 */
	ConditionRule createConditionRule();

	/**
	 * Returns a new object of class '<em>Key Policy</em>'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return a new object of class '<em>Key Policy</em>'.
	 * @generated
	 */
	KeyPolicy createKeyPolicy();

	/**
	 * Returns a new object of class '<em>Other Detail</em>'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return a new object of class '<em>Other Detail</em>'.
	 * @generated
	 */
	OtherDetail createOtherDetail();

	/**
	 * Returns the package supported by this factory.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the package supported by this factory.
	 * @generated
	 */
	RulesPackage getRulesPackage();

} //RulesFactory

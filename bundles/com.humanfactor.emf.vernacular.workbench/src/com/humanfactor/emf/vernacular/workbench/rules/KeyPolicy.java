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

import org.eclipse.emf.common.util.EList;

import org.eclipse.emf.ecore.EObject;

/**
 * <!-- begin-user-doc -->
 * A representation of the model object '<em><b>Key Policy</b></em>'.
 * <!-- end-user-doc -->
 *
 * <!-- begin-model-doc -->
 * What tells the objects in a list apart, such as a book's ISBN. When two people work on a shared document, it finds what both added.
 * <!-- end-model-doc -->
 *
 * <p>
 * The following features are supported:
 * </p>
 * <ul>
 *   <li>{@link com.humanfactor.emf.vernacular.workbench.rules.KeyPolicy#getKey <em>Key</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.workbench.rules.KeyPolicy#getEKeys <em>EKeys</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.workbench.rules.KeyPolicy#getSavedReferences <em>Saved References</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.workbench.rules.KeyPolicy#getOnDuplicate <em>On Duplicate</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.workbench.rules.KeyPolicy#getScope <em>Scope</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.workbench.rules.KeyPolicy#getComparison <em>Comparison</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.workbench.rules.KeyPolicy#getEmptyKeys <em>Empty Keys</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.workbench.rules.KeyPolicy#getOthers <em>Others</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.workbench.rules.KeyPolicy#getDescription <em>Description</em>}</li>
 * </ul>
 *
 * @see com.humanfactor.emf.vernacular.workbench.rules.RulesPackage#getKeyPolicy()
 * @model
 * @generated
 */
public interface KeyPolicy extends EObject {
	/**
	 * Returns the value of the '<em><b>Key</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The attributes that tell two objects of the list apart, together, separated by spaces, such as isbn. They are written in an annotation, and saved documents stay as they are.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Key</em>' attribute.
	 * @see #setKey(String)
	 * @see com.humanfactor.emf.vernacular.workbench.rules.RulesPackage#getKeyPolicy_Key()
	 * @model
	 * @generated
	 */
	String getKey();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.workbench.rules.KeyPolicy#getKey <em>Key</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Key</em>' attribute.
	 * @see #getKey()
	 * @generated
	 */
	void setKey(String value);

	/**
	 * Returns the value of the '<em><b>EKeys</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * Ecore's own keys (eKeys), separated by spaces, which count where no key is given above. EMF also writes references in saved documents by them.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>EKeys</em>' attribute.
	 * @see #setEKeys(String)
	 * @see com.humanfactor.emf.vernacular.workbench.rules.RulesPackage#getKeyPolicy_EKeys()
	 * @model
	 * @generated
	 */
	String getEKeys();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.workbench.rules.KeyPolicy#getEKeys <em>EKeys</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>EKeys</em>' attribute.
	 * @see #getEKeys()
	 * @generated
	 */
	void setEKeys(String value);

	/**
	 * Returns the value of the '<em><b>Saved References</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * What EMF writes in a saved document to refer to an object of the list.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Saved References</em>' attribute.
	 * @see #setSavedReferences(String)
	 * @see com.humanfactor.emf.vernacular.workbench.rules.RulesPackage#getKeyPolicy_SavedReferences()
	 * @model transient="true" volatile="true" derived="true"
	 *        annotation="http://www.humanfactor.com/vernacular/behavior"
	 * @generated
	 */
	String getSavedReferences();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.workbench.rules.KeyPolicy#getSavedReferences <em>Saved References</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Saved References</em>' attribute.
	 * @see #getSavedReferences()
	 * @generated
	 */
	void setSavedReferences(String value);

	/**
	 * Returns the value of the '<em><b>On Duplicate</b></em>' attribute.
	 * The literals are from the enumeration {@link com.humanfactor.emf.vernacular.workbench.rules.OnDuplicate}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * What two objects with the same key mean.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>On Duplicate</em>' attribute.
	 * @see com.humanfactor.emf.vernacular.workbench.rules.OnDuplicate
	 * @see #setOnDuplicate(OnDuplicate)
	 * @see com.humanfactor.emf.vernacular.workbench.rules.RulesPackage#getKeyPolicy_OnDuplicate()
	 * @model
	 * @generated
	 */
	OnDuplicate getOnDuplicate();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.workbench.rules.KeyPolicy#getOnDuplicate <em>On Duplicate</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>On Duplicate</em>' attribute.
	 * @see com.humanfactor.emf.vernacular.workbench.rules.OnDuplicate
	 * @see #getOnDuplicate()
	 * @generated
	 */
	void setOnDuplicate(OnDuplicate value);

	/**
	 * Returns the value of the '<em><b>Scope</b></em>' attribute.
	 * The literals are from the enumeration {@link com.humanfactor.emf.vernacular.workbench.rules.KeyScope}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * Which objects are compared with each other.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Scope</em>' attribute.
	 * @see com.humanfactor.emf.vernacular.workbench.rules.KeyScope
	 * @see #setScope(KeyScope)
	 * @see com.humanfactor.emf.vernacular.workbench.rules.RulesPackage#getKeyPolicy_Scope()
	 * @model
	 * @generated
	 */
	KeyScope getScope();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.workbench.rules.KeyPolicy#getScope <em>Scope</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Scope</em>' attribute.
	 * @see com.humanfactor.emf.vernacular.workbench.rules.KeyScope
	 * @see #getScope()
	 * @generated
	 */
	void setScope(KeyScope value);

	/**
	 * Returns the value of the '<em><b>Comparison</b></em>' attribute.
	 * The literals are from the enumeration {@link com.humanfactor.emf.vernacular.workbench.rules.KeyComparison}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * When two texts are the same. Other values are always compared exactly.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Comparison</em>' attribute.
	 * @see com.humanfactor.emf.vernacular.workbench.rules.KeyComparison
	 * @see #setComparison(KeyComparison)
	 * @see com.humanfactor.emf.vernacular.workbench.rules.RulesPackage#getKeyPolicy_Comparison()
	 * @model
	 * @generated
	 */
	KeyComparison getComparison();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.workbench.rules.KeyPolicy#getComparison <em>Comparison</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Comparison</em>' attribute.
	 * @see com.humanfactor.emf.vernacular.workbench.rules.KeyComparison
	 * @see #getComparison()
	 * @generated
	 */
	void setComparison(KeyComparison value);

	/**
	 * Returns the value of the '<em><b>Empty Keys</b></em>' attribute.
	 * The literals are from the enumeration {@link com.humanfactor.emf.vernacular.workbench.rules.EmptyKeys}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * Whether objects with none of the key filled in are compared.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Empty Keys</em>' attribute.
	 * @see com.humanfactor.emf.vernacular.workbench.rules.EmptyKeys
	 * @see #setEmptyKeys(EmptyKeys)
	 * @see com.humanfactor.emf.vernacular.workbench.rules.RulesPackage#getKeyPolicy_EmptyKeys()
	 * @model
	 * @generated
	 */
	EmptyKeys getEmptyKeys();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.workbench.rules.KeyPolicy#getEmptyKeys <em>Empty Keys</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Empty Keys</em>' attribute.
	 * @see com.humanfactor.emf.vernacular.workbench.rules.EmptyKeys
	 * @see #getEmptyKeys()
	 * @generated
	 */
	void setEmptyKeys(EmptyKeys value);

	/**
	 * Returns the value of the '<em><b>Others</b></em>' containment reference list.
	 * The list contents are of type {@link com.humanfactor.emf.vernacular.workbench.rules.OtherDetail}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * What the annotation says about keys besides, such as a misspelled setting. It is kept as it is until it is deleted.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Others</em>' containment reference list.
	 * @see com.humanfactor.emf.vernacular.workbench.rules.RulesPackage#getKeyPolicy_Others()
	 * @model containment="true"
	 * @generated
	 */
	EList<OtherDetail> getOthers();

	/**
	 * Returns the value of the '<em><b>Description</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * What the key is, in short.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Description</em>' attribute.
	 * @see #setDescription(String)
	 * @see com.humanfactor.emf.vernacular.workbench.rules.RulesPackage#getKeyPolicy_Description()
	 * @model transient="true" volatile="true" derived="true"
	 *        annotation="http://www.humanfactor.com/vernacular/behavior"
	 * @generated
	 */
	String getDescription();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.workbench.rules.KeyPolicy#getDescription <em>Description</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Description</em>' attribute.
	 * @see #getDescription()
	 * @generated
	 */
	void setDescription(String value);

} // KeyPolicy

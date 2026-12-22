/**
 * Copyright (c) 2026 Vernacular contributors.
 * 
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0.
 * 
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.model.impl;

import com.humanfactor.emf.vernacular.model.FeatureForms;
import com.humanfactor.emf.vernacular.model.VernacularPackage;

import org.eclipse.emf.common.notify.Notification;

import org.eclipse.emf.ecore.EClass;

import org.eclipse.emf.ecore.impl.ENotificationImpl;

/**
 * <!-- begin-user-doc -->
 * An implementation of the model object '<em><b>Feature Forms</b></em>'.
 * <!-- end-user-doc -->
 * <p>
 * The following features are implemented:
 * </p>
 * <ul>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.FeatureFormsImpl#getEditor <em>Editor</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.FeatureFormsImpl#getReadOnlyWhen <em>Read Only When</em>}</li>
 * </ul>
 *
 * @generated
 */
public class FeatureFormsImpl extends FeatureEntryImpl implements FeatureForms {
	/**
	 * The default value of the '{@link #getEditor() <em>Editor</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getEditor()
	 * @generated
	 * @ordered
	 */
	protected static final String EDITOR_EDEFAULT = null;

	/**
	 * The cached value of the '{@link #getEditor() <em>Editor</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getEditor()
	 * @generated
	 * @ordered
	 */
	protected String editor = EDITOR_EDEFAULT;

	/**
	 * The default value of the '{@link #getReadOnlyWhen() <em>Read Only When</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getReadOnlyWhen()
	 * @generated
	 * @ordered
	 */
	protected static final String READ_ONLY_WHEN_EDEFAULT = null;

	/**
	 * The cached value of the '{@link #getReadOnlyWhen() <em>Read Only When</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getReadOnlyWhen()
	 * @generated
	 * @ordered
	 */
	protected String readOnlyWhen = READ_ONLY_WHEN_EDEFAULT;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	protected FeatureFormsImpl() {
		super();
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	protected EClass eStaticClass() {
		return VernacularPackage.Literals.FEATURE_FORMS;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public String getEditor() {
		return editor;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setEditor(String newEditor) {
		String oldEditor = editor;
		editor = newEditor;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, VernacularPackage.FEATURE_FORMS__EDITOR, oldEditor, editor));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public String getReadOnlyWhen() {
		return readOnlyWhen;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setReadOnlyWhen(String newReadOnlyWhen) {
		String oldReadOnlyWhen = readOnlyWhen;
		readOnlyWhen = newReadOnlyWhen;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, VernacularPackage.FEATURE_FORMS__READ_ONLY_WHEN, oldReadOnlyWhen, readOnlyWhen));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public Object eGet(int featureID, boolean resolve, boolean coreType) {
		switch (featureID) {
			case VernacularPackage.FEATURE_FORMS__EDITOR:
				return getEditor();
			case VernacularPackage.FEATURE_FORMS__READ_ONLY_WHEN:
				return getReadOnlyWhen();
		}
		return super.eGet(featureID, resolve, coreType);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void eSet(int featureID, Object newValue) {
		switch (featureID) {
			case VernacularPackage.FEATURE_FORMS__EDITOR:
				setEditor((String)newValue);
				return;
			case VernacularPackage.FEATURE_FORMS__READ_ONLY_WHEN:
				setReadOnlyWhen((String)newValue);
				return;
		}
		super.eSet(featureID, newValue);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void eUnset(int featureID) {
		switch (featureID) {
			case VernacularPackage.FEATURE_FORMS__EDITOR:
				setEditor(EDITOR_EDEFAULT);
				return;
			case VernacularPackage.FEATURE_FORMS__READ_ONLY_WHEN:
				setReadOnlyWhen(READ_ONLY_WHEN_EDEFAULT);
				return;
		}
		super.eUnset(featureID);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public boolean eIsSet(int featureID) {
		switch (featureID) {
			case VernacularPackage.FEATURE_FORMS__EDITOR:
				return EDITOR_EDEFAULT == null ? editor != null : !EDITOR_EDEFAULT.equals(editor);
			case VernacularPackage.FEATURE_FORMS__READ_ONLY_WHEN:
				return READ_ONLY_WHEN_EDEFAULT == null ? readOnlyWhen != null : !READ_ONLY_WHEN_EDEFAULT.equals(readOnlyWhen);
		}
		return super.eIsSet(featureID);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public String toString() {
		if (eIsProxy()) return super.toString();

		StringBuilder result = new StringBuilder(super.toString());
		result.append(" (editor: ");
		result.append(editor);
		result.append(", readOnlyWhen: ");
		result.append(readOnlyWhen);
		result.append(')');
		return result.toString();
	}

} //FeatureFormsImpl

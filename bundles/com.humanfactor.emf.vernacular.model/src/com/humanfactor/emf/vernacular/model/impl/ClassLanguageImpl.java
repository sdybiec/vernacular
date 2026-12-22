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

import com.humanfactor.emf.vernacular.model.ClassLanguage;
import com.humanfactor.emf.vernacular.model.FeatureLanguage;
import com.humanfactor.emf.vernacular.model.VernacularPackage;

import java.util.Collection;

import org.eclipse.emf.common.notify.Notification;
import org.eclipse.emf.common.notify.NotificationChain;

import org.eclipse.emf.common.util.EList;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.InternalEObject;

import org.eclipse.emf.ecore.impl.ENotificationImpl;

import org.eclipse.emf.ecore.util.EObjectContainmentEList;
import org.eclipse.emf.ecore.util.InternalEList;

/**
 * <!-- begin-user-doc -->
 * An implementation of the model object '<em><b>Class Language</b></em>'.
 * <!-- end-user-doc -->
 * <p>
 * The following features are implemented:
 * </p>
 * <ul>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.ClassLanguageImpl#getLabel <em>Label</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.ClassLanguageImpl#getTooltip <em>Tooltip</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.ClassLanguageImpl#getDisplayName <em>Display Name</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.ClassLanguageImpl#getPluralName <em>Plural Name</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.ClassLanguageImpl#getDescription <em>Description</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.ClassLanguageImpl#getFeatures <em>Features</em>}</li>
 * </ul>
 *
 * @generated
 */
public class ClassLanguageImpl extends ClassEntryImpl implements ClassLanguage {
	/**
	 * The default value of the '{@link #getLabel() <em>Label</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getLabel()
	 * @generated
	 * @ordered
	 */
	protected static final String LABEL_EDEFAULT = null;

	/**
	 * The cached value of the '{@link #getLabel() <em>Label</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getLabel()
	 * @generated
	 * @ordered
	 */
	protected String label = LABEL_EDEFAULT;

	/**
	 * The default value of the '{@link #getTooltip() <em>Tooltip</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getTooltip()
	 * @generated
	 * @ordered
	 */
	protected static final String TOOLTIP_EDEFAULT = null;

	/**
	 * The cached value of the '{@link #getTooltip() <em>Tooltip</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getTooltip()
	 * @generated
	 * @ordered
	 */
	protected String tooltip = TOOLTIP_EDEFAULT;

	/**
	 * The default value of the '{@link #getDisplayName() <em>Display Name</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getDisplayName()
	 * @generated
	 * @ordered
	 */
	protected static final String DISPLAY_NAME_EDEFAULT = null;

	/**
	 * The cached value of the '{@link #getDisplayName() <em>Display Name</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getDisplayName()
	 * @generated
	 * @ordered
	 */
	protected String displayName = DISPLAY_NAME_EDEFAULT;

	/**
	 * The default value of the '{@link #getPluralName() <em>Plural Name</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getPluralName()
	 * @generated
	 * @ordered
	 */
	protected static final String PLURAL_NAME_EDEFAULT = null;

	/**
	 * The cached value of the '{@link #getPluralName() <em>Plural Name</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getPluralName()
	 * @generated
	 * @ordered
	 */
	protected String pluralName = PLURAL_NAME_EDEFAULT;

	/**
	 * The default value of the '{@link #getDescription() <em>Description</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getDescription()
	 * @generated
	 * @ordered
	 */
	protected static final String DESCRIPTION_EDEFAULT = null;

	/**
	 * The cached value of the '{@link #getDescription() <em>Description</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getDescription()
	 * @generated
	 * @ordered
	 */
	protected String description = DESCRIPTION_EDEFAULT;

	/**
	 * The cached value of the '{@link #getFeatures() <em>Features</em>}' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getFeatures()
	 * @generated
	 * @ordered
	 */
	protected EList<FeatureLanguage> features;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	protected ClassLanguageImpl() {
		super();
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	protected EClass eStaticClass() {
		return VernacularPackage.Literals.CLASS_LANGUAGE;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public String getLabel() {
		return label;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setLabel(String newLabel) {
		String oldLabel = label;
		label = newLabel;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, VernacularPackage.CLASS_LANGUAGE__LABEL, oldLabel, label));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public String getTooltip() {
		return tooltip;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setTooltip(String newTooltip) {
		String oldTooltip = tooltip;
		tooltip = newTooltip;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, VernacularPackage.CLASS_LANGUAGE__TOOLTIP, oldTooltip, tooltip));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public String getDisplayName() {
		return displayName;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setDisplayName(String newDisplayName) {
		String oldDisplayName = displayName;
		displayName = newDisplayName;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, VernacularPackage.CLASS_LANGUAGE__DISPLAY_NAME, oldDisplayName, displayName));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public String getPluralName() {
		return pluralName;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setPluralName(String newPluralName) {
		String oldPluralName = pluralName;
		pluralName = newPluralName;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, VernacularPackage.CLASS_LANGUAGE__PLURAL_NAME, oldPluralName, pluralName));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public String getDescription() {
		return description;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setDescription(String newDescription) {
		String oldDescription = description;
		description = newDescription;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, VernacularPackage.CLASS_LANGUAGE__DESCRIPTION, oldDescription, description));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EList<FeatureLanguage> getFeatures() {
		if (features == null) {
			features = new EObjectContainmentEList<FeatureLanguage>(FeatureLanguage.class, this, VernacularPackage.CLASS_LANGUAGE__FEATURES);
		}
		return features;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public NotificationChain eInverseRemove(InternalEObject otherEnd, int featureID, NotificationChain msgs) {
		switch (featureID) {
			case VernacularPackage.CLASS_LANGUAGE__FEATURES:
				return ((InternalEList<?>)getFeatures()).basicRemove(otherEnd, msgs);
		}
		return super.eInverseRemove(otherEnd, featureID, msgs);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public Object eGet(int featureID, boolean resolve, boolean coreType) {
		switch (featureID) {
			case VernacularPackage.CLASS_LANGUAGE__LABEL:
				return getLabel();
			case VernacularPackage.CLASS_LANGUAGE__TOOLTIP:
				return getTooltip();
			case VernacularPackage.CLASS_LANGUAGE__DISPLAY_NAME:
				return getDisplayName();
			case VernacularPackage.CLASS_LANGUAGE__PLURAL_NAME:
				return getPluralName();
			case VernacularPackage.CLASS_LANGUAGE__DESCRIPTION:
				return getDescription();
			case VernacularPackage.CLASS_LANGUAGE__FEATURES:
				return getFeatures();
		}
		return super.eGet(featureID, resolve, coreType);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@SuppressWarnings("unchecked")
	@Override
	public void eSet(int featureID, Object newValue) {
		switch (featureID) {
			case VernacularPackage.CLASS_LANGUAGE__LABEL:
				setLabel((String)newValue);
				return;
			case VernacularPackage.CLASS_LANGUAGE__TOOLTIP:
				setTooltip((String)newValue);
				return;
			case VernacularPackage.CLASS_LANGUAGE__DISPLAY_NAME:
				setDisplayName((String)newValue);
				return;
			case VernacularPackage.CLASS_LANGUAGE__PLURAL_NAME:
				setPluralName((String)newValue);
				return;
			case VernacularPackage.CLASS_LANGUAGE__DESCRIPTION:
				setDescription((String)newValue);
				return;
			case VernacularPackage.CLASS_LANGUAGE__FEATURES:
				getFeatures().clear();
				getFeatures().addAll((Collection<? extends FeatureLanguage>)newValue);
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
			case VernacularPackage.CLASS_LANGUAGE__LABEL:
				setLabel(LABEL_EDEFAULT);
				return;
			case VernacularPackage.CLASS_LANGUAGE__TOOLTIP:
				setTooltip(TOOLTIP_EDEFAULT);
				return;
			case VernacularPackage.CLASS_LANGUAGE__DISPLAY_NAME:
				setDisplayName(DISPLAY_NAME_EDEFAULT);
				return;
			case VernacularPackage.CLASS_LANGUAGE__PLURAL_NAME:
				setPluralName(PLURAL_NAME_EDEFAULT);
				return;
			case VernacularPackage.CLASS_LANGUAGE__DESCRIPTION:
				setDescription(DESCRIPTION_EDEFAULT);
				return;
			case VernacularPackage.CLASS_LANGUAGE__FEATURES:
				getFeatures().clear();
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
			case VernacularPackage.CLASS_LANGUAGE__LABEL:
				return LABEL_EDEFAULT == null ? label != null : !LABEL_EDEFAULT.equals(label);
			case VernacularPackage.CLASS_LANGUAGE__TOOLTIP:
				return TOOLTIP_EDEFAULT == null ? tooltip != null : !TOOLTIP_EDEFAULT.equals(tooltip);
			case VernacularPackage.CLASS_LANGUAGE__DISPLAY_NAME:
				return DISPLAY_NAME_EDEFAULT == null ? displayName != null : !DISPLAY_NAME_EDEFAULT.equals(displayName);
			case VernacularPackage.CLASS_LANGUAGE__PLURAL_NAME:
				return PLURAL_NAME_EDEFAULT == null ? pluralName != null : !PLURAL_NAME_EDEFAULT.equals(pluralName);
			case VernacularPackage.CLASS_LANGUAGE__DESCRIPTION:
				return DESCRIPTION_EDEFAULT == null ? description != null : !DESCRIPTION_EDEFAULT.equals(description);
			case VernacularPackage.CLASS_LANGUAGE__FEATURES:
				return features != null && !features.isEmpty();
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
		result.append(" (label: ");
		result.append(label);
		result.append(", tooltip: ");
		result.append(tooltip);
		result.append(", displayName: ");
		result.append(displayName);
		result.append(", pluralName: ");
		result.append(pluralName);
		result.append(", description: ");
		result.append(description);
		result.append(')');
		return result.toString();
	}

} //ClassLanguageImpl

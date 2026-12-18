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

import java.util.Collection;

import org.eclipse.emf.common.notify.Notification;
import org.eclipse.emf.common.notify.NotificationChain;

import org.eclipse.emf.common.util.EList;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.InternalEObject;

import org.eclipse.emf.ecore.impl.ENotificationImpl;
import org.eclipse.emf.ecore.impl.MinimalEObjectImpl;

import org.eclipse.emf.ecore.util.EObjectContainmentEList;
import org.eclipse.emf.ecore.util.InternalEList;

import com.humanfactor.emf.vernacular.model.ActionSettings;
import com.humanfactor.emf.vernacular.model.ClassSettings;
import com.humanfactor.emf.vernacular.model.Column;
import com.humanfactor.emf.vernacular.model.DecoratorSettings;
import com.humanfactor.emf.vernacular.model.DiagramSettings;
import com.humanfactor.emf.vernacular.model.FeatureSettings;
import com.humanfactor.emf.vernacular.model.FilterSettings;
import com.humanfactor.emf.vernacular.model.NavigatorTab;
import com.humanfactor.emf.vernacular.model.VernacularPackage;
import com.humanfactor.emf.vernacular.model.WizardPage;

/**
 * <!-- begin-user-doc -->
 * An implementation of the model object '<em><b>Class Settings</b></em>'.
 * <!-- end-user-doc -->
 * <p>
 * The following features are implemented:
 * </p>
 * <ul>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.ClassSettingsImpl#getName <em>Name</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.ClassSettingsImpl#getLabel <em>Label</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.ClassSettingsImpl#getTooltip <em>Tooltip</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.ClassSettingsImpl#getImage <em>Image</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.ClassSettingsImpl#getDecorators <em>Decorators</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.ClassSettingsImpl#getDisplayName <em>Display Name</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.ClassSettingsImpl#getPluralName <em>Plural Name</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.ClassSettingsImpl#getDescription <em>Description</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.ClassSettingsImpl#getHidden <em>Hidden</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.ClassSettingsImpl#getFilters <em>Filters</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.ClassSettingsImpl#getActions <em>Actions</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.ClassSettingsImpl#getGroupReferences <em>Group References</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.ClassSettingsImpl#getNavigator <em>Navigator</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.ClassSettingsImpl#getColumns <em>Columns</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.ClassSettingsImpl#getTreeColumns <em>Tree Columns</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.ClassSettingsImpl#getWizard <em>Wizard</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.ClassSettingsImpl#getForm <em>Form</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.ClassSettingsImpl#getDiagrams <em>Diagrams</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.ClassSettingsImpl#getFeatures <em>Features</em>}</li>
 * </ul>
 *
 * @generated
 */
public class ClassSettingsImpl extends MinimalEObjectImpl.Container implements ClassSettings {
	/**
	 * The default value of the '{@link #getName() <em>Name</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getName()
	 * @generated
	 * @ordered
	 */
	protected static final String NAME_EDEFAULT = null;

	/**
	 * The cached value of the '{@link #getName() <em>Name</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getName()
	 * @generated
	 * @ordered
	 */
	protected String name = NAME_EDEFAULT;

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
	 * The default value of the '{@link #getImage() <em>Image</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getImage()
	 * @generated
	 * @ordered
	 */
	protected static final String IMAGE_EDEFAULT = null;

	/**
	 * The cached value of the '{@link #getImage() <em>Image</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getImage()
	 * @generated
	 * @ordered
	 */
	protected String image = IMAGE_EDEFAULT;

	/**
	 * The cached value of the '{@link #getDecorators() <em>Decorators</em>}' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getDecorators()
	 * @generated
	 * @ordered
	 */
	protected EList<DecoratorSettings> decorators;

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
	 * The default value of the '{@link #getHidden() <em>Hidden</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getHidden()
	 * @generated
	 * @ordered
	 */
	protected static final Boolean HIDDEN_EDEFAULT = null;

	/**
	 * The cached value of the '{@link #getHidden() <em>Hidden</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getHidden()
	 * @generated
	 * @ordered
	 */
	protected Boolean hidden = HIDDEN_EDEFAULT;

	/**
	 * The cached value of the '{@link #getFilters() <em>Filters</em>}' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getFilters()
	 * @generated
	 * @ordered
	 */
	protected EList<FilterSettings> filters;

	/**
	 * The cached value of the '{@link #getActions() <em>Actions</em>}' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getActions()
	 * @generated
	 * @ordered
	 */
	protected EList<ActionSettings> actions;

	/**
	 * The default value of the '{@link #getGroupReferences() <em>Group References</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getGroupReferences()
	 * @generated
	 * @ordered
	 */
	protected static final Boolean GROUP_REFERENCES_EDEFAULT = null;

	/**
	 * The cached value of the '{@link #getGroupReferences() <em>Group References</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getGroupReferences()
	 * @generated
	 * @ordered
	 */
	protected Boolean groupReferences = GROUP_REFERENCES_EDEFAULT;

	/**
	 * The cached value of the '{@link #getNavigator() <em>Navigator</em>}' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getNavigator()
	 * @generated
	 * @ordered
	 */
	protected EList<NavigatorTab> navigator;

	/**
	 * The cached value of the '{@link #getColumns() <em>Columns</em>}' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getColumns()
	 * @generated
	 * @ordered
	 */
	protected EList<Column> columns;

	/**
	 * The cached value of the '{@link #getTreeColumns() <em>Tree Columns</em>}' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getTreeColumns()
	 * @generated
	 * @ordered
	 */
	protected EList<Column> treeColumns;

	/**
	 * The cached value of the '{@link #getWizard() <em>Wizard</em>}' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getWizard()
	 * @generated
	 * @ordered
	 */
	protected EList<WizardPage> wizard;

	/**
	 * The cached value of the '{@link #getForm() <em>Form</em>}' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getForm()
	 * @generated
	 * @ordered
	 */
	protected EList<WizardPage> form;

	/**
	 * The cached value of the '{@link #getDiagrams() <em>Diagrams</em>}' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getDiagrams()
	 * @generated
	 * @ordered
	 */
	protected EList<DiagramSettings> diagrams;

	/**
	 * The cached value of the '{@link #getFeatures() <em>Features</em>}' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getFeatures()
	 * @generated
	 * @ordered
	 */
	protected EList<FeatureSettings> features;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	protected ClassSettingsImpl() {
		super();
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	protected EClass eStaticClass() {
		return VernacularPackage.Literals.CLASS_SETTINGS;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public String getName() {
		return name;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setName(String newName) {
		String oldName = name;
		name = newName;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, VernacularPackage.CLASS_SETTINGS__NAME, oldName, name));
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
			eNotify(new ENotificationImpl(this, Notification.SET, VernacularPackage.CLASS_SETTINGS__LABEL, oldLabel, label));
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
			eNotify(new ENotificationImpl(this, Notification.SET, VernacularPackage.CLASS_SETTINGS__TOOLTIP, oldTooltip, tooltip));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public String getImage() {
		return image;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setImage(String newImage) {
		String oldImage = image;
		image = newImage;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, VernacularPackage.CLASS_SETTINGS__IMAGE, oldImage, image));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EList<DecoratorSettings> getDecorators() {
		if (decorators == null) {
			decorators = new EObjectContainmentEList<DecoratorSettings>(DecoratorSettings.class, this, VernacularPackage.CLASS_SETTINGS__DECORATORS);
		}
		return decorators;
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
			eNotify(new ENotificationImpl(this, Notification.SET, VernacularPackage.CLASS_SETTINGS__DISPLAY_NAME, oldDisplayName, displayName));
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
			eNotify(new ENotificationImpl(this, Notification.SET, VernacularPackage.CLASS_SETTINGS__PLURAL_NAME, oldPluralName, pluralName));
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
			eNotify(new ENotificationImpl(this, Notification.SET, VernacularPackage.CLASS_SETTINGS__DESCRIPTION, oldDescription, description));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public Boolean getHidden() {
		return hidden;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setHidden(Boolean newHidden) {
		Boolean oldHidden = hidden;
		hidden = newHidden;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, VernacularPackage.CLASS_SETTINGS__HIDDEN, oldHidden, hidden));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EList<FilterSettings> getFilters() {
		if (filters == null) {
			filters = new EObjectContainmentEList<FilterSettings>(FilterSettings.class, this, VernacularPackage.CLASS_SETTINGS__FILTERS);
		}
		return filters;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EList<ActionSettings> getActions() {
		if (actions == null) {
			actions = new EObjectContainmentEList<ActionSettings>(ActionSettings.class, this, VernacularPackage.CLASS_SETTINGS__ACTIONS);
		}
		return actions;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public Boolean getGroupReferences() {
		return groupReferences;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setGroupReferences(Boolean newGroupReferences) {
		Boolean oldGroupReferences = groupReferences;
		groupReferences = newGroupReferences;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, VernacularPackage.CLASS_SETTINGS__GROUP_REFERENCES, oldGroupReferences, groupReferences));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EList<NavigatorTab> getNavigator() {
		if (navigator == null) {
			navigator = new EObjectContainmentEList<NavigatorTab>(NavigatorTab.class, this, VernacularPackage.CLASS_SETTINGS__NAVIGATOR);
		}
		return navigator;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EList<Column> getColumns() {
		if (columns == null) {
			columns = new EObjectContainmentEList<Column>(Column.class, this, VernacularPackage.CLASS_SETTINGS__COLUMNS);
		}
		return columns;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EList<Column> getTreeColumns() {
		if (treeColumns == null) {
			treeColumns = new EObjectContainmentEList<Column>(Column.class, this, VernacularPackage.CLASS_SETTINGS__TREE_COLUMNS);
		}
		return treeColumns;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EList<WizardPage> getWizard() {
		if (wizard == null) {
			wizard = new EObjectContainmentEList<WizardPage>(WizardPage.class, this, VernacularPackage.CLASS_SETTINGS__WIZARD);
		}
		return wizard;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EList<WizardPage> getForm() {
		if (form == null) {
			form = new EObjectContainmentEList<WizardPage>(WizardPage.class, this, VernacularPackage.CLASS_SETTINGS__FORM);
		}
		return form;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EList<DiagramSettings> getDiagrams() {
		if (diagrams == null) {
			diagrams = new EObjectContainmentEList<DiagramSettings>(DiagramSettings.class, this, VernacularPackage.CLASS_SETTINGS__DIAGRAMS);
		}
		return diagrams;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EList<FeatureSettings> getFeatures() {
		if (features == null) {
			features = new EObjectContainmentEList<FeatureSettings>(FeatureSettings.class, this, VernacularPackage.CLASS_SETTINGS__FEATURES);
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
			case VernacularPackage.CLASS_SETTINGS__DECORATORS:
				return ((InternalEList<?>)getDecorators()).basicRemove(otherEnd, msgs);
			case VernacularPackage.CLASS_SETTINGS__FILTERS:
				return ((InternalEList<?>)getFilters()).basicRemove(otherEnd, msgs);
			case VernacularPackage.CLASS_SETTINGS__ACTIONS:
				return ((InternalEList<?>)getActions()).basicRemove(otherEnd, msgs);
			case VernacularPackage.CLASS_SETTINGS__NAVIGATOR:
				return ((InternalEList<?>)getNavigator()).basicRemove(otherEnd, msgs);
			case VernacularPackage.CLASS_SETTINGS__COLUMNS:
				return ((InternalEList<?>)getColumns()).basicRemove(otherEnd, msgs);
			case VernacularPackage.CLASS_SETTINGS__TREE_COLUMNS:
				return ((InternalEList<?>)getTreeColumns()).basicRemove(otherEnd, msgs);
			case VernacularPackage.CLASS_SETTINGS__WIZARD:
				return ((InternalEList<?>)getWizard()).basicRemove(otherEnd, msgs);
			case VernacularPackage.CLASS_SETTINGS__FORM:
				return ((InternalEList<?>)getForm()).basicRemove(otherEnd, msgs);
			case VernacularPackage.CLASS_SETTINGS__DIAGRAMS:
				return ((InternalEList<?>)getDiagrams()).basicRemove(otherEnd, msgs);
			case VernacularPackage.CLASS_SETTINGS__FEATURES:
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
			case VernacularPackage.CLASS_SETTINGS__NAME:
				return getName();
			case VernacularPackage.CLASS_SETTINGS__LABEL:
				return getLabel();
			case VernacularPackage.CLASS_SETTINGS__TOOLTIP:
				return getTooltip();
			case VernacularPackage.CLASS_SETTINGS__IMAGE:
				return getImage();
			case VernacularPackage.CLASS_SETTINGS__DECORATORS:
				return getDecorators();
			case VernacularPackage.CLASS_SETTINGS__DISPLAY_NAME:
				return getDisplayName();
			case VernacularPackage.CLASS_SETTINGS__PLURAL_NAME:
				return getPluralName();
			case VernacularPackage.CLASS_SETTINGS__DESCRIPTION:
				return getDescription();
			case VernacularPackage.CLASS_SETTINGS__HIDDEN:
				return getHidden();
			case VernacularPackage.CLASS_SETTINGS__FILTERS:
				return getFilters();
			case VernacularPackage.CLASS_SETTINGS__ACTIONS:
				return getActions();
			case VernacularPackage.CLASS_SETTINGS__GROUP_REFERENCES:
				return getGroupReferences();
			case VernacularPackage.CLASS_SETTINGS__NAVIGATOR:
				return getNavigator();
			case VernacularPackage.CLASS_SETTINGS__COLUMNS:
				return getColumns();
			case VernacularPackage.CLASS_SETTINGS__TREE_COLUMNS:
				return getTreeColumns();
			case VernacularPackage.CLASS_SETTINGS__WIZARD:
				return getWizard();
			case VernacularPackage.CLASS_SETTINGS__FORM:
				return getForm();
			case VernacularPackage.CLASS_SETTINGS__DIAGRAMS:
				return getDiagrams();
			case VernacularPackage.CLASS_SETTINGS__FEATURES:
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
			case VernacularPackage.CLASS_SETTINGS__NAME:
				setName((String)newValue);
				return;
			case VernacularPackage.CLASS_SETTINGS__LABEL:
				setLabel((String)newValue);
				return;
			case VernacularPackage.CLASS_SETTINGS__TOOLTIP:
				setTooltip((String)newValue);
				return;
			case VernacularPackage.CLASS_SETTINGS__IMAGE:
				setImage((String)newValue);
				return;
			case VernacularPackage.CLASS_SETTINGS__DECORATORS:
				getDecorators().clear();
				getDecorators().addAll((Collection<? extends DecoratorSettings>)newValue);
				return;
			case VernacularPackage.CLASS_SETTINGS__DISPLAY_NAME:
				setDisplayName((String)newValue);
				return;
			case VernacularPackage.CLASS_SETTINGS__PLURAL_NAME:
				setPluralName((String)newValue);
				return;
			case VernacularPackage.CLASS_SETTINGS__DESCRIPTION:
				setDescription((String)newValue);
				return;
			case VernacularPackage.CLASS_SETTINGS__HIDDEN:
				setHidden((Boolean)newValue);
				return;
			case VernacularPackage.CLASS_SETTINGS__FILTERS:
				getFilters().clear();
				getFilters().addAll((Collection<? extends FilterSettings>)newValue);
				return;
			case VernacularPackage.CLASS_SETTINGS__ACTIONS:
				getActions().clear();
				getActions().addAll((Collection<? extends ActionSettings>)newValue);
				return;
			case VernacularPackage.CLASS_SETTINGS__GROUP_REFERENCES:
				setGroupReferences((Boolean)newValue);
				return;
			case VernacularPackage.CLASS_SETTINGS__NAVIGATOR:
				getNavigator().clear();
				getNavigator().addAll((Collection<? extends NavigatorTab>)newValue);
				return;
			case VernacularPackage.CLASS_SETTINGS__COLUMNS:
				getColumns().clear();
				getColumns().addAll((Collection<? extends Column>)newValue);
				return;
			case VernacularPackage.CLASS_SETTINGS__TREE_COLUMNS:
				getTreeColumns().clear();
				getTreeColumns().addAll((Collection<? extends Column>)newValue);
				return;
			case VernacularPackage.CLASS_SETTINGS__WIZARD:
				getWizard().clear();
				getWizard().addAll((Collection<? extends WizardPage>)newValue);
				return;
			case VernacularPackage.CLASS_SETTINGS__FORM:
				getForm().clear();
				getForm().addAll((Collection<? extends WizardPage>)newValue);
				return;
			case VernacularPackage.CLASS_SETTINGS__DIAGRAMS:
				getDiagrams().clear();
				getDiagrams().addAll((Collection<? extends DiagramSettings>)newValue);
				return;
			case VernacularPackage.CLASS_SETTINGS__FEATURES:
				getFeatures().clear();
				getFeatures().addAll((Collection<? extends FeatureSettings>)newValue);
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
			case VernacularPackage.CLASS_SETTINGS__NAME:
				setName(NAME_EDEFAULT);
				return;
			case VernacularPackage.CLASS_SETTINGS__LABEL:
				setLabel(LABEL_EDEFAULT);
				return;
			case VernacularPackage.CLASS_SETTINGS__TOOLTIP:
				setTooltip(TOOLTIP_EDEFAULT);
				return;
			case VernacularPackage.CLASS_SETTINGS__IMAGE:
				setImage(IMAGE_EDEFAULT);
				return;
			case VernacularPackage.CLASS_SETTINGS__DECORATORS:
				getDecorators().clear();
				return;
			case VernacularPackage.CLASS_SETTINGS__DISPLAY_NAME:
				setDisplayName(DISPLAY_NAME_EDEFAULT);
				return;
			case VernacularPackage.CLASS_SETTINGS__PLURAL_NAME:
				setPluralName(PLURAL_NAME_EDEFAULT);
				return;
			case VernacularPackage.CLASS_SETTINGS__DESCRIPTION:
				setDescription(DESCRIPTION_EDEFAULT);
				return;
			case VernacularPackage.CLASS_SETTINGS__HIDDEN:
				setHidden(HIDDEN_EDEFAULT);
				return;
			case VernacularPackage.CLASS_SETTINGS__FILTERS:
				getFilters().clear();
				return;
			case VernacularPackage.CLASS_SETTINGS__ACTIONS:
				getActions().clear();
				return;
			case VernacularPackage.CLASS_SETTINGS__GROUP_REFERENCES:
				setGroupReferences(GROUP_REFERENCES_EDEFAULT);
				return;
			case VernacularPackage.CLASS_SETTINGS__NAVIGATOR:
				getNavigator().clear();
				return;
			case VernacularPackage.CLASS_SETTINGS__COLUMNS:
				getColumns().clear();
				return;
			case VernacularPackage.CLASS_SETTINGS__TREE_COLUMNS:
				getTreeColumns().clear();
				return;
			case VernacularPackage.CLASS_SETTINGS__WIZARD:
				getWizard().clear();
				return;
			case VernacularPackage.CLASS_SETTINGS__FORM:
				getForm().clear();
				return;
			case VernacularPackage.CLASS_SETTINGS__DIAGRAMS:
				getDiagrams().clear();
				return;
			case VernacularPackage.CLASS_SETTINGS__FEATURES:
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
			case VernacularPackage.CLASS_SETTINGS__NAME:
				return NAME_EDEFAULT == null ? name != null : !NAME_EDEFAULT.equals(name);
			case VernacularPackage.CLASS_SETTINGS__LABEL:
				return LABEL_EDEFAULT == null ? label != null : !LABEL_EDEFAULT.equals(label);
			case VernacularPackage.CLASS_SETTINGS__TOOLTIP:
				return TOOLTIP_EDEFAULT == null ? tooltip != null : !TOOLTIP_EDEFAULT.equals(tooltip);
			case VernacularPackage.CLASS_SETTINGS__IMAGE:
				return IMAGE_EDEFAULT == null ? image != null : !IMAGE_EDEFAULT.equals(image);
			case VernacularPackage.CLASS_SETTINGS__DECORATORS:
				return decorators != null && !decorators.isEmpty();
			case VernacularPackage.CLASS_SETTINGS__DISPLAY_NAME:
				return DISPLAY_NAME_EDEFAULT == null ? displayName != null : !DISPLAY_NAME_EDEFAULT.equals(displayName);
			case VernacularPackage.CLASS_SETTINGS__PLURAL_NAME:
				return PLURAL_NAME_EDEFAULT == null ? pluralName != null : !PLURAL_NAME_EDEFAULT.equals(pluralName);
			case VernacularPackage.CLASS_SETTINGS__DESCRIPTION:
				return DESCRIPTION_EDEFAULT == null ? description != null : !DESCRIPTION_EDEFAULT.equals(description);
			case VernacularPackage.CLASS_SETTINGS__HIDDEN:
				return HIDDEN_EDEFAULT == null ? hidden != null : !HIDDEN_EDEFAULT.equals(hidden);
			case VernacularPackage.CLASS_SETTINGS__FILTERS:
				return filters != null && !filters.isEmpty();
			case VernacularPackage.CLASS_SETTINGS__ACTIONS:
				return actions != null && !actions.isEmpty();
			case VernacularPackage.CLASS_SETTINGS__GROUP_REFERENCES:
				return GROUP_REFERENCES_EDEFAULT == null ? groupReferences != null : !GROUP_REFERENCES_EDEFAULT.equals(groupReferences);
			case VernacularPackage.CLASS_SETTINGS__NAVIGATOR:
				return navigator != null && !navigator.isEmpty();
			case VernacularPackage.CLASS_SETTINGS__COLUMNS:
				return columns != null && !columns.isEmpty();
			case VernacularPackage.CLASS_SETTINGS__TREE_COLUMNS:
				return treeColumns != null && !treeColumns.isEmpty();
			case VernacularPackage.CLASS_SETTINGS__WIZARD:
				return wizard != null && !wizard.isEmpty();
			case VernacularPackage.CLASS_SETTINGS__FORM:
				return form != null && !form.isEmpty();
			case VernacularPackage.CLASS_SETTINGS__DIAGRAMS:
				return diagrams != null && !diagrams.isEmpty();
			case VernacularPackage.CLASS_SETTINGS__FEATURES:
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
		result.append(" (name: ");
		result.append(name);
		result.append(", label: ");
		result.append(label);
		result.append(", tooltip: ");
		result.append(tooltip);
		result.append(", image: ");
		result.append(image);
		result.append(", displayName: ");
		result.append(displayName);
		result.append(", pluralName: ");
		result.append(pluralName);
		result.append(", description: ");
		result.append(description);
		result.append(", hidden: ");
		result.append(hidden);
		result.append(", groupReferences: ");
		result.append(groupReferences);
		result.append(')');
		return result.toString();
	}

} //ClassSettingsImpl

/**
 * Copyright (c) 2026 Vernacular contributors.
 * 
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0.
 * 
 * SPDX-License-Identifier: EPL-2.0
 */
package org.vernacular.model.impl;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EDataType;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;

import org.eclipse.emf.ecore.impl.EFactoryImpl;

import org.eclipse.emf.ecore.plugin.EcorePlugin;

import org.vernacular.model.*;

/**
 * <!-- begin-user-doc -->
 * An implementation of the model <b>Factory</b>.
 * <!-- end-user-doc -->
 * @generated
 */
public class VernacularFactoryImpl extends EFactoryImpl implements VernacularFactory {
	/**
	 * Creates the default factory implementation.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	public static VernacularFactory init() {
		try {
			VernacularFactory theVernacularFactory = (VernacularFactory)EPackage.Registry.INSTANCE.getEFactory(VernacularPackage.eNS_URI);
			if (theVernacularFactory != null) {
				return theVernacularFactory;
			}
		}
		catch (Exception exception) {
			EcorePlugin.INSTANCE.log(exception);
		}
		return new VernacularFactoryImpl();
	}

	/**
	 * Creates an instance of the factory.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	public VernacularFactoryImpl() {
		super();
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EObject create(EClass eClass) {
		switch (eClass.getClassifierID()) {
			case VernacularPackage.VERNACULAR_MODEL: return createVernacularModel();
			case VernacularPackage.CLASS_SETTINGS: return createClassSettings();
			case VernacularPackage.DECORATOR_SETTINGS: return createDecoratorSettings();
			case VernacularPackage.ACTION_SETTINGS: return createActionSettings();
			case VernacularPackage.FILTER_SETTINGS: return createFilterSettings();
			case VernacularPackage.NAVIGATOR_TAB: return createNavigatorTab();
			case VernacularPackage.LABEL_COLUMN: return createLabelColumn();
			case VernacularPackage.FEATURE_COLUMN: return createFeatureColumn();
			case VernacularPackage.WIZARD_PAGE: return createWizardPage();
			case VernacularPackage.SECTION: return createSection();
			case VernacularPackage.FIELD: return createField();
			case VernacularPackage.FEATURE_SETTINGS: return createFeatureSettings();
			case VernacularPackage.GROUPING: return createGrouping();
			case VernacularPackage.NO_PARTITIONS: return createNoPartitions();
			case VernacularPackage.FIXED_SIZE_PARTITIONS: return createFixedSizePartitions();
			case VernacularPackage.CLASSIFIED_PARTITIONS: return createClassifiedPartitions();
			case VernacularPackage.ENUM_SETTINGS: return createEnumSettings();
			case VernacularPackage.LITERAL_SETTINGS: return createLiteralSettings();
			case VernacularPackage.PREFERENCE_SETTINGS: return createPreferenceSettings();
			default:
				throw new IllegalArgumentException("The class '" + eClass.getName() + "' is not a valid classifier");
		}
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public Object createFromString(EDataType eDataType, String initialValue) {
		switch (eDataType.getClassifierID()) {
			case VernacularPackage.CORNER:
				return createCornerFromString(eDataType, initialValue);
			case VernacularPackage.PREFERENCE_KIND:
				return createPreferenceKindFromString(eDataType, initialValue);
			default:
				throw new IllegalArgumentException("The datatype '" + eDataType.getName() + "' is not a valid classifier");
		}
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public String convertToString(EDataType eDataType, Object instanceValue) {
		switch (eDataType.getClassifierID()) {
			case VernacularPackage.CORNER:
				return convertCornerToString(eDataType, instanceValue);
			case VernacularPackage.PREFERENCE_KIND:
				return convertPreferenceKindToString(eDataType, instanceValue);
			default:
				throw new IllegalArgumentException("The datatype '" + eDataType.getName() + "' is not a valid classifier");
		}
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public VernacularModel createVernacularModel() {
		VernacularModelImpl vernacularModel = new VernacularModelImpl();
		return vernacularModel;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public ClassSettings createClassSettings() {
		ClassSettingsImpl classSettings = new ClassSettingsImpl();
		return classSettings;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public DecoratorSettings createDecoratorSettings() {
		DecoratorSettingsImpl decoratorSettings = new DecoratorSettingsImpl();
		return decoratorSettings;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public ActionSettings createActionSettings() {
		ActionSettingsImpl actionSettings = new ActionSettingsImpl();
		return actionSettings;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public FilterSettings createFilterSettings() {
		FilterSettingsImpl filterSettings = new FilterSettingsImpl();
		return filterSettings;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public NavigatorTab createNavigatorTab() {
		NavigatorTabImpl navigatorTab = new NavigatorTabImpl();
		return navigatorTab;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public LabelColumn createLabelColumn() {
		LabelColumnImpl labelColumn = new LabelColumnImpl();
		return labelColumn;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public FeatureColumn createFeatureColumn() {
		FeatureColumnImpl featureColumn = new FeatureColumnImpl();
		return featureColumn;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public WizardPage createWizardPage() {
		WizardPageImpl wizardPage = new WizardPageImpl();
		return wizardPage;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public Section createSection() {
		SectionImpl section = new SectionImpl();
		return section;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public Field createField() {
		FieldImpl field = new FieldImpl();
		return field;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public FeatureSettings createFeatureSettings() {
		FeatureSettingsImpl featureSettings = new FeatureSettingsImpl();
		return featureSettings;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public Grouping createGrouping() {
		GroupingImpl grouping = new GroupingImpl();
		return grouping;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public NoPartitions createNoPartitions() {
		NoPartitionsImpl noPartitions = new NoPartitionsImpl();
		return noPartitions;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public FixedSizePartitions createFixedSizePartitions() {
		FixedSizePartitionsImpl fixedSizePartitions = new FixedSizePartitionsImpl();
		return fixedSizePartitions;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public ClassifiedPartitions createClassifiedPartitions() {
		ClassifiedPartitionsImpl classifiedPartitions = new ClassifiedPartitionsImpl();
		return classifiedPartitions;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EnumSettings createEnumSettings() {
		EnumSettingsImpl enumSettings = new EnumSettingsImpl();
		return enumSettings;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public LiteralSettings createLiteralSettings() {
		LiteralSettingsImpl literalSettings = new LiteralSettingsImpl();
		return literalSettings;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public PreferenceSettings createPreferenceSettings() {
		PreferenceSettingsImpl preferenceSettings = new PreferenceSettingsImpl();
		return preferenceSettings;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	public Corner createCornerFromString(EDataType eDataType, String initialValue) {
		Corner result = Corner.get(initialValue);
		if (result == null) throw new IllegalArgumentException("The value '" + initialValue + "' is not a valid enumerator of '" + eDataType.getName() + "'");
		return result;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	public String convertCornerToString(EDataType eDataType, Object instanceValue) {
		return instanceValue == null ? null : instanceValue.toString();
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	public PreferenceKind createPreferenceKindFromString(EDataType eDataType, String initialValue) {
		PreferenceKind result = PreferenceKind.get(initialValue);
		if (result == null) throw new IllegalArgumentException("The value '" + initialValue + "' is not a valid enumerator of '" + eDataType.getName() + "'");
		return result;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	public String convertPreferenceKindToString(EDataType eDataType, Object instanceValue) {
		return instanceValue == null ? null : instanceValue.toString();
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public VernacularPackage getVernacularPackage() {
		return (VernacularPackage)getEPackage();
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @deprecated
	 * @generated
	 */
	@Deprecated
	public static VernacularPackage getPackage() {
		return VernacularPackage.eINSTANCE;
	}

} //VernacularFactoryImpl

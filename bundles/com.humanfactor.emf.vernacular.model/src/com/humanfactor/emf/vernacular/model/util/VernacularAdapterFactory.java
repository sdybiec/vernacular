/**
 * Copyright (c) 2026 Vernacular contributors.
 * 
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0.
 * 
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.model.util;

import org.eclipse.emf.common.notify.Adapter;
import org.eclipse.emf.common.notify.Notifier;

import org.eclipse.emf.common.notify.impl.AdapterFactoryImpl;

import org.eclipse.emf.ecore.EObject;

import com.humanfactor.emf.vernacular.model.*;

/**
 * <!-- begin-user-doc -->
 * The <b>Adapter Factory</b> for the model.
 * It provides an adapter <code>createXXX</code> method for each class of the model.
 * <!-- end-user-doc -->
 * @see com.humanfactor.emf.vernacular.model.VernacularPackage
 * @generated
 */
public class VernacularAdapterFactory extends AdapterFactoryImpl {
	/**
	 * The cached model package.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	protected static VernacularPackage modelPackage;

	/**
	 * Creates an instance of the adapter factory.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	public VernacularAdapterFactory() {
		if (modelPackage == null) {
			modelPackage = VernacularPackage.eINSTANCE;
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
	protected VernacularSwitch<Adapter> modelSwitch =
		new VernacularSwitch<Adapter>() {
			@Override
			public Adapter caseVernacularModel(VernacularModel object) {
				return createVernacularModelAdapter();
			}
			@Override
			public Adapter caseClassEntry(ClassEntry object) {
				return createClassEntryAdapter();
			}
			@Override
			public Adapter caseFeatureEntry(FeatureEntry object) {
				return createFeatureEntryAdapter();
			}
			@Override
			public Adapter caseClassLanguage(ClassLanguage object) {
				return createClassLanguageAdapter();
			}
			@Override
			public Adapter caseFeatureLanguage(FeatureLanguage object) {
				return createFeatureLanguageAdapter();
			}
			@Override
			public Adapter caseClassIcons(ClassIcons object) {
				return createClassIconsAdapter();
			}
			@Override
			public Adapter caseFeatureIcons(FeatureIcons object) {
				return createFeatureIconsAdapter();
			}
			@Override
			public Adapter caseClassNavigation(ClassNavigation object) {
				return createClassNavigationAdapter();
			}
			@Override
			public Adapter caseFeatureNavigation(FeatureNavigation object) {
				return createFeatureNavigationAdapter();
			}
			@Override
			public Adapter caseClassForms(ClassForms object) {
				return createClassFormsAdapter();
			}
			@Override
			public Adapter caseFeatureForms(FeatureForms object) {
				return createFeatureFormsAdapter();
			}
			@Override
			public Adapter caseClassTables(ClassTables object) {
				return createClassTablesAdapter();
			}
			@Override
			public Adapter caseClassDiagrams(ClassDiagrams object) {
				return createClassDiagramsAdapter();
			}
			@Override
			public Adapter caseClassActions(ClassActions object) {
				return createClassActionsAdapter();
			}
			@Override
			public Adapter caseClassPrivacy(ClassPrivacy object) {
				return createClassPrivacyAdapter();
			}
			@Override
			public Adapter caseFeaturePrivacy(FeaturePrivacy object) {
				return createFeaturePrivacyAdapter();
			}
			@Override
			public Adapter caseDecoratorSettings(DecoratorSettings object) {
				return createDecoratorSettingsAdapter();
			}
			@Override
			public Adapter caseActionSettings(ActionSettings object) {
				return createActionSettingsAdapter();
			}
			@Override
			public Adapter caseFilterSettings(FilterSettings object) {
				return createFilterSettingsAdapter();
			}
			@Override
			public Adapter caseNavigatorTab(NavigatorTab object) {
				return createNavigatorTabAdapter();
			}
			@Override
			public Adapter caseColumn(Column object) {
				return createColumnAdapter();
			}
			@Override
			public Adapter caseLabelColumn(LabelColumn object) {
				return createLabelColumnAdapter();
			}
			@Override
			public Adapter caseFeatureColumn(FeatureColumn object) {
				return createFeatureColumnAdapter();
			}
			@Override
			public Adapter caseWizardPage(WizardPage object) {
				return createWizardPageAdapter();
			}
			@Override
			public Adapter caseSection(Section object) {
				return createSectionAdapter();
			}
			@Override
			public Adapter caseField(Field object) {
				return createFieldAdapter();
			}
			@Override
			public Adapter caseGrouping(Grouping object) {
				return createGroupingAdapter();
			}
			@Override
			public Adapter casePartitioning(Partitioning object) {
				return createPartitioningAdapter();
			}
			@Override
			public Adapter caseNoPartitions(NoPartitions object) {
				return createNoPartitionsAdapter();
			}
			@Override
			public Adapter caseFixedSizePartitions(FixedSizePartitions object) {
				return createFixedSizePartitionsAdapter();
			}
			@Override
			public Adapter caseClassifiedPartitions(ClassifiedPartitions object) {
				return createClassifiedPartitionsAdapter();
			}
			@Override
			public Adapter caseEnumLanguage(EnumLanguage object) {
				return createEnumLanguageAdapter();
			}
			@Override
			public Adapter caseLiteralLanguage(LiteralLanguage object) {
				return createLiteralLanguageAdapter();
			}
			@Override
			public Adapter casePreferenceSettings(PreferenceSettings object) {
				return createPreferenceSettingsAdapter();
			}
			@Override
			public Adapter caseDiagramSettings(DiagramSettings object) {
				return createDiagramSettingsAdapter();
			}
			@Override
			public Adapter caseNodeSettings(NodeSettings object) {
				return createNodeSettingsAdapter();
			}
			@Override
			public Adapter caseEdgeSettings(EdgeSettings object) {
				return createEdgeSettingsAdapter();
			}
			@Override
			public Adapter caseStyleSettings(StyleSettings object) {
				return createStyleSettingsAdapter();
			}
			@Override
			public Adapter casePalette(Palette object) {
				return createPaletteAdapter();
			}
			@Override
			public Adapter casePaletteColor(PaletteColor object) {
				return createPaletteColorAdapter();
			}
			@Override
			public Adapter caseIconDesign(IconDesign object) {
				return createIconDesignAdapter();
			}
			@Override
			public Adapter caseLibraryIcon(LibraryIcon object) {
				return createLibraryIconAdapter();
			}
			@Override
			public Adapter caseShapeDesign(ShapeDesign object) {
				return createShapeDesignAdapter();
			}
			@Override
			public Adapter caseFigureDesign(FigureDesign object) {
				return createFigureDesignAdapter();
			}
			@Override
			public Adapter caseBadgeDesign(BadgeDesign object) {
				return createBadgeDesignAdapter();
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
	 * Creates a new adapter for an object of class '{@link com.humanfactor.emf.vernacular.model.VernacularModel <em>Model</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see com.humanfactor.emf.vernacular.model.VernacularModel
	 * @generated
	 */
	public Adapter createVernacularModelAdapter() {
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link com.humanfactor.emf.vernacular.model.ClassEntry <em>Class Entry</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see com.humanfactor.emf.vernacular.model.ClassEntry
	 * @generated
	 */
	public Adapter createClassEntryAdapter() {
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link com.humanfactor.emf.vernacular.model.FeatureEntry <em>Feature Entry</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see com.humanfactor.emf.vernacular.model.FeatureEntry
	 * @generated
	 */
	public Adapter createFeatureEntryAdapter() {
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link com.humanfactor.emf.vernacular.model.ClassLanguage <em>Class Language</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see com.humanfactor.emf.vernacular.model.ClassLanguage
	 * @generated
	 */
	public Adapter createClassLanguageAdapter() {
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link com.humanfactor.emf.vernacular.model.FeatureLanguage <em>Feature Language</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see com.humanfactor.emf.vernacular.model.FeatureLanguage
	 * @generated
	 */
	public Adapter createFeatureLanguageAdapter() {
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link com.humanfactor.emf.vernacular.model.ClassIcons <em>Class Icons</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see com.humanfactor.emf.vernacular.model.ClassIcons
	 * @generated
	 */
	public Adapter createClassIconsAdapter() {
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link com.humanfactor.emf.vernacular.model.FeatureIcons <em>Feature Icons</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see com.humanfactor.emf.vernacular.model.FeatureIcons
	 * @generated
	 */
	public Adapter createFeatureIconsAdapter() {
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link com.humanfactor.emf.vernacular.model.ClassNavigation <em>Class Navigation</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see com.humanfactor.emf.vernacular.model.ClassNavigation
	 * @generated
	 */
	public Adapter createClassNavigationAdapter() {
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link com.humanfactor.emf.vernacular.model.FeatureNavigation <em>Feature Navigation</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see com.humanfactor.emf.vernacular.model.FeatureNavigation
	 * @generated
	 */
	public Adapter createFeatureNavigationAdapter() {
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link com.humanfactor.emf.vernacular.model.ClassForms <em>Class Forms</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see com.humanfactor.emf.vernacular.model.ClassForms
	 * @generated
	 */
	public Adapter createClassFormsAdapter() {
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link com.humanfactor.emf.vernacular.model.FeatureForms <em>Feature Forms</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see com.humanfactor.emf.vernacular.model.FeatureForms
	 * @generated
	 */
	public Adapter createFeatureFormsAdapter() {
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link com.humanfactor.emf.vernacular.model.ClassTables <em>Class Tables</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see com.humanfactor.emf.vernacular.model.ClassTables
	 * @generated
	 */
	public Adapter createClassTablesAdapter() {
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link com.humanfactor.emf.vernacular.model.ClassDiagrams <em>Class Diagrams</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see com.humanfactor.emf.vernacular.model.ClassDiagrams
	 * @generated
	 */
	public Adapter createClassDiagramsAdapter() {
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link com.humanfactor.emf.vernacular.model.ClassActions <em>Class Actions</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see com.humanfactor.emf.vernacular.model.ClassActions
	 * @generated
	 */
	public Adapter createClassActionsAdapter() {
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link com.humanfactor.emf.vernacular.model.ClassPrivacy <em>Class Privacy</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see com.humanfactor.emf.vernacular.model.ClassPrivacy
	 * @generated
	 */
	public Adapter createClassPrivacyAdapter() {
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link com.humanfactor.emf.vernacular.model.FeaturePrivacy <em>Feature Privacy</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see com.humanfactor.emf.vernacular.model.FeaturePrivacy
	 * @generated
	 */
	public Adapter createFeaturePrivacyAdapter() {
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link com.humanfactor.emf.vernacular.model.DecoratorSettings <em>Decorator Settings</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see com.humanfactor.emf.vernacular.model.DecoratorSettings
	 * @generated
	 */
	public Adapter createDecoratorSettingsAdapter() {
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link com.humanfactor.emf.vernacular.model.ActionSettings <em>Action Settings</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see com.humanfactor.emf.vernacular.model.ActionSettings
	 * @generated
	 */
	public Adapter createActionSettingsAdapter() {
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link com.humanfactor.emf.vernacular.model.FilterSettings <em>Filter Settings</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see com.humanfactor.emf.vernacular.model.FilterSettings
	 * @generated
	 */
	public Adapter createFilterSettingsAdapter() {
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link com.humanfactor.emf.vernacular.model.NavigatorTab <em>Navigator Tab</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see com.humanfactor.emf.vernacular.model.NavigatorTab
	 * @generated
	 */
	public Adapter createNavigatorTabAdapter() {
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link com.humanfactor.emf.vernacular.model.Column <em>Column</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see com.humanfactor.emf.vernacular.model.Column
	 * @generated
	 */
	public Adapter createColumnAdapter() {
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link com.humanfactor.emf.vernacular.model.LabelColumn <em>Label Column</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see com.humanfactor.emf.vernacular.model.LabelColumn
	 * @generated
	 */
	public Adapter createLabelColumnAdapter() {
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link com.humanfactor.emf.vernacular.model.FeatureColumn <em>Feature Column</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see com.humanfactor.emf.vernacular.model.FeatureColumn
	 * @generated
	 */
	public Adapter createFeatureColumnAdapter() {
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link com.humanfactor.emf.vernacular.model.WizardPage <em>Wizard Page</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see com.humanfactor.emf.vernacular.model.WizardPage
	 * @generated
	 */
	public Adapter createWizardPageAdapter() {
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link com.humanfactor.emf.vernacular.model.Section <em>Section</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see com.humanfactor.emf.vernacular.model.Section
	 * @generated
	 */
	public Adapter createSectionAdapter() {
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link com.humanfactor.emf.vernacular.model.Field <em>Field</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see com.humanfactor.emf.vernacular.model.Field
	 * @generated
	 */
	public Adapter createFieldAdapter() {
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link com.humanfactor.emf.vernacular.model.Grouping <em>Grouping</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see com.humanfactor.emf.vernacular.model.Grouping
	 * @generated
	 */
	public Adapter createGroupingAdapter() {
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link com.humanfactor.emf.vernacular.model.Partitioning <em>Partitioning</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see com.humanfactor.emf.vernacular.model.Partitioning
	 * @generated
	 */
	public Adapter createPartitioningAdapter() {
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link com.humanfactor.emf.vernacular.model.NoPartitions <em>No Partitions</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see com.humanfactor.emf.vernacular.model.NoPartitions
	 * @generated
	 */
	public Adapter createNoPartitionsAdapter() {
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link com.humanfactor.emf.vernacular.model.FixedSizePartitions <em>Fixed Size Partitions</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see com.humanfactor.emf.vernacular.model.FixedSizePartitions
	 * @generated
	 */
	public Adapter createFixedSizePartitionsAdapter() {
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link com.humanfactor.emf.vernacular.model.ClassifiedPartitions <em>Classified Partitions</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see com.humanfactor.emf.vernacular.model.ClassifiedPartitions
	 * @generated
	 */
	public Adapter createClassifiedPartitionsAdapter() {
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link com.humanfactor.emf.vernacular.model.EnumLanguage <em>Enum Language</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see com.humanfactor.emf.vernacular.model.EnumLanguage
	 * @generated
	 */
	public Adapter createEnumLanguageAdapter() {
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link com.humanfactor.emf.vernacular.model.LiteralLanguage <em>Literal Language</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see com.humanfactor.emf.vernacular.model.LiteralLanguage
	 * @generated
	 */
	public Adapter createLiteralLanguageAdapter() {
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link com.humanfactor.emf.vernacular.model.PreferenceSettings <em>Preference Settings</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see com.humanfactor.emf.vernacular.model.PreferenceSettings
	 * @generated
	 */
	public Adapter createPreferenceSettingsAdapter() {
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link com.humanfactor.emf.vernacular.model.DiagramSettings <em>Diagram Settings</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see com.humanfactor.emf.vernacular.model.DiagramSettings
	 * @generated
	 */
	public Adapter createDiagramSettingsAdapter() {
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link com.humanfactor.emf.vernacular.model.NodeSettings <em>Node Settings</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see com.humanfactor.emf.vernacular.model.NodeSettings
	 * @generated
	 */
	public Adapter createNodeSettingsAdapter() {
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link com.humanfactor.emf.vernacular.model.EdgeSettings <em>Edge Settings</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see com.humanfactor.emf.vernacular.model.EdgeSettings
	 * @generated
	 */
	public Adapter createEdgeSettingsAdapter() {
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link com.humanfactor.emf.vernacular.model.StyleSettings <em>Style Settings</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see com.humanfactor.emf.vernacular.model.StyleSettings
	 * @generated
	 */
	public Adapter createStyleSettingsAdapter() {
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link com.humanfactor.emf.vernacular.model.Palette <em>Palette</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see com.humanfactor.emf.vernacular.model.Palette
	 * @generated
	 */
	public Adapter createPaletteAdapter() {
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link com.humanfactor.emf.vernacular.model.PaletteColor <em>Palette Color</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see com.humanfactor.emf.vernacular.model.PaletteColor
	 * @generated
	 */
	public Adapter createPaletteColorAdapter() {
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link com.humanfactor.emf.vernacular.model.IconDesign <em>Icon Design</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see com.humanfactor.emf.vernacular.model.IconDesign
	 * @generated
	 */
	public Adapter createIconDesignAdapter() {
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link com.humanfactor.emf.vernacular.model.LibraryIcon <em>Library Icon</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see com.humanfactor.emf.vernacular.model.LibraryIcon
	 * @generated
	 */
	public Adapter createLibraryIconAdapter() {
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link com.humanfactor.emf.vernacular.model.ShapeDesign <em>Shape Design</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see com.humanfactor.emf.vernacular.model.ShapeDesign
	 * @generated
	 */
	public Adapter createShapeDesignAdapter() {
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link com.humanfactor.emf.vernacular.model.FigureDesign <em>Figure Design</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see com.humanfactor.emf.vernacular.model.FigureDesign
	 * @generated
	 */
	public Adapter createFigureDesignAdapter() {
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link com.humanfactor.emf.vernacular.model.BadgeDesign <em>Badge Design</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see com.humanfactor.emf.vernacular.model.BadgeDesign
	 * @generated
	 */
	public Adapter createBadgeDesignAdapter() {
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

} //VernacularAdapterFactory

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

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;

import org.eclipse.emf.ecore.impl.EPackageImpl;

import com.humanfactor.emf.vernacular.model.ActionSettings;
import com.humanfactor.emf.vernacular.model.ArrowStyle;
import com.humanfactor.emf.vernacular.model.BadgeDesign;
import com.humanfactor.emf.vernacular.model.ClassActions;
import com.humanfactor.emf.vernacular.model.ClassDiagrams;
import com.humanfactor.emf.vernacular.model.ClassEntry;
import com.humanfactor.emf.vernacular.model.ClassForms;
import com.humanfactor.emf.vernacular.model.ClassIcons;
import com.humanfactor.emf.vernacular.model.ClassLanguage;
import com.humanfactor.emf.vernacular.model.ClassNavigation;
import com.humanfactor.emf.vernacular.model.ClassPrivacy;
import com.humanfactor.emf.vernacular.model.ClassTables;
import com.humanfactor.emf.vernacular.model.ClassifiedPartitions;
import com.humanfactor.emf.vernacular.model.Column;
import com.humanfactor.emf.vernacular.model.ColumnAlignment;
import com.humanfactor.emf.vernacular.model.Corner;
import com.humanfactor.emf.vernacular.model.DecoratorSettings;
import com.humanfactor.emf.vernacular.model.DiagramLayout;
import com.humanfactor.emf.vernacular.model.DiagramSettings;
import com.humanfactor.emf.vernacular.model.EdgeSettings;
import com.humanfactor.emf.vernacular.model.EnumLanguage;
import com.humanfactor.emf.vernacular.model.FeatureColumn;
import com.humanfactor.emf.vernacular.model.FeatureEntry;
import com.humanfactor.emf.vernacular.model.FeatureForms;
import com.humanfactor.emf.vernacular.model.FeatureIcons;
import com.humanfactor.emf.vernacular.model.FeatureLanguage;
import com.humanfactor.emf.vernacular.model.FeatureNavigation;
import com.humanfactor.emf.vernacular.model.FeaturePrivacy;
import com.humanfactor.emf.vernacular.model.Field;
import com.humanfactor.emf.vernacular.model.FigureDesign;
import com.humanfactor.emf.vernacular.model.FigureFont;
import com.humanfactor.emf.vernacular.model.FilterSettings;
import com.humanfactor.emf.vernacular.model.FixedSizePartitions;
import com.humanfactor.emf.vernacular.model.Grouping;
import com.humanfactor.emf.vernacular.model.IconDesign;
import com.humanfactor.emf.vernacular.model.IconShape;
import com.humanfactor.emf.vernacular.model.LabelColumn;
import com.humanfactor.emf.vernacular.model.LibraryIcon;
import com.humanfactor.emf.vernacular.model.LineStyle;
import com.humanfactor.emf.vernacular.model.LiteralLanguage;
import com.humanfactor.emf.vernacular.model.NavigatorTab;
import com.humanfactor.emf.vernacular.model.NoPartitions;
import com.humanfactor.emf.vernacular.model.NodeSettings;
import com.humanfactor.emf.vernacular.model.NodeShape;
import com.humanfactor.emf.vernacular.model.Palette;
import com.humanfactor.emf.vernacular.model.PaletteColor;
import com.humanfactor.emf.vernacular.model.Partitioning;
import com.humanfactor.emf.vernacular.model.PreferenceKind;
import com.humanfactor.emf.vernacular.model.PreferenceSettings;
import com.humanfactor.emf.vernacular.model.Section;
import com.humanfactor.emf.vernacular.model.ShapeDesign;
import com.humanfactor.emf.vernacular.model.StyleSettings;
import com.humanfactor.emf.vernacular.model.VernacularFactory;
import com.humanfactor.emf.vernacular.model.VernacularModel;
import com.humanfactor.emf.vernacular.model.VernacularPackage;
import com.humanfactor.emf.vernacular.model.WizardPage;

/**
 * <!-- begin-user-doc -->
 * An implementation of the model <b>Package</b>.
 * <!-- end-user-doc -->
 * @generated
 */
public class VernacularPackageImpl extends EPackageImpl implements VernacularPackage {
	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass vernacularModelEClass = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass classEntryEClass = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass featureEntryEClass = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass classLanguageEClass = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass featureLanguageEClass = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass classIconsEClass = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass featureIconsEClass = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass classNavigationEClass = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass featureNavigationEClass = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass classFormsEClass = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass featureFormsEClass = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass classTablesEClass = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass classDiagramsEClass = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass classActionsEClass = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass classPrivacyEClass = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass featurePrivacyEClass = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass decoratorSettingsEClass = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass actionSettingsEClass = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass filterSettingsEClass = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass navigatorTabEClass = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass columnEClass = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass labelColumnEClass = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass featureColumnEClass = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass wizardPageEClass = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass sectionEClass = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass fieldEClass = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass groupingEClass = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass partitioningEClass = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass noPartitionsEClass = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass fixedSizePartitionsEClass = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass classifiedPartitionsEClass = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass enumLanguageEClass = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass literalLanguageEClass = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass preferenceSettingsEClass = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass diagramSettingsEClass = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass nodeSettingsEClass = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass edgeSettingsEClass = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass styleSettingsEClass = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass paletteEClass = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass paletteColorEClass = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass iconDesignEClass = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass libraryIconEClass = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass shapeDesignEClass = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass figureDesignEClass = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass badgeDesignEClass = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EEnum cornerEEnum = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EEnum columnAlignmentEEnum = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EEnum preferenceKindEEnum = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EEnum diagramLayoutEEnum = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EEnum nodeShapeEEnum = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EEnum lineStyleEEnum = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EEnum arrowStyleEEnum = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EEnum iconShapeEEnum = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EEnum figureFontEEnum = null;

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
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#eNS_URI
	 * @see #init()
	 * @generated
	 */
	private VernacularPackageImpl() {
		super(eNS_URI, VernacularFactory.eINSTANCE);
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
	 * <p>This method is used to initialize {@link VernacularPackage#eINSTANCE} when that field is accessed.
	 * Clients should not invoke it directly. Instead, they should simply access that field to obtain the package.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #eNS_URI
	 * @see #createPackageContents()
	 * @see #initializePackageContents()
	 * @generated
	 */
	public static VernacularPackage init() {
		if (isInited) return (VernacularPackage)EPackage.Registry.INSTANCE.getEPackage(VernacularPackage.eNS_URI);

		// Obtain or create and register package
		Object registeredVernacularPackage = EPackage.Registry.INSTANCE.get(eNS_URI);
		VernacularPackageImpl theVernacularPackage = registeredVernacularPackage instanceof VernacularPackageImpl ? (VernacularPackageImpl)registeredVernacularPackage : new VernacularPackageImpl();

		isInited = true;

		// Create package meta-data objects
		theVernacularPackage.createPackageContents();

		// Initialize created meta-data
		theVernacularPackage.initializePackageContents();

		// Mark meta-data to indicate it can't be changed
		theVernacularPackage.freeze();

		// Update the registry and return the package
		EPackage.Registry.INSTANCE.put(VernacularPackage.eNS_URI, theVernacularPackage);
		return theVernacularPackage;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getVernacularModel() {
		return vernacularModelEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getVernacularModel_PackageURI() {
		return (EAttribute)vernacularModelEClass.getEStructuralFeatures().get(0);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getVernacularModel_ModelVersion() {
		return (EAttribute)vernacularModelEClass.getEStructuralFeatures().get(1);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getVernacularModel_Language() {
		return (EReference)vernacularModelEClass.getEStructuralFeatures().get(2);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getVernacularModel_Enums() {
		return (EReference)vernacularModelEClass.getEStructuralFeatures().get(3);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getVernacularModel_Icons() {
		return (EReference)vernacularModelEClass.getEStructuralFeatures().get(4);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getVernacularModel_Navigation() {
		return (EReference)vernacularModelEClass.getEStructuralFeatures().get(5);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getVernacularModel_Forms() {
		return (EReference)vernacularModelEClass.getEStructuralFeatures().get(6);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getVernacularModel_Tables() {
		return (EReference)vernacularModelEClass.getEStructuralFeatures().get(7);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getVernacularModel_Diagrams() {
		return (EReference)vernacularModelEClass.getEStructuralFeatures().get(8);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getVernacularModel_Actions() {
		return (EReference)vernacularModelEClass.getEStructuralFeatures().get(9);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getVernacularModel_Privacy() {
		return (EReference)vernacularModelEClass.getEStructuralFeatures().get(10);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getVernacularModel_Preferences() {
		return (EReference)vernacularModelEClass.getEStructuralFeatures().get(11);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getVernacularModel_Palette() {
		return (EReference)vernacularModelEClass.getEStructuralFeatures().get(12);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getClassEntry() {
		return classEntryEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getClassEntry_Name() {
		return (EAttribute)classEntryEClass.getEStructuralFeatures().get(0);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getClassEntry_Target() {
		return (EReference)classEntryEClass.getEStructuralFeatures().get(1);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getFeatureEntry() {
		return featureEntryEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getFeatureEntry_Name() {
		return (EAttribute)featureEntryEClass.getEStructuralFeatures().get(0);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getFeatureEntry_Target() {
		return (EReference)featureEntryEClass.getEStructuralFeatures().get(1);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getClassLanguage() {
		return classLanguageEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getClassLanguage_Label() {
		return (EAttribute)classLanguageEClass.getEStructuralFeatures().get(0);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getClassLanguage_Tooltip() {
		return (EAttribute)classLanguageEClass.getEStructuralFeatures().get(1);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getClassLanguage_DisplayName() {
		return (EAttribute)classLanguageEClass.getEStructuralFeatures().get(2);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getClassLanguage_PluralName() {
		return (EAttribute)classLanguageEClass.getEStructuralFeatures().get(3);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getClassLanguage_Description() {
		return (EAttribute)classLanguageEClass.getEStructuralFeatures().get(4);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getClassLanguage_Features() {
		return (EReference)classLanguageEClass.getEStructuralFeatures().get(5);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getFeatureLanguage() {
		return featureLanguageEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getFeatureLanguage_DisplayName() {
		return (EAttribute)featureLanguageEClass.getEStructuralFeatures().get(0);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getFeatureLanguage_Description() {
		return (EAttribute)featureLanguageEClass.getEStructuralFeatures().get(1);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getClassIcons() {
		return classIconsEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getClassIcons_Image() {
		return (EAttribute)classIconsEClass.getEStructuralFeatures().get(0);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getClassIcons_Decorators() {
		return (EReference)classIconsEClass.getEStructuralFeatures().get(1);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getClassIcons_Icon() {
		return (EReference)classIconsEClass.getEStructuralFeatures().get(2);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getClassIcons_Features() {
		return (EReference)classIconsEClass.getEStructuralFeatures().get(3);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getFeatureIcons() {
		return featureIconsEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getFeatureIcons_Image() {
		return (EAttribute)featureIconsEClass.getEStructuralFeatures().get(0);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getFeatureIcons_Icon() {
		return (EReference)featureIconsEClass.getEStructuralFeatures().get(1);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getFeatureIcons_PartitionImage() {
		return (EAttribute)featureIconsEClass.getEStructuralFeatures().get(2);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getFeatureIcons_PartitionIcon() {
		return (EReference)featureIconsEClass.getEStructuralFeatures().get(3);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getFeatureIcons_Decorators() {
		return (EReference)featureIconsEClass.getEStructuralFeatures().get(4);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getClassNavigation() {
		return classNavigationEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getClassNavigation_Hidden() {
		return (EAttribute)classNavigationEClass.getEStructuralFeatures().get(0);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getClassNavigation_Filters() {
		return (EReference)classNavigationEClass.getEStructuralFeatures().get(1);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getClassNavigation_GroupReferences() {
		return (EAttribute)classNavigationEClass.getEStructuralFeatures().get(2);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getClassNavigation_Tabs() {
		return (EReference)classNavigationEClass.getEStructuralFeatures().get(3);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getClassNavigation_Features() {
		return (EReference)classNavigationEClass.getEStructuralFeatures().get(4);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getClassNavigation_ShowRoot() {
		return (EAttribute)classNavigationEClass.getEStructuralFeatures().get(5);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getClassNavigation_HideEmptyGroups() {
		return (EAttribute)classNavigationEClass.getEStructuralFeatures().get(6);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getFeatureNavigation() {
		return featureNavigationEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getFeatureNavigation_Grouping() {
		return (EReference)featureNavigationEClass.getEStructuralFeatures().get(0);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getFeatureNavigation_Partitioning() {
		return (EReference)featureNavigationEClass.getEStructuralFeatures().get(1);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getFeatureNavigation_Order() {
		return (EAttribute)featureNavigationEClass.getEStructuralFeatures().get(2);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getClassForms() {
		return classFormsEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getClassForms_Wizard() {
		return (EReference)classFormsEClass.getEStructuralFeatures().get(0);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getClassForms_Form() {
		return (EReference)classFormsEClass.getEStructuralFeatures().get(1);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getClassForms_Features() {
		return (EReference)classFormsEClass.getEStructuralFeatures().get(2);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getFeatureForms() {
		return featureFormsEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getFeatureForms_Editor() {
		return (EAttribute)featureFormsEClass.getEStructuralFeatures().get(0);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getFeatureForms_ReadOnlyWhen() {
		return (EAttribute)featureFormsEClass.getEStructuralFeatures().get(1);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getClassTables() {
		return classTablesEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getClassTables_Columns() {
		return (EReference)classTablesEClass.getEStructuralFeatures().get(0);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getClassTables_TreeColumns() {
		return (EReference)classTablesEClass.getEStructuralFeatures().get(1);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getClassDiagrams() {
		return classDiagramsEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getClassDiagrams_Diagrams() {
		return (EReference)classDiagramsEClass.getEStructuralFeatures().get(0);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getClassActions() {
		return classActionsEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getClassActions_Actions() {
		return (EReference)classActionsEClass.getEStructuralFeatures().get(0);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getClassPrivacy() {
		return classPrivacyEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getClassPrivacy_Features() {
		return (EReference)classPrivacyEClass.getEStructuralFeatures().get(0);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getFeaturePrivacy() {
		return featurePrivacyEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getFeaturePrivacy_Private() {
		return (EAttribute)featurePrivacyEClass.getEStructuralFeatures().get(0);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getDecoratorSettings() {
		return decoratorSettingsEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getDecoratorSettings_Condition() {
		return (EAttribute)decoratorSettingsEClass.getEStructuralFeatures().get(0);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getDecoratorSettings_Image() {
		return (EAttribute)decoratorSettingsEClass.getEStructuralFeatures().get(1);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getDecoratorSettings_Corner() {
		return (EAttribute)decoratorSettingsEClass.getEStructuralFeatures().get(2);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getDecoratorSettings_Priority() {
		return (EAttribute)decoratorSettingsEClass.getEStructuralFeatures().get(3);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getDecoratorSettings_Icon() {
		return (EReference)decoratorSettingsEClass.getEStructuralFeatures().get(4);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getActionSettings() {
		return actionSettingsEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getActionSettings_Id() {
		return (EAttribute)actionSettingsEClass.getEStructuralFeatures().get(0);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getActionSettings_Label() {
		return (EAttribute)actionSettingsEClass.getEStructuralFeatures().get(1);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getActionSettings_Values() {
		return (EAttribute)actionSettingsEClass.getEStructuralFeatures().get(2);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getActionSettings_Condition() {
		return (EAttribute)actionSettingsEClass.getEStructuralFeatures().get(3);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getActionSettings_Image() {
		return (EAttribute)actionSettingsEClass.getEStructuralFeatures().get(4);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getActionSettings_Icon() {
		return (EReference)actionSettingsEClass.getEStructuralFeatures().get(5);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getFilterSettings() {
		return filterSettingsEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getFilterSettings_Name() {
		return (EAttribute)filterSettingsEClass.getEStructuralFeatures().get(0);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getFilterSettings_Condition() {
		return (EAttribute)filterSettingsEClass.getEStructuralFeatures().get(1);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getFilterSettings_On() {
		return (EAttribute)filterSettingsEClass.getEStructuralFeatures().get(2);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getNavigatorTab() {
		return navigatorTabEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getNavigatorTab_Title() {
		return (EAttribute)navigatorTabEClass.getEStructuralFeatures().get(0);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getNavigatorTab_References() {
		return (EAttribute)navigatorTabEClass.getEStructuralFeatures().get(1);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getNavigatorTab_Targets() {
		return (EReference)navigatorTabEClass.getEStructuralFeatures().get(2);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getColumn() {
		return columnEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getColumn_Width() {
		return (EAttribute)columnEClass.getEStructuralFeatures().get(0);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getColumn_Alignment() {
		return (EAttribute)columnEClass.getEStructuralFeatures().get(1);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getLabelColumn() {
		return labelColumnEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getFeatureColumn() {
		return featureColumnEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getFeatureColumn_Feature() {
		return (EAttribute)featureColumnEClass.getEStructuralFeatures().get(0);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getFeatureColumn_Target() {
		return (EReference)featureColumnEClass.getEStructuralFeatures().get(1);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getWizardPage() {
		return wizardPageEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getWizardPage_Title() {
		return (EAttribute)wizardPageEClass.getEStructuralFeatures().get(0);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getWizardPage_Features() {
		return (EAttribute)wizardPageEClass.getEStructuralFeatures().get(1);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getWizardPage_Targets() {
		return (EReference)wizardPageEClass.getEStructuralFeatures().get(2);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getWizardPage_Sections() {
		return (EReference)wizardPageEClass.getEStructuralFeatures().get(3);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getWizardPage_Condition() {
		return (EAttribute)wizardPageEClass.getEStructuralFeatures().get(4);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getSection() {
		return sectionEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getSection_Title() {
		return (EAttribute)sectionEClass.getEStructuralFeatures().get(0);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getSection_Columns() {
		return (EAttribute)sectionEClass.getEStructuralFeatures().get(1);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getSection_Fields() {
		return (EReference)sectionEClass.getEStructuralFeatures().get(2);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getSection_Condition() {
		return (EAttribute)sectionEClass.getEStructuralFeatures().get(3);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getField() {
		return fieldEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getField_Feature() {
		return (EAttribute)fieldEClass.getEStructuralFeatures().get(0);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getField_Target() {
		return (EReference)fieldEClass.getEStructuralFeatures().get(1);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getField_Widget() {
		return (EAttribute)fieldEClass.getEStructuralFeatures().get(2);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getField_Label() {
		return (EAttribute)fieldEClass.getEStructuralFeatures().get(3);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getField_Help() {
		return (EAttribute)fieldEClass.getEStructuralFeatures().get(4);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getField_Condition() {
		return (EAttribute)fieldEClass.getEStructuralFeatures().get(5);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getField_EnabledWhen() {
		return (EAttribute)fieldEClass.getEStructuralFeatures().get(6);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getGrouping() {
		return groupingEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getGrouping_Grouped() {
		return (EAttribute)groupingEClass.getEStructuralFeatures().get(0);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getGrouping_Label() {
		return (EAttribute)groupingEClass.getEStructuralFeatures().get(1);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getPartitioning() {
		return partitioningEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getNoPartitions() {
		return noPartitionsEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getFixedSizePartitions() {
		return fixedSizePartitionsEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getFixedSizePartitions_Size() {
		return (EAttribute)fixedSizePartitionsEClass.getEStructuralFeatures().get(0);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getClassifiedPartitions() {
		return classifiedPartitionsEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getClassifiedPartitions_Classifier() {
		return (EAttribute)classifiedPartitionsEClass.getEStructuralFeatures().get(0);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getEnumLanguage() {
		return enumLanguageEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getEnumLanguage_Name() {
		return (EAttribute)enumLanguageEClass.getEStructuralFeatures().get(0);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getEnumLanguage_Target() {
		return (EReference)enumLanguageEClass.getEStructuralFeatures().get(1);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getEnumLanguage_Literals() {
		return (EReference)enumLanguageEClass.getEStructuralFeatures().get(2);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getLiteralLanguage() {
		return literalLanguageEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getLiteralLanguage_Name() {
		return (EAttribute)literalLanguageEClass.getEStructuralFeatures().get(0);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getLiteralLanguage_Target() {
		return (EReference)literalLanguageEClass.getEStructuralFeatures().get(1);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getLiteralLanguage_DisplayName() {
		return (EAttribute)literalLanguageEClass.getEStructuralFeatures().get(2);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getLiteralLanguage_Description() {
		return (EAttribute)literalLanguageEClass.getEStructuralFeatures().get(3);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getPreferenceSettings() {
		return preferenceSettingsEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getPreferenceSettings_Name() {
		return (EAttribute)preferenceSettingsEClass.getEStructuralFeatures().get(0);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getPreferenceSettings_Type() {
		return (EAttribute)preferenceSettingsEClass.getEStructuralFeatures().get(1);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getPreferenceSettings_DefaultValue() {
		return (EAttribute)preferenceSettingsEClass.getEStructuralFeatures().get(2);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getPreferenceSettings_Label() {
		return (EAttribute)preferenceSettingsEClass.getEStructuralFeatures().get(3);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getPreferenceSettings_Category() {
		return (EAttribute)preferenceSettingsEClass.getEStructuralFeatures().get(4);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getPreferenceSettings_Choices() {
		return (EAttribute)preferenceSettingsEClass.getEStructuralFeatures().get(5);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getDiagramSettings() {
		return diagramSettingsEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getDiagramSettings_Name() {
		return (EAttribute)diagramSettingsEClass.getEStructuralFeatures().get(0);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getDiagramSettings_Layout() {
		return (EAttribute)diagramSettingsEClass.getEStructuralFeatures().get(1);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getDiagramSettings_Nodes() {
		return (EReference)diagramSettingsEClass.getEStructuralFeatures().get(2);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getDiagramSettings_Edges() {
		return (EReference)diagramSettingsEClass.getEStructuralFeatures().get(3);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getNodeSettings() {
		return nodeSettingsEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getNodeSettings_Path() {
		return (EAttribute)nodeSettingsEClass.getEStructuralFeatures().get(0);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getNodeSettings_Type() {
		return (EAttribute)nodeSettingsEClass.getEStructuralFeatures().get(1);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getNodeSettings_TypeTarget() {
		return (EReference)nodeSettingsEClass.getEStructuralFeatures().get(2);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getNodeSettings_Tool() {
		return (EAttribute)nodeSettingsEClass.getEStructuralFeatures().get(3);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getNodeSettings_Shape() {
		return (EAttribute)nodeSettingsEClass.getEStructuralFeatures().get(4);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getNodeSettings_Width() {
		return (EAttribute)nodeSettingsEClass.getEStructuralFeatures().get(5);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getNodeSettings_Height() {
		return (EAttribute)nodeSettingsEClass.getEStructuralFeatures().get(6);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getNodeSettings_Foreground() {
		return (EAttribute)nodeSettingsEClass.getEStructuralFeatures().get(7);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getNodeSettings_DarkForeground() {
		return (EAttribute)nodeSettingsEClass.getEStructuralFeatures().get(8);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getNodeSettings_Background() {
		return (EAttribute)nodeSettingsEClass.getEStructuralFeatures().get(9);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getNodeSettings_DarkBackground() {
		return (EAttribute)nodeSettingsEClass.getEStructuralFeatures().get(10);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getNodeSettings_Styles() {
		return (EReference)nodeSettingsEClass.getEStructuralFeatures().get(11);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getNodeSettings_Nodes() {
		return (EReference)nodeSettingsEClass.getEStructuralFeatures().get(12);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getNodeSettings_ToolLabel() {
		return (EAttribute)nodeSettingsEClass.getEStructuralFeatures().get(13);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getNodeSettings_ToolImage() {
		return (EAttribute)nodeSettingsEClass.getEStructuralFeatures().get(14);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getNodeSettings_ToolIcon() {
		return (EReference)nodeSettingsEClass.getEStructuralFeatures().get(15);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getEdgeSettings() {
		return edgeSettingsEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getEdgeSettings_Source() {
		return (EAttribute)edgeSettingsEClass.getEStructuralFeatures().get(0);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getEdgeSettings_SourceTarget() {
		return (EReference)edgeSettingsEClass.getEStructuralFeatures().get(1);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getEdgeSettings_Reference() {
		return (EAttribute)edgeSettingsEClass.getEStructuralFeatures().get(2);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getEdgeSettings_ReferenceTarget() {
		return (EReference)edgeSettingsEClass.getEStructuralFeatures().get(3);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getEdgeSettings_Tool() {
		return (EAttribute)edgeSettingsEClass.getEStructuralFeatures().get(4);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getEdgeSettings_LineStyle() {
		return (EAttribute)edgeSettingsEClass.getEStructuralFeatures().get(5);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getEdgeSettings_LineWidth() {
		return (EAttribute)edgeSettingsEClass.getEStructuralFeatures().get(6);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getEdgeSettings_Arrow() {
		return (EAttribute)edgeSettingsEClass.getEStructuralFeatures().get(7);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getEdgeSettings_Foreground() {
		return (EAttribute)edgeSettingsEClass.getEStructuralFeatures().get(8);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getEdgeSettings_DarkForeground() {
		return (EAttribute)edgeSettingsEClass.getEStructuralFeatures().get(9);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getEdgeSettings_Styles() {
		return (EReference)edgeSettingsEClass.getEStructuralFeatures().get(10);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getEdgeSettings_ToolLabel() {
		return (EAttribute)edgeSettingsEClass.getEStructuralFeatures().get(11);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getEdgeSettings_ToolImage() {
		return (EAttribute)edgeSettingsEClass.getEStructuralFeatures().get(12);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getEdgeSettings_ToolIcon() {
		return (EReference)edgeSettingsEClass.getEStructuralFeatures().get(13);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getStyleSettings() {
		return styleSettingsEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getStyleSettings_Condition() {
		return (EAttribute)styleSettingsEClass.getEStructuralFeatures().get(0);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getStyleSettings_Shape() {
		return (EAttribute)styleSettingsEClass.getEStructuralFeatures().get(1);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getStyleSettings_Foreground() {
		return (EAttribute)styleSettingsEClass.getEStructuralFeatures().get(2);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getStyleSettings_DarkForeground() {
		return (EAttribute)styleSettingsEClass.getEStructuralFeatures().get(3);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getStyleSettings_Background() {
		return (EAttribute)styleSettingsEClass.getEStructuralFeatures().get(4);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getStyleSettings_DarkBackground() {
		return (EAttribute)styleSettingsEClass.getEStructuralFeatures().get(5);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getStyleSettings_LineStyle() {
		return (EAttribute)styleSettingsEClass.getEStructuralFeatures().get(6);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getStyleSettings_LineWidth() {
		return (EAttribute)styleSettingsEClass.getEStructuralFeatures().get(7);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getPalette() {
		return paletteEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getPalette_Colors() {
		return (EReference)paletteEClass.getEStructuralFeatures().get(0);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getPaletteColor() {
		return paletteColorEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getPaletteColor_Name() {
		return (EAttribute)paletteColorEClass.getEStructuralFeatures().get(0);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getPaletteColor_Value() {
		return (EAttribute)paletteColorEClass.getEStructuralFeatures().get(1);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getIconDesign() {
		return iconDesignEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getIconDesign_Generated() {
		return (EAttribute)iconDesignEClass.getEStructuralFeatures().get(0);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getIconDesign_Margin() {
		return (EAttribute)iconDesignEClass.getEStructuralFeatures().get(1);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getIconDesign_Shape() {
		return (EReference)iconDesignEClass.getEStructuralFeatures().get(2);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getIconDesign_Figure() {
		return (EReference)iconDesignEClass.getEStructuralFeatures().get(3);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getIconDesign_Badges() {
		return (EReference)iconDesignEClass.getEStructuralFeatures().get(4);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getIconDesign_Library() {
		return (EReference)iconDesignEClass.getEStructuralFeatures().get(5);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getLibraryIcon() {
		return libraryIconEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getLibraryIcon_Path() {
		return (EAttribute)libraryIconEClass.getEStructuralFeatures().get(0);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getLibraryIcon_Source() {
		return (EAttribute)libraryIconEClass.getEStructuralFeatures().get(1);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getLibraryIcon_License() {
		return (EAttribute)libraryIconEClass.getEStructuralFeatures().get(2);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getShapeDesign() {
		return shapeDesignEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getShapeDesign_Kind() {
		return (EAttribute)shapeDesignEClass.getEStructuralFeatures().get(0);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getShapeDesign_Fill() {
		return (EAttribute)shapeDesignEClass.getEStructuralFeatures().get(1);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getShapeDesign_Tint() {
		return (EAttribute)shapeDesignEClass.getEStructuralFeatures().get(2);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getShapeDesign_Gradient() {
		return (EAttribute)shapeDesignEClass.getEStructuralFeatures().get(3);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getShapeDesign_Stroke() {
		return (EAttribute)shapeDesignEClass.getEStructuralFeatures().get(4);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getShapeDesign_StrokeWidth() {
		return (EAttribute)shapeDesignEClass.getEStructuralFeatures().get(5);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getShapeDesign_CornerRadius() {
		return (EAttribute)shapeDesignEClass.getEStructuralFeatures().get(6);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getFigureDesign() {
		return figureDesignEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getFigureDesign_Text() {
		return (EAttribute)figureDesignEClass.getEStructuralFeatures().get(0);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getFigureDesign_Font() {
		return (EAttribute)figureDesignEClass.getEStructuralFeatures().get(1);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getFigureDesign_Figure() {
		return (EAttribute)figureDesignEClass.getEStructuralFeatures().get(2);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getFigureDesign_Color() {
		return (EAttribute)figureDesignEClass.getEStructuralFeatures().get(3);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getFigureDesign_Scale() {
		return (EAttribute)figureDesignEClass.getEStructuralFeatures().get(4);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getFigureDesign_OffsetX() {
		return (EAttribute)figureDesignEClass.getEStructuralFeatures().get(5);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getFigureDesign_OffsetY() {
		return (EAttribute)figureDesignEClass.getEStructuralFeatures().get(6);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getBadgeDesign() {
		return badgeDesignEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getBadgeDesign_Corner() {
		return (EAttribute)badgeDesignEClass.getEStructuralFeatures().get(0);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getBadgeDesign_Figure() {
		return (EAttribute)badgeDesignEClass.getEStructuralFeatures().get(1);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getBadgeDesign_Color() {
		return (EAttribute)badgeDesignEClass.getEStructuralFeatures().get(2);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EEnum getCorner() {
		return cornerEEnum;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EEnum getColumnAlignment() {
		return columnAlignmentEEnum;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EEnum getPreferenceKind() {
		return preferenceKindEEnum;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EEnum getDiagramLayout() {
		return diagramLayoutEEnum;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EEnum getNodeShape() {
		return nodeShapeEEnum;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EEnum getLineStyle() {
		return lineStyleEEnum;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EEnum getArrowStyle() {
		return arrowStyleEEnum;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EEnum getIconShape() {
		return iconShapeEEnum;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EEnum getFigureFont() {
		return figureFontEEnum;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public VernacularFactory getVernacularFactory() {
		return (VernacularFactory)getEFactoryInstance();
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
		vernacularModelEClass = createEClass(VERNACULAR_MODEL);
		createEAttribute(vernacularModelEClass, VERNACULAR_MODEL__PACKAGE_URI);
		createEAttribute(vernacularModelEClass, VERNACULAR_MODEL__MODEL_VERSION);
		createEReference(vernacularModelEClass, VERNACULAR_MODEL__LANGUAGE);
		createEReference(vernacularModelEClass, VERNACULAR_MODEL__ENUMS);
		createEReference(vernacularModelEClass, VERNACULAR_MODEL__ICONS);
		createEReference(vernacularModelEClass, VERNACULAR_MODEL__NAVIGATION);
		createEReference(vernacularModelEClass, VERNACULAR_MODEL__FORMS);
		createEReference(vernacularModelEClass, VERNACULAR_MODEL__TABLES);
		createEReference(vernacularModelEClass, VERNACULAR_MODEL__DIAGRAMS);
		createEReference(vernacularModelEClass, VERNACULAR_MODEL__ACTIONS);
		createEReference(vernacularModelEClass, VERNACULAR_MODEL__PRIVACY);
		createEReference(vernacularModelEClass, VERNACULAR_MODEL__PREFERENCES);
		createEReference(vernacularModelEClass, VERNACULAR_MODEL__PALETTE);

		classEntryEClass = createEClass(CLASS_ENTRY);
		createEAttribute(classEntryEClass, CLASS_ENTRY__NAME);
		createEReference(classEntryEClass, CLASS_ENTRY__TARGET);

		featureEntryEClass = createEClass(FEATURE_ENTRY);
		createEAttribute(featureEntryEClass, FEATURE_ENTRY__NAME);
		createEReference(featureEntryEClass, FEATURE_ENTRY__TARGET);

		classLanguageEClass = createEClass(CLASS_LANGUAGE);
		createEAttribute(classLanguageEClass, CLASS_LANGUAGE__LABEL);
		createEAttribute(classLanguageEClass, CLASS_LANGUAGE__TOOLTIP);
		createEAttribute(classLanguageEClass, CLASS_LANGUAGE__DISPLAY_NAME);
		createEAttribute(classLanguageEClass, CLASS_LANGUAGE__PLURAL_NAME);
		createEAttribute(classLanguageEClass, CLASS_LANGUAGE__DESCRIPTION);
		createEReference(classLanguageEClass, CLASS_LANGUAGE__FEATURES);

		featureLanguageEClass = createEClass(FEATURE_LANGUAGE);
		createEAttribute(featureLanguageEClass, FEATURE_LANGUAGE__DISPLAY_NAME);
		createEAttribute(featureLanguageEClass, FEATURE_LANGUAGE__DESCRIPTION);

		classIconsEClass = createEClass(CLASS_ICONS);
		createEAttribute(classIconsEClass, CLASS_ICONS__IMAGE);
		createEReference(classIconsEClass, CLASS_ICONS__DECORATORS);
		createEReference(classIconsEClass, CLASS_ICONS__ICON);
		createEReference(classIconsEClass, CLASS_ICONS__FEATURES);

		featureIconsEClass = createEClass(FEATURE_ICONS);
		createEAttribute(featureIconsEClass, FEATURE_ICONS__IMAGE);
		createEReference(featureIconsEClass, FEATURE_ICONS__ICON);
		createEAttribute(featureIconsEClass, FEATURE_ICONS__PARTITION_IMAGE);
		createEReference(featureIconsEClass, FEATURE_ICONS__PARTITION_ICON);
		createEReference(featureIconsEClass, FEATURE_ICONS__DECORATORS);

		classNavigationEClass = createEClass(CLASS_NAVIGATION);
		createEAttribute(classNavigationEClass, CLASS_NAVIGATION__HIDDEN);
		createEReference(classNavigationEClass, CLASS_NAVIGATION__FILTERS);
		createEAttribute(classNavigationEClass, CLASS_NAVIGATION__GROUP_REFERENCES);
		createEReference(classNavigationEClass, CLASS_NAVIGATION__TABS);
		createEReference(classNavigationEClass, CLASS_NAVIGATION__FEATURES);
		createEAttribute(classNavigationEClass, CLASS_NAVIGATION__SHOW_ROOT);
		createEAttribute(classNavigationEClass, CLASS_NAVIGATION__HIDE_EMPTY_GROUPS);

		featureNavigationEClass = createEClass(FEATURE_NAVIGATION);
		createEReference(featureNavigationEClass, FEATURE_NAVIGATION__GROUPING);
		createEReference(featureNavigationEClass, FEATURE_NAVIGATION__PARTITIONING);
		createEAttribute(featureNavigationEClass, FEATURE_NAVIGATION__ORDER);

		classFormsEClass = createEClass(CLASS_FORMS);
		createEReference(classFormsEClass, CLASS_FORMS__WIZARD);
		createEReference(classFormsEClass, CLASS_FORMS__FORM);
		createEReference(classFormsEClass, CLASS_FORMS__FEATURES);

		featureFormsEClass = createEClass(FEATURE_FORMS);
		createEAttribute(featureFormsEClass, FEATURE_FORMS__EDITOR);
		createEAttribute(featureFormsEClass, FEATURE_FORMS__READ_ONLY_WHEN);

		classTablesEClass = createEClass(CLASS_TABLES);
		createEReference(classTablesEClass, CLASS_TABLES__COLUMNS);
		createEReference(classTablesEClass, CLASS_TABLES__TREE_COLUMNS);

		classDiagramsEClass = createEClass(CLASS_DIAGRAMS);
		createEReference(classDiagramsEClass, CLASS_DIAGRAMS__DIAGRAMS);

		classActionsEClass = createEClass(CLASS_ACTIONS);
		createEReference(classActionsEClass, CLASS_ACTIONS__ACTIONS);

		classPrivacyEClass = createEClass(CLASS_PRIVACY);
		createEReference(classPrivacyEClass, CLASS_PRIVACY__FEATURES);

		featurePrivacyEClass = createEClass(FEATURE_PRIVACY);
		createEAttribute(featurePrivacyEClass, FEATURE_PRIVACY__PRIVATE);

		decoratorSettingsEClass = createEClass(DECORATOR_SETTINGS);
		createEAttribute(decoratorSettingsEClass, DECORATOR_SETTINGS__CONDITION);
		createEAttribute(decoratorSettingsEClass, DECORATOR_SETTINGS__IMAGE);
		createEAttribute(decoratorSettingsEClass, DECORATOR_SETTINGS__CORNER);
		createEAttribute(decoratorSettingsEClass, DECORATOR_SETTINGS__PRIORITY);
		createEReference(decoratorSettingsEClass, DECORATOR_SETTINGS__ICON);

		actionSettingsEClass = createEClass(ACTION_SETTINGS);
		createEAttribute(actionSettingsEClass, ACTION_SETTINGS__ID);
		createEAttribute(actionSettingsEClass, ACTION_SETTINGS__LABEL);
		createEAttribute(actionSettingsEClass, ACTION_SETTINGS__VALUES);
		createEAttribute(actionSettingsEClass, ACTION_SETTINGS__CONDITION);
		createEAttribute(actionSettingsEClass, ACTION_SETTINGS__IMAGE);
		createEReference(actionSettingsEClass, ACTION_SETTINGS__ICON);

		filterSettingsEClass = createEClass(FILTER_SETTINGS);
		createEAttribute(filterSettingsEClass, FILTER_SETTINGS__NAME);
		createEAttribute(filterSettingsEClass, FILTER_SETTINGS__CONDITION);
		createEAttribute(filterSettingsEClass, FILTER_SETTINGS__ON);

		navigatorTabEClass = createEClass(NAVIGATOR_TAB);
		createEAttribute(navigatorTabEClass, NAVIGATOR_TAB__TITLE);
		createEAttribute(navigatorTabEClass, NAVIGATOR_TAB__REFERENCES);
		createEReference(navigatorTabEClass, NAVIGATOR_TAB__TARGETS);

		columnEClass = createEClass(COLUMN);
		createEAttribute(columnEClass, COLUMN__WIDTH);
		createEAttribute(columnEClass, COLUMN__ALIGNMENT);

		labelColumnEClass = createEClass(LABEL_COLUMN);

		featureColumnEClass = createEClass(FEATURE_COLUMN);
		createEAttribute(featureColumnEClass, FEATURE_COLUMN__FEATURE);
		createEReference(featureColumnEClass, FEATURE_COLUMN__TARGET);

		wizardPageEClass = createEClass(WIZARD_PAGE);
		createEAttribute(wizardPageEClass, WIZARD_PAGE__TITLE);
		createEAttribute(wizardPageEClass, WIZARD_PAGE__FEATURES);
		createEReference(wizardPageEClass, WIZARD_PAGE__TARGETS);
		createEReference(wizardPageEClass, WIZARD_PAGE__SECTIONS);
		createEAttribute(wizardPageEClass, WIZARD_PAGE__CONDITION);

		sectionEClass = createEClass(SECTION);
		createEAttribute(sectionEClass, SECTION__TITLE);
		createEAttribute(sectionEClass, SECTION__COLUMNS);
		createEReference(sectionEClass, SECTION__FIELDS);
		createEAttribute(sectionEClass, SECTION__CONDITION);

		fieldEClass = createEClass(FIELD);
		createEAttribute(fieldEClass, FIELD__FEATURE);
		createEReference(fieldEClass, FIELD__TARGET);
		createEAttribute(fieldEClass, FIELD__WIDGET);
		createEAttribute(fieldEClass, FIELD__LABEL);
		createEAttribute(fieldEClass, FIELD__HELP);
		createEAttribute(fieldEClass, FIELD__CONDITION);
		createEAttribute(fieldEClass, FIELD__ENABLED_WHEN);

		groupingEClass = createEClass(GROUPING);
		createEAttribute(groupingEClass, GROUPING__GROUPED);
		createEAttribute(groupingEClass, GROUPING__LABEL);

		partitioningEClass = createEClass(PARTITIONING);

		noPartitionsEClass = createEClass(NO_PARTITIONS);

		fixedSizePartitionsEClass = createEClass(FIXED_SIZE_PARTITIONS);
		createEAttribute(fixedSizePartitionsEClass, FIXED_SIZE_PARTITIONS__SIZE);

		classifiedPartitionsEClass = createEClass(CLASSIFIED_PARTITIONS);
		createEAttribute(classifiedPartitionsEClass, CLASSIFIED_PARTITIONS__CLASSIFIER);

		enumLanguageEClass = createEClass(ENUM_LANGUAGE);
		createEAttribute(enumLanguageEClass, ENUM_LANGUAGE__NAME);
		createEReference(enumLanguageEClass, ENUM_LANGUAGE__TARGET);
		createEReference(enumLanguageEClass, ENUM_LANGUAGE__LITERALS);

		literalLanguageEClass = createEClass(LITERAL_LANGUAGE);
		createEAttribute(literalLanguageEClass, LITERAL_LANGUAGE__NAME);
		createEReference(literalLanguageEClass, LITERAL_LANGUAGE__TARGET);
		createEAttribute(literalLanguageEClass, LITERAL_LANGUAGE__DISPLAY_NAME);
		createEAttribute(literalLanguageEClass, LITERAL_LANGUAGE__DESCRIPTION);

		preferenceSettingsEClass = createEClass(PREFERENCE_SETTINGS);
		createEAttribute(preferenceSettingsEClass, PREFERENCE_SETTINGS__NAME);
		createEAttribute(preferenceSettingsEClass, PREFERENCE_SETTINGS__TYPE);
		createEAttribute(preferenceSettingsEClass, PREFERENCE_SETTINGS__DEFAULT_VALUE);
		createEAttribute(preferenceSettingsEClass, PREFERENCE_SETTINGS__LABEL);
		createEAttribute(preferenceSettingsEClass, PREFERENCE_SETTINGS__CATEGORY);
		createEAttribute(preferenceSettingsEClass, PREFERENCE_SETTINGS__CHOICES);

		diagramSettingsEClass = createEClass(DIAGRAM_SETTINGS);
		createEAttribute(diagramSettingsEClass, DIAGRAM_SETTINGS__NAME);
		createEAttribute(diagramSettingsEClass, DIAGRAM_SETTINGS__LAYOUT);
		createEReference(diagramSettingsEClass, DIAGRAM_SETTINGS__NODES);
		createEReference(diagramSettingsEClass, DIAGRAM_SETTINGS__EDGES);

		nodeSettingsEClass = createEClass(NODE_SETTINGS);
		createEAttribute(nodeSettingsEClass, NODE_SETTINGS__PATH);
		createEAttribute(nodeSettingsEClass, NODE_SETTINGS__TYPE);
		createEReference(nodeSettingsEClass, NODE_SETTINGS__TYPE_TARGET);
		createEAttribute(nodeSettingsEClass, NODE_SETTINGS__TOOL);
		createEAttribute(nodeSettingsEClass, NODE_SETTINGS__SHAPE);
		createEAttribute(nodeSettingsEClass, NODE_SETTINGS__WIDTH);
		createEAttribute(nodeSettingsEClass, NODE_SETTINGS__HEIGHT);
		createEAttribute(nodeSettingsEClass, NODE_SETTINGS__FOREGROUND);
		createEAttribute(nodeSettingsEClass, NODE_SETTINGS__DARK_FOREGROUND);
		createEAttribute(nodeSettingsEClass, NODE_SETTINGS__BACKGROUND);
		createEAttribute(nodeSettingsEClass, NODE_SETTINGS__DARK_BACKGROUND);
		createEReference(nodeSettingsEClass, NODE_SETTINGS__STYLES);
		createEReference(nodeSettingsEClass, NODE_SETTINGS__NODES);
		createEAttribute(nodeSettingsEClass, NODE_SETTINGS__TOOL_LABEL);
		createEAttribute(nodeSettingsEClass, NODE_SETTINGS__TOOL_IMAGE);
		createEReference(nodeSettingsEClass, NODE_SETTINGS__TOOL_ICON);

		edgeSettingsEClass = createEClass(EDGE_SETTINGS);
		createEAttribute(edgeSettingsEClass, EDGE_SETTINGS__SOURCE);
		createEReference(edgeSettingsEClass, EDGE_SETTINGS__SOURCE_TARGET);
		createEAttribute(edgeSettingsEClass, EDGE_SETTINGS__REFERENCE);
		createEReference(edgeSettingsEClass, EDGE_SETTINGS__REFERENCE_TARGET);
		createEAttribute(edgeSettingsEClass, EDGE_SETTINGS__TOOL);
		createEAttribute(edgeSettingsEClass, EDGE_SETTINGS__LINE_STYLE);
		createEAttribute(edgeSettingsEClass, EDGE_SETTINGS__LINE_WIDTH);
		createEAttribute(edgeSettingsEClass, EDGE_SETTINGS__ARROW);
		createEAttribute(edgeSettingsEClass, EDGE_SETTINGS__FOREGROUND);
		createEAttribute(edgeSettingsEClass, EDGE_SETTINGS__DARK_FOREGROUND);
		createEReference(edgeSettingsEClass, EDGE_SETTINGS__STYLES);
		createEAttribute(edgeSettingsEClass, EDGE_SETTINGS__TOOL_LABEL);
		createEAttribute(edgeSettingsEClass, EDGE_SETTINGS__TOOL_IMAGE);
		createEReference(edgeSettingsEClass, EDGE_SETTINGS__TOOL_ICON);

		styleSettingsEClass = createEClass(STYLE_SETTINGS);
		createEAttribute(styleSettingsEClass, STYLE_SETTINGS__CONDITION);
		createEAttribute(styleSettingsEClass, STYLE_SETTINGS__SHAPE);
		createEAttribute(styleSettingsEClass, STYLE_SETTINGS__FOREGROUND);
		createEAttribute(styleSettingsEClass, STYLE_SETTINGS__DARK_FOREGROUND);
		createEAttribute(styleSettingsEClass, STYLE_SETTINGS__BACKGROUND);
		createEAttribute(styleSettingsEClass, STYLE_SETTINGS__DARK_BACKGROUND);
		createEAttribute(styleSettingsEClass, STYLE_SETTINGS__LINE_STYLE);
		createEAttribute(styleSettingsEClass, STYLE_SETTINGS__LINE_WIDTH);

		paletteEClass = createEClass(PALETTE);
		createEReference(paletteEClass, PALETTE__COLORS);

		paletteColorEClass = createEClass(PALETTE_COLOR);
		createEAttribute(paletteColorEClass, PALETTE_COLOR__NAME);
		createEAttribute(paletteColorEClass, PALETTE_COLOR__VALUE);

		iconDesignEClass = createEClass(ICON_DESIGN);
		createEAttribute(iconDesignEClass, ICON_DESIGN__GENERATED);
		createEAttribute(iconDesignEClass, ICON_DESIGN__MARGIN);
		createEReference(iconDesignEClass, ICON_DESIGN__SHAPE);
		createEReference(iconDesignEClass, ICON_DESIGN__FIGURE);
		createEReference(iconDesignEClass, ICON_DESIGN__BADGES);
		createEReference(iconDesignEClass, ICON_DESIGN__LIBRARY);

		libraryIconEClass = createEClass(LIBRARY_ICON);
		createEAttribute(libraryIconEClass, LIBRARY_ICON__PATH);
		createEAttribute(libraryIconEClass, LIBRARY_ICON__SOURCE);
		createEAttribute(libraryIconEClass, LIBRARY_ICON__LICENSE);

		shapeDesignEClass = createEClass(SHAPE_DESIGN);
		createEAttribute(shapeDesignEClass, SHAPE_DESIGN__KIND);
		createEAttribute(shapeDesignEClass, SHAPE_DESIGN__FILL);
		createEAttribute(shapeDesignEClass, SHAPE_DESIGN__TINT);
		createEAttribute(shapeDesignEClass, SHAPE_DESIGN__GRADIENT);
		createEAttribute(shapeDesignEClass, SHAPE_DESIGN__STROKE);
		createEAttribute(shapeDesignEClass, SHAPE_DESIGN__STROKE_WIDTH);
		createEAttribute(shapeDesignEClass, SHAPE_DESIGN__CORNER_RADIUS);

		figureDesignEClass = createEClass(FIGURE_DESIGN);
		createEAttribute(figureDesignEClass, FIGURE_DESIGN__TEXT);
		createEAttribute(figureDesignEClass, FIGURE_DESIGN__FONT);
		createEAttribute(figureDesignEClass, FIGURE_DESIGN__FIGURE);
		createEAttribute(figureDesignEClass, FIGURE_DESIGN__COLOR);
		createEAttribute(figureDesignEClass, FIGURE_DESIGN__SCALE);
		createEAttribute(figureDesignEClass, FIGURE_DESIGN__OFFSET_X);
		createEAttribute(figureDesignEClass, FIGURE_DESIGN__OFFSET_Y);

		badgeDesignEClass = createEClass(BADGE_DESIGN);
		createEAttribute(badgeDesignEClass, BADGE_DESIGN__CORNER);
		createEAttribute(badgeDesignEClass, BADGE_DESIGN__FIGURE);
		createEAttribute(badgeDesignEClass, BADGE_DESIGN__COLOR);

		// Create enums
		cornerEEnum = createEEnum(CORNER);
		columnAlignmentEEnum = createEEnum(COLUMN_ALIGNMENT);
		preferenceKindEEnum = createEEnum(PREFERENCE_KIND);
		diagramLayoutEEnum = createEEnum(DIAGRAM_LAYOUT);
		nodeShapeEEnum = createEEnum(NODE_SHAPE);
		lineStyleEEnum = createEEnum(LINE_STYLE);
		arrowStyleEEnum = createEEnum(ARROW_STYLE);
		iconShapeEEnum = createEEnum(ICON_SHAPE);
		figureFontEEnum = createEEnum(FIGURE_FONT);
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
		classLanguageEClass.getESuperTypes().add(this.getClassEntry());
		featureLanguageEClass.getESuperTypes().add(this.getFeatureEntry());
		classIconsEClass.getESuperTypes().add(this.getClassEntry());
		featureIconsEClass.getESuperTypes().add(this.getFeatureEntry());
		classNavigationEClass.getESuperTypes().add(this.getClassEntry());
		featureNavigationEClass.getESuperTypes().add(this.getFeatureEntry());
		classFormsEClass.getESuperTypes().add(this.getClassEntry());
		featureFormsEClass.getESuperTypes().add(this.getFeatureEntry());
		classTablesEClass.getESuperTypes().add(this.getClassEntry());
		classDiagramsEClass.getESuperTypes().add(this.getClassEntry());
		classActionsEClass.getESuperTypes().add(this.getClassEntry());
		classPrivacyEClass.getESuperTypes().add(this.getClassEntry());
		featurePrivacyEClass.getESuperTypes().add(this.getFeatureEntry());
		labelColumnEClass.getESuperTypes().add(this.getColumn());
		featureColumnEClass.getESuperTypes().add(this.getColumn());
		noPartitionsEClass.getESuperTypes().add(this.getPartitioning());
		fixedSizePartitionsEClass.getESuperTypes().add(this.getPartitioning());
		classifiedPartitionsEClass.getESuperTypes().add(this.getPartitioning());

		// Initialize classes, features, and operations; add parameters
		initEClass(vernacularModelEClass, VernacularModel.class, "VernacularModel", !IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);
		initEAttribute(getVernacularModel_PackageURI(), ecorePackage.getEString(), "packageURI", null, 1, 1, VernacularModel.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getVernacularModel_ModelVersion(), ecorePackage.getEString(), "modelVersion", null, 0, 1, VernacularModel.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEReference(getVernacularModel_Language(), this.getClassLanguage(), null, "language", null, 0, -1, VernacularModel.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEReference(getVernacularModel_Enums(), this.getEnumLanguage(), null, "enums", null, 0, -1, VernacularModel.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEReference(getVernacularModel_Icons(), this.getClassIcons(), null, "icons", null, 0, -1, VernacularModel.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEReference(getVernacularModel_Navigation(), this.getClassNavigation(), null, "navigation", null, 0, -1, VernacularModel.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEReference(getVernacularModel_Forms(), this.getClassForms(), null, "forms", null, 0, -1, VernacularModel.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEReference(getVernacularModel_Tables(), this.getClassTables(), null, "tables", null, 0, -1, VernacularModel.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEReference(getVernacularModel_Diagrams(), this.getClassDiagrams(), null, "diagrams", null, 0, -1, VernacularModel.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEReference(getVernacularModel_Actions(), this.getClassActions(), null, "actions", null, 0, -1, VernacularModel.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEReference(getVernacularModel_Privacy(), this.getClassPrivacy(), null, "privacy", null, 0, -1, VernacularModel.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEReference(getVernacularModel_Preferences(), this.getPreferenceSettings(), null, "preferences", null, 0, -1, VernacularModel.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEReference(getVernacularModel_Palette(), this.getPalette(), null, "palette", null, 0, 1, VernacularModel.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);

		initEClass(classEntryEClass, ClassEntry.class, "ClassEntry", IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);
		initEAttribute(getClassEntry_Name(), ecorePackage.getEString(), "name", null, 1, 1, ClassEntry.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEReference(getClassEntry_Target(), ecorePackage.getEClass(), null, "target", null, 0, 1, ClassEntry.class, IS_TRANSIENT, IS_VOLATILE, IS_CHANGEABLE, !IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, IS_DERIVED, IS_ORDERED);

		initEClass(featureEntryEClass, FeatureEntry.class, "FeatureEntry", IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);
		initEAttribute(getFeatureEntry_Name(), ecorePackage.getEString(), "name", null, 1, 1, FeatureEntry.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEReference(getFeatureEntry_Target(), ecorePackage.getEStructuralFeature(), null, "target", null, 0, 1, FeatureEntry.class, IS_TRANSIENT, IS_VOLATILE, IS_CHANGEABLE, !IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, IS_DERIVED, IS_ORDERED);

		initEClass(classLanguageEClass, ClassLanguage.class, "ClassLanguage", !IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);
		initEAttribute(getClassLanguage_Label(), ecorePackage.getEString(), "label", null, 0, 1, ClassLanguage.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getClassLanguage_Tooltip(), ecorePackage.getEString(), "tooltip", null, 0, 1, ClassLanguage.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getClassLanguage_DisplayName(), ecorePackage.getEString(), "displayName", null, 0, 1, ClassLanguage.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getClassLanguage_PluralName(), ecorePackage.getEString(), "pluralName", null, 0, 1, ClassLanguage.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getClassLanguage_Description(), ecorePackage.getEString(), "description", null, 0, 1, ClassLanguage.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEReference(getClassLanguage_Features(), this.getFeatureLanguage(), null, "features", null, 0, -1, ClassLanguage.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);

		initEClass(featureLanguageEClass, FeatureLanguage.class, "FeatureLanguage", !IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);
		initEAttribute(getFeatureLanguage_DisplayName(), ecorePackage.getEString(), "displayName", null, 0, 1, FeatureLanguage.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getFeatureLanguage_Description(), ecorePackage.getEString(), "description", null, 0, 1, FeatureLanguage.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);

		initEClass(classIconsEClass, ClassIcons.class, "ClassIcons", !IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);
		initEAttribute(getClassIcons_Image(), ecorePackage.getEString(), "image", null, 0, 1, ClassIcons.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEReference(getClassIcons_Decorators(), this.getDecoratorSettings(), null, "decorators", null, 0, -1, ClassIcons.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEReference(getClassIcons_Icon(), this.getIconDesign(), null, "icon", null, 0, 1, ClassIcons.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEReference(getClassIcons_Features(), this.getFeatureIcons(), null, "features", null, 0, -1, ClassIcons.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);

		initEClass(featureIconsEClass, FeatureIcons.class, "FeatureIcons", !IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);
		initEAttribute(getFeatureIcons_Image(), ecorePackage.getEString(), "image", null, 0, 1, FeatureIcons.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEReference(getFeatureIcons_Icon(), this.getIconDesign(), null, "icon", null, 0, 1, FeatureIcons.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getFeatureIcons_PartitionImage(), ecorePackage.getEString(), "partitionImage", null, 0, 1, FeatureIcons.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEReference(getFeatureIcons_PartitionIcon(), this.getIconDesign(), null, "partitionIcon", null, 0, 1, FeatureIcons.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEReference(getFeatureIcons_Decorators(), this.getDecoratorSettings(), null, "decorators", null, 0, -1, FeatureIcons.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);

		initEClass(classNavigationEClass, ClassNavigation.class, "ClassNavigation", !IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);
		initEAttribute(getClassNavigation_Hidden(), ecorePackage.getEBooleanObject(), "hidden", null, 0, 1, ClassNavigation.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEReference(getClassNavigation_Filters(), this.getFilterSettings(), null, "filters", null, 0, -1, ClassNavigation.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getClassNavigation_GroupReferences(), ecorePackage.getEBooleanObject(), "groupReferences", null, 0, 1, ClassNavigation.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEReference(getClassNavigation_Tabs(), this.getNavigatorTab(), null, "tabs", null, 0, -1, ClassNavigation.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEReference(getClassNavigation_Features(), this.getFeatureNavigation(), null, "features", null, 0, -1, ClassNavigation.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getClassNavigation_ShowRoot(), ecorePackage.getEBooleanObject(), "showRoot", null, 0, 1, ClassNavigation.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getClassNavigation_HideEmptyGroups(), ecorePackage.getEBooleanObject(), "hideEmptyGroups", null, 0, 1, ClassNavigation.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);

		initEClass(featureNavigationEClass, FeatureNavigation.class, "FeatureNavigation", !IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);
		initEReference(getFeatureNavigation_Grouping(), this.getGrouping(), null, "grouping", null, 0, 1, FeatureNavigation.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEReference(getFeatureNavigation_Partitioning(), this.getPartitioning(), null, "partitioning", null, 0, 1, FeatureNavigation.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getFeatureNavigation_Order(), ecorePackage.getEString(), "order", null, 0, 1, FeatureNavigation.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);

		initEClass(classFormsEClass, ClassForms.class, "ClassForms", !IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);
		initEReference(getClassForms_Wizard(), this.getWizardPage(), null, "wizard", null, 0, -1, ClassForms.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEReference(getClassForms_Form(), this.getWizardPage(), null, "form", null, 0, -1, ClassForms.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEReference(getClassForms_Features(), this.getFeatureForms(), null, "features", null, 0, -1, ClassForms.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);

		initEClass(featureFormsEClass, FeatureForms.class, "FeatureForms", !IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);
		initEAttribute(getFeatureForms_Editor(), ecorePackage.getEString(), "editor", null, 0, 1, FeatureForms.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getFeatureForms_ReadOnlyWhen(), ecorePackage.getEString(), "readOnlyWhen", null, 0, 1, FeatureForms.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);

		initEClass(classTablesEClass, ClassTables.class, "ClassTables", !IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);
		initEReference(getClassTables_Columns(), this.getColumn(), null, "columns", null, 0, -1, ClassTables.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEReference(getClassTables_TreeColumns(), this.getColumn(), null, "treeColumns", null, 0, -1, ClassTables.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);

		initEClass(classDiagramsEClass, ClassDiagrams.class, "ClassDiagrams", !IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);
		initEReference(getClassDiagrams_Diagrams(), this.getDiagramSettings(), null, "diagrams", null, 0, -1, ClassDiagrams.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);

		initEClass(classActionsEClass, ClassActions.class, "ClassActions", !IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);
		initEReference(getClassActions_Actions(), this.getActionSettings(), null, "actions", null, 0, -1, ClassActions.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);

		initEClass(classPrivacyEClass, ClassPrivacy.class, "ClassPrivacy", !IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);
		initEReference(getClassPrivacy_Features(), this.getFeaturePrivacy(), null, "features", null, 0, -1, ClassPrivacy.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);

		initEClass(featurePrivacyEClass, FeaturePrivacy.class, "FeaturePrivacy", !IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);
		initEAttribute(getFeaturePrivacy_Private(), ecorePackage.getEBooleanObject(), "private", null, 0, 1, FeaturePrivacy.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);

		initEClass(decoratorSettingsEClass, DecoratorSettings.class, "DecoratorSettings", !IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);
		initEAttribute(getDecoratorSettings_Condition(), ecorePackage.getEString(), "condition", null, 1, 1, DecoratorSettings.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getDecoratorSettings_Image(), ecorePackage.getEString(), "image", null, 1, 1, DecoratorSettings.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getDecoratorSettings_Corner(), this.getCorner(), "corner", "topRight", 0, 1, DecoratorSettings.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getDecoratorSettings_Priority(), ecorePackage.getEInt(), "priority", null, 0, 1, DecoratorSettings.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEReference(getDecoratorSettings_Icon(), this.getIconDesign(), null, "icon", null, 0, 1, DecoratorSettings.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);

		initEClass(actionSettingsEClass, ActionSettings.class, "ActionSettings", !IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);
		initEAttribute(getActionSettings_Id(), ecorePackage.getEString(), "id", null, 0, 1, ActionSettings.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getActionSettings_Label(), ecorePackage.getEString(), "label", null, 1, 1, ActionSettings.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getActionSettings_Values(), ecorePackage.getEString(), "values", null, 1, 1, ActionSettings.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getActionSettings_Condition(), ecorePackage.getEString(), "condition", null, 0, 1, ActionSettings.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getActionSettings_Image(), ecorePackage.getEString(), "image", null, 0, 1, ActionSettings.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEReference(getActionSettings_Icon(), this.getIconDesign(), null, "icon", null, 0, 1, ActionSettings.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);

		initEClass(filterSettingsEClass, FilterSettings.class, "FilterSettings", !IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);
		initEAttribute(getFilterSettings_Name(), ecorePackage.getEString(), "name", null, 1, 1, FilterSettings.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getFilterSettings_Condition(), ecorePackage.getEString(), "condition", null, 1, 1, FilterSettings.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getFilterSettings_On(), ecorePackage.getEBoolean(), "on", null, 0, 1, FilterSettings.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);

		initEClass(navigatorTabEClass, NavigatorTab.class, "NavigatorTab", !IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);
		initEAttribute(getNavigatorTab_Title(), ecorePackage.getEString(), "title", null, 0, 1, NavigatorTab.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getNavigatorTab_References(), ecorePackage.getEString(), "references", null, 1, -1, NavigatorTab.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEReference(getNavigatorTab_Targets(), ecorePackage.getEReference(), null, "targets", null, 0, -1, NavigatorTab.class, IS_TRANSIENT, IS_VOLATILE, IS_CHANGEABLE, !IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, IS_DERIVED, IS_ORDERED);

		initEClass(columnEClass, Column.class, "Column", IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);
		initEAttribute(getColumn_Width(), ecorePackage.getEInt(), "width", null, 0, 1, Column.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getColumn_Alignment(), this.getColumnAlignment(), "alignment", null, 0, 1, Column.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);

		initEClass(labelColumnEClass, LabelColumn.class, "LabelColumn", !IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);

		initEClass(featureColumnEClass, FeatureColumn.class, "FeatureColumn", !IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);
		initEAttribute(getFeatureColumn_Feature(), ecorePackage.getEString(), "feature", null, 1, 1, FeatureColumn.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEReference(getFeatureColumn_Target(), ecorePackage.getEStructuralFeature(), null, "target", null, 0, 1, FeatureColumn.class, IS_TRANSIENT, IS_VOLATILE, IS_CHANGEABLE, !IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, IS_DERIVED, IS_ORDERED);

		initEClass(wizardPageEClass, WizardPage.class, "WizardPage", !IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);
		initEAttribute(getWizardPage_Title(), ecorePackage.getEString(), "title", null, 0, 1, WizardPage.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getWizardPage_Features(), ecorePackage.getEString(), "features", null, 0, -1, WizardPage.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEReference(getWizardPage_Targets(), ecorePackage.getEStructuralFeature(), null, "targets", null, 0, -1, WizardPage.class, IS_TRANSIENT, IS_VOLATILE, IS_CHANGEABLE, !IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, IS_DERIVED, IS_ORDERED);
		initEReference(getWizardPage_Sections(), this.getSection(), null, "sections", null, 0, -1, WizardPage.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getWizardPage_Condition(), ecorePackage.getEString(), "condition", null, 0, 1, WizardPage.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);

		initEClass(sectionEClass, Section.class, "Section", !IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);
		initEAttribute(getSection_Title(), ecorePackage.getEString(), "title", null, 0, 1, Section.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getSection_Columns(), ecorePackage.getEInt(), "columns", "1", 0, 1, Section.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEReference(getSection_Fields(), this.getField(), null, "fields", null, 0, -1, Section.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getSection_Condition(), ecorePackage.getEString(), "condition", null, 0, 1, Section.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);

		initEClass(fieldEClass, Field.class, "Field", !IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);
		initEAttribute(getField_Feature(), ecorePackage.getEString(), "feature", null, 1, 1, Field.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEReference(getField_Target(), ecorePackage.getEStructuralFeature(), null, "target", null, 0, 1, Field.class, IS_TRANSIENT, IS_VOLATILE, IS_CHANGEABLE, !IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, IS_DERIVED, IS_ORDERED);
		initEAttribute(getField_Widget(), ecorePackage.getEString(), "widget", null, 0, 1, Field.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getField_Label(), ecorePackage.getEString(), "label", null, 0, 1, Field.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getField_Help(), ecorePackage.getEString(), "help", null, 0, 1, Field.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getField_Condition(), ecorePackage.getEString(), "condition", null, 0, 1, Field.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getField_EnabledWhen(), ecorePackage.getEString(), "enabledWhen", null, 0, 1, Field.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);

		initEClass(groupingEClass, Grouping.class, "Grouping", !IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);
		initEAttribute(getGrouping_Grouped(), ecorePackage.getEBoolean(), "grouped", "true", 0, 1, Grouping.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getGrouping_Label(), ecorePackage.getEString(), "label", null, 0, 1, Grouping.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);

		initEClass(partitioningEClass, Partitioning.class, "Partitioning", IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);

		initEClass(noPartitionsEClass, NoPartitions.class, "NoPartitions", !IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);

		initEClass(fixedSizePartitionsEClass, FixedSizePartitions.class, "FixedSizePartitions", !IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);
		initEAttribute(getFixedSizePartitions_Size(), ecorePackage.getEInt(), "size", null, 1, 1, FixedSizePartitions.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);

		initEClass(classifiedPartitionsEClass, ClassifiedPartitions.class, "ClassifiedPartitions", !IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);
		initEAttribute(getClassifiedPartitions_Classifier(), ecorePackage.getEString(), "classifier", null, 1, 1, ClassifiedPartitions.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);

		initEClass(enumLanguageEClass, EnumLanguage.class, "EnumLanguage", !IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);
		initEAttribute(getEnumLanguage_Name(), ecorePackage.getEString(), "name", null, 1, 1, EnumLanguage.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEReference(getEnumLanguage_Target(), ecorePackage.getEEnum(), null, "target", null, 0, 1, EnumLanguage.class, IS_TRANSIENT, IS_VOLATILE, IS_CHANGEABLE, !IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, IS_DERIVED, IS_ORDERED);
		initEReference(getEnumLanguage_Literals(), this.getLiteralLanguage(), null, "literals", null, 0, -1, EnumLanguage.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);

		initEClass(literalLanguageEClass, LiteralLanguage.class, "LiteralLanguage", !IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);
		initEAttribute(getLiteralLanguage_Name(), ecorePackage.getEString(), "name", null, 1, 1, LiteralLanguage.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEReference(getLiteralLanguage_Target(), ecorePackage.getEEnumLiteral(), null, "target", null, 0, 1, LiteralLanguage.class, IS_TRANSIENT, IS_VOLATILE, IS_CHANGEABLE, !IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, IS_DERIVED, IS_ORDERED);
		initEAttribute(getLiteralLanguage_DisplayName(), ecorePackage.getEString(), "displayName", null, 0, 1, LiteralLanguage.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getLiteralLanguage_Description(), ecorePackage.getEString(), "description", null, 0, 1, LiteralLanguage.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);

		initEClass(preferenceSettingsEClass, PreferenceSettings.class, "PreferenceSettings", !IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);
		initEAttribute(getPreferenceSettings_Name(), ecorePackage.getEString(), "name", null, 1, 1, PreferenceSettings.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getPreferenceSettings_Type(), this.getPreferenceKind(), "type", null, 0, 1, PreferenceSettings.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getPreferenceSettings_DefaultValue(), ecorePackage.getEString(), "defaultValue", null, 0, 1, PreferenceSettings.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getPreferenceSettings_Label(), ecorePackage.getEString(), "label", null, 0, 1, PreferenceSettings.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getPreferenceSettings_Category(), ecorePackage.getEString(), "category", null, 0, 1, PreferenceSettings.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getPreferenceSettings_Choices(), ecorePackage.getEString(), "choices", null, 0, -1, PreferenceSettings.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);

		initEClass(diagramSettingsEClass, DiagramSettings.class, "DiagramSettings", !IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);
		initEAttribute(getDiagramSettings_Name(), ecorePackage.getEString(), "name", null, 1, 1, DiagramSettings.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getDiagramSettings_Layout(), this.getDiagramLayout(), "layout", null, 0, 1, DiagramSettings.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEReference(getDiagramSettings_Nodes(), this.getNodeSettings(), null, "nodes", null, 0, -1, DiagramSettings.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEReference(getDiagramSettings_Edges(), this.getEdgeSettings(), null, "edges", null, 0, -1, DiagramSettings.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);

		initEClass(nodeSettingsEClass, NodeSettings.class, "NodeSettings", !IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);
		initEAttribute(getNodeSettings_Path(), ecorePackage.getEString(), "path", null, 1, 1, NodeSettings.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getNodeSettings_Type(), ecorePackage.getEString(), "type", null, 0, 1, NodeSettings.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEReference(getNodeSettings_TypeTarget(), ecorePackage.getEClass(), null, "typeTarget", null, 0, 1, NodeSettings.class, IS_TRANSIENT, IS_VOLATILE, IS_CHANGEABLE, !IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, IS_DERIVED, IS_ORDERED);
		initEAttribute(getNodeSettings_Tool(), ecorePackage.getEBooleanObject(), "tool", null, 0, 1, NodeSettings.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getNodeSettings_Shape(), this.getNodeShape(), "shape", null, 0, 1, NodeSettings.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getNodeSettings_Width(), ecorePackage.getEIntegerObject(), "width", null, 0, 1, NodeSettings.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getNodeSettings_Height(), ecorePackage.getEIntegerObject(), "height", null, 0, 1, NodeSettings.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getNodeSettings_Foreground(), ecorePackage.getEString(), "foreground", null, 0, 1, NodeSettings.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getNodeSettings_DarkForeground(), ecorePackage.getEString(), "darkForeground", null, 0, 1, NodeSettings.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getNodeSettings_Background(), ecorePackage.getEString(), "background", null, 0, 1, NodeSettings.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getNodeSettings_DarkBackground(), ecorePackage.getEString(), "darkBackground", null, 0, 1, NodeSettings.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEReference(getNodeSettings_Styles(), this.getStyleSettings(), null, "styles", null, 0, -1, NodeSettings.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEReference(getNodeSettings_Nodes(), this.getNodeSettings(), null, "nodes", null, 0, -1, NodeSettings.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getNodeSettings_ToolLabel(), ecorePackage.getEString(), "toolLabel", null, 0, 1, NodeSettings.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getNodeSettings_ToolImage(), ecorePackage.getEString(), "toolImage", null, 0, 1, NodeSettings.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEReference(getNodeSettings_ToolIcon(), this.getIconDesign(), null, "toolIcon", null, 0, 1, NodeSettings.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);

		initEClass(edgeSettingsEClass, EdgeSettings.class, "EdgeSettings", !IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);
		initEAttribute(getEdgeSettings_Source(), ecorePackage.getEString(), "source", null, 1, 1, EdgeSettings.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEReference(getEdgeSettings_SourceTarget(), ecorePackage.getEClass(), null, "sourceTarget", null, 0, 1, EdgeSettings.class, IS_TRANSIENT, IS_VOLATILE, IS_CHANGEABLE, !IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, IS_DERIVED, IS_ORDERED);
		initEAttribute(getEdgeSettings_Reference(), ecorePackage.getEString(), "reference", null, 1, 1, EdgeSettings.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEReference(getEdgeSettings_ReferenceTarget(), ecorePackage.getEReference(), null, "referenceTarget", null, 0, 1, EdgeSettings.class, IS_TRANSIENT, IS_VOLATILE, IS_CHANGEABLE, !IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, IS_DERIVED, IS_ORDERED);
		initEAttribute(getEdgeSettings_Tool(), ecorePackage.getEBooleanObject(), "tool", null, 0, 1, EdgeSettings.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getEdgeSettings_LineStyle(), this.getLineStyle(), "lineStyle", null, 0, 1, EdgeSettings.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getEdgeSettings_LineWidth(), ecorePackage.getEIntegerObject(), "lineWidth", null, 0, 1, EdgeSettings.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getEdgeSettings_Arrow(), this.getArrowStyle(), "arrow", null, 0, 1, EdgeSettings.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getEdgeSettings_Foreground(), ecorePackage.getEString(), "foreground", null, 0, 1, EdgeSettings.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getEdgeSettings_DarkForeground(), ecorePackage.getEString(), "darkForeground", null, 0, 1, EdgeSettings.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEReference(getEdgeSettings_Styles(), this.getStyleSettings(), null, "styles", null, 0, -1, EdgeSettings.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getEdgeSettings_ToolLabel(), ecorePackage.getEString(), "toolLabel", null, 0, 1, EdgeSettings.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getEdgeSettings_ToolImage(), ecorePackage.getEString(), "toolImage", null, 0, 1, EdgeSettings.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEReference(getEdgeSettings_ToolIcon(), this.getIconDesign(), null, "toolIcon", null, 0, 1, EdgeSettings.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);

		initEClass(styleSettingsEClass, StyleSettings.class, "StyleSettings", !IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);
		initEAttribute(getStyleSettings_Condition(), ecorePackage.getEString(), "condition", null, 1, 1, StyleSettings.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getStyleSettings_Shape(), this.getNodeShape(), "shape", null, 0, 1, StyleSettings.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getStyleSettings_Foreground(), ecorePackage.getEString(), "foreground", null, 0, 1, StyleSettings.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getStyleSettings_DarkForeground(), ecorePackage.getEString(), "darkForeground", null, 0, 1, StyleSettings.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getStyleSettings_Background(), ecorePackage.getEString(), "background", null, 0, 1, StyleSettings.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getStyleSettings_DarkBackground(), ecorePackage.getEString(), "darkBackground", null, 0, 1, StyleSettings.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getStyleSettings_LineStyle(), this.getLineStyle(), "lineStyle", null, 0, 1, StyleSettings.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getStyleSettings_LineWidth(), ecorePackage.getEIntegerObject(), "lineWidth", null, 0, 1, StyleSettings.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);

		initEClass(paletteEClass, Palette.class, "Palette", !IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);
		initEReference(getPalette_Colors(), this.getPaletteColor(), null, "colors", null, 0, -1, Palette.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);

		initEClass(paletteColorEClass, PaletteColor.class, "PaletteColor", !IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);
		initEAttribute(getPaletteColor_Name(), ecorePackage.getEString(), "name", null, 1, 1, PaletteColor.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getPaletteColor_Value(), ecorePackage.getEString(), "value", null, 1, 1, PaletteColor.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);

		initEClass(iconDesignEClass, IconDesign.class, "IconDesign", !IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);
		initEAttribute(getIconDesign_Generated(), ecorePackage.getEBoolean(), "generated", "false", 0, 1, IconDesign.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getIconDesign_Margin(), ecorePackage.getEDouble(), "margin", "6.25", 0, 1, IconDesign.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEReference(getIconDesign_Shape(), this.getShapeDesign(), null, "shape", null, 0, 1, IconDesign.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEReference(getIconDesign_Figure(), this.getFigureDesign(), null, "figure", null, 0, 1, IconDesign.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEReference(getIconDesign_Badges(), this.getBadgeDesign(), null, "badges", null, 0, -1, IconDesign.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEReference(getIconDesign_Library(), this.getLibraryIcon(), null, "library", null, 0, 1, IconDesign.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);

		initEClass(libraryIconEClass, LibraryIcon.class, "LibraryIcon", !IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);
		initEAttribute(getLibraryIcon_Path(), ecorePackage.getEString(), "path", null, 0, 1, LibraryIcon.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getLibraryIcon_Source(), ecorePackage.getEString(), "source", null, 0, 1, LibraryIcon.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getLibraryIcon_License(), ecorePackage.getEString(), "license", null, 0, 1, LibraryIcon.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);

		initEClass(shapeDesignEClass, ShapeDesign.class, "ShapeDesign", !IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);
		initEAttribute(getShapeDesign_Kind(), this.getIconShape(), "kind", null, 0, 1, ShapeDesign.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getShapeDesign_Fill(), ecorePackage.getEString(), "fill", null, 1, 1, ShapeDesign.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getShapeDesign_Tint(), ecorePackage.getEDouble(), "tint", "0", 0, 1, ShapeDesign.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getShapeDesign_Gradient(), ecorePackage.getEDouble(), "gradient", "0.2", 0, 1, ShapeDesign.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getShapeDesign_Stroke(), ecorePackage.getEString(), "stroke", null, 0, 1, ShapeDesign.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getShapeDesign_StrokeWidth(), ecorePackage.getEDouble(), "strokeWidth", "5", 0, 1, ShapeDesign.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getShapeDesign_CornerRadius(), ecorePackage.getEDouble(), "cornerRadius", "5", 0, 1, ShapeDesign.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);

		initEClass(figureDesignEClass, FigureDesign.class, "FigureDesign", !IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);
		initEAttribute(getFigureDesign_Text(), ecorePackage.getEString(), "text", null, 0, 1, FigureDesign.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getFigureDesign_Font(), this.getFigureFont(), "font", null, 0, 1, FigureDesign.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getFigureDesign_Figure(), ecorePackage.getEString(), "figure", null, 0, 1, FigureDesign.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getFigureDesign_Color(), ecorePackage.getEString(), "color", null, 0, 1, FigureDesign.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getFigureDesign_Scale(), ecorePackage.getEDouble(), "scale", "1", 0, 1, FigureDesign.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getFigureDesign_OffsetX(), ecorePackage.getEDouble(), "offsetX", "0", 0, 1, FigureDesign.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getFigureDesign_OffsetY(), ecorePackage.getEDouble(), "offsetY", "0", 0, 1, FigureDesign.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);

		initEClass(badgeDesignEClass, BadgeDesign.class, "BadgeDesign", !IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);
		initEAttribute(getBadgeDesign_Corner(), this.getCorner(), "corner", "topRight", 0, 1, BadgeDesign.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getBadgeDesign_Figure(), ecorePackage.getEString(), "figure", null, 1, 1, BadgeDesign.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getBadgeDesign_Color(), ecorePackage.getEString(), "color", null, 1, 1, BadgeDesign.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);

		// Initialize enums and add enum literals
		initEEnum(cornerEEnum, Corner.class, "Corner");
		addEEnumLiteral(cornerEEnum, Corner.TOP_LEFT);
		addEEnumLiteral(cornerEEnum, Corner.TOP_RIGHT);
		addEEnumLiteral(cornerEEnum, Corner.BOTTOM_LEFT);
		addEEnumLiteral(cornerEEnum, Corner.BOTTOM_RIGHT);

		initEEnum(columnAlignmentEEnum, ColumnAlignment.class, "ColumnAlignment");
		addEEnumLiteral(columnAlignmentEEnum, ColumnAlignment.AUTO);
		addEEnumLiteral(columnAlignmentEEnum, ColumnAlignment.LEFT);
		addEEnumLiteral(columnAlignmentEEnum, ColumnAlignment.CENTER);
		addEEnumLiteral(columnAlignmentEEnum, ColumnAlignment.RIGHT);

		initEEnum(preferenceKindEEnum, PreferenceKind.class, "PreferenceKind");
		addEEnumLiteral(preferenceKindEEnum, PreferenceKind.BOOLEAN);
		addEEnumLiteral(preferenceKindEEnum, PreferenceKind.STRING);
		addEEnumLiteral(preferenceKindEEnum, PreferenceKind.INTEGER);
		addEEnumLiteral(preferenceKindEEnum, PreferenceKind.CHOICE);

		initEEnum(diagramLayoutEEnum, DiagramLayout.class, "DiagramLayout");
		addEEnumLiteral(diagramLayoutEEnum, DiagramLayout.TREE);
		addEEnumLiteral(diagramLayoutEEnum, DiagramLayout.SPRING);
		addEEnumLiteral(diagramLayoutEEnum, DiagramLayout.GRID);
		addEEnumLiteral(diagramLayoutEEnum, DiagramLayout.RADIAL);
		addEEnumLiteral(diagramLayoutEEnum, DiagramLayout.MANUAL);

		initEEnum(nodeShapeEEnum, NodeShape.class, "NodeShape");
		addEEnumLiteral(nodeShapeEEnum, NodeShape.RECTANGLE);
		addEEnumLiteral(nodeShapeEEnum, NodeShape.ROUNDED);
		addEEnumLiteral(nodeShapeEEnum, NodeShape.ELLIPSE);

		initEEnum(lineStyleEEnum, LineStyle.class, "LineStyle");
		addEEnumLiteral(lineStyleEEnum, LineStyle.SOLID);
		addEEnumLiteral(lineStyleEEnum, LineStyle.DASHED);
		addEEnumLiteral(lineStyleEEnum, LineStyle.DOTTED);

		initEEnum(arrowStyleEEnum, ArrowStyle.class, "ArrowStyle");
		addEEnumLiteral(arrowStyleEEnum, ArrowStyle.OPEN);
		addEEnumLiteral(arrowStyleEEnum, ArrowStyle.CLOSED);
		addEEnumLiteral(arrowStyleEEnum, ArrowStyle.DIAMOND);
		addEEnumLiteral(arrowStyleEEnum, ArrowStyle.NONE);

		initEEnum(iconShapeEEnum, IconShape.class, "IconShape");
		addEEnumLiteral(iconShapeEEnum, IconShape.CIRCLE);
		addEEnumLiteral(iconShapeEEnum, IconShape.SQUARE);
		addEEnumLiteral(iconShapeEEnum, IconShape.PENTAGON);
		addEEnumLiteral(iconShapeEEnum, IconShape.HEXAGON);
		addEEnumLiteral(iconShapeEEnum, IconShape.OCTAGON);

		initEEnum(figureFontEEnum, FigureFont.class, "FigureFont");
		addEEnumLiteral(figureFontEEnum, FigureFont.JOST);
		addEEnumLiteral(figureFontEEnum, FigureFont.INTER);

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
			   "documentation", "A Vernacular model file: how an application presents a domain model and how users interact with it, kept apart from the model\'s .ecore. Classes and features are named within the described package, so a new model version only breaks the file if names change."
		   });
		addAnnotation
		  (vernacularModelEClass,
		   source,
		   new String[] {
			   "documentation", "The root of a Vernacular model file: a list for each context, whose entries name the class they are about."
		   });
		addAnnotation
		  (getVernacularModel_PackageURI(),
		   source,
		   new String[] {
			   "documentation", "The nsURI of the package the file describes, without the model version segment that Cambium adds."
		   });
		addAnnotation
		  (getVernacularModel_ModelVersion(),
		   source,
		   new String[] {
			   "documentation", "The model version the file was last checked against, such as 2.0.0."
		   });
		addAnnotation
		  (getVernacularModel_Language(),
		   source,
		   new String[] {
			   "documentation", "What classes and their features are called."
		   });
		addAnnotation
		  (getVernacularModel_Enums(),
		   source,
		   new String[] {
			   "documentation", "What enumerations\' values are called."
		   });
		addAnnotation
		  (getVernacularModel_Icons(),
		   source,
		   new String[] {
			   "documentation", "What objects look like."
		   });
		addAnnotation
		  (getVernacularModel_Navigation(),
		   source,
		   new String[] {
			   "documentation", "How users find objects in the navigator."
		   });
		addAnnotation
		  (getVernacularModel_Forms(),
		   source,
		   new String[] {
			   "documentation", "How objects are filled in."
		   });
		addAnnotation
		  (getVernacularModel_Tables(),
		   source,
		   new String[] {
			   "documentation", "How objects are listed and compared."
		   });
		addAnnotation
		  (getVernacularModel_Diagrams(),
		   source,
		   new String[] {
			   "documentation", "How objects are drawn."
		   });
		addAnnotation
		  (getVernacularModel_Actions(),
		   source,
		   new String[] {
			   "documentation", "What users can do to objects."
		   });
		addAnnotation
		  (getVernacularModel_Privacy(),
		   source,
		   new String[] {
			   "documentation", "What is private about objects."
		   });
		addAnnotation
		  (getVernacularModel_Preferences(),
		   source,
		   new String[] {
			   "documentation", "The application\'s preferences, which its preference page shows and conditions and label templates read as $name."
		   });
		addAnnotation
		  (getVernacularModel_Palette(),
		   source,
		   new String[] {
			   "documentation", "The application\'s colors, for its icons."
		   });
		addAnnotation
		  (classEntryEClass,
		   source,
		   new String[] {
			   "documentation", "What one context says about one class. Each context has its own entry for a class, and they share nothing but the class\'s name."
		   });
		addAnnotation
		  (getClassEntry_Target(),
		   source,
		   new String[] {
			   "documentation", "The class the entry names, or none if the model has no such class. Found by the name, and set by writing it: the file stores only names."
		   });
		addAnnotation
		  (featureEntryEClass,
		   source,
		   new String[] {
			   "documentation", "What one context says about one feature of an entry\'s class."
		   });
		addAnnotation
		  (getFeatureEntry_Target(),
		   source,
		   new String[] {
			   "documentation", "The feature the entry names, found by the name and set by writing it."
		   });
		addAnnotation
		  (classLanguageEClass,
		   source,
		   new String[] {
			   "documentation", "What a class and its features are called: labels, names and descriptions."
		   });
		addAnnotation
		  (getClassLanguage_Label(),
		   source,
		   new String[] {
			   "documentation", "The label template for the class and its subclasses. Text starting with % is a key looked up in the properties file beside the Vernacular model file."
		   });
		addAnnotation
		  (getClassLanguage_Tooltip(),
		   source,
		   new String[] {
			   "documentation", "The tooltip template for the class and its subclasses: the text shown when the pointer rests on one of its objects. Text starting with % is a key looked up in the properties file beside the Vernacular model file."
		   });
		addAnnotation
		  (getClassLanguage_DisplayName(),
		   source,
		   new String[] {
			   "documentation", "The singular name shown for the class, such as in wizards and New Child menus. A name starting with % is a key looked up in the properties file beside the Vernacular model file."
		   });
		addAnnotation
		  (getClassLanguage_PluralName(),
		   source,
		   new String[] {
			   "documentation", "The plural name shown for the class, such as on group nodes. A name starting with % is a key looked up in the properties file beside the Vernacular model file."
		   });
		addAnnotation
		  (getClassLanguage_Description(),
		   source,
		   new String[] {
			   "documentation", "Help text describing it, shown in wizards and the property sheet. A description starting with % is a key looked up in the properties file beside the Vernacular model file."
		   });
		addAnnotation
		  (getClassLanguage_Features(),
		   source,
		   new String[] {
			   "documentation", "What the class\'s features are called."
		   });
		addAnnotation
		  (featureLanguageEClass,
		   source,
		   new String[] {
			   "documentation", "What a feature is called."
		   });
		addAnnotation
		  (getFeatureLanguage_DisplayName(),
		   source,
		   new String[] {
			   "documentation", "The name shown for it, such as in wizards and the property sheet. A name starting with % is a key looked up in the properties file beside the Vernacular model file."
		   });
		addAnnotation
		  (getFeatureLanguage_Description(),
		   source,
		   new String[] {
			   "documentation", "Help text describing it, shown in wizards and the property sheet. A description starting with % is a key looked up in the properties file beside the Vernacular model file."
		   });
		addAnnotation
		  (classIconsEClass,
		   source,
		   new String[] {
			   "documentation", "What a class\'s objects look like."
		   });
		addAnnotation
		  (getClassIcons_Image(),
		   source,
		   new String[] {
			   "documentation", "The icon for the class and its subclasses, as a path relative to the Vernacular model file or a URI."
		   });
		addAnnotation
		  (getClassIcons_Decorators(),
		   source,
		   new String[] {
			   "documentation", "Images drawn in a corner of the icon of the class and its subclasses while a condition holds; the subclasses add their own."
		   });
		addAnnotation
		  (getClassIcons_Icon(),
		   source,
		   new String[] {
			   "documentation", "The design that the image is made from. An image without one was made elsewhere."
		   });
		addAnnotation
		  (getClassIcons_Features(),
		   source,
		   new String[] {
			   "documentation", "What the group and partition nodes of the class\'s references look like."
		   });
		addAnnotation
		  (featureIconsEClass,
		   source,
		   new String[] {
			   "documentation", "What the nodes that hold a many-valued containment reference\'s values look like in the navigator."
		   });
		addAnnotation
		  (getFeatureIcons_Image(),
		   source,
		   new String[] {
			   "documentation", "The icon of the reference\'s group node, as a path relative to the Vernacular model file or a URI."
		   });
		addAnnotation
		  (getFeatureIcons_Icon(),
		   source,
		   new String[] {
			   "documentation", "The design that the image is made from. An image without one was made elsewhere."
		   });
		addAnnotation
		  (getFeatureIcons_PartitionImage(),
		   source,
		   new String[] {
			   "documentation", "The icon of the partitions the reference\'s values are split into, as a path relative to the Vernacular model file or a URI."
		   });
		addAnnotation
		  (getFeatureIcons_PartitionIcon(),
		   source,
		   new String[] {
			   "documentation", "The design that the partitions\' image is made from. An image without one was made elsewhere."
		   });
		addAnnotation
		  (getFeatureIcons_Decorators(),
		   source,
		   new String[] {
			   "documentation", "Images drawn in a corner of the reference\'s group node while a condition on the object that has the reference holds."
		   });
		addAnnotation
		  (classNavigationEClass,
		   source,
		   new String[] {
			   "documentation", "How a class\'s objects are found in the navigator."
		   });
		addAnnotation
		  (getClassNavigation_Hidden(),
		   source,
		   new String[] {
			   "documentation", "Whether objects of the class and its subclasses are left out of the navigator. Counts, deletion and the model still see them."
		   });
		addAnnotation
		  (getClassNavigation_Filters(),
		   source,
		   new String[] {
			   "documentation", "Filters the user can switch in the navigator, hiding objects of the class and its subclasses that meet a condition."
		   });
		addAnnotation
		  (getClassNavigation_GroupReferences(),
		   source,
		   new String[] {
			   "documentation", "Whether the class groups those of its many-valued containment references that have no grouping of their own."
		   });
		addAnnotation
		  (getClassNavigation_Features(),
		   source,
		   new String[] {
			   "documentation", "How the values of the class\'s references are arranged."
		   });
		addAnnotation
		  (getClassNavigation_ShowRoot(),
		   source,
		   new String[] {
			   "documentation", "Whether each navigator tab shows the root object itself at the top, with the tab\'s lists below it, so its own menu is at hand. Without it, a tab shows only what is in the root."
		   });
		addAnnotation
		  (getClassNavigation_HideEmptyGroups(),
		   source,
		   new String[] {
			   "documentation", "Whether the group of a list with nothing to show is left out of the tree until it has something. New Child on the object still offers what the group would. Subclasses inherit it. Without it, empty groups show."
		   });
		addAnnotation
		  (featureNavigationEClass,
		   source,
		   new String[] {
			   "documentation", "How a reference\'s values are arranged in the navigator."
		   });
		addAnnotation
		  (getFeatureNavigation_Order(),
		   source,
		   new String[] {
			   "documentation", "How the navigator orders a reference\'s values: label, or a path such as title, optionally followed by descending. The model keeps its own order."
		   });
		addAnnotation
		  (classFormsEClass,
		   source,
		   new String[] {
			   "documentation", "How a class\'s objects are filled in."
		   });
		addAnnotation
		  (getClassForms_Form(),
		   source,
		   new String[] {
			   "documentation", "The pages of the form for an existing object, such as in the Form view, when they should differ from its wizard\'s. Without them, the form uses the wizard\'s pages. Inherited by subclasses."
		   });
		addAnnotation
		  (getClassForms_Features(),
		   source,
		   new String[] {
			   "documentation", "How the class\'s features are edited."
		   });
		addAnnotation
		  (featureFormsEClass,
		   source,
		   new String[] {
			   "documentation", "How a feature is edited, wherever it is: in forms, wizards, tables and the property sheet."
		   });
		addAnnotation
		  (getFeatureForms_Editor(),
		   source,
		   new String[] {
			   "documentation", "The name of the property editor for the feature."
		   });
		addAnnotation
		  (getFeatureForms_ReadOnlyWhen(),
		   source,
		   new String[] {
			   "documentation", "A condition of the object, as for decorators, under which the feature can\'t be changed, such as checkedOut or status = lost."
		   });
		addAnnotation
		  (classTablesEClass,
		   source,
		   new String[] {
			   "documentation", "How a class\'s objects are listed in tables, and what is below them in tree-tables."
		   });
		addAnnotation
		  (classDiagramsEClass,
		   source,
		   new String[] {
			   "documentation", "The diagrams a class\'s objects can be opened as."
		   });
		addAnnotation
		  (getClassDiagrams_Diagrams(),
		   source,
		   new String[] {
			   "documentation", "The diagrams that objects of the class, and of its subclasses, can be opened as."
		   });
		addAnnotation
		  (classActionsEClass,
		   source,
		   new String[] {
			   "documentation", "What users can do to a class\'s objects."
		   });
		addAnnotation
		  (getClassActions_Actions(),
		   source,
		   new String[] {
			   "documentation", "Actions offered in context menus for objects of the class and its subclasses, each setting attributes to fixed values."
		   });
		addAnnotation
		  (classPrivacyEClass,
		   source,
		   new String[] {
			   "documentation", "What is private about a class\'s objects."
		   });
		addAnnotation
		  (getClassPrivacy_Features(),
		   source,
		   new String[] {
			   "documentation", "Which of the class\'s features are private."
		   });
		addAnnotation
		  (featurePrivacyEClass,
		   source,
		   new String[] {
			   "documentation", "Whether a feature is private."
		   });
		addAnnotation
		  (getFeaturePrivacy_Private(),
		   source,
		   new String[] {
			   "documentation", "Whether the feature\'s values are about someone, and stay out of what leaves the application for another purpose, such as a problem report. They are unless this is false. Of a containment reference, everything in the objects it holds is private too."
		   });
		addAnnotation
		  (decoratorSettingsEClass,
		   source,
		   new String[] {
			   "documentation", "An image drawn in a corner of an icon while a condition holds. Of the decorators whose conditions hold, the one with the highest priority is drawn in each corner."
		   });
		addAnnotation
		  (getDecoratorSettings_Condition(),
		   source,
		   new String[] {
			   "documentation", "When the image is drawn: PATH (a boolean is true or a value is set), no PATH, PATH = LITERAL, or any PATH: CONDITION."
		   });
		addAnnotation
		  (getDecoratorSettings_Image(),
		   source,
		   new String[] {
			   "documentation", "The image, as a path relative to the Vernacular model file or a URI."
		   });
		addAnnotation
		  (getDecoratorSettings_Icon(),
		   source,
		   new String[] {
			   "documentation", "The design that the image is made from. An image without one was made elsewhere."
		   });
		addAnnotation
		  (actionSettingsEClass,
		   source,
		   new String[] {
			   "documentation", "An action that sets attributes of the selected objects to fixed values, on one object or several at once."
		   });
		addAnnotation
		  (getActionSettings_Id(),
		   source,
		   new String[] {
			   "documentation", "The action\'s id, which Eclipse commands name it by; made from the label if not given, as in mark-as-lost."
		   });
		addAnnotation
		  (getActionSettings_Label(),
		   source,
		   new String[] {
			   "documentation", "The text in the menu. A label starting with % is a key looked up in the properties file beside the Vernacular model file."
		   });
		addAnnotation
		  (getActionSettings_Values(),
		   source,
		   new String[] {
			   "documentation", "What it sets: FEATURE = VALUE separated by commas, such as lost = true, shelf = null."
		   });
		addAnnotation
		  (getActionSettings_Condition(),
		   source,
		   new String[] {
			   "documentation", "A decorator condition every selected object must meet for the action to be enabled, such as not lost; always enabled if not given."
		   });
		addAnnotation
		  (getActionSettings_Image(),
		   source,
		   new String[] {
			   "documentation", "The icon beside the action in menus, as a path relative to the Vernacular model file or a URI."
		   });
		addAnnotation
		  (getActionSettings_Icon(),
		   source,
		   new String[] {
			   "documentation", "The design that the image is made from. An image without one was made elsewhere."
		   });
		addAnnotation
		  (filterSettingsEClass,
		   source,
		   new String[] {
			   "documentation", "A navigator filter: while it is on, objects that meet its condition are not shown. Filters with the same name are switched together."
		   });
		addAnnotation
		  (getFilterSettings_Name(),
		   source,
		   new String[] {
			   "documentation", "The name shown in the navigator\'s menu. A name starting with % is a key looked up in the properties file beside the Vernacular model file."
		   });
		addAnnotation
		  (getFilterSettings_Condition(),
		   source,
		   new String[] {
			   "documentation", "When an object is hidden, written as a decorator\'s condition is."
		   });
		addAnnotation
		  (getFilterSettings_On(),
		   source,
		   new String[] {
			   "documentation", "Whether the filter is on when the application starts."
		   });
		addAnnotation
		  (getNavigatorTab_Title(),
		   source,
		   new String[] {
			   "documentation", "The tab\'s title. Text starting with % is a key looked up in the properties file beside the Vernacular model file."
		   });
		addAnnotation
		  (getNavigatorTab_Targets(),
		   source,
		   new String[] {
			   "documentation", "The references the tab names, found by their names and set by writing them. Names that aren\'t found are left out, and kept when this is set."
		   });
		addAnnotation
		  (getColumn_Width(),
		   source,
		   new String[] {
			   "documentation", "How wide the column is at first, in pixels, or 0 for the usual width. A width that the user gives it comes first."
		   });
		addAnnotation
		  (getColumn_Alignment(),
		   source,
		   new String[] {
			   "documentation", "How the column\'s header and cells are aligned. The first column of a tree-table holds the tree and stays left-aligned."
		   });
		addAnnotation
		  (columnAlignmentEEnum,
		   source,
		   new String[] {
			   "documentation", "How a column\'s cells are aligned: auto is left, except that browsers align numbers right."
		   });
		addAnnotation
		  (getFeatureColumn_Target(),
		   source,
		   new String[] {
			   "documentation", "The feature the column names, or none for a path. Found by the name and set by writing it."
		   });
		addAnnotation
		  (wizardPageEClass,
		   source,
		   new String[] {
			   "documentation", "A page of the wizard for a new object: its features in one column, then its sections. Together, a class\'s pages are its layout, which its subclasses use unless they have their own."
		   });
		addAnnotation
		  (getWizardPage_Title(),
		   source,
		   new String[] {
			   "documentation", "The page\'s title. Text starting with % is a key looked up in the properties file beside the Vernacular model file."
		   });
		addAnnotation
		  (getWizardPage_Features(),
		   source,
		   new String[] {
			   "documentation", "Features filled in on the page, one per row, before its sections."
		   });
		addAnnotation
		  (getWizardPage_Targets(),
		   source,
		   new String[] {
			   "documentation", "The features the page names, found by their names and set by writing them. Names that aren\'t found are left out, and kept when this is set."
		   });
		addAnnotation
		  (getWizardPage_Condition(),
		   source,
		   new String[] {
			   "documentation", "When the page is shown, as a decorator\'s condition is written, such as format = ebook; always shown if not given."
		   });
		addAnnotation
		  (sectionEClass,
		   source,
		   new String[] {
			   "documentation", "Part of a wizard page that lays out its fields in one or more columns, under a title if it has one."
		   });
		addAnnotation
		  (getSection_Title(),
		   source,
		   new String[] {
			   "documentation", "The section\'s title. Text starting with % is a key looked up in the properties file beside the Vernacular model file."
		   });
		addAnnotation
		  (getSection_Columns(),
		   source,
		   new String[] {
			   "documentation", "How many fields are laid out side by side."
		   });
		addAnnotation
		  (getSection_Condition(),
		   source,
		   new String[] {
			   "documentation", "When the section is shown, as a decorator\'s condition is written; always shown if not given."
		   });
		addAnnotation
		  (fieldEClass,
		   source,
		   new String[] {
			   "documentation", "One field of a section."
		   });
		addAnnotation
		  (getField_Feature(),
		   source,
		   new String[] {
			   "documentation", "The feature to fill in, or a path such as author.name, whose value is shown but not edited."
		   });
		addAnnotation
		  (getField_Target(),
		   source,
		   new String[] {
			   "documentation", "The feature the field names, or none for a path. Found by the name and set by writing it."
		   });
		addAnnotation
		  (getField_Widget(),
		   source,
		   new String[] {
			   "documentation", "The name of the value editor to use, such as multiLine; the feature\'s own if not given."
		   });
		addAnnotation
		  (getField_Label(),
		   source,
		   new String[] {
			   "documentation", "The field\'s label; the feature\'s display name if not given. A label starting with % is a key looked up in the properties file beside the Vernacular model file."
		   });
		addAnnotation
		  (getField_Help(),
		   source,
		   new String[] {
			   "documentation", "Help text for the field; the feature\'s description if not given. Text starting with % is a key looked up in the properties file beside the Vernacular model file."
		   });
		addAnnotation
		  (getField_Condition(),
		   source,
		   new String[] {
			   "documentation", "When the field is shown, as a decorator\'s condition is written; always shown if not given."
		   });
		addAnnotation
		  (getField_EnabledWhen(),
		   source,
		   new String[] {
			   "documentation", "When the field can be changed, as a decorator\'s condition is written; always, unless the feature is read-only, if not given."
		   });
		addAnnotation
		  (groupingEClass,
		   source,
		   new String[] {
			   "documentation", "Whether a many-valued containment reference\'s values are shown under a group node."
		   });
		addAnnotation
		  (getGrouping_Label(),
		   source,
		   new String[] {
			   "documentation", "The group node\'s name, or a label template on its owner, such as Books ({books#}); the reference\'s name when unset. Text starting with % is a key looked up in the properties file beside the Vernacular model file."
		   });
		addAnnotation
		  (enumLanguageEClass,
		   source,
		   new String[] {
			   "documentation", "The settings for one enumeration of the described package."
		   });
		addAnnotation
		  (getEnumLanguage_Target(),
		   source,
		   new String[] {
			   "documentation", "The enumeration the entry names, found by the name and set by writing it."
		   });
		addAnnotation
		  (literalLanguageEClass,
		   source,
		   new String[] {
			   "documentation", "The settings for one value of an enumeration, named by the literal\'s name."
		   });
		addAnnotation
		  (getLiteralLanguage_Target(),
		   source,
		   new String[] {
			   "documentation", "The value the entry names, found by the name and set by writing it."
		   });
		addAnnotation
		  (getLiteralLanguage_DisplayName(),
		   source,
		   new String[] {
			   "documentation", "The name shown for it, such as in wizards and the property sheet. A name starting with % is a key looked up in the properties file beside the Vernacular model file."
		   });
		addAnnotation
		  (getLiteralLanguage_Description(),
		   source,
		   new String[] {
			   "documentation", "Help text describing it, shown in wizards and the property sheet. A description starting with % is a key looked up in the properties file beside the Vernacular model file."
		   });
		addAnnotation
		  (preferenceSettingsEClass,
		   source,
		   new String[] {
			   "documentation", "A typed setting the user can change on the application\'s preference page."
		   });
		addAnnotation
		  (getPreferenceSettings_Name(),
		   source,
		   new String[] {
			   "documentation", "The name conditions and label templates use, after $: a Java identifier."
		   });
		addAnnotation
		  (getPreferenceSettings_DefaultValue(),
		   source,
		   new String[] {
			   "documentation", "Its value until the user changes it, as text; unset means false, 0, empty or the first choice."
		   });
		addAnnotation
		  (getPreferenceSettings_Label(),
		   source,
		   new String[] {
			   "documentation", "What the preference page calls it; unset, a name made from its name. A label starting with % is a key looked up in the properties file beside the Vernacular model file."
		   });
		addAnnotation
		  (getPreferenceSettings_Category(),
		   source,
		   new String[] {
			   "documentation", "The preference page it is on; unset, the application\'s main page."
		   });
		addAnnotation
		  (getPreferenceSettings_Choices(),
		   source,
		   new String[] {
			   "documentation", "The values a choice offers."
		   });
		addAnnotation
		  (diagramSettingsEClass,
		   source,
		   new String[] {
			   "documentation", "A diagram that any object of the class, or of a subclass, can be opened as: which objects are its nodes, which references its edges, and how it is laid out."
		   });
		addAnnotation
		  (getDiagramSettings_Name(),
		   source,
		   new String[] {
			   "documentation", "The diagram name shown to users, such as Writers and books; unique among the class\'s diagrams. A name starting with % is a key looked up in the properties file beside the Vernacular model file."
		   });
		addAnnotation
		  (getDiagramSettings_Layout(),
		   source,
		   new String[] {
			   "documentation", "How nodes are placed: by a Zest layout algorithm, or by hand. Positions moved by hand are kept either way."
		   });
		addAnnotation
		  (getDiagramSettings_Nodes(),
		   source,
		   new String[] {
			   "documentation", "The nodes shown, each from a path starting at the diagram\'s root object."
		   });
		addAnnotation
		  (getDiagramSettings_Edges(),
		   source,
		   new String[] {
			   "documentation", "The references shown as lines between nodes."
		   });
		addAnnotation
		  (nodeSettingsEClass,
		   source,
		   new String[] {
			   "documentation", "Objects shown as boxes: those a path reaches, optionally only those of one class, with their style."
		   });
		addAnnotation
		  (getNodeSettings_Path(),
		   source,
		   new String[] {
			   "documentation", "The path to the objects, from the diagram\'s root object or, for a nested node, from the node around it, such as books."
		   });
		addAnnotation
		  (getNodeSettings_Type(),
		   source,
		   new String[] {
			   "documentation", "Only objects of this class, or a subclass, are shown, such as Novel; all that the path reaches if not given."
		   });
		addAnnotation
		  (getNodeSettings_TypeTarget(),
		   source,
		   new String[] {
			   "documentation", "The class the node\'s type names, found by the name and set by writing it."
		   });
		addAnnotation
		  (getNodeSettings_Tool(),
		   source,
		   new String[] {
			   "documentation", "Whether the palette has a tool for creating these objects; it does when not given and the path is one containment reference."
		   });
		addAnnotation
		  (getNodeSettings_Shape(),
		   source,
		   new String[] {
			   "documentation", "The shape of the box."
		   });
		addAnnotation
		  (getNodeSettings_Width(),
		   source,
		   new String[] {
			   "documentation", "The box\'s width in pixels; fitted to the label if not given."
		   });
		addAnnotation
		  (getNodeSettings_Height(),
		   source,
		   new String[] {
			   "documentation", "The box\'s height in pixels; fitted to the label if not given."
		   });
		addAnnotation
		  (getNodeSettings_Foreground(),
		   source,
		   new String[] {
			   "documentation", "The color of the text and outline, as #rrggbb."
		   });
		addAnnotation
		  (getNodeSettings_DarkForeground(),
		   source,
		   new String[] {
			   "documentation", "The foreground in the dark theme, as #rrggbb; a diagram with a color that has none keeps its light canvas there."
		   });
		addAnnotation
		  (getNodeSettings_Background(),
		   source,
		   new String[] {
			   "documentation", "The fill color, as #rrggbb."
		   });
		addAnnotation
		  (getNodeSettings_DarkBackground(),
		   source,
		   new String[] {
			   "documentation", "The background in the dark theme, as #rrggbb; a diagram with a color that has none keeps its light canvas there."
		   });
		addAnnotation
		  (getNodeSettings_Styles(),
		   source,
		   new String[] {
			   "documentation", "Changes to the style while a condition holds; later ones win."
		   });
		addAnnotation
		  (getNodeSettings_Nodes(),
		   source,
		   new String[] {
			   "documentation", "Nodes nested inside this one, in a compartment, with paths from its object."
		   });
		addAnnotation
		  (getNodeSettings_ToolLabel(),
		   source,
		   new String[] {
			   "documentation", "The name of the palette\'s tool for creating these objects; their class\'s name if not given."
		   });
		addAnnotation
		  (getNodeSettings_ToolImage(),
		   source,
		   new String[] {
			   "documentation", "The icon of the palette\'s tool for creating these objects, as a path relative to the Vernacular model file or a URI; their class\'s icon if not given."
		   });
		addAnnotation
		  (getNodeSettings_ToolIcon(),
		   source,
		   new String[] {
			   "documentation", "The design that the tool\'s image is made from. An image without one was made elsewhere."
		   });
		addAnnotation
		  (edgeSettingsEClass,
		   source,
		   new String[] {
			   "documentation", "A reference shown as lines from each node of a class to the nodes it refers to."
		   });
		addAnnotation
		  (getEdgeSettings_Source(),
		   source,
		   new String[] {
			   "documentation", "The class whose objects the lines start from, such as Book."
		   });
		addAnnotation
		  (getEdgeSettings_SourceTarget(),
		   source,
		   new String[] {
			   "documentation", "The class the edge\'s source names, found by the name and set by writing it."
		   });
		addAnnotation
		  (getEdgeSettings_Reference(),
		   source,
		   new String[] {
			   "documentation", "The reference of that class the lines show, such as author."
		   });
		addAnnotation
		  (getEdgeSettings_ReferenceTarget(),
		   source,
		   new String[] {
			   "documentation", "The reference the edge names, found by the name and set by writing it."
		   });
		addAnnotation
		  (getEdgeSettings_Tool(),
		   source,
		   new String[] {
			   "documentation", "Whether the palette has a tool for connecting nodes with this reference; it does when not given and the reference can be changed."
		   });
		addAnnotation
		  (getEdgeSettings_LineStyle(),
		   source,
		   new String[] {
			   "documentation", "How the line is drawn."
		   });
		addAnnotation
		  (getEdgeSettings_LineWidth(),
		   source,
		   new String[] {
			   "documentation", "The line\'s width in pixels; 1 if not given."
		   });
		addAnnotation
		  (getEdgeSettings_Arrow(),
		   source,
		   new String[] {
			   "documentation", "The arrowhead at the end the reference points to."
		   });
		addAnnotation
		  (getEdgeSettings_Foreground(),
		   source,
		   new String[] {
			   "documentation", "The line\'s color, as #rrggbb."
		   });
		addAnnotation
		  (getEdgeSettings_DarkForeground(),
		   source,
		   new String[] {
			   "documentation", "The foreground in the dark theme, as #rrggbb; a diagram with a color that has none keeps its light canvas there."
		   });
		addAnnotation
		  (getEdgeSettings_Styles(),
		   source,
		   new String[] {
			   "documentation", "Changes to the style while a condition, read on the source object, holds; later ones win."
		   });
		addAnnotation
		  (getEdgeSettings_ToolLabel(),
		   source,
		   new String[] {
			   "documentation", "The name of the palette\'s tool for connecting nodes with this reference; the reference\'s name if not given."
		   });
		addAnnotation
		  (getEdgeSettings_ToolImage(),
		   source,
		   new String[] {
			   "documentation", "The icon of the palette\'s tool for connecting nodes with this reference, as a path relative to the Vernacular model file or a URI."
		   });
		addAnnotation
		  (getEdgeSettings_ToolIcon(),
		   source,
		   new String[] {
			   "documentation", "The design that the tool\'s image is made from. An image without one was made elsewhere."
		   });
		addAnnotation
		  (styleSettingsEClass,
		   source,
		   new String[] {
			   "documentation", "A change to a node\'s or an edge\'s style while a condition holds; what it leaves unset stays as it was."
		   });
		addAnnotation
		  (getStyleSettings_Condition(),
		   source,
		   new String[] {
			   "documentation", "The condition, as decorators write it, such as lost or status = lent."
		   });
		addAnnotation
		  (getStyleSettings_Shape(),
		   source,
		   new String[] {
			   "documentation", "A node\'s shape."
		   });
		addAnnotation
		  (getStyleSettings_Foreground(),
		   source,
		   new String[] {
			   "documentation", "The color of a node\'s text and outline, or an edge\'s line, as #rrggbb."
		   });
		addAnnotation
		  (getStyleSettings_DarkForeground(),
		   source,
		   new String[] {
			   "documentation", "The foreground in the dark theme, as #rrggbb; a diagram with a color that has none keeps its light canvas there."
		   });
		addAnnotation
		  (getStyleSettings_Background(),
		   source,
		   new String[] {
			   "documentation", "A node\'s fill color, as #rrggbb."
		   });
		addAnnotation
		  (getStyleSettings_DarkBackground(),
		   source,
		   new String[] {
			   "documentation", "The background in the dark theme, as #rrggbb; a diagram with a color that has none keeps its light canvas there."
		   });
		addAnnotation
		  (getStyleSettings_LineStyle(),
		   source,
		   new String[] {
			   "documentation", "How an edge\'s line is drawn."
		   });
		addAnnotation
		  (getStyleSettings_LineWidth(),
		   source,
		   new String[] {
			   "documentation", "An edge\'s line width in pixels."
		   });
		addAnnotation
		  (diagramLayoutEEnum,
		   source,
		   new String[] {
			   "documentation", "How a diagram places its nodes: by a Zest layout algorithm, or by hand."
		   });
		addAnnotation
		  (nodeShapeEEnum,
		   source,
		   new String[] {
			   "documentation", "The shape of a node\'s box."
		   });
		addAnnotation
		  (lineStyleEEnum,
		   source,
		   new String[] {
			   "documentation", "How an edge\'s line is drawn."
		   });
		addAnnotation
		  (arrowStyleEEnum,
		   source,
		   new String[] {
			   "documentation", "The arrowhead of an edge."
		   });
		addAnnotation
		  (paletteEClass,
		   source,
		   new String[] {
			   "documentation", "The application\'s colors, which its icon designs name."
		   });
		addAnnotation
		  (getPalette_Colors(),
		   source,
		   new String[] {
			   "documentation", "The colors, in the order that generated designs take them."
		   });
		addAnnotation
		  (paletteColorEClass,
		   source,
		   new String[] {
			   "documentation", "A named color."
		   });
		addAnnotation
		  (getPaletteColor_Name(),
		   source,
		   new String[] {
			   "documentation", "What designs call the color."
		   });
		addAnnotation
		  (getPaletteColor_Value(),
		   source,
		   new String[] {
			   "documentation", "The color, as #rrggbb."
		   });
		addAnnotation
		  (iconDesignEClass,
		   source,
		   new String[] {
			   "documentation", "How an icon is drawn: a figure on a shape, with badges in its corners. The image is made from it, as SVG."
		   });
		addAnnotation
		  (getIconDesign_Generated(),
		   source,
		   new String[] {
			   "documentation", "Whether the design was generated and nobody has changed it since. Generating again changes only these."
		   });
		addAnnotation
		  (getIconDesign_Margin(),
		   source,
		   new String[] {
			   "documentation", "The space around the shape, as a percentage of the icon."
		   });
		addAnnotation
		  (getIconDesign_Shape(),
		   source,
		   new String[] {
			   "documentation", "The shape behind the figure; none for a figure alone."
		   });
		addAnnotation
		  (getIconDesign_Figure(),
		   source,
		   new String[] {
			   "documentation", "The letters or picture on the shape."
		   });
		addAnnotation
		  (getIconDesign_Badges(),
		   source,
		   new String[] {
			   "documentation", "Small figures in the corners, which are always there; a decorator depends on a condition."
		   });
		addAnnotation
		  (getIconDesign_Library(),
		   source,
		   new String[] {
			   "documentation", "Where the image comes from, when it is a copy of an icon in a library instead of made from a shape and a figure."
		   });
		addAnnotation
		  (libraryIconEClass,
		   source,
		   new String[] {
			   "documentation", "Where an icon from an icon library comes from."
		   });
		addAnnotation
		  (getLibraryIcon_Path(),
		   source,
		   new String[] {
			   "documentation", "The library and the file in it, such as tango/actions/edit-find.svg."
		   });
		addAnnotation
		  (getLibraryIcon_Source(),
		   source,
		   new String[] {
			   "documentation", "Who made it, or the project or address it was taken from."
		   });
		addAnnotation
		  (getLibraryIcon_License(),
		   source,
		   new String[] {
			   "documentation", "The license it may be used under, such as Apache-2.0."
		   });
		addAnnotation
		  (shapeDesignEClass,
		   source,
		   new String[] {
			   "documentation", "The shape of an icon."
		   });
		addAnnotation
		  (getShapeDesign_Kind(),
		   source,
		   new String[] {
			   "documentation", "Which shape."
		   });
		addAnnotation
		  (getShapeDesign_Fill(),
		   source,
		   new String[] {
			   "documentation", "Its color: a color of the palette by name, or #rrggbb."
		   });
		addAnnotation
		  (getShapeDesign_Tint(),
		   source,
		   new String[] {
			   "documentation", "How much lighter (up to 1) or darker (down to -1) than the fill the shape is, so related icons can share a color."
		   });
		addAnnotation
		  (getShapeDesign_Gradient(),
		   source,
		   new String[] {
			   "documentation", "How much lighter the top and darker the bottom is than the middle, from 0 for a plain color to 1."
		   });
		addAnnotation
		  (getShapeDesign_Stroke(),
		   source,
		   new String[] {
			   "documentation", "The color of its outline: a color of the palette by name, or #rrggbb. A darker fill when unset."
		   });
		addAnnotation
		  (getShapeDesign_StrokeWidth(),
		   source,
		   new String[] {
			   "documentation", "The width of its outline, as a percentage of the icon."
		   });
		addAnnotation
		  (getShapeDesign_CornerRadius(),
		   source,
		   new String[] {
			   "documentation", "How round the corners of a square are, as a percentage of the icon."
		   });
		addAnnotation
		  (figureDesignEClass,
		   source,
		   new String[] {
			   "documentation", "What an icon shows: letters, or a figure from a set."
		   });
		addAnnotation
		  (getFigureDesign_Text(),
		   source,
		   new String[] {
			   "documentation", "One or two letters or digits."
		   });
		addAnnotation
		  (getFigureDesign_Font(),
		   source,
		   new String[] {
			   "documentation", "What the letters look like."
		   });
		addAnnotation
		  (getFigureDesign_Figure(),
		   source,
		   new String[] {
			   "documentation", "A figure instead of letters, as SET/NAME, such as fontawesome/book."
		   });
		addAnnotation
		  (getFigureDesign_Color(),
		   source,
		   new String[] {
			   "documentation", "Its color: a color of the palette by name, or #rrggbb. When unset, white, or black on a light shape."
		   });
		addAnnotation
		  (getFigureDesign_Scale(),
		   source,
		   new String[] {
			   "documentation", "How large it is, compared with the size that fits its shape."
		   });
		addAnnotation
		  (getFigureDesign_OffsetX(),
		   source,
		   new String[] {
			   "documentation", "How far right of the middle it is, as a percentage of the icon."
		   });
		addAnnotation
		  (getFigureDesign_OffsetY(),
		   source,
		   new String[] {
			   "documentation", "How far below the middle it is, as a percentage of the icon."
		   });
		addAnnotation
		  (badgeDesignEClass,
		   source,
		   new String[] {
			   "documentation", "A small figure in a corner of an icon."
		   });
		addAnnotation
		  (getBadgeDesign_Corner(),
		   source,
		   new String[] {
			   "documentation", "Which corner."
		   });
		addAnnotation
		  (getBadgeDesign_Figure(),
		   source,
		   new String[] {
			   "documentation", "The figure, as SET/NAME, such as fontawesome/star."
		   });
		addAnnotation
		  (getBadgeDesign_Color(),
		   source,
		   new String[] {
			   "documentation", "Its color: a color of the palette by name, or #rrggbb."
		   });
		addAnnotation
		  (iconShapeEEnum,
		   source,
		   new String[] {
			   "documentation", "The shapes behind the figures of icons."
		   });
		addAnnotation
		  (figureFontEEnum,
		   source,
		   new String[] {
			   "documentation", "The typefaces of the letters on icons."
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
		  (getClassEntry_Target(),
		   source,
		   new String[] {
		   });
		addAnnotation
		  (getFeatureEntry_Target(),
		   source,
		   new String[] {
		   });
		addAnnotation
		  (getNavigatorTab_Targets(),
		   source,
		   new String[] {
		   });
		addAnnotation
		  (getFeatureColumn_Target(),
		   source,
		   new String[] {
		   });
		addAnnotation
		  (getWizardPage_Targets(),
		   source,
		   new String[] {
		   });
		addAnnotation
		  (getField_Target(),
		   source,
		   new String[] {
		   });
		addAnnotation
		  (getEnumLanguage_Target(),
		   source,
		   new String[] {
		   });
		addAnnotation
		  (getLiteralLanguage_Target(),
		   source,
		   new String[] {
		   });
		addAnnotation
		  (getNodeSettings_TypeTarget(),
		   source,
		   new String[] {
		   });
		addAnnotation
		  (getEdgeSettings_SourceTarget(),
		   source,
		   new String[] {
		   });
		addAnnotation
		  (getEdgeSettings_ReferenceTarget(),
		   source,
		   new String[] {
		   });
	}

} //VernacularPackageImpl

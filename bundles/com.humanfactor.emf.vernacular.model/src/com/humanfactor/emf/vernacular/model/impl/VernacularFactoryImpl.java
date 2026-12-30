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

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EDataType;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;

import org.eclipse.emf.ecore.impl.EFactoryImpl;

import org.eclipse.emf.ecore.plugin.EcorePlugin;

import com.humanfactor.emf.vernacular.model.*;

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
			case VernacularPackage.CLASS_LANGUAGE: return createClassLanguage();
			case VernacularPackage.FEATURE_LANGUAGE: return createFeatureLanguage();
			case VernacularPackage.CLASS_ICONS: return createClassIcons();
			case VernacularPackage.FEATURE_ICONS: return createFeatureIcons();
			case VernacularPackage.CLASS_NAVIGATION: return createClassNavigation();
			case VernacularPackage.FEATURE_NAVIGATION: return createFeatureNavigation();
			case VernacularPackage.CLASS_FORMS: return createClassForms();
			case VernacularPackage.FEATURE_FORMS: return createFeatureForms();
			case VernacularPackage.CLASS_TABLES: return createClassTables();
			case VernacularPackage.CLASS_DIAGRAMS: return createClassDiagrams();
			case VernacularPackage.CLASS_ACTIONS: return createClassActions();
			case VernacularPackage.CLASS_PRIVACY: return createClassPrivacy();
			case VernacularPackage.FEATURE_PRIVACY: return createFeaturePrivacy();
			case VernacularPackage.DECORATOR_SETTINGS: return createDecoratorSettings();
			case VernacularPackage.ACTION_SETTINGS: return createActionSettings();
			case VernacularPackage.FILTER_SETTINGS: return createFilterSettings();
			case VernacularPackage.NAVIGATOR_TAB: return createNavigatorTab();
			case VernacularPackage.LABEL_COLUMN: return createLabelColumn();
			case VernacularPackage.FEATURE_COLUMN: return createFeatureColumn();
			case VernacularPackage.WIZARD_PAGE: return createWizardPage();
			case VernacularPackage.SECTION: return createSection();
			case VernacularPackage.FIELD: return createField();
			case VernacularPackage.GROUPING: return createGrouping();
			case VernacularPackage.NO_PARTITIONS: return createNoPartitions();
			case VernacularPackage.FIXED_SIZE_PARTITIONS: return createFixedSizePartitions();
			case VernacularPackage.CLASSIFIED_PARTITIONS: return createClassifiedPartitions();
			case VernacularPackage.ENUM_LANGUAGE: return createEnumLanguage();
			case VernacularPackage.LITERAL_LANGUAGE: return createLiteralLanguage();
			case VernacularPackage.PREFERENCE_SETTINGS: return createPreferenceSettings();
			case VernacularPackage.DIAGRAM_SETTINGS: return createDiagramSettings();
			case VernacularPackage.NODE_SETTINGS: return createNodeSettings();
			case VernacularPackage.EDGE_SETTINGS: return createEdgeSettings();
			case VernacularPackage.STYLE_SETTINGS: return createStyleSettings();
			case VernacularPackage.PALETTE: return createPalette();
			case VernacularPackage.PALETTE_COLOR: return createPaletteColor();
			case VernacularPackage.ICON_DESIGN: return createIconDesign();
			case VernacularPackage.LIBRARY_ICON: return createLibraryIcon();
			case VernacularPackage.SHAPE_DESIGN: return createShapeDesign();
			case VernacularPackage.FIGURE_DESIGN: return createFigureDesign();
			case VernacularPackage.BADGE_DESIGN: return createBadgeDesign();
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
			case VernacularPackage.COLUMN_ALIGNMENT:
				return createColumnAlignmentFromString(eDataType, initialValue);
			case VernacularPackage.PREFERENCE_KIND:
				return createPreferenceKindFromString(eDataType, initialValue);
			case VernacularPackage.DIAGRAM_LAYOUT:
				return createDiagramLayoutFromString(eDataType, initialValue);
			case VernacularPackage.NODE_SHAPE:
				return createNodeShapeFromString(eDataType, initialValue);
			case VernacularPackage.LINE_STYLE:
				return createLineStyleFromString(eDataType, initialValue);
			case VernacularPackage.ARROW_STYLE:
				return createArrowStyleFromString(eDataType, initialValue);
			case VernacularPackage.ICON_SHAPE:
				return createIconShapeFromString(eDataType, initialValue);
			case VernacularPackage.FIGURE_FONT:
				return createFigureFontFromString(eDataType, initialValue);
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
			case VernacularPackage.COLUMN_ALIGNMENT:
				return convertColumnAlignmentToString(eDataType, instanceValue);
			case VernacularPackage.PREFERENCE_KIND:
				return convertPreferenceKindToString(eDataType, instanceValue);
			case VernacularPackage.DIAGRAM_LAYOUT:
				return convertDiagramLayoutToString(eDataType, instanceValue);
			case VernacularPackage.NODE_SHAPE:
				return convertNodeShapeToString(eDataType, instanceValue);
			case VernacularPackage.LINE_STYLE:
				return convertLineStyleToString(eDataType, instanceValue);
			case VernacularPackage.ARROW_STYLE:
				return convertArrowStyleToString(eDataType, instanceValue);
			case VernacularPackage.ICON_SHAPE:
				return convertIconShapeToString(eDataType, instanceValue);
			case VernacularPackage.FIGURE_FONT:
				return convertFigureFontToString(eDataType, instanceValue);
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
	public ClassLanguage createClassLanguage() {
		ClassLanguageImpl classLanguage = new ClassLanguageImpl();
		return classLanguage;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public FeatureLanguage createFeatureLanguage() {
		FeatureLanguageImpl featureLanguage = new FeatureLanguageImpl();
		return featureLanguage;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public ClassIcons createClassIcons() {
		ClassIconsImpl classIcons = new ClassIconsImpl();
		return classIcons;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public FeatureIcons createFeatureIcons() {
		FeatureIconsImpl featureIcons = new FeatureIconsImpl();
		return featureIcons;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public ClassNavigation createClassNavigation() {
		ClassNavigationImpl classNavigation = new ClassNavigationImpl();
		return classNavigation;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public FeatureNavigation createFeatureNavigation() {
		FeatureNavigationImpl featureNavigation = new FeatureNavigationImpl();
		return featureNavigation;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public ClassForms createClassForms() {
		ClassFormsImpl classForms = new ClassFormsImpl();
		return classForms;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public FeatureForms createFeatureForms() {
		FeatureFormsImpl featureForms = new FeatureFormsImpl();
		return featureForms;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public ClassTables createClassTables() {
		ClassTablesImpl classTables = new ClassTablesImpl();
		return classTables;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public ClassDiagrams createClassDiagrams() {
		ClassDiagramsImpl classDiagrams = new ClassDiagramsImpl();
		return classDiagrams;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public ClassActions createClassActions() {
		ClassActionsImpl classActions = new ClassActionsImpl();
		return classActions;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public ClassPrivacy createClassPrivacy() {
		ClassPrivacyImpl classPrivacy = new ClassPrivacyImpl();
		return classPrivacy;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public FeaturePrivacy createFeaturePrivacy() {
		FeaturePrivacyImpl featurePrivacy = new FeaturePrivacyImpl();
		return featurePrivacy;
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
	public EnumLanguage createEnumLanguage() {
		EnumLanguageImpl enumLanguage = new EnumLanguageImpl();
		return enumLanguage;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public LiteralLanguage createLiteralLanguage() {
		LiteralLanguageImpl literalLanguage = new LiteralLanguageImpl();
		return literalLanguage;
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
	@Override
	public DiagramSettings createDiagramSettings() {
		DiagramSettingsImpl diagramSettings = new DiagramSettingsImpl();
		return diagramSettings;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public NodeSettings createNodeSettings() {
		NodeSettingsImpl nodeSettings = new NodeSettingsImpl();
		return nodeSettings;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EdgeSettings createEdgeSettings() {
		EdgeSettingsImpl edgeSettings = new EdgeSettingsImpl();
		return edgeSettings;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public StyleSettings createStyleSettings() {
		StyleSettingsImpl styleSettings = new StyleSettingsImpl();
		return styleSettings;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public Palette createPalette() {
		PaletteImpl palette = new PaletteImpl();
		return palette;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public PaletteColor createPaletteColor() {
		PaletteColorImpl paletteColor = new PaletteColorImpl();
		return paletteColor;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public IconDesign createIconDesign() {
		IconDesignImpl iconDesign = new IconDesignImpl();
		return iconDesign;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public LibraryIcon createLibraryIcon() {
		LibraryIconImpl libraryIcon = new LibraryIconImpl();
		return libraryIcon;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public ShapeDesign createShapeDesign() {
		ShapeDesignImpl shapeDesign = new ShapeDesignImpl();
		return shapeDesign;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public FigureDesign createFigureDesign() {
		FigureDesignImpl figureDesign = new FigureDesignImpl();
		return figureDesign;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public BadgeDesign createBadgeDesign() {
		BadgeDesignImpl badgeDesign = new BadgeDesignImpl();
		return badgeDesign;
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
	public ColumnAlignment createColumnAlignmentFromString(EDataType eDataType, String initialValue) {
		ColumnAlignment result = ColumnAlignment.get(initialValue);
		if (result == null) throw new IllegalArgumentException("The value '" + initialValue + "' is not a valid enumerator of '" + eDataType.getName() + "'");
		return result;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	public String convertColumnAlignmentToString(EDataType eDataType, Object instanceValue) {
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
	public DiagramLayout createDiagramLayoutFromString(EDataType eDataType, String initialValue) {
		DiagramLayout result = DiagramLayout.get(initialValue);
		if (result == null) throw new IllegalArgumentException("The value '" + initialValue + "' is not a valid enumerator of '" + eDataType.getName() + "'");
		return result;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	public String convertDiagramLayoutToString(EDataType eDataType, Object instanceValue) {
		return instanceValue == null ? null : instanceValue.toString();
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	public NodeShape createNodeShapeFromString(EDataType eDataType, String initialValue) {
		NodeShape result = NodeShape.get(initialValue);
		if (result == null) throw new IllegalArgumentException("The value '" + initialValue + "' is not a valid enumerator of '" + eDataType.getName() + "'");
		return result;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	public String convertNodeShapeToString(EDataType eDataType, Object instanceValue) {
		return instanceValue == null ? null : instanceValue.toString();
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	public LineStyle createLineStyleFromString(EDataType eDataType, String initialValue) {
		LineStyle result = LineStyle.get(initialValue);
		if (result == null) throw new IllegalArgumentException("The value '" + initialValue + "' is not a valid enumerator of '" + eDataType.getName() + "'");
		return result;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	public String convertLineStyleToString(EDataType eDataType, Object instanceValue) {
		return instanceValue == null ? null : instanceValue.toString();
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	public ArrowStyle createArrowStyleFromString(EDataType eDataType, String initialValue) {
		ArrowStyle result = ArrowStyle.get(initialValue);
		if (result == null) throw new IllegalArgumentException("The value '" + initialValue + "' is not a valid enumerator of '" + eDataType.getName() + "'");
		return result;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	public String convertArrowStyleToString(EDataType eDataType, Object instanceValue) {
		return instanceValue == null ? null : instanceValue.toString();
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	public IconShape createIconShapeFromString(EDataType eDataType, String initialValue) {
		IconShape result = IconShape.get(initialValue);
		if (result == null) throw new IllegalArgumentException("The value '" + initialValue + "' is not a valid enumerator of '" + eDataType.getName() + "'");
		return result;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	public String convertIconShapeToString(EDataType eDataType, Object instanceValue) {
		return instanceValue == null ? null : instanceValue.toString();
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	public FigureFont createFigureFontFromString(EDataType eDataType, String initialValue) {
		FigureFont result = FigureFont.get(initialValue);
		if (result == null) throw new IllegalArgumentException("The value '" + initialValue + "' is not a valid enumerator of '" + eDataType.getName() + "'");
		return result;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	public String convertFigureFontToString(EDataType eDataType, Object instanceValue) {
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

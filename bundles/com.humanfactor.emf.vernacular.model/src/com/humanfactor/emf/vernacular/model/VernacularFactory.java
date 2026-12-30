/**
 * Copyright (c) 2026 Vernacular contributors.
 * 
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0.
 * 
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.model;

import org.eclipse.emf.ecore.EFactory;

/**
 * <!-- begin-user-doc -->
 * The <b>Factory</b> for the model.
 * It provides a create method for each non-abstract class of the model.
 * <!-- end-user-doc -->
 * @see com.humanfactor.emf.vernacular.model.VernacularPackage
 * @generated
 */
public interface VernacularFactory extends EFactory {
	/**
	 * The singleton instance of the factory.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	VernacularFactory eINSTANCE = com.humanfactor.emf.vernacular.model.impl.VernacularFactoryImpl.init();

	/**
	 * Returns a new object of class '<em>Model</em>'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return a new object of class '<em>Model</em>'.
	 * @generated
	 */
	VernacularModel createVernacularModel();

	/**
	 * Returns a new object of class '<em>Class Language</em>'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return a new object of class '<em>Class Language</em>'.
	 * @generated
	 */
	ClassLanguage createClassLanguage();

	/**
	 * Returns a new object of class '<em>Feature Language</em>'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return a new object of class '<em>Feature Language</em>'.
	 * @generated
	 */
	FeatureLanguage createFeatureLanguage();

	/**
	 * Returns a new object of class '<em>Class Icons</em>'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return a new object of class '<em>Class Icons</em>'.
	 * @generated
	 */
	ClassIcons createClassIcons();

	/**
	 * Returns a new object of class '<em>Feature Icons</em>'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return a new object of class '<em>Feature Icons</em>'.
	 * @generated
	 */
	FeatureIcons createFeatureIcons();

	/**
	 * Returns a new object of class '<em>Class Navigation</em>'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return a new object of class '<em>Class Navigation</em>'.
	 * @generated
	 */
	ClassNavigation createClassNavigation();

	/**
	 * Returns a new object of class '<em>Feature Navigation</em>'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return a new object of class '<em>Feature Navigation</em>'.
	 * @generated
	 */
	FeatureNavigation createFeatureNavigation();

	/**
	 * Returns a new object of class '<em>Class Forms</em>'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return a new object of class '<em>Class Forms</em>'.
	 * @generated
	 */
	ClassForms createClassForms();

	/**
	 * Returns a new object of class '<em>Feature Forms</em>'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return a new object of class '<em>Feature Forms</em>'.
	 * @generated
	 */
	FeatureForms createFeatureForms();

	/**
	 * Returns a new object of class '<em>Class Tables</em>'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return a new object of class '<em>Class Tables</em>'.
	 * @generated
	 */
	ClassTables createClassTables();

	/**
	 * Returns a new object of class '<em>Class Diagrams</em>'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return a new object of class '<em>Class Diagrams</em>'.
	 * @generated
	 */
	ClassDiagrams createClassDiagrams();

	/**
	 * Returns a new object of class '<em>Class Actions</em>'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return a new object of class '<em>Class Actions</em>'.
	 * @generated
	 */
	ClassActions createClassActions();

	/**
	 * Returns a new object of class '<em>Class Privacy</em>'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return a new object of class '<em>Class Privacy</em>'.
	 * @generated
	 */
	ClassPrivacy createClassPrivacy();

	/**
	 * Returns a new object of class '<em>Feature Privacy</em>'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return a new object of class '<em>Feature Privacy</em>'.
	 * @generated
	 */
	FeaturePrivacy createFeaturePrivacy();

	/**
	 * Returns a new object of class '<em>Decorator Settings</em>'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return a new object of class '<em>Decorator Settings</em>'.
	 * @generated
	 */
	DecoratorSettings createDecoratorSettings();

	/**
	 * Returns a new object of class '<em>Action Settings</em>'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return a new object of class '<em>Action Settings</em>'.
	 * @generated
	 */
	ActionSettings createActionSettings();

	/**
	 * Returns a new object of class '<em>Filter Settings</em>'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return a new object of class '<em>Filter Settings</em>'.
	 * @generated
	 */
	FilterSettings createFilterSettings();

	/**
	 * Returns a new object of class '<em>Navigator Tab</em>'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return a new object of class '<em>Navigator Tab</em>'.
	 * @generated
	 */
	NavigatorTab createNavigatorTab();

	/**
	 * Returns a new object of class '<em>Label Column</em>'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return a new object of class '<em>Label Column</em>'.
	 * @generated
	 */
	LabelColumn createLabelColumn();

	/**
	 * Returns a new object of class '<em>Feature Column</em>'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return a new object of class '<em>Feature Column</em>'.
	 * @generated
	 */
	FeatureColumn createFeatureColumn();

	/**
	 * Returns a new object of class '<em>Wizard Page</em>'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return a new object of class '<em>Wizard Page</em>'.
	 * @generated
	 */
	WizardPage createWizardPage();

	/**
	 * Returns a new object of class '<em>Section</em>'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return a new object of class '<em>Section</em>'.
	 * @generated
	 */
	Section createSection();

	/**
	 * Returns a new object of class '<em>Field</em>'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return a new object of class '<em>Field</em>'.
	 * @generated
	 */
	Field createField();

	/**
	 * Returns a new object of class '<em>Grouping</em>'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return a new object of class '<em>Grouping</em>'.
	 * @generated
	 */
	Grouping createGrouping();

	/**
	 * Returns a new object of class '<em>No Partitions</em>'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return a new object of class '<em>No Partitions</em>'.
	 * @generated
	 */
	NoPartitions createNoPartitions();

	/**
	 * Returns a new object of class '<em>Fixed Size Partitions</em>'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return a new object of class '<em>Fixed Size Partitions</em>'.
	 * @generated
	 */
	FixedSizePartitions createFixedSizePartitions();

	/**
	 * Returns a new object of class '<em>Classified Partitions</em>'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return a new object of class '<em>Classified Partitions</em>'.
	 * @generated
	 */
	ClassifiedPartitions createClassifiedPartitions();

	/**
	 * Returns a new object of class '<em>Enum Language</em>'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return a new object of class '<em>Enum Language</em>'.
	 * @generated
	 */
	EnumLanguage createEnumLanguage();

	/**
	 * Returns a new object of class '<em>Literal Language</em>'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return a new object of class '<em>Literal Language</em>'.
	 * @generated
	 */
	LiteralLanguage createLiteralLanguage();

	/**
	 * Returns a new object of class '<em>Preference Settings</em>'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return a new object of class '<em>Preference Settings</em>'.
	 * @generated
	 */
	PreferenceSettings createPreferenceSettings();

	/**
	 * Returns a new object of class '<em>Diagram Settings</em>'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return a new object of class '<em>Diagram Settings</em>'.
	 * @generated
	 */
	DiagramSettings createDiagramSettings();

	/**
	 * Returns a new object of class '<em>Node Settings</em>'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return a new object of class '<em>Node Settings</em>'.
	 * @generated
	 */
	NodeSettings createNodeSettings();

	/**
	 * Returns a new object of class '<em>Edge Settings</em>'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return a new object of class '<em>Edge Settings</em>'.
	 * @generated
	 */
	EdgeSettings createEdgeSettings();

	/**
	 * Returns a new object of class '<em>Style Settings</em>'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return a new object of class '<em>Style Settings</em>'.
	 * @generated
	 */
	StyleSettings createStyleSettings();

	/**
	 * Returns a new object of class '<em>Palette</em>'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return a new object of class '<em>Palette</em>'.
	 * @generated
	 */
	Palette createPalette();

	/**
	 * Returns a new object of class '<em>Palette Color</em>'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return a new object of class '<em>Palette Color</em>'.
	 * @generated
	 */
	PaletteColor createPaletteColor();

	/**
	 * Returns a new object of class '<em>Icon Design</em>'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return a new object of class '<em>Icon Design</em>'.
	 * @generated
	 */
	IconDesign createIconDesign();

	/**
	 * Returns a new object of class '<em>Library Icon</em>'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return a new object of class '<em>Library Icon</em>'.
	 * @generated
	 */
	LibraryIcon createLibraryIcon();

	/**
	 * Returns a new object of class '<em>Shape Design</em>'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return a new object of class '<em>Shape Design</em>'.
	 * @generated
	 */
	ShapeDesign createShapeDesign();

	/**
	 * Returns a new object of class '<em>Figure Design</em>'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return a new object of class '<em>Figure Design</em>'.
	 * @generated
	 */
	FigureDesign createFigureDesign();

	/**
	 * Returns a new object of class '<em>Badge Design</em>'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return a new object of class '<em>Badge Design</em>'.
	 * @generated
	 */
	BadgeDesign createBadgeDesign();

	/**
	 * Returns the package supported by this factory.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the package supported by this factory.
	 * @generated
	 */
	VernacularPackage getVernacularPackage();

} //VernacularFactory

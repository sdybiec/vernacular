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

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;

import org.eclipse.emf.ecore.util.Switch;

import com.humanfactor.emf.vernacular.model.*;

/**
 * <!-- begin-user-doc -->
 * The <b>Switch</b> for the model's inheritance hierarchy.
 * It supports the call {@link #doSwitch(EObject) doSwitch(object)}
 * to invoke the <code>caseXXX</code> method for each class of the model,
 * starting with the actual class of the object
 * and proceeding up the inheritance hierarchy
 * until a non-null result is returned,
 * which is the result of the switch.
 * <!-- end-user-doc -->
 * @see com.humanfactor.emf.vernacular.model.VernacularPackage
 * @generated
 */
public class VernacularSwitch<T> extends Switch<T> {
	/**
	 * The cached model package
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	protected static VernacularPackage modelPackage;

	/**
	 * Creates an instance of the switch.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	public VernacularSwitch() {
		if (modelPackage == null) {
			modelPackage = VernacularPackage.eINSTANCE;
		}
	}

	/**
	 * Checks whether this is a switch for the given package.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param ePackage the package in question.
	 * @return whether this is a switch for the given package.
	 * @generated
	 */
	@Override
	protected boolean isSwitchFor(EPackage ePackage) {
		return ePackage == modelPackage;
	}

	/**
	 * Calls <code>caseXXX</code> for each class of the model until one returns a non null result; it yields that result.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the first non-null result returned by a <code>caseXXX</code> call.
	 * @generated
	 */
	@Override
	protected T doSwitch(int classifierID, EObject theEObject) {
		switch (classifierID) {
			case VernacularPackage.VERNACULAR_MODEL: {
				VernacularModel vernacularModel = (VernacularModel)theEObject;
				T result = caseVernacularModel(vernacularModel);
				if (result == null) result = defaultCase(theEObject);
				return result;
			}
			case VernacularPackage.CLASS_ENTRY: {
				ClassEntry classEntry = (ClassEntry)theEObject;
				T result = caseClassEntry(classEntry);
				if (result == null) result = defaultCase(theEObject);
				return result;
			}
			case VernacularPackage.FEATURE_ENTRY: {
				FeatureEntry featureEntry = (FeatureEntry)theEObject;
				T result = caseFeatureEntry(featureEntry);
				if (result == null) result = defaultCase(theEObject);
				return result;
			}
			case VernacularPackage.CLASS_LANGUAGE: {
				ClassLanguage classLanguage = (ClassLanguage)theEObject;
				T result = caseClassLanguage(classLanguage);
				if (result == null) result = caseClassEntry(classLanguage);
				if (result == null) result = defaultCase(theEObject);
				return result;
			}
			case VernacularPackage.FEATURE_LANGUAGE: {
				FeatureLanguage featureLanguage = (FeatureLanguage)theEObject;
				T result = caseFeatureLanguage(featureLanguage);
				if (result == null) result = caseFeatureEntry(featureLanguage);
				if (result == null) result = defaultCase(theEObject);
				return result;
			}
			case VernacularPackage.CLASS_ICONS: {
				ClassIcons classIcons = (ClassIcons)theEObject;
				T result = caseClassIcons(classIcons);
				if (result == null) result = caseClassEntry(classIcons);
				if (result == null) result = defaultCase(theEObject);
				return result;
			}
			case VernacularPackage.FEATURE_ICONS: {
				FeatureIcons featureIcons = (FeatureIcons)theEObject;
				T result = caseFeatureIcons(featureIcons);
				if (result == null) result = caseFeatureEntry(featureIcons);
				if (result == null) result = defaultCase(theEObject);
				return result;
			}
			case VernacularPackage.CLASS_NAVIGATION: {
				ClassNavigation classNavigation = (ClassNavigation)theEObject;
				T result = caseClassNavigation(classNavigation);
				if (result == null) result = caseClassEntry(classNavigation);
				if (result == null) result = defaultCase(theEObject);
				return result;
			}
			case VernacularPackage.FEATURE_NAVIGATION: {
				FeatureNavigation featureNavigation = (FeatureNavigation)theEObject;
				T result = caseFeatureNavigation(featureNavigation);
				if (result == null) result = caseFeatureEntry(featureNavigation);
				if (result == null) result = defaultCase(theEObject);
				return result;
			}
			case VernacularPackage.CLASS_FORMS: {
				ClassForms classForms = (ClassForms)theEObject;
				T result = caseClassForms(classForms);
				if (result == null) result = caseClassEntry(classForms);
				if (result == null) result = defaultCase(theEObject);
				return result;
			}
			case VernacularPackage.FEATURE_FORMS: {
				FeatureForms featureForms = (FeatureForms)theEObject;
				T result = caseFeatureForms(featureForms);
				if (result == null) result = caseFeatureEntry(featureForms);
				if (result == null) result = defaultCase(theEObject);
				return result;
			}
			case VernacularPackage.CLASS_TABLES: {
				ClassTables classTables = (ClassTables)theEObject;
				T result = caseClassTables(classTables);
				if (result == null) result = caseClassEntry(classTables);
				if (result == null) result = defaultCase(theEObject);
				return result;
			}
			case VernacularPackage.CLASS_DIAGRAMS: {
				ClassDiagrams classDiagrams = (ClassDiagrams)theEObject;
				T result = caseClassDiagrams(classDiagrams);
				if (result == null) result = caseClassEntry(classDiagrams);
				if (result == null) result = defaultCase(theEObject);
				return result;
			}
			case VernacularPackage.CLASS_ACTIONS: {
				ClassActions classActions = (ClassActions)theEObject;
				T result = caseClassActions(classActions);
				if (result == null) result = caseClassEntry(classActions);
				if (result == null) result = defaultCase(theEObject);
				return result;
			}
			case VernacularPackage.CLASS_PRIVACY: {
				ClassPrivacy classPrivacy = (ClassPrivacy)theEObject;
				T result = caseClassPrivacy(classPrivacy);
				if (result == null) result = caseClassEntry(classPrivacy);
				if (result == null) result = defaultCase(theEObject);
				return result;
			}
			case VernacularPackage.FEATURE_PRIVACY: {
				FeaturePrivacy featurePrivacy = (FeaturePrivacy)theEObject;
				T result = caseFeaturePrivacy(featurePrivacy);
				if (result == null) result = caseFeatureEntry(featurePrivacy);
				if (result == null) result = defaultCase(theEObject);
				return result;
			}
			case VernacularPackage.DECORATOR_SETTINGS: {
				DecoratorSettings decoratorSettings = (DecoratorSettings)theEObject;
				T result = caseDecoratorSettings(decoratorSettings);
				if (result == null) result = defaultCase(theEObject);
				return result;
			}
			case VernacularPackage.ACTION_SETTINGS: {
				ActionSettings actionSettings = (ActionSettings)theEObject;
				T result = caseActionSettings(actionSettings);
				if (result == null) result = defaultCase(theEObject);
				return result;
			}
			case VernacularPackage.FILTER_SETTINGS: {
				FilterSettings filterSettings = (FilterSettings)theEObject;
				T result = caseFilterSettings(filterSettings);
				if (result == null) result = defaultCase(theEObject);
				return result;
			}
			case VernacularPackage.NAVIGATOR_TAB: {
				NavigatorTab navigatorTab = (NavigatorTab)theEObject;
				T result = caseNavigatorTab(navigatorTab);
				if (result == null) result = defaultCase(theEObject);
				return result;
			}
			case VernacularPackage.COLUMN: {
				Column column = (Column)theEObject;
				T result = caseColumn(column);
				if (result == null) result = defaultCase(theEObject);
				return result;
			}
			case VernacularPackage.LABEL_COLUMN: {
				LabelColumn labelColumn = (LabelColumn)theEObject;
				T result = caseLabelColumn(labelColumn);
				if (result == null) result = caseColumn(labelColumn);
				if (result == null) result = defaultCase(theEObject);
				return result;
			}
			case VernacularPackage.FEATURE_COLUMN: {
				FeatureColumn featureColumn = (FeatureColumn)theEObject;
				T result = caseFeatureColumn(featureColumn);
				if (result == null) result = caseColumn(featureColumn);
				if (result == null) result = defaultCase(theEObject);
				return result;
			}
			case VernacularPackage.WIZARD_PAGE: {
				WizardPage wizardPage = (WizardPage)theEObject;
				T result = caseWizardPage(wizardPage);
				if (result == null) result = defaultCase(theEObject);
				return result;
			}
			case VernacularPackage.SECTION: {
				Section section = (Section)theEObject;
				T result = caseSection(section);
				if (result == null) result = defaultCase(theEObject);
				return result;
			}
			case VernacularPackage.FIELD: {
				Field field = (Field)theEObject;
				T result = caseField(field);
				if (result == null) result = defaultCase(theEObject);
				return result;
			}
			case VernacularPackage.GROUPING: {
				Grouping grouping = (Grouping)theEObject;
				T result = caseGrouping(grouping);
				if (result == null) result = defaultCase(theEObject);
				return result;
			}
			case VernacularPackage.PARTITIONING: {
				Partitioning partitioning = (Partitioning)theEObject;
				T result = casePartitioning(partitioning);
				if (result == null) result = defaultCase(theEObject);
				return result;
			}
			case VernacularPackage.NO_PARTITIONS: {
				NoPartitions noPartitions = (NoPartitions)theEObject;
				T result = caseNoPartitions(noPartitions);
				if (result == null) result = casePartitioning(noPartitions);
				if (result == null) result = defaultCase(theEObject);
				return result;
			}
			case VernacularPackage.FIXED_SIZE_PARTITIONS: {
				FixedSizePartitions fixedSizePartitions = (FixedSizePartitions)theEObject;
				T result = caseFixedSizePartitions(fixedSizePartitions);
				if (result == null) result = casePartitioning(fixedSizePartitions);
				if (result == null) result = defaultCase(theEObject);
				return result;
			}
			case VernacularPackage.CLASSIFIED_PARTITIONS: {
				ClassifiedPartitions classifiedPartitions = (ClassifiedPartitions)theEObject;
				T result = caseClassifiedPartitions(classifiedPartitions);
				if (result == null) result = casePartitioning(classifiedPartitions);
				if (result == null) result = defaultCase(theEObject);
				return result;
			}
			case VernacularPackage.ENUM_LANGUAGE: {
				EnumLanguage enumLanguage = (EnumLanguage)theEObject;
				T result = caseEnumLanguage(enumLanguage);
				if (result == null) result = defaultCase(theEObject);
				return result;
			}
			case VernacularPackage.LITERAL_LANGUAGE: {
				LiteralLanguage literalLanguage = (LiteralLanguage)theEObject;
				T result = caseLiteralLanguage(literalLanguage);
				if (result == null) result = defaultCase(theEObject);
				return result;
			}
			case VernacularPackage.PREFERENCE_SETTINGS: {
				PreferenceSettings preferenceSettings = (PreferenceSettings)theEObject;
				T result = casePreferenceSettings(preferenceSettings);
				if (result == null) result = defaultCase(theEObject);
				return result;
			}
			case VernacularPackage.DIAGRAM_SETTINGS: {
				DiagramSettings diagramSettings = (DiagramSettings)theEObject;
				T result = caseDiagramSettings(diagramSettings);
				if (result == null) result = defaultCase(theEObject);
				return result;
			}
			case VernacularPackage.NODE_SETTINGS: {
				NodeSettings nodeSettings = (NodeSettings)theEObject;
				T result = caseNodeSettings(nodeSettings);
				if (result == null) result = defaultCase(theEObject);
				return result;
			}
			case VernacularPackage.EDGE_SETTINGS: {
				EdgeSettings edgeSettings = (EdgeSettings)theEObject;
				T result = caseEdgeSettings(edgeSettings);
				if (result == null) result = defaultCase(theEObject);
				return result;
			}
			case VernacularPackage.STYLE_SETTINGS: {
				StyleSettings styleSettings = (StyleSettings)theEObject;
				T result = caseStyleSettings(styleSettings);
				if (result == null) result = defaultCase(theEObject);
				return result;
			}
			case VernacularPackage.PALETTE: {
				Palette palette = (Palette)theEObject;
				T result = casePalette(palette);
				if (result == null) result = defaultCase(theEObject);
				return result;
			}
			case VernacularPackage.PALETTE_COLOR: {
				PaletteColor paletteColor = (PaletteColor)theEObject;
				T result = casePaletteColor(paletteColor);
				if (result == null) result = defaultCase(theEObject);
				return result;
			}
			case VernacularPackage.ICON_DESIGN: {
				IconDesign iconDesign = (IconDesign)theEObject;
				T result = caseIconDesign(iconDesign);
				if (result == null) result = defaultCase(theEObject);
				return result;
			}
			case VernacularPackage.LIBRARY_ICON: {
				LibraryIcon libraryIcon = (LibraryIcon)theEObject;
				T result = caseLibraryIcon(libraryIcon);
				if (result == null) result = defaultCase(theEObject);
				return result;
			}
			case VernacularPackage.SHAPE_DESIGN: {
				ShapeDesign shapeDesign = (ShapeDesign)theEObject;
				T result = caseShapeDesign(shapeDesign);
				if (result == null) result = defaultCase(theEObject);
				return result;
			}
			case VernacularPackage.FIGURE_DESIGN: {
				FigureDesign figureDesign = (FigureDesign)theEObject;
				T result = caseFigureDesign(figureDesign);
				if (result == null) result = defaultCase(theEObject);
				return result;
			}
			case VernacularPackage.BADGE_DESIGN: {
				BadgeDesign badgeDesign = (BadgeDesign)theEObject;
				T result = caseBadgeDesign(badgeDesign);
				if (result == null) result = defaultCase(theEObject);
				return result;
			}
			default: return defaultCase(theEObject);
		}
	}

	/**
	 * Returns the result of interpreting the object as an instance of '<em>Model</em>'.
	 * <!-- begin-user-doc -->
	 * This implementation returns null;
	 * returning a non-null result will terminate the switch.
	 * <!-- end-user-doc -->
	 * @param object the target of the switch.
	 * @return the result of interpreting the object as an instance of '<em>Model</em>'.
	 * @see #doSwitch(org.eclipse.emf.ecore.EObject) doSwitch(EObject)
	 * @generated
	 */
	public T caseVernacularModel(VernacularModel object) {
		return null;
	}

	/**
	 * Returns the result of interpreting the object as an instance of '<em>Class Entry</em>'.
	 * <!-- begin-user-doc -->
	 * This implementation returns null;
	 * returning a non-null result will terminate the switch.
	 * <!-- end-user-doc -->
	 * @param object the target of the switch.
	 * @return the result of interpreting the object as an instance of '<em>Class Entry</em>'.
	 * @see #doSwitch(org.eclipse.emf.ecore.EObject) doSwitch(EObject)
	 * @generated
	 */
	public T caseClassEntry(ClassEntry object) {
		return null;
	}

	/**
	 * Returns the result of interpreting the object as an instance of '<em>Feature Entry</em>'.
	 * <!-- begin-user-doc -->
	 * This implementation returns null;
	 * returning a non-null result will terminate the switch.
	 * <!-- end-user-doc -->
	 * @param object the target of the switch.
	 * @return the result of interpreting the object as an instance of '<em>Feature Entry</em>'.
	 * @see #doSwitch(org.eclipse.emf.ecore.EObject) doSwitch(EObject)
	 * @generated
	 */
	public T caseFeatureEntry(FeatureEntry object) {
		return null;
	}

	/**
	 * Returns the result of interpreting the object as an instance of '<em>Class Language</em>'.
	 * <!-- begin-user-doc -->
	 * This implementation returns null;
	 * returning a non-null result will terminate the switch.
	 * <!-- end-user-doc -->
	 * @param object the target of the switch.
	 * @return the result of interpreting the object as an instance of '<em>Class Language</em>'.
	 * @see #doSwitch(org.eclipse.emf.ecore.EObject) doSwitch(EObject)
	 * @generated
	 */
	public T caseClassLanguage(ClassLanguage object) {
		return null;
	}

	/**
	 * Returns the result of interpreting the object as an instance of '<em>Feature Language</em>'.
	 * <!-- begin-user-doc -->
	 * This implementation returns null;
	 * returning a non-null result will terminate the switch.
	 * <!-- end-user-doc -->
	 * @param object the target of the switch.
	 * @return the result of interpreting the object as an instance of '<em>Feature Language</em>'.
	 * @see #doSwitch(org.eclipse.emf.ecore.EObject) doSwitch(EObject)
	 * @generated
	 */
	public T caseFeatureLanguage(FeatureLanguage object) {
		return null;
	}

	/**
	 * Returns the result of interpreting the object as an instance of '<em>Class Icons</em>'.
	 * <!-- begin-user-doc -->
	 * This implementation returns null;
	 * returning a non-null result will terminate the switch.
	 * <!-- end-user-doc -->
	 * @param object the target of the switch.
	 * @return the result of interpreting the object as an instance of '<em>Class Icons</em>'.
	 * @see #doSwitch(org.eclipse.emf.ecore.EObject) doSwitch(EObject)
	 * @generated
	 */
	public T caseClassIcons(ClassIcons object) {
		return null;
	}

	/**
	 * Returns the result of interpreting the object as an instance of '<em>Feature Icons</em>'.
	 * <!-- begin-user-doc -->
	 * This implementation returns null;
	 * returning a non-null result will terminate the switch.
	 * <!-- end-user-doc -->
	 * @param object the target of the switch.
	 * @return the result of interpreting the object as an instance of '<em>Feature Icons</em>'.
	 * @see #doSwitch(org.eclipse.emf.ecore.EObject) doSwitch(EObject)
	 * @generated
	 */
	public T caseFeatureIcons(FeatureIcons object) {
		return null;
	}

	/**
	 * Returns the result of interpreting the object as an instance of '<em>Class Navigation</em>'.
	 * <!-- begin-user-doc -->
	 * This implementation returns null;
	 * returning a non-null result will terminate the switch.
	 * <!-- end-user-doc -->
	 * @param object the target of the switch.
	 * @return the result of interpreting the object as an instance of '<em>Class Navigation</em>'.
	 * @see #doSwitch(org.eclipse.emf.ecore.EObject) doSwitch(EObject)
	 * @generated
	 */
	public T caseClassNavigation(ClassNavigation object) {
		return null;
	}

	/**
	 * Returns the result of interpreting the object as an instance of '<em>Feature Navigation</em>'.
	 * <!-- begin-user-doc -->
	 * This implementation returns null;
	 * returning a non-null result will terminate the switch.
	 * <!-- end-user-doc -->
	 * @param object the target of the switch.
	 * @return the result of interpreting the object as an instance of '<em>Feature Navigation</em>'.
	 * @see #doSwitch(org.eclipse.emf.ecore.EObject) doSwitch(EObject)
	 * @generated
	 */
	public T caseFeatureNavigation(FeatureNavigation object) {
		return null;
	}

	/**
	 * Returns the result of interpreting the object as an instance of '<em>Class Forms</em>'.
	 * <!-- begin-user-doc -->
	 * This implementation returns null;
	 * returning a non-null result will terminate the switch.
	 * <!-- end-user-doc -->
	 * @param object the target of the switch.
	 * @return the result of interpreting the object as an instance of '<em>Class Forms</em>'.
	 * @see #doSwitch(org.eclipse.emf.ecore.EObject) doSwitch(EObject)
	 * @generated
	 */
	public T caseClassForms(ClassForms object) {
		return null;
	}

	/**
	 * Returns the result of interpreting the object as an instance of '<em>Feature Forms</em>'.
	 * <!-- begin-user-doc -->
	 * This implementation returns null;
	 * returning a non-null result will terminate the switch.
	 * <!-- end-user-doc -->
	 * @param object the target of the switch.
	 * @return the result of interpreting the object as an instance of '<em>Feature Forms</em>'.
	 * @see #doSwitch(org.eclipse.emf.ecore.EObject) doSwitch(EObject)
	 * @generated
	 */
	public T caseFeatureForms(FeatureForms object) {
		return null;
	}

	/**
	 * Returns the result of interpreting the object as an instance of '<em>Class Tables</em>'.
	 * <!-- begin-user-doc -->
	 * This implementation returns null;
	 * returning a non-null result will terminate the switch.
	 * <!-- end-user-doc -->
	 * @param object the target of the switch.
	 * @return the result of interpreting the object as an instance of '<em>Class Tables</em>'.
	 * @see #doSwitch(org.eclipse.emf.ecore.EObject) doSwitch(EObject)
	 * @generated
	 */
	public T caseClassTables(ClassTables object) {
		return null;
	}

	/**
	 * Returns the result of interpreting the object as an instance of '<em>Class Diagrams</em>'.
	 * <!-- begin-user-doc -->
	 * This implementation returns null;
	 * returning a non-null result will terminate the switch.
	 * <!-- end-user-doc -->
	 * @param object the target of the switch.
	 * @return the result of interpreting the object as an instance of '<em>Class Diagrams</em>'.
	 * @see #doSwitch(org.eclipse.emf.ecore.EObject) doSwitch(EObject)
	 * @generated
	 */
	public T caseClassDiagrams(ClassDiagrams object) {
		return null;
	}

	/**
	 * Returns the result of interpreting the object as an instance of '<em>Class Actions</em>'.
	 * <!-- begin-user-doc -->
	 * This implementation returns null;
	 * returning a non-null result will terminate the switch.
	 * <!-- end-user-doc -->
	 * @param object the target of the switch.
	 * @return the result of interpreting the object as an instance of '<em>Class Actions</em>'.
	 * @see #doSwitch(org.eclipse.emf.ecore.EObject) doSwitch(EObject)
	 * @generated
	 */
	public T caseClassActions(ClassActions object) {
		return null;
	}

	/**
	 * Returns the result of interpreting the object as an instance of '<em>Class Privacy</em>'.
	 * <!-- begin-user-doc -->
	 * This implementation returns null;
	 * returning a non-null result will terminate the switch.
	 * <!-- end-user-doc -->
	 * @param object the target of the switch.
	 * @return the result of interpreting the object as an instance of '<em>Class Privacy</em>'.
	 * @see #doSwitch(org.eclipse.emf.ecore.EObject) doSwitch(EObject)
	 * @generated
	 */
	public T caseClassPrivacy(ClassPrivacy object) {
		return null;
	}

	/**
	 * Returns the result of interpreting the object as an instance of '<em>Feature Privacy</em>'.
	 * <!-- begin-user-doc -->
	 * This implementation returns null;
	 * returning a non-null result will terminate the switch.
	 * <!-- end-user-doc -->
	 * @param object the target of the switch.
	 * @return the result of interpreting the object as an instance of '<em>Feature Privacy</em>'.
	 * @see #doSwitch(org.eclipse.emf.ecore.EObject) doSwitch(EObject)
	 * @generated
	 */
	public T caseFeaturePrivacy(FeaturePrivacy object) {
		return null;
	}

	/**
	 * Returns the result of interpreting the object as an instance of '<em>Decorator Settings</em>'.
	 * <!-- begin-user-doc -->
	 * This implementation returns null;
	 * returning a non-null result will terminate the switch.
	 * <!-- end-user-doc -->
	 * @param object the target of the switch.
	 * @return the result of interpreting the object as an instance of '<em>Decorator Settings</em>'.
	 * @see #doSwitch(org.eclipse.emf.ecore.EObject) doSwitch(EObject)
	 * @generated
	 */
	public T caseDecoratorSettings(DecoratorSettings object) {
		return null;
	}

	/**
	 * Returns the result of interpreting the object as an instance of '<em>Action Settings</em>'.
	 * <!-- begin-user-doc -->
	 * This implementation returns null;
	 * returning a non-null result will terminate the switch.
	 * <!-- end-user-doc -->
	 * @param object the target of the switch.
	 * @return the result of interpreting the object as an instance of '<em>Action Settings</em>'.
	 * @see #doSwitch(org.eclipse.emf.ecore.EObject) doSwitch(EObject)
	 * @generated
	 */
	public T caseActionSettings(ActionSettings object) {
		return null;
	}

	/**
	 * Returns the result of interpreting the object as an instance of '<em>Filter Settings</em>'.
	 * <!-- begin-user-doc -->
	 * This implementation returns null;
	 * returning a non-null result will terminate the switch.
	 * <!-- end-user-doc -->
	 * @param object the target of the switch.
	 * @return the result of interpreting the object as an instance of '<em>Filter Settings</em>'.
	 * @see #doSwitch(org.eclipse.emf.ecore.EObject) doSwitch(EObject)
	 * @generated
	 */
	public T caseFilterSettings(FilterSettings object) {
		return null;
	}

	/**
	 * Returns the result of interpreting the object as an instance of '<em>Navigator Tab</em>'.
	 * <!-- begin-user-doc -->
	 * This implementation returns null;
	 * returning a non-null result will terminate the switch.
	 * <!-- end-user-doc -->
	 * @param object the target of the switch.
	 * @return the result of interpreting the object as an instance of '<em>Navigator Tab</em>'.
	 * @see #doSwitch(org.eclipse.emf.ecore.EObject) doSwitch(EObject)
	 * @generated
	 */
	public T caseNavigatorTab(NavigatorTab object) {
		return null;
	}

	/**
	 * Returns the result of interpreting the object as an instance of '<em>Column</em>'.
	 * <!-- begin-user-doc -->
	 * This implementation returns null;
	 * returning a non-null result will terminate the switch.
	 * <!-- end-user-doc -->
	 * @param object the target of the switch.
	 * @return the result of interpreting the object as an instance of '<em>Column</em>'.
	 * @see #doSwitch(org.eclipse.emf.ecore.EObject) doSwitch(EObject)
	 * @generated
	 */
	public T caseColumn(Column object) {
		return null;
	}

	/**
	 * Returns the result of interpreting the object as an instance of '<em>Label Column</em>'.
	 * <!-- begin-user-doc -->
	 * This implementation returns null;
	 * returning a non-null result will terminate the switch.
	 * <!-- end-user-doc -->
	 * @param object the target of the switch.
	 * @return the result of interpreting the object as an instance of '<em>Label Column</em>'.
	 * @see #doSwitch(org.eclipse.emf.ecore.EObject) doSwitch(EObject)
	 * @generated
	 */
	public T caseLabelColumn(LabelColumn object) {
		return null;
	}

	/**
	 * Returns the result of interpreting the object as an instance of '<em>Feature Column</em>'.
	 * <!-- begin-user-doc -->
	 * This implementation returns null;
	 * returning a non-null result will terminate the switch.
	 * <!-- end-user-doc -->
	 * @param object the target of the switch.
	 * @return the result of interpreting the object as an instance of '<em>Feature Column</em>'.
	 * @see #doSwitch(org.eclipse.emf.ecore.EObject) doSwitch(EObject)
	 * @generated
	 */
	public T caseFeatureColumn(FeatureColumn object) {
		return null;
	}

	/**
	 * Returns the result of interpreting the object as an instance of '<em>Wizard Page</em>'.
	 * <!-- begin-user-doc -->
	 * This implementation returns null;
	 * returning a non-null result will terminate the switch.
	 * <!-- end-user-doc -->
	 * @param object the target of the switch.
	 * @return the result of interpreting the object as an instance of '<em>Wizard Page</em>'.
	 * @see #doSwitch(org.eclipse.emf.ecore.EObject) doSwitch(EObject)
	 * @generated
	 */
	public T caseWizardPage(WizardPage object) {
		return null;
	}

	/**
	 * Returns the result of interpreting the object as an instance of '<em>Section</em>'.
	 * <!-- begin-user-doc -->
	 * This implementation returns null;
	 * returning a non-null result will terminate the switch.
	 * <!-- end-user-doc -->
	 * @param object the target of the switch.
	 * @return the result of interpreting the object as an instance of '<em>Section</em>'.
	 * @see #doSwitch(org.eclipse.emf.ecore.EObject) doSwitch(EObject)
	 * @generated
	 */
	public T caseSection(Section object) {
		return null;
	}

	/**
	 * Returns the result of interpreting the object as an instance of '<em>Field</em>'.
	 * <!-- begin-user-doc -->
	 * This implementation returns null;
	 * returning a non-null result will terminate the switch.
	 * <!-- end-user-doc -->
	 * @param object the target of the switch.
	 * @return the result of interpreting the object as an instance of '<em>Field</em>'.
	 * @see #doSwitch(org.eclipse.emf.ecore.EObject) doSwitch(EObject)
	 * @generated
	 */
	public T caseField(Field object) {
		return null;
	}

	/**
	 * Returns the result of interpreting the object as an instance of '<em>Grouping</em>'.
	 * <!-- begin-user-doc -->
	 * This implementation returns null;
	 * returning a non-null result will terminate the switch.
	 * <!-- end-user-doc -->
	 * @param object the target of the switch.
	 * @return the result of interpreting the object as an instance of '<em>Grouping</em>'.
	 * @see #doSwitch(org.eclipse.emf.ecore.EObject) doSwitch(EObject)
	 * @generated
	 */
	public T caseGrouping(Grouping object) {
		return null;
	}

	/**
	 * Returns the result of interpreting the object as an instance of '<em>Partitioning</em>'.
	 * <!-- begin-user-doc -->
	 * This implementation returns null;
	 * returning a non-null result will terminate the switch.
	 * <!-- end-user-doc -->
	 * @param object the target of the switch.
	 * @return the result of interpreting the object as an instance of '<em>Partitioning</em>'.
	 * @see #doSwitch(org.eclipse.emf.ecore.EObject) doSwitch(EObject)
	 * @generated
	 */
	public T casePartitioning(Partitioning object) {
		return null;
	}

	/**
	 * Returns the result of interpreting the object as an instance of '<em>No Partitions</em>'.
	 * <!-- begin-user-doc -->
	 * This implementation returns null;
	 * returning a non-null result will terminate the switch.
	 * <!-- end-user-doc -->
	 * @param object the target of the switch.
	 * @return the result of interpreting the object as an instance of '<em>No Partitions</em>'.
	 * @see #doSwitch(org.eclipse.emf.ecore.EObject) doSwitch(EObject)
	 * @generated
	 */
	public T caseNoPartitions(NoPartitions object) {
		return null;
	}

	/**
	 * Returns the result of interpreting the object as an instance of '<em>Fixed Size Partitions</em>'.
	 * <!-- begin-user-doc -->
	 * This implementation returns null;
	 * returning a non-null result will terminate the switch.
	 * <!-- end-user-doc -->
	 * @param object the target of the switch.
	 * @return the result of interpreting the object as an instance of '<em>Fixed Size Partitions</em>'.
	 * @see #doSwitch(org.eclipse.emf.ecore.EObject) doSwitch(EObject)
	 * @generated
	 */
	public T caseFixedSizePartitions(FixedSizePartitions object) {
		return null;
	}

	/**
	 * Returns the result of interpreting the object as an instance of '<em>Classified Partitions</em>'.
	 * <!-- begin-user-doc -->
	 * This implementation returns null;
	 * returning a non-null result will terminate the switch.
	 * <!-- end-user-doc -->
	 * @param object the target of the switch.
	 * @return the result of interpreting the object as an instance of '<em>Classified Partitions</em>'.
	 * @see #doSwitch(org.eclipse.emf.ecore.EObject) doSwitch(EObject)
	 * @generated
	 */
	public T caseClassifiedPartitions(ClassifiedPartitions object) {
		return null;
	}

	/**
	 * Returns the result of interpreting the object as an instance of '<em>Enum Language</em>'.
	 * <!-- begin-user-doc -->
	 * This implementation returns null;
	 * returning a non-null result will terminate the switch.
	 * <!-- end-user-doc -->
	 * @param object the target of the switch.
	 * @return the result of interpreting the object as an instance of '<em>Enum Language</em>'.
	 * @see #doSwitch(org.eclipse.emf.ecore.EObject) doSwitch(EObject)
	 * @generated
	 */
	public T caseEnumLanguage(EnumLanguage object) {
		return null;
	}

	/**
	 * Returns the result of interpreting the object as an instance of '<em>Literal Language</em>'.
	 * <!-- begin-user-doc -->
	 * This implementation returns null;
	 * returning a non-null result will terminate the switch.
	 * <!-- end-user-doc -->
	 * @param object the target of the switch.
	 * @return the result of interpreting the object as an instance of '<em>Literal Language</em>'.
	 * @see #doSwitch(org.eclipse.emf.ecore.EObject) doSwitch(EObject)
	 * @generated
	 */
	public T caseLiteralLanguage(LiteralLanguage object) {
		return null;
	}

	/**
	 * Returns the result of interpreting the object as an instance of '<em>Preference Settings</em>'.
	 * <!-- begin-user-doc -->
	 * This implementation returns null;
	 * returning a non-null result will terminate the switch.
	 * <!-- end-user-doc -->
	 * @param object the target of the switch.
	 * @return the result of interpreting the object as an instance of '<em>Preference Settings</em>'.
	 * @see #doSwitch(org.eclipse.emf.ecore.EObject) doSwitch(EObject)
	 * @generated
	 */
	public T casePreferenceSettings(PreferenceSettings object) {
		return null;
	}

	/**
	 * Returns the result of interpreting the object as an instance of '<em>Diagram Settings</em>'.
	 * <!-- begin-user-doc -->
	 * This implementation returns null;
	 * returning a non-null result will terminate the switch.
	 * <!-- end-user-doc -->
	 * @param object the target of the switch.
	 * @return the result of interpreting the object as an instance of '<em>Diagram Settings</em>'.
	 * @see #doSwitch(org.eclipse.emf.ecore.EObject) doSwitch(EObject)
	 * @generated
	 */
	public T caseDiagramSettings(DiagramSettings object) {
		return null;
	}

	/**
	 * Returns the result of interpreting the object as an instance of '<em>Node Settings</em>'.
	 * <!-- begin-user-doc -->
	 * This implementation returns null;
	 * returning a non-null result will terminate the switch.
	 * <!-- end-user-doc -->
	 * @param object the target of the switch.
	 * @return the result of interpreting the object as an instance of '<em>Node Settings</em>'.
	 * @see #doSwitch(org.eclipse.emf.ecore.EObject) doSwitch(EObject)
	 * @generated
	 */
	public T caseNodeSettings(NodeSettings object) {
		return null;
	}

	/**
	 * Returns the result of interpreting the object as an instance of '<em>Edge Settings</em>'.
	 * <!-- begin-user-doc -->
	 * This implementation returns null;
	 * returning a non-null result will terminate the switch.
	 * <!-- end-user-doc -->
	 * @param object the target of the switch.
	 * @return the result of interpreting the object as an instance of '<em>Edge Settings</em>'.
	 * @see #doSwitch(org.eclipse.emf.ecore.EObject) doSwitch(EObject)
	 * @generated
	 */
	public T caseEdgeSettings(EdgeSettings object) {
		return null;
	}

	/**
	 * Returns the result of interpreting the object as an instance of '<em>Style Settings</em>'.
	 * <!-- begin-user-doc -->
	 * This implementation returns null;
	 * returning a non-null result will terminate the switch.
	 * <!-- end-user-doc -->
	 * @param object the target of the switch.
	 * @return the result of interpreting the object as an instance of '<em>Style Settings</em>'.
	 * @see #doSwitch(org.eclipse.emf.ecore.EObject) doSwitch(EObject)
	 * @generated
	 */
	public T caseStyleSettings(StyleSettings object) {
		return null;
	}

	/**
	 * Returns the result of interpreting the object as an instance of '<em>Palette</em>'.
	 * <!-- begin-user-doc -->
	 * This implementation returns null;
	 * returning a non-null result will terminate the switch.
	 * <!-- end-user-doc -->
	 * @param object the target of the switch.
	 * @return the result of interpreting the object as an instance of '<em>Palette</em>'.
	 * @see #doSwitch(org.eclipse.emf.ecore.EObject) doSwitch(EObject)
	 * @generated
	 */
	public T casePalette(Palette object) {
		return null;
	}

	/**
	 * Returns the result of interpreting the object as an instance of '<em>Palette Color</em>'.
	 * <!-- begin-user-doc -->
	 * This implementation returns null;
	 * returning a non-null result will terminate the switch.
	 * <!-- end-user-doc -->
	 * @param object the target of the switch.
	 * @return the result of interpreting the object as an instance of '<em>Palette Color</em>'.
	 * @see #doSwitch(org.eclipse.emf.ecore.EObject) doSwitch(EObject)
	 * @generated
	 */
	public T casePaletteColor(PaletteColor object) {
		return null;
	}

	/**
	 * Returns the result of interpreting the object as an instance of '<em>Icon Design</em>'.
	 * <!-- begin-user-doc -->
	 * This implementation returns null;
	 * returning a non-null result will terminate the switch.
	 * <!-- end-user-doc -->
	 * @param object the target of the switch.
	 * @return the result of interpreting the object as an instance of '<em>Icon Design</em>'.
	 * @see #doSwitch(org.eclipse.emf.ecore.EObject) doSwitch(EObject)
	 * @generated
	 */
	public T caseIconDesign(IconDesign object) {
		return null;
	}

	/**
	 * Returns the result of interpreting the object as an instance of '<em>Library Icon</em>'.
	 * <!-- begin-user-doc -->
	 * This implementation returns null;
	 * returning a non-null result will terminate the switch.
	 * <!-- end-user-doc -->
	 * @param object the target of the switch.
	 * @return the result of interpreting the object as an instance of '<em>Library Icon</em>'.
	 * @see #doSwitch(org.eclipse.emf.ecore.EObject) doSwitch(EObject)
	 * @generated
	 */
	public T caseLibraryIcon(LibraryIcon object) {
		return null;
	}

	/**
	 * Returns the result of interpreting the object as an instance of '<em>Shape Design</em>'.
	 * <!-- begin-user-doc -->
	 * This implementation returns null;
	 * returning a non-null result will terminate the switch.
	 * <!-- end-user-doc -->
	 * @param object the target of the switch.
	 * @return the result of interpreting the object as an instance of '<em>Shape Design</em>'.
	 * @see #doSwitch(org.eclipse.emf.ecore.EObject) doSwitch(EObject)
	 * @generated
	 */
	public T caseShapeDesign(ShapeDesign object) {
		return null;
	}

	/**
	 * Returns the result of interpreting the object as an instance of '<em>Figure Design</em>'.
	 * <!-- begin-user-doc -->
	 * This implementation returns null;
	 * returning a non-null result will terminate the switch.
	 * <!-- end-user-doc -->
	 * @param object the target of the switch.
	 * @return the result of interpreting the object as an instance of '<em>Figure Design</em>'.
	 * @see #doSwitch(org.eclipse.emf.ecore.EObject) doSwitch(EObject)
	 * @generated
	 */
	public T caseFigureDesign(FigureDesign object) {
		return null;
	}

	/**
	 * Returns the result of interpreting the object as an instance of '<em>Badge Design</em>'.
	 * <!-- begin-user-doc -->
	 * This implementation returns null;
	 * returning a non-null result will terminate the switch.
	 * <!-- end-user-doc -->
	 * @param object the target of the switch.
	 * @return the result of interpreting the object as an instance of '<em>Badge Design</em>'.
	 * @see #doSwitch(org.eclipse.emf.ecore.EObject) doSwitch(EObject)
	 * @generated
	 */
	public T caseBadgeDesign(BadgeDesign object) {
		return null;
	}

	/**
	 * Returns the result of interpreting the object as an instance of '<em>EObject</em>'.
	 * <!-- begin-user-doc -->
	 * This implementation returns null;
	 * returning a non-null result will terminate the switch, but this is the last case anyway.
	 * <!-- end-user-doc -->
	 * @param object the target of the switch.
	 * @return the result of interpreting the object as an instance of '<em>EObject</em>'.
	 * @see #doSwitch(org.eclipse.emf.ecore.EObject)
	 * @generated
	 */
	@Override
	public T defaultCase(EObject object) {
		return null;
	}

} //VernacularSwitch

/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.workbench;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Predicate;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcorePackage;

import com.humanfactor.emf.vernacular.edit.assist.ExpressionAssist;
import com.humanfactor.emf.vernacular.edit.assist.TextAssist;
import com.humanfactor.emf.vernacular.edit.assist.TextAssist.Proposal;
import com.humanfactor.emf.vernacular.edit.behavior.Behavior;
import com.humanfactor.emf.vernacular.edit.diagram.NodeDefinition;
import com.humanfactor.emf.vernacular.edit.init.Initialization;
import com.humanfactor.emf.vernacular.edit.preference.Preference;
import com.humanfactor.emf.vernacular.edit.preference.PreferenceType;
import com.humanfactor.emf.vernacular.edit.value.ValueEditor;
import com.humanfactor.emf.vernacular.edit.value.ValueEditors;
import com.humanfactor.emf.vernacular.expression.path.ModelPackages;
import com.humanfactor.emf.vernacular.expression.path.ModelPath;
import com.humanfactor.emf.vernacular.icons.FigureSet;
import com.humanfactor.emf.vernacular.model.ClassEntry;
import com.humanfactor.emf.vernacular.model.DiagramSettings;
import com.humanfactor.emf.vernacular.model.EdgeSettings;
import com.humanfactor.emf.vernacular.model.FeatureEntry;
import com.humanfactor.emf.vernacular.model.NodeSettings;
import com.humanfactor.emf.vernacular.model.PreferenceSettings;
import com.humanfactor.emf.vernacular.model.VernacularModel;
import com.humanfactor.emf.vernacular.model.VernacularPackage;
import com.humanfactor.emf.vernacular.model.WizardPage;
import com.humanfactor.emf.vernacular.workbench.design.DomainPackage;

/**
 * The editors of a model file's texts that hold more than a name: paths,
 * conditions, label templates, orders and an action's values. They complete
 * the text from the application's model. Settings that are just a name have
 * references to pick instead.
 */
public final class ModelFileValueEditors {

	private static final VernacularPackage P = VernacularPackage.eINSTANCE;

	/** The settings that are label templates. */
	static final List<EStructuralFeature> TEMPLATES = List.of(P.getClassLanguage_Label(), P.getClassLanguage_Tooltip(),
			P.getGrouping_Label());

	/** The settings that are conditions on objects. */
	static final List<EStructuralFeature> CONDITIONS = List.of(P.getDecoratorSettings_Condition(),
			P.getFilterSettings_Condition(), P.getActionSettings_Condition(), P.getFeatureForms_ReadOnlyWhen(),
			P.getWizardPage_Condition(), P.getSection_Condition(), P.getField_Condition(), P.getField_EnabledWhen(),
			P.getStyleSettings_Condition());

	private ModelFileValueEditors() {
	}

	/** The editors for a document of model files that an {@linkplain ApplicationDesign application} shows. */
	public static ValueEditors create() {
		ValueEditors editors = ValueEditors.fromAnnotations();
		for (EStructuralFeature template : TEMPLATES) {
			assist(editors, template, ModelFileValueEditors::template);
		}
		for (EStructuralFeature condition : CONDITIONS) {
			assist(editors, condition, ModelFileValueEditors::condition);
		}
		assist(editors, P.getFeatureColumn_Feature(),
				(column, text, caret) -> ExpressionAssist.path(rows(column), feature -> true, text, caret));
		assist(editors, P.getField_Feature(),
				(field, text, caret) -> ExpressionAssist.path(one(classOf(field)), shown(field), text, caret));
		assist(editors, P.getNodeSettings_Path(), (node, text, caret) -> ExpressionAssist
				.path(one(objectsOf(Behavior.parentOf(node))), EReference.class::isInstance, text, caret));
		assist(editors, P.getActionSettings_Values(), of(ExpressionAssist::values, ModelFileValueEditors::classOf));
		assist(editors, P.getFeatureNavigation_Order(), of(ExpressionAssist::order, ModelFileValueEditors::ordered));
		for (EStructuralFeature color : List.of(P.getShapeDesign_Fill(), P.getShapeDesign_Stroke(),
				P.getFigureDesign_Color(), P.getBadgeDesign_Color())) {
			editors.feature(color, ValueEditor.color().withAssist(ModelFileValueEditors::color));
		}
		editors.feature(P.getPaletteColor_Value(), ValueEditor.color());
		assist(editors, P.getFigureDesign_Figure(), ModelFileValueEditors::figure);
		assist(editors, P.getBadgeDesign_Figure(), ModelFileValueEditors::figure);
		return editors;
	}

	/** The palette's colors: those that start with the text, or all of them after one is chosen. */
	private static List<Proposal> color(EObject setting, String text, int caret) {
		var application = ApplicationDesign.shownWith(setting);
		if (application == null) {
			return List.of();
		}
		String typed = text.substring(0, caret).strip().toLowerCase(Locale.ROOT);
		Map<String, String> colors = ApplicationIcons.of(application).colors();
		boolean any = colors.keySet().stream().noneMatch(name -> name.toLowerCase(Locale.ROOT).startsWith(typed))
				|| colors.containsKey(text.strip());
		return colors.entrySet().stream()
				.filter(color -> any || color.getKey().toLowerCase(Locale.ROOT).startsWith(typed))
				.map(color -> new Proposal(color.getKey(), color.getKey().length(),
						color.getKey() + "  " + color.getValue(), null))
				.toList();
	}

	/** The pictures whose name has the text in it. */
	private static List<Proposal> figure(EObject setting, String text, int caret) {
		String typed = text.substring(0, caret).strip().toLowerCase(Locale.ROOT);
		return pictures().stream().filter(name -> name.contains(typed))
				.map(name -> new Proposal(name, name.length(), name, null)).toList();
	}

	/** The names of every picture that a design can show, such as {@code fontawesome/book}. */
	public static List<String> pictures() {
		return FigureSet.PICTURES.stream()
				.flatMap(set -> FigureSet.get(set).names().stream().map(name -> set + "/" + name)).toList();
	}

	private static void assist(ValueEditors editors, EStructuralFeature setting, TextAssist assist) {
		editors.feature(setting, ValueEditor.text().withAssist(assist));
	}

	private interface Completion {
		List<Proposal> propose(EClass eClass, String text, int caret);
	}

	private static TextAssist of(Completion completion, Function<EObject, EClass> classOf) {
		return (setting, text, caret) -> {
			EClass eClass = classOf.apply(setting);
			return eClass == null ? List.of() : completion.propose(eClass, text, caret);
		};
	}

	private static List<Proposal> template(EObject setting, String text, int caret) {
		EClass eClass = classOf(setting);
		return eClass == null ? List.of() : ExpressionAssist.template(eClass, preferences(setting), text, caret);
	}

	private static List<Proposal> condition(EObject setting, String text, int caret) {
		EClass eClass = objectsOf(setting);
		return eClass == null ? List.of() : ExpressionAssist.condition(eClass, preferences(setting), text, caret);
	}

	private static Collection<EClass> one(EClass eClass) {
		return eClass == null ? List.of() : List.of(eClass);
	}

	/** The class a setting is about: that of the class entry it is in. */
	static EClass classOf(EObject setting) {
		EPackage described = ApplicationDesign.describedBy(setting);
		for (EObject o = setting; o != null && described != null; o = Behavior.parentOf(o)) {
			if (o instanceof ClassEntry entry) {
				return entry.getName() != null && described.getEClassifier(entry.getName()) instanceof EClass c ? c : null;
			}
		}
		return null;
	}

	/**
	 * The class of the objects a setting is about, which in a diagram are those
	 * of the node or line it is in; {@code null} while the diagram doesn't say.
	 */
	static EClass objectsOf(EObject setting) {
		for (EObject o = setting; o != null; o = Behavior.parentOf(o)) {
			if (o instanceof EdgeSettings edge) {
				return find(edge, edge.getSource());
			}
			if (o instanceof NodeSettings node) {
				if (node.getType() != null && !node.getType().isBlank()) {
					return find(node, node.getType());
				}
				EClass from = objectsOf(Behavior.parentOf(node));
				try {
					EClass reached = from == null || node.getPath() == null ? null
							: NodeDefinition.reached(ModelPath.parse(from, node.getPath().strip()));
					return reached == EcorePackage.Literals.EOBJECT ? null : reached;
				} catch (IllegalArgumentException e) {
					return null;
				}
			}
			if (o instanceof DiagramSettings) {
				break;
			}
		}
		return classOf(setting);
	}

	private static EClass find(EObject setting, String name) {
		EPackage described = ApplicationDesign.describedBy(setting);
		try {
			return described == null || name == null ? null : ModelPackages.find(described, name.strip());
		} catch (IllegalArgumentException e) {
			return null; // several packages have one
		}
	}

	/** The classes of the rows a column is for: in a tree-table, everything below the class. */
	private static Collection<EClass> rows(EObject column) {
		EClass eClass = classOf(column);
		return eClass != null && column.eContainmentFeature() == P.getClassTables_TreeColumns()
				? ModelPackages.descendants(eClass)
				: one(eClass);
	}

	/** The features the page a field is on can show. */
	private static Predicate<EStructuralFeature> shown(EObject field) {
		for (EObject o = field; o != null; o = Behavior.parentOf(o)) {
			if (o instanceof WizardPage page) {
				return page.eContainmentFeature() == P.getClassForms_Wizard() ? Initialization::fillsInPage
						: Initialization::shownOnForms;
			}
		}
		return Initialization::shownOnForms;
	}

	/** The class of the values a navigation entry orders. */
	private static EClass ordered(EObject setting) {
		EClass owner = classOf(setting);
		String name = ((FeatureEntry) setting).getName();
		return owner != null && name != null && owner.getEStructuralFeature(name) instanceof EReference reference
				? reference.getEReferenceType()
				: null;
	}

	/** The preferences the application's files declare, less those not yet complete. */
	public static List<Preference> preferences(EObject setting) {
		EObject root = setting;
		for (EObject o = setting; o != null; o = Behavior.parentOf(o)) {
			root = o;
		}
		List<Preference> preferences = new ArrayList<>();
		if (root instanceof VernacularModel file) {
			var application = ApplicationDesign.of(file);
			List<VernacularModel> files = application == null ? List.of(file)
					: ApplicationDesign.packagesOf(application).stream().map(DomainPackage::getFile)
							.filter(java.util.Objects::nonNull).toList();
			files.forEach(each -> each.getPreferences().forEach(entry -> add(preferences, entry)));
		}
		return preferences;
	}

	private static void add(List<Preference> preferences, PreferenceSettings entry) {
		try {
			preferences.add(new Preference(entry.getName(), PreferenceType.valueOf(entry.getType().getName().toUpperCase(java.util.Locale.ROOT)),
					null, entry.getLabel(), null, entry.getChoices()));
		} catch (RuntimeException e) {
			// A preference without a name or choices, which the check reports.
		}
	}
}

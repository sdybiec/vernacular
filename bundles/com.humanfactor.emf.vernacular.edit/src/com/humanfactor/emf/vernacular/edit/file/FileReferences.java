/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit.file;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.BiFunction;
import java.util.function.Function;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.ENamedElement;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;

import com.humanfactor.emf.vernacular.edit.behavior.Behavior;
import com.humanfactor.emf.vernacular.edit.diagram.NodeDefinition;
import com.humanfactor.emf.vernacular.edit.init.Initialization;
import com.humanfactor.emf.vernacular.expression.path.ModelPackages;
import com.humanfactor.emf.vernacular.expression.path.ModelPath;
import com.humanfactor.emf.vernacular.model.ClassEntry;
import com.humanfactor.emf.vernacular.model.DiagramSettings;
import com.humanfactor.emf.vernacular.model.EdgeSettings;
import com.humanfactor.emf.vernacular.model.EnumLanguage;
import com.humanfactor.emf.vernacular.model.NodeSettings;
import com.humanfactor.emf.vernacular.model.VernacularPackage;

/**
 * The references a Vernacular model file's names stand for, such as the
 * {@code EClass} a class's entry names. The file stores only names; its
 * metamodel has a derived reference beside each, {@code target} or
 * {@code targets}, which this computes from the name and sets by writing it:
 *
 * <pre>
 * Behavior behavior = FileReferences.addTo(Behavior.create(), settings -&gt; describedPackage);
 * document.setBehavior(behavior);
 * </pre>
 *
 * A form that shows the reference then lets a developer pick a class or
 * feature. The choices are those {@link VernacularFiles#check} accepts where
 * the setting is: a class or feature that already has an entry there isn't
 * offered again.
 * <ul>
 * <li>A name that isn't found has no reference. The file check reports it, and
 * the reference's field shows that problem.</li>
 * <li>Setting a list keeps the names in it that aren't found, after those
 * chosen, so editing one never loses another.</li>
 * <li>A path, such as a column's {@code author.name}, has no reference; it is
 * edited as text.</li>
 * </ul>
 * The references are for tools that edit model files. Reading and checking a
 * file doesn't use them, and without this behavior they can't be read.
 */
public final class FileReferences {

	private static final VernacularPackage P = VernacularPackage.eINSTANCE;

	private final Function<? super EObject, EPackage> described;

	private FileReferences(Function<? super EObject, EPackage> described) {
		this.described = Objects.requireNonNull(described, "described");
	}

	/**
	 * Adds the references to a behavior, and returns it.
	 *
	 * @param described gives the package that a setting's file describes, since
	 *                  a file doesn't say where its model is, or {@code null}
	 *                  while it isn't known. A new setting that isn't in a file
	 *                  yet has the object it will be created in as its
	 *                  {@link Behavior#parentOf parent}.
	 */
	public static Behavior addTo(Behavior behavior, Function<? super EObject, EPackage> described) {
		new FileReferences(described).register(behavior);
		return behavior;
	}

	private void register(Behavior behavior) {
		single(behavior, P.getClassEntry_Target(), P.getClassEntry_Name(), "name", this::unusedClasses,
				(entry, name) -> eClass(entry, name));
		single(behavior, P.getFeatureEntry_Target(), P.getFeatureEntry_Name(), "name, ^.name",
				entry -> unused(entry, P.getFeatureEntry_Name(), declared(classOf(entry))),
				(entry, name) -> named(declared(classOf(entry)), name));
		single(behavior, P.getEnumLanguage_Target(), P.getEnumLanguage_Name(), "name",
				entry -> unused(entry, P.getEnumLanguage_Name(), enums(entry)),
				(entry, name) -> named(enums(entry), name));
		single(behavior, P.getLiteralLanguage_Target(), P.getLiteralLanguage_Name(), "name, ^(EnumLanguage).name",
				entry -> unused(entry, P.getLiteralLanguage_Name(), literals(entry)),
				(entry, name) -> named(literals(entry), name));
		single(behavior, P.getFeatureColumn_Target(), P.getFeatureColumn_Feature(), "feature, ^(ClassTables).name",
				FileReferences.this::columnFeatures, (column, name) -> named(columnFeatures(column), name));
		single(behavior, P.getField_Target(), P.getField_Feature(),
				"feature, ^(Section).^(WizardPage).^(ClassForms).name", this::pageFeatures,
				(field, name) -> named(features(classOf(field)), name));
		single(behavior, P.getNodeSettings_TypeTarget(), P.getNodeSettings_Type(), "type", this::nodeTypes,
				this::diagramClass, this::diagramName);
		single(behavior, P.getEdgeSettings_SourceTarget(), P.getEdgeSettings_Source(), "source",
				this::modelClasses, this::diagramClass, this::diagramName);
		single(behavior, P.getEdgeSettings_ReferenceTarget(), P.getEdgeSettings_Reference(), "reference, source",
				edge -> edgeReferences((EdgeSettings) edge),
				(edge, name) -> named(edgeReferences((EdgeSettings) edge), name));
		many(behavior, P.getNavigatorTab_Targets(), P.getNavigatorTab_References(),
				"references, ^(ClassNavigation).name", this::containments, this::containments);
		many(behavior, P.getWizardPage_Targets(), P.getWizardPage_Features(), "features, ^(ClassForms).name",
				this::pageFeatures, page -> features(classOf(page)));
	}

	/** Finds the element a name stands for, or {@code null}. */
	private interface Lookup {
		ENamedElement find(EObject setting, String name);
	}

	private static void single(Behavior behavior, EReference target, EStructuralFeature name, String dependsOn,
			Function<EObject, ? extends Collection<? extends ENamedElement>> choices, Lookup lookup) {
		single(behavior, target, name, dependsOn, choices, lookup, (setting, element) -> element.getName());
	}

	/** @param nameOf the name to write for an element, when its own name isn't enough to find it */
	private static void single(Behavior behavior, EReference target, EStructuralFeature name, String dependsOn,
			Function<EObject, ? extends Collection<? extends ENamedElement>> choices, Lookup lookup,
			BiFunction<EObject, ENamedElement, String> nameOf) {
		behavior.derived(target, setting -> {
			String text = (String) setting.eGet(name);
			return text == null ? null : lookup.find(setting, text.strip());
		}, dependsOn, (setting, element) -> setting.eSet(name,
				element == null ? null : nameOf.apply(setting, (ENamedElement) element)));
		behavior.choices(target, (setting, offered) -> {
			List<Object> fitting = new ArrayList<>();
			if (!name.isRequired()) {
				fitting.add(null);
			}
			fitting.addAll(choices.apply(setting));
			return fitting;
		});
	}

	private static void many(Behavior behavior, EReference targets, EStructuralFeature names, String dependsOn,
			Function<EObject, ? extends Collection<? extends ENamedElement>> choices,
			Function<EObject, ? extends Collection<? extends ENamedElement>> known) {
		behavior.derived(targets, setting -> {
			List<ENamedElement> found = new ArrayList<>();
			for (Object name : (Collection<?>) setting.eGet(names)) {
				ENamedElement element = named(known.apply(setting), (String) name);
				if (element != null) {
					found.add(element);
				}
			}
			return found;
		}, dependsOn, (setting, elements) -> {
			List<String> written = new ArrayList<>();
			((Collection<?>) elements).forEach(element -> written.add(((ENamedElement) element).getName()));
			for (Object name : (Collection<?>) setting.eGet(names)) {
				if (named(known.apply(setting), (String) name) == null) {
					written.add((String) name);
				}
			}
			setting.eSet(names, written);
		});
		behavior.choices(targets, (setting, offered) -> choices.apply(setting));
	}

	private static <E extends ENamedElement> E named(Collection<E> elements, String name) {
		return elements.stream().filter(element -> element.getName() != null && element.getName().equals(name))
				.findFirst().orElse(null);
	}

	private EClass eClass(EObject setting, String name) {
		EPackage ePackage = described.apply(setting);
		return ePackage != null && name != null && ePackage.getEClassifier(name.strip()) instanceof EClass eClass
				? eClass : null;
	}

	/** The class a diagram names, which can be in any package of the model; {@code null} if it isn't one class. */
	private EClass diagramClass(EObject setting, String name) {
		EPackage ePackage = described.apply(setting);
		try {
			return ePackage == null || name == null ? null : ModelPackages.find(ePackage, name.strip());
		} catch (IllegalArgumentException e) {
			return null; // the file check reports it
		}
	}

	private String diagramName(EObject setting, ENamedElement eClass) {
		EPackage ePackage = described.apply(setting);
		return ePackage == null ? eClass.getName() : ModelPackages.nameOf(ePackage, (EClass) eClass);
	}

	/** The classes of every package of the model, for a diagram to name. */
	private List<EClass> modelClasses(EObject setting) {
		EPackage ePackage = described.apply(setting);
		return ePackage == null ? List.of() : ModelPackages.classes(ePackage);
	}

	private List<EClass> classes(EObject setting) {
		EPackage ePackage = described.apply(setting);
		return ePackage == null ? List.of() : FileChecker.classes(ePackage);
	}

	private List<EClass> unusedClasses(EObject entry) {
		return unused(entry, P.getClassEntry_Name(), classes(entry));
	}

	private List<EEnum> enums(EObject setting) {
		EPackage ePackage = described.apply(setting);
		return ePackage == null ? List.of() : FileChecker.enums(ePackage);
	}

	private Collection<? extends ENamedElement> literals(EObject entry) {
		return Behavior.parentOf(entry) instanceof EnumLanguage owner && owner.getName() != null
				&& named(enums(owner), owner.getName().strip()) instanceof EEnum eEnum ? eEnum.getELiterals() : List.of();
	}

	/** The nearest object that a setting is in, or will be, of a type; itself if it is one. */
	private static <T> T enclosing(EObject setting, Class<T> type) {
		for (EObject at = setting; at != null; at = Behavior.parentOf(at)) {
			if (type.isInstance(at)) {
				return type.cast(at);
			}
		}
		return null;
	}

	/** The class a setting is about: the one its entry names, or {@code null}. */
	private EClass classOf(EObject setting) {
		ClassEntry entry = enclosing(setting, ClassEntry.class);
		return entry == null ? null : eClass(entry, entry.getName());
	}

	private static Collection<EStructuralFeature> features(EClass eClass) {
		return eClass == null ? List.of() : eClass.getEAllStructuralFeatures();
	}

	private static Collection<EStructuralFeature> declared(EClass eClass) {
		return eClass == null ? List.of() : eClass.getEStructuralFeatures();
	}

	/** The elements that no other entry of the same list names. */
	private static <E extends ENamedElement> List<E> unused(EObject entry, EStructuralFeature name,
			Collection<E> elements) {
		Set<Object> used = new HashSet<>();
		EObject parent = Behavior.parentOf(entry);
		if (parent != null) {
			for (EReference list : parent.eClass().getEAllContainments()) {
				if (list.isMany() && (entry.eContainer() == null ? list.getEReferenceType() == entry.eClass()
						: list == entry.eContainmentFeature())) {
					for (Object other : (Collection<?>) parent.eGet(list)) {
						if (other != entry) {
							used.add(((EObject) other).eGet(name));
						}
					}
				}
			}
		}
		return elements.stream().filter(element -> !used.contains(element.getName())).toList();
	}

	private Collection<EReference> containments(EObject tab) {
		EClass eClass = classOf(tab);
		return eClass == null ? List.of() : eClass.getEAllContainments();
	}

	/** What a wizard's or form's page can name. */
	private List<EStructuralFeature> pageFeatures(EObject setting) {
		EObject page = enclosing(setting, com.humanfactor.emf.vernacular.model.WizardPage.class);
		boolean wizard = page != null && page.eContainmentFeature() == P.getClassForms_Wizard();
		return features(classOf(setting)).stream()
				.filter(feature -> wizard ? Initialization.fillsInPage(feature) : Initialization.shownOnForms(feature))
				.toList();
	}

	/** A column's features: its class's, or in a tree table, those of every class below it, once for each name. */
	private Collection<EStructuralFeature> columnFeatures(EObject column) {
		EClass eClass = classOf(column);
		if (eClass == null || column.eContainmentFeature() != P.getClassTables_TreeColumns()) {
			return features(eClass);
		}
		Map<String, EStructuralFeature> byName = new LinkedHashMap<>();
		ModelPackages.descendants(eClass).forEach(
				row -> row.getEAllStructuralFeatures().forEach(feature -> byName.putIfAbsent(feature.getName(), feature)));
		return byName.values();
	}

	/** The classes a node can be limited to: what its path reaches, and its subclasses. */
	private List<EClass> nodeTypes(EObject node) {
		EClass reached = reached(node);
		return modelClasses(node).stream().filter(eClass -> reached == null || reached.isSuperTypeOf(eClass)).toList();
	}

	/** The class a node's path reaches from the diagram's object, or the node it is in; {@code null} if it can't be read. */
	private EClass reached(EObject node) {
		EObject outer = Behavior.parentOf(node);
		EClass from = outer instanceof NodeSettings parent
				? parent.getType() != null && !parent.getType().isBlank() ? diagramClass(parent, parent.getType()) : reached(parent)
				: outer instanceof DiagramSettings ? classOf(outer) : null;
		String path = ((NodeSettings) node).getPath();
		if (from == null || path == null || path.isBlank()) {
			return null;
		}
		try {
			return NodeDefinition.reached(ModelPath.parse(from, path.strip()));
		} catch (IllegalArgumentException e) {
			return null; // the file check reports it
		}
	}

	private Collection<EReference> edgeReferences(EdgeSettings edge) {
		EClass source = diagramClass(edge, edge.getSource());
		return source == null ? List.of() : source.getEAllReferences();
	}
}

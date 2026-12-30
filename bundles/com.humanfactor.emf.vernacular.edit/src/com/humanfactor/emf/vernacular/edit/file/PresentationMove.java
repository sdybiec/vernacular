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

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EAnnotation;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EModelElement;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.ResourceSet;
import org.eclipse.emf.ecore.xmi.XMLResource;
import org.eclipse.emf.ecore.xmi.impl.EcoreResourceFactoryImpl;
import com.humanfactor.emf.vernacular.edit.Interaction;
import com.humanfactor.emf.vernacular.edit.ModelAnnotations;
import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.edit.action.SetValues;
import com.humanfactor.emf.vernacular.edit.decorate.Decorator;
import com.humanfactor.emf.vernacular.edit.diagram.DiagramDefinition;
import com.humanfactor.emf.vernacular.edit.diagram.Diagrams;
import com.humanfactor.emf.vernacular.edit.diagram.EdgeDefinition;
import com.humanfactor.emf.vernacular.edit.diagram.NodeDefinition;
import com.humanfactor.emf.vernacular.edit.preference.Preferences;
import com.humanfactor.emf.vernacular.edit.tree.TreeFilter;
import com.humanfactor.emf.vernacular.edit.tree.TreeOrder;
import com.humanfactor.emf.vernacular.expression.path.ModelVersions;
import com.humanfactor.emf.vernacular.model.ActionSettings;
import com.humanfactor.emf.vernacular.model.ClassActions;
import com.humanfactor.emf.vernacular.model.ClassDiagrams;
import com.humanfactor.emf.vernacular.model.ClassEntry;
import com.humanfactor.emf.vernacular.model.ClassForms;
import com.humanfactor.emf.vernacular.model.ClassIcons;
import com.humanfactor.emf.vernacular.model.ClassLanguage;
import com.humanfactor.emf.vernacular.model.ClassNavigation;
import com.humanfactor.emf.vernacular.model.ClassTables;
import com.humanfactor.emf.vernacular.model.ClassifiedPartitions;
import com.humanfactor.emf.vernacular.model.Column;
import com.humanfactor.emf.vernacular.model.DecoratorSettings;
import com.humanfactor.emf.vernacular.model.DiagramSettings;
import com.humanfactor.emf.vernacular.model.EdgeSettings;
import com.humanfactor.emf.vernacular.model.FeatureColumn;
import com.humanfactor.emf.vernacular.model.FeatureEntry;
import com.humanfactor.emf.vernacular.model.FeatureForms;
import com.humanfactor.emf.vernacular.model.FeaturePrivacy;
import com.humanfactor.emf.vernacular.model.FeatureIcons;
import com.humanfactor.emf.vernacular.model.FeatureNavigation;
import com.humanfactor.emf.vernacular.model.FilterSettings;
import com.humanfactor.emf.vernacular.model.FixedSizePartitions;
import com.humanfactor.emf.vernacular.model.Grouping;
import com.humanfactor.emf.vernacular.model.NavigatorTab;
import com.humanfactor.emf.vernacular.model.NodeSettings;
import com.humanfactor.emf.vernacular.model.Partitioning;
import com.humanfactor.emf.vernacular.model.VernacularFactory;
import com.humanfactor.emf.vernacular.model.VernacularModel;
import com.humanfactor.emf.vernacular.model.WizardPage;

/**
 * Moves a model's presentation annotations into a Vernacular model file, and
 * its domain annotations that still use the presentation source to the
 * domain source.
 * <p>
 * Run it on the model's current version only: earlier versions keep their
 * annotations, as they were released. The caller saves both the model and
 * the file afterwards.
 * <p>
 * Where the file already sets the same thing, the file's setting is kept,
 * the annotation is removed all the same (the file wins over it), and the
 * move lists what it dropped. A malformed annotation is left where it is
 * and listed too.
 */
public final class PresentationMove {

	/** The presentation keys on a class that move into the file. */
	public static final List<String> CLASS_KEYS = List.of(Presentation.LABEL, Presentation.TOOLTIP,
			Presentation.IMAGE, Presentation.DECORATORS, Presentation.HIDDEN, Presentation.FILTERS,
			Interaction.ACTIONS,
			Presentation.GROUP_REFERENCES,
			"navigator", "showRoot", "hideEmptyGroups", "columns", "treeColumns", "wizard", "form", Diagrams.KEY);

	/** The presentation keys on a feature that move into the file. */
	public static final List<String> FEATURE_KEYS = List.of(Presentation.PRIVATE, Presentation.GROUP, Presentation.PARTITION, Presentation.DECORATORS, "editor",
			Presentation.ORDER, Presentation.READ_ONLY_WHEN);

	/** The domain keys that move from the presentation source to the domain source. */
	public static final List<String> DOMAIN_KEYS = List.of(ModelAnnotations.ON_DELETE, ModelAnnotations.DEPENDS_ON);

	/**
	 * What a move did.
	 *
	 * @param moved   settings moved into the file, such as "Book: label"
	 * @param domain  domain annotations moved to the domain source
	 * @param dropped annotations removed or left behind, each with why
	 */
	public record Result(List<String> moved, List<String> domain, List<String> dropped) {

		/** Whether the move changed nothing. */
		public boolean isEmpty() {
			return moved.isEmpty() && domain.isEmpty() && dropped.isEmpty();
		}
	}

	private static final VernacularFactory FILES = VernacularFactory.eINSTANCE;

	private final EPackage ePackage;
	private final VernacularModel file;
	private final List<String> moved = new ArrayList<>();
	private final List<String> domain = new ArrayList<>();
	private final List<String> dropped = new ArrayList<>();

	private PresentationMove(EPackage ePackage, VernacularModel file) {
		this.ePackage = ePackage;
		this.file = file;
	}

	/**
	 * Moves a package's presentation annotations into a file, new or
	 * existing, and records the package's model version in it.
	 *
	 * @throws IllegalArgumentException if the file describes another package
	 */
	public static Result move(EPackage ePackage, VernacularModel file) {
		Objects.requireNonNull(ePackage);
		Objects.requireNonNull(file);
		String base = ModelVersions.baseURI(ePackage);
		if (file.getPackageURI() == null || file.getPackageURI().isBlank()) {
			file.setPackageURI(base);
		} else if (!file.getPackageURI().equals(base)) {
			throw new IllegalArgumentException(
					"The file describes package " + file.getPackageURI() + ", not " + base);
		}
		String version = ModelVersions.of(ePackage);
		if (version != null) {
			file.setModelVersion(version);
		}
		PresentationMove move = new PresentationMove(ePackage, file);
		for (EClassifier classifier : ePackage.getEClassifiers()) {
			if (classifier instanceof EClass eClass) {
				move.moveClass(eClass);
			}
		}
		return new Result(List.copyOf(move.moved), List.copyOf(move.domain), List.copyOf(move.dropped));
	}

	/**
	 * Moves the presentation annotations of the package in an {@code .ecore}
	 * file into a Vernacular model file, new or existing, then checks the
	 * file and saves both.
	 *
	 * @param ecore the model's current version
	 * @param file  the Vernacular model file; created if it does not exist
	 * @return what moved, and the problems that checking the file found,
	 *         if any
	 * @throws IOException              if a file cannot be read or saved
	 * @throws IllegalArgumentException if the {@code .ecore} holds no package,
	 *                                  or the file describes another package
	 */
	public static Checked moveFiles(URI ecore, URI file) throws IOException {
		ResourceSet resourceSet = VernacularFiles.newResourceSet();
		resourceSet.getResourceFactoryRegistry().getExtensionToFactoryMap().putIfAbsent("ecore",
				new EcoreResourceFactoryImpl());
		Resource model = resourceSet.getResource(ecore, true);
		if (model.getContents().isEmpty() || !(model.getContents().get(0) instanceof EPackage ePackage)) {
			throw new IllegalArgumentException(ecore + " holds no package");
		}
		Resource target;
		if (resourceSet.getURIConverter().exists(file, null)) {
			target = resourceSet.getResource(file, true);
		} else {
			target = resourceSet.createResource(file);
			if (target instanceof XMLResource xml) {
				xml.setEncoding("UTF-8");
			}
			target.getContents().add(FILES.createVernacularModel());
		}
		if (target.getContents().isEmpty() || !(target.getContents().get(0) instanceof VernacularModel vernacular)) {
			throw new IllegalArgumentException(file + " is not a Vernacular model file");
		}
		Result result = move(ePackage, vernacular);
		List<FileProblem> problems = List.of();
		try {
			VernacularFiles.check(ePackage, List.of(vernacular));
		} catch (VernacularFileException e) {
			problems = e.getProblems();
		}
		target.save(Map.of());
		if (!result.moved().isEmpty() || !result.domain().isEmpty() || !result.dropped().isEmpty()) {
			model.save(Map.of());
		}
		return new Checked(result, problems);
	}

	/**
	 * A move of files, and what checking the file found afterwards.
	 *
	 * @param result   what moved
	 * @param problems the mistakes and warnings in the file, if any
	 */
	public record Checked(Result result, List<FileProblem> problems) {
	}

	private void moveClass(EClass eClass) {
		String name = eClass.getName();
		for (String key : CLASS_KEYS) {
			String value = presentation(eClass, key);
			if (value == null) {
				continue;
			}
			String what = name + ": " + key;
			try {
				boolean set = switch (key) {
				case Presentation.LABEL -> {
					boolean free = language(eClass).getLabel() == null;
					if (free) {
						language(eClass).setLabel(value);
					}
					yield free;
				}
				case Presentation.TOOLTIP -> {
					boolean free = language(eClass).getTooltip() == null;
					if (free) {
						language(eClass).setTooltip(value);
					}
					yield free;
				}
				case Presentation.IMAGE -> {
					boolean free = icons(eClass).getImage() == null;
					if (free) {
						icons(eClass).setImage(relocate(value.strip()));
					}
					yield free;
				}
				case Presentation.DECORATORS -> fill(icons(eClass).getDecorators(), decorators(eClass, value));
				case Presentation.HIDDEN -> {
					boolean free = navigation(eClass).getHidden() == null;
					if (free) {
						navigation(eClass).setHidden(Boolean.valueOf(value.strip()));
					}
					yield free;
				}
				case Presentation.FILTERS -> fill(navigation(eClass).getFilters(), filters(eClass, value));
				case Interaction.ACTIONS -> fill(actions(eClass).getActions(), actions(eClass, value));
				case Presentation.GROUP_REFERENCES -> {
					boolean free = navigation(eClass).getGroupReferences() == null;
					if (free) {
						navigation(eClass).setGroupReferences(Boolean.valueOf(value.strip()));
					}
					yield free;
				}
				case "navigator" -> fill(navigation(eClass).getTabs(), tabs(value));
				case "hideEmptyGroups" -> {
					boolean free = navigation(eClass).getHideEmptyGroups() == null;
					if (free) {
						navigation(eClass).setHideEmptyGroups(Boolean.valueOf(value.strip()));
					}
					yield free;
				}
				case "showRoot" -> {
					boolean free = navigation(eClass).getShowRoot() == null;
					if (free) {
						navigation(eClass).setShowRoot(Boolean.valueOf(value.strip()));
					}
					yield free;
				}
				case "columns" -> fill(tables(eClass).getColumns(), columns(value));
				case "treeColumns" -> fill(tables(eClass).getTreeColumns(), columns(value));
				case "form" -> fill(forms(eClass).getForm(), pages(value));
				case Diagrams.KEY -> fill(diagrams(eClass).getDiagrams(), diagrams(eClass, value));
				default -> fill(forms(eClass).getWizard(), pages(value));
				};
				done(eClass, key, what, set);
			} catch (IllegalArgumentException e) {
				dropped.add(what + " left in place: " + e.getMessage());
			}
		}
		for (EStructuralFeature feature : eClass.getEStructuralFeatures()) {
			moveFeature(eClass, feature);
		}
		removeIfEmpty(eClass);
	}

	/** A {@code diagram} annotation's diagrams, as the file's settings; the annotation has no styles or tools. */
	private static List<DiagramSettings> diagrams(EClass eClass, String value) {
		List<DiagramSettings> settings = new ArrayList<>();
		for (DiagramDefinition diagram : Diagrams.parse(eClass, value)) {
			DiagramSettings setting = FILES.createDiagramSettings();
			setting.setName(diagram.name());
			setting.setLayout(com.humanfactor.emf.vernacular.model.DiagramLayout
					.get(diagram.layout().name().toLowerCase(java.util.Locale.ROOT)));
			setting.getNodes().addAll(nodes(diagram.nodes()));
			for (EdgeDefinition edge : diagram.edges()) {
				EdgeSettings edgeSetting = FILES.createEdgeSettings();
				edgeSetting.setSource(edge.source().getName());
				edgeSetting.setReference(edge.reference().getName());
				setting.getEdges().add(edgeSetting);
			}
			settings.add(setting);
		}
		return settings;
	}

	private static List<NodeSettings> nodes(List<NodeDefinition> nodes) {
		List<NodeSettings> settings = new ArrayList<>();
		for (NodeDefinition node : nodes) {
			NodeSettings setting = FILES.createNodeSettings();
			setting.setPath(node.path().toString());
			if (node.objectClass() != NodeDefinition.reached(node.path())) {
				setting.setType(node.objectClass().getName());
			}
			setting.getNodes().addAll(nodes(node.nodes()));
			settings.add(setting);
		}
		return settings;
	}

	private List<ActionSettings> actions(EClass eClass, String value) {
		SetValues.parseList(eClass, value);
		List<ActionSettings> settings = new ArrayList<>();
		for (String text : value.split(";")) {
			if (text.isBlank()) {
				continue;
			}
			SetValues.Parts parts = SetValues.split(text.strip());
			ActionSettings setting = FILES.createActionSettings();
			setting.setLabel(parts.label());
			setting.setValues(parts.values());
			setting.setCondition(parts.condition());
			settings.add(setting);
		}
		return settings;
	}

	private List<FilterSettings> filters(EClass eClass, String value) {
		List<FilterSettings> settings = new ArrayList<>();
		for (TreeFilter filter : TreeFilter.parseList(eClass, value)) {
			FilterSettings setting = FILES.createFilterSettings();
			setting.setName(filter.name());
			setting.setCondition(((com.humanfactor.emf.vernacular.expression.Condition) filter.condition()).getSource());
			setting.setOn(filter.on());
			settings.add(setting);
		}
		return settings;
	}

	private List<DecoratorSettings> decorators(EClass eClass, String value) {
		Decorator.parseList(eClass, value, path -> path); // fail on a bad condition
		List<DecoratorSettings> settings = new ArrayList<>();
		for (Decorator.Entry decorator : Decorator.parseEntries(value)) {
			DecoratorSettings setting = FILES.createDecoratorSettings();
			setting.setCondition(decorator.condition());
			setting.setImage(relocate(decorator.image()));
			setting.setCorner(com.humanfactor.emf.vernacular.model.Corner.get(decorator.corner().id()));
			setting.setPriority(decorator.priority());
			settings.add(setting);
		}
		return settings;
	}

	/**
	 * Rewrites an image path relative to the model's file as one relative to the
	 * Vernacular model file, when both have locations.
	 */
	private String relocate(String path) {
		URI uri = URI.createURI(path);
		Resource from = ePackage.eResource();
		Resource to = file.eResource();
		if (!uri.isRelative() || from == null || to == null || from.getURI() == null || to.getURI() == null
				|| from.getURI().isRelative() || to.getURI().isRelative()) {
			return path;
		}
		return uri.resolve(from.getURI()).deresolve(to.getURI(), true, true, true).toString();
	}

	private void moveFeature(EClass eClass, EStructuralFeature feature) {
		for (String key : FEATURE_KEYS) {
			String value = presentation(feature, key);
			if (value == null) {
				continue;
			}
			String what = eClass.getName() + "." + feature.getName() + ": " + key;
			try {
				boolean set = switch (key) {
				case Presentation.GROUP -> {
					Presentation.groupTemplate(value.strip(), feature.getEContainingClass()); // fail on a bad template
					boolean free = featureNavigation(eClass, feature).getGrouping() == null;
					if (free) {
						featureNavigation(eClass, feature).setGrouping(grouping(value));
					}
					yield free;
				}
				case Presentation.DECORATORS -> fill(featureIcons(eClass, feature).getDecorators(),
						decorators(feature.getEContainingClass(), value));
				case Presentation.PARTITION -> {
					boolean free = featureNavigation(eClass, feature).getPartitioning() == null;
					if (free) {
						featureNavigation(eClass, feature).setPartitioning(partitioning(value));
					}
					yield free;
				}
				case Presentation.READ_ONLY_WHEN -> {
					Preferences.condition(feature.getEContainingClass(), value); // fail early
					boolean free = featureForms(eClass, feature).getReadOnlyWhen() == null;
					if (free) {
						featureForms(eClass, feature).setReadOnlyWhen(value.strip());
					}
					yield free;
				}
				case Presentation.PRIVATE -> {
					List<FeaturePrivacy> entries = entry(file.getPrivacy(), eClass, FILES::createClassPrivacy).getFeatures();
					int before = entries.size();
					FeaturePrivacy entry = entry(entries, feature, FILES::createFeaturePrivacy);
					boolean free = entries.size() > before;
					if (free) {
						entry.setPrivate(Boolean.parseBoolean(value.strip()));
					}
					yield free;
				}
				case Presentation.ORDER -> {
					if (!(feature instanceof org.eclipse.emf.ecore.EReference reference)) {
						throw new IllegalArgumentException("only a reference's values can be ordered");
					}
					TreeOrder.parse(reference.getEReferenceType(), value); // fail early
					boolean free = featureNavigation(eClass, feature).getOrder() == null;
					if (free) {
						featureNavigation(eClass, feature).setOrder(value.strip());
					}
					yield free;
				}
				default -> {
					boolean free = featureForms(eClass, feature).getEditor() == null;
					if (free) {
						featureForms(eClass, feature).setEditor(value.strip());
					}
					yield free;
				}
				};
				done(feature, key, what, set);
			} catch (IllegalArgumentException e) {
				dropped.add(what + " left in place: " + e.getMessage());
			}
		}
		for (String key : DOMAIN_KEYS) {
			String value = presentation(feature, key);
			if (value == null) {
				continue;
			}
			String what = eClass.getName() + "." + feature.getName() + ": " + key;
			EAnnotation target = feature.getEAnnotation(ModelAnnotations.SOURCE);
			if (target != null && target.getDetails().get(key) != null) {
				dropped.add(what + " removed: the domain source already sets it");
			} else {
				if (target == null) {
					target = EcoreFactory.eINSTANCE.createEAnnotation();
					target.setSource(ModelAnnotations.SOURCE);
					feature.getEAnnotations().add(target);
				}
				target.getDetails().put(key, value);
				domain.add(what);
			}
			feature.getEAnnotation(Presentation.SOURCE).getDetails().removeKey(key);
		}
		removeIfEmpty(feature);
	}

	private void done(EModelElement element, String key, String what, boolean set) {
		if (set) {
			moved.add(what);
		} else {
			dropped.add(what + " removed: the file already sets it");
		}
		element.getEAnnotation(Presentation.SOURCE).getDetails().removeKey(key);
	}

	private static <T> boolean fill(List<T> target, List<T> values) {
		if (!target.isEmpty()) {
			return false;
		}
		target.addAll(values);
		return true;
	}

	private static String presentation(EModelElement element, String key) {
		EAnnotation annotation = element.getEAnnotation(Presentation.SOURCE);
		return annotation == null ? null : annotation.getDetails().get(key);
	}

	private static void removeIfEmpty(EModelElement element) {
		EAnnotation annotation = element.getEAnnotation(Presentation.SOURCE);
		if (annotation != null && annotation.getDetails().isEmpty() && annotation.getContents().isEmpty()
				&& annotation.getReferences().isEmpty() && annotation.getEAnnotations().isEmpty()) {
			element.getEAnnotations().remove(annotation);
		}
	}

	private ClassLanguage language(EClass eClass) {
		return entry(file.getLanguage(), eClass, FILES::createClassLanguage);
	}

	private ClassIcons icons(EClass eClass) {
		return entry(file.getIcons(), eClass, FILES::createClassIcons);
	}

	private ClassNavigation navigation(EClass eClass) {
		return entry(file.getNavigation(), eClass, FILES::createClassNavigation);
	}

	private ClassForms forms(EClass eClass) {
		return entry(file.getForms(), eClass, FILES::createClassForms);
	}

	private ClassTables tables(EClass eClass) {
		return entry(file.getTables(), eClass, FILES::createClassTables);
	}

	private ClassDiagrams diagrams(EClass eClass) {
		return entry(file.getDiagrams(), eClass, FILES::createClassDiagrams);
	}

	private ClassActions actions(EClass eClass) {
		return entry(file.getActions(), eClass, FILES::createClassActions);
	}

	private FeatureNavigation featureNavigation(EClass eClass, EStructuralFeature feature) {
		return entry(navigation(eClass).getFeatures(), feature, FILES::createFeatureNavigation);
	}

	private FeatureIcons featureIcons(EClass eClass, EStructuralFeature feature) {
		return entry(icons(eClass).getFeatures(), feature, FILES::createFeatureIcons);
	}

	private FeatureForms featureForms(EClass eClass, EStructuralFeature feature) {
		return entry(forms(eClass).getFeatures(), feature, FILES::createFeatureForms);
	}

	/** A context's entry for a class, added if the context has none. */
	private static <E extends ClassEntry> E entry(List<E> entries, EClass eClass, Supplier<E> create) {
		for (E entry : entries) {
			if (eClass.getName().equals(entry.getName())) {
				return entry;
			}
		}
		E entry = create.get();
		entry.setName(eClass.getName());
		entries.add(entry);
		return entry;
	}

	/** An entry for a feature, added if there is none. */
	private static <E extends FeatureEntry> E entry(List<E> entries, EStructuralFeature feature, Supplier<E> create) {
		for (E entry : entries) {
			if (feature.getName().equals(entry.getName())) {
				return entry;
			}
		}
		E entry = create.get();
		entry.setName(feature.getName());
		entries.add(entry);
		return entry;
	}

	/** Reads {@code Title: a, b | c}: tabs separated by bars, each with an optional title. */
	static List<NavigatorTab> tabs(String spec) {
		List<NavigatorTab> tabs = new ArrayList<>();
		for (String[] part : titled(spec)) {
			NavigatorTab tab = FILES.createNavigatorTab();
			tab.setTitle(part[0]);
			tab.getReferences().addAll(names(part[1]));
			tabs.add(tab);
		}
		return tabs;
	}

	/** Reads {@code Title: a, b | c}: pages separated by bars, each with an optional title. */
	static List<WizardPage> pages(String spec) {
		List<WizardPage> pages = new ArrayList<>();
		for (String[] part : titled(spec)) {
			WizardPage page = FILES.createWizardPage();
			page.setTitle(part[0]);
			page.getFeatures().addAll(names(part[1]));
			pages.add(page);
		}
		return pages;
	}

	private static List<String[]> titled(String spec) {
		List<String[]> parts = new ArrayList<>();
		for (String part : spec.split("\\|")) {
			String title = null;
			int colon = part.indexOf(':');
			if (colon >= 0) {
				title = part.substring(0, colon).strip();
				part = part.substring(colon + 1);
			}
			parts.add(new String[] { title == null || title.isEmpty() ? null : title, part });
		}
		return parts;
	}

	/** Reads {@code label, a, b}: columns separated by commas. */
	static List<Column> columns(String spec) {
		List<Column> columns = new ArrayList<>();
		for (String name : names(spec)) {
			if (name.equals("label")) {
				columns.add(FILES.createLabelColumn());
			} else {
				FeatureColumn column = FILES.createFeatureColumn();
				column.setFeature(name);
				columns.add(column);
			}
		}
		return columns;
	}

	private static List<String> names(String list) {
		List<String> names = new ArrayList<>();
		for (String name : list.split(",")) {
			if (!name.isBlank()) {
				names.add(name.strip());
			}
		}
		return names;
	}

	/** Reads {@code true}, {@code false} or a group node's name. */
	static Grouping grouping(String value) {
		Grouping grouping = FILES.createGrouping();
		String text = value.strip();
		if ("false".equalsIgnoreCase(text)) {
			grouping.setGrouped(false);
		} else if (!"true".equalsIgnoreCase(text)) {
			grouping.setLabel(text);
		}
		return grouping;
	}

	/** Reads {@code none}, {@code size:N}, {@code N} or {@code classifier:ID}. */
	static Partitioning partitioning(String value) {
		String text = value.strip();
		if (text.equals("none")) {
			return FILES.createNoPartitions();
		}
		if (text.startsWith("classifier:")) {
			ClassifiedPartitions classified = FILES.createClassifiedPartitions();
			classified.setClassifier(text.substring(11).strip());
			return classified;
		}
		String size = text.startsWith("size:") ? text.substring(5).strip() : text;
		if (size.matches("\\d+")) {
			FixedSizePartitions fixed = FILES.createFixedSizePartitions();
			fixed.setSize(Integer.parseInt(size));
			return fixed;
		}
		throw new IllegalArgumentException("partitioning must be none, size:N or classifier:ID, not '" + value + "'");
	}
}

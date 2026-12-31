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

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

import org.eclipse.emf.common.notify.impl.AdapterImpl;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EEnumLiteral;
import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EModelElement;
import org.eclipse.emf.ecore.ENamedElement;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EStructuralFeature;
import com.humanfactor.emf.vernacular.expression.ModelTexts;
import com.humanfactor.emf.vernacular.edit.decorate.Decorator;
import com.humanfactor.emf.vernacular.edit.diagram.DiagramDefinition;
import com.humanfactor.emf.vernacular.edit.action.ObjectAction;
import com.humanfactor.emf.vernacular.edit.preference.Preference;
import com.humanfactor.emf.vernacular.edit.preference.Preferences;
import com.humanfactor.emf.vernacular.edit.tree.TreeFilter;
import com.humanfactor.emf.vernacular.model.Column;
import com.humanfactor.emf.vernacular.model.Grouping;
import com.humanfactor.emf.vernacular.model.NavigatorTab;
import com.humanfactor.emf.vernacular.model.Partitioning;
import com.humanfactor.emf.vernacular.model.WizardPage;

/**
 * The settings of one or more Vernacular model files, combined and checked
 * against the package they describe. Files are combined in the order they
 * were loaded: a later file's setting replaces an earlier file's setting for
 * the same thing, and leaves its other settings alone.
 * <p>
 * Each getter returns only what the files set for that class or feature
 * itself, not what it inherits: the readers that use these settings look up
 * supertypes themselves, as they do for annotations. A getter returns
 * {@code null}, or an empty list, when no file sets it.
 */
public final class FileSettings {

	private final EPackage ePackage;
	private static final List<Consumer<EPackage>> LISTENERS = new CopyOnWriteArrayList<>();
	private static volatile int revision;
	/** The packages whose settings were read from files, and those files. */
	private static final Map<EPackage, List<URI>> FILES = new WeakHashMap<>();
	/** The preferences each package's registered settings declare. */
	private static final Map<EPackage, List<Preference>> DECLARED = new WeakHashMap<>();

	private final List<FileProblem> problems;
	final Map<EClass, String> labels = new HashMap<>();
	final Map<EClass, String> tooltips = new HashMap<>();
	final Map<EClass, Object> images = new HashMap<>();
	final Map<EClass, List<Decorator>> decorators = new HashMap<>();
	final Map<EClass, Boolean> hidden = new HashMap<>();
	final Map<EClass, List<TreeFilter>> filters = new HashMap<>();
	final Map<EClass, List<ObjectAction>> actions = new HashMap<>();
	final Map<EStructuralFeature, String> orders = new HashMap<>();
	final Map<EStructuralFeature, String> readOnlyWhen = new HashMap<>();
	final Map<EStructuralFeature, Boolean> privates = new HashMap<>();
	final Map<EClass, Boolean> groupReferences = new HashMap<>();
	final Map<EClass, Boolean> hideEmptyGroups = new HashMap<>();
	final Map<EClass, List<NavigatorTab>> navigators = new HashMap<>();
	final Map<EClass, Boolean> showRoots = new HashMap<>();
	final Map<EClass, List<Column>> columns = new HashMap<>();
	final Map<EClass, List<Column>> treeColumns = new HashMap<>();
	final Map<EClass, List<WizardPage>> wizards = new HashMap<>();
	final Map<EClass, List<WizardPage>> forms = new HashMap<>();
	final Map<EStructuralFeature, Grouping> groupings = new HashMap<>();
	final Map<EStructuralFeature, Partitioning> partitionings = new HashMap<>();
	final Map<EStructuralFeature, Object> groupImages = new HashMap<>();
	final Map<EStructuralFeature, List<Decorator>> groupDecorators = new HashMap<>();
	final Map<EStructuralFeature, Object> partitionImages = new HashMap<>();
	final Map<EStructuralFeature, String> editors = new HashMap<>();
	final Map<ENamedElement, String> names = new HashMap<>();
	final Map<EClass, String> plurals = new HashMap<>();
	final List<Preference> preferences = new java.util.ArrayList<>();
	final Map<ENamedElement, String> descriptions = new HashMap<>();
	/** What the pages, sections and fields kept here were copied from. */
	final Map<EObject, EObject> originals = new HashMap<>();
	final Map<EClass, List<DiagramDefinition>> diagrams = new HashMap<>();
	/** The translations beside the files, the first to look in first; see {@link ModelTexts}. */
	final List<Translations> translations = new java.util.ArrayList<>();

	FileSettings(EPackage ePackage, List<FileProblem> problems) {
		this.ePackage = ePackage;
		this.problems = List.copyOf(problems);
	}

	/**
	 * Returns the settings registered on the package of a class or feature,
	 * or {@code null} if no files are registered there.
	 */
	public static FileSettings of(EModelElement element) {
		EPackage ePackage = packageOf(element);
		if (ePackage == null) {
			return null;
		}
		for (Object adapter : ePackage.eAdapters()) {
			if (adapter instanceof Registration registration) {
				return registration.settings;
			}
		}
		return null;
	}

	private static EPackage packageOf(EModelElement element) {
		if (element instanceof EPackage ePackage) {
			return ePackage;
		}
		if (element instanceof EClassifier classifier) {
			return classifier.getEPackage();
		}
		if (element instanceof EEnumLiteral literal && literal.getEEnum() != null) {
			return literal.getEEnum().getEPackage();
		}
		if (element instanceof EStructuralFeature feature && feature.getEContainingClass() != null) {
			return feature.getEContainingClass().getEPackage();
		}
		return null;
	}

	/** The package these settings describe. */
	public EPackage getPackage() {
		return ePackage;
	}

	/** The warnings found when the files were loaded, such as a file older than the model. */
	public List<FileProblem> getWarnings() {
		return problems.stream().filter(problem -> !problem.isError()).toList();
	}

	/**
	 * Everything found wrong: the mistakes left out by
	 * {@link VernacularFiles#registerValid}, then the warnings. Settings
	 * registered any other way have no mistakes.
	 */
	public List<FileProblem> getProblems() {
		return problems;
	}

	/** A class's own label template. */
	public String getLabel(EClass eClass) {
		return labels.get(eClass);
	}

	/** A class's own icon, a URI resolved against the file it was read from. */
	public Object getImage(EClass eClass) {
		return images.get(eClass);
	}

	/** A class's own decorators, in the order the files give them; never {@code null}. */
	public List<Decorator> getDecorators(EClass eClass) {
		return decorators.getOrDefault(eClass, List.of());
	}

	/** Whether a class itself is hidden from the navigator, or {@code null} if the files do not say. */
	public Boolean getHidden(EClass eClass) {
		return hidden.get(eClass);
	}

	/** A class's own set-value actions; never {@code null}. */
	public List<ObjectAction> getActions(EClass eClass) {
		return actions.getOrDefault(eClass, List.of());
	}

	/** A class's own navigator filters; never {@code null}. */
	public List<TreeFilter> getFilters(EClass eClass) {
		return filters.getOrDefault(eClass, List.of());
	}

	/** The condition under which a feature can't be changed, as written, or {@code null}. */
	public String getReadOnlyWhen(EStructuralFeature feature) {
		return readOnlyWhen.get(feature);
	}

	/** Whether a feature is private, or {@code null} if the files do not say. */
	public Boolean getPrivate(EStructuralFeature feature) {
		return privates.get(feature);
	}

	/** How the navigator orders a reference's values, as written, or {@code null}. */
	public String getOrder(EStructuralFeature feature) {
		return orders.get(feature);
	}

	/** A class's own tooltip template. */
	public String getTooltip(EClass eClass) {
		return tooltips.get(eClass);
	}

	/** Whether a class groups its containment references, as its own setting. */
	public Boolean getGroupReferences(EClass eClass) {
		return groupReferences.get(eClass);
	}

	/** Whether a class leaves empty groups out of the tree, or {@code null} if the file doesn't say. */
	public Boolean getHideEmptyGroups(EClass eClass) {
		return hideEmptyGroups.get(eClass);
	}

	/** A root class's navigator tabs. */
	public List<NavigatorTab> getNavigator(EClass eClass) {
		return navigators.getOrDefault(eClass, List.of());
	}

	/** Whether a root class's navigator tabs show the root itself at the top, as its own setting. */
	public Boolean getShowRoot(EClass eClass) {
		return showRoots.get(eClass);
	}

	/** A class's table columns. */
	public List<Column> getColumns(EClass eClass) {
		return columns.getOrDefault(eClass, List.of());
	}

	/** The columns of a tree table rooted at a class. */
	public List<Column> getTreeColumns(EClass eClass) {
		return treeColumns.getOrDefault(eClass, List.of());
	}

	/** The pages of the wizard for a new object of a class. */
	public List<WizardPage> getWizard(EClass eClass) {
		return wizards.getOrDefault(eClass, List.of());
	}

	/** The diagrams a class's objects can be opened as, declared on the class itself. */
	public List<DiagramDefinition> getDiagrams(EClass eClass) {
		return diagrams.getOrDefault(eClass, List.of());
	}

	/** The pages of the form for an existing object of a class, where they differ from its wizard's. */
	public List<WizardPage> getForm(EClass eClass) {
		return forms.getOrDefault(eClass, List.of());
	}

	/**
	 * The page, section or field in the file that one of these settings' own is,
	 * without its mistakes; the setting itself if it isn't a copy.
	 */
	public EObject getOriginal(EObject setting) {
		return originals.getOrDefault(setting, setting);
	}

	/** Whether a many-valued containment reference's values are under a group node. */
	public Grouping getGrouping(EStructuralFeature feature) {
		return groupings.get(feature);
	}

	/** How a many-valued containment reference's values are split into partitions. */
	public Partitioning getPartitioning(EStructuralFeature feature) {
		return partitionings.get(feature);
	}

	/** The icon of a many-valued containment reference's group node, as a URI resolved against the file. */
	public Object getGroupImage(EStructuralFeature feature) {
		return groupImages.get(feature);
	}

	/** The decorators of a reference's group node, in the order the files give them; never {@code null}. */
	public List<Decorator> getGroupDecorators(EStructuralFeature feature) {
		return groupDecorators.getOrDefault(feature, List.of());
	}

	/** The icon of a many-valued containment reference's partitions, as a URI resolved against the file. */
	public Object getPartitionImage(EStructuralFeature feature) {
		return partitionImages.get(feature);
	}

	/** The name of a feature's property editor. */
	public String getEditor(EStructuralFeature feature) {
		return editors.get(feature);
	}

	/**
	 * The display name a file gives a class, feature or enumeration value,
	 * already translated, or {@code null} if none does.
	 */
	public String getName(ENamedElement element) {
		return names.get(element);
	}

	/** The plural name a file gives a class, already translated, or {@code null}. */
	public String getPlural(EClass eClass) {
		return plurals.get(eClass);
	}

	/**
	 * The description a file gives a class, feature or enumeration value,
	 * already translated, or {@code null} if none does.
	 */
	public String getDescription(ENamedElement element) {
		return descriptions.get(element);
	}

	/**
	 * The preferences the files declare, which registering them declares in
	 * {@link Preferences#getDefault()}.
	 */
	public List<Preference> getPreferences() {
		return List.copyOf(preferences);
	}

	void register() {
		register(List.of());
	}

	/** Registers settings read from files, which are remembered so they can be read again. */
	void register(List<URI> files) {
		remove(ePackage);
		setFiles(ePackage, files);
		ePackage.eAdapters().add(new Registration(this));
		synchronized (DECLARED) {
			DECLARED.put(ePackage, List.copyOf(preferences));
		}
		preferences.forEach(Preferences.getDefault()::declare);
		if (!translations.isEmpty()) {
			List<Translations> texts = List.copyOf(translations);
			ModelTexts.register(ePackage, key -> Translations.get(texts, key));
		}
		changed(ePackage);
	}

	static void unregister(EPackage ePackage) {
		setFiles(ePackage, List.of());
		if (remove(ePackage)) {
			changed(ePackage);
		}
	}

	/** Counts the changes to registered settings, for readers that keep what they made of them. */
	static int revision() {
		return revision;
	}

	static void addListener(Consumer<EPackage> listener) {
		LISTENERS.add(listener);
	}

	static void removeListener(Consumer<EPackage> listener) {
		LISTENERS.remove(listener);
	}

	private static void changed(EPackage ePackage) {
		synchronized (LISTENERS) {
			revision++;
		}
		LISTENERS.forEach(listener -> listener.accept(ePackage));
	}

	/** The packages whose registered settings were read from files, with the files. */
	static Map<EPackage, List<URI>> loaded() {
		synchronized (FILES) {
			return new HashMap<>(FILES);
		}
	}

	private static void setFiles(EPackage ePackage, List<URI> files) {
		synchronized (FILES) {
			if (files.isEmpty()) {
				FILES.remove(ePackage);
			} else {
				FILES.put(ePackage, List.copyOf(files));
			}
		}
	}

	private static boolean remove(EPackage ePackage) {
		boolean removed = false;
		for (org.eclipse.emf.common.notify.Adapter adapter : List.copyOf(ePackage.eAdapters())) {
			if (adapter instanceof Registration registration) {
				undeclare(ePackage, registration.settings.preferences);
				if (!registration.settings.translations.isEmpty()) {
					ModelTexts.register(ePackage, null);
				}
				ePackage.eAdapters().remove(adapter);
				removed = true;
			}
		}
		return removed;
	}

	/** Takes back a package's preferences, but not those another declares too, such as a copy of it being previewed. */
	private static void undeclare(EPackage ePackage, List<Preference> preferences) {
		synchronized (DECLARED) {
			DECLARED.remove(ePackage);
			for (Preference preference : preferences) {
				Preferences.getDefault().undeclare(preference.name());
				DECLARED.values().stream().flatMap(List::stream).filter(each -> each.name().equals(preference.name()))
						.findFirst().ifPresent(Preferences.getDefault()::declare);
			}
		}
	}

	private static final class Registration extends AdapterImpl {
		final FileSettings settings;

		Registration(FileSettings settings) {
			this.settings = settings;
		}

		@Override
		public boolean isAdapterForType(Object type) {
			return type == FileSettings.class;
		}
	}
}

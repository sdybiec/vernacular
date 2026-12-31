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
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EAnnotation;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EEnumLiteral;
import org.eclipse.emf.ecore.ENamedElement;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.resource.URIConverter;
import org.eclipse.emf.ecore.util.EcoreUtil;
import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.edit.action.ObjectAction;
import com.humanfactor.emf.vernacular.edit.action.SetValues;
import com.humanfactor.emf.vernacular.edit.decorate.Corner;
import com.humanfactor.emf.vernacular.edit.decorate.Decorator;
import com.humanfactor.emf.vernacular.edit.diagram.Arrow;
import com.humanfactor.emf.vernacular.edit.diagram.DiagramDefinition;
import com.humanfactor.emf.vernacular.edit.diagram.Diagrams;
import com.humanfactor.emf.vernacular.edit.diagram.LineStyle;
import com.humanfactor.emf.vernacular.edit.diagram.NodeShape;
import com.humanfactor.emf.vernacular.edit.diagram.Style;
import com.humanfactor.emf.vernacular.edit.init.Initialization;
import com.humanfactor.emf.vernacular.edit.label.LabelTemplate;
import com.humanfactor.emf.vernacular.edit.preference.Preference;
import com.humanfactor.emf.vernacular.edit.preference.PreferenceType;
import com.humanfactor.emf.vernacular.edit.preference.Preferences;
import com.humanfactor.emf.vernacular.edit.tree.TreeFilter;
import com.humanfactor.emf.vernacular.edit.tree.TreeOrder;
import com.humanfactor.emf.vernacular.edit.value.ValueEditors;
import com.humanfactor.emf.vernacular.expression.Condition;
import com.humanfactor.emf.vernacular.expression.ModelTexts;
import com.humanfactor.emf.vernacular.expression.path.ModelPackages;
import com.humanfactor.emf.vernacular.expression.path.ModelPath;
import com.humanfactor.emf.vernacular.expression.path.ModelVersions;
import com.humanfactor.emf.vernacular.model.ActionSettings;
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
import com.humanfactor.emf.vernacular.model.EnumLanguage;
import com.humanfactor.emf.vernacular.model.FeatureColumn;
import com.humanfactor.emf.vernacular.model.FeatureEntry;
import com.humanfactor.emf.vernacular.model.FeatureForms;
import com.humanfactor.emf.vernacular.model.FeatureIcons;
import com.humanfactor.emf.vernacular.model.FeatureNavigation;
import com.humanfactor.emf.vernacular.model.Field;
import com.humanfactor.emf.vernacular.model.FilterSettings;
import com.humanfactor.emf.vernacular.model.FixedSizePartitions;
import com.humanfactor.emf.vernacular.model.Grouping;
import com.humanfactor.emf.vernacular.model.LiteralLanguage;
import com.humanfactor.emf.vernacular.model.NavigatorTab;
import com.humanfactor.emf.vernacular.model.NodeSettings;
import com.humanfactor.emf.vernacular.model.PreferenceSettings;
import com.humanfactor.emf.vernacular.model.Section;
import com.humanfactor.emf.vernacular.model.StyleSettings;
import com.humanfactor.emf.vernacular.model.VernacularFactory;
import com.humanfactor.emf.vernacular.model.VernacularModel;
import com.humanfactor.emf.vernacular.model.VernacularPackage.Literals;
import com.humanfactor.emf.vernacular.model.WizardPage;

/**
 * Checks Vernacular model files against a package and combines them,
 * collecting every mistake before giving up.
 */
final class FileChecker {


	/** Where a model declares its validation rules, as the validation bundle reads them. */
	private static final String VALIDATION_SOURCE = "http://www.humanfactor.com/vernacular/validation";

	private final EPackage ePackage;
	private final String packageBase;
	private final String packageVersion;
	private final List<FileProblem> problems = new ArrayList<>();
	private final List<FileProblem> warnings = new ArrayList<>();
	private final List<Runnable> settings = new ArrayList<>();
	private FileSettings result;
	private URI file;
	private Translations translations;
	private URIConverter converter;
	private final List<Translations> allTranslations = new ArrayList<>();
	/** The last model that was read from a file, until the model's own keys are checked. */
	private VernacularModel last;
	private EObject at;
	private EStructuralFeature atFeature;

	FileChecker(EPackage ePackage) {
		this.ePackage = ePackage;
		packageBase = ModelVersions.baseURI(ePackage);
		packageVersion = ModelVersions.of(ePackage);
	}

	void add(VernacularModel model) {
		file = model.eResource() == null ? null : model.eResource().getURI();
		converter = model.eResource() != null && model.eResource().getResourceSet() != null
				? model.eResource().getResourceSet().getURIConverter()
				: URIConverter.INSTANCE;
		translations = Translations.beside(file, converter, Locale.getDefault());
		if (file != null) {
			last = model;
		}
		if (translations.found()) {
			allTranslations.add(0, translations); // a later file wins
		}
		if (!packageBase.equals(model.getPackageURI())) {
			error(model, Literals.VERNACULAR_MODEL__PACKAGE_URI, "describes package " + quote(model.getPackageURI()) + ", not " + quote(packageBase));
			return;
		}
		checkVersion(model);
		classes("language", model.getLanguage(), this::addLanguage);
		classes("icons", model.getIcons(), this::addIcons);
		classes("navigation", model.getNavigation(), this::addNavigation);
		classes("forms", model.getForms(), this::addForms);
		classes("tables", model.getTables(), this::addTables);
		classes("diagrams", model.getDiagrams(), (entry, eClass) -> {
			if (!entry.getDiagrams().isEmpty()) {
				checkDiagrams(entry.getDiagrams(), eClass);
			}
		});
		classes("actions", model.getActions(), (entry, eClass) -> {
			if (!entry.getActions().isEmpty()) {
				checkActions(entry.getActions(), eClass);
			}
		});
		classes("privacy", model.getPrivacy(), (entry, eClass) -> features("privacy", entry.getFeatures(), eClass,
				// Naming a feature here is enough to make it private.
				(featureEntry, feature) -> setting(() -> result.privates.put(feature,
						!Boolean.FALSE.equals(featureEntry.getPrivate())))));
		Set<String> enumNames = new HashSet<>();
		for (EnumLanguage entry : model.getEnums()) {
			String name = entry.getName();
			EClassifier classifier = name == null ? null : ePackage.getEClassifier(name);
			if (!(classifier instanceof EEnum eEnum)) {
				error(entry, Literals.ENUM_LANGUAGE__NAME, "there is no enumeration " + quote(name) + " in " + ePackage.getName()
						+ suggestion(name, enums(ePackage)));
			} else if (!enumNames.add(name)) {
				error(entry, Literals.ENUM_LANGUAGE__NAME, "enumeration " + name + " has two entries");
			} else {
				addEnum(entry, eEnum);
			}
		}
		Set<String> preferenceNames = new HashSet<>();
		for (PreferenceSettings entry : model.getPreferences()) {
			addPreference(entry, preferenceNames);
		}
	}

	/** Checks each entry of a context against the class it names; a class has at most one entry in a context. */
	private <E extends ClassEntry> void classes(String context, List<E> entries, BiConsumer<E, EClass> add) {
		Set<String> names = new HashSet<>();
		for (E entry : entries) {
			String name = entry.getName();
			EClassifier classifier = name == null ? null : ePackage.getEClassifier(name);
			if (!(classifier instanceof EClass eClass)) {
				error(entry, Literals.CLASS_ENTRY__NAME, "there is no class " + quote(name) + " in " + ePackage.getName()
						+ suggestion(name, classes(ePackage)));
			} else if (!names.add(name)) {
				error(entry, Literals.CLASS_ENTRY__NAME, "class " + name + " has two " + context + " entries");
			} else {
				add.accept(entry, eClass);
			}
		}
	}

	/** Checks each feature entry of a class's entry in a context against the feature it names. */
	private <E extends FeatureEntry> void features(String context, List<E> entries, EClass eClass,
			BiConsumer<E, EStructuralFeature> add) {
		Set<String> names = new HashSet<>();
		for (E entry : entries) {
			String name = entry.getName();
			EStructuralFeature feature = name == null ? null : eClass.getEStructuralFeature(name);
			if (feature == null) {
				error(entry, Literals.FEATURE_ENTRY__NAME, eClass.getName() + " has no feature " + quote(name)
						+ suggestion(name, eClass.getEAllStructuralFeatures()));
			} else if (feature.getEContainingClass() != eClass) {
				error(entry, Literals.FEATURE_ENTRY__NAME, eClass.getName() + "." + name + " is declared by " + feature.getEContainingClass().getName()
						+ ": set it in " + feature.getEContainingClass().getName() + "'s entry");
			} else if (!names.add(name)) {
				error(entry, Literals.FEATURE_ENTRY__NAME, eClass.getName() + "." + name + " has two " + context + " entries");
			} else {
				add.accept(entry, feature);
			}
		}
	}

	private void addPreference(PreferenceSettings entry, Set<String> names) {
		String name = entry.getName();
		if (!Preference.isName(name)) {
			error(entry, Literals.PREFERENCE_SETTINGS__NAME, "preference " + quote(name) + ": a preference's name must be a Java identifier");
			return;
		}
		if (!names.add(name)) {
			error(entry, Literals.PREFERENCE_SETTINGS__NAME, "preference " + name + " has two entries");
			return;
		}
		PreferenceType type = switch (entry.getType()) {
		case BOOLEAN -> PreferenceType.BOOLEAN;
		case STRING -> PreferenceType.STRING;
		case INTEGER -> PreferenceType.INTEGER;
		case CHOICE -> PreferenceType.CHOICE;
		};
		try {
			Preference preference = new Preference(name, type, blankToNull(entry.getDefaultValue()),
					text(entry, Literals.PREFERENCE_SETTINGS__LABEL, "preference " + name + " label", entry.getLabel()), blankToNull(entry.getCategory()),
					entry.getChoices());
			setting(() -> result.preferences.add(preference));
		} catch (IllegalArgumentException e) {
			error(entry, null, e.getMessage());
		}
	}

	private void addEnum(EnumLanguage entry, EEnum eEnum) {
		Set<String> literalNames = new HashSet<>();
		for (LiteralLanguage literalEntry : entry.getLiterals()) {
			String name = literalEntry.getName();
			EEnumLiteral literal = name == null ? null : eEnum.getEEnumLiteral(name);
			if (literal == null) {
				error(literalEntry, Literals.LITERAL_LANGUAGE__NAME, eEnum.getName() + " has no value " + quote(name) + suggestion(name, eEnum.getELiterals()));
			} else if (!literalNames.add(name)) {
				error(literalEntry, Literals.LITERAL_LANGUAGE__NAME, eEnum.getName() + "." + name + " has two entries");
			} else {
				String what = eEnum.getName() + "." + name;
				names(literal, what, literalEntry, Literals.LITERAL_LANGUAGE__DISPLAY_NAME, literalEntry.getDisplayName(),
						Literals.LITERAL_LANGUAGE__DESCRIPTION, literalEntry.getDescription());
			}
		}
	}

	/** Records a display name and description, translating {@code %key} texts. */
	private void names(ENamedElement element, String what, EObject entry, EStructuralFeature nameFeature,
			String displayName, EStructuralFeature descriptionFeature, String description) {
		String name = text(entry, nameFeature, what + "'s name", displayName);
		if (name != null) {
			setting(() -> result.names.put(element, name));
		}
		String help = text(entry, descriptionFeature, what + "'s description", description);
		if (help != null) {
			setting(() -> result.descriptions.put(element, help));
		}
	}

	/**
	 * A name or description as shown: the text itself, or for {@code %key}
	 * the key's translation. A missing translation is reported.
	 */
	private String text(EObject about, EStructuralFeature feature, String what, String value) {
		String text = blankToNull(value);
		if (text == null) {
			return null;
		}
		text = text.strip();
		if (!text.startsWith("%")) {
			return text;
		}
		String key = text.substring(1).strip();
		if (key.isEmpty()) {
			error(about, feature, what + ": '%' names no key");
			return null;
		}
		if (!translations.found()) {
			error(about, feature, what + " uses " + text + ", but there is no " + translations.fileName() + " beside the file");
			return null;
		}
		String translated = translations.get(key);
		if (translated == null) {
			error(about, feature, what + ": " + translations.fileName() + " has no key " + quote(key));
		}
		return translated;
	}

	/**
	 * A label template: the text itself, or for {@code %key} the key's
	 * translation, since the words around the places and their order differ
	 * between languages. A percent sign before a place, as in {@code %{done}},
	 * makes no key.
	 */
	private String template(EObject about, EStructuralFeature feature, String what, String value) {
		String template = blankToNull(value);
		return ModelTexts.isKey(template) && template.indexOf('{') < 0 ? text(about, feature, what, template) : template;
	}

	/**
	 * Warns of each message of the package's validation rules that is a key with no
	 * usable text beside any of the files. It is no error, since the mistake may be
	 * in the package, and a rule without a text uses its default.
	 */
	private void checkMessages() {
		if (last == null) {
			return;
		}
		VernacularModel model = last;
		last = null;
		for (EClass eClass : classes(ePackage)) {
			checkMessages(model, eClass, eClass.getName());
			for (EStructuralFeature feature : eClass.getEStructuralFeatures()) {
				checkMessages(model, feature, eClass.getName() + "." + feature.getName());
			}
		}
	}

	private void checkMessages(VernacularModel model, ENamedElement element, String where) {
		EAnnotation annotation = element.getEAnnotation(VALIDATION_SOURCE);
		if (annotation == null) {
			return;
		}
		for (Map.Entry<String, String> detail : annotation.getDetails()) {
			String name = detail.getKey();
			if (!("message".equals(name) || name != null && name.endsWith(".message"))
					|| !ModelTexts.isKey(detail.getValue())) {
				continue;
			}
			String what = where + ("message".equals(name) ? "" : "." + name.substring(0, name.lastIndexOf('.')))
					+ "'s message";
			String key = ModelTexts.keyOf(detail.getValue());
			String text = Translations.get(allTranslations, key);
			if (allTranslations.isEmpty()) {
				warning(model, null, what + " uses %" + key + ", but there is no " + translations.fileName() + " beside the file");
			} else if (text == null) {
				warning(model, null, what + ": " + translations.fileName() + " has no key " + quote(key));
			} else if (!ModelTexts.isMessage(text)) {
				warning(model, null, what + ": %" + key + " " + quote(text)
						+ " has a '{' that no number follows; its arguments are {0} and so on");
			}
		}
	}

	static List<EEnum> enums(EPackage ePackage) {
		List<EEnum> enums = new ArrayList<>();
		for (EClassifier classifier : ePackage.getEClassifiers()) {
			if (classifier instanceof EEnum eEnum) {
				enums.add(eEnum);
			}
		}
		return enums;
	}

	private void checkVersion(VernacularModel model) {
		String fileVersion = model.getModelVersion();
		if (packageVersion == null || fileVersion == null || fileVersion.isBlank()) {
			return;
		}
		int order = ModelVersions.compare(fileVersion.strip(), packageVersion);
		if (order < 0) {
			warning(model, Literals.VERNACULAR_MODEL__MODEL_VERSION, "was checked against model version " + fileVersion.strip() + ", but the model is at "
					+ packageVersion + "; update it with ModelEvolution.updateFile, which renames what the model renamed");
		} else if (order > 0) {
			error(model, Literals.VERNACULAR_MODEL__MODEL_VERSION, "is for model version " + fileVersion.strip() + ", newer than the model's " + packageVersion);
		}
	}

	private void checkDecorators(List<DecoratorSettings> entries, EClass eClass, String about,
			Consumer<List<Decorator>> set) {
		List<Decorator> decorators = new ArrayList<>();
		for (DecoratorSettings entry : entries) {
			String where = about + "'s decorator " + quote(entry.getCondition());
			Condition condition = null;
			try {
				condition = Preferences.condition(eClass, entry.getCondition() == null ? "" : entry.getCondition());
			} catch (IllegalArgumentException e) {
				error(entry, Literals.DECORATOR_SETTINGS__CONDITION, where + ": " + e.getMessage());
			}
			Object image = null;
			if (blankToNull(entry.getImage()) == null) {
				error(entry, Literals.DECORATOR_SETTINGS__IMAGE, where + " has no image");
			} else {
				image = image(entry, Literals.DECORATOR_SETTINGS__IMAGE, where + "'s image", entry.getImage());
			}
			if (condition == null || image == null) {
				continue;
			}
			decorators.add(Decorator.when(condition, image, Corner.parse(entry.getCorner().getLiteral()),
					entry.getPriority()));
		}
		settings(decorators, set);
	}

	/**
	 * Resolves an image path against the file, reporting it if nothing is
	 * there; returns the URI, or {@code null} after reporting.
	 */
	private Object image(EObject about, EStructuralFeature feature, String where, String path) {
		URI uri;
		try {
			uri = URI.createURI(path.strip());
		} catch (IllegalArgumentException e) {
			error(about, feature, where + ": " + quote(path) + " is not a path or URI");
			return null;
		}
		if (uri.isRelative() && file != null && !file.isRelative()) {
			uri = uri.resolve(file);
		}
		if (!uri.isRelative() && !converter.exists(uri, null)) {
			error(about, feature, where + ": there is no image at " + uri);
			return null;
		}
		return uri;
	}

	private void addLanguage(ClassLanguage entry, EClass eClass) {
		names(eClass, eClass.getName(), entry, Literals.CLASS_LANGUAGE__DISPLAY_NAME, entry.getDisplayName(),
				Literals.CLASS_LANGUAGE__DESCRIPTION, entry.getDescription());
		String plural = text(entry, Literals.CLASS_LANGUAGE__PLURAL_NAME, eClass.getName() + "'s plural name", entry.getPluralName());
		if (plural != null) {
			setting(() -> result.plurals.put(eClass, plural));
		}
		String label = template(entry, Literals.CLASS_LANGUAGE__LABEL, eClass.getName() + "'s label", entry.getLabel());
		if (label != null) {
			try {
				LabelTemplate.compile(label, eClass);
				setting(() -> result.labels.put(eClass, label));
			} catch (IllegalArgumentException e) {
				error(entry, Literals.CLASS_LANGUAGE__LABEL, eClass.getName() + "'s label: " + e.getMessage());
			}
		}
		String tooltip = template(entry, Literals.CLASS_LANGUAGE__TOOLTIP, eClass.getName() + "'s tooltip", entry.getTooltip());
		if (tooltip != null) {
			try {
				LabelTemplate.compile(tooltip, eClass);
				setting(() -> result.tooltips.put(eClass, tooltip));
			} catch (IllegalArgumentException e) {
				error(entry, Literals.CLASS_LANGUAGE__TOOLTIP, eClass.getName() + "'s tooltip: " + e.getMessage());
			}
		}
		features("language", entry.getFeatures(), eClass, (feature, eFeature) -> names(eFeature,
				eClass.getName() + "." + eFeature.getName(), feature, Literals.FEATURE_LANGUAGE__DISPLAY_NAME,
				feature.getDisplayName(), Literals.FEATURE_LANGUAGE__DESCRIPTION, feature.getDescription()));
	}

	private void addIcons(ClassIcons entry, EClass eClass) {
		String image = blankToNull(entry.getImage());
		if (image != null) {
			Object uri = image(entry, Literals.CLASS_ICONS__IMAGE, eClass.getName() + "'s image", image);
			if (uri != null) {
				setting(() -> result.images.put(eClass, uri));
			}
		}
		if (!entry.getDecorators().isEmpty()) {
			checkDecorators(entry.getDecorators(), eClass, eClass.getName(),
					checked -> result.decorators.put(eClass, checked));
		}
		features("icons", entry.getFeatures(), eClass, this::addIcons);
	}

	private void addIcons(FeatureIcons entry, EStructuralFeature feature) {
		String name = feature.getEContainingClass().getName() + "." + feature.getName();
		if (!(feature instanceof EReference reference && reference.isContainment() && reference.isMany())) {
			error(entry, Literals.FEATURE_ENTRY__NAME,
					name + ": only many-valued containment references have groups and partitions to give an icon");
			return;
		}
		Object group = optionalImage(entry, Literals.FEATURE_ICONS__IMAGE, name + "'s group image", entry.getImage());
		if (group != null) {
			setting(() -> result.groupImages.put(feature, group));
		}
		Object partition = optionalImage(entry, Literals.FEATURE_ICONS__PARTITION_IMAGE, name + "'s partition image",
				entry.getPartitionImage());
		if (partition != null) {
			setting(() -> result.partitionImages.put(feature, partition));
		}
		if (!entry.getDecorators().isEmpty()) {
			checkDecorators(entry.getDecorators(), feature.getEContainingClass(), name + "'s group",
					checked -> result.groupDecorators.put(feature, checked));
		}
	}

	/** Resolves an image path as {@link #image} does, or returns {@code null} if there is none. */
	private Object optionalImage(EObject about, EStructuralFeature feature, String where, String path) {
		return blankToNull(path) == null ? null : image(about, feature, where, path);
	}

	private void addNavigation(ClassNavigation entry, EClass eClass) {
		Boolean hidden = entry.getHidden();
		if (hidden != null) {
			setting(() -> result.hidden.put(eClass, hidden));
		}
		if (!entry.getFilters().isEmpty()) {
			List<TreeFilter> filters = new ArrayList<>();
			for (FilterSettings filter : entry.getFilters()) {
				String where = eClass.getName() + "'s filter " + quote(filter.getName());
				String name = text(filter, Literals.FILTER_SETTINGS__NAME, where + "'s name", filter.getName());
				if (name == null) {
					error(filter, Literals.FILTER_SETTINGS__NAME, eClass.getName() + "'s filter has no name");
					continue;
				}
				try {
					filters.add(TreeFilter.when(name, eClass, filter.getCondition() == null ? "" : filter.getCondition(),
							filter.isOn()));
				} catch (IllegalArgumentException e) {
					error(filter, Literals.FILTER_SETTINGS__CONDITION, where + ": " + e.getMessage());
				}
			}
			settings(filters, checked -> result.filters.put(eClass, checked));
		}
		Boolean groupReferences = entry.getGroupReferences();
		if (groupReferences != null) {
			setting(() -> result.groupReferences.put(eClass, groupReferences));
		}
		Boolean hideEmptyGroups = entry.getHideEmptyGroups();
		if (hideEmptyGroups != null) {
			setting(() -> result.hideEmptyGroups.put(eClass, hideEmptyGroups));
		}
		Boolean showRoot = entry.getShowRoot();
		if (showRoot != null) {
			setting(() -> result.showRoots.put(eClass, showRoot));
		}
		if (!entry.getTabs().isEmpty()) {
			checkNavigator(entry.getTabs(), eClass);
		}
		features("navigation", entry.getFeatures(), eClass, this::addNavigation);
	}

	private void addForms(ClassForms entry, EClass eClass) {
		if (!entry.getWizard().isEmpty()) {
			checkWizard(entry.getWizard(), eClass, "wizard", pages -> result.wizards.put(eClass, pages));
		}
		if (!entry.getForm().isEmpty()) {
			checkWizard(entry.getForm(), eClass, "form", pages -> result.forms.put(eClass, pages));
		}
		features("forms", entry.getFeatures(), eClass, this::addForms);
	}

	private void addTables(ClassTables entry, EClass eClass) {
		if (!entry.getColumns().isEmpty()) {
			checkColumns(entry.getColumns(), eClass, List.of(eClass), "columns",
					columns -> result.columns.put(eClass, columns));
		}
		if (!entry.getTreeColumns().isEmpty()) {
			checkColumns(entry.getTreeColumns(), eClass, ModelPackages.descendants(eClass), "tree columns",
					columns -> result.treeColumns.put(eClass, columns));
		}
	}

	private void checkActions(List<ActionSettings> entries, EClass eClass) {
		List<ObjectAction> actions = new ArrayList<>();
		for (ActionSettings action : entries) {
			String where = eClass.getName() + "'s action " + quote(action.getLabel());
			String actionLabel = text(action, Literals.ACTION_SETTINGS__LABEL, where + "'s label", action.getLabel());
			if (actionLabel == null) {
				error(action, Literals.ACTION_SETTINGS__LABEL, eClass.getName() + "'s action has no label");
				continue;
			}
			try {
				actions.add(SetValues.of(eClass, action.getId(), actionLabel, action.getValues(),
						action.getCondition()).withImage(optionalImage(action, Literals.ACTION_SETTINGS__IMAGE,
								where + "'s image", action.getImage())));
			} catch (IllegalArgumentException e) {
				error(action, null, where + ": " + e.getMessage());
			}
		}
		settings(actions, checked -> result.actions.put(eClass, checked));
	}

	private void checkDiagrams(List<DiagramSettings> entries, EClass eClass) {
		List<DiagramDefinition> diagrams = new ArrayList<>();
		Set<String> names = new HashSet<>();
		for (DiagramSettings entry : entries) {
			String where = eClass.getName() + "'s diagram " + quote(entry.getName());
			String name = text(entry, Literals.DIAGRAM_SETTINGS__NAME, where + "'s name", entry.getName());
			if (name == null) {
				if (blankToNull(entry.getName()) == null) {
					error(entry, Literals.DIAGRAM_SETTINGS__NAME, eClass.getName() + "'s diagram has no name");
				}
				continue;
			}
			if (!names.add(name)) {
				error(entry, Literals.DIAGRAM_SETTINGS__NAME, where + " is declared twice");
				continue;
			}
			at(entry, null);
			try {
				DiagramDefinition.Builder builder = DiagramDefinition.on(eClass, name)
						.layout(Diagrams.layout(entry.getLayout().getName()));
				for (NodeSettings node : entry.getNodes()) {
					at(node, Literals.NODE_SETTINGS__PATH);
					builder.node(node.getPath(), configure -> node(configure, node));
				}
				for (EdgeSettings edge : entry.getEdges()) {
					at(edge, Literals.EDGE_SETTINGS__SOURCE);
					EClass source = diagramClass(edge.getSource());
					at(edge, Literals.EDGE_SETTINGS__REFERENCE);
					builder.edge(source, edge.getReference(),
							configure -> edge(configure, edge));
				}
				at(entry, null);
				diagrams.add(builder.build());
			} catch (IllegalArgumentException e) {
				error(at, atFeature, where + ": " + e.getMessage());
			}
		}
		settings(diagrams, checked -> result.diagrams.put(eClass, checked));
	}

	/** Notes the setting being read into a diagram, which a mistake thrown there is about. */
	private void at(EObject object, EStructuralFeature feature) {
		at = object;
		atFeature = feature;
	}

	private void node(DiagramDefinition.NodeBuilder node, NodeSettings settings) {
		if (blankToNull(settings.getType()) != null) {
			at(settings, Literals.NODE_SETTINGS__TYPE);
			node.type(diagramClass(settings.getType()));
		}
		if (settings.getTool() != null) {
			node.tool(settings.getTool());
		}
		node.toolLabel(text(settings, Literals.NODE_SETTINGS__TOOL_LABEL,
				"the name of the tool for " + quote(settings.getPath()), settings.getToolLabel()));
		node.toolImage(optionalImage(settings, Literals.NODE_SETTINGS__TOOL_IMAGE,
				"the image of the tool for " + quote(settings.getPath()), settings.getToolImage()));
		at(settings, null);
		node.style(Style.of().shape(NodeShape.valueOf(settings.getShape().getName().toUpperCase(Locale.ROOT)))
				.size(settings.getWidth(), settings.getHeight()).foreground(settings.getForeground())
				.background(settings.getBackground()).darkForeground(settings.getDarkForeground())
				.darkBackground(settings.getDarkBackground()));
		for (StyleSettings style : settings.getStyles()) {
			Style look = style(style);
			node.when(condition(style), look);
		}
		for (NodeSettings nested : settings.getNodes()) {
			at(nested, Literals.NODE_SETTINGS__PATH);
			node.node(nested.getPath(), configure -> node(configure, nested));
		}
	}

	private void edge(DiagramDefinition.EdgeBuilder edge, EdgeSettings settings) {
		if (settings.getTool() != null) {
			edge.tool(settings.getTool());
		}
		edge.toolLabel(text(settings, Literals.EDGE_SETTINGS__TOOL_LABEL,
				"the name of the tool for " + quote(settings.getReference()), settings.getToolLabel()));
		edge.toolImage(optionalImage(settings, Literals.EDGE_SETTINGS__TOOL_IMAGE,
				"the image of the tool for " + quote(settings.getReference()), settings.getToolImage()));
		at(settings, null);
		edge.style(Style.of().lineStyle(LineStyle.valueOf(settings.getLineStyle().getName().toUpperCase(Locale.ROOT)))
				.lineWidth(settings.getLineWidth())
				.arrow(Arrow.valueOf(settings.getArrow().getName().toUpperCase(Locale.ROOT)))
				.foreground(settings.getForeground()).darkForeground(settings.getDarkForeground()));
		for (StyleSettings style : settings.getStyles()) {
			Style look = style(style);
			edge.when(condition(style), look);
		}
	}

	private String condition(StyleSettings style) {
		at(style, Literals.STYLE_SETTINGS__CONDITION);
		if (blankToNull(style.getCondition()) == null) {
			throw new IllegalArgumentException("a style has no condition");
		}
		return style.getCondition();
	}

	private Style style(StyleSettings settings) {
		at(settings, null);
		Style style = Style.of().foreground(settings.getForeground()).background(settings.getBackground())
				.darkForeground(settings.getDarkForeground()).darkBackground(settings.getDarkBackground())
				.lineWidth(settings.getLineWidth());
		if (settings.isSetShape()) {
			style = style.shape(NodeShape.valueOf(settings.getShape().getName().toUpperCase(Locale.ROOT)));
		}
		if (settings.isSetLineStyle()) {
			style = style.lineStyle(LineStyle.valueOf(settings.getLineStyle().getName().toUpperCase(Locale.ROOT)));
		}
		return style;
	}

	/** A class a diagram names, in the described package or another of its model. */
	private EClass diagramClass(String name) {
		if (name == null || name.isBlank()) {
			throw new IllegalArgumentException("an edge names no class");
		}
		EClass eClass = ModelPackages.find(ePackage, name.strip());
		if (eClass == null) {
			throw new IllegalArgumentException(ePackage.getName() + " has no class " + quote(name.strip())
					+ suggestion(name.strip(), ModelPackages.classes(ePackage)));
		}
		return eClass;
	}

	private void checkNavigator(List<NavigatorTab> tabs, EClass eClass) {
		List<NavigatorTab> checked = new ArrayList<>(EcoreUtil.copyAll(tabs));
		for (int i = 0; i < checked.size(); i++) {
			NavigatorTab tab = checked.get(i);
			NavigatorTab original = tabs.get(i);
			if (tab.getReferences().isEmpty()) {
				error(original, Literals.NAVIGATOR_TAB__REFERENCES, eClass.getName() + "'s navigator tab " + (i + 1) + " shows no references");
			}
			tab.setTitle(text(original, Literals.NAVIGATOR_TAB__TITLE, eClass.getName() + "'s navigator tab " + (i + 1) + "'s title",
					tab.getTitle()));
			tab.getReferences().removeIf(name -> {
				if (eClass.getEStructuralFeature(name) instanceof EReference reference && reference.isContainment()) {
					return false;
				}
				error(original, Literals.NAVIGATOR_TAB__REFERENCES, eClass.getName() + "'s navigator: " + quote(name) + " is not a containment reference"
						+ suggestion(name, eClass.getEAllContainments()));
				return true;
			});
		}
		checked.removeIf(tab -> tab.getReferences().isEmpty());
		settings(checked, sound -> result.navigators.put(eClass, sound));
	}

	private void checkColumns(List<Column> columns, EClass eClass, List<EClass> rowClasses, String what,
			Consumer<List<Column>> put) {
		List<Column> checked = new ArrayList<>();
		for (Column column : columns) {
			if (column.getWidth() < 0) {
				error(column, Literals.COLUMN__WIDTH, eClass.getName() + "'s " + what + ": a width can't be negative: " + column.getWidth());
			}
			if (column instanceof FeatureColumn featureColumn) {
				String name = featureColumn.getFeature();
				if (name != null && ModelPath.isPath(name)) {
					String problem = pathProblem(rowClasses, name);
					if (problem != null) {
						error(column, Literals.FEATURE_COLUMN__FEATURE, eClass.getName() + "'s " + what + ": in '" + name + "', " + problem);
					} else {
						checked.add(column);
					}
					continue;
				}
				if (name == null || rowClasses.stream().noneMatch(c -> c.getEStructuralFeature(name) != null)) {
					List<EStructuralFeature> candidates = new ArrayList<>();
					rowClasses.forEach(c -> candidates.addAll(c.getEAllStructuralFeatures()));
					error(column, Literals.FEATURE_COLUMN__FEATURE, eClass.getName() + "'s " + what + ": " + (rowClasses.size() == 1 && rowClasses.get(0) == eClass
							? eClass.getName() + " has no feature " : "nothing below " + eClass.getName() + " has a feature ")
							+ quote(name) + suggestion(name, candidates));
					continue;
				}
			}
			checked.add(column);
		}
		settings(checked, put);
	}

	/**
	 * Why a column's path applies to none of the row classes, or {@code null}
	 * if it applies to one and ends with a feature.
	 */
	private static String pathProblem(List<EClass> rowClasses, String text) {
		String first = null;
		for (EClass rowClass : rowClasses) {
			try {
				ModelPath path = ModelPath.parse(rowClass, text);
				if (path.last() instanceof ModelPath.FeatureStep last && !last.repeated()) {
					return null;
				}
				return "a column's path must end with a feature";
			} catch (IllegalArgumentException e) {
				if (first == null) {
					first = e.getMessage();
				}
			}
		}
		return first;
	}

	/**
	 * Checks a class's wizard or form pages, and keeps what is sound in them.
	 *
	 * @param kind "wizard" or "form", for messages
	 */
	private void checkWizard(List<WizardPage> pages, EClass eClass, String kind,
			java.util.function.Consumer<List<WizardPage>> keep) {
		EcoreUtil.Copier copier = new EcoreUtil.Copier();
		List<WizardPage> copy = new ArrayList<>(copier.copyAll(pages));
		copier.copyReferences();
		Map<EObject, EObject> originals = new HashMap<>();
		copier.forEach((original, copied) -> originals.put(copied, original));
		for (int i = 0; i < copy.size(); i++) {
			WizardPage page = copy.get(i);
			WizardPage original = pages.get(i);
			String where = eClass.getName() + "'s " + kind + " page " + (i + 1);
			if (page.getFeatures().isEmpty() && page.getSections().isEmpty()) {
				error(original, Literals.WIZARD_PAGE__FEATURES, where + " has no features or sections");
			}
			page.setTitle(text(original, Literals.WIZARD_PAGE__TITLE, where + "'s title", page.getTitle()));
			page.getFeatures().removeIf(name -> !wizardFeature(original, Literals.WIZARD_PAGE__FEATURES, eClass, name, kind));
			if (!wizardCondition(original, Literals.WIZARD_PAGE__CONDITION, where, eClass, page.getCondition())) {
				page.setCondition(null);
			}
			for (int j = 0; j < page.getSections().size(); j++) {
				Section section = page.getSections().get(j);
				Section originalSection = original.getSections().get(j);
				String inSection = where + "'s section " + (j + 1);
				section.setTitle(text(originalSection, Literals.SECTION__TITLE, inSection + "'s title", section.getTitle()));
				if (section.getFields().isEmpty()) {
					error(originalSection, Literals.SECTION__FIELDS, inSection + " has no fields");
				}
				if (section.getColumns() < 1) {
					error(originalSection, Literals.SECTION__COLUMNS, inSection + " needs at least one column");
					section.setColumns(1);
				}
				if (!wizardCondition(originalSection, Literals.SECTION__CONDITION, inSection, eClass, section.getCondition())) {
					section.setCondition(null);
				}
				List<Field> unusable = new ArrayList<>();
				for (int k = 0; k < section.getFields().size(); k++) {
					Field field = section.getFields().get(k);
					if (!checkField(field, originalSection.getFields().get(k), inSection, eClass, kind)) {
						unusable.add(field);
					}
				}
				section.getFields().removeAll(unusable);
			}
			page.getSections().removeIf(section -> section.getFields().isEmpty());
		}
		copy.removeIf(page -> page.getFeatures().isEmpty() && page.getSections().isEmpty());
		setting(() -> result.originals.putAll(originals));
		settings(copy, keep);
	}

	/**
	 * Checks a section's field, clearing what is wrong about it.
	 *
	 * @param field    a copy to clear
	 * @param original the field in the file, which problems are about
	 *
	 * @return {@code false} if there is nothing for it to show
	 */
	private boolean checkField(Field field, Field original, String inSection, EClass eClass, String kind) {
		String name = blankToNull(field.getFeature());
		if (name == null) {
			error(original, Literals.FIELD__FEATURE, inSection + " has a field with no feature");
			return false;
		}
		name = name.strip();
		boolean ok = true;
		if (eClass.getEStructuralFeature(name) == null && ModelPath.isPath(name)) {
			try {
				ModelPath.parse(eClass, name);
			} catch (IllegalArgumentException e) {
				error(original, Literals.FIELD__FEATURE, eClass.getName() + "'s " + kind + ": " + e.getMessage());
				ok = false;
			}
		} else {
			ok = wizardFeature(original, Literals.FIELD__FEATURE, eClass, name, kind);
		}
		String inField = inSection + "'s field " + quote(name);
		if (!wizardCondition(original, Literals.FIELD__CONDITION, inField, eClass, field.getCondition())) {
			field.setCondition(null);
		}
		if (!wizardCondition(original, Literals.FIELD__ENABLED_WHEN, inField + "'s enabledWhen", eClass, field.getEnabledWhen())) {
			field.setEnabledWhen(null);
		}
		field.setLabel(text(original, Literals.FIELD__LABEL, inField + "'s label", field.getLabel()));
		field.setHelp(text(original, Literals.FIELD__HELP, inField + "'s help", field.getHelp()));
		if (!editorName(original, Literals.FIELD__WIDGET, inField + "'s widget", field.getWidget())) {
			field.setWidget(null);
		}
		return ok;
	}

	/** Checks a feature named on a wizard or form page; reports and returns {@code false} if it can't be filled in. */
	private boolean wizardFeature(EObject about, EStructuralFeature setting, EClass eClass, String name, String kind) {
		EStructuralFeature feature = eClass.getEStructuralFeature(name);
		if (feature == null) {
			error(about, setting, eClass.getName() + "'s " + kind + ": no feature named " + quote(name)
					+ suggestion(name, eClass.getEAllStructuralFeatures()));
			return false;
		}
		if ("form".equals(kind) ? !Initialization.shownOnForms(feature) : !Initialization.fillsInPage(feature)) {
			error(about, setting, "form".equals(kind)
					? eClass.getName() + "'s form: " + quote(name) + " cannot be shown on a form: "
							+ Initialization.whyNotOnForms(feature)
					: eClass.getName() + "'s " + kind + ": " + quote(name)
							+ " cannot be filled in: only changeable, single-valued attributes and references can");
			return false;
		}
		return true;
	}

	/** Checks a page's, section's or field's condition, if it has one. */
	private boolean wizardCondition(EObject about, EStructuralFeature feature, String where, EClass eClass, String condition) {
		if (blankToNull(condition) == null) {
			return true;
		}
		try {
			Preferences.condition(eClass, condition);
			return true;
		} catch (IllegalArgumentException e) {
			error(about, feature, where + "'s condition " + quote(condition) + ": " + e.getMessage());
			return false;
		}
	}

	/** The grouping with its label translated, or without a label if there is a mistake in it, which is reported. */
	private Grouping checkLabel(Grouping grouping, EStructuralFeature feature, String name) {
		String label = template(grouping, Literals.GROUPING__LABEL, name + "'s group label", grouping.getLabel());
		try {
			Presentation.groupTemplate(label, feature.getEContainingClass());
		} catch (IllegalArgumentException e) {
			error(grouping, Literals.GROUPING__LABEL, name + "'s group label: " + e.getMessage());
			label = null;
		}
		if (Objects.equals(label, blankToNull(grouping.getLabel()))) {
			return grouping;
		}
		Grouping checked = VernacularFactory.eINSTANCE.createGrouping();
		checked.setGrouped(grouping.isGrouped());
		checked.setLabel(label);
		return checked;
	}

	private void addNavigation(FeatureNavigation entry, EStructuralFeature feature) {
		String name = feature.getEContainingClass().getName() + "." + feature.getName();
		boolean groupable = feature instanceof EReference reference && reference.isContainment() && reference.isMany();
		if (entry.getGrouping() != null || entry.getPartitioning() != null) {
			if (!groupable) {
				error(entry, entry.getGrouping() != null ? Literals.FEATURE_NAVIGATION__GROUPING
						: Literals.FEATURE_NAVIGATION__PARTITIONING,
						name + ": only many-valued containment references can be grouped or partitioned");
			} else {
				var grouping = entry.getGrouping();
				if (grouping != null) {
					var checked = checkLabel(grouping, feature, name);
					setting(() -> result.groupings.put(feature, checked));
				}
				var partitioning = entry.getPartitioning();
				if (partitioning instanceof FixedSizePartitions fixed && fixed.getSize() < 1) {
					error(fixed, Literals.FIXED_SIZE_PARTITIONS__SIZE, name + ": partitions must hold at least 1 value, not " + fixed.getSize());
				} else if (partitioning instanceof ClassifiedPartitions classified
						&& blankToNull(classified.getClassifier()) == null) {
					error(classified, Literals.CLASSIFIED_PARTITIONS__CLASSIFIER, name + ": partitioning by classifier names no classifier");
				} else if (partitioning != null) {
					setting(() -> result.partitionings.put(feature, partitioning));
				}
			}
		}
		String order = blankToNull(entry.getOrder());
		if (order != null) {
			String where = feature.getEContainingClass().getName() + "." + feature.getName() + "'s order";
			if (!(feature instanceof EReference reference) || !reference.isMany()) {
				error(entry, Literals.FEATURE_NAVIGATION__ORDER, where + ": only a many-valued reference's values can be ordered");
			} else {
				try {
					TreeOrder.parse(reference.getEReferenceType(), order);
					setting(() -> result.orders.put(reference, order.strip()));
				} catch (IllegalArgumentException e) {
					error(entry, Literals.FEATURE_NAVIGATION__ORDER, where + ": " + e.getMessage());
				}
			}
		}
	}

	private void addForms(FeatureForms entry, EStructuralFeature feature) {
		String editor = blankToNull(entry.getEditor());
		if (editor != null && editorName(entry, Literals.FEATURE_FORMS__EDITOR, feature.getEContainingClass().getName() + "." + feature.getName()
				+ "'s editor", editor)) {
			setting(() -> result.editors.put(feature, editor.strip()));
		}
		String readOnlyWhen = blankToNull(entry.getReadOnlyWhen());
		if (readOnlyWhen != null) {
			try {
				Preferences.condition(feature.getEContainingClass(), readOnlyWhen);
				setting(() -> result.readOnlyWhen.put(feature, readOnlyWhen.strip()));
			} catch (IllegalArgumentException e) {
				error(entry, Literals.FEATURE_FORMS__READ_ONLY_WHEN, feature.getEContainingClass().getName() + "." + feature.getName() + "'s readOnlyWhen: "
						+ e.getMessage());
			}
		}
	}

	/** Everything wrong, the errors first. */
	List<FileProblem> problems() {
		checkMessages();
		List<FileProblem> all = new ArrayList<>(problems);
		all.addAll(warnings);
		return all;
	}

	FileSettings result() {
		if (!problems.isEmpty()) {
			throw new VernacularFileException(problems());
		}
		return validResult();
	}

	/** What is right, with everything found wrong listed. */
	FileSettings validResult() {
		result = new FileSettings(ePackage, problems());
		result.translations.addAll(allTranslations);
		settings.forEach(Runnable::run);
		return result;
	}

	/** Keeps the sound entries of a list, unless none are. */
	private <T> void settings(List<T> sound, Consumer<List<T>> put) {
		if (!sound.isEmpty()) {
			List<T> copy = List.copyOf(sound);
			setting(() -> put.accept(copy));
		}
	}

	private void setting(Runnable put) {
		settings.add(put);
	}

	/** Reports a mistake in a setting, about one of its features unless that is {@code null}. */
	private void error(EObject about, EStructuralFeature feature, String message) {
		problems.add(new FileProblem(file, FileProblem.Severity.ERROR, message, about, feature));
	}

	private void warning(EObject about, EStructuralFeature feature, String message) {
		warnings.add(new FileProblem(file, FileProblem.Severity.WARNING, message, about, feature));
	}

	/**
	 * Checks the syntax of a value editor's name: a {@code file:} name must list
	 * file name patterns. Other names are registered by applications, so are
	 * only looked up when used.
	 */
	private boolean editorName(EObject about, EStructuralFeature feature, String where, String name) {
		if (blankToNull(name) == null) {
			return true;
		}
		try {
			ValueEditors.filePatterns(name);
			return true;
		} catch (IllegalArgumentException e) {
			error(about, feature, where + ": " + e.getMessage());
			return false;
		}
	}

	private static String blankToNull(String text) {
		return text == null || text.isBlank() ? null : text;
	}

	private static String quote(String name) {
		return name == null ? "(no name)" : "'" + name + "'";
	}

	static List<EClass> classes(EPackage ePackage) {
		return ePackage.getEClassifiers().stream().filter(EClass.class::isInstance).map(EClass.class::cast).toList();
	}

	/** "; did you mean 'x'?" for the closest name, if one is close enough. */
	static String suggestion(String name, Collection<? extends ENamedElement> candidates) {
		if (name == null) {
			return "";
		}
		String best = null;
		int bestDistance = Integer.MAX_VALUE;
		for (ENamedElement candidate : candidates) {
			int distance = distance(name.toLowerCase(), candidate.getName().toLowerCase());
			if (distance < bestDistance) {
				best = candidate.getName();
				bestDistance = distance;
			}
		}
		return best != null && bestDistance <= Math.max(2, name.length() / 3) ? "; did you mean '" + best + "'?" : "";
	}

	private static int distance(String a, String b) {
		int[] previous = new int[b.length() + 1];
		int[] current = new int[b.length() + 1];
		for (int j = 0; j <= b.length(); j++) {
			previous[j] = j;
		}
		for (int i = 1; i <= a.length(); i++) {
			current[0] = i;
			for (int j = 1; j <= b.length(); j++) {
				int cost = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
				current[j] = Math.min(Math.min(current[j - 1] + 1, previous[j] + 1), previous[j - 1] + cost);
			}
			int[] swap = previous;
			previous = current;
			current = swap;
		}
		return previous[b.length()];
	}
}

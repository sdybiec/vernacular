/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit.init;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Predicate;

import org.eclipse.emf.common.notify.AdapterFactory;
import org.eclipse.emf.ecore.EAnnotation;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.edit.provider.IItemPropertyDescriptor;
import org.eclipse.emf.edit.provider.IItemPropertySource;
import org.eclipse.osgi.util.NLS;
import com.humanfactor.emf.vernacular.edit.DisplayNames;
import com.humanfactor.emf.vernacular.edit.FeatureMaps;
import com.humanfactor.emf.vernacular.edit.ModelAnnotations;
import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.edit.file.FileSettings;
import com.humanfactor.emf.vernacular.edit.file.VernacularFiles;
import com.humanfactor.emf.vernacular.edit.messages.Messages;
import com.humanfactor.emf.vernacular.edit.preference.Preferences;
import com.humanfactor.emf.vernacular.expression.Condition;
import com.humanfactor.emf.vernacular.expression.path.ModelPath;
import com.humanfactor.emf.vernacular.model.WizardPage;

/**
 * Which of a new object's features the user fills in when creating it, page
 * by page. Objects of classes without pages are created as usual.
 * <p>
 * Declare the pages with a {@code wizard} annotation on the EClass (source
 * {@link Presentation#SOURCE}), or in code, which wins. Pages are separated
 * by {@code |}, and each lists features by name, optionally after a title:
 *
 * <pre>
 * wizard = "Book: title, isbn | Details: pages, author"
 * </pre>
 *
 * Subclasses inherit their nearest supertype's pages. Only single-valued
 * attributes and non-containment references can be filled in; features with
 * a lower bound of at least one are required.
 */
public class Initialization {

	/** Annotation key for an EClass's wizard pages. */
	public static final String WIZARD = "wizard";

	/**
	 * Annotation key for an EClass's form pages, for an existing object, where
	 * they should differ from its wizard's; same syntax as {@link #WIZARD}.
	 */
	public static final String FORM = "form";

	/**
	 * One page: a title, its sections, and when it is shown.
	 *
	 * @param condition when the page is shown, such as a {@link Condition}; always
	 *                  if {@code null}
	 * @param setting   the page in a Vernacular model file it was read from, or
	 *                  {@code null}
	 */
	public record Page(String title, List<Section> sections, Predicate<EObject> condition, EObject setting) {
		public Page {
			Objects.requireNonNull(title, "title");
			sections = List.copyOf(sections);
		}

		/** A page that isn't from a file. */
		public Page(String title, List<Section> sections, Predicate<EObject> condition) {
			this(title, sections, condition, null);
		}

		/** Equal if it says the same, wherever it was read from. */
		@Override
		public boolean equals(Object other) {
			return other instanceof Page that && Objects.equals(title, that.title) && Objects.equals(sections, that.sections)
					&& Objects.equals(condition, that.condition);
		}

		@Override
		public int hashCode() {
			return Objects.hash(title, sections, condition);
		}

		@Override
		public String toString() {
			return "Page[title=" + title + ", sections=" + sections + ", condition=" + condition + "]";
		}

		/** A page of features, one per row, always shown. */
		public Page(String title, List<EStructuralFeature> features) {
			this(title, List.of(Section.of(features)), null);
		}

		/** The features filled in on the page, in order; path fields are left out. */
		public List<EStructuralFeature> features() {
			return sections.stream().flatMap(section -> section.fields().stream())
					.map(FieldLayout::feature).filter(Objects::nonNull).toList();
		}
	}

	/**
	 * Part of a page that lays out its fields in columns.
	 *
	 * @param title     shown above the fields; none if {@code null}
	 * @param columns   how many fields are laid out side by side, at least one
	 * @param condition when the section is shown; always if {@code null}
	 * @param setting   the section in a Vernacular model file it was read from, or
	 *                  {@code null}, also for the features a page lists
	 */
	public record Section(String title, int columns, List<FieldLayout> fields, Predicate<EObject> condition,
			EObject setting) {
		public Section {
			if (columns < 1) {
				throw new IllegalArgumentException("A section needs at least one column");
			}
			fields = List.copyOf(fields);
		}

		/** A section that isn't from a file. */
		public Section(String title, int columns, List<FieldLayout> fields, Predicate<EObject> condition) {
			this(title, columns, fields, condition, null);
		}

		/** Equal if it says the same, wherever it was read from. */
		@Override
		public boolean equals(Object other) {
			return other instanceof Section that && Objects.equals(title, that.title) && columns == that.columns
					&& Objects.equals(fields, that.fields) && Objects.equals(condition, that.condition);
		}

		@Override
		public int hashCode() {
			return Objects.hash(title, columns, fields, condition);
		}

		@Override
		public String toString() {
			return "Section[title=" + title + ", columns=" + columns + ", fields=" + fields
					+ ", condition=" + condition + "]";
		}

		/** An untitled section of features, one per row, always shown. */
		public static Section of(List<EStructuralFeature> features) {
			return new Section(null, 1, features.stream().map(FieldLayout::of).toList(), null);
		}
	}

	/**
	 * One field of a section: a feature to fill in, or a path whose value is
	 * shown but not edited.
	 *
	 * @param feature     the feature filled in, or {@code null} for a path
	 * @param path        the path shown, or {@code null} for a feature
	 * @param widget      the name of the value editor to use, or {@code null}
	 *                    for the feature's own
	 * @param label       the field's label, or {@code null} for the feature's
	 *                    display name
	 * @param help        help text, or {@code null} for the feature's
	 *                    description
	 * @param condition   when the field is shown; always if {@code null}
	 * @param enabledWhen when the field can be changed; always if {@code null}
	 * @param setting     the field in a Vernacular model file it was read from, or
	 *                    {@code null}, also for a feature that a page lists
	 */
	public record FieldLayout(EStructuralFeature feature, ModelPath path, String widget, String label, String help,
			Predicate<EObject> condition, Predicate<EObject> enabledWhen, EObject setting) {
		public FieldLayout {
			if ((feature == null) == (path == null)) {
				throw new IllegalArgumentException("A field has either a feature or a path");
			}
		}

		/** A field that isn't from a file. */
		public FieldLayout(EStructuralFeature feature, ModelPath path, String widget, String label, String help,
				Predicate<EObject> condition, Predicate<EObject> enabledWhen) {
			this(feature, path, widget, label, help, condition, enabledWhen, null);
		}

		/** Equal if it says the same, wherever it was read from. */
		@Override
		public boolean equals(Object other) {
			return other instanceof FieldLayout that && Objects.equals(feature, that.feature) && Objects.equals(path, that.path)
					&& Objects.equals(widget, that.widget) && Objects.equals(label, that.label)
					&& Objects.equals(help, that.help) && Objects.equals(condition, that.condition)
					&& Objects.equals(enabledWhen, that.enabledWhen);
		}

		@Override
		public int hashCode() {
			return Objects.hash(feature, path, widget, label, help, condition, enabledWhen);
		}

		@Override
		public String toString() {
			return "FieldLayout[feature=" + feature + ", path=" + path + ", widget=" + widget
					+ ", label=" + label + ", help=" + help + ", condition=" + condition
					+ ", enabledWhen=" + enabledWhen + "]";
		}

		public static FieldLayout of(EStructuralFeature feature) {
			return new FieldLayout(Objects.requireNonNull(feature), null, null, null, null, null, null);
		}

		public static FieldLayout of(ModelPath path) {
			return new FieldLayout(null, Objects.requireNonNull(path), null, null, null, null, null);
		}

		public FieldLayout withWidget(String widget) {
			return new FieldLayout(feature, path, widget, label, help, condition, enabledWhen, setting);
		}

		public FieldLayout withLabel(String label) {
			return new FieldLayout(feature, path, widget, label, help, condition, enabledWhen, setting);
		}

		public FieldLayout withHelp(String help) {
			return new FieldLayout(feature, path, widget, label, help, condition, enabledWhen, setting);
		}

		public FieldLayout shownWhen(Predicate<EObject> condition) {
			return new FieldLayout(feature, path, widget, label, help, condition, enabledWhen, setting);
		}

		public FieldLayout enabledWhen(Predicate<EObject> enabledWhen) {
			return new FieldLayout(feature, path, widget, label, help, condition, enabledWhen, setting);
		}
	}

	private final boolean useAnnotations;
	private final Map<EClass, String> specs = new HashMap<>();
	private final Map<EClass, List<Page>> layouts = new HashMap<>();
	private final Map<EClass, List<Page>> resolved = new HashMap<>();
	private int revision = VernacularFiles.revision();
	private final Map<EClass, Initializer> initializers = new HashMap<>();
	private final Map<EClass, String> formSpecs = new HashMap<>();
	private final Map<EClass, List<Page>> formLayouts = new HashMap<>();
	private boolean categoryPages = true;

	/** Pages read from the model's Vernacular model files, then its annotations. */
	public static Initialization fromAnnotations() {
		return new Initialization(true);
	}

	/** Pages set up only in code. */
	public static Initialization empty() {
		return new Initialization(false);
	}

	protected Initialization(boolean useAnnotations) {
		this.useAnnotations = useAnnotations;
	}

	/**
	 * Sets the pages for a class and its subclasses, in the annotation's
	 * syntax.
	 *
	 * @throws IllegalArgumentException if the pages are malformed
	 */
	public Initialization wizard(EClass eClass, String pages) {
		parse(pages, eClass); // fail early
		specs.put(Objects.requireNonNull(eClass), pages);
		layouts.remove(eClass);
		resolved.clear();
		return this;
	}

	/**
	 * Sets the pages for a class and its subclasses: its layout, with
	 * sections, columns, paths and conditions.
	 */
	public Initialization wizard(EClass eClass, List<Page> pages) {
		layouts.put(Objects.requireNonNull(eClass), List.copyOf(pages));
		specs.remove(eClass);
		resolved.clear();
		return this;
	}

	/**
	 * Sets the form pages for an existing object of a class and its
	 * subclasses, in the annotation's syntax, where they should differ from
	 * its wizard's.
	 *
	 * @throws IllegalArgumentException if the pages are malformed
	 */
	public Initialization form(EClass eClass, String pages) {
		parse(pages, eClass, "Form"); // fail early
		formSpecs.put(Objects.requireNonNull(eClass), pages);
		formLayouts.remove(eClass);
		return this;
	}

	/**
	 * Sets the form pages for an existing object of a class and its
	 * subclasses, where they should differ from its wizard's: its layout, with
	 * sections, columns, paths and conditions.
	 */
	public Initialization form(EClass eClass, List<Page> pages) {
		formLayouts.put(Objects.requireNonNull(eClass), List.copyOf(pages));
		formSpecs.remove(eClass);
		return this;
	}

	/** Provisions new objects of a class and its subclasses with code; see {@link Initializer}. */
	public Initialization initializer(EClass eClass, Initializer initializer) {
		initializers.put(Objects.requireNonNull(eClass), Objects.requireNonNull(initializer));
		return this;
	}

	/**
	 * The initializer for new objects of a class: its own, or the nearest
	 * superclass's; {@code null} if none.
	 */
	public Initializer getInitializer(EClass eClass) {
		Initializer own = initializers.get(eClass);
		if (own != null) {
			return own;
		}
		List<EClass> supertypes = eClass.getEAllSuperTypes();
		for (int i = supertypes.size() - 1; i >= 0; i--) {
			Initializer inherited = initializers.get(supertypes.get(i));
			if (inherited != null) {
				return inherited;
			}
		}
		return null;
	}

	/**
	 * Whether a class without pages of its own gets one page per category of
	 * its features; on by default.
	 */
	public Initialization categoryPages(boolean on) {
		categoryPages = on;
		return this;
	}

	/**
	 * Returns the pages for a new object: its class's own, set in code, a
	 * Vernacular model file or an annotation; else, if any feature the user
	 * can fill in has a category, one page per category (see
	 * {@link #byCategory}); else an empty list, and the object is created as
	 * usual.
	 *
	 * @param adapterFactory gives generated item providers' categories; may
	 *                       be {@code null}
	 */
	public List<Page> getPages(EObject object, AdapterFactory adapterFactory) {
		List<Page> pages = getPages(object.eClass());
		return pages.isEmpty() && categoryPages ? byCategory(object, adapterFactory) : pages;
	}

	/**
	 * Returns the pages of a form for an existing object. Going from its class
	 * up through its superclasses, the first class that sets form pages or
	 * wizard pages of its own, in code, a Vernacular model file or an
	 * annotation, gives them, its form pages before its wizard pages; so a
	 * class's form uses its wizard's layout unless it sets a separate one.
	 * Without any, one page per category, as for a new object; else one page
	 * titled by the class with every feature a user fills in. Empty only if
	 * there is no such feature.
	 *
	 * @param adapterFactory gives generated item providers' categories; may
	 *                       be {@code null}
	 * @throws IllegalArgumentException if a {@code form} or {@code wizard}
	 *                                  annotation is malformed
	 */
	public List<Page> getFormPages(EObject object, AdapterFactory adapterFactory) {
		return getFormPages(object.eClass(), object, adapterFactory);
	}

	/**
	 * The pages of a class's form, for an object of it or of a subclass that may
	 * have pages of its own: {@link #getFormPages(EObject, AdapterFactory)} as
	 * though the object were of that class.
	 */
	public List<Page> getFormPages(EClass eClass, EObject object, AdapterFactory adapterFactory) {
		List<EClass> classes = new ArrayList<>(eClass.getEAllSuperTypes());
		classes.add(eClass);
		for (int i = classes.size() - 1; i >= 0; i--) {
			List<Page> own = ownForm(classes.get(i), eClass);
			if (own == null) {
				own = own(classes.get(i), eClass);
			}
			if (own != null) {
				return own;
			}
		}
		List<Page> pages = categoryPages ? byCategory(object, adapterFactory, true) : List.of();
		if (!pages.isEmpty()) {
			return pages;
		}
		List<EStructuralFeature> features = object.eClass().getEAllStructuralFeatures().stream()
				.filter(Initialization::inForms).toList();
		return features.isEmpty() ? List.of() : List.of(new Page(DisplayNames.name(object.eClass()), features));
	}

	/**
	 * One page per category of the features a user fills in for a new object:
	 * features of a category share a page titled by it, in model order, and
	 * features without a category go on a first page titled by the class.
	 * A feature's category is its item property descriptor's, as a generated
	 * item provider gives it from the GenModel, or else its {@code category}
	 * domain annotation. Empty if no feature has a category.
	 *
	 * <p>
	 * The features are those that can be changed and are stored with the
	 * object: not derived, transient or volatile, not containments or
	 * containers, and single-valued.
	 */
	public static List<Page> byCategory(EObject object, AdapterFactory adapterFactory) {
		return byCategory(object, adapterFactory, false);
	}

	/**
	 * One page per category, as {@link #byCategory(EObject, AdapterFactory)}
	 * gives them for a new object, or with {@code forForm}, of the features an
	 * existing object's form shows ({@link #inForms}): many-valued ones too.
	 */
	public static List<Page> byCategory(EObject object, AdapterFactory adapterFactory, boolean forForm) {
		IItemPropertySource source = adapterFactory == null ? null
				: adapterFactory.adapt(object, IItemPropertySource.class) instanceof IItemPropertySource found
						? found
						: null;
		Map<String, List<EStructuralFeature>> byCategory = new LinkedHashMap<>();
		List<EStructuralFeature> uncategorized = new ArrayList<>();
		for (EStructuralFeature feature : object.eClass().getEAllStructuralFeatures()) {
			if (!(forForm ? inForms(feature) : fillsIn(feature))) {
				continue;
			}
			String category = category(object, feature, source);
			if (category == null) {
				uncategorized.add(feature);
			} else {
				byCategory.computeIfAbsent(category, key -> new ArrayList<>()).add(feature);
			}
		}
		if (byCategory.isEmpty()) {
			return List.of();
		}
		List<Page> pages = new ArrayList<>();
		if (!uncategorized.isEmpty()) {
			pages.add(new Page(DisplayNames.name(object.eClass()), uncategorized));
		}
		byCategory.forEach((category, features) -> pages.add(new Page(category, features)));
		return List.copyOf(pages);
	}

	private static boolean fillsIn(EStructuralFeature feature) {
		return inForms(feature) && !feature.isMany();
	}

	/**
	 * Whether an existing object's form shows a feature by default: it can be
	 * changed and is stored with the object, and is no containment or
	 * container. Many-valued features are edited in a values dialog.
	 */
	public static boolean inForms(EStructuralFeature feature) {
		if (FeatureMaps.isFeatureMap(feature)) {
			return false;
		}
		boolean stored = !feature.isDerived() && !feature.isTransient() && !feature.isVolatile()
				|| FeatureMaps.isInFeatureMap(feature);
		return feature.isChangeable() && stored
				&& !(feature instanceof EReference reference && (reference.isContainment() || reference.isContainer()));
	}

	/** Whether a wizard page may name a feature: as a form page may, and changeable and single-valued. */
	public static boolean fillsInPage(EStructuralFeature feature) {
		return shownOnForms(feature) && feature.isChangeable() && !feature.isMany();
	}

	/**
	 * Whether a form page may name a feature: no containment or container. A
	 * feature that can't be changed, such as a computed one, is only shown. A
	 * changeable derived feature's field can be edited if the object's behavior
	 * can set it, and is otherwise only shown. A feature map can be named if all
	 * that it keeps is chosen: objects it refers to, or enumeration values.
	 */
	public static boolean shownOnForms(EStructuralFeature feature) {
		if (FeatureMaps.isFeatureMap(feature)) {
			return FeatureMaps.isChosen(feature.getEContainingClass(), feature);
		}
		return !(feature instanceof EReference reference && (reference.isContainment() || reference.isContainer()));
	}

	/** Which features a form page may name, for one that it may not. */
	public static String whyNotOnForms(EStructuralFeature feature) {
		return FeatureMaps.isFeatureMap(feature)
				? "a feature map can only if its lists refer to objects without containing them, or hold enumeration values"
				: "only attributes and non-containment references can";
	}

	private static String category(EObject object, EStructuralFeature feature, IItemPropertySource source) {
		if (source != null) {
			IItemPropertyDescriptor descriptor = source.getPropertyDescriptor(object, feature);
			String category = descriptor == null ? null : descriptor.getCategory(object);
			if (category != null && !category.isBlank()) {
				return category.strip();
			}
		}
		return ModelAnnotations.getCategory(feature);
	}

	/**
	 * Returns the pages for a new object of a class, or an empty list if it is
	 * created as usual.
	 *
	 * @throws IllegalArgumentException if a {@code wizard} annotation is
	 *                                  malformed
	 */
	public List<Page> getPages(EClass eClass) {
		if (revision != VernacularFiles.revision()) {
			revision = VernacularFiles.revision();
			resolved.clear();
		}
		List<Page> pages = resolved.get(eClass);
		if (pages == null) {
			pages = find(eClass);
			resolved.put(eClass, pages);
		}
		return pages;
	}

	private List<Page> find(EClass eClass) {
		List<EClass> classes = new ArrayList<>(eClass.getEAllSuperTypes());
		classes.add(eClass);
		for (int i = classes.size() - 1; i >= 0; i--) {
			List<Page> pages = own(classes.get(i), eClass);
			if (pages != null) {
				return pages;
			}
		}
		return List.of();
	}

	/** The pages a class sets itself, for a new object of a class: in code, in a file, or by annotation. */
	private List<Page> own(EClass owner, EClass eClass) {
		List<Page> layout = layouts.get(owner);
		if (layout != null) {
			return layout;
		}
		String spec = specs.get(owner);
		if (spec == null && useAnnotations) {
			FileSettings settings = FileSettings.of(owner);
			if (settings != null && !settings.getWizard(owner).isEmpty()) {
				return fromFile(settings, settings.getWizard(owner), eClass);
			}
			spec = annotation(owner, WIZARD);
		}
		return spec == null ? null : parse(spec, eClass);
	}

	/** The form pages a class sets itself, for an existing object of a class: in code, in a file, or by annotation. */
	private List<Page> ownForm(EClass owner, EClass eClass) {
		List<Page> layout = formLayouts.get(owner);
		if (layout != null) {
			return layout;
		}
		String spec = formSpecs.get(owner);
		if (spec == null && useAnnotations) {
			FileSettings settings = FileSettings.of(owner);
			if (settings != null && !settings.getForm(owner).isEmpty()) {
				return fromFile(settings, settings.getForm(owner), eClass);
			}
			spec = annotation(owner, FORM);
		}
		return spec == null ? null : parse(spec, eClass, "Form");
	}

	private static List<Page> fromFile(FileSettings settings, List<WizardPage> filePages, EClass eClass) {
		List<Page> pages = new ArrayList<>();
		for (int i = 0; i < filePages.size(); i++) {
			WizardPage filePage = filePages.get(i);
			String title = filePage.getTitle();
			if (title == null || title.isBlank()) {
				title = DisplayNames.name(eClass);
				if (filePages.size() > 1) {
					title = NLS.bind(Messages.Initialization_pageOf, new Object[] { title, i + 1, filePages.size() });
				}
			}
			List<Section> sections = new ArrayList<>();
			if (!filePage.getFeatures().isEmpty()) {
				sections.add(Section.of(filePage.getFeatures().stream().map(eClass::getEStructuralFeature).toList()));
			}
			for (com.humanfactor.emf.vernacular.model.Section fileSection : filePage.getSections()) {
				List<FieldLayout> fields = new ArrayList<>();
				for (com.humanfactor.emf.vernacular.model.Field fileField : fileSection.getFields()) {
					String name = fileField.getFeature().strip();
					EStructuralFeature feature = eClass.getEStructuralFeature(name);
					FieldLayout field = feature != null ? FieldLayout.of(feature)
							: FieldLayout.of(ModelPath.parse(eClass, name));
					fields.add(new FieldLayout(field.feature(), field.path(), blankToNull(fileField.getWidget()),
							blankToNull(fileField.getLabel()), blankToNull(fileField.getHelp()),
							condition(eClass, fileField.getCondition()),
							condition(eClass, fileField.getEnabledWhen()), settings.getOriginal(fileField)));
				}
				sections.add(new Section(blankToNull(fileSection.getTitle()), fileSection.getColumns(), fields,
						condition(eClass, fileSection.getCondition()), settings.getOriginal(fileSection)));
			}
			pages.add(new Page(title, sections, condition(eClass, filePage.getCondition()),
					settings.getOriginal(filePage)));
		}
		return List.copyOf(pages);
	}

	private static Condition condition(EClass eClass, String text) {
		return text == null || text.isBlank() ? null : Preferences.condition(eClass, text);
	}

	private static String blankToNull(String text) {
		return text == null || text.isBlank() ? null : text.strip();
	}

	private static String annotation(EClass eClass, String key) {
		EAnnotation annotation = eClass.getEAnnotation(Presentation.SOURCE);
		String value = annotation == null ? null : annotation.getDetails().get(key);
		return value == null || value.isBlank() ? null : value;
	}

	/**
	 * Parses pages for a class.
	 *
	 * @throws IllegalArgumentException naming the class and the problem
	 */
	public static List<Page> parse(String spec, EClass eClass) {
		return parse(spec, eClass, "Wizard");
	}

	private static List<Page> parse(String spec, EClass eClass, String kind) {
		List<Page> pages = new ArrayList<>();
		String[] parts = spec.split("\\|");
		for (int i = 0; i < parts.length; i++) {
			String part = parts[i].strip();
			String title = DisplayNames.name(eClass);
			int colon = part.indexOf(':');
			if (colon >= 0) {
				title = part.substring(0, colon).strip();
				part = part.substring(colon + 1);
			} else if (parts.length > 1) {
				title = NLS.bind(Messages.Initialization_pageOf, new Object[] { title, i + 1, parts.length });
			}
			List<EStructuralFeature> features = new ArrayList<>();
			for (String name : part.split(",")) {
				if (name.isBlank()) {
					continue;
				}
				features.add(feature(spec, eClass, name.strip(), kind));
			}
			if (features.isEmpty()) {
				throw problem(kind, spec, eClass, "page " + (i + 1) + " has no features");
			}
			pages.add(new Page(title, features));
		}
		return List.copyOf(pages);
	}

	private static EStructuralFeature feature(String spec, EClass eClass, String name, String kind) {
		EStructuralFeature feature = eClass.getEStructuralFeature(name);
		if (feature == null) {
			throw problem(kind, spec, eClass, "no feature named '" + name + "'");
		}
		if ("Form".equals(kind) ? !shownOnForms(feature) : !fillsInPage(feature)) {
			throw problem(kind, spec, eClass, "Form".equals(kind) ? "'" + name + "' cannot be shown on a form: " + whyNotOnForms(feature)
					: "'" + name + "' cannot be filled in: only changeable, single-valued attributes and references can");
		}
		return feature;
	}

	private static IllegalArgumentException problem(String kind, String spec, EClass eClass, String what) {
		return new IllegalArgumentException(kind + " \"" + spec + "\" for " + eClass.getName() + ": " + what);
	}
}

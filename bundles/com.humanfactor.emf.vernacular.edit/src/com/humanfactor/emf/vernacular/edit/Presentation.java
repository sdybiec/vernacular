/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import java.util.function.Function;

import org.eclipse.emf.ecore.EAnnotation;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EModelElement;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import com.humanfactor.emf.vernacular.edit.decorate.ComputedImage;
import com.humanfactor.emf.vernacular.edit.decorate.Corner;
import com.humanfactor.emf.vernacular.edit.decorate.Decorator;
import com.humanfactor.emf.vernacular.edit.file.FileSettings;
import com.humanfactor.emf.vernacular.edit.file.VernacularFiles;
import com.humanfactor.emf.vernacular.edit.label.ComputedText;
import com.humanfactor.emf.vernacular.edit.label.LabelTemplate;
import com.humanfactor.emf.vernacular.edit.preference.Preferences;
import com.humanfactor.emf.vernacular.edit.tree.TreeFilter;
import com.humanfactor.emf.vernacular.edit.tree.TreeOrder;
import com.humanfactor.emf.vernacular.expression.Condition;
import com.humanfactor.emf.vernacular.expression.path.ModelPackages;

/**
 * How a model is shown to its users: label templates, and group and partition
 * nodes that are shown in a tree but are not part of the model. Declare it in
 * a Vernacular model file (see {@link com.humanfactor.emf.vernacular.edit.file.VernacularFiles}),
 * on the Ecore model with annotations whose source is {@link #SOURCE}, or in
 * code. Code wins over files, and files win over annotations.
 * <p>
 * Annotation keys:
 * <ul>
 * <li>on an EClass, {@code label}: a {@link LabelTemplate}, such as
 * {@code "{title}[ ({pages} pages)]"}. Subclasses inherit it.</li>
 * <li>on an EClass, {@code tooltip}: a {@link LabelTemplate} for the text
 * shown when the pointer rests on an object. Subclasses inherit it.</li>
 * <li>on an EClass, {@code groupReferences}: {@code true} or {@code false},
 * whether its many-valued containment references are grouped when they do not
 * say so themselves. Without it, they are grouped when the class has more than
 * one containment reference and at least one of them is many-valued (see
 * {@link #isGroupingReferences}).</li>
 * <li>on an EClass, {@code hideEmptyGroups}: {@code true} to leave a group node
 * out while its reference has nothing to show. Subclasses inherit it.</li>
 * <li>on a many-valued containment EReference, {@code group}: {@code true} to
 * show its values under a group node named after the reference, the group
 * node's name, or {@code false} for no group node. A name with a brace in it is
 * a {@link LabelTemplate} on the object that has the reference, such as
 * <code>Books (&#123;books#&#125;)</code>.</li>
 * <li>on a many-valued containment EReference, {@code decorators}: images drawn
 * in the corners of its group node, as for a class, with conditions on the
 * object that has the reference.</li>
 * <li>on a many-valued containment EReference, {@code partition}:
 * {@code none} (the default), {@code size:N} or just {@code N} (runs of at most
 * N values, once there are more than N), or {@code classifier:ID} (a
 * {@link PartitionClassifier} registered with {@link #classifier}; the
 * classifier {@value #FIRST_LETTER} is built in).</li>
 * </ul>
 * Group and partition nodes are tree nodes only: they are not added to the
 * model.
 * <p>
 * A presentation is read on the thread that builds labels; it is not thread
 * safe.
 */
public class Presentation {

	/** The annotation source for presentation settings. */
	public static final String SOURCE = "http://www.humanfactor.com/vernacular/presentation";

	/** Annotation key for an EClass's label template. */
	public static final String LABEL = "label";

	/** Annotation key for grouping a containment reference's values. */
	public static final String GROUP = "group";

	/** Annotation key for partitioning a containment reference's values. */
	public static final String PARTITION = "partition";

	/** Annotation key for whether a class groups its references by default. */
	public static final String GROUP_REFERENCES = "groupReferences";

	/** Annotation key for whether a class leaves out groups with nothing to show. */
	public static final String HIDE_EMPTY_GROUPS = "hideEmptyGroups";

	/** The id of the built-in {@link PartitionClassifier#byFirstLetter} classifier. */
	public static final String FIRST_LETTER = "firstLetter";

	/**
	 * How a containment reference's values are arranged in a tree.
	 *
	 * @param groupLabel   the group node's name, or the source of its {@linkplain
	 *                     Presentation#getGroupTemplate template}; {@code null}
	 *                     for no group node
	 * @param partitioning how to split the values into partition nodes
	 */
	public record Grouping(String groupLabel, Partitioning partitioning) {

		public Grouping {
			partitioning = partitioning == null ? Partitioning.NONE : partitioning;
		}

		/** Whether the values sit under a group node. */
		public boolean isGrouped() {
			return groupLabel != null;
		}

		/** Whether the values are split into partitions. */
		public boolean isPartitioned() {
			return partitioning != Partitioning.NONE;
		}

		/** Whether the values are shown other than as usual. */
		boolean isArranged() {
			return isGrouped() || isPartitioned();
		}
	}

	/** How a list is split into partition nodes. */
	public sealed interface Partitioning permits NoPartitions, FixedSize, Classified {

		/** No partitions: EMF's usual arrangement. */
		Partitioning NONE = new NoPartitions();
	}

	/** No partitions. Use {@link Partitioning#NONE}. */
	public record NoPartitions() implements Partitioning {
	}

	/**
	 * Runs of at most {@code size} values, such as "1–50" and "51–100", once
	 * there are more than {@code size} values.
	 */
	public record FixedSize(int size) implements Partitioning {
		public FixedSize {
			if (size < 1) {
				throw new IllegalArgumentException("Partition size must be at least 1: " + size);
			}
		}
	}

	/** Partitions that a {@link PartitionClassifier} decides. */
	public record Classified(PartitionClassifier classifier) implements Partitioning {
		public Classified {
			Objects.requireNonNull(classifier, "classifier");
		}
	}

	/** Annotation key for an EClass's tooltip template. */
	public static final String TOOLTIP = "tooltip";

	/** Annotation key for an EClass's icon: a path relative to the model's file, or a URI. */
	public static final String IMAGE = "image";

	/**
	 * Annotation key for an EClass's decorators: entries separated by {@code ;},
	 * each {@code IMAGE when CONDITION [at CORNER] [priority N]}.
	 *
	 * @see Decorator#parseList
	 */
	public static final String DECORATORS = "decorators";

	/**
	 * Annotation key for the order of a reference's values in the navigator:
	 * {@code label} or a path, optionally followed by {@code descending}.
	 *
	 * @see TreeOrder#parse
	 */
	public static final String ORDER = "order";

	/** Annotation key on an EClass: {@code true} keeps its objects out of the navigator. */
	public static final String HIDDEN = "hidden";

	/**
	 * Annotation key for an EClass's navigator filters: entries separated by
	 * {@code ;}, each {@code NAME when CONDITION [on]}.
	 *
	 * @see TreeFilter#parseList
	 */
	public static final String FILTERS = "filters";

	/**
	 * Annotation key on a feature: a condition of the object, as for
	 * decorators, under which the feature can't be changed, such as
	 * {@code checkedOut}.
	 *
	 * @see Condition#parse
	 */
	public static final String READ_ONLY_WHEN = "readOnlyWhen";

	/**
	 * Annotation key on a feature: {@code "true"} if its values are about
	 * someone, and stay out of what leaves the application for another
	 * purpose, such as a problem report.
	 */
	public static final String PRIVATE = "private";

	private final boolean useAnnotations;
	/** Labels set in code: a template's source, or a {@link ComputedText}. */
	private final Map<EClass, Object> labels = new HashMap<>();
	private final Map<EClass, Object> tooltips = new HashMap<>();
	private final Map<EClass, java.util.Optional<ComputedText>> compiled = new HashMap<>();
	private final Map<EClass, java.util.Optional<ComputedText>> compiledTooltips = new HashMap<>();
	private final Map<EClass, ComputedImage> images = new HashMap<>();
	private final Map<EClass, List<Decorator>> decorators = new HashMap<>();
	private final Map<EClass, java.util.Optional<ComputedImage>> compiledImages = new HashMap<>();
	private final Map<EClass, List<Decorator>> compiledDecorators = new HashMap<>();
	private final Map<EReference, TreeOrder> orders = new HashMap<>();
	private final Map<EReference, java.util.Optional<TreeOrder>> compiledOrders = new HashMap<>();
	private final Map<EClass, Boolean> hidden = new HashMap<>();
	private final Map<EStructuralFeature, Condition> readOnly = new HashMap<>();
	private final Map<EStructuralFeature, Boolean> privates = new HashMap<>();
	private final Map<EStructuralFeature, java.util.Optional<Condition>> compiledReadOnly = new HashMap<>();
	private final Map<EClass, List<TreeFilter>> filters = new HashMap<>();
	private final Map<EClass, List<TreeFilter>> compiledFilters = new HashMap<>();
	private final Map<EReference, String> groupLabels = new HashMap<>();
	private final Map<EReference, Partitioning> partitionings = new HashMap<>();
	private final Map<EReference, Object> groupImages = new HashMap<>();
	private final Map<EReference, List<Decorator>> groupDecorators = new HashMap<>();
	private final Map<EReference, List<Decorator>> compiledGroupDecorators = new HashMap<>();
	/** The templates of the group labels that are one. */
	private final Map<EClass, Map<EReference, LabelTemplate>> groupTemplates = new HashMap<>();
	private final Map<EReference, Object> partitionImages = new HashMap<>();
	private final Map<EClass, Boolean> groupingReferences = new HashMap<>();
	private final Map<EClass, Boolean> hidingEmptyGroups = new HashMap<>();
	private final Map<String, PartitionClassifier> classifiers = new HashMap<>();
	private final Map<EClass, Map<EReference, Grouping>> resolvedGroupings = new HashMap<>();
	private int revision = VernacularFiles.revision();
	private static final String UNGROUPED = new String("ungrouped");
	private static final String DEFAULT_LABEL = new String("default");

	/**
	 * A presentation read from the Vernacular model files registered on the
	 * model's package, and from its annotations.
	 */
	public static Presentation fromAnnotations() {
		return new Presentation(true);
	}

	/** A presentation set up only in code. */
	public static Presentation empty() {
		return new Presentation(false);
	}

	protected Presentation(boolean useAnnotations) {
		this.useAnnotations = useAnnotations;
		classifiers.put(FIRST_LETTER, PartitionClassifier.byFirstLetter(0));
	}

	/**
	 * Sets the name shown for a class, feature or enumeration value, as
	 * {@link DisplayNames#setName} does: for every view of its package.
	 */
	public Presentation name(org.eclipse.emf.ecore.ENamedElement element, String name) {
		DisplayNames.setName(element, name);
		return changed();
	}

	/** Sets the plural name shown for a class, as {@link DisplayNames#setPlural} does. */
	public Presentation plural(EClass eClass, String plural) {
		DisplayNames.setPlural(eClass, plural);
		return changed();
	}

	/**
	 * Sets the description of a class, feature or enumeration value, as
	 * {@link DisplayNames#setDescription} does.
	 */
	public Presentation description(org.eclipse.emf.ecore.ENamedElement element, String description) {
		DisplayNames.setDescription(element, description);
		return changed();
	}

	/** Sets the label template for a class and its subclasses. */
	public Presentation label(EClass eClass, String template) {
		LabelTemplate.compile(template, eClass); // fail early
		labels.put(Objects.requireNonNull(eClass), template);
		compiled.clear();
		return this;
	}

	/**
	 * Computes the label of a class and its subclasses in code, for labels a
	 * template cannot express.
	 *
	 * @param function returns the label: a {@link String}, or an EMF
	 *                 {@link org.eclipse.emf.edit.provider.StyledString} for a
	 *                 styled label
	 * @param paths    the {@link com.humanfactor.emf.vernacular.expression.path.ModelPath paths} the
	 *                 function reads, such as {@code "title"} or
	 *                 {@code "loans.due"}; when a value on one changes, the
	 *                 label is refreshed
	 * @throws IllegalArgumentException if a path does not fit the class
	 */
	public Presentation label(EClass eClass, java.util.function.Function<? super EObject, ?> function,
			String... paths) {
		labels.put(Objects.requireNonNull(eClass), ComputedText.of(eClass, function, paths));
		compiled.clear();
		return this;
	}

	/**
	 * Sets the tooltip template for a class and its subclasses: the text shown
	 * when the pointer rests on one of its objects.
	 */
	public Presentation tooltip(EClass eClass, String template) {
		LabelTemplate.compile(template, eClass); // fail early
		tooltips.put(Objects.requireNonNull(eClass), template);
		compiledTooltips.clear();
		return this;
	}

	/**
	 * Computes the tooltip of a class and its subclasses in code.
	 *
	 * @param function returns the text, or {@code null} for no tooltip
	 * @param paths    the paths the function reads; tooltips are computed when
	 *                 shown, so these are only checked
	 */
	public Presentation tooltip(EClass eClass, java.util.function.Function<? super EObject, ?> function,
			String... paths) {
		tooltips.put(Objects.requireNonNull(eClass), ComputedText.of(eClass, function, paths));
		compiledTooltips.clear();
		return this;
	}

	/**
	 * Shows a many-valued containment reference's values under a group node.
	 *
	 * @param label the group node's name; or, with a brace in it, a
	 *              {@link LabelTemplate} on the object that has the reference,
	 *              such as <code>Books (&#123;books#&#125;)</code>; or {@code null} for
	 *              {@link DisplayNames#groupLabel the reference's default}
	 * @throws IllegalArgumentException if a template has a mistake
	 */
	public Presentation group(EReference reference, String label) {
		checkGroupable(reference);
		groupTemplate(label, reference.getEContainingClass());
		groupLabels.put(reference, label != null ? label : DEFAULT_LABEL);
		return changed();
	}

	/** Shows a many-valued containment reference's values without a group node. */
	public Presentation ungroup(EReference reference) {
		checkGroupable(reference);
		groupLabels.put(reference, UNGROUPED);
		return changed();
	}

	/**
	 * Sets whether a class groups those of its many-valued containment
	 * references that are not set up one by one. Subclasses inherit it.
	 */
	public Presentation groupReferences(EClass eClass, boolean group) {
		groupingReferences.put(Objects.requireNonNull(eClass), group);
		return changed();
	}

	/**
	 * Sets whether a class's group nodes are left out of the tree while they have
	 * nothing to show. Subclasses inherit it.
	 */
	public Presentation hideEmptyGroups(EClass eClass, boolean hide) {
		hidingEmptyGroups.put(Objects.requireNonNull(eClass), hide);
		return changed();
	}

	/** Splits a many-valued containment reference's values into partition nodes. */
	public Presentation partition(EReference reference, Partitioning partitioning) {
		checkGroupable(reference);
		partitionings.put(reference, partitioning == null ? Partitioning.NONE : partitioning);
		return changed();
	}

	/** Splits a many-valued containment reference's values into runs of at most {@code size}. */
	public Presentation partition(EReference reference, int size) {
		return partition(reference, new FixedSize(size));
	}

	/** Splits a many-valued containment reference's values as a classifier decides. */
	public Presentation partition(EReference reference, PartitionClassifier classifier) {
		return partition(reference, new Classified(classifier));
	}

	/**
	 * Sets the icon of a many-valued containment reference's group node.
	 *
	 * @param image anything EMF's image registry accepts, such as a URL or an
	 *              EMF URI
	 */
	public Presentation groupImage(EReference reference, Object image) {
		checkGroupable(reference);
		groupImages.put(reference, Objects.requireNonNull(image, "image"));
		return this;
	}

	/** Sets the icon of the partitions a many-valued containment reference's values are split into. */
	public Presentation partitionImage(EReference reference, Object image) {
		checkGroupable(reference);
		partitionImages.put(reference, Objects.requireNonNull(image, "image"));
		return this;
	}

	/**
	 * Draws an image in a corner of a many-valued containment reference's group
	 * node while a condition on the object that has the reference holds, such as
	 * {@code "any books: overdue"}.
	 */
	public Presentation decorateGroup(EReference reference, String condition, Object image, Corner corner, int priority) {
		return decorateGroup(reference, Decorator.when(Preferences.condition(reference.getEContainingClass(), condition), image,
				corner, priority));
	}

	/** Adds a decorator to a many-valued containment reference's group node. */
	public Presentation decorateGroup(EReference reference, Decorator decorator) {
		checkGroupable(reference);
		groupDecorators.computeIfAbsent(reference, each -> new java.util.ArrayList<>())
				.add(Objects.requireNonNull(decorator));
		compiledGroupDecorators.clear();
		return this;
	}

	/** Returns the decorators of a reference's group node, from code, files and annotations. */
	public List<Decorator> getGroupDecorators(EReference reference) {
		followFiles();
		return compiledGroupDecorators.computeIfAbsent(reference, each -> {
			List<Decorator> all = new java.util.ArrayList<>(groupDecorators.getOrDefault(each, List.of()));
			List<Decorator> file = fileSettings(each, s -> s.getGroupDecorators(each));
			if (file != null) {
				all.addAll(file);
			}
			String annotation = annotation(each, DECORATORS);
			if (annotation != null) {
				all.addAll(Decorator.parseList(each.getEContainingClass(), annotation, path -> resolve(each, path)));
			}
			return List.copyOf(all);
		});
	}

	/** Whether a group's label is a template: whether it has a brace in it. */
	public static boolean isTemplate(String groupLabel) {
		return groupLabel != null && groupLabel.indexOf('{') >= 0;
	}

	/**
	 * Compiles a group's label if it {@linkplain #isTemplate is a template}, else
	 * returns {@code null}.
	 *
	 * @param owner the class that declares the group's reference
	 * @throws IllegalArgumentException if the template has a mistake
	 */
	public static LabelTemplate groupTemplate(String groupLabel, EClass owner) {
		return isTemplate(groupLabel) ? LabelTemplate.compile(groupLabel, owner) : null;
	}

	/**
	 * Returns the template of the label of a reference's group node under an
	 * object of a class, or {@code null} if its label is a plain name or it has no
	 * group node.
	 */
	public LabelTemplate getGroupTemplate(EClass eClass, EReference reference) {
		Grouping grouping = getGrouping(eClass, reference);
		if (grouping == null || !isTemplate(grouping.groupLabel())) {
			return null;
		}
		return groupTemplates.computeIfAbsent(eClass, each -> new HashMap<>()).computeIfAbsent(reference,
				each -> groupTemplate(grouping.groupLabel(), each.getEContainingClass()));
	}

	/**
	 * Returns what to call a reference's group node where there is no room for
	 * what its label says of one object: its label, or for a template the
	 * reference's {@linkplain DisplayNames#groupLabel default}; {@code null} if it
	 * has no group node.
	 */
	public String getGroupName(EClass eClass, EReference reference) {
		Grouping grouping = getGrouping(eClass, reference);
		return grouping == null ? null
				: isTemplate(grouping.groupLabel()) ? DisplayNames.groupLabel(reference) : grouping.groupLabel();
	}

	/** The icon of a reference's group node, from code or a file, or {@code null} for the usual one. */
	public Object getGroupImage(EReference reference) {
		Object image = groupImages.get(reference);
		return image != null ? image : fileSettings(reference, s -> s.getGroupImage(reference));
	}

	/** The icon of a reference's partitions, from code or a file, or {@code null} for the usual one. */
	public Object getPartitionImage(EReference reference) {
		Object image = partitionImages.get(reference);
		return image != null ? image : fileSettings(reference, s -> s.getPartitionImage(reference));
	}

	/**
	 * Registers a classifier for {@code partition} annotations of the form
	 * {@code classifier:ID}.
	 */
	public Presentation classifier(String id, PartitionClassifier classifier) {
		classifiers.put(Objects.requireNonNull(id), Objects.requireNonNull(classifier));
		return changed();
	}

	private static void checkGroupable(EReference reference) {
		if (!isGroupable(reference)) {
			throw new IllegalArgumentException(
					"Only many-valued containment references can be grouped or partitioned: "
							+ reference.getName());
		}
	}

	private static boolean isGroupable(EReference reference) {
		return reference.isContainment() && reference.isMany();
	}

	private Presentation changed() {
		resolvedGroupings.clear();
		groupTemplates.clear();
		return this;
	}

	/**
	 * Makes a feature read-only while a condition holds of the object, such as
	 * {@code "checkedOut"} or {@code "status = lost"}: the property sheet,
	 * table cells and the multi-valued feature dialog don't let it be changed.
	 * {@code null} removes the condition set in code.
	 *
	 * @see Condition#parse
	 */
	public Presentation readOnlyWhen(EStructuralFeature feature, String condition) {
		Objects.requireNonNull(feature, "feature");
		if (condition == null) {
			readOnly.remove(feature);
		} else {
			readOnly.put(feature, Preferences.condition(feature.getEContainingClass(), condition));
		}
		compiledReadOnly.clear();
		return this;
	}

	/**
	 * The condition under which a feature can't be changed, or {@code null} if
	 * none: code wins over files and files over annotations.
	 */
	public Condition getReadOnlyWhen(EStructuralFeature feature) {
		followFiles();
		return compiledReadOnly.computeIfAbsent(feature, f -> {
			Condition condition = readOnly.get(f);
			if (condition == null) {
				String text = fileSettings(f, s -> s.getReadOnlyWhen(f));
				if (text == null) {
					text = annotation(f, READ_ONLY_WHEN);
				}
				condition = text == null ? null : Preferences.condition(f.getEContainingClass(), text);
			}
			return java.util.Optional.ofNullable(condition);
		}).orElse(null);
	}

	/** Whether an object's feature is read-only: its {@linkplain #getReadOnlyWhen condition} holds. */
	public boolean isReadOnly(EObject object, EStructuralFeature feature) {
		Condition condition = getReadOnlyWhen(feature);
		return condition != null && condition.test(object);
	}

	/**
	 * Marks a feature private, or not: its values are about someone, and stay
	 * out of what leaves the application for another purpose, such as a problem
	 * report. The application itself shows and edits them as any other.
	 */
	public Presentation markPrivate(EStructuralFeature feature, boolean isPrivate) {
		privates.put(Objects.requireNonNull(feature, "feature"), isPrivate);
		return this;
	}

	/**
	 * Whether a feature's values are private: code wins over files and files
	 * over annotations. Of a containment reference, everything in the objects it
	 * holds is private too, whatever this says of their own features.
	 */
	public boolean isPrivate(EStructuralFeature feature) {
		Boolean own = privates.get(feature);
		if (own == null) {
			own = fileSettings(feature, s -> s.getPrivate(feature));
		}
		if (own == null) {
			String annotation = annotation(feature, PRIVATE);
			own = annotation != null && Boolean.parseBoolean(annotation.strip());
		}
		return own;
	}

	/**
	 * Orders a reference's values in the navigator: {@code "label"}, or a path
	 * such as {@code "title"} or {@code "author.name descending"}. The model
	 * keeps its own order, and the user cannot reorder the values by dragging.
	 *
	 * @see TreeOrder#parse
	 */
	public Presentation order(EReference reference, String order) {
		return order(reference, TreeOrder.parse(reference.getEReferenceType(), order));
	}

	/**
	 * Orders a reference's values in the navigator in code.
	 *
	 * @param paths the paths, from a value, the comparator reads
	 */
	public Presentation order(EReference reference, java.util.Comparator<? super EObject> comparator,
			String... paths) {
		return order(reference, TreeOrder.of(reference.getEReferenceType(), comparator, paths));
	}

	private Presentation order(EReference reference, TreeOrder order) {
		orders.put(Objects.requireNonNull(reference), order);
		compiledOrders.clear();
		return this;
	}

	/**
	 * Returns how the navigator orders a reference's values, or {@code null}
	 * for the model's order. Code wins over files and files over annotations.
	 */
	public TreeOrder getOrder(EReference reference) {
		followFiles();
		return compiledOrders.computeIfAbsent(reference, r -> {
			TreeOrder order = orders.get(r);
			if (order == null) {
				String text = fileSettings(r, s -> s.getOrder(r));
				if (text == null) {
					text = annotation(r, ORDER);
				}
				order = text == null ? null : TreeOrder.parse(r.getEReferenceType(), text);
			}
			return java.util.Optional.ofNullable(order);
		}).orElse(null);
	}

	/**
	 * Keeps the objects of a class and its subclasses out of the navigator, or
	 * shows them again. Counts, deletion and the model still see them.
	 */
	public Presentation hide(EClass eClass, boolean hide) {
		hidden.put(Objects.requireNonNull(eClass), hide);
		return this;
	}

	/** Whether the navigator leaves out objects of a class: the class or a supertype is hidden. */
	public boolean isHidden(EClass eClass) {
		if (ownHidden(eClass)) {
			return true;
		}
		for (EClass superType : eClass.getEAllSuperTypes()) {
			if (ownHidden(superType)) {
				return true;
			}
		}
		return false;
	}

	private boolean ownHidden(EClass eClass) {
		Boolean own = hidden.get(eClass);
		if (own == null) {
			own = fileSettings(eClass, s -> s.getHidden(eClass));
		}
		if (own == null) {
			String annotation = annotation(eClass, HIDDEN);
			own = annotation != null && Boolean.parseBoolean(annotation.strip());
		}
		return own;
	}

	/**
	 * Adds a navigator filter the user can switch, for a class and its
	 * subclasses, with a condition written without code.
	 *
	 * @param on whether it is on when the application starts
	 * @see TreeFilter
	 */
	public Presentation filter(EClass eClass, String name, String condition, boolean on) {
		return filter(TreeFilter.when(name, eClass, condition, on));
	}

	/**
	 * Adds a navigator filter the user can switch, whose condition is code.
	 *
	 * @param paths the paths the condition reads
	 */
	public Presentation filter(EClass eClass, String name, java.util.function.Predicate<? super EObject> condition,
			boolean on, String... paths) {
		return filter(TreeFilter.when(name, eClass, condition, on, paths));
	}

	/** Adds a navigator filter. */
	public Presentation filter(TreeFilter filter) {
		filters.computeIfAbsent(filter.eClass(), c -> new java.util.ArrayList<>()).add(filter);
		compiledFilters.clear();
		return this;
	}

	/**
	 * Returns the filters that apply to objects of a class: its own and its
	 * supertypes', from code, files and annotations.
	 */
	public List<TreeFilter> getFilters(EClass eClass) {
		followFiles();
		return compiledFilters.computeIfAbsent(eClass, c -> {
			List<TreeFilter> all = new java.util.ArrayList<>(ownFilters(c));
			for (EClass superType : c.getEAllSuperTypes()) {
				all.addAll(ownFilters(superType));
			}
			return List.copyOf(all);
		});
	}

	/**
	 * Returns the filters declared on the classes of a package and the other
	 * packages of its model, and in code on any class, one per name, in the
	 * order they were declared: what the
	 * navigator offers the user to switch.
	 */
	public List<TreeFilter> getFilters(org.eclipse.emf.ecore.EPackage ePackage) {
		Map<String, TreeFilter> byName = new java.util.LinkedHashMap<>();
		for (List<TreeFilter> coded : filters.values()) {
			for (TreeFilter filter : coded) {
				byName.putIfAbsent(filter.name(), filter);
			}
		}
		for (EClass eClass : ModelPackages.classes(ePackage)) {
			for (TreeFilter filter : ownFilters(eClass)) {
				byName.putIfAbsent(filter.name(), filter);
			}
		}
		return List.copyOf(byName.values());
	}

	private List<TreeFilter> ownFilters(EClass eClass) {
		List<TreeFilter> own = new java.util.ArrayList<>(filters.getOrDefault(eClass, List.of()));
		List<TreeFilter> file = fileSettings(eClass, s -> s.getFilters(eClass));
		if (file != null) {
			own.addAll(file);
		}
		String annotation = annotation(eClass, FILTERS);
		if (annotation != null) {
			own.addAll(TreeFilter.parseList(eClass, annotation));
		}
		return own;
	}

	/**
	 * Returns how a reference's values are arranged in an object of a class,
	 * or {@code null} if they are shown as usual: not grouped and not
	 * partitioned. References that are not many-valued containments are always
	 * shown as usual.
	 *
	 * @throws IllegalArgumentException if a {@code partition} annotation is
	 *                                  malformed or names an unknown
	 *                                  classifier
	 */
	public Grouping getGrouping(EClass eClass, EReference reference) {
		followFiles();
		return resolvedGroupings.computeIfAbsent(eClass, this::resolveGroupings).get(reference);
	}

	/**
	 * Returns the grouped or partitioned containment references of a class, in
	 * feature order.
	 */
	public List<EReference> getGroupedReferences(EClass eClass) {
		followFiles();
		return List.copyOf(resolvedGroupings.computeIfAbsent(eClass, this::resolveGroupings).keySet());
	}

	/** Forgets what was compiled from files that have been loaded again or removed since. */
	private void followFiles() {
		int now = VernacularFiles.revision();
		if (now != revision) {
			revision = now;
			for (Map<?, ?> made : List.<Map<?, ?>>of(compiled, compiledTooltips, compiledImages, compiledDecorators, compiledOrders,
					compiledReadOnly, compiledFilters, resolvedGroupings, compiledGroupDecorators, groupTemplates)) {
				made.clear();
			}
		}
	}

	private Map<EReference, Grouping> resolveGroupings(EClass eClass) {
		Map<EReference, Grouping> result = new java.util.LinkedHashMap<>();
		boolean groupByDefault = isGroupingReferences(eClass);
		for (EReference reference : eClass.getEAllContainments()) {
			if (!isGroupable(reference)) {
				continue;
			}
			String label = groupLabels.get(reference);
			com.humanfactor.emf.vernacular.model.Grouping fileGrouping = label != null ? null : fileSettings(reference, s -> s.getGrouping(reference));
			if (fileGrouping != null) {
				label = !fileGrouping.isGrouped() ? UNGROUPED
						: fileGrouping.getLabel() != null && !fileGrouping.getLabel().isBlank() ? fileGrouping.getLabel()
								: DisplayNames.groupLabel(reference);
			}
			if (label == null) {
				String group = annotation(reference, GROUP);
				label = group == null ? null
						: "false".equalsIgnoreCase(group) ? UNGROUPED
								: "true".equalsIgnoreCase(group) ? DisplayNames.groupLabel(reference) : group;
			}
			if (label == DEFAULT_LABEL || label == null && groupByDefault) {
				label = DisplayNames.groupLabel(reference);
			}
			Partitioning partitioning = partitionings.get(reference);
			if (partitioning == null) {
				partitioning = toPartitioning(fileSettings(reference, s -> s.getPartitioning(reference)));
			}
			if (partitioning == null) {
				String partition = annotation(reference, PARTITION);
				partitioning = partition == null ? Partitioning.NONE : parsePartitioning(partition);
			}
			Grouping grouping = new Grouping(label == UNGROUPED ? null : label, partitioning);
			if (grouping.isArranged()) {
				result.put(reference, grouping);
			}
		}
		return result;
	}

	/**
	 * Whether a class groups those of its many-valued containment references
	 * that are not set up one by one: as set in code or by a
	 * {@code groupReferences} annotation on it or its nearest supertype that
	 * has one, else when it has more than one containment reference and at
	 * least one of them is many-valued. Then grouping keeps the different
	 * kinds of children apart, such as a library's writers and books.
	 */
	public boolean isGroupingReferences(EClass eClass) {
		Boolean own = nearest(eClass, this::ownGroupingReferences);
		if (own != null) {
			return own;
		}
		List<EReference> containments = eClass.getEAllContainments();
		return containments.size() > 1 && containments.stream().anyMatch(EReference::isMany);
	}

	/**
	 * Whether a class's group nodes are left out of the tree while they have
	 * nothing to show: as set in code, a Vernacular model file or an annotation on
	 * it or its nearest supertype that says, else not.
	 */
	public boolean isHidingEmptyGroups(EClass eClass) {
		return Boolean.TRUE.equals(nearest(eClass, this::ownHidingEmptyGroups));
	}

	/** What a class or its nearest supertype that says something says. */
	private static Boolean nearest(EClass eClass, Function<EClass, Boolean> setting) {
		Boolean own = setting.apply(eClass);
		List<EClass> superTypes = eClass.getEAllSuperTypes();
		for (int i = superTypes.size() - 1; own == null && i >= 0; i--) {
			own = setting.apply(superTypes.get(i));
		}
		return own;
	}

	private Boolean ownHidingEmptyGroups(EClass eClass) {
		Boolean hide = hidingEmptyGroups.get(eClass);
		if (hide == null) {
			hide = fileSettings(eClass, s -> s.getHideEmptyGroups(eClass));
		}
		String value = hide == null ? annotation(eClass, HIDE_EMPTY_GROUPS) : null;
		return value == null ? hide : Boolean.valueOf(value.strip());
	}

	private Boolean ownGroupingReferences(EClass eClass) {
		Boolean group = groupingReferences.get(eClass);
		if (group != null) {
			return group;
		}
		group = fileSettings(eClass, s -> s.getGroupReferences(eClass));
		if (group != null) {
			return group;
		}
		String value = annotation(eClass, GROUP_REFERENCES);
		return value == null ? null : Boolean.valueOf(value.strip());
	}

	private Partitioning toPartitioning(com.humanfactor.emf.vernacular.model.Partitioning partitioning) {
		if (partitioning instanceof com.humanfactor.emf.vernacular.model.FixedSizePartitions fixed) {
			return new FixedSize(fixed.getSize());
		}
		if (partitioning instanceof com.humanfactor.emf.vernacular.model.ClassifiedPartitions classified) {
			return parsePartitioning("classifier:" + classified.getClassifier());
		}
		return partitioning == null ? null : Partitioning.NONE;
	}

	/**
	 * Parses a {@code partition} annotation: {@code none}, {@code size:N},
	 * {@code N} or {@code classifier:ID}.
	 *
	 * @throws IllegalArgumentException if the text is none of these, or names
	 *                                  an unknown classifier
	 */
	public Partitioning parsePartitioning(String text) {
		String value = text.strip();
		if (value.equals("none")) {
			return Partitioning.NONE;
		}
		if (value.startsWith("classifier:")) {
			String id = value.substring(11).strip();
			PartitionClassifier classifier = classifiers.get(id);
			if (classifier == null) {
				throw new IllegalArgumentException("No partition classifier '" + id + "' is registered");
			}
			return new Classified(classifier);
		}
		try {
			if (value.matches("\\d+")) {
				return new FixedSize(Integer.parseInt(value));
			}
			if (value.startsWith("size:")) {
				return new FixedSize(Integer.parseInt(value.substring(5).strip()));
			}
		} catch (NumberFormatException e) {
			// fall through
		}
		throw new IllegalArgumentException(
				"Partitioning must be none, size:N or classifier:ID, not '" + text + "'");
	}

	/** Turns a feature name such as {@code booksOnLoan} into "Books on loan". */
	public static String humanize(String name) {
		StringBuilder text = new StringBuilder();
		for (int i = 0; i < name.length(); i++) {
			char c = name.charAt(i);
			if (i == 0) {
				text.append(Character.toUpperCase(c));
			} else if (Character.isUpperCase(c) && !Character.isUpperCase(name.charAt(i - 1))) {
				text.append(' ').append(Character.toLowerCase(c));
			} else if (c == '_') {
				text.append(' ');
			} else {
				text.append(c);
			}
		}
		return text.toString();
	}

	/**
	 * Sets the icon of a class and its subclasses: anything EMF's image
	 * registry accepts, such as a URL, an EMF URI or an SWT image.
	 */
	public Presentation image(EClass eClass, Object image) {
		images.put(Objects.requireNonNull(eClass), ComputedImage.fixed(image));
		compiledImages.clear();
		return this;
	}

	/**
	 * Computes the icon of a class and its subclasses in code.
	 *
	 * @param function returns the image, or {@code null} for the item provider's
	 * @param paths    the paths the function reads; icons are refreshed when
	 *                 anything on them changes
	 */
	public Presentation image(EClass eClass, java.util.function.Function<? super EObject, ?> function,
			String... paths) {
		images.put(Objects.requireNonNull(eClass), ComputedImage.of(eClass, function, paths));
		compiledImages.clear();
		return this;
	}

	/**
	 * Draws an image in a corner of the icons of a class and its subclasses
	 * while a declared condition holds, such as {@code "overdue"} or
	 * {@code "any loans: overdue"}. In each corner, the decorator with the
	 * highest priority whose condition holds is drawn.
	 *
	 * @see Condition#parse
	 */
	public Presentation decorate(EClass eClass, String condition, Object image, Corner corner, int priority) {
		return decorate(eClass, Decorator.when(Preferences.condition(eClass, condition), image, corner, priority));
	}

	/**
	 * Draws an image in a corner of the icons of a class and its subclasses
	 * while a condition computed in code holds.
	 *
	 * @param paths the paths the condition reads; icons are refreshed when
	 *              anything on them changes
	 */
	public Presentation decorate(EClass eClass, java.util.function.Predicate<? super EObject> condition, Object image,
			Corner corner, int priority, String... paths) {
		return decorate(eClass, Decorator.when(eClass, condition, image, corner, priority, paths));
	}

	/** Adds a decorator to a class and its subclasses. */
	public Presentation decorate(EClass eClass, Decorator decorator) {
		decorators.computeIfAbsent(Objects.requireNonNull(eClass), c -> new java.util.ArrayList<>())
				.add(Objects.requireNonNull(decorator));
		compiledDecorators.clear();
		return this;
	}

	/**
	 * Returns how a class's icons are found: by its own image, else the nearest
	 * inherited one, else {@code null} for the item provider's. For each class,
	 * code wins over files and files over annotations.
	 */
	public ComputedImage getImage(EClass eClass) {
		followFiles();
		return compiledImages.computeIfAbsent(eClass, c -> {
			ComputedImage found = ownImage(c);
			List<EClass> superTypes = c.getEAllSuperTypes();
			for (int i = superTypes.size() - 1; found == null && i >= 0; i--) {
				found = ownImage(superTypes.get(i));
			}
			return java.util.Optional.ofNullable(found);
		}).orElse(null);
	}

	/**
	 * Returns every decorator for a class: its own, then those of its
	 * supertypes, nearest first, each class's from code, files and annotations.
	 */
	public List<Decorator> getDecorators(EClass eClass) {
		followFiles();
		return compiledDecorators.computeIfAbsent(eClass, c -> {
			List<Decorator> all = new java.util.ArrayList<>(ownDecorators(c));
			List<EClass> superTypes = c.getEAllSuperTypes();
			for (int i = superTypes.size() - 1; i >= 0; i--) {
				all.addAll(ownDecorators(superTypes.get(i)));
			}
			return List.copyOf(all);
		});
	}

	private ComputedImage ownImage(EClass eClass) {
		ComputedImage image = images.get(eClass);
		if (image == null) {
			Object file = fileSettings(eClass, s -> s.getImage(eClass));
			if (file != null) {
				image = ComputedImage.fixed(file);
			}
		}
		if (image == null) {
			String annotation = annotation(eClass, IMAGE);
			if (annotation != null) {
				image = ComputedImage.fixed(resolve(eClass, annotation));
			}
		}
		return image;
	}

	private List<Decorator> ownDecorators(EClass eClass) {
		List<Decorator> own = new java.util.ArrayList<>(decorators.getOrDefault(eClass, List.of()));
		List<Decorator> file = fileSettings(eClass, s -> s.getDecorators(eClass));
		if (file != null) {
			own.addAll(file);
		}
		String annotation = annotation(eClass, DECORATORS);
		if (annotation != null) {
			own.addAll(Decorator.parseList(eClass, annotation, path -> resolve(eClass, path)));
		}
		return own;
	}

	/** Resolves an image path in an annotation against the model's file. */
	private static Object resolve(org.eclipse.emf.ecore.EModelElement element, String path) {
		org.eclipse.emf.common.util.URI uri = org.eclipse.emf.common.util.URI.createURI(path.strip());
		org.eclipse.emf.ecore.resource.Resource resource = element.eResource();
		if (uri.isRelative() && resource != null && resource.getURI() != null && !resource.getURI().isRelative()) {
			uri = uri.resolve(resource.getURI());
		}
		return uri;
	}

	/**
	 * Returns the label template for a class: its own, else the nearest
	 * inherited one, else {@code null}. A label computed in code is not a
	 * template: see {@link #getLabel}.
	 */
	public LabelTemplate getLabelTemplate(EClass eClass) {
		return getLabel(eClass) instanceof LabelTemplate template ? template : null;
	}

	/**
	 * Returns how a class's labels are computed: by its own label, else the
	 * nearest inherited one, else {@code null} for the item provider's text.
	 * For each class, code wins over files and files over annotations.
	 */
	public ComputedText getLabel(EClass eClass) {
		followFiles();
		return compiled.computeIfAbsent(eClass, c -> java.util.Optional.ofNullable(find(c, this::ownLabel)))
				.orElse(null);
	}

	/**
	 * Returns how a class's tooltips are computed, found as {@link #getLabel}
	 * finds labels, or {@code null} for none.
	 */
	public ComputedText getTooltip(EClass eClass) {
		followFiles();
		return compiledTooltips
				.computeIfAbsent(eClass, c -> java.util.Optional.ofNullable(find(c, this::ownTooltip))).orElse(null);
	}

	private static ComputedText find(EClass eClass, java.util.function.Function<EClass, Object> own) {
		Object found = own.apply(eClass);
		// Nearest supertypes come last in getEAllSuperTypes().
		List<EClass> superTypes = eClass.getEAllSuperTypes();
		for (int i = superTypes.size() - 1; found == null && i >= 0; i--) {
			found = own.apply(superTypes.get(i));
		}
		if (found instanceof String template) {
			return LabelTemplate.compile(template, eClass);
		}
		return (ComputedText) found;
	}

	private Object ownLabel(EClass eClass) {
		Object label = labels.get(eClass);
		if (label == null) {
			label = fileSettings(eClass, s -> s.getLabel(eClass));
		}
		return label != null ? label : annotation(eClass, LABEL);
	}

	private Object ownTooltip(EClass eClass) {
		Object tooltip = tooltips.get(eClass);
		if (tooltip == null) {
			tooltip = fileSettings(eClass, s -> s.getTooltip(eClass));
		}
		return tooltip != null ? tooltip : annotation(eClass, TOOLTIP);
	}

	/**
	 * Returns a setting from the Vernacular model files registered on an
	 * element's package, or {@code null} if files are not used or do not set it.
	 */
	protected <T> T fileSettings(EModelElement element, java.util.function.Function<FileSettings, T> setting) {
		if (!useAnnotations) {
			return null;
		}
		FileSettings settings = FileSettings.of(element);
		return settings == null ? null : setting.apply(settings);
	}

	/** Returns an annotation detail, or {@code null} if annotations are not used or absent. */
	protected String annotation(EModelElement element, String key) {
		if (!useAnnotations) {
			return null;
		}
		EAnnotation annotation = element.getEAnnotation(SOURCE);
		String value = annotation == null ? null : annotation.getDetails().get(key);
		return value == null || value.isBlank() ? null : value;
	}
}

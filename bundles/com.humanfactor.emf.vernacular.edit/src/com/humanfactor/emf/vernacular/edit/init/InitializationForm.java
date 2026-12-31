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
import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Predicate;

import org.eclipse.emf.common.notify.AdapterFactory;
import org.eclipse.emf.common.notify.Notifier;
import org.eclipse.emf.common.util.Enumerator;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EEnumLiteral;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.ecore.util.FeatureMap;
import org.eclipse.emf.edit.domain.AdapterFactoryEditingDomain;
import org.eclipse.emf.edit.provider.AdapterFactoryItemDelegator;
import org.eclipse.emf.edit.provider.IItemPropertyDescriptor;
import org.eclipse.emf.edit.provider.IItemPropertySource;
import org.eclipse.osgi.util.NLS;
import com.humanfactor.emf.bindery.keys.EDocumentKeyPolicies;
import com.humanfactor.emf.vernacular.edit.DisplayNames;
import com.humanfactor.emf.vernacular.edit.FeatureGroup;
import com.humanfactor.emf.vernacular.edit.FeatureMaps;
import com.humanfactor.emf.vernacular.edit.Partition;
import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.edit.PresentationAdapterFactory;
import com.humanfactor.emf.vernacular.edit.VernacularCommands;
import com.humanfactor.emf.vernacular.edit.behavior.Behavior;
import com.humanfactor.emf.vernacular.edit.init.Initialization.FieldLayout;
import com.humanfactor.emf.vernacular.edit.init.Initialization.Page;
import com.humanfactor.emf.vernacular.edit.init.Initialization.Section;
import com.humanfactor.emf.vernacular.edit.messages.Messages;
import com.humanfactor.emf.vernacular.edit.value.EditedValue;
import com.humanfactor.emf.vernacular.edit.value.ValueEditor.Widget;
import com.humanfactor.emf.vernacular.edit.value.ValueEditors;
import com.humanfactor.emf.vernacular.expression.path.KnownValues;
import com.humanfactor.emf.vernacular.expression.path.ModelPath;

/**
 * The values a user fills in for a new object before it is added to the
 * model, independent of any user interface. Values are set on the new object
 * itself as they become valid; {@link #revert()} puts back what it had.
 */
public final class InitializationForm {

	/**
	 * A page of sections.
	 *
	 * @param condition when the page is shown; always if {@code null}
	 */
	public record FormPage(String title, List<FormSection> sections, Predicate<EObject> condition) {
		public FormPage {
			sections = List.copyOf(sections);
		}

		/** All the page's fields, section by section. */
		public List<Field> fields() {
			return sections.stream().flatMap(section -> section.fields().stream()).toList();
		}
	}

	/**
	 * Fields laid out in columns, under a title if it has one.
	 *
	 * @param condition when the section is shown; always if {@code null}
	 */
	public record FormSection(String title, int columns, List<Field> fields, Predicate<EObject> condition) {
		public FormSection {
			fields = List.copyOf(fields);
		}
	}

	private final EObject object;
	private final Notifier scope;
	private final AdapterFactoryItemDelegator labels;
	private final Presentation presentation;
	private final List<FormPage> pages = new ArrayList<>();
	private final Map<EStructuralFeature, Object> original = new HashMap<>();
	private final Map<EStructuralFeature, Boolean> originallySet = new HashMap<>();
	private ValueEditors editors = ValueEditors.fromAnnotations();
	private final Object parent;
	private Initializer initializer;
	private Creation creation;
	private KeyChecks keys;
	/** How a field's value is set; directly on the new object, unless an {@link ObjectForm} sets it otherwise. */
	private Setter setter = (feature, value) -> {
		if (value == null) {
			getObject().eUnset(feature);
		} else {
			getObject().eSet(feature, value);
		}
	};
	/** Whether a feature can be changed apart from its layout and behavior. */
	private Predicate<EStructuralFeature> changeable = feature -> true;

	/** Sets a feature's value, or unsets it for {@code null}; refuses with an {@link IllegalArgumentException}. */
	interface Setter {
		void set(EStructuralFeature feature, Object value);
	}

	void setSetter(Setter setter) {
		this.setter = Objects.requireNonNull(setter);
	}

	void setChangeable(Predicate<EStructuralFeature> changeable) {
		this.changeable = Objects.requireNonNull(changeable);
	}

	/**
	 * @param object         the new object, not yet in the model
	 * @param parent         what it will be added to: a model object, a group or
	 *                       partition node, or a resource; choices of objects
	 *                       come from its resource set or tree
	 * @param pages          the pages to fill in
	 * @param adapterFactory for labels; may be {@code null}
	 */
	public InitializationForm(EObject object, Object parent, List<Page> pages, AdapterFactory adapterFactory) {
		this.object = object;
		this.parent = parent;
		this.scope = scope(parent);
		this.labels = adapterFactory == null ? null : new AdapterFactoryItemDelegator(adapterFactory);
		this.presentation = adapterFactory instanceof PresentationAdapterFactory shown ? shown.getPresentation()
				: null;
		for (Page page : pages) {
			List<FormSection> sections = new ArrayList<>();
			for (Section section : page.sections()) {
				List<Predicate<EObject>> shownWhen = new ArrayList<>();
				if (page.condition() != null) {
					shownWhen.add(page.condition());
				}
				if (section.condition() != null) {
					shownWhen.add(section.condition());
				}
				List<Field> fields = new ArrayList<>();
				for (FieldLayout layout : section.fields()) {
					EStructuralFeature feature = layout.feature();
					if (feature != null) {
						original.put(feature, FeatureMaps.isFeatureMap(feature) ? List.copyOf((Collection<?>) object.eGet(feature))
								: object.eGet(feature));
						originallySet.put(feature, object.eIsSet(feature));
					}
					String label = layout.label() != null ? layout.label()
							: feature != null ? label(feature, adapterFactory) : pathLabel(layout.path(), adapterFactory);
					fields.add(new Field(layout, label, shownWhen));
				}
				sections.add(new FormSection(section.title(), section.columns(), fields, section.condition()));
			}
			this.pages.add(new FormPage(page.title(), sections, page.condition()));
		}
	}

	private static Notifier scope(Object parent) {
		Object owner = AdapterFactoryEditingDomain.unwrap(parent);
		if (owner instanceof Partition partition) {
			owner = partition.getGroup().getOwner();
		} else if (owner instanceof FeatureGroup group) {
			owner = group.getOwner();
		}
		if (owner instanceof EObject eObject) {
			Resource resource = eObject.eResource();
			return resource == null ? EcoreUtil.getRootContainer(eObject)
					: resource.getResourceSet() != null ? resource.getResourceSet() : resource;
		}
		if (owner instanceof Resource resource) {
			return resource.getResourceSet() != null ? resource.getResourceSet() : resource;
		}
		return null;
	}

	private String label(EStructuralFeature feature, AdapterFactory adapterFactory) {
		String explicit = DisplayNames.explicitName(feature);
		if (explicit != null) {
			return explicit;
		}
		if (adapterFactory != null
				&& adapterFactory.adapt(object, IItemPropertySource.class) instanceof IItemPropertySource source) {
			IItemPropertyDescriptor descriptor = source.getPropertyDescriptor(object, feature);
			if (descriptor != null && descriptor.getDisplayName(object) != null) {
				return descriptor.getDisplayName(object);
			}
		}
		return DisplayNames.name(feature);
	}

	/** A path's label: the display name of each feature on it, as in Author Name. */
	private String pathLabel(ModelPath path, AdapterFactory adapterFactory) {
		List<String> names = new ArrayList<>();
		for (ModelPath.Step step : path.steps()) {
			if (step instanceof ModelPath.FeatureStep featureStep) {
				names.add(DisplayNames.name(featureStep.feature()));
			} else if (step instanceof ModelPath.IncomingStep incoming) {
				names.add(DisplayNames.name(incoming.reached()));
			}
		}
		return names.isEmpty() ? path.toString() : String.join(" ", names);
	}

	public EObject getObject() {
		return object;
	}

	/** What the new object is added to, as given to the constructor. */
	public Object getParent() {
		return parent;
	}

	/**
	 * Checks the form as a whole with an initializer, as the user types:
	 * its problems keep the form from completing.
	 */
	public void setInitializer(Initializer initializer, Creation creation) {
		this.initializer = initializer;
		this.creation = initializer == null ? null : Objects.requireNonNull(creation);
	}

	public Initializer getInitializer() {
		return initializer;
	}

	/** The initializer's problems with the form as it stands; empty without one. */
	public List<Initializer.Problem> check() {
		if (initializer == null) {
			return List.of();
		}
		List<Initializer.Problem> problems = initializer.check(creation);
		return problems == null ? List.of() : problems;
	}

	/** The initializer's problem beside a field, or {@code null}. */
	public String getCheckProblem(Field field) {
		for (Initializer.Problem problem : check()) {
			if (problem.feature() == field.getFeature()) {
				return problem.message();
			}
		}
		return null;
	}

	/**
	 * Checks the object's keys against the other objects of the lists that hold
	 * it. A key that a policy rejects keeps the form from completing; other
	 * duplicates are only shown.
	 */
	public void setKeyPolicies(EDocumentKeyPolicies policies) {
		keys = new KeyChecks(policies, object, this::keyText);
	}

	/**
	 * Checks a new object's keys, as {@link #setKeyPolicies(EDocumentKeyPolicies)}
	 * does, also in the list that it will be added to.
	 *
	 * @param document where a key that is unique in the whole document is
	 *                 compared: a resource set, a resource or an object
	 */
	public void setKeyPolicies(EDocumentKeyPolicies policies, EObject owner, EReference reference, Notifier document) {
		setKeyPolicies(policies);
		keys.setTarget(Objects.requireNonNull(owner, "owner"), Objects.requireNonNull(reference, "reference"), document);
	}

	private String keyText(EAttribute key, Object value) {
		EditedValue editing = editors.edit(object, key);
		return value != null && !(value instanceof Enumerator) && editing.isText() ? editing.toText(value) : getText(value);
	}

	/** The key that a field is part of and that another object has too, or {@code null}; a rejected one first. */
	public KeyProblem getKeyProblem(Field field) {
		if (keys == null || field.getFeature() == null || !field.isShown()) {
			return null;
		}
		List<EStructuralFeature> held = Behavior.storedIn(object, field.getFeature());
		List<KeyProblem> problems = keys.find(policy -> policy.keys().contains(field.getFeature())
				|| policy.keys().stream().anyMatch(held::contains));
		return problems.stream().filter(KeyProblem::isRejected).findFirst()
				.orElse(problems.isEmpty() ? null : problems.get(0));
	}

	/** The first key on a page that another object has too, or {@code null}; a rejected one first. */
	public KeyProblem getKeyProblem(FormPage page) {
		KeyProblem first = null;
		for (Field field : page.fields()) {
			KeyProblem problem = getKeyProblem(field);
			if (problem != null && problem.isRejected()) {
				return problem;
			}
			first = first == null ? problem : first;
		}
		return first;
	}

	/** How the fields' values are edited; the default reads names from model files and annotations. */
	public ValueEditors getValueEditors() {
		return editors;
	}

	public void setValueEditors(ValueEditors editors) {
		this.editors = Objects.requireNonNull(editors);
	}

	/** All the pages, whether or not they are shown. */
	public List<FormPage> getPages() {
		return List.copyOf(pages);
	}

	/** The pages shown for the object as it stands. */
	public List<FormPage> getShownPages() {
		return pages.stream().filter(this::isShown).toList();
	}

	/** Whether a page is shown: its condition, if any, holds of the object as it stands. */
	public boolean isShown(FormPage page) {
		return holds(page.condition());
	}

	/** Whether a section is shown: its condition, if any, holds of the object as it stands. */
	public boolean isShown(FormSection section) {
		return holds(section.condition());
	}

	private boolean holds(Predicate<EObject> condition) {
		return condition == null || condition.test(object);
	}

	/** The first problem on a page, or {@code null} if the page is complete. */
	public String getProblem(FormPage page) {
		if (!isShown(page)) {
			return null;
		}
		for (Field field : page.fields()) {
			if (field.isShown() && field.getError() != null) {
				return field.getError();
			}
		}
		for (Field field : page.fields()) {
			if (field.isShown() && field.isMissing() && field.isEditable()) {
				return NLS.bind(Messages.InitializationForm_required, field.getLabel());
			}
		}
		KeyProblem key = getKeyProblem(page);
		return key != null && key.isRejected() ? key.message() : checkProblem(page);
	}

	/**
	 * The initializer's first problem for a page: one beside a field on it,
	 * or, on the last page, one for the form or for a feature no page shows.
	 */
	private String checkProblem(FormPage page) {
		List<Initializer.Problem> problems = check();
		if (problems.isEmpty()) {
			return null;
		}
		for (Initializer.Problem problem : problems) {
			if (page.fields().stream().anyMatch(field -> field.isShown() && field.getFeature() == problem.feature())) {
				return problem.message();
			}
		}
		List<FormPage> shown = getShownPages();
		if (!shown.isEmpty() && page == shown.get(shown.size() - 1)) {
			for (Initializer.Problem problem : problems) {
				if (shown.stream().flatMap(each -> each.fields().stream())
						.noneMatch(field -> field.isShown() && field.getFeature() == problem.feature())) {
					return problem.message();
				}
			}
		}
		return null;
	}

	/** The first problem on any page, or {@code null} if the form is complete. */
	public String getProblem() {
		for (FormPage page : getShownPages()) {
			String problem = getProblem(page);
			if (problem != null) {
				return problem;
			}
		}
		return null;
	}

	public boolean isComplete() {
		return getProblem() == null;
	}

	/** Puts back the values the new object had before the form changed them. */
	public void revert() {
		original.forEach((feature, value) -> {
			if (originallySet.get(feature)) {
				object.eSet(feature, value);
			} else {
				object.eUnset(feature);
			}
		});
		for (FormPage page : pages) {
			page.fields().forEach(field -> field.error = null);
		}
	}

	/** Returns how the form shows a value: an object's label, a literal, or text. */
	public String getText(Object value) {
		if (value == null) {
			return "";
		}
		if (value instanceof Enumerator enumerator) {
			String name = DisplayNames.enumerator(enumOf(enumerator), enumerator);
			return name != null ? name : enumerator.getLiteral();
		}
		if (value instanceof EObject && labels != null) {
			return labels.getText(value);
		}
		return String.valueOf(value);
	}

	/** The enumeration a value belongs to: its own, or that of a feature of the object of its class. */
	private EEnum enumOf(Enumerator enumerator) {
		if (enumerator instanceof EEnumLiteral literal) {
			return literal.getEEnum();
		}
		for (EStructuralFeature feature : object.eClass().getEAllStructuralFeatures()) {
			if (feature.getEType() instanceof EEnum eEnum && eEnum.getInstanceClass() == enumerator.getClass()) {
				return eEnum;
			}
		}
		return null;
	}

	/** One feature to fill in, or a path whose value is shown. */
	public final class Field {

		private final FieldLayout layout;
		private final EStructuralFeature feature;
		private final String label;
		private final List<Predicate<EObject>> shownWhen;
		private String error;

		Field(FieldLayout layout, String label, List<Predicate<EObject>> shownWhen) {
			this.layout = layout;
			this.feature = layout.feature();
			this.label = label;
			this.shownWhen = List.copyOf(shownWhen);
		}

		/** What the field was made from. */
		public FieldLayout getLayout() {
			return layout;
		}

		/** The feature filled in, or {@code null} for a path field. */
		public EStructuralFeature getFeature() {
			return feature;
		}

		/** The path shown, or {@code null} for a feature. */
		public ModelPath getPath() {
			return layout.path();
		}

		public String getLabel() {
			return label;
		}

		/** The layout's help text, else the feature's description; {@code null} if none. */
		public String getDescription() {
			if (layout.help() != null) {
				return layout.help();
			}
			return feature == null ? null : DisplayNames.description(feature);
		}

		/** The fewest values allowed: for a derived value that can be set, of what holds it. */
		private int lowerBound() {
			return Behavior.storedIn(object, feature).stream().mapToInt(EStructuralFeature::getLowerBound).max()
					.orElse(feature.getLowerBound());
		}

		/** Whether the field needs a value; one that can't be changed never does. */
		public boolean isRequired() {
			return feature != null && feature.isChangeable() && (lowerBound() >= 1
					|| getLists().stream().anyMatch(list -> list.getLowerBound() >= 1));
		}

		/**
		 * Whether the field is shown: the conditions of its page, its section
		 * and itself hold of the object as it stands.
		 */
		public boolean isShown() {
			return shownWhen.stream().allMatch(InitializationForm.this::holds) && holds(layout.condition());
		}

		/**
		 * Whether the field can be changed: it fills in a changeable feature, its
		 * layout's enabling condition holds, no read-only condition of the
		 * presentation holds of the object, its behavior lets it be edited,
		 * and no edit guard of its domain refuses it, such as another user's lock.
		 */
		public boolean isEditable() {
			if (feature == null || !feature.isChangeable() || !holds(layout.enabledWhen()) || !changeable.test(feature)) {
				return false;
			}
			if (presentation != null && presentation.isReadOnly(object, feature)
					|| VernacularCommands.refusalFor(object) != null) {
				return false;
			}
			if (isMixed() && (!FeatureMaps.isChosen(object.eClass(), feature)
					|| !getLists().stream().allMatch(this::canChange))) {
				return false;
			}
			Behavior behavior = Behavior.of(object);
			return Behavior.canAssign(object, feature) && (behavior == null || behavior.canEdit(object, feature));
		}

		/**
		 * How the field's value is edited: its widget, display format and
		 * facets, from the layout's widget hint if it has one. A path field's
		 * value is shown as text.
		 */
		public EditedValue getEditing() {
			if (feature == null) {
				EClassifier type = lastType(layout.path());
				return type == null ? editors.edit(EcorePackage.Literals.ESTRING) : editors.edit(type);
			}
			return layout.widget() == null ? editors.edit(object, feature)
					: editors.edit(object, feature, layout.widget());
		}

		public Widget getWidget() {
			return feature == null ? Widget.TEXT : getEditing().getWidget();
		}

		/** The object the field's form shows. */
		public EObject getObject() {
			return InitializationForm.this.getObject();
		}

		/** Whether one of a mixed list's lists can be changed; if one can't, neither can their order. */
		private boolean canChange(EStructuralFeature list) {
			Behavior behavior = Behavior.of(object);
			return list.isChangeable() && changeable.test(list)
					&& (presentation == null || !presentation.isReadOnly(object, list))
					&& (behavior == null || behavior.canEdit(object, list));
		}

		/**
		 * Whether the field shows a feature map: several lists in their one
		 * order. Its {@link #getValues() values} are the map's entries, each a
		 * value and the list that it is in.
		 */
		public boolean isMixed() {
			return feature != null && FeatureMaps.isFeatureMap(feature);
		}

		/** The lists that a mixed field shows in one; empty for any other field. */
		public List<EStructuralFeature> getLists() {
			return isMixed() ? FeatureMaps.listsOf(object.eClass(), feature) : List.of();
		}

		/** The values to choose from for each of a mixed field's lists, narrowed by the object's behavior. */
		public Map<EStructuralFeature, List<Object>> getListChoices() {
			Map<EStructuralFeature, List<Object>> choices = new LinkedHashMap<>();
			getLists().forEach(list -> choices.put(list, choicesOf(list, new ArrayList<>())));
			return choices;
		}

		/** Whether the field shows a many-valued feature, edited as a list in a values dialog. */
		public boolean isMany() {
			return feature != null && feature.isMany();
		}

		/**
		 * A many-valued field's values, in order; a single-valued field's value,
		 * if it has one, as the only one.
		 */
		public List<Object> getValues() {
			Object value = getValue();
			if (isMany()) {
				return new ArrayList<>((Collection<?>) value);
			}
			return value == null ? new ArrayList<>() : new ArrayList<>(List.of(value));
		}

		/**
		 * Whether a many-valued field's values are picked from
		 * {@link #getChoices() choices}, enumeration values or objects, rather
		 * than typed one by one.
		 */
		public boolean choosesValues() {
			return feature != null && (isMixed() || feature.getEType() instanceof EEnum
					|| feature instanceof EReference reference && !reference.isContainment());
		}

		/** The value: the feature's, or the first the path reaches; {@code null} if it is unknown. */
		public Object getValue() {
			if (feature == null) {
				List<Object> reached = layout.path().reach(object);
				return reached.isEmpty() ? null : reached.get(0);
			}
			return KnownValues.get(object, feature);
		}

		/**
		 * Sets a value of the feature's type: for check boxes and choices. A
		 * value that can't be set leaves the field's {@link #getError() error}.
		 */
		public void setValue(Object value) {
			if (feature == null) {
				throw new IllegalStateException(label + " shows a path and cannot be set");
			}
			error = null;
			try {
				setter.set(feature, value);
			} catch (IllegalArgumentException e) {
				error = e.getMessage();
			}
		}

		/**
		 * Sets a many-valued field's values, in order, as one change; nothing
		 * changes if they are the values it has. A refusal is kept as the
		 * field's {@link #getError() error}.
		 */
		public void setValues(List<?> values) {
			if (!isMany()) {
				throw new IllegalStateException(label + " has one value: set it with setValue");
			}
			if (getValues().equals(values)) {
				error = null;
				return;
			}
			setValue(new ArrayList<>(values));
		}

		/** Forgets the problem with the last text, as when the value changed elsewhere. */
		void clearError() {
			error = null;
		}

		/**
		 * The value as text: in the display format if it is typed, else as the
		 * form shows it; a many-valued field's values each so, separated by
		 * commas.
		 */
		public String getText() {
			if (isMany()) {
				return getValues().stream().map(this::getText).collect(java.util.stream.Collectors.joining(", "));
			}
			return getText(getValue());
		}

		/** How one value of the field's feature is shown, as {@link #getText()} shows it. */
		public String getText(Object shown) {
			Object value = FeatureMaps.valueOf(shown);
			if (value == null) {
				return "";
			}
			if (value instanceof EObject || value instanceof Enumerator) {
				return InitializationForm.this.getText(value);
			}
			EditedValue editing = getEditing();
			return editing.isText() ? editing.toText(value) : InitializationForm.this.getText(value);
		}

		/**
		 * Reads text in the display format and sets it; empty text unsets the
		 * feature. Returns the problem, or {@code null} if the text is valid,
		 * in which case the value is set: a value that cannot be converted, or
		 * that breaks its type's facets, is not set.
		 */
		public String setText(String text) {
			if (!(feature instanceof EAttribute)) {
				throw new IllegalStateException(label + " is not typed as text");
			}
			if (text == null || text.isEmpty()) {
				setValue(null);
				return error;
			}
			try {
				setValue(getEditing().parse(text, label));
				return error;
			} catch (IllegalArgumentException e) {
				error = e.getMessage();
				return error;
			}
		}

		/** The conversion problem with the last text, or {@code null}. */
		public String getError() {
			return error;
		}

		/** Whether a required field has no value; for a many-valued field, fewer than its lower bound. */
		public boolean isMissing() {
			if (!isRequired()) {
				return false;
			}
			if (isMany()) {
				List<Object> values = getValues();
				return values.size() < lowerBound() || getLists().stream().anyMatch(list -> values.stream()
						.filter(value -> ((FeatureMap.Entry) value).getEStructuralFeature() == list).count() < list
								.getLowerBound());
			}
			Object value = getValue();
			return value == null || value instanceof String string && string.isBlank();
		}

		/**
		 * The values to choose from, with {@code null} first if the field is
		 * optional (never for a many-valued field, whose values are chosen one by
		 * one), narrowed by the object's behavior; for a mixed field, those of
		 * all its lists.
		 */
		public List<Object> getChoices() {
			if (isMixed()) {
				return new ArrayList<>(getListChoices().values().stream().flatMap(List::stream).distinct().toList());
			}
			List<Object> choices = new ArrayList<>();
			if (!isRequired() && !isMany()) {
				choices.add(null);
			}
			return choicesOf(feature, choices);
		}

		private List<Object> choicesOf(EStructuralFeature feature, List<Object> choices) {
			if (feature.getEType() instanceof EEnum eEnum) {
				eEnum.getELiterals().forEach(literal -> choices.add(literal.getInstance()));
			} else if (feature instanceof EReference reference) {
				choices.addAll(reachable(reference.getEReferenceType()));
			}
			Behavior behavior = Behavior.of(object);
			return behavior == null ? choices : new ArrayList<>(behavior.getChoices(object, feature, choices));
		}

		@Override
		public String toString() {
			return "Field[" + (feature != null ? feature.getName() : layout.path()) + "]";
		}
	}

	private static EClassifier lastType(ModelPath path) {
		return path.last() instanceof ModelPath.FeatureStep step ? step.feature().getEType() : null;
	}

	private Collection<EObject> reachable(EClassifier type) {
		List<EObject> found = new ArrayList<>();
		if (scope == null) {
			return found;
		}
		Iterator<?> contents = EcoreUtil.getAllContents(List.of(scope), true);
		while (contents.hasNext()) {
			if (contents.next() instanceof EObject candidate && candidate != object && type.isInstance(candidate)) {
				found.add(candidate);
			}
		}
		return found;
	}
}

/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit.behavior;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Predicate;

import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.common.notify.Notification;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EDataType;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EOperation;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.edit.domain.EditingDomain;
import com.humanfactor.emf.vernacular.edit.action.ObjectAction;
import com.humanfactor.emf.vernacular.expression.path.ModelPackages;
import com.humanfactor.emf.vernacular.expression.path.ModelPath;

/**
 * Behavior that EMF runs, written in code: derived values, operations and
 * reactions.
 * <p>
 * A derived value is computed by a function from the object, and declares the
 * paths it is computed from, so a change to any of them notifies a change to
 * the derived feature, as a {@code dependsOn} annotation does:
 *
 * <pre>
 * Behavior behavior = Behavior.create()
 *         .derived(WRITER__BOOK_COUNT, writer -&gt; ((List&lt;?&gt;) writer.eGet(WRITER__BOOKS)).size(), "books");
 * document.setBehavior(behavior);
 * </pre>
 *
 * {@link #install} puts the behavior in place for a package, as EMF's setting
 * delegates, so {@code eGet} computes the value:
 * <ul>
 * <li>In a <b>dynamic model</b>, every registered feature gets its delegate
 * directly.</li>
 * <li>In a <b>generated model</b>, the generated getter calls a delegate only
 * if the Ecore declared one before generation: the package lists
 * {@value #DELEGATE_URI} in its {@code settingDelegates} annotation, and the
 * feature has an annotation with that source. Such features are computed
 * here; on any other, the generated code runs, and {@code install} reports
 * the registration as having no effect.</li>
 * </ul>
 * A derived value can also be <b>set</b>, by a function that changes what it
 * is computed from: see {@link #derived(EStructuralFeature, Function, String, BiConsumer)}.
 * <p>
 * An <b>operation</b> is implemented by a function of the object and its
 * arguments, installed as EMF's invocation delegate, so {@code eInvoke} runs
 * it; a generated model's Ecore declares it in its {@code invocationDelegates}
 * annotation, as for derived values. Each registered operation is also an
 * {@linkplain #getActions() object action}.
 * <p>
 * A <b>reaction</b> is a change that follows a change to a feature, such as a
 * date set when a status changes. {@link Reactions} runs them: after the
 * command that caused them, as commands of their own that undo and redo
 * together with it.
 * <p>
 * Editing is shaped per object:
 * <ul>
 * <li>An <b>initial value</b> is given to a new object before it is shown or
 * added, computed from it and the object it is created in, such as today's
 * date or a value taken from the parent: see {@link #initialize}.</li>
 * <li><b>Conditional editing</b> decides whether an object's feature can be
 * changed, such as a book that can't be edited while it is checked out: see
 * {@link #canEdit}.</li>
 * <li><b>Value choices</b> narrow the values offered for an object's feature,
 * such as only the writers of the book's own library: see
 * {@link #getChoices}.</li>
 * </ul>
 * Once {@linkplain #install installed}, {@link #of(EObject)} finds the
 * behavior for an object, so the property sheet, table cells,
 * {@code FeatureValuesDialog}, initialization wizards and new objects use it.
 * <p>
 * A <b>conversion</b> stores a data type's values as text with functions,
 * where its instance class doesn't convert them itself: see
 * {@link #conversion}.
 * <p>
 * A registration belongs to its feature or operation, so subclasses inherit
 * it. Installing another behavior for the same feature or operation replaces
 * it.
 */
public final class Behavior {

	/** The delegate URI a generated model's Ecore declares for features computed by a behavior. */
	public static final String DELEGATE_URI = BehaviorDelegates.URI;

	private final Map<EStructuralFeature, Derived> derived = new LinkedHashMap<>();
	private final Map<EOperation, Invocation> operations = new LinkedHashMap<>();
	private final Map<EStructuralFeature, List<Reaction>> reactions = new LinkedHashMap<>();
	private final Map<EStructuralFeature, Initial> initials = new LinkedHashMap<>();
	private final Map<EStructuralFeature, List<Predicate<? super EObject>>> editable = new LinkedHashMap<>();
	private final Map<EStructuralFeature, List<Choices>> choices = new LinkedHashMap<>();
	private final Map<EDataType, Conversion> conversions = new LinkedHashMap<>();

	/** The behavior installed for each package. */
	private static final Map<EPackage, Behavior> INSTALLED = new WeakHashMap<>();

	/** Where new objects that aren't in the model yet will be created. */
	private static final Map<EObject, WeakReference<EObject>> PARENTS = new WeakHashMap<>();

	/** A new object's initial value for a feature. */
	@FunctionalInterface
	public interface Initial {

		/**
		 * The value a new object starts with, or {@code null} for none.
		 *
		 * @param object the new object, not yet in the model
		 * @param parent the object it is created in, or {@code null} if not known
		 */
		Object value(EObject object, EObject parent);
	}

	/**
	 * How a data type's values are stored as text: parsed from and formatted
	 * to the string saved in a model file.
	 */
	public record Conversion(Function<String, ?> parse, Function<Object, String> format) {

		public Conversion {
			Objects.requireNonNull(parse, "parse");
			Objects.requireNonNull(format, "format");
		}
	}

	/** Narrows the values offered for an object's feature. */
	@FunctionalInterface
	public interface Choices {

		/**
		 * The values to offer, chosen from those that would otherwise be
		 * offered, which may include {@code null} for none.
		 */
		Collection<?> narrow(EObject object, Collection<?> offered);
	}

	/** A change that follows a change to a feature. */
	@FunctionalInterface
	public interface Reaction {

		/**
		 * The command that follows a change to an object's feature, or
		 * {@code null} if nothing should. It is executed once the change is
		 * over, and undone and redone with it.
		 */
		Command react(EditingDomain domain, EObject object, Notification change);
	}

	/** An operation's implementation: what it does to an object with its arguments, and what it returns. */
	@FunctionalInterface
	public interface Invocation {

		/**
		 * Runs the operation on an object with its arguments, in the order of
		 * its parameters, and returns its result, or {@code null} for an
		 * operation without one.
		 */
		Object invoke(EObject object, List<Object> arguments);
	}

	private Behavior() {
	}

	/** A behavior with nothing registered. */
	public static Behavior create() {
		return new Behavior();
	}

	/**
	 * Computes a derived feature with a function that is told nothing about
	 * what it reads: its value is right whenever it's asked for, but nothing
	 * notifies a change to it unless a {@code dependsOn} annotation says what
	 * it reads.
	 *
	 * @throws IllegalArgumentException if the feature is not derived
	 */
	public Behavior derived(EStructuralFeature feature, Function<? super EObject, ?> compute) {
		return derived(feature, compute, null);
	}

	/**
	 * Computes a derived feature with a function, and sets it with another,
	 * which changes what it is computed from. For example, a reference found by
	 * a stored name is set by storing the name:
	 *
	 * <pre>
	 * behavior.derived(COLUMN__TARGET, column -&gt; find(column.getName()), "name",
	 *         (column, target) -&gt; column.setName(target == null ? null : target.getName()));
	 * </pre>
	 *
	 * Forms, tables and the property sheet then edit it as they do a stored
	 * value, and EMF's {@code SetCommand} on it is an {@link AssignCommand},
	 * which undoes what the function changed. A field for it is required, and
	 * shows the problems found, as the features of the same object that it is
	 * computed from are.
	 *
	 * @param assign given the object and the new value: {@code null} for none,
	 *               and a list for a many-valued feature
	 * @throws IllegalArgumentException if the feature is not derived or not
	 *                                  changeable, or a path is malformed
	 */
	public Behavior derived(EStructuralFeature feature, Function<? super EObject, ?> compute, String dependsOn,
			BiConsumer<? super EObject, Object> assign) {
		Objects.requireNonNull(assign, "assign");
		derived(feature, compute, dependsOn);
		if (!feature.isChangeable()) {
			derived.remove(feature);
			throw new IllegalArgumentException(name(feature) + " is not changeable, so it can't be set");
		}
		derived.computeIfPresent(feature, (f, d) -> new Derived(d.compute(), d.paths(), assign));
		return this;
	}

	/**
	 * Computes a derived feature with a function, and declares the paths it is
	 * computed from, in the {@code dependsOn} syntax (see {@link ModelPath}).
	 * A multi-valued feature's function returns a collection.
	 *
	 * @throws IllegalArgumentException if the feature is not derived or a path
	 *                                  is malformed
	 */
	public Behavior derived(EStructuralFeature feature, Function<? super EObject, ?> compute, String dependsOn) {
		Objects.requireNonNull(feature, "feature");
		Objects.requireNonNull(compute, "compute");
		if (!feature.isDerived()) {
			throw new IllegalArgumentException(name(feature) + " is not derived");
		}
		List<ModelPath> paths = dependsOn == null || dependsOn.isBlank() ? List.of()
				: ModelPath.parseList(feature.getEContainingClass(), dependsOn);
		derived.put(feature, new Derived(compute, paths, null));
		return this;
	}

	/**
	 * Implements an operation with a function. Its parameters are those of
	 * the {@link EOperation}; the function gets their values in order.
	 */
	public Behavior operation(EOperation operation, Invocation invocation) {
		Objects.requireNonNull(operation, "operation");
		Objects.requireNonNull(invocation, "invocation");
		if (operation.getEContainingClass() == null) {
			throw new IllegalArgumentException(operation.getName() + " belongs to no class");
		}
		operations.put(operation, invocation);
		return this;
	}

	/**
	 * Adds a reaction to changes of a feature, of any object that has it.
	 * A feature can have several, run in the order they were added.
	 */
	public Behavior react(EStructuralFeature feature, Reaction reaction) {
		Objects.requireNonNull(feature, "feature");
		Objects.requireNonNull(reaction, "reaction");
		reactions.computeIfAbsent(feature, f -> new ArrayList<>()).add(reaction);
		return this;
	}

	/**
	 * Gives new objects that have a feature an initial value. Registering
	 * another for the same feature replaces it.
	 */
	public Behavior initial(EStructuralFeature feature, Initial initial) {
		Objects.requireNonNull(feature, "feature");
		Objects.requireNonNull(initial, "initial");
		if (feature.isDerived() || !feature.isChangeable()) {
			throw new IllegalArgumentException(name(feature) + " can't be set, so it has no initial value");
		}
		initials.put(feature, initial);
		return this;
	}

	/**
	 * Sets the initial values registered for a new object's features, except
	 * those it already has, and returns the features set.
	 *
	 * @param parent the object it is created in, or {@code null} if not known
	 */
	public List<EStructuralFeature> initialize(EObject object, EObject parent) {
		if (parent != null && object.eContainer() == null) {
			synchronized (PARENTS) {
				PARENTS.put(object, new WeakReference<>(parent));
			}
		}
		List<EStructuralFeature> set = new ArrayList<>();
		for (EStructuralFeature feature : object.eClass().getEAllStructuralFeatures()) {
			Initial initial = initials.get(feature);
			if (initial == null || object.eIsSet(feature)) {
				continue;
			}
			Object value = initial.value(object, parent);
			if (value == null) {
				continue;
			}
			if (feature.isMany()) {
				if (!(value instanceof Collection<?> values)) {
					throw new IllegalStateException(name(feature) + " is many-valued, so its initial value must be"
							+ " a collection, not " + value.getClass().getName());
				}
				if (values.isEmpty()) {
					continue;
				}
			}
			object.eSet(feature, value);
			set.add(feature);
		}
		return set;
	}

	/**
	 * Lets an object's feature be changed only while a condition holds of the
	 * object. A feature can have several; all must hold.
	 */
	public Behavior editable(EStructuralFeature feature, Predicate<? super EObject> when) {
		Objects.requireNonNull(feature, "feature");
		Objects.requireNonNull(when, "when");
		editable.computeIfAbsent(feature, f -> new ArrayList<>()).add(when);
		return this;
	}

	/** Whether every condition registered for a feature holds of an object: true if none is. */
	public boolean canEdit(EObject object, EStructuralFeature feature) {
		List<Predicate<? super EObject>> conditions = editable.get(feature);
		if (conditions != null) {
			for (Predicate<? super EObject> condition : conditions) {
				if (!condition.test(object)) {
					return false;
				}
			}
		}
		return true;
	}

	/**
	 * Narrows the values offered for a feature, of any object that has it. A
	 * feature can have several, applied in the order they were added.
	 */
	public Behavior choices(EStructuralFeature feature, Choices narrow) {
		Objects.requireNonNull(feature, "feature");
		Objects.requireNonNull(narrow, "narrow");
		choices.computeIfAbsent(feature, f -> new ArrayList<>()).add(narrow);
		return this;
	}

	/**
	 * The values to offer for an object's feature: those given, narrowed by
	 * what is registered for it; the same collection if nothing is.
	 */
	public Collection<?> getChoices(EObject object, EStructuralFeature feature, Collection<?> offered) {
		List<Choices> registered = choices.get(feature);
		if (registered == null || offered == null) {
			return offered;
		}
		Collection<?> narrowed = offered;
		for (Choices narrow : registered) {
			Collection<?> result = narrow.narrow(object, narrowed);
			narrowed = result == null ? List.of() : result;
		}
		return narrowed;
	}

	/**
	 * The behavior installed for an object's class: for its package, or else
	 * for a package of one of its supertypes; {@code null} if none is.
	 */
	public static Behavior of(EObject object) {
		return object == null ? null : of(object.eClass());
	}

	/** The behavior installed for a class's package, or else for a supertype's; {@code null} if none is. */
	public static Behavior of(EClass eClass) {
		synchronized (INSTALLED) {
			Behavior found = installedFor(eClass.getEPackage());
			if (found != null) {
				return found;
			}
			for (EClass supertype : eClass.getEAllSuperTypes()) {
				found = installedFor(supertype.getEPackage());
				if (found != null) {
					return found;
				}
			}
			return null;
		}
	}

	private static Behavior installedFor(EPackage ePackage) {
		for (EPackage p = ePackage; p != null; p = p.getESuperPackage()) {
			Behavior found = INSTALLED.get(p);
			if (found != null) {
				return found;
			}
		}
		return null;
	}

	/**
	 * Forgets the behavior installed for a package, and for the other packages of
	 * its model; its delegates stay in place.
	 */
	public static void uninstall(EPackage ePackage) {
		List<EPackage> used = ModelPackages.of(ePackage);
		synchronized (INSTALLED) {
			Behavior removed = INSTALLED.remove(ePackage);
			if (removed != null) {
				used.forEach(each -> INSTALLED.remove(each, removed));
			}
		}
	}

	/**
	 * Stores a data type's values as text with functions, where its instance
	 * class's {@code String} constructor or {@code valueOf} and
	 * {@code toString} don't round-trip, or it has none. Once installed, EMF's
	 * factory uses them for {@code createFromString} and
	 * {@code convertToString}, so saving, loading, the property sheet and
	 * wizards all do. {@code null} is never passed to them: it stays
	 * {@code null}.
	 * <p>
	 * The text is what the model file stores, so it must not depend on the
	 * locale: a format for people to read belongs to the value's display.
	 *
	 * @param parse the value a stored string stands for; throws
	 *            {@link IllegalArgumentException} for one that stands for none
	 * @param format the stored string for a value, which {@code parse} turns
	 *            back into an equal value
	 */
	public <T> Behavior conversion(EDataType type, Function<String, ? extends T> parse,
			Function<? super T, String> format) {
		Objects.requireNonNull(type, "type");
		if (type instanceof EEnum) {
			throw new IllegalArgumentException(type.getName() + " is an enumeration, stored by its literals");
		}
		@SuppressWarnings("unchecked")
		Function<Object, String> anyFormat = value -> format.apply((T) value);
		conversions.put(type, new Conversion(parse, anyFormat));
		return this;
	}

	/** The data types whose values are stored by functions here. */
	public Set<EDataType> getConvertedTypes() {
		return Set.copyOf(conversions.keySet());
	}

	/** The reactions to changes of a feature, in the order they were added; empty if none. */
	public List<Reaction> getReactions(EStructuralFeature feature) {
		List<Reaction> registered = reactions.get(feature);
		return registered == null ? List.of() : List.copyOf(registered);
	}

	/** Whether any feature has a reaction. */
	public boolean hasReactions() {
		return !reactions.isEmpty();
	}

	/** The operations that have a function, in the order they were registered. */
	public List<EOperation> getOperations() {
		return List.copyOf(operations.keySet());
	}

	/**
	 * Runs an operation's registered function, as {@code eInvoke} would once
	 * installed.
	 *
	 * @throws IllegalArgumentException if no function is registered for it
	 */
	public Object invoke(EObject object, EOperation operation, List<?> arguments) {
		Invocation invocation = operations.get(operation);
		if (invocation == null) {
			throw new IllegalArgumentException("No function implements " + name(operation));
		}
		return invocation.invoke(object, arguments == null ? List.of() : new ArrayList<>(arguments));
	}

	/**
	 * An object action for each registered operation, in the order they were
	 * registered: see {@link ObjectAction#forOperation}.
	 */
	public List<ObjectAction> getActions() {
		return operations.keySet().stream().filter(OperationArguments::supports).map(ObjectAction::forOperation)
				.toList();
	}

	/** The derived features that have a function. */
	public Set<EStructuralFeature> getDerivedFeatures() {
		return Set.copyOf(derived.keySet());
	}

	/** The paths a derived feature is computed from, as registered; empty if none were given. */
	public List<ModelPath> getDependencies(EStructuralFeature feature) {
		Derived registered = derived.get(feature);
		return registered == null ? List.of() : registered.paths();
	}

	/**
	 * Computes a derived feature's value for an object with its registered
	 * function, as {@code eGet} would once installed.
	 *
	 * @throws IllegalArgumentException if no function is registered for it
	 */
	public Object compute(EObject object, EStructuralFeature feature) {
		Derived registered = derived.get(feature);
		if (registered == null) {
			throw new IllegalArgumentException("No function computes " + name(feature));
		}
		return registered.compute().apply(object);
	}

	/** Whether a derived feature has a function that sets it. */
	public boolean isAssignable(EStructuralFeature feature) {
		Derived registered = derived.get(feature);
		return registered != null && registered.assign() != null;
	}

	/**
	 * Sets a derived feature's value with its registered function, as
	 * {@code eSet} would once installed.
	 *
	 * @throws IllegalArgumentException if no function sets it
	 */
	public void assign(EObject object, EStructuralFeature feature, Object value) {
		if (!isAssignable(feature)) {
			throw new IllegalArgumentException("No function sets " + name(feature));
		}
		derived.get(feature).assign().accept(object, value);
	}

	/**
	 * Whether a value of a feature could be set: false only for a derived one
	 * that the behavior installed for the object computes and can't set.
	 */
	public static boolean canAssign(EObject object, EStructuralFeature feature) {
		if (!feature.isDerived()) {
			return true;
		}
		Behavior behavior = of(object);
		return behavior == null || !behavior.derived.containsKey(feature) || behavior.isAssignable(feature);
	}

	/**
	 * The features that hold an object's value for a feature: the feature
	 * itself, or for a derived one that can be set, the object's own features
	 * among the paths it is computed from.
	 */
	public static List<EStructuralFeature> storedIn(EObject object, EStructuralFeature feature) {
		Behavior behavior = feature.isDerived() ? of(object) : null;
		if (behavior == null || !behavior.isAssignable(feature)) {
			return List.of(feature);
		}
		List<EStructuralFeature> stored = new ArrayList<>();
		for (ModelPath path : behavior.getDependencies(feature)) {
			if (path.steps().size() == 1 && path.last() instanceof ModelPath.FeatureStep step && !step.repeated()) {
				stored.add(step.feature());
			}
		}
		return stored;
	}

	/**
	 * The object that contains another or, for a new one still being filled in,
	 * that it will be created in: what {@link #initialize} was last given.
	 * {@code null} if there is none. {@link Choices} and derived values of a new
	 * object use it to find where the object will be.
	 */
	public static EObject parentOf(EObject object) {
		if (object.eContainer() != null) {
			return object.eContainer();
		}
		synchronized (PARENTS) {
			WeakReference<EObject> parent = PARENTS.get(object);
			return parent == null ? null : parent.get();
		}
	}

	/**
	 * Puts this behavior in place for the features and operations of a
	 * package, its subpackages, and the other packages of its
	 * {@linkplain ModelPackages#of model} that this behavior registers something
	 * for. Returns what couldn't take effect: one message per registration on a
	 * generated feature or operation whose Ecore doesn't declare
	 * {@value #DELEGATE_URI}. Registrations for packages the model doesn't use are
	 * left for their own {@code install}.
	 */
	public List<String> install(EPackage ePackage) {
		List<String> problems = new ArrayList<>();
		synchronized (INSTALLED) {
			INSTALLED.put(ePackage, this);
		}
		ModelPackages.connect(ePackage);
		installTree(ePackage, problems);
		Set<EPackage> registered = packages();
		for (EPackage used : ModelPackages.of(ePackage)) {
			if (registered.contains(used) && !isWithin(used, ePackage)) {
				synchronized (INSTALLED) {
					INSTALLED.put(used, this);
				}
				install(used, problems);
			}
		}
		return problems;
	}

	private void installTree(EPackage ePackage, List<String> problems) {
		install(ePackage, problems);
		for (EPackage subpackage : ePackage.getESubpackages()) {
			installTree(subpackage, problems);
		}
	}

	private static boolean isWithin(EPackage ePackage, EPackage outer) {
		for (EPackage p = ePackage; p != null; p = p.getESuperPackage()) {
			if (p == outer) {
				return true;
			}
		}
		return false;
	}

	/** The packages this behavior registers anything for. */
	private Set<EPackage> packages() {
		Set<EPackage> packages = new LinkedHashSet<>();
		for (Set<EStructuralFeature> features : List.of(derived.keySet(), reactions.keySet(), initials.keySet(),
				editable.keySet(), choices.keySet())) {
			features.forEach(feature -> packages.add(feature.getEContainingClass().getEPackage()));
		}
		operations.keySet().forEach(operation -> packages.add(operation.getEContainingClass().getEPackage()));
		conversions.keySet().forEach(type -> packages.add(type.getEPackage()));
		return packages;
	}

	private void install(EPackage ePackage, List<String> problems) {
		for (Map.Entry<EStructuralFeature, Derived> entry : derived.entrySet()) {
			EStructuralFeature feature = entry.getKey();
			if (feature.getEContainingClass().getEPackage() != ePackage) {
				continue;
			}
			if (isGenerated(feature)) {
				if (!declaresDelegate(feature)) {
					problems.add(name(feature) + " is computed by its generated code, so its function has no effect:"
							+ " declare the setting delegate " + DELEGATE_URI + " in the Ecore and regenerate");
					continue;
				}
				BehaviorDelegates.register(feature, this);
			} else {
				BehaviorDelegates.register(feature, this);
				BehaviorDelegates.installDirectly(feature);
			}
		}
		for (EOperation operation : operations.keySet()) {
			if (operation.getEContainingClass().getEPackage() != ePackage) {
				continue;
			}
			if (operation.getEContainingClass().getInstanceClassName() != null) {
				if (!declaresDelegate(operation)) {
					problems.add(name(operation) + " is implemented by its generated code, so its function has no"
							+ " effect: declare the invocation delegate " + DELEGATE_URI
							+ " in the Ecore and regenerate");
					continue;
				}
				BehaviorDelegates.register(operation, this);
			} else {
				BehaviorDelegates.register(operation, this);
				BehaviorDelegates.installDirectly(operation);
			}
		}
		for (EClassifier classifier : ePackage.getEClassifiers()) {
			if (classifier instanceof EDataType type && !(type instanceof EEnum)) {
				Conversion conversion = conversions.get(type);
				if (conversion != null) {
					BehaviorDelegates.installConversion(type, conversion);
				} else {
					BehaviorDelegates.removeConversion(type);
				}
			}
		}
	}

	/** Whether any class of a package or its subpackages has a derived feature with a function here. */
	public boolean declaresAny(EPackage ePackage) {
		for (EStructuralFeature feature : derived.keySet()) {
			for (EPackage p = feature.getEContainingClass().getEPackage(); p != null; p = p.getESuperPackage()) {
				if (p == ePackage) {
					return true;
				}
			}
		}
		return false;
	}

	/** Whether a feature belongs to generated code: its class has a Java class of its own. */
	static boolean isGenerated(EStructuralFeature feature) {
		return feature.getEContainingClass().getInstanceClassName() != null;
	}

	/** Whether a feature's Ecore declares this behavior's setting delegate. */
	static boolean declaresDelegate(EStructuralFeature feature) {
		EPackage ePackage = feature.getEContainingClass().getEPackage();
		return feature.getEAnnotation(DELEGATE_URI) != null
				&& EcoreUtil.getSettingDelegates(ePackage).contains(DELEGATE_URI);
	}

	/** Whether an operation's Ecore declares this behavior's invocation delegate. */
	static boolean declaresDelegate(EOperation operation) {
		EPackage ePackage = operation.getEContainingClass().getEPackage();
		return operation.getEAnnotation(DELEGATE_URI) != null
				&& EcoreUtil.getInvocationDelegates(ePackage).contains(DELEGATE_URI);
	}

	/** The value an installed delegate gives: the function's result, as EMF expects it. */
	Object value(EObject object, EStructuralFeature feature) {
		Object value = compute(object, feature);
		if (feature.isMany() && value != null && !(value instanceof Collection<?>)) {
			throw new IllegalStateException("The function for " + name(feature) + " must return a collection");
		}
		return value;
	}

	static String name(EStructuralFeature feature) {
		EClassifier owner = feature.getEContainingClass();
		return (owner == null ? "?" : owner.getName()) + "." + feature.getName();
	}

	static String name(EOperation operation) {
		EClassifier owner = operation.getEContainingClass();
		return (owner == null ? "?" : owner.getName()) + "." + operation.getName() + "()";
	}

	/** @param assign sets the value, or {@code null} if it can only be read */
	private record Derived(Function<? super EObject, ?> compute, List<ModelPath> paths,
			BiConsumer<? super EObject, Object> assign) {
	}
}

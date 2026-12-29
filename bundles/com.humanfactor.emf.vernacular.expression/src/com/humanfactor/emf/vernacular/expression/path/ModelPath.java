/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.expression.path;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;

/**
 * A path from an object to values it depends on, such as {@code author.name}
 * or {@code ^.status}. Label templates, {@code dependsOn} and everything that
 * refreshes when the model changes use the same paths.
 * <ul>
 * <li>A step that names a feature follows it. Every such step but the last is a
 * reference, and the path goes on from each of its values, so
 * {@code books.pages} reaches the pages of every book.</li>
 * <li>{@code ^} steps to the object's container. It is checked against every
 * class that can contain the object, worked out from the model's containment
 * references: if they don't all have the next feature, the path names the class
 * it means, as in {@code ^(Library).name}, and that step is then followed only
 * when the container is a {@code Library}.</li>
 * <li>{@code ~item} steps to the objects that refer to the object with a
 * reference that has no opposite: from a book, the loans whose {@code item} it
 * is. If more than one class has such a reference, the path names the one it
 * means, as in {@code ~item(Loan)}. It finds what is loaded; see
 * {@link IncomingReferences}.</li>
 * <li>A step followed by {@code *} is followed any number of times, including
 * none: {@code parent*.name} reaches the object's own name, its parent's, its
 * grandparent's, and so on, and {@code ^*.name} reaches the names of the object
 * and all the objects that contain it.</li>
 * </ul>
 * Paths are checked against the model when they are read, so a mistake fails
 * early with a message naming the feature or class.
 *
 * @param steps the steps, in order from the object
 */
public record ModelPath(List<Step> steps) {

	/** One step of a path. */
	public sealed interface Step permits FeatureStep, ContainerStep, IncomingStep {

		/** Whether the step is followed any number of times, including none. */
		boolean repeated();

		/**
		 * Whether the step can reach more than one object or value from one
		 * object.
		 */
		boolean isMany();

		/**
		 * The class of the objects the step reaches, or {@code null} if it
		 * reaches values, or containers of any class.
		 */
		EClass reached();
	}

	/**
	 * A step that follows a feature.
	 *
	 * @param feature  the feature followed, or for the last step, watched
	 * @param repeated whether the reference is followed any number of times
	 */
	public record FeatureStep(EStructuralFeature feature, boolean repeated) implements Step {

		@Override
		public boolean isMany() {
			return repeated || feature.isMany();
		}

		@Override
		public EClass reached() {
			return feature instanceof EReference reference ? reference.getEReferenceType() : null;
		}

		@Override
		public String toString() {
			return feature.getName() + (repeated ? "*" : "");
		}
	}

	/**
	 * A step to the object's container, {@code ^}.
	 *
	 * @param type     the class the container must be, or {@code null} for any
	 *                 container
	 * @param repeated whether the step is followed any number of times, to every
	 *                 object that contains the object, directly or not
	 */
	public record ContainerStep(EClass type, boolean repeated) implements Step {

		/** Returns whether the step goes on to the container. */
		public boolean accepts(EObject container) {
			return container != null && (type == null || type.isInstance(container));
		}

		@Override
		public boolean isMany() {
			return repeated;
		}

		@Override
		public EClass reached() {
			return type;
		}

		@Override
		public String toString() {
			return "^" + (type == null ? "" : "(" + type.getName() + ")") + (repeated ? "*" : "");
		}
	}

	/**
	 * A step to the objects that refer to the object, {@code ~item}: from a book,
	 * the loans whose {@code item} it is. They come in no particular order.
	 *
	 * @param reference the reference they refer to it with, which has no opposite
	 * @param type      the class they must be, or {@code null} for any that has
	 *                  the reference
	 * @param repeated  whether the step is followed any number of times
	 * @see IncomingReferences
	 */
	public record IncomingStep(EReference reference, EClass type, boolean repeated) implements Step {

		/** Returns whether the step goes on to an object that refers to this one. */
		public boolean accepts(EObject source) {
			return type == null || type.isInstance(source);
		}

		@Override
		public boolean isMany() {
			return true;
		}

		@Override
		public EClass reached() {
			return type == null ? reference.getEContainingClass() : type;
		}

		@Override
		public String toString() {
			return "~" + reference.getName() + (type == null ? "" : "(" + type.getName() + ")") + (repeated ? "*" : "");
		}
	}

	/** Whether a name in a list of features, such as a table's columns, is a path rather than a feature's name. */
	public static boolean isPath(String name) {
		String text = name.strip();
		return text.indexOf('.') >= 0 || text.startsWith("^") || text.startsWith("~");
	}

	public ModelPath {
		steps = List.copyOf(steps);
		if (steps.isEmpty()) {
			throw new IllegalArgumentException("A path needs a step");
		}
	}

	/**
	 * Reads one path, such as {@code author.name} or {@code ^(Library).name},
	 * from objects of a class.
	 *
	 * @throws IllegalArgumentException with a message that names the problem, if
	 *                                  a step names no feature of the class it
	 *                                  starts from, a step but the last is not a
	 *                                  reference, a repeated reference leads to a
	 *                                  class without it, a container step reaches
	 *                                  no class, or the classes it reaches don't
	 *                                  all have the next feature
	 */
	public static ModelPath parse(EClass eClass, String text) {
		return new Parser(eClass, text).parse();
	}

	/**
	 * Reads paths separated by commas, such as {@code "first, last"}.
	 *
	 * @throws IllegalArgumentException if there is no path, or one is wrong; the
	 *                                  message starts with the path, as in
	 *                                  {@code In 'first.length', ...}
	 */
	public static List<ModelPath> parseList(EClass eClass, String spec) {
		List<ModelPath> paths = new ArrayList<>();
		for (String text : spec.split(",")) {
			text = text.strip();
			if (!text.isEmpty()) {
				try {
					paths.add(parse(eClass, text));
				} catch (IllegalArgumentException e) {
					throw new IllegalArgumentException("In '" + text + "', " + e.getMessage(), e);
				}
			}
		}
		if (paths.isEmpty()) {
			throw new IllegalArgumentException("No paths in '" + spec + "'");
		}
		return List.copyOf(paths);
	}

	/**
	 * Returns the classes the step after these can start from, such as Library
	 * after {@code ^} from a book: what the last step reaches, or nothing if that
	 * is a value.
	 *
	 * @throws IllegalArgumentException as {@link #parse} does
	 */
	public static Set<EClass> classesAfter(EClass eClass, String steps) {
		Parser parser = new Parser(eClass, steps);
		parser.parse();
		return Collections.unmodifiableSet(parser.current);
	}

	/** Returns the classes that can contain an object of any of these, which {@code ^} reaches. */
	public static Set<EClass> containersOf(Set<EClass> classes) {
		return Collections.unmodifiableSet(Containers.of(classes));
	}

	/** Returns the references that {@code ~} can follow back from an object of all of these classes. */
	public static List<EReference> incomingOf(Set<EClass> classes) {
		return Incoming.to(classes);
	}

	/** Returns the last step. */
	public Step last() {
		return steps.get(steps.size() - 1);
	}

	/**
	 * Returns whether the path reaches at most one value from an object, so
	 * that every step but the last reaches one object at most.
	 */
	public boolean isSingleBeforeLast() {
		for (int i = 0; i < steps.size() - 1; i++) {
			if (steps.get(i).isMany()) {
				return false;
			}
		}
		return true;
	}

	/**
	 * Follows the path from an object as the model is now, and returns what it
	 * reaches: the values of the last feature (a many-valued feature's values one
	 * by one), or the objects a last container step reaches, each once.
	 */
	public List<Object> reach(EObject object) {
		Set<Object> current = new LinkedHashSet<>(List.of(object));
		for (Step step : steps) {
			Set<Object> next = new LinkedHashSet<>();
			Set<EObject> seen = Collections.newSetFromMap(new IdentityHashMap<>());
			for (Object value : current) {
				if (value instanceof EObject from) {
					follow(step, from, next, seen);
				}
			}
			current = next;
		}
		return new ArrayList<>(current);
	}

	/**
	 * Adds what one step reaches from one object: the values of a feature (a
	 * many-valued feature's values one by one), the container, or the objects that
	 * refer to it. A repeated step
	 * adds the object itself too, then what it reaches again from each object it
	 * reached, once each.
	 *
	 * @param seen the objects a repeated step has already started from
	 */
	public static void follow(Step step, EObject from, Collection<Object> into, Set<EObject> seen) {
		if (step instanceof ContainerStep container) {
			if (!container.repeated()) {
				if (container.accepts(from.eContainer())) {
					into.add(from.eContainer());
				}
				return;
			}
			for (EObject object = from; object != null && seen.add(object); object = object.eContainer()) {
				if (container.type() == null || container.type().isInstance(object)) {
					into.add(object);
				}
			}
			return;
		}
		if (step instanceof IncomingStep incoming) {
			if (incoming.repeated()) {
				if (!seen.add(from)) {
					return;
				}
				into.add(from);
			}
			for (EObject source : IncomingReferences.to(from, incoming.reference())) {
				if (incoming.accepts(source)) {
					if (incoming.repeated()) {
						follow(step, source, into, seen);
					} else {
						into.add(source);
					}
				}
			}
			return;
		}
		FeatureStep featureStep = (FeatureStep) step;
		if (featureStep.repeated()) {
			if (!seen.add(from)) {
				return;
			}
			into.add(from);
		}
		if (!from.eClass().getEAllStructuralFeatures().contains(featureStep.feature())) {
			return; // reached through a subclass's reference, or an object of another class
		}
		Object value;
		try {
			value = KnownValues.get(from, featureStep.feature());
		} catch (RuntimeException e) {
			return;
		}
		Collection<?> values = value instanceof Collection<?> many ? many : value == null ? List.of() : List.of(value);
		for (Object element : values) {
			if (!featureStep.repeated()) {
				into.add(element);
			} else if (element instanceof EObject next) {
				follow(step, next, into, seen);
			}
		}
	}

	@Override
	public String toString() {
		return steps.stream().map(Step::toString).collect(Collectors.joining("."));
	}

	private static final class Parser {

		private final EClass start;
		private final String text;
		/** The classes the next step starts from; empty after an attribute. */
		private Set<EClass> current;

		Parser(EClass start, String text) {
			this.start = start;
			this.text = text;
		}

		ModelPath parse() {
			List<Step> steps = new ArrayList<>();
			current = new LinkedHashSet<>(List.of(start));
			String previous = null;
			String[] names = text.split("\\.", -1);
			for (String raw : names) {
				String name = raw.strip();
				if (current.isEmpty()) {
					throw new IllegalArgumentException("'" + previous
							+ "' is not a reference to an object, so '." + name + "' cannot follow it");
				}
				boolean repeated = name.endsWith("*");
				if (repeated) {
					name = name.substring(0, name.length() - 1).strip();
				}
				if (name.startsWith("^")) {
					ContainerStep step = container(name, repeated, current);
					steps.add(step);
					current = step.type() != null ? new LinkedHashSet<>(List.of(step.type()))
							: repeated ? withAncestors(current) : Containers.of(current);
				} else if (name.startsWith("~")) {
					IncomingStep step = Incoming.step(name, repeated, current);
					steps.add(step);
					current = new LinkedHashSet<>(List.of(step.reached()));
				} else {
					FeatureStep step = feature(name, repeated, current);
					steps.add(step);
					current = step.feature() instanceof EReference reference
							? new LinkedHashSet<>(List.of(reference.getEReferenceType()))
							: Set.of();
				}
				previous = raw.strip();
			}
			return new ModelPath(steps);
		}

		private FeatureStep feature(String name, boolean repeated, Set<EClass> from) {
			if (name.isEmpty()) {
				throw new IllegalArgumentException("a step is empty");
			}
			EStructuralFeature feature = null;
			for (EClass eClass : from) {
				EStructuralFeature found = eClass.getEStructuralFeature(name);
				if (found == null) {
					throw new IllegalArgumentException(from.size() == 1 ? eClass.getName() + " has no feature '" + name + "'"
							: missing(name, from));
				}
				if (feature != null && feature != found) {
					throw new IllegalArgumentException(missing(name, from));
				}
				feature = found;
			}
			if (repeated && !(feature instanceof EReference reference
					&& reference.getEReferenceType().getEAllStructuralFeatures().contains(reference))) {
				throw new IllegalArgumentException("'" + name + "*' repeats a reference, but " + name
						+ " is not a reference that its own values have");
			}
			return new FeatureStep(feature, repeated);
		}

		private String missing(String name, Set<EClass> from) {
			return "the classes reached here (" + names(from) + ") don't all have the same feature '" + name
					+ "'; name the one you mean, as in ^(" + from.iterator().next().getName() + ")." + name;
		}

		private ContainerStep container(String name, boolean repeated, Set<EClass> from) {
			String rest = name.substring(1).strip();
			Set<EClass> containers = repeated ? withAncestors(from) : Containers.of(from);
			if (!repeated && containers.isEmpty()) {
				throw new IllegalArgumentException(names(from) + (from.size() == 1 ? " is" : " are")
						+ " never contained, so '^' reaches nothing");
			}
			if (rest.isEmpty()) {
				return new ContainerStep(null, repeated);
			}
			if (!rest.startsWith("(") || !rest.endsWith(")")) {
				throw new IllegalArgumentException("'^" + rest + "' should be '^' or '^(Class)'");
			}
			String className = rest.substring(1, rest.length() - 1).strip();
			for (EClass container : containers) {
				if (container.getName().equals(className)) {
					return new ContainerStep(container, repeated);
				}
			}
			for (EClass container : Containers.of(from, true)) {
				if (container.getName().equals(className)) {
					return new ContainerStep(container, repeated); // it holds only some subclasses
				}
			}
			throw new IllegalArgumentException("no " + className + " can contain " + names(from)
					+ "; what can is " + names(containers));
		}

		private static Set<EClass> withAncestors(Set<EClass> from) {
			Set<EClass> all = new LinkedHashSet<>(from);
			Set<EClass> next = from;
			while (!next.isEmpty()) {
				Set<EClass> containers = Containers.of(next);
				containers.removeAll(all);
				all.addAll(containers);
				next = containers;
			}
			return all;
		}

		private static String names(Set<EClass> classes) {
			return classes.stream().map(EClass::getName).collect(Collectors.joining(", "));
		}
	}
}

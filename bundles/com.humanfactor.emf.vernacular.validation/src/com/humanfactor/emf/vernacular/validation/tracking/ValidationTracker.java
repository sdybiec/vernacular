/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.validation.tracking;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Function;
import java.util.function.Predicate;

import org.eclipse.emf.common.notify.Notification;
import org.eclipse.emf.common.notify.Notifier;
import org.eclipse.emf.common.util.BasicDiagnostic;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.ResourceSet;
import org.eclipse.emf.ecore.util.EContentAdapter;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.ecore.util.InternalEList;

import com.humanfactor.emf.vernacular.expression.dependency.ChangeBatches;
import com.humanfactor.emf.vernacular.expression.dependency.Dependencies;
import com.humanfactor.emf.vernacular.expression.path.ModelPath;
import com.humanfactor.emf.vernacular.validation.RuleDiagnostic;

/**
 * Keeps the validation state of a model current as it changes.
 * <p>
 * For every object under the tracked roots, the tracker holds the object's own
 * {@link #getDiagnostic(EObject) diagnostic} and the
 * {@link #getSeverity(EObject) worst severity} found in the object and
 * everything it contains. The second is what tree viewers show as icon
 * overlays: a folder shows an error when anything inside it has one.
 * <p>
 * After each change the tracker revalidates only what the change can affect:
 * the changed object, its container (whose rules often compare siblings, such
 * as unique names), any objects added, and the objects whose rules read what
 * changed along their {@linkplain #setPaths paths}. Severity changes then travel up the
 * containment tree and stop as soon as an ancestor's severity is unchanged.
 * <p>
 * Wrap a compound change in {@link #runDeferred(Runnable)} to validate each
 * affected object once, after the whole change.
 * <p>
 * The tracker itself resolves no proxies, but rules, and the paths they read,
 * may. It is not thread-safe: use it from the
 * thread that changes the model, normally the UI thread.
 */
public final class ValidationTracker {

	private static final class Node {
		/** What the validator found, and what checks of the whole model did. */
		Diagnostic own = Diagnostic.OK_INSTANCE;
		List<RuleDiagnostic> fromModel = List.of();
		/** Both. */
		Diagnostic diagnostic = Diagnostic.OK_INSTANCE;
		int severity = Diagnostic.OK;
		/** Watches what the object's rules read beyond it, or {@code null}. */
		Dependencies.Watch watch;

		Diagnostic combined() {
			if (fromModel.isEmpty()) {
				return own;
			}
			boolean ok = own.getSeverity() == Diagnostic.OK;
			RuleDiagnostic first = fromModel.get(0);
			BasicDiagnostic all = new BasicDiagnostic(first.getSource(), 0, ok ? first.getMessage() : own.getMessage(),
					new Object[] { first.getObject() });
			if (!ok) {
				if (own.getChildren().isEmpty()) {
					all.add(own);
				} else {
					own.getChildren().forEach(all::add);
				}
			}
			fromModel.forEach(all::add);
			return all;
		}
	}

	private final Function<EObject, Diagnostic> validator;
	private final Map<EObject, Node> nodes = new IdentityHashMap<>();
	private final Set<Notifier> roots = Collections.newSetFromMap(new IdentityHashMap<>());
	private final List<ValidationListener> listeners = new CopyOnWriteArrayList<>();
	private final ContentListener contentListener = new ContentListener();
	private final Set<EObject> pending = Collections.newSetFromMap(new java.util.LinkedHashMap<>());
	private Function<Notification, Collection<EObject>> dependents = ValidationTracker::containerOfNotifier;
	private Function<EObject, List<RuleDiagnostic>> modelCheck;
	private Function<EClass, List<ModelPath>> paths = eClass -> List.of();
	private Predicate<EClass> comparedAcross = eClass -> false;
	/** Whether a class that {@link #comparedAcross} names was tracked, so a change concerns every root. */
	private boolean across;
	private final Dependencies dependencies = new Dependencies();
	/** The objects to validate at the end of the batch of changes, for what changed along their paths. */
	private final Set<EObject> stale = Collections.newSetFromMap(new java.util.LinkedHashMap<>());
	/** By root, the objects its last whole-model check reported problems on. */
	private final Map<EObject, List<EObject>> reported = new IdentityHashMap<>();
	private int deferDepth;

	/**
	 * Creates a tracker.
	 *
	 * @param validator checks one object, without its contents, for example
	 *                  {@code vernacularValidator::validate}
	 */
	public ValidationTracker(Function<EObject, Diagnostic> validator) {
		this.validator = Objects.requireNonNull(validator, "validator");
	}

	/**
	 * Starts tracking an object, resource or resource set, and validates
	 * everything in it.
	 */
	public void track(Notifier root) {
		Objects.requireNonNull(root, "root");
		if (!roots.add(root)) {
			return;
		}
		root.eAdapters().add(contentListener);
		addSubtrees(topObjects(root));
	}

	/**
	 * Stops tracking a root and forgets the validation state of everything in it.
	 * Listeners hear the problems go away.
	 */
	public void untrack(Notifier root) {
		if (!roots.remove(root)) {
			return;
		}
		root.eAdapters().remove(contentListener);
		for (EObject top : topObjects(root)) {
			removeSubtree(top);
		}
		if (roots.isEmpty()) {
			// What left the model without a notification, as when a shared model moves to another branch.
			for (EObject left : List.copyOf(nodes.keySet())) {
				remove(left);
			}
		}
	}

	/**
	 * Returns an object's own problems, or {@link Diagnostic#OK_INSTANCE} if it
	 * has none or is not tracked.
	 */
	public Diagnostic getDiagnostic(EObject object) {
		Node node = nodes.get(object);
		return node == null ? Diagnostic.OK_INSTANCE : node.diagnostic;
	}

	/**
	 * Returns the worst severity of an object and everything it contains:
	 * {@link Diagnostic#OK}, {@link Diagnostic#INFO}, {@link Diagnostic#WARNING}
	 * or {@link Diagnostic#ERROR}.
	 */
	public int getSeverity(EObject object) {
		Node node = nodes.get(object);
		return node == null ? Diagnostic.OK : node.severity;
	}

	/**
	 * Returns whether an object is under a tracked root.
	 */
	public boolean isTracked(EObject object) {
		return nodes.containsKey(object);
	}

	/**
	 * Returns the objects that currently have problems of their own, in no
	 * particular order.
	 */
	public List<EObject> getObjectsWithProblems() {
		List<EObject> result = new ArrayList<>();
		nodes.forEach((object, node) -> {
			if (node.diagnostic.getSeverity() != Diagnostic.OK) {
				result.add(object);
			}
		});
		return result;
	}

	public void addListener(ValidationListener listener) {
		listeners.add(Objects.requireNonNull(listener, "listener"));
	}

	public void removeListener(ValidationListener listener) {
		listeners.remove(listener);
	}

	/**
	 * Sets which other objects to revalidate when an object's attributes or
	 * non-containment references change. By default that is the object's
	 * container, so rules on the container that compare its children (such as
	 * unique names) stay current.
	 */
	public void setDependents(Function<Notification, Collection<EObject>> dependents) {
		this.dependents = Objects.requireNonNull(dependents, "dependents");
	}

	/**
	 * Sets a check of whole models, normally
	 * {@code vernacularValidator::checkModel}. After each change it runs once on
	 * the changed model's root, and its problems are added to those of the
	 * objects they are about. Set it before tracking anything.
	 */
	public void setModelCheck(Function<EObject, List<RuleDiagnostic>> modelCheck) {
		this.modelCheck = modelCheck;
	}

	/**
	 * Sets which classes make the {@linkplain #setModelCheck checks of whole
	 * models} compare one root's objects with another's, normally
	 * {@code vernacularValidator::comparesAcrossDocument}. Once such an object is
	 * tracked, every root is checked after a change under any of them. Set it
	 * before tracking anything.
	 */
	public void setComparedAcross(Predicate<EClass> comparedAcross) {
		this.comparedAcross = Objects.requireNonNull(comparedAcross, "comparedAcross");
	}

	/**
	 * Sets the paths that the rules for a class read beyond the object, normally
	 * {@code vernacularValidator::getPaths}. An object is
	 * validated again when anything along them changes, once for each
	 * {@linkplain ChangeBatches batch} of changes. Set it before tracking
	 * anything.
	 */
	public void setPaths(Function<EClass, List<ModelPath>> paths) {
		this.paths = Objects.requireNonNull(paths, "paths");
	}

	/**
	 * Runs a compound change, such as an EMF command, and validates each
	 * affected object once at the end. Calls may nest.
	 */
	public void runDeferred(Runnable change) {
		beginChanges();
		try {
			change.run();
		} finally {
			endChanges();
		}
	}

	/**
	 * Begins a compound change whose end is elsewhere, such as in a command
	 * stack's listener; {@link #runDeferred(Runnable)} is simpler where it fits.
	 * Each call needs one to {@link #endChanges()}.
	 */
	public void beginChanges() {
		deferDepth++;
	}

	/** Ends a compound change; at the end of the outermost, validates what it affected. */
	public void endChanges() {
		if (deferDepth == 0) {
			throw new IllegalStateException("No change was begun");
		}
		deferDepth--;
		if (deferDepth == 0 && !pending.isEmpty()) {
			List<EObject> batch = new ArrayList<>(pending);
			pending.clear();
			validate(batch);
		}
	}

	/**
	 * Revalidates objects now, for example after a change the tracker cannot
	 * see, such as a rule's configuration.
	 */
	public void revalidate(Collection<? extends EObject> objects) {
		request(new ArrayList<>(objects));
	}

	/**
	 * Revalidates everything under the tracked roots.
	 */
	public void revalidateAll() {
		request(new ArrayList<>(nodes.keySet()));
	}

	// ---------------------------------------------------------------- changes

	private void handle(Notification notification) {
		if (notification.isTouch() || notification.getEventType() == Notification.REMOVING_ADAPTER
				|| notification.getEventType() == Notification.RESOLVE) {
			return;
		}
		Object notifier = notification.getNotifier();
		if (notifier instanceof EObject object) {
			if (!nodes.containsKey(object)) {
				return;
			}
			Object feature = notification.getFeature();
			if (feature instanceof EReference reference && reference.isContainment()) {
				for (Object removed : oldValues(notification)) {
					if (removed instanceof EObject child && !isAttached(child)) {
						removeSubtree(child);
					}
				}
				List<EObject> added = new ArrayList<>();
				for (Object value : newValues(notification)) {
					if (value instanceof EObject child && isAttached(child)) {
						added.add(child);
					}
				}
				addSubtrees(added);
				request(List.of(object));
			} else if (feature instanceof EReference reference && reference.isContainer()) {
				// The container's own notification covers moves in and out of it.
				return;
			} else {
				List<EObject> affected = new ArrayList<>();
				affected.add(object);
				Collection<EObject> more = dependents.apply(notification);
				if (more != null) {
					affected.addAll(more);
				}
				request(affected);
			}
		} else if (notifier instanceof Resource resource
				&& notification.getFeatureID(Resource.class) == Resource.RESOURCE__CONTENTS) {
			for (Object removed : oldValues(notification)) {
				if (removed instanceof EObject root && !isAttached(root)) {
					removeSubtree(root);
				}
			}
			List<EObject> added = new ArrayList<>();
			for (Object value : newValues(notification)) {
				if (value instanceof EObject root && isAttached(root)) {
					added.add(root);
				}
			}
			addSubtrees(added);
		} else if (notifier instanceof ResourceSet
				&& notification.getFeatureID(ResourceSet.class) == ResourceSet.RESOURCE_SET__RESOURCES) {
			for (Object removed : oldValues(notification)) {
				if (removed instanceof Resource resource) {
					for (EObject root : resource.getContents()) {
						if (!isAttached(root)) {
							removeSubtree(root);
						}
					}
				}
			}
			List<EObject> added = new ArrayList<>();
			for (Object value : newValues(notification)) {
				if (value instanceof Resource resource) {
					added.addAll(resource.getContents());
				}
			}
			addSubtrees(added);
		}
	}

	private static List<?> oldValues(Notification notification) {
		return switch (notification.getEventType()) {
		case Notification.REMOVE, Notification.SET, Notification.UNSET -> single(notification.getOldValue());
		case Notification.REMOVE_MANY -> asList(notification.getOldValue());
		default -> List.of();
		};
	}

	private static List<?> newValues(Notification notification) {
		return switch (notification.getEventType()) {
		case Notification.ADD, Notification.SET -> single(notification.getNewValue());
		case Notification.ADD_MANY -> asList(notification.getNewValue());
		default -> List.of();
		};
	}

	private static List<?> single(Object value) {
		return value == null ? List.of() : List.of(value);
	}

	private static List<?> asList(Object value) {
		return value instanceof List<?> list ? list : List.of();
	}

	private static Collection<EObject> containerOfNotifier(Notification notification) {
		if (notification.getNotifier() instanceof EObject object && object.eContainer() != null) {
			return List.of(object.eContainer());
		}
		return List.of();
	}

	// --------------------------------------------------------------- the tree

	/**
	 * Returns whether an object is currently inside a tracked root. An object
	 * moved from one tracked place to another stays attached, so its state is
	 * kept rather than dropped and rebuilt.
	 */
	private boolean isAttached(EObject object) {
		EObject top = EcoreUtil.getRootContainer(object);
		if (roots.contains(top)) {
			return true;
		}
		Resource resource = top.eResource();
		if (resource == null) {
			return false;
		}
		if (roots.contains(resource)) {
			return true;
		}
		ResourceSet resourceSet = resource.getResourceSet();
		return resourceSet != null && roots.contains(resourceSet);
	}

	private void addSubtrees(Collection<EObject> tops) {
		List<EObject> added = new ArrayList<>();
		for (EObject top : tops) {
			if (modelCheck != null && nodes.containsKey(top)) {
				// Moved here, so its model is another one now.
				added.add(top);
			}
			for (Iterator<EObject> it = EcoreUtil.getAllContents(List.of(top), false); it.hasNext();) {
				EObject object = it.next();
				if (!nodes.containsKey(object)) {
					nodes.put(object, new Node());
					added.add(object);
				}
			}
		}
		for (EObject object : added) {
			watch(object);
		}
		request(added);
	}

	/** Has an object validated again when what its rules read beyond it changes. */
	private void watch(EObject object) {
		Node node = nodes.get(object);
		if (node == null || node.watch != null) {
			return;
		}
		across |= comparedAcross.test(object.eClass());
		List<ModelPath> read = paths.apply(object.eClass());
		if (!read.isEmpty()) {
			node.watch = dependencies.watch(object, read, () -> changedElsewhere(object));
		}
	}

	private void changedElsewhere(EObject object) {
		if (deferDepth > 0) {
			pending.add(object);
			return;
		}
		// One change can reach many objects, which are validated together.
		stale.add(object);
		ChangeBatches.of(object).update(this, () -> {
			List<EObject> batch = new ArrayList<>(stale);
			stale.clear();
			request(batch);
		});
	}

	private void removeSubtree(EObject top) {
		reported.remove(top);
		List<EObject> removed = new ArrayList<>();
		for (Iterator<EObject> it = EcoreUtil.getAllContents(List.of(top), false); it.hasNext();) {
			EObject object = it.next();
			if (remove(object)) {
				removed.add(object);
			}
		}
		if (!removed.isEmpty()) {
			EObject parent = top.eContainer();
			if (parent != null && nodes.containsKey(parent)) {
				updateSeverities(List.of(parent));
			}
		}
	}

	/** Forgets one object, and returns whether it was tracked. */
	private boolean remove(EObject object) {
		Node node = nodes.remove(object);
		if (node == null) {
			return false;
		}
		pending.remove(object);
		stale.remove(object);
		if (node.watch != null) {
			node.watch.stop();
		}
		if (node.diagnostic.getSeverity() != Diagnostic.OK) {
			fireDiagnosticChanged(object, node.diagnostic, Diagnostic.OK_INSTANCE);
		}
		if (node.severity != Diagnostic.OK) {
			fireSeverityChanged(object, node.severity, Diagnostic.OK);
		}
		return true;
	}

	private void request(List<EObject> objects) {
		if (objects.isEmpty()) {
			return;
		}
		if (deferDepth > 0) {
			pending.addAll(objects);
		} else {
			validate(objects);
		}
	}

	private void validate(List<EObject> objects) {
		Set<EObject> affected = Collections.newSetFromMap(new IdentityHashMap<>());
		List<EObject> ordered = new ArrayList<>(objects.size());
		for (EObject object : objects) {
			Node node = nodes.get(object);
			if (node == null || !affected.add(object)) {
				continue;
			}
			ordered.add(object);
			Diagnostic result = validator.apply(object);
			node.own = result == null || result.getSeverity() == Diagnostic.OK ? Diagnostic.OK_INSTANCE : result;
		}
		for (EObject object : checkModels(List.copyOf(ordered))) {
			if (affected.add(object)) {
				ordered.add(object);
			}
		}
		List<EObject> validated = new ArrayList<>(ordered.size());
		for (EObject object : ordered) {
			Node node = nodes.get(object);
			if (node == null) {
				continue;
			}
			Diagnostic newDiagnostic = node.combined();
			Diagnostic oldDiagnostic = node.diagnostic;
			node.diagnostic = newDiagnostic;
			if (!Diagnostics.same(oldDiagnostic, newDiagnostic)) {
				fireDiagnosticChanged(object, oldDiagnostic, newDiagnostic);
			}
			validated.add(object);
		}
		updateSeverities(validated);
	}

	/**
	 * Runs the checks of whole models on the models of the changed objects, and
	 * returns the objects whose problems from them are, or were, not none.
	 */
	private List<EObject> checkModels(List<EObject> changed) {
		if (modelCheck == null) {
			return List.of();
		}
		Map<EObject, List<RuleDiagnostic>> found = new IdentityHashMap<>();
		for (EObject object : changed) {
			EObject root = trackedRoot(object);
			if (!found.containsKey(root)) {
				found.put(root, modelCheck.apply(root));
			}
		}
		if (across) {
			for (Notifier tracked : roots) {
				for (EObject top : topObjects(tracked)) {
					if (nodes.containsKey(top) && trackedRoot(top) == top && !found.containsKey(top)) {
						found.put(top, modelCheck.apply(top));
					}
				}
			}
		}
		List<EObject> affected = new ArrayList<>();
		Set<EObject> checked = Collections.newSetFromMap(new IdentityHashMap<>());
		checked.addAll(found.keySet());
		for (EObject root : reported.keySet()) {
			// A root that something now contains is checked with its new root.
			if (trackedRoot(root) != root) {
				checked.add(root);
			}
		}
		for (EObject root : checked) {
			for (EObject object : reported.containsKey(root) ? reported.remove(root) : List.<EObject>of()) {
				Node node = nodes.get(object);
				if (node != null) {
					node.fromModel = List.of();
					affected.add(object);
				}
			}
		}
		found.forEach((root, problems) -> {
			Set<EObject> objects = Collections.newSetFromMap(new IdentityHashMap<>());
			for (RuleDiagnostic problem : problems) {
				// A problem about something that isn't tracked is still the model's.
				EObject object = nodes.containsKey(problem.getObject()) ? problem.getObject() : root;
				Node node = nodes.get(object);
				List<RuleDiagnostic> all = new ArrayList<>(node.fromModel);
				all.add(problem);
				node.fromModel = all;
				objects.add(object);
			}
			affected.addAll(objects);
			if (!objects.isEmpty()) {
				reported.put(root, List.copyOf(objects));
			}
		});
		return affected;
	}

	/** The highest tracked container of a tracked object, or the object itself. */
	private EObject trackedRoot(EObject object) {
		EObject root = object;
		while (root.eContainer() != null && nodes.containsKey(root.eContainer())) {
			root = root.eContainer();
		}
		return root;
	}

	/**
	 * Recomputes the worst severity of the given objects and their ancestors,
	 * deepest first, so each is computed once from up-to-date children.
	 */
	private void updateSeverities(Collection<EObject> changed) {
		Map<EObject, Integer> depths = new IdentityHashMap<>();
		for (EObject object : changed) {
			EObject current = object;
			while (current != null && nodes.containsKey(current) && !depths.containsKey(current)) {
				depths.put(current, depth(current));
				current = current.eContainer();
			}
		}
		List<EObject> ordered = new ArrayList<>(depths.keySet());
		ordered.sort((a, b) -> Integer.compare(depths.get(b), depths.get(a)));
		for (EObject object : ordered) {
			Node node = nodes.get(object);
			int severity = node.diagnostic.getSeverity();
			for (Iterator<?> it = contents(object); it.hasNext() && severity < Diagnostic.ERROR;) {
				Node child = nodes.get(it.next());
				if (child != null) {
					severity = Math.max(severity, child.severity);
				}
			}
			severity = Math.min(severity, Diagnostic.ERROR);
			if (severity != node.severity) {
				int old = node.severity;
				node.severity = severity;
				fireSeverityChanged(object, old, severity);
			}
		}
	}

	private static Iterator<?> contents(EObject object) {
		List<EObject> contents = object.eContents();
		return contents instanceof InternalEList<?> internal ? internal.basicIterator() : contents.iterator();
	}

	private static int depth(EObject object) {
		int depth = 0;
		for (EObject current = object.eContainer(); current != null; current = current.eContainer()) {
			depth++;
		}
		return depth;
	}

	private static List<EObject> topObjects(Notifier root) {
		if (root instanceof EObject object) {
			return List.of(object);
		}
		if (root instanceof Resource resource) {
			return new ArrayList<>(resource.getContents());
		}
		if (root instanceof ResourceSet resourceSet) {
			List<EObject> result = new ArrayList<>();
			for (Resource resource : resourceSet.getResources()) {
				result.addAll(resource.getContents());
			}
			return result;
		}
		throw new IllegalArgumentException("Cannot track " + root.getClass().getName());
	}

	private void fireDiagnosticChanged(EObject object, Diagnostic oldDiagnostic, Diagnostic newDiagnostic) {
		for (ValidationListener listener : listeners) {
			listener.diagnosticChanged(object, oldDiagnostic, newDiagnostic);
		}
	}

	private void fireSeverityChanged(EObject object, int oldSeverity, int newSeverity) {
		for (ValidationListener listener : listeners) {
			listener.severityChanged(object, oldSeverity, newSeverity);
		}
	}

	/**
	 * Follows the containment tree and reports changes to the tracker.
	 */
	private final class ContentListener extends EContentAdapter {
		@Override
		protected boolean resolve() {
			return false;
		}

		@Override
		public void notifyChanged(Notification notification) {
			super.notifyChanged(notification);
			handle(notification);
		}
	}

	/** Compares diagnostics by content, so unchanged results raise no events. */
	static final class Diagnostics {
		private Diagnostics() {
		}

		static boolean same(Diagnostic a, Diagnostic b) {
			if (a == b) {
				return true;
			}
			if (a.getSeverity() != b.getSeverity() || !Objects.equals(a.getMessage(), b.getMessage())
					|| !Objects.equals(a.getSource(), b.getSource()) || a.getCode() != b.getCode()) {
				return false;
			}
			List<Diagnostic> ac = a.getChildren();
			List<Diagnostic> bc = b.getChildren();
			if (ac.size() != bc.size()) {
				return false;
			}
			for (int i = 0; i < ac.size(); i++) {
				if (!same(ac.get(i), bc.get(i))) {
					return false;
				}
			}
			return true;
		}
	}

}

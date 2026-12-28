/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.expression.dependency;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

import org.eclipse.emf.common.notify.Notification;
import org.eclipse.emf.common.notify.impl.AdapterImpl;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.util.EcoreUtil;
import com.humanfactor.emf.vernacular.expression.path.IncomingReferences;
import com.humanfactor.emf.vernacular.expression.path.ModelPath;
import com.humanfactor.emf.vernacular.expression.path.ModelPath.ContainerStep;
import com.humanfactor.emf.vernacular.expression.path.ModelPath.FeatureStep;
import com.humanfactor.emf.vernacular.expression.path.ModelPath.IncomingStep;
import com.humanfactor.emf.vernacular.expression.path.ModelPath.Step;

/**
 * Watches what an object's value depends on, as {@link ModelPath}s from the
 * object say, and calls back when any of it changes.
 * <p>
 * For each {@link #watch watch}, every object on the paths is watched for the
 * features that lead on from it: a feature step watches that feature, and a
 * {@code ^} step watches the containment feature that holds the object, so a
 * move is noticed. When one of them changes, the call back waits until the
 * {@link ChangeBatches batch} the change belongs to ends; then the paths are
 * followed again, since they may now reach other objects, and the call back
 * runs once, however many of the watched values changed.
 * <p>
 * An object in no container, because it was deleted or is new, says when it
 * gets one only if its class has a reference to its container. Without one, a
 * {@code ^} path that ends there is followed again at the end of the first
 * batch in which it has one. Where no batches are installed either, call
 * {@link Watch#update()} before relying on the watch again, such as when the
 * object is shown.
 * <p>
 * Call {@link Watch#stop()} on a watch, or {@link #dispose()} on all of them,
 * to stop.
 */
public final class Dependencies {

	private final Map<EObject, Watcher> watchers = new IdentityHashMap<>();
	private final Set<Watch> watches = new LinkedHashSet<>();

	/**
	 * Watches what the paths from an owner reach, and runs the call back when
	 * any of it changes.
	 */
	public Watch watch(EObject owner, List<ModelPath> paths, Runnable changed) {
		Watch watch = new Watch(owner, List.copyOf(paths), changed);
		watches.add(watch);
		watch.rewatch(ChangeBatches.of(owner));
		return watch;
	}

	/** Stops every watch. */
	public void dispose() {
		for (Watch watch : new ArrayList<>(watches)) {
			watch.stop();
		}
	}

	/** Whether anything is watched: for tests. */
	public boolean isWatching() {
		return !watches.isEmpty() || !watchers.isEmpty();
	}

	/** What one owner's paths reach, and what to do when it changes. */
	public final class Watch {
		private final EObject owner;
		private final List<ModelPath> paths;
		private final Runnable changed;
		private final Set<Target> watching = new HashSet<>();
		/** Where the watched references to objects are looked up. */
		private final Map<Target, IncomingReferences> lookedUp = new HashMap<>();
		private final Consumer<EObject> referred = this::fire;
		private boolean stopped;
		/** The objects with no container that the paths' {@code ^} steps ended at. */
		private final Set<EObject> tops = Collections.newSetFromMap(new IdentityHashMap<>());
		/** Those of them that were in no model, so that nothing said what refers to what is in them. */
		private final Set<EObject> unplaced = Collections.newSetFromMap(new IdentityHashMap<>());
		/** The batches that look at those objects when they end. */
		private ChangeBatches waitingIn;

		private Watch(EObject owner, List<ModelPath> paths, Runnable changed) {
			this.owner = owner;
			this.paths = paths;
			this.changed = changed;
		}

		public EObject getOwner() {
			return owner;
		}

		/** Stops watching. */
		public void stop() {
			if (stopped) {
				return;
			}
			stopped = true;
			watches.remove(this);
			waitIn(null, Set.of());
			for (Target target : watching) {
				unwatch(target);
			}
			watching.clear();
		}

		/** A watched value changed: follows the paths again and calls back, when the batch ends. */
		private void fire(EObject changedObject) {
			// A change to an object just removed from the model belongs to the owner's batch.
			ChangeBatches batches = ChangeBatches.of(changedObject);
			if (!batches.isInstalled()) {
				batches = ChangeBatches.of(owner);
			}
			addTo(batches);
		}

		/** Has the paths followed again and the call back run, once, when the batch ends. */
		void addTo(ChangeBatches batches) {
			batches.update(this, () -> {
				if (!stopped) {
					rewatch(batches);
					changed.run();
				}
			});
		}

		/** Whether an object that a path ended at, for want of a container, has one now. */
		boolean isOutOfDate() {
			if (tops.isEmpty()) {
				return false; // nearly always, and asked for every value of a long list
			}
			for (EObject top : tops) {
				if (isPlaced(top)) {
					return true;
				}
			}
			return false;
		}

		/**
		 * Whether every path was followed to its end, so that the call back runs
		 * whenever what they reach changes. It may not where one ended at an object
		 * for want of a container: then {@link #update()} is needed.
		 */
		public boolean isComplete() {
			return !stopped && tops.isEmpty();
		}

		/**
		 * Follows the paths again if an object they ended at, for want of a
		 * container, has one now. It doesn't call back.
		 *
		 * @return whether it did, so what the paths reach may have changed unnoticed
		 */
		public boolean update() {
			if (stopped || !isOutOfDate()) {
				return false;
			}
			rewatch(ChangeBatches.of(owner));
			return true;
		}

		/** Whether a top object has a container now, or is in a model where one was missed. */
		boolean isPlaced(EObject top) {
			return top.eContainer() != null || unplaced.contains(top) && IncomingReferences.of(top) != null;
		}

		/** Has batches look at the paths' top objects from now on, instead of at the ones before. */
		private void waitIn(ChangeBatches batches, Set<EObject> newTops) {
			if (waitingIn != null) {
				tops.forEach(top -> waitingIn.removeTop(top, this));
			}
			tops.clear();
			tops.addAll(newTops);
			waitingIn = batches;
			if (batches != null) {
				tops.forEach(top -> batches.addTop(top, this));
			}
		}

		/** Follows the paths again, watching what they reach now. */
		void rewatch(ChangeBatches batches) {
			Set<Target> reached = new HashSet<>();
			Set<EObject> newTops = Collections.newSetFromMap(new IdentityHashMap<>());
			unplaced.clear();
			for (ModelPath path : paths) {
				walk(path.steps(), 0, owner, reached, newTops, new HashSet<>());
			}
			// A change to a deleted object finds no batches, but those it was deleted in may put it back.
			waitIn(batches.isInstalled() ? batches : waitingIn, newTops);
			for (Target gone : new ArrayList<>(watching)) {
				if (!reached.contains(gone)) {
					watching.remove(gone);
					unwatch(gone);
				}
			}
			for (Target target : reached) {
				if (watching.add(target)) {
					if (target.incoming()) {
						IncomingReferences references = IncomingReferences.of(target.object());
						references.addListener(target.object(), (EReference) target.feature(), referred);
						lookedUp.put(target, references);
						continue;
					}
					watchers.computeIfAbsent(target.object(), object -> {
						Watcher watcher = new Watcher();
						object.eAdapters().add(watcher);
						return watcher;
					}).add(target.feature(), this);
				}
			}
		}

		private void unwatch(Target target) {
			IncomingReferences references = lookedUp.remove(target);
			if (references != null) {
				references.removeListener(target.object(), (EReference) target.feature(), referred);
				return;
			}
			Watcher watcher = watchers.get(target.object());
			if (watcher != null && watcher.remove(target.feature(), this)) {
				watchers.remove(target.object());
				target.object().eAdapters().remove(watcher);
			}
		}

		private void walk(List<Step> steps, int index, EObject object, Set<Target> reached, Set<EObject> newTops,
				Set<Visit> visited) {
			if (index == steps.size() || !visited.add(new Visit(object, index))) {
				return;
			}
			Step step = steps.get(index);
			if (step instanceof ContainerStep container) {
				EObject parent = object.eContainer();
				if (parent != null) {
					// Moving the object out of its container changes what '^' reaches.
					reached.add(new Target(parent, object.eContainmentFeature()));
				} else {
					newTops.add(object);
					for (EReference reference : object.eClass().getEAllReferences()) {
						if (reference.isContainer()) {
							reached.add(new Target(object, reference));
						}
					}
				}
				if (container.repeated()) {
					if (container.type() == null || container.type().isInstance(object)) {
						walk(steps, index + 1, object, reached, newTops, visited);
					}
					if (parent != null) {
						walk(steps, index, parent, reached, newTops, visited);
					}
				} else if (container.accepts(parent)) {
					walk(steps, index + 1, parent, reached, newTops, visited);
				}
				return;
			}
			if (step instanceof IncomingStep incoming) {
				if (IncomingReferences.of(object) != null) {
					reached.add(new Target(object, incoming.reference(), true));
				} else {
					// Nothing says what refers to it until it is in a model.
					EObject root = EcoreUtil.getRootContainer(object);
					newTops.add(root);
					unplaced.add(root);
				}
				if (step.repeated()) {
					walk(steps, index + 1, object, reached, newTops, visited);
				}
				for (EObject source : IncomingReferences.to(object, incoming.reference())) {
					if (incoming.accepts(source)) {
						walk(steps, step.repeated() ? index : index + 1, source, reached, newTops, visited);
					}
				}
				return;
			}
			EStructuralFeature feature = ((FeatureStep) step).feature();
			if (!object.eClass().getEAllStructuralFeatures().contains(feature)) {
				return; // reached through a subclass's reference, or an object of another class
			}
			reached.add(new Target(object, feature));
			if (step.repeated()) {
				walk(steps, index + 1, object, reached, newTops, visited);
			}
			for (EObject next : values(object, feature)) {
				walk(steps, step.repeated() ? index : index + 1, next, reached, newTops, visited);
			}
		}
	}

	private static List<EObject> values(EObject object, EStructuralFeature feature) {
		Object value;
		try {
			value = object.eGet(feature);
		} catch (RuntimeException e) {
			return List.of();
		}
		List<EObject> objects = new ArrayList<>();
		if (value instanceof EObject eObject) {
			objects.add(eObject);
		} else if (value instanceof Collection<?> values) {
			for (Object element : values) {
				if (element instanceof EObject eObject) {
					objects.add(eObject);
				}
			}
		}
		return objects;
	}

	/** A feature of an object, or, if incoming, that others refer to the object with it. */
	private record Target(EObject object, EStructuralFeature feature, boolean incoming) {

		Target(EObject object, EStructuralFeature feature) {
			this(object, feature, false);
		}

		@Override
		public boolean equals(Object other) {
			return other instanceof Target target && target.object == object && target.feature == feature
					&& target.incoming == incoming;
		}

		@Override
		public int hashCode() {
			return System.identityHashCode(object) * 31 + System.identityHashCode(feature);
		}
	}

	private record Visit(EObject object, int index) {
		@Override
		public boolean equals(Object other) {
			return other instanceof Visit visit && visit.object == object && visit.index == index;
		}

		@Override
		public int hashCode() {
			return System.identityHashCode(object) * 31 + index;
		}
	}

	/** Watches one object for the watches that depend on its features. */
	private static final class Watcher extends AdapterImpl {
		final Map<Object, Set<Watch>> byFeature = new IdentityHashMap<>();

		void add(EStructuralFeature feature, Watch watch) {
			byFeature.computeIfAbsent(feature, f -> new LinkedHashSet<>()).add(watch);
		}

		/** Returns whether nothing is watched any more. */
		boolean remove(EStructuralFeature feature, Watch watch) {
			Set<Watch> set = byFeature.get(feature);
			if (set != null && set.remove(watch) && set.isEmpty()) {
				byFeature.remove(feature);
			}
			return byFeature.isEmpty();
		}

		@Override
		public void notifyChanged(Notification notification) {
			if (notification.isTouch() || notification.getEventType() == Notification.REMOVING_ADAPTER) {
				return;
			}
			Set<Watch> dependents = byFeature.get(notification.getFeature());
			if (dependents != null && notification.getNotifier() instanceof EObject changed) {
				for (Watch watch : new ArrayList<>(dependents)) {
					watch.fire(changed);
				}
			}
		}

		@Override
		public boolean isAdapterForType(Object type) {
			return type == Dependencies.class;
		}
	}
}

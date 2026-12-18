/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit.dependency;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.eclipse.emf.common.notify.Notification;
import org.eclipse.emf.common.notify.impl.AdapterImpl;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import com.humanfactor.emf.vernacular.edit.path.ModelPath;
import com.humanfactor.emf.vernacular.edit.path.ModelPath.ContainerStep;
import com.humanfactor.emf.vernacular.edit.path.ModelPath.FeatureStep;
import com.humanfactor.emf.vernacular.edit.path.ModelPath.Step;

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
		watch.rewatch();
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
		private boolean stopped;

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
			batches.update(this, () -> {
				if (!stopped) {
					rewatch();
					changed.run();
				}
			});
		}

		/** Follows the paths again, watching what they reach now. */
		void rewatch() {
			Set<Target> reached = new HashSet<>();
			for (ModelPath path : paths) {
				walk(path.steps(), 0, owner, reached, new HashSet<>());
			}
			for (Target gone : new ArrayList<>(watching)) {
				if (!reached.contains(gone)) {
					watching.remove(gone);
					unwatch(gone);
				}
			}
			for (Target target : reached) {
				if (watching.add(target)) {
					watchers.computeIfAbsent(target.object(), object -> {
						Watcher watcher = new Watcher();
						object.eAdapters().add(watcher);
						return watcher;
					}).add(target.feature(), this);
				}
			}
		}

		private void unwatch(Target target) {
			Watcher watcher = watchers.get(target.object());
			if (watcher != null && watcher.remove(target.feature(), this)) {
				watchers.remove(target.object());
				target.object().eAdapters().remove(watcher);
			}
		}

		private void walk(List<Step> steps, int index, EObject object, Set<Target> reached, Set<Visit> visited) {
			if (index == steps.size() || !visited.add(new Visit(object, index))) {
				return;
			}
			Step step = steps.get(index);
			if (step instanceof ContainerStep container) {
				EObject parent = object.eContainer();
				if (parent != null) {
					// Moving the object out of its container changes what '^' reaches.
					reached.add(new Target(parent, object.eContainmentFeature()));
				}
				if (container.repeated()) {
					if (container.type() == null || container.type().isInstance(object)) {
						walk(steps, index + 1, object, reached, visited);
					}
					if (parent != null) {
						walk(steps, index, parent, reached, visited);
					}
				} else if (container.accepts(parent)) {
					walk(steps, index + 1, parent, reached, visited);
				}
				return;
			}
			EStructuralFeature feature = ((FeatureStep) step).feature();
			if (!object.eClass().getEAllStructuralFeatures().contains(feature)) {
				return; // reached through a subclass's reference, or an object of another class
			}
			reached.add(new Target(object, feature));
			if (step.repeated()) {
				walk(steps, index + 1, object, reached, visited);
			}
			for (EObject next : values(object, feature)) {
				walk(steps, step.repeated() ? index : index + 1, next, reached, visited);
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

	private record Target(EObject object, EStructuralFeature feature) {
		@Override
		public boolean equals(Object other) {
			return other instanceof Target target && target.object == object && target.feature == feature;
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

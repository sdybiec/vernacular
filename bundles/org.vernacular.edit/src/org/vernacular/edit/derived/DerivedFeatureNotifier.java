/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.vernacular.edit.derived;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.eclipse.emf.common.notify.Notification;
import org.eclipse.emf.common.notify.Notifier;
import org.eclipse.emf.common.notify.impl.AdapterImpl;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.InternalEObject;
import org.eclipse.emf.ecore.impl.ENotificationImpl;
import org.eclipse.emf.ecore.util.EContentAdapter;
import org.vernacular.edit.path.ModelPath;
import org.vernacular.edit.path.ModelPath.ContainerStep;
import org.vernacular.edit.path.ModelPath.FeatureStep;
import org.vernacular.edit.path.ModelPath.Step;

/**
 * Notifies changes to derived features of the objects below what it is attached
 * to, as {@link DerivedFeatures} declares what they are computed from.
 * <p>
 * For each such feature of each object, it watches every object on the
 * feature's paths. When one of the watched values changes, it follows the
 * paths again, since they may now reach other objects, and gets the feature's
 * value. If that differs from the value before, the object sends a
 * {@link Notification#SET} of the feature, from the old value to the new one,
 * as if it had been set; labels, tables and the property sheet then update as
 * they do for any other feature. A derived feature computed from another
 * derived feature follows it too.
 * <p>
 * Features computed from those changed are notified after them. Features
 * computed from each other in a cycle are recomputed a few times at most.
 * <p>
 * A value is compared with {@link Objects#equals}; a many-valued feature's
 * values are compared as lists, and notified as unmodifiable copies. A getter
 * that throws counts as {@code null}.
 * <p>
 * Objects added below the target are watched as they come, and those removed
 * are not watched any more. Remove the notifier from the target's adapters,
 * or call {@link #detach}, to stop.
 */
public class DerivedFeatureNotifier extends EContentAdapter {

	/** How often one derived feature is recomputed for one change, at most. */
	static final int MAX_ROUNDS = 8;

	private final DerivedFeatures features;
	private final Map<EObject, List<Tracker>> trackers = new IdentityHashMap<>();
	private final Map<EObject, Watcher> watchers = new IdentityHashMap<>();
	private Notifier root;
	private final Deque<Tracker> pending = new ArrayDeque<>();
	private boolean dispatching;

	DerivedFeatureNotifier(DerivedFeatures features) {
		this.features = features;
	}

	/** Stops watching everything. */
	public void detach() {
		if (root != null) {
			root.eAdapters().remove(this);
		}
	}

	/** The current value of an object's derived feature, as last computed, or {@code null} if it is not tracked. */
	public Object getValue(EObject object, EStructuralFeature feature) {
		List<Tracker> tracked = trackers.get(object);
		if (tracked != null) {
			for (Tracker tracker : tracked) {
				if (tracker.feature == feature) {
					return tracker.value;
				}
			}
		}
		return null;
	}

	/** Whether any object's feature is being tracked: for tests. */
	boolean isTracking() {
		return !trackers.isEmpty() || !watchers.isEmpty();
	}

	@Override
	public void setTarget(Notifier target) {
		if (root == null) {
			root = target;
		}
		super.setTarget(target);
		if (target instanceof EObject object) {
			track(object);
		}
	}

	@Override
	public void unsetTarget(Notifier target) {
		super.unsetTarget(target);
		if (target instanceof EObject object) {
			untrack(object);
		}
		if (target == root) {
			root = null;
			for (EObject object : new ArrayList<>(trackers.keySet())) {
				untrack(object);
			}
		}
	}

	private void track(EObject object) {
		if (trackers.containsKey(object)) {
			return;
		}
		List<Tracker> tracked = new ArrayList<>();
		for (EStructuralFeature feature : features.getDerivedFeatures(object.eClass())) {
			tracked.add(new Tracker(object, feature, features.getDependencies(feature)));
		}
		if (!tracked.isEmpty()) {
			trackers.put(object, tracked);
			tracked.forEach(Tracker::start);
		}
	}

	private void untrack(EObject object) {
		List<Tracker> tracked = trackers.remove(object);
		if (tracked != null) {
			tracked.forEach(Tracker::stop);
		}
	}

	/**
	 * Updates a tracker, after the change being notified has reached all its
	 * listeners: a derived feature computed from another is notified after it.
	 */
	private void schedule(Tracker tracker) {
		if (!pending.contains(tracker)) {
			pending.addLast(tracker);
		}
		if (dispatching) {
			return;
		}
		dispatching = true;
		Map<Tracker, Integer> runs = new IdentityHashMap<>();
		try {
			while (!pending.isEmpty()) {
				Tracker next = pending.removeFirst();
				// Features derived from each other in a cycle stop after a few rounds.
				if (runs.merge(next, 1, Integer::sum) <= MAX_ROUNDS) {
					next.changed();
				}
			}
		} finally {
			dispatching = false;
			pending.clear();
		}
	}

	/** One derived feature of one object: its last value, and what it watches. */
	private final class Tracker {
		final EObject owner;
		final EStructuralFeature feature;
		final List<ModelPath> paths;
		final Set<Watch> watching = new HashSet<>();
		Object value;
		boolean updating;

		Tracker(EObject owner, EStructuralFeature feature, List<ModelPath> paths) {
			this.owner = owner;
			this.feature = feature;
			this.paths = paths;
		}

		void start() {
			value = compute();
			rewatch();
		}

		void stop() {
			for (Watch watch : watching) {
				Watcher watcher = watchers.get(watch.object());
				if (watcher != null && watcher.remove(watch.feature(), this)) {
					watchers.remove(watch.object());
					watch.object().eAdapters().remove(watcher);
				}
			}
			watching.clear();
		}

		/** A watched value changed. */
		void changed() {
			if (updating) {
				return; // its own notification, through a getter's side effects
			}
			updating = true;
			try {
				rewatch();
				Object old = value;
				value = compute();
				if (!Objects.equals(old, value) && !owner.eAdapters().isEmpty()) {
					owner.eNotify(new ENotificationImpl((InternalEObject) owner, Notification.SET, feature, old, value));
				}
			} finally {
				updating = false;
			}
		}

		private Object compute() {
			try {
				Object current = owner.eGet(feature);
				return current instanceof Collection<?> values ? List.copyOf(values) : current;
			} catch (RuntimeException e) {
				return null;
			}
		}

		/** Follows the paths again, watching what they reach now. */
		private void rewatch() {
			Set<Watch> reached = new HashSet<>();
			for (ModelPath path : paths) {
				walk(path.steps(), 0, owner, reached, new HashSet<>());
			}
			for (Watch gone : new ArrayList<>(watching)) {
				if (!reached.contains(gone)) {
					watching.remove(gone);
					Watcher watcher = watchers.get(gone.object());
					if (watcher != null && watcher.remove(gone.feature(), this)) {
						watchers.remove(gone.object());
						gone.object().eAdapters().remove(watcher);
					}
				}
			}
			for (Watch watch : reached) {
				if (watching.add(watch)) {
					watchers.computeIfAbsent(watch.object(), object -> {
						Watcher watcher = new Watcher();
						object.eAdapters().add(watcher);
						return watcher;
					}).add(watch.feature(), this);
				}
			}
		}

		private void walk(List<Step> steps, int index, EObject object, Set<Watch> reached, Set<Visit> visited) {
			if (index == steps.size() || !visited.add(new Visit(object, index))) {
				return;
			}
			Step step = steps.get(index);
			if (step instanceof ContainerStep container) {
				EObject parent = object.eContainer();
				if (parent != null) {
					// Moving the object out of its container changes what '^' reaches.
					reached.add(new Watch(parent, object.eContainmentFeature()));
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
			reached.add(new Watch(object, feature));
			if (step.repeated()) {
				walk(steps, index + 1, object, reached, visited);
			}
			for (EObject next : values(object, feature)) {
				walk(steps, step.repeated() ? index : index + 1, next, reached, visited);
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
	}

	private record Watch(EObject object, EStructuralFeature feature) {
		@Override
		public boolean equals(Object other) {
			return other instanceof Watch watch && watch.object == object && watch.feature == feature;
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

	/** Watches one object for the trackers that depend on its features. */
	private final class Watcher extends AdapterImpl {
		final Map<Object, Set<Tracker>> trackersByFeature = new HashMap<>();

		void add(EStructuralFeature feature, Tracker tracker) {
			trackersByFeature.computeIfAbsent(feature, f -> new LinkedHashSet<>()).add(tracker);
		}

		/** Returns whether nothing is watched any more. */
		boolean remove(EStructuralFeature feature, Tracker tracker) {
			Set<Tracker> set = trackersByFeature.get(feature);
			if (set != null && set.remove(tracker) && set.isEmpty()) {
				trackersByFeature.remove(feature);
			}
			return trackersByFeature.isEmpty();
		}

		@Override
		public void notifyChanged(Notification notification) {
			if (notification.isTouch() || notification.getEventType() == Notification.REMOVING_ADAPTER) {
				return;
			}
			Set<Tracker> dependents = trackersByFeature.get(notification.getFeature());
			if (dependents != null) {
				dependents.forEach(DerivedFeatureNotifier.this::schedule);
			}
		}
	}
}

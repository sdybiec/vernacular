/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit.derived;

import java.util.ArrayList;
import java.util.Collection;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.eclipse.emf.common.notify.Notification;
import org.eclipse.emf.common.notify.Notifier;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.InternalEObject;
import org.eclipse.emf.ecore.impl.ENotificationImpl;
import org.eclipse.emf.ecore.util.EContentAdapter;
import com.humanfactor.emf.vernacular.expression.dependency.ChangeBatches;
import com.humanfactor.emf.vernacular.expression.dependency.Dependencies;
import com.humanfactor.emf.vernacular.expression.path.ModelPath;

/**
 * Notifies changes to derived features of the objects below what it is attached
 * to, as {@link DerivedFeatures} declares what they are computed from.
 * <p>
 * For each such feature of each object, it watches every object on the
 * feature's paths with {@link Dependencies}. When the {@link ChangeBatches
 * batch} in which one of the watched values changed ends, it gets the
 * feature's value. If that differs from the value before the batch, the object
 * sends one {@link Notification#SET} of the feature, from the old value to the
 * new one, as if it had been set; labels, tables and the property sheet then
 * update as they do for any other feature. In a model document a batch is a
 * command, so a derived feature is notified once per command, with no values
 * in between. A derived feature computed from another derived feature follows
 * it too, and is notified after it.
 * <p>
 * Features computed from each other in a cycle are recomputed a few times at
 * most.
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

	private final DerivedFeatures features;
	private final Dependencies dependencies = new Dependencies();
	private final Map<EObject, List<Tracker>> trackers = new IdentityHashMap<>();
	private Notifier root;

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

	/**
	 * Gets every derived feature's value again, and notifies those that differ.
	 * For what they read that isn't in the model, such as today's date.
	 */
	public void recompute() {
		ChangeBatches batches = ChangeBatches.of(root);
		batches.run(() -> {
			for (List<Tracker> tracked : new ArrayList<>(trackers.values())) {
				tracked.forEach(Tracker::changed);
			}
		});
	}

	/** Whether any object's feature is being tracked: for tests. */
	boolean isTracking() {
		return !trackers.isEmpty() || dependencies.isWatching();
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
			dependencies.dispose();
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

	/** One derived feature of one object: its last value, and what it watches. */
	private final class Tracker {
		final EObject owner;
		final EStructuralFeature feature;
		final List<ModelPath> paths;
		Dependencies.Watch watch;
		Object value;
		boolean updating;

		Tracker(EObject owner, EStructuralFeature feature, List<ModelPath> paths) {
			this.owner = owner;
			this.feature = feature;
			this.paths = paths;
		}

		void start() {
			value = compute();
			watch = dependencies.watch(owner, paths, this::changed);
		}

		void stop() {
			if (watch != null) {
				watch.stop();
				watch = null;
			}
		}

		/** A watched value changed, and the batch it changed in has ended. */
		void changed() {
			if (updating) {
				return; // its own notification, through a getter's side effects
			}
			updating = true;
			try {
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
	}
}

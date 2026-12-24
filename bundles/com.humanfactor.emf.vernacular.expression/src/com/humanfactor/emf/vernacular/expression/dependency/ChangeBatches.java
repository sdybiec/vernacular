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
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.eclipse.emf.common.notify.Adapter;
import org.eclipse.emf.common.notify.Notifier;
import org.eclipse.emf.common.notify.impl.AdapterImpl;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.ResourceSet;

/**
 * Holds the updates that depend on changes to a model until the change that
 * caused them is over, then runs each of them once.
 * <p>
 * A batch is opened with {@link #begin()} and closed with {@link #end()};
 * batches nest, and only the outermost {@link #end()} runs the updates. A model
 * document opens one batch for each command it executes, undoes or redoes, so
 * a label or a derived feature is updated once per command, from its state
 * before the command to its state after, however many of the values it
 * depends on the command changed.
 * <p>
 * An update is given with a key, and an update whose key is already waiting is
 * not added again. Updates run in the order they were first added; one may add
 * others, which run in the same batch, after it. An update that keeps adding
 * itself again, through updates that depend on each other in a cycle, runs a
 * few times at most.
 * <p>
 * Install one on a resource set with {@link #install(ResourceSet)}. Changes to
 * objects outside a resource set with batches, and changes made while no batch
 * is open, run their updates at once, each change as a batch of its own.
 */
public final class ChangeBatches extends AdapterImpl {

	/** How often one update runs in one batch, at most. */
	static final int MAX_ROUNDS = 8;

	/** For changes that have no installed batches: each a batch of its own. */
	private static final ThreadLocal<ChangeBatches> UNBATCHED = ThreadLocal.withInitial(ChangeBatches::new);

	private final Map<Object, Runnable> pending = new LinkedHashMap<>();
	private final Map<Object, Integer> rounds = new HashMap<>();
	private final Set<Object> ran = new HashSet<>();
	/**
	 * The watches whose {@code ^} paths ended at an object with no container, by
	 * that object: it may get one, and need not say so itself.
	 */
	private final Map<EObject, Set<Dependencies.Watch>> tops = new IdentityHashMap<>();
	private int depth;
	private boolean running;

	/** Returns the resource set's batches, installing them if it has none. */
	public static ChangeBatches install(ResourceSet resourceSet) {
		ChangeBatches existing = find(resourceSet);
		if (existing != null) {
			return existing;
		}
		ChangeBatches batches = new ChangeBatches();
		resourceSet.eAdapters().add(batches);
		return batches;
	}

	/**
	 * Returns the batches for changes to an object: those installed on its
	 * resource set, or, where none are, ones that run updates at once.
	 */
	public static ChangeBatches of(Notifier notifier) {
		ResourceSet resourceSet = null;
		if (notifier instanceof EObject object) {
			Resource resource = object.eResource();
			resourceSet = resource == null ? null : resource.getResourceSet();
		} else if (notifier instanceof Resource resource) {
			resourceSet = resource.getResourceSet();
		} else if (notifier instanceof ResourceSet set) {
			resourceSet = set;
		}
		ChangeBatches installed = resourceSet == null ? null : find(resourceSet);
		return installed != null ? installed : UNBATCHED.get();
	}

	private static ChangeBatches find(ResourceSet resourceSet) {
		for (Adapter adapter : resourceSet.eAdapters()) {
			if (adapter instanceof ChangeBatches batches) {
				return batches;
			}
		}
		return null;
	}

	/** Opens a batch. */
	public void begin() {
		depth++;
	}

	/** Closes a batch; closing the outermost one runs the updates that wait. */
	public void end() {
		if (depth == 0) {
			throw new IllegalStateException("No batch is open");
		}
		if (--depth == 0 && !running) {
			runPending();
		}
	}

	/** Runs a change as one batch. */
	public void run(Runnable change) {
		begin();
		try {
			change.run();
		} finally {
			end();
		}
	}

	/** Whether these batches are installed on a resource set. */
	public boolean isInstalled() {
		return getTarget() != null;
	}

	/** Whether a batch is open, or its updates are running. */
	public boolean isOpen() {
		return depth > 0 || running;
	}

	/**
	 * Runs an update when the batch ends, unless one with the same key already
	 * waits. With no batch open, it runs at once, as a batch of its own.
	 */
	public void update(Object key, Runnable update) {
		if (rounds.getOrDefault(key, 0) >= MAX_ROUNDS) {
			return; // a cycle: it has run often enough in this batch
		}
		pending.putIfAbsent(key, update);
		if (!isOpen()) {
			runPending();
		}
	}

	/**
	 * Like {@link #update}, but does nothing if an update with the key has
	 * already run in this batch: for updates that only tell viewers to show
	 * what is there now.
	 */
	public void updateOnce(Object key, Runnable update) {
		if (!ran.contains(key)) {
			update(key, update);
		}
	}

	/** Has a watch updated at the end of the batch in which an object gets a container. */
	void addTop(EObject top, Dependencies.Watch watch) {
		tops.computeIfAbsent(top, object -> new LinkedHashSet<>()).add(watch);
	}

	void removeTop(EObject top, Dependencies.Watch watch) {
		Set<Dependencies.Watch> watches = tops.get(top);
		if (watches != null && watches.remove(watch) && watches.isEmpty()) {
			tops.remove(top);
		}
	}

	/** Adds the updates of watches whose top object has a container, or is in a model, now. */
	private void addAttached() {
		List<Dependencies.Watch> attached = new ArrayList<>();
		tops.forEach((top, watches) -> {
			if (watches.stream().anyMatch(watch -> watch.isPlaced(top))) {
				attached.addAll(watches);
			}
		});
		attached.forEach(watch -> watch.addTo(this));
	}

	private void runPending() {
		running = true;
		RuntimeException failure = null;
		try {
			while (true) {
				if (pending.isEmpty()) {
					addAttached();
				}
				if (pending.isEmpty()) {
					break;
				}
				Iterator<Map.Entry<Object, Runnable>> first = pending.entrySet().iterator();
				Map.Entry<Object, Runnable> next = first.next();
				first.remove();
				rounds.merge(next.getKey(), 1, Integer::sum);
				ran.add(next.getKey());
				try {
					next.getValue().run();
				} catch (RuntimeException e) {
					// The other updates still run; the first failure is thrown after them.
					if (failure == null) {
						failure = e;
					} else {
						failure.addSuppressed(e);
					}
				}
			}
		} finally {
			running = false;
			pending.clear();
			rounds.clear();
			ran.clear();
		}
		if (failure != null) {
			throw failure;
		}
	}

	/** The keys of the updates waiting: for tests. */
	List<Object> pendingKeys() {
		return new ArrayList<>(pending.keySet());
	}

	@Override
	public boolean isAdapterForType(Object type) {
		return type == ChangeBatches.class;
	}
}

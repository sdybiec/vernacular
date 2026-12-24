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
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

import org.eclipse.emf.common.notify.Adapter;
import org.eclipse.emf.common.notify.Notification;
import org.eclipse.emf.common.notify.Notifier;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.InternalEObject;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.ResourceSet;
import org.eclipse.emf.ecore.util.EContentAdapter;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.ecore.util.InternalEList;

/**
 * Which objects of a resource set refer to an object, for the {@code ~} steps
 * of {@link ModelPath}s. It keeps an index of each reference that a path
 * follows back, made when the first one does, and keeps it up to date; other
 * references cost nothing.
 * <p>
 * It covers the resources that are loaded, and loads no others: an object that
 * refers to another from a resource that isn't loaded is found once it is. It
 * goes through everything in those that are, which on a shared model, whose
 * objects are fetched as they are needed, fetches all of them.
 */
public final class IncomingReferences extends EContentAdapter {

	private final Map<EReference, Index> indexes = new HashMap<>();

	/** The adapter is on everything in it too, so its target is whichever came last. */
	private final ResourceSet resourceSet;

	private IncomingReferences(ResourceSet resourceSet) {
		this.resourceSet = resourceSet;
	}

	/** The index of the resource set an object is in, or {@code null} if it is in none. */
	public static IncomingReferences of(EObject object) {
		Resource resource = object.eResource();
		ResourceSet resourceSet = resource == null ? null : resource.getResourceSet();
		if (resourceSet == null) {
			return null;
		}
		synchronized (resourceSet) {
			for (Adapter adapter : resourceSet.eAdapters()) {
				if (adapter instanceof IncomingReferences found) {
					return found;
				}
			}
			IncomingReferences references = new IncomingReferences(resourceSet);
			resourceSet.eAdapters().add(references);
			return references;
		}
	}

	/**
	 * The objects that refer to one with a reference. For an object that is in no
	 * resource set, those in the same tree.
	 */
	public static Collection<EObject> to(EObject target, EReference reference) {
		IncomingReferences references = of(target);
		if (references != null) {
			return references.get(target, reference);
		}
		List<EObject> sources = new ArrayList<>();
		EObject root = EcoreUtil.getRootContainer(target);
		if (refersTo(root, reference, target)) {
			sources.add(root);
		}
		for (Iterator<EObject> all = EcoreUtil.getAllContents(root, false); all.hasNext();) {
			EObject source = all.next();
			if (refersTo(source, reference, target)) {
				sources.add(source);
			}
		}
		return sources;
	}

	private static boolean refersTo(EObject source, EReference reference, EObject target) {
		return values(source, reference).stream().anyMatch(value -> value == target);
	}

	private synchronized Collection<EObject> get(EObject target, EReference reference) {
		Set<EObject> sources = index(reference).sources.get(target);
		return sources == null ? List.of() : List.copyOf(sources);
	}

	/** Has a listener told, with the object, when what refers to it with a reference changes. */
	public synchronized void addListener(EObject target, EReference reference, Consumer<EObject> listener) {
		index(reference).listeners.computeIfAbsent(target, t -> new LinkedHashSet<>()).add(listener);
	}

	public synchronized void removeListener(EObject target, EReference reference, Consumer<EObject> listener) {
		Map<EObject, Set<Consumer<EObject>>> listeners = index(reference).listeners;
		Set<Consumer<EObject>> of = listeners.get(target);
		if (of != null && of.remove(listener) && of.isEmpty()) {
			listeners.remove(target);
		}
	}

	private Index index(EReference reference) {
		Index index = indexes.get(reference);
		if (index == null) {
			index = new Index(reference);
			indexes.put(reference, index);
			for (Resource resource : List.copyOf(resourceSet.getResources())) {
				for (Iterator<EObject> all = EcoreUtil.getAllContents(resource, false); all.hasNext();) {
					index.update(all.next());
				}
			}
		}
		return index;
	}

	/** Contents that aren't loaded stay so. */
	@Override
	protected boolean resolve() {
		return false;
	}

	@Override
	public void setTarget(Notifier target) {
		super.setTarget(target);
		if (target instanceof EObject source) {
			changed(index -> index.update(source));
		}
	}

	@Override
	public void unsetTarget(Notifier target) {
		super.unsetTarget(target);
		if (target instanceof EObject source) {
			changed(index -> index.remove(source));
		}
	}

	@Override
	public void notifyChanged(Notification notification) {
		super.notifyChanged(notification);
		if (notification.getEventType() == Notification.REMOVING_ADAPTER) {
			return;
		}
		if (notification.getNotifier() instanceof EObject source) {
			if (notification.getFeature() instanceof EReference reference && indexes.containsKey(reference)) {
				changed(index -> index.reference == reference ? index.update(source) : Set.of());
			}
		} else if (notification.getNotifier() instanceof Resource
				&& notification.getFeatureID(Resource.class) == Resource.RESOURCE__IS_LOADED
				|| notification.getNotifier() instanceof ResourceSet) {
			changed(Index::resolve);
		}
	}

	private interface Change {
		/** Makes the change, and returns the objects that others refer to or no longer refer to now. */
		Set<EObject> in(Index index);
	}

	/** Changes the indexes, then tells the listeners. */
	private void changed(Change change) {
		Map<EObject, Set<Consumer<EObject>>> told = new IdentityHashMap<>();
		synchronized (this) {
			for (Index index : indexes.values()) {
				for (EObject target : change.in(index)) {
					Set<Consumer<EObject>> listeners = index.listeners.get(target);
					if (listeners != null) {
						told.computeIfAbsent(target, t -> new LinkedHashSet<>()).addAll(listeners);
					}
				}
			}
		}
		told.forEach((target, listeners) -> listeners.forEach(listener -> listener.accept(target)));
	}

	/** The objects that one object refers to: proxies too, without resolving them. */
	private static Collection<?> values(EObject source, EReference reference) {
		if (!source.eClass().getEAllReferences().contains(reference)) {
			return List.of();
		}
		Object value = source.eGet(reference, false);
		return value instanceof InternalEList<?> list ? list.basicList()
				: value instanceof Collection<?> values ? values : value == null ? List.of() : List.of(value);
	}

	/** One reference, followed back. */
	private static final class Index {

		private final EReference reference;
		private final Map<EObject, Set<EObject>> sources = new IdentityHashMap<>();
		/** What each object referred to when it was last looked at. */
		private final Map<EObject, Set<EObject>> targets = new IdentityHashMap<>();
		/** The objects that refer to something that isn't loaded. */
		private final Set<EObject> unresolved = Collections.newSetFromMap(new IdentityHashMap<>());
		private final Map<EObject, Set<Consumer<EObject>>> listeners = new IdentityHashMap<>();

		Index(EReference reference) {
			this.reference = reference;
		}

		Set<EObject> update(EObject source) {
			Set<EObject> now = Collections.newSetFromMap(new IdentityHashMap<>());
			unresolved.remove(source);
			for (Object value : values(source, reference)) {
				EObject target = value instanceof EObject object ? loaded(object, source) : null;
				if (target != null) {
					now.add(target);
				} else {
					unresolved.add(source);
				}
			}
			return replace(source, now);
		}

		Set<EObject> remove(EObject source) {
			unresolved.remove(source);
			return replace(source, Set.of());
		}

		Set<EObject> resolve() {
			Set<EObject> changed = Collections.newSetFromMap(new IdentityHashMap<>());
			for (EObject source : List.copyOf(unresolved)) {
				changed.addAll(update(source));
			}
			return changed;
		}

		private Set<EObject> replace(EObject source, Set<EObject> now) {
			Set<EObject> before = now.isEmpty() ? targets.remove(source) : targets.put(source, now);
			Set<EObject> changed = Collections.newSetFromMap(new IdentityHashMap<>());
			if (before != null) {
				for (EObject target : before) {
					if (!now.contains(target)) {
						Set<EObject> of = sources.get(target);
						of.remove(source);
						if (of.isEmpty()) {
							sources.remove(target);
						}
						changed.add(target);
					}
				}
			}
			for (EObject target : now) {
				if (before == null || !before.contains(target)) {
					sources.computeIfAbsent(target, t -> new LinkedHashSet<>()).add(source);
					changed.add(target);
				}
			}
			return changed;
		}

		/** The object a reference's value stands for, or {@code null} if that isn't loaded. */
		private static EObject loaded(EObject value, EObject source) {
			if (!value.eIsProxy()) {
				return value;
			}
			URI uri = ((InternalEObject) value).eProxyURI();
			Resource from = source.eResource();
			ResourceSet resourceSet = from == null ? null : from.getResourceSet();
			if (uri == null || resourceSet == null || !uri.hasFragment()) {
				return null;
			}
			Resource resource = resourceSet.getResource(uri.trimFragment(), false);
			return resource == null || !resource.isLoaded() ? null : resource.getEObject(uri.fragment());
		}
	}
}

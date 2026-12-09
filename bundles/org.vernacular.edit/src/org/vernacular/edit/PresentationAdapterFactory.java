/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.vernacular.edit;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.eclipse.emf.common.notify.AdapterFactory;
import org.eclipse.emf.common.notify.Notification;
import org.eclipse.emf.common.notify.Notifier;
import org.eclipse.emf.common.notify.impl.AdapterImpl;
import org.eclipse.emf.common.notify.impl.NotificationImpl;
import org.eclipse.emf.common.util.Enumerator;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.edit.domain.AdapterFactoryEditingDomain;
import org.eclipse.emf.edit.provider.DecoratorAdapterFactory;
import org.eclipse.emf.edit.provider.IItemLabelProvider;
import org.eclipse.emf.edit.provider.IItemProviderDecorator;
import org.eclipse.emf.edit.provider.IViewerNotification;
import org.eclipse.emf.edit.provider.ViewerNotification;
import org.vernacular.edit.label.LabelTemplate;
import org.vernacular.edit.path.ModelPath;
import org.vernacular.edit.path.ModelPath.ContainerStep;
import org.vernacular.edit.path.ModelPath.FeatureStep;
import org.vernacular.edit.path.ModelPath.Step;

/**
 * Applies a {@link Presentation} to any EMF item providers by decorating
 * them: objects get their template labels, and viewers are told to refresh a
 * label when a value it shows changes, even through a reference.
 * <p>
 * Use it in place of the item providers' adapter factory in viewers:
 *
 * <pre>
 * AdapterFactory shown = new PresentationAdapterFactory(adapterFactory, Presentation.fromAnnotations());
 * viewer.setLabelProvider(new AdapterFactoryLabelProvider(shown));
 * </pre>
 */
public class PresentationAdapterFactory extends DecoratorAdapterFactory {

	private final Presentation presentation;
	private final List<FeatureGroup> groups = new ArrayList<>();
	private final Map<Notifier, Watcher> watchers = new IdentityHashMap<>();
	private final Map<EObject, List<Notifier>> watchedBy = new IdentityHashMap<>();
	/** For each object, the objects whose labels show its label. */
	private final Map<EObject, Set<EObject>> labelDependents = new IdentityHashMap<>();
	private final Map<EObject, List<EObject>> showsLabelsOf = new IdentityHashMap<>();
	private final Set<Object> cascading = java.util.Collections.newSetFromMap(new IdentityHashMap<>());
	private final Set<EObject> rendering = java.util.Collections.newSetFromMap(new IdentityHashMap<>());

	public PresentationAdapterFactory(AdapterFactory decoratedAdapterFactory, Presentation presentation) {
		super(decoratedAdapterFactory);
		this.presentation = presentation;
	}

	public Presentation getPresentation() {
		return presentation;
	}

	/** The item providers being decorated. */
	public AdapterFactory getDecoratedAdapterFactory() {
		return decoratedAdapterFactory;
	}

	/**
	 * Returns the group for an owner's reference, creating it if needed. The
	 * reference must be grouped or partitioned.
	 */
	public FeatureGroup getGroup(EObject owner, EReference reference) {
		for (org.eclipse.emf.common.notify.Adapter adapter : owner.eAdapters()) {
			if (adapter instanceof FeatureGroup group && group.getReference() == reference
					&& group.getAdapterFactory() == this) {
				return group;
			}
		}
		FeatureGroup group = new FeatureGroup(this, owner, reference);
		groups.add(group);
		return group;
	}

	/**
	 * Returns an object's tree children with grouped and partitioned
	 * references replaced by their nodes.
	 */
	List<Object> arrangeChildren(EObject owner, Collection<?> children) {
		List<EReference> references = presentation.getGroupedReferences(owner.eClass());
		if (references.isEmpty()) {
			return new ArrayList<>(children);
		}
		// Each arranged reference's nodes go where its first value was. One
		// with no values goes where it would be in feature order, so nodes
		// do not move about as values come and go.
		List<EReference> order = owner.eClass().getEAllContainments();
		Set<EReference> placed = new HashSet<>();
		List<Object> arranged = new ArrayList<>();
		for (Object child : children) {
			Object value = AdapterFactoryEditingDomain.unwrap(child);
			EReference reference = value instanceof EObject eObject && eObject.eContainer() == owner
					? eObject.eContainmentFeature()
					: null;
			if (reference != null) {
				placeBefore(owner, order.indexOf(reference), references, order, placed, arranged);
			}
			if (reference != null && references.contains(reference)) {
				if (placed.add(reference)) {
					arranged.addAll(nodes(owner, reference));
				}
			} else {
				arranged.add(child);
			}
		}
		placeBefore(owner, order.size(), references, order, placed, arranged);
		return arranged;
	}

	private void placeBefore(EObject owner, int position, List<EReference> references, List<EReference> order,
			Set<EReference> placed, List<Object> arranged) {
		for (EReference reference : references) {
			if (order.indexOf(reference) < position && placed.add(reference)) {
				arranged.addAll(nodes(owner, reference));
			}
		}
	}

	private List<Object> nodes(EObject owner, EReference reference) {
		FeatureGroup group = getGroup(owner, reference);
		return group.isShown() ? List.of(group) : group.getNodes();
	}

	/** Returns the tree parent of an object: its partition or group, if it has one. */
	Object arrangedParent(EObject object, Object parent) {
		EObject container = object.eContainer();
		EReference reference = object.eContainmentFeature();
		if (container != null && presentation.getGrouping(container.eClass(), reference) != null) {
			return getGroup(container, reference).parentOf(object);
		}
		return parent;
	}

	@Override
	protected IItemProviderDecorator createItemProviderDecorator(Object target, Object type) {
		return new PresentationItemProvider(this);
	}

	/**
	 * Returns the object's label: its template label if it has one, else the
	 * decorated item provider's text.
	 */
	public String getText(Object object) {
		if (object instanceof EObject eObject) {
			LabelTemplate template = presentation.getLabelTemplate(eObject.eClass());
			if (template != null && rendering.add(eObject)) {
				// A label that reaches itself through references uses the plain text the second time.
				try {
					watch(eObject, template);
					return template.render(eObject, this::valueText);
				} finally {
					rendering.remove(eObject);
				}
			}
		}
		Object provider = decoratedAdapterFactory.adapt(object, IItemLabelProvider.class);
		return provider instanceof IItemLabelProvider labels ? labels.getText(object) : String.valueOf(object);
	}

	/** Turns a value shown in a label into text. */
	protected String valueText(Object value) {
		if (value instanceof EObject eObject) {
			return getText(eObject);
		}
		if (value instanceof Enumerator enumerator) {
			return enumerator.getLiteral();
		}
		if (value instanceof Iterable<?> values) {
			List<String> texts = new ArrayList<>();
			for (Object element : values) {
				texts.add(valueText(element));
			}
			return String.join(", ", texts);
		}
		return String.valueOf(value);
	}

	@Override
	public void dispose() {
		for (FeatureGroup group : groups) {
			group.dispose();
		}
		groups.clear();
		for (Watcher watcher : watchers.values()) {
			watcher.notifier.eAdapters().remove(watcher);
		}
		watchers.clear();
		watchedBy.clear();
		labelDependents.clear();
		showsLabelsOf.clear();
		super.dispose();
	}

	/**
	 * Passes notifications on, and when an element's label changes, also
	 * updates the labels that show it.
	 */
	@Override
	public void fireNotifyChanged(Notification notification) {
		super.fireNotifyChanged(notification);
		if (notification instanceof IViewerNotification viewer && viewer.isLabelUpdate()
				&& viewer.getElement() instanceof EObject element) {
			Set<EObject> dependents = labelDependents.get(element);
			if (dependents != null && cascading.add(element)) {
				try {
					for (EObject dependent : new ArrayList<>(dependents)) {
						fireLabelUpdate(dependent);
					}
				} finally {
					cascading.remove(element);
				}
			}
		}
	}

	/** Tells viewers that an element's label may have changed. */
	protected void fireLabelUpdate(Object element) {
		Notification change = new NotificationImpl(Notification.SET, null, null) {
			@Override
			public Object getNotifier() {
				return element;
			}
		};
		fireNotifyChanged(new ViewerNotification(change, element, false, true));
	}

	// Label dependencies. For each labelled object, every object on its
	// template's paths is watched for the features that lead on.

	private void watch(EObject owner, LabelTemplate template) {
		unwatch(owner);
		List<Notifier> watched = new ArrayList<>();
		List<EObject> shown = new ArrayList<>();
		for (ModelPath path : template.getPaths()) {
			Object current = owner;
			for (Step step : path.steps()) {
				if (!(current instanceof EObject eObject)) {
					current = null;
					break;
				}
				if (step instanceof ContainerStep container) {
					EObject parent = eObject.eContainer();
					if (parent == null) {
						current = null;
						break;
					}
					// Moving the object out of its container changes what '^' reaches.
					watcher(parent).add(owner, eObject.eContainmentFeature());
					watched.add(parent);
					current = container.accepts(parent) ? parent : null;
				} else {
					EStructuralFeature feature = ((FeatureStep) step).feature();
					watcher(eObject).add(owner, feature);
					watched.add(eObject);
					current = eObject.eGet(feature);
				}
			}
			// The last value may be objects shown by their own labels.
			if (current instanceof EObject object) {
				shown.add(object);
			} else if (current instanceof Iterable<?> values) {
				for (Object value : values) {
					if (value instanceof EObject object) {
						shown.add(object);
					}
				}
			}
		}
		watchedBy.put(owner, watched);
		for (EObject object : shown) {
			labelDependents.computeIfAbsent(object, o -> new HashSet<>()).add(owner);
		}
		showsLabelsOf.put(owner, shown);
	}

	private void unwatch(EObject owner) {
		List<EObject> shown = showsLabelsOf.remove(owner);
		if (shown != null) {
			for (EObject object : shown) {
				Set<EObject> dependents = labelDependents.get(object);
				if (dependents != null && dependents.remove(owner) && dependents.isEmpty()) {
					labelDependents.remove(object);
				}
			}
		}
		List<Notifier> watched = watchedBy.remove(owner);
		if (watched != null) {
			for (Notifier notifier : watched) {
				Watcher watcher = watchers.get(notifier);
				if (watcher != null && watcher.remove(owner)) {
					watchers.remove(notifier);
					notifier.eAdapters().remove(watcher);
				}
			}
		}
	}

	private Watcher watcher(EObject notifier) {
		return watchers.computeIfAbsent(notifier, n -> {
			Watcher watcher = new Watcher(n);
			n.eAdapters().add(watcher);
			return watcher;
		});
	}

	private final class Watcher extends AdapterImpl {
		final Notifier notifier;
		/** Owner labels that depend on each feature of the watched object. */
		final Map<Object, Set<EObject>> owners = new IdentityHashMap<>();

		Watcher(Notifier notifier) {
			this.notifier = notifier;
		}

		void add(EObject owner, EStructuralFeature feature) {
			owners.computeIfAbsent(feature, f -> new HashSet<>()).add(owner);
		}

		/** Returns whether nothing is watched any more. */
		boolean remove(EObject owner) {
			owners.values().removeIf(set -> set.remove(owner) && set.isEmpty());
			return owners.isEmpty();
		}

		@Override
		public void notifyChanged(Notification notification) {
			if (notification.isTouch()) {
				return;
			}
			Set<EObject> affected = owners.get(notification.getFeature());
			if (affected == null) {
				return;
			}
			for (EObject owner : new ArrayList<>(affected)) {
				LabelTemplate template = presentation.getLabelTemplate(owner.eClass());
				if (template != null) {
					watch(owner, template);
				}
				fireLabelUpdate(owner);
			}
		}

		@Override
		public boolean isAdapterForType(Object type) {
			return type == PresentationAdapterFactory.class;
		}
	}
}

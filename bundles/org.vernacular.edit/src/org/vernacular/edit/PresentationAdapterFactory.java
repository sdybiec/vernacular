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
import org.eclipse.emf.common.notify.impl.NotificationImpl;
import org.eclipse.emf.common.util.Enumerator;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.edit.domain.AdapterFactoryEditingDomain;
import org.eclipse.emf.edit.provider.DecoratorAdapterFactory;
import org.eclipse.emf.edit.provider.IItemLabelProvider;
import org.eclipse.emf.edit.provider.IItemStyledLabelProvider;
import org.eclipse.emf.edit.provider.IItemProviderDecorator;
import org.eclipse.emf.edit.provider.IViewerNotification;
import org.eclipse.emf.edit.provider.StyledString;
import org.eclipse.emf.edit.provider.ViewerNotification;
import org.vernacular.edit.dependency.ChangeBatches;
import org.vernacular.edit.dependency.Dependencies;
import org.vernacular.edit.decorate.ComputedImage;
import org.vernacular.edit.decorate.DecoratedImage;
import org.vernacular.edit.decorate.Decoration;
import org.vernacular.edit.decorate.Decorator;
import org.vernacular.edit.label.ComputedText;
import org.vernacular.edit.path.ModelPath;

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
	private final Dependencies dependencies = new Dependencies();
	/** For each labelled object, what its template's paths reach. */
	private final Map<EObject, Dependencies.Watch> labelWatches = new IdentityHashMap<>();
	/** For each object with a computed icon or decorators, what their paths reach. */
	private final Map<EObject, Dependencies.Watch> imageWatches = new IdentityHashMap<>();
	/** For each object, the objects whose labels show its label. */
	private final Map<EObject, Set<EObject>> labelDependents = new IdentityHashMap<>();
	private final Map<EObject, List<EObject>> showsLabelsOf = new IdentityHashMap<>();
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

	/**
	 * Also adapts to styled labels and tooltips, which the decorated factory
	 * may not support itself.
	 */
	@Override
	public boolean isFactoryForType(Object type) {
		return isLabelExtension(type) || super.isFactoryForType(type);
	}

	@Override
	public Object adapt(Object target, Object type) {
		if (isLabelExtension(type)) {
			Object adapter = super.adapt(target, IItemLabelProvider.class);
			return ((Class<?>) type).isInstance(adapter) ? adapter : null;
		}
		return super.adapt(target, type);
	}

	/**
	 * Whether a type is one that Vernacular's decorators add to every item
	 * provider: {@link IItemStyledLabelProvider} or {@link IItemToolTipProvider}.
	 * Decorators that wrap these factories adapt to them through
	 * {@link IItemLabelProvider}.
	 */
	public static boolean isLabelExtension(Object type) {
		return type == IItemStyledLabelProvider.class || type == IItemToolTipProvider.class;
	}

	@Override
	protected IItemProviderDecorator createItemProviderDecorator(Object target, Object type) {
		return new PresentationItemProvider(this);
	}

	/**
	 * Returns the object's label: the label its {@link Presentation} computes,
	 * else the decorated item provider's text.
	 */
	public String getText(Object object) {
		StyledString label = computedLabel(object);
		if (label != null) {
			return label.getString();
		}
		Object provider = decoratedAdapterFactory.adapt(object, IItemLabelProvider.class);
		return provider instanceof IItemLabelProvider labels ? labels.getText(object) : String.valueOf(object);
	}

	/**
	 * Returns the object's label with its styles: the label its
	 * {@link Presentation} computes, else the decorated item provider's styled
	 * text.
	 */
	public StyledString getStyledText(Object object) {
		StyledString label = computedLabel(object);
		if (label != null) {
			return label;
		}
		Object provider = decoratedAdapterFactory.adapt(object, IItemStyledLabelProvider.class);
		if (provider instanceof IItemStyledLabelProvider styled) {
			Object text = styled.getStyledText(object);
			if (text instanceof StyledString styledString) {
				return styledString;
			}
		}
		return new StyledString(getText(object));
	}

	/**
	 * Returns the object's tooltip, from its {@link Presentation}, or
	 * {@code null} for none.
	 */
	public String getToolTipText(Object object) {
		if (object instanceof EObject eObject) {
			ComputedText tooltip = presentation.getTooltip(eObject.eClass());
			if (tooltip != null) {
				String text = tooltip.render(eObject, this::valueText);
				return text.isBlank() ? null : text;
			}
		}
		return null;
	}

	/**
	 * Returns the object's icon: the image its {@link Presentation} gives,
	 * else the decorated item provider's, with the decorations whose
	 * conditions hold drawn in its corners.
	 */
	public Object getImage(Object object) {
		Object image = null;
		if (object instanceof EObject eObject) {
			ComputedImage computed = presentation.getImage(eObject.eClass());
			List<Decorator> decorators = presentation.getDecorators(eObject.eClass());
			watchImage(eObject, computed, decorators);
			if (computed != null) {
				image = computed.imageOf(eObject);
			}
			if (image == null) {
				image = providerImage(object);
			}
			List<Decoration> decorations = new ArrayList<>();
			for (Decorator decorator : decorators) {
				Decoration decoration = decorator.apply(eObject);
				if (decoration != null) {
					decorations.add(decoration);
				}
			}
			return DecoratedImage.decorate(image, decorations);
		}
		return providerImage(object);
	}

	private Object providerImage(Object object) {
		Object provider = decoratedAdapterFactory.adapt(object, IItemLabelProvider.class);
		return provider instanceof IItemLabelProvider labels ? labels.getImage(object) : null;
	}

	private void watchImage(EObject owner, ComputedImage computed, List<Decorator> decorators) {
		if (imageWatches.containsKey(owner) || (computed == null && decorators.isEmpty())) {
			return;
		}
		List<ModelPath> paths = new ArrayList<>(computed == null ? List.of() : computed.paths());
		for (Decorator decorator : decorators) {
			paths.addAll(decorator.paths());
		}
		imageWatches.put(owner, dependencies.watch(owner, paths, () -> ChangeBatches.of(owner)
				.updateOnce(new LabelUpdate(this, owner), () -> fireLabelUpdate(owner))));
	}

	private StyledString computedLabel(Object object) {
		if (object instanceof EObject eObject) {
			ComputedText label = presentation.getLabel(eObject.eClass());
			if (label != null && rendering.add(eObject)) {
				// A label that reaches itself through references uses the plain text the second time.
				try {
					watch(eObject, label);
					return label.renderStyled(eObject, this::valueText);
				} finally {
					rendering.remove(eObject);
				}
			}
		}
		return null;
	}

	/** Turns a value shown in a label into text. */
	protected String valueText(Object value) {
		if (value instanceof EObject eObject) {
			return getText(eObject);
		}
		if (value instanceof org.eclipse.emf.ecore.EEnumLiteral literal) {
			return DisplayNames.enumerator(literal.getEEnum(), literal);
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
		dependencies.dispose();
		labelWatches.clear();
		imageWatches.clear();
		labelDependents.clear();
		showsLabelsOf.clear();
		super.dispose();
	}

	/**
	 * Passes notifications on, and when an element's label changes, also
	 * updates the labels that show it, once each in the {@link ChangeBatches
	 * batch}.
	 */
	@Override
	public void fireNotifyChanged(Notification notification) {
		super.fireNotifyChanged(notification);
		if (notification instanceof IViewerNotification viewer && viewer.isLabelUpdate()
				&& viewer.getElement() instanceof EObject element) {
			Set<EObject> dependents = labelDependents.get(element);
			if (dependents != null) {
				for (EObject dependent : new ArrayList<>(dependents)) {
					ChangeBatches.of(dependent).updateOnce(new LabelUpdate(this, dependent),
							() -> fireLabelUpdate(dependent));
				}
			}
		}
	}

	/** The key of a label update in a batch: one per factory and object. */
	private record LabelUpdate(PresentationAdapterFactory factory, EObject object) {
		@Override
		public boolean equals(Object other) {
			return other instanceof LabelUpdate update && update.factory == factory && update.object == object;
		}

		@Override
		public int hashCode() {
			return System.identityHashCode(factory) * 31 + System.identityHashCode(object);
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

	// Label dependencies. Each labelled object's template paths are watched
	// with the dependency engine; the objects whose own labels it shows are
	// remembered, so that their label updates reach it too.

	private void watch(EObject owner, ComputedText template) {
		Dependencies.Watch watch = labelWatches.get(owner);
		if (watch == null) {
			labelWatches.put(owner, dependencies.watch(owner, template.getPaths(), () -> {
				ComputedText current = presentation.getLabel(owner.eClass());
				if (current != null) {
					showLabelsOf(owner, current);
				}
				fireLabelUpdate(owner);
			}));
		}
		showLabelsOf(owner, template);
	}

	/** Remembers the objects whose own labels the owner's label shows. */
	private void showLabelsOf(EObject owner, ComputedText template) {
		List<EObject> previous = showsLabelsOf.remove(owner);
		if (previous != null) {
			for (EObject object : previous) {
				Set<EObject> dependents = labelDependents.get(object);
				if (dependents != null && dependents.remove(owner) && dependents.isEmpty()) {
					labelDependents.remove(object);
				}
			}
		}
		List<EObject> shown = new ArrayList<>();
		for (ModelPath path : template.getPaths()) {
			for (Object value : path.reach(owner)) {
				if (value instanceof EObject object) {
					shown.add(object);
				}
			}
		}
		for (EObject object : shown) {
			labelDependents.computeIfAbsent(object, o -> new HashSet<>()).add(owner);
		}
		showsLabelsOf.put(owner, shown);
	}
}

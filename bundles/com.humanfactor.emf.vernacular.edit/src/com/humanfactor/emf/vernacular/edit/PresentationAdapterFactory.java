/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit;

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
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.ResourceSet;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.edit.command.CommandParameter;
import org.eclipse.emf.edit.domain.AdapterFactoryEditingDomain;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.emf.edit.provider.DecoratorAdapterFactory;
import org.eclipse.emf.edit.provider.IItemLabelProvider;
import org.eclipse.emf.edit.provider.IItemPropertyDescriptor;
import org.eclipse.emf.edit.provider.IItemStyledLabelProvider;
import org.eclipse.emf.edit.provider.IItemProviderDecorator;
import org.eclipse.emf.edit.provider.IViewerNotification;
import org.eclipse.emf.edit.provider.ItemPropertyDescriptorDecorator;
import org.eclipse.emf.edit.provider.StyledString;
import org.eclipse.emf.edit.provider.ViewerNotification;
import com.humanfactor.emf.vernacular.edit.behavior.AssignCommand;
import com.humanfactor.emf.vernacular.edit.behavior.Behavior;
import com.humanfactor.emf.vernacular.edit.decorate.ComputedImage;
import com.humanfactor.emf.vernacular.edit.decorate.DecoratedImage;
import com.humanfactor.emf.vernacular.edit.decorate.Decoration;
import com.humanfactor.emf.vernacular.edit.decorate.Decorator;
import com.humanfactor.emf.vernacular.edit.file.VernacularFiles;
import com.humanfactor.emf.vernacular.edit.label.ComputedText;
import com.humanfactor.emf.vernacular.edit.preference.Preferences;
import com.humanfactor.emf.vernacular.edit.tree.TreeFilter;
import com.humanfactor.emf.vernacular.edit.tree.TreeOrder;
import com.humanfactor.emf.vernacular.expression.dependency.ChangeBatches;
import com.humanfactor.emf.vernacular.expression.dependency.Dependencies;
import com.humanfactor.emf.vernacular.expression.path.ModelPackages;
import com.humanfactor.emf.vernacular.expression.path.ModelPath;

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
	/** The packages of the objects shown so far: only their models' files matter here. */
	private final Set<org.eclipse.emf.ecore.EPackage> shownPackages = java.util.Collections
			.synchronizedSet(java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>()));
	/** For each labelled object or group node, what its template's paths reach. */
	private final Map<Object, Dependencies.Watch> labelWatches = new IdentityHashMap<>();
	/** For each object with a computed icon or decorators, and each group node with decorators, what their paths reach. */
	private final Map<Object, Dependencies.Watch> imageWatches = new IdentityHashMap<>();
	/** For each value whose place in the tree depends on an order or a filter, what they read. */
	private final Map<EObject, Dependencies.Watch> treeWatches = new IdentityHashMap<>();
	/** For each object whose label decides its place, the label, until it changes. */
	private final Map<EObject, String> placeLabels = new IdentityHashMap<>();
	/** For each ordered value, what decides its place, until it changes. */
	private final Map<EObject, PlaceKey> placeKeys = new IdentityHashMap<>();
	/** The resource sets of closed models, whose objects aren't followed again. */
	private final Set<ResourceSet> forgotten = java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());
	/** Filters the user switched, by name; the others are as declared. */
	private final Map<String, Boolean> switchedFilters = new java.util.concurrent.ConcurrentHashMap<>();
	/**
	 * A property descriptor that also follows the presentation's read-only
	 * conditions, the object's behavior and the domain's
	 * {@link com.humanfactor.emf.vernacular.edit.policy.EditGuard}s: an object's feature can be
	 * set only if its condition doesn't hold, its behavior lets it be edited
	 * and no guard refuses it, and the values offered are narrowed by its
	 * behavior.
	 */
	public IItemPropertyDescriptor shape(EObject owner, IItemPropertyDescriptor descriptor) {
		if (!(descriptor.getFeature(owner) instanceof EStructuralFeature feature)) {
			return descriptor;
		}
		return new ItemPropertyDescriptorDecorator(owner, descriptor) {
			@Override
			public boolean canSetProperty(Object thing) {
				if (!super.canSetProperty(thing)) {
					return false;
				}
				EObject target = thing instanceof EObject eObject ? eObject : owner;
				if (presentation.isReadOnly(target, feature) || VernacularCommands.refusalFor(target) != null) {
					return false;
				}
				Behavior own = Behavior.of(target);
				return Behavior.canAssign(target, feature) && (own == null || own.canEdit(target, feature));
			}

			@Override
			public Collection<?> getChoiceOfValues(Object thing) {
				Collection<?> offered = super.getChoiceOfValues(thing);
				EObject target = thing instanceof EObject eObject ? eObject : owner;
				Behavior own = Behavior.of(target);
				return own == null ? offered : own.getChoices(target, feature, offered);
			}

			@Override
			public void setPropertyValue(Object thing, Object value) {
				EObject target = thing instanceof EObject eObject ? eObject : owner;
				EditingDomain domain = AdapterFactoryEditingDomain.getEditingDomainFor(target);
				if (domain != null && feature.isDerived() && feature.isMany()) {
					domain.getCommandStack().execute(AssignCommand.create(domain, target, feature, value));
				} else {
					super.setPropertyValue(thing, value);
				}
			}
		};
	}

	/**
	 * Gives the new children that descriptors offer the initial values of
	 * their behavior, with the owner as their parent.
	 */
	static void initializeNewChildren(EObject owner, Collection<?> descriptors) {
		for (Object descriptor : descriptors) {
			if (descriptor instanceof CommandParameter parameter && parameter.getValue() instanceof EObject child
					&& child.eContainer() == null && child.eResource() == null) {
				Behavior behavior = Behavior.of(child);
				if (behavior != null) {
					behavior.initialize(child, owner);
				}
			}
		}
	}

	/** For each object, the objects and group nodes whose labels show its label. */
	private final Map<EObject, Set<Object>> labelDependents = new IdentityHashMap<>();
	private final Map<Object, List<EObject>> showsLabelsOf = new IdentityHashMap<>();
	private final Set<EObject> rendering = java.util.Collections.newSetFromMap(new IdentityHashMap<>());

	public PresentationAdapterFactory(AdapterFactory decoratedAdapterFactory, Presentation presentation) {
		super(decoratedAdapterFactory);
		this.presentation = presentation;
		Preferences.getDefault().addListener(preferenceListener);
		VernacularFiles.addListener(filesListener);
	}

	/** What decides a value's place in an order. */
	private record PlaceKey(TreeOrder order, Object key) {
	}

	/** Has the places of every value worked out afresh. */
	private void forgetPlaces() {
		placeLabels.clear();
		placeKeys.clear();
		groups.forEach(FeatureGroup::forgetArrangement);
	}

	/** An object's label as {@link #getText} gives it, for deciding its place: kept until it changes. */
	String getPlaceLabel(Object object) {
		String known = placeLabels.get(object);
		if (known != null) {
			return known;
		}
		String text = getText(object);
		if (object instanceof EObject eObject && isFollowed(labelWatches.get(object))) {
			placeLabels.put(eObject, text);
		}
		return text;
	}

	/** Whether what a watch reaches can't change without its saying so. */
	private static boolean isFollowed(Dependencies.Watch watch) {
		return watch != null && watch.isComplete();
	}

	/** Whether anything that decides where these values are shown can't change without its saying so. */
	boolean arePlacesFollowed(List<EObject> values) {
		for (EObject value : values) {
			Dependencies.Watch place = treeWatches.get(value);
			Dependencies.Watch label = labelWatches.get(value);
			if (place != null && !place.isComplete() || label != null && !label.isComplete()) {
				return false;
			}
		}
		return true;
	}

	private Object placeKey(TreeOrder order, EObject value) {
		PlaceKey known = placeKeys.get(value);
		if (known != null && known.order() == order) {
			return known.key();
		}
		Object key = order.key(value, this::getPlaceLabel);
		if (order.isByLabel() ? placeLabels.containsKey(value) : isFollowed(treeWatches.get(value))) {
			placeKeys.put(value, new PlaceKey(order, key));
		}
		return key;
	}

	/**
	 * When a preference changes, labels, images, decorations and the tree's
	 * filters may read it, so everything shown is refreshed.
	 */
	private final java.util.function.Consumer<String> preferenceListener = name -> refreshAll();

	/**
	 * When the files of a model shown are loaded again, everything shown may look
	 * different and follow other values: what was watched is forgotten, to be
	 * watched afresh as it is shown, and viewers refresh completely.
	 */
	private final java.util.function.Consumer<org.eclipse.emf.ecore.EPackage> filesListener = ePackage -> {
		if (shownPackages.stream().noneMatch(shown -> ModelPackages.areRelated(shown, ePackage))) {
			return;
		}
		for (Map<?, Dependencies.Watch> watches : List.<Map<?, Dependencies.Watch>>of(labelWatches, imageWatches, treeWatches)) {
			watches.values().forEach(Dependencies.Watch::stop);
			watches.clear();
		}
		labelDependents.clear();
		showsLabelsOf.clear();
		forgetPlaces();
		fireCompleteRefresh();
	};

	/**
	 * Refreshes viewers completely, once. Telling them of each object shown takes
	 * minutes for a large model: every label's change is passed on to the labels
	 * that show it, and EMF's viewers compare each change with all that wait.
	 */
	private void refreshAll() {
		forgetPlaces();
		if (!labelWatches.isEmpty() || !imageWatches.isEmpty() || !treeWatches.isEmpty()) {
			fireCompleteRefresh();
		}
	}

	private void fireCompleteRefresh() {
		fireNotifyChanged(new ViewerNotification(new NotificationImpl(Notification.SET, null, null), null, true, true));
	}

	/** The object a labelled node is about: itself, or for a group node the object that has its reference. */
	private static EObject ownerOf(Object node) {
		return node instanceof FeatureGroup group ? group.getOwner() : (EObject) node;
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
		FeatureGroup existing = findGroup(owner, reference);
		if (existing != null) {
			return existing;
		}
		FeatureGroup group = new FeatureGroup(this, owner, reference);
		groups.add(group);
		return group;
	}

	private FeatureGroup findGroup(EObject owner, EReference reference) {
		for (org.eclipse.emf.common.notify.Adapter adapter : owner.eAdapters()) {
			if (adapter instanceof FeatureGroup group && group.getReference() == reference
					&& group.getAdapterFactory() == this) {
				return group;
			}
		}
		return null;
	}

	/**
	 * Returns an object's tree children with grouped and partitioned
	 * references replaced by their nodes.
	 */
	List<Object> arrangeChildren(EObject owner, Collection<?> children) {
		children = filterAndOrder(owner, FeatureMaps.unwrap(children));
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

	/**
	 * Returns whether a filter is on: as the user last switched it, else as
	 * declared.
	 */
	public boolean isFilterOn(TreeFilter filter) {
		return switchedFilters.getOrDefault(filter.name(), filter.on());
	}

	/**
	 * Switches the filters with a name on or off. Viewers showing the tree must
	 * be refreshed afterwards.
	 */
	public void setFilterOn(String name, boolean on) {
		switchedFilters.put(name, on);
		groups.forEach(FeatureGroup::forgetArrangement);
	}

	/** Whether the navigator shows an object: its class is not hidden and no filter that is on hides it. */
	public boolean isShown(EObject object) {
		if (presentation.isHidden(object.eClass())) {
			return false;
		}
		for (TreeFilter filter : presentation.getFilters(object.eClass())) {
			if (isFilterOn(filter) && filter.hides(object)) {
				return false;
			}
		}
		return true;
	}

	/**
	 * Returns the values of an owner's reference as the navigator shows them:
	 * without hidden objects, in the reference's {@link Presentation#getOrder
	 * order}.
	 */
	public List<EObject> shownValues(EObject owner, EReference reference, List<EObject> values) {
		List<EObject> shown = new ArrayList<>();
		for (EObject value : values) {
			watchPlace(value);
			if (isShown(value)) {
				shown.add(value);
			}
		}
		TreeOrder order = presentation.getOrder(reference);
		return order == null ? shown : order.sortByKey(shown, value -> placeKey(order, value));
	}

	/**
	 * What {@link #shownValues} returns, from what it returned before a few of the
	 * values' places changed.
	 *
	 * @return {@code null} if the reference has no order, as a value's place then
	 *         isn't found quicker than all of them
	 */
	List<EObject> replaceValues(EReference reference, List<EObject> values, List<EObject> shown, Set<EObject> displaced) {
		TreeOrder order = presentation.getOrder(reference);
		if (order == null) {
			return null;
		}
		java.util.Comparator<EObject> byOrder = order.comparatorByKey(value -> placeKey(order, value));
		// Equal values keep their model order.
		java.util.Comparator<EObject> comparator = byOrder
				.thenComparing((a, b) -> Integer.compare(indexOf(values, a), indexOf(values, b)));
		List<EObject> result = new ArrayList<>(shown.size() + displaced.size());
		for (EObject value : shown) {
			if (!displaced.contains(value)) {
				result.add(value);
			}
		}
		for (EObject value : displaced) {
			watchPlace(value);
			if (isShown(value) && indexOf(values, value) >= 0) {
				result.add(-1 - java.util.Collections.binarySearch(result, value, comparator), value);
			}
		}
		return result;
	}

	private static int indexOf(List<EObject> values, EObject value) {
		for (int i = 0; i < values.size(); i++) {
			if (values.get(i) == value) {
				return i;
			}
		}
		return -1;
	}

	/** Leaves hidden objects out of an owner's children, and orders each ordered reference's run of values. */
	private List<Object> filterAndOrder(EObject owner, Collection<?> children) {
		List<Object> result = new ArrayList<>();
		EReference run = null;
		List<EObject> values = new ArrayList<>();
		for (Object child : children) {
			Object value = AdapterFactoryEditingDomain.unwrap(child);
			EReference reference = value instanceof EObject eObject && eObject.eContainer() == owner
					&& child == value && presentation.getOrder(eObject.eContainmentFeature()) != null
							? eObject.eContainmentFeature()
							: null;
			if (reference != run && run != null) {
				result.addAll(shownValues(owner, run, values));
				values.clear();
			}
			run = reference;
			if (reference != null) {
				values.add((EObject) value);
			} else if (!(value instanceof EObject eObject) || shownChild(eObject)) {
				result.add(child);
			}
		}
		if (run != null) {
			result.addAll(shownValues(owner, run, values));
		}
		return result;
	}

	private boolean shownChild(EObject object) {
		watchPlace(object);
		return isShown(object);
	}

	/**
	 * Watches what decides where a value is shown, its filters' and its
	 * containing reference's order's paths, refreshing its container's
	 * children when one changes.
	 */
	private void watchPlace(EObject value) {
		Dependencies.Watch watch = treeWatches.get(value);
		if (watch != null) {
			if (watch.update()) {
				placeKeys.remove(value);
			}
			return;
		}
		if (isForgotten(value)) {
			return;
		}
		List<ModelPath> paths = new ArrayList<>();
		for (TreeFilter filter : presentation.getFilters(value.eClass())) {
			paths.addAll(filter.paths());
		}
		TreeOrder order = value.eContainmentFeature() == null ? null
				: presentation.getOrder(value.eContainmentFeature());
		if (order != null) {
			paths.addAll(order.getPaths());
		}
		if (paths.isEmpty()) {
			return;
		}
		treeWatches.put(value, dependencies.watch(value, paths, () -> refreshPlaceOf(value)));
	}

	/**
	 * Works out again where a value is shown, and refreshes what holds it if that
	 * changed, once in the batch.
	 */
	private void refreshPlaceOf(EObject value) {
		placeKeys.remove(value);
		EObject container = value.eContainer();
		FeatureGroup group = container == null ? null : findGroup(container, value.eContainmentFeature());
		if (group != null) {
			group.forgetPlace(value);
			rearrange(group);
			return;
		}
		Object element = container != null ? container : value.eResource();
		if (element != null) {
			ChangeBatches.of(value).updateOnce(new ContentRefresh(this, element),
					() -> fireContentRefresh(element));
		}
	}

	/** Has a group's viewers follow its values once in the batch, and again if others change later in it. */
	void rearrange(FeatureGroup group) {
		ChangeBatches.of(group.getOwner()).update(new Rearranging(group), group::rearrange);
	}

	/**
	 * Whether a notification says that an owner's children changed where the change
	 * was to values shown in partitions, which their group has viewers follow.
	 */
	private boolean isFollowedByGroup(IViewerNotification viewer) {
		if (!viewer.isContentRefresh() || !(viewer.getElement() instanceof EObject owner) || viewer.getNotifier() != owner
				|| !(viewer.getFeature() instanceof EReference reference)) {
			return false;
		}
		FeatureGroup group = findGroup(owner, reference);
		return group != null && group.isFollowingPartitions();
	}

	/** The key of a group's rearranging in a batch. */
	private record Rearranging(FeatureGroup group) {
	}

	/** The key of a content refresh in a batch: one per factory and element. */
	private record ContentRefresh(PresentationAdapterFactory factory, Object element) {
		@Override
		public boolean equals(Object other) {
			return other instanceof ContentRefresh refresh && refresh.factory == factory
					&& refresh.element == element;
		}

		@Override
		public int hashCode() {
			return System.identityHashCode(factory) * 31 + System.identityHashCode(element);
		}
	}

	/** Tells viewers that an element's children may have changed. */
	protected void fireContentRefresh(Object element) {
		Notification change = new NotificationImpl(Notification.SET, null, null) {
			@Override
			public Object getNotifier() {
				return element;
			}
		};
		fireNotifyChanged(new ViewerNotification(change, element, true, false));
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
		if (!group.isShown()) {
			return group.getNodes();
		}
		return isLeftOut(owner, reference) ? List.of() : List.of(group);
	}

	/** Whether a reference's group node isn't in the tree now, since it is empty and its owner's class hides those. */
	boolean isLeftOut(EObject owner, EReference reference) {
		return presentation.isHidingEmptyGroups(owner.eClass())
				&& getGroup(owner, reference).getShownValues().isEmpty();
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
		shows(target);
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

	private void shows(Object target) {
		if (target instanceof EObject object && object.eClass().getEPackage() != null) {
			shownPackages.add(object.eClass().getEPackage());
		}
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
		shows(object);
		Object image = null;
		if (object instanceof EObject eObject) {
			ComputedImage computed = presentation.getImage(eObject.eClass());
			List<Decorator> decorators = presentation.getDecorators(eObject.eClass());
			watchImage(eObject, eObject, computed, decorators);
			if (computed != null) {
				image = computed.imageOf(eObject);
			}
			if (image == null) {
				image = providerImage(object);
			}
			return decorated(image, eObject, decorators);
		}
		return providerImage(object);
	}

	/** An image with the decorations drawn in its corners whose conditions hold for an object. */
	private static Object decorated(Object image, EObject object, List<Decorator> decorators) {
		List<Decoration> decorations = new ArrayList<>();
		for (Decorator decorator : decorators) {
			Decoration decoration = decorator.apply(object);
			if (decoration != null) {
				decorations.add(decoration);
			}
		}
		return DecoratedImage.decorate(image, decorations);
	}

	/** A group node's icon with its decorations. */
	Object getGroupImage(FeatureGroup group, Object image) {
		List<Decorator> decorators = presentation.getGroupDecorators(group.getReference());
		watchImage(group, group.getOwner(), null, decorators);
		return decorated(image, group.getOwner(), decorators);
	}

	/** A group node's label with its styles, if it is a template, else {@code null}. */
	StyledString getGroupLabel(FeatureGroup group) {
		ComputedText label = labelOf(group);
		if (label == null) {
			return null;
		}
		watch(group, group.getOwner(), label);
		return label.renderStyled(group.getOwner(), this::valueText);
	}

	/** The computed label of an object or a group node, or {@code null} if it has none. */
	private ComputedText labelOf(Object node) {
		return node instanceof FeatureGroup group
				? presentation.getGroupTemplate(group.getOwner().eClass(), group.getReference())
				: presentation.getLabel(((EObject) node).eClass());
	}

	private Object providerImage(Object object) {
		Object provider = decoratedAdapterFactory.adapt(object, IItemLabelProvider.class);
		return provider instanceof IItemLabelProvider labels ? labels.getImage(object) : null;
	}

	private void watchImage(Object node, EObject owner, ComputedImage computed, List<Decorator> decorators) {
		Dependencies.Watch watch = imageWatches.get(node);
		if (watch != null) {
			watch.update();
			return;
		}
		if (computed == null && decorators.isEmpty() || isForgotten(owner)) {
			return;
		}
		List<ModelPath> paths = new ArrayList<>(computed == null ? List.of() : computed.paths());
		for (Decorator decorator : decorators) {
			paths.addAll(decorator.paths());
		}
		imageWatches.put(node, dependencies.watch(owner, paths, () -> ChangeBatches.of(owner)
				.updateOnce(new LabelUpdate(this, node), () -> fireLabelUpdate(node))));
	}

	private StyledString computedLabel(Object object) {
		shows(object);
		if (object instanceof EObject eObject) {
			ComputedText label = presentation.getLabel(eObject.eClass());
			if (label != null && rendering.add(eObject)) {
				// A label that reaches itself through references uses the plain text the second time.
				try {
					watch(eObject, eObject, label);
					return label.renderStyled(eObject, this::valueText);
				} finally {
					rendering.remove(eObject);
				}
			}
		}
		return null;
	}

	/** Turns a value shown in a label into text. */
	public String valueText(Object value) {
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

	/**
	 * Stops following the objects of a model about to close, so nothing refreshes
	 * them afterward: a closed shared model's objects can't be read. Call it
	 * while they still can, before the model closes. What is still shown of them
	 * while it closes, as when their problems are cleared, isn't followed again.
	 *
	 * @param resourceSet the closing model's resource set
	 */
	public void forget(ResourceSet resourceSet) {
		forgotten.add(resourceSet);
		forget(owner -> {
			Resource resource = owner.eResource();
			return resource != null && resource.getResourceSet() == resourceSet;
		});
	}

	/**
	 * Stops following an object and everything in it, which other objects have
	 * taken the place of in a model that stays open, as when it is moved to
	 * another branch.
	 *
	 * @param replaced the model's root object until then
	 */
	public void forget(EObject replaced) {
		forget((java.util.function.Predicate<EObject>) owner -> EcoreUtil.isAncestor(replaced, owner));
	}

	private void forget(java.util.function.Predicate<EObject> owned) {
		java.util.function.Predicate<Object> in = node -> owned.test(ownerOf(node));
		for (Map<?, Dependencies.Watch> watches : List.<Map<?, Dependencies.Watch>>of(labelWatches, imageWatches, treeWatches)) {
			watches.entrySet().removeIf(entry -> {
				if (in.test(entry.getKey())) {
					entry.getValue().stop();
					return true;
				}
				return false;
			});
		}
		placeLabels.keySet().removeIf(in);
		placeKeys.keySet().removeIf(in);
		groups.forEach(FeatureGroup::forgetArrangement);
		labelDependents.keySet().removeIf(in);
		labelDependents.values().forEach(dependents -> dependents.removeIf(in));
		showsLabelsOf.keySet().removeIf(in);
		showsLabelsOf.values().forEach(shown -> shown.removeIf(in));
		rendering.removeIf(in);
	}

	private boolean isForgotten(EObject object) {
		if (forgotten.isEmpty()) {
			return false;
		}
		Resource resource = object.eResource();
		return resource != null && forgotten.contains(resource.getResourceSet());
	}

	@Override
	public void dispose() {
		Preferences.getDefault().removeListener(preferenceListener);
		VernacularFiles.removeListener(filesListener);
		for (FeatureGroup group : groups) {
			group.dispose();
		}
		groups.clear();
		placeLabels.clear();
		placeKeys.clear();
		dependencies.dispose();
		labelWatches.clear();
		imageWatches.clear();
		treeWatches.clear();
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
		if (notification instanceof IViewerNotification viewer && isFollowedByGroup(viewer)) {
			if (!viewer.isLabelUpdate()) {
				return;
			}
			notification = new ViewerNotification(viewer, viewer.getElement(), false, true);
		}
		if (notification instanceof IViewerNotification viewer && viewer.isLabelUpdate()
				&& viewer.getElement() instanceof EObject element) {
			placeLabels.remove(element);
		}
		super.fireNotifyChanged(notification);
		if (notification instanceof IViewerNotification viewer && viewer.isLabelUpdate()
				&& viewer.getElement() instanceof EObject element && isPlacedByLabel(element)) {
			refreshPlaceOf(element);
		}
		if (notification instanceof IViewerNotification viewer && viewer.isLabelUpdate()
				&& viewer.getElement() instanceof EObject element) {
			Set<Object> dependents = labelDependents.get(element);
			if (dependents != null) {
				for (Object dependent : new ArrayList<>(dependents)) {
					ChangeBatches.of(ownerOf(dependent)).updateOnce(new LabelUpdate(this, dependent),
							() -> fireLabelUpdate(dependent));
				}
			}
		}
	}

	/** Whether an object's label decides where among its container's children it is shown. */
	private boolean isPlacedByLabel(EObject object) {
		EReference reference = object.eContainmentFeature();
		if (reference == null) {
			return false;
		}
		TreeOrder order = presentation.getOrder(reference);
		if (order != null && order.isByLabel()) {
			return true;
		}
		Presentation.Grouping grouping = presentation.getGrouping(object.eContainer().eClass(), reference);
		return grouping != null && grouping.partitioning() instanceof Presentation.Classified classified
				&& classified.classifier().isByLabel();
	}

	/** The key of a label update in a batch: one per factory and object or group node. */
	private record LabelUpdate(PresentationAdapterFactory factory, Object object) {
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

	private void watch(Object node, EObject owner, ComputedText template) {
		Dependencies.Watch watch = labelWatches.get(node);
		if (watch == null) {
			if (isForgotten(owner)) {
				return;
			}
			labelWatches.put(node, dependencies.watch(owner, template.getPaths(), () -> {
				ComputedText current = labelOf(node);
				if (current != null) {
					showLabelsOf(node, owner, current);
				}
				fireLabelUpdate(node);
			}));
		} else {
			watch.update();
		}
		showLabelsOf(node, owner, template);
	}

	/** Remembers the objects whose own labels a node's label shows. */
	private void showLabelsOf(Object node, EObject owner, ComputedText template) {
		List<EObject> previous = showsLabelsOf.remove(node);
		if (previous != null) {
			for (EObject object : previous) {
				Set<Object> dependents = labelDependents.get(object);
				if (dependents != null && dependents.remove(node) && dependents.isEmpty()) {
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
			labelDependents.computeIfAbsent(object, o -> new HashSet<>()).add(node);
		}
		showsLabelsOf.put(node, shown);
	}
}

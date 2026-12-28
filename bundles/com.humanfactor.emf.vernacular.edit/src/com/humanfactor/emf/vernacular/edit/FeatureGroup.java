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

import java.net.URL;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.common.command.CommandWrapper;
import org.eclipse.emf.common.notify.Notification;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.edit.command.AddCommand;
import org.eclipse.emf.edit.command.CommandParameter;
import org.eclipse.emf.edit.command.DragAndDropCommand;
import org.eclipse.emf.edit.command.MoveCommand;
import org.eclipse.emf.edit.command.RemoveCommand;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.emf.edit.provider.IEditingDomainItemProvider;
import org.eclipse.emf.edit.provider.IItemLabelProvider;
import org.eclipse.emf.edit.provider.IItemStyledLabelProvider;
import org.eclipse.emf.edit.provider.StyledString;
import org.eclipse.emf.edit.provider.IStructuredItemContentProvider;
import org.eclipse.emf.edit.provider.ITreeItemContentProvider;
import org.eclipse.emf.edit.provider.ItemProviderAdapter;
import org.eclipse.emf.edit.provider.ViewerNotification;
import com.humanfactor.emf.vernacular.edit.Presentation.Classified;
import com.humanfactor.emf.vernacular.edit.Presentation.FixedSize;
import com.humanfactor.emf.vernacular.edit.Presentation.Grouping;
import com.humanfactor.emf.vernacular.edit.Presentation.Partitioning;

/**
 * The tree node that holds one containment reference's values for one owner,
 * such as "Books" under a library. It is not part of the model: commands on
 * it (new child, add, paste, drag and drop) are made on the owner's
 * reference.
 * <p>
 * One group exists per owner and reference. It is attached to the owner, so
 * it hears about changes, and it also keeps the reference's partitions, so a
 * tree keeps their expansion state.
 */
public class FeatureGroup extends ItemProviderAdapter
		implements IEditingDomainItemProvider, ITreeItemContentProvider, IStructuredItemContentProvider,
		IItemLabelProvider, IItemStyledLabelProvider {

	private final PresentationAdapterFactory factory;
	private final EObject owner;
	private final EReference reference;
	private final Map<Object, Partition> partitions = new LinkedHashMap<>();
	/** The arrangement made last, or {@code null} if something that decides it has changed since. */
	private Arrangement arrangement;
	/** Values whose places in it may have changed since. */
	private final Set<EObject> displaced = Collections.newSetFromMap(new IdentityHashMap<>());
	/** With more of them than this, all the values are arranged afresh. */
	private static final int FEW = 50;

	/**
	 * What viewers show, or are about to since they were told to: it can differ
	 * from the arrangement made last, as others ask for that too, in the middle
	 * of a change.
	 */
	private Told told;

	private record Told(List<Object> nodes, Map<Partition, List<EObject>> members) {
	}

	/**
	 * What the reference's values were arranged into, and from what. It can be kept
	 * only if every change to what decided it is followed.
	 */
	private record Arrangement(List<EObject> values, Grouping grouping, List<EObject> shown, List<Object> nodes,
			boolean followed) {

		boolean isOf(List<EObject> now, Grouping grouping) {
			if (values.size() != now.size() || !Objects.equals(this.grouping, grouping)) {
				return false;
			}
			int i = 0;
			for (EObject value : now) {
				if (values.get(i++) != value) {
					return false;
				}
			}
			return true;
		}
	}

	FeatureGroup(PresentationAdapterFactory factory, EObject owner, EReference reference) {
		super(factory);
		this.factory = factory;
		this.owner = owner;
		this.reference = reference;
		owner.eAdapters().add(this);
	}

	public EObject getOwner() {
		return owner;
	}

	public EReference getReference() {
		return reference;
	}

	public Grouping getGrouping() {
		return factory.getPresentation().getGrouping(owner.eClass(), reference);
	}

	/** The icon its partitions are given, or {@code null} for the usual one. */
	Object getPartitionImage() {
		return factory.getPresentation().getPartitionImage(reference);
	}

	/** Whether this group is shown as a node; if not, it only keeps partitions. */
	public boolean isShown() {
		Grouping grouping = getGrouping();
		return grouping != null && grouping.isGrouped();
	}

	/** The reference's current values. */
	public List<EObject> getValues() {
		@SuppressWarnings("unchecked")
		List<EObject> values = (List<EObject>) owner.eGet(reference);
		return values;
	}

	/**
	 * The nodes that show the values: the partitions followed by any values
	 * outside them when the values are partitioned, else the values
	 * themselves.
	 */
	public List<Object> getNodes() {
		return new ArrayList<>(arrange().nodes());
	}

	/** The reference's values that are shown, in order, in partitions or not. */
	List<EObject> getShownValues() {
		return arrange().shown();
	}

	/** Has the values arranged afresh when they are next asked for, since something that decides their places changed. */
	void forgetArrangement() {
		arrangement = null;
		displaced.clear();
	}

	/** Has one value placed afresh when the arrangement is next asked for. */
	void forgetPlace(EObject value) {
		if (arrangement != null) {
			displaced.add(value);
			if (displaced.size() > FEW) {
				forgetArrangement();
			}
		}
	}

	private Arrangement arrange() {
		List<EObject> now = getValues();
		Grouping grouping = getGrouping();
		boolean sameValues = arrangement != null && arrangement.followed() && arrangement.isOf(now, grouping);
		if (!sameValues || !displaced.isEmpty() || grouping != null
				&& grouping.partitioning() instanceof Classified classified && !classified.classifier().isByLabel()) {
			List<EObject> values = sameValues ? arrangement.values() : List.copyOf(now);
			List<EObject> shown = sameValues && !displaced.isEmpty()
					? factory.replaceValues(reference, values, arrangement.shown(), displaced)
					: null;
			if (shown == null) {
				shown = factory.shownValues(owner, reference, values);
			}
			displaced.clear();
			arrangement = new Arrangement(values, grouping, shown, partition(shown, grouping),
					factory.arePlacesFollowed(values));
			if (told == null) {
				told = new Told(arrangement.nodes(), members());
			}
		}
		return arrangement;
	}

	/**
	 * Arranges the values afresh, and has viewers follow what changed since they
	 * were last told: only in the partitions whose values or order changed, if
	 * the partitions are the same.
	 */
	void rearrange() {
		Told before = told;
		if (before == null) {
			return; // no viewer has asked for them
		}
		told = new Told(arrange().nodes(), members());
		if (!isSame(before.nodes(), told.nodes())) {
			factory.fireContentRefresh(owner);
			return;
		}
		told.members().forEach((partition, values) -> {
			if (!isSame(before.members().get(partition), values)) {
				factory.fireContentRefresh(partition);
			}
		});
	}

	/**
	 * Whether viewers show the values in partitions, so that they are told of only
	 * those that values come to or go from, and not to refresh the owner.
	 */
	boolean isFollowingPartitions() {
		return told != null && !told.members().isEmpty();
	}

	private Map<Partition, List<EObject>> members() {
		Map<Partition, List<EObject>> members = new IdentityHashMap<>();
		partitions.values().forEach(partition -> members.put(partition, partition.getValues()));
		return members;
	}

	private static boolean isSame(List<?> before, List<?> after) {
		if (before.size() != after.size()) {
			return false;
		}
		for (int i = 0; i < before.size(); i++) {
			if (before.get(i) != after.get(i)) {
				return false;
			}
		}
		return true;
	}

	private List<Object> partition(List<EObject> values, Grouping grouping) {
		Partitioning partitioning = grouping == null ? Partitioning.NONE : grouping.partitioning();
		Map<Object, Partition> kept = new LinkedHashMap<>();
		List<EObject> outside = new ArrayList<>();
		if (partitioning instanceof FixedSize fixed && values.size() > fixed.size()) {
			for (int start = 0; start < values.size(); start += fixed.size()) {
				int end = Math.min(start + fixed.size(), values.size());
				String key = (start + 1) + "\u2013" + end;
				partition(kept, key, key).setValues(values.subList(start, end));
			}
		} else if (partitioning instanceof Classified classified) {
			PartitionClassifier classifier = classified.classifier();
			PartitionClassifier.Context context = new PartitionClassifier.Context(owner, reference,
					factory::getPlaceLabel);
			for (Object key : classifier.getPartitions(context, values)) {
				partition(kept, key, classifier.getText(key));
			}
			if (!kept.isEmpty()) {
				Map<Object, List<EObject>> members = new LinkedHashMap<>();
				for (EObject value : values) {
					Object key = classifier.classify(context, value);
					if (key != null && kept.containsKey(key)) {
						members.computeIfAbsent(key, k -> new ArrayList<>()).add(value);
					} else {
						outside.add(value);
					}
				}
				kept.forEach((key, partition) -> partition.setValues(members.getOrDefault(key, List.of())));
			}
		}
		partitions.clear();
		partitions.putAll(kept);
		if (kept.isEmpty()) {
			return new ArrayList<>(values);
		}
		List<Object> nodes = new ArrayList<>(kept.values());
		nodes.addAll(outside);
		return nodes;
	}

	/** The partitions shown when {@link #getNodes} was last called, in order. */
	public List<Partition> getPartitions() {
		return List.copyOf(partitions.values());
	}

	private Partition partition(Map<Object, Partition> kept, Object key, String text) {
		Partition partition = partitions.get(key);
		if (partition == null) {
			partition = new Partition(this, key);
		}
		partition.setText(text);
		kept.put(key, partition);
		return partition;
	}

	/** Returns the node a value appears under: a partition, or this group, or the owner. */
	Object parentOf(EObject value) {
		arrange();
		for (Partition partition : partitions.values()) {
			if (partition.contains(value)) {
				return partition;
			}
		}
		return isShown() ? this : owner;
	}

	@Override
	public String getText(Object object) {
		StyledString label = factory.getGroupLabel(this);
		if (label != null) {
			return label.getString();
		}
		Grouping grouping = getGrouping();
		return grouping != null && grouping.isGrouped() ? grouping.groupLabel()
				: DisplayNames.groupLabel(reference);
	}

	@Override
	public Object getStyledText(Object object) {
		StyledString label = factory.getGroupLabel(this);
		return label != null ? label : new StyledString(getText(object));
	}

	@Override
	public Object getImage(Object object) {
		Object image = factory.getPresentation().getGroupImage(reference);
		return factory.getGroupImage(this, image != null ? image : icon("group.png"));
	}

	@Override
	public Collection<?> getChildren(Object object) {
		return getNodes();
	}

	@Override
	public Collection<?> getElements(Object object) {
		return getNodes();
	}

	@Override
	public boolean hasChildren(Object object) {
		return !arrange().nodes().isEmpty();
	}

	@Override
	public Object getParent(Object object) {
		return owner;
	}

	@Override
	public Collection<?> getNewChildDescriptors(Object object, EditingDomain editingDomain, Object sibling) {
		IEditingDomainItemProvider ownerProvider = ownerProvider();
		if (ownerProvider == null) {
			return List.of();
		}
		List<Object> descriptors = new ArrayList<>();
		for (Object descriptor : ownerProvider.getNewChildDescriptors(owner, editingDomain, sibling)) {
			if (descriptor instanceof CommandParameter parameter && parameter.getEStructuralFeature() == reference) {
				descriptors.add(descriptor);
			}
		}
		PresentationAdapterFactory.initializeNewChildren(owner, descriptors);
		return descriptors;
	}

	/**
	 * Makes commands on this node into commands on the owner's reference. Drag
	 * and drop onto the node is handled here, and adds to the reference.
	 */
	@Override
	public Command createCommand(Object object, EditingDomain domain, Class<? extends Command> commandClass,
			CommandParameter commandParameter) {
		return createNodeCommand(this, domain, commandClass, commandParameter);
	}

	Command createNodeCommand(Object node, EditingDomain domain, Class<? extends Command> commandClass,
			CommandParameter parameter) {
		if (commandClass == DragAndDropCommand.class) {
			DragAndDropCommand.Detail detail = (DragAndDropCommand.Detail) parameter.getFeature();
			return new DragAndDropCommand(domain, node, detail.location, detail.operations, detail.operation,
					parameter.getCollection());
		}
		IEditingDomainItemProvider ownerProvider = ownerProvider();
		if (ownerProvider == null) {
			return super.createCommand(owner, domain, commandClass, parameter);
		}
		Object feature = parameter.getFeature() != null ? parameter.getFeature() : reference;
		if (feature != reference) {
			return org.eclipse.emf.common.command.UnexecutableCommand.INSTANCE;
		}
		CommandParameter onOwner = new CommandParameter(owner, feature, parameter.getValue(),
				parameter.getCollection(), commandClass == AddCommand.class ? CommandParameter.NO_INDEX
						: parameter.getIndex());
		Command command = ownerProvider.createCommand(owner, domain, commandClass, onOwner);
		if (commandClass == AddCommand.class || commandClass == RemoveCommand.class
				|| commandClass == MoveCommand.class) {
			// Select the node the user worked on, not the owner it stands for.
			return new CommandWrapper(command) {
				@Override
				public Collection<?> getAffectedObjects() {
					Collection<?> affected = super.getAffectedObjects();
					List<Object> result = new ArrayList<>();
					for (Object o : affected) {
						result.add(o == owner ? node : o);
					}
					return result;
				}
			};
		}
		return command;
	}

	private IEditingDomainItemProvider ownerProvider() {
		Object provider = factory.getDecoratedAdapterFactory().adapt(owner, IEditingDomainItemProvider.class);
		return provider instanceof IEditingDomainItemProvider p ? p : null;
	}

	@Override
	public void notifyChanged(Notification notification) {
		if (notification.getFeature() != reference || notification.isTouch()) {
			return;
		}
		if (isFollowingPartitions()) {
			fireNotifyChanged(new ViewerNotification(notification, this, false, true));
			factory.rearrange(this);
		} else {
			fireNotifyChanged(new ViewerNotification(notification, this, true, true));
			for (Partition partition : new ArrayList<>(partitions.values())) {
				fireNotifyChanged(new ViewerNotification(notification, partition, true, true));
			}
			told = null; // everything is asked for again
		}
	}

	@Override
	public boolean isAdapterForType(Object type) {
		return type == FeatureGroup.class;
	}

	@Override
	public void dispose() {
		owner.eAdapters().remove(this);
		partitions.clear();
		super.dispose();
	}

	@Override
	public String toString() {
		return "FeatureGroup[" + reference.getName() + "]";
	}

	static URL icon(String name) {
		return FeatureGroup.class.getResource("/icons/obj16/" + name);
	}
}

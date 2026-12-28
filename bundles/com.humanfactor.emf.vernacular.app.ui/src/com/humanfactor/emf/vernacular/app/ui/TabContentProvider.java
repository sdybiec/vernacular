/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.app.ui;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.BinaryOperator;

import org.eclipse.emf.common.notify.AdapterFactory;
import org.eclipse.emf.common.notify.Notification;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.edit.domain.AdapterFactoryEditingDomain;
import org.eclipse.emf.edit.provider.IViewerNotification;
import org.eclipse.emf.edit.ui.provider.AdapterFactoryContentProvider;
import com.humanfactor.emf.vernacular.app.NavigatorTabs.Tab;
import com.humanfactor.emf.vernacular.edit.FeatureGroup;
import com.humanfactor.emf.vernacular.edit.Partition;
import com.humanfactor.emf.vernacular.edit.ui.ModelTreeViewer;

/**
 * The content of one navigator tab: the root object's children in the tab's
 * references. A tab that shows a single grouped reference shows the group's
 * contents directly, without the group node above them.
 */
public class TabContentProvider extends AdapterFactoryContentProvider {

	private final Tab tab;
	private final BinaryOperator<Object> treeParent;
	private Object root;

	/** The input of a tree that shows the root itself: a tree viewer never shows its input. */
	private record RootInput(EObject root) {
	}

	/** What a tab's tree takes as its input to show a root, or {@code null} for none. */
	public static Object input(Tab tab, EObject root) {
		return root != null && tab.showsRoot() ? new RootInput(root) : root;
	}

	/** The root that a tree with an {@link #input input} shows. */
	static Object rootOf(Object input) {
		return input instanceof RootInput shown ? shown.root() : input;
	}

	/** @param treeParent the parent of an element, given the element and its usual parent */
	public TabContentProvider(AdapterFactory adapterFactory, Tab tab, BinaryOperator<Object> treeParent) {
		super(adapterFactory);
		this.tab = tab;
		this.treeParent = treeParent;
	}

	public Tab getTab() {
		return tab;
	}

	@Override
	public void inputChanged(org.eclipse.jface.viewers.Viewer viewer, Object oldInput, Object newInput) {
		super.inputChanged(viewer, oldInput, newInput);
		root = rootOf(newInput);
	}

	/** Moves the rows of a partition whose values changed places, in place of setting every row between. */
	@Override
	public void notifyChanged(Notification notification) {
		if (viewerRefresh == null) {
			viewerRefresh = new ViewerRefresh(viewer) {
				@Override
				public void run() {
					if (viewer instanceof ModelTreeViewer tree) {
						tree.keepingSelection(super::run);
					} else {
						super.run();
					}
				}

				@Override
				protected void refresh(IViewerNotification refreshed) {
					if (!(refreshed.getElement() instanceof Partition partition) || refreshed.isLabelUpdate()
							|| !(viewer instanceof ModelTreeViewer tree) || !tree.followChildren(partition)) {
						super.refresh(refreshed);
					}
				}
			};
		}
		super.notifyChanged(notification);
	}

	@Override
	public Object[] getElements(Object input) {
		return input instanceof RootInput shown ? new Object[] { shown.root() } : contents(input);
	}

	@Override
	public Object[] getChildren(Object element) {
		return isShownRoot(element) ? contents(element) : super.getChildren(element);
	}

	@Override
	public boolean hasChildren(Object element) {
		return isShownRoot(element) ? contents(element).length > 0 : super.hasChildren(element);
	}

	private boolean isShownRoot(Object element) {
		return tab.showsRoot() && element != null && element == root;
	}

	/** What the tab shows of the root: its references' values and groups, in the order the tab lists them. */
	private Object[] contents(Object input) {
		if (!(input instanceof EObject)) {
			return new Object[0];
		}
		List<List<Object>> byReference = new ArrayList<>();
		tab.references().forEach(reference -> byReference.add(new ArrayList<>()));
		for (Object child : super.getChildren(input)) {
			int place = placeInTab(input, child);
			if (place >= 0) {
				byReference.get(place).add(child);
			}
		}
		List<Object> shown = byReference.stream().flatMap(List::stream).toList();
		if (shown.size() == 1 && tab.references().size() == 1 && shown.get(0) instanceof FeatureGroup group) {
			return super.getChildren(group);
		}
		return shown.toArray();
	}

	@Override
	public Object getParent(Object element) {
		// A tree shows no file. Asked to reveal what isn't in it, such as what was selected in a model just closed, a
		// viewer goes on to the file's parent, which reflective item providers fail on.
		if (isShownRoot(element) || element instanceof Resource) {
			return null;
		}
		Object parent = super.getParent(element);
		if (parent instanceof FeatureGroup group && group.getOwner() == root && tab.references().size() == 1) {
			parent = root;
		}
		return treeParent.apply(element, parent);
	}

	/** Which of the tab's references a child of the root belongs to, or -1 if it isn't in this tab. */
	private int placeInTab(Object input, Object child) {
		Object value = AdapterFactoryEditingDomain.unwrap(child);
		EReference reference;
		if (value instanceof FeatureGroup group) {
			reference = group.getReference();
		} else if (value instanceof Partition partition) {
			reference = partition.getGroup().getReference();
		} else {
			for (int i = 0; i < tab.references().size(); i++) {
				if (holds((EObject) input, tab.references().get(i), value)) {
					return i;
				}
			}
			return -1;
		}
		return tab.references().indexOf(reference);
	}

	/** Whether an object's reference has a value: contains it, or for a reference that contains nothing, refers to it. */
	static boolean holds(EObject owner, EReference reference, Object value) {
		if (!(value instanceof EObject object) || !reference.getEContainingClass().isSuperTypeOf(owner.eClass())) {
			return false;
		}
		if (reference.isContainment()) {
			return object.eContainer() == owner && object.eContainmentFeature() == reference;
		}
		Object values = owner.eGet(reference);
		return values == object || values instanceof Collection<?> collection && collection.contains(object);
	}
}

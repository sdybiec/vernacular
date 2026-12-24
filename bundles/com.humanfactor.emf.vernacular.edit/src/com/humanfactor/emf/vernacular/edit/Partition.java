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

import java.util.Collection;
import java.util.List;

import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.edit.command.CommandParameter;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.emf.edit.provider.IEditingDomainItemProvider;
import org.eclipse.emf.edit.provider.IItemLabelProvider;
import org.eclipse.emf.edit.provider.IStructuredItemContentProvider;
import org.eclipse.emf.edit.provider.ITreeItemContentProvider;
import org.eclipse.emf.edit.provider.ItemProviderAdapter;

/**
 * A slice of a reference's values, such as "1–50", or one a
 * {@link PartitionClassifier} decides. Commands on it act
 * on the whole reference, as on its {@link FeatureGroup}.
 */
public class Partition extends ItemProviderAdapter
		implements IEditingDomainItemProvider, ITreeItemContentProvider, IStructuredItemContentProvider,
		IItemLabelProvider {

	private final FeatureGroup group;
	private final Object key;
	private String text;
	private List<EObject> values = List.of();

	Partition(FeatureGroup group, Object key) {
		super(group.getAdapterFactory());
		this.group = group;
		this.key = key;
	}

	public FeatureGroup getGroup() {
		return group;
	}

	/**
	 * The partition's key: a range such as "1–50" for fixed-size partitions,
	 * else the key its classifier gave.
	 */
	public Object getKey() {
		return key;
	}

	void setText(String text) {
		this.text = text;
	}

	public List<EObject> getValues() {
		return values;
	}

	void setValues(List<EObject> values) {
		this.values = List.copyOf(values);
	}

	@Override
	public String getText(Object object) {
		return text;
	}

	@Override
	public Object getImage(Object object) {
		Object image = group.getPartitionImage();
		return image != null ? image : FeatureGroup.icon("partition.png");
	}

	@Override
	public Collection<?> getChildren(Object object) {
		return values;
	}

	@Override
	public Collection<?> getElements(Object object) {
		return values;
	}

	@Override
	public boolean hasChildren(Object object) {
		return !values.isEmpty();
	}

	@Override
	public Object getParent(Object object) {
		return group.isShown() ? group : group.getOwner();
	}

	@Override
	public Collection<?> getNewChildDescriptors(Object object, EditingDomain editingDomain, Object sibling) {
		return group.getNewChildDescriptors(group, editingDomain, sibling);
	}

	@Override
	public Command createCommand(Object object, EditingDomain domain, Class<? extends Command> commandClass,
			CommandParameter commandParameter) {
		return group.createNodeCommand(this, domain, commandClass, commandParameter);
	}

	@Override
	public boolean isAdapterForType(Object type) {
		return false;
	}

	@Override
	public String toString() {
		return "Partition[" + group.getReference().getName() + " " + key + "]";
	}
}

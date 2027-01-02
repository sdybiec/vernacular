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
import java.util.List;

import org.eclipse.emf.common.notify.Adapter;
import org.eclipse.emf.common.notify.Notifier;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.edit.command.CommandParameter;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.emf.edit.provider.IEditingDomainItemProvider;
import org.eclipse.emf.edit.provider.IItemColorProvider;
import org.eclipse.emf.edit.provider.IItemFontProvider;
import org.eclipse.emf.edit.provider.IItemLabelProvider;
import org.eclipse.emf.edit.provider.IItemPropertyDescriptor;
import org.eclipse.emf.edit.provider.IItemPropertySource;
import org.eclipse.emf.edit.provider.IItemStyledLabelProvider;
import org.eclipse.emf.edit.provider.IStructuredItemContentProvider;
import org.eclipse.emf.edit.provider.ITableItemColorProvider;
import org.eclipse.emf.edit.provider.ITableItemFontProvider;
import org.eclipse.emf.edit.provider.ITableItemLabelProvider;
import org.eclipse.emf.edit.provider.ITreeItemContentProvider;
import org.eclipse.emf.edit.provider.ItemProviderDecorator;
import org.eclipse.emf.edit.provider.ReflectiveItemProvider;
import com.humanfactor.emf.vernacular.edit.Presentation.Grouping;

/**
 * Decorates an object's item provider with its {@link Presentation}.
 */
class PresentationItemProvider extends ItemProviderDecorator implements IEditingDomainItemProvider,
		IStructuredItemContentProvider, ITreeItemContentProvider, IItemLabelProvider, IItemPropertySource,
		ITableItemLabelProvider, IItemColorProvider, IItemFontProvider, ITableItemColorProvider,
		ITableItemFontProvider, IItemStyledLabelProvider, IItemToolTipProvider, Adapter {

	protected final PresentationAdapterFactory factory;

	PresentationItemProvider(PresentationAdapterFactory factory) {
		super(factory);
		this.factory = factory;
	}

	@Override
	public String getText(Object object) {
		return factory.getText(object);
	}

	@Override
	public Object getStyledText(Object object) {
		return factory.getStyledText(object);
	}

	@Override
	public String getToolTipText(Object object) {
		return factory.getToolTipText(object);
	}

	@Override
	public Collection<?> getChildren(Object object) {
		Collection<?> children = super.getChildren(object);
		return object instanceof EObject owner ? factory.arrangeChildren(owner, children) : children;
	}

	@Override
	public Collection<?> getElements(Object object) {
		Collection<?> elements = super.getElements(object);
		return object instanceof EObject owner ? factory.arrangeChildren(owner, elements) : elements;
	}

	@Override
	public boolean hasChildren(Object object) {
		if (object instanceof EObject owner) {
			for (EReference reference : factory.getPresentation().getGroupedReferences(owner.eClass())) {
				Grouping grouping = factory.getPresentation().getGrouping(owner.eClass(), reference);
				if (grouping.isGrouped() && !factory.isLeftOut(owner, reference)) {
					return true;
				}
			}
		}
		return super.hasChildren(object) && !(object instanceof EObject owner
				&& (factory.getPresentation().isHidingEmptyGroups(owner.eClass()) || FeatureMaps.refersInMap(owner.eClass()))
				&& getChildren(object).isEmpty());
	}

	@Override
	public Object getParent(Object object) {
		if (object instanceof Resource && getDecoratedItemProvider() instanceof ReflectiveItemProvider) {
			// A tree asked to show what isn't in it, such as what was selected in a model that closes, goes on to the
			// file's parent. Reflective item providers adapt the file too, and fail on that.
			return null;
		}
		Object parent = super.getParent(object);
		return object instanceof EObject eObject ? factory.arrangedParent(eObject, parent) : parent;
	}

	/**
	 * What can be created in an object, also in its grouped references, whose
	 * group nodes offer their own too. What can be created beside a sibling leaves
	 * those out, since a sibling in a group is asked for through its group. Each
	 * new child has its behavior's initial values.
	 */
	@Override
	public Collection<?> getNewChildDescriptors(Object object, EditingDomain editingDomain, Object sibling) {
		Collection<?> descriptors = super.getNewChildDescriptors(object, editingDomain, sibling);
		if (!(object instanceof EObject owner)) {
			return descriptors;
		}
		descriptors = descriptors.stream().filter(each -> !(each instanceof CommandParameter parameter
				&& FeatureMaps.isReferredTo(parameter.getValue()))).toList();
		if (sibling != null) {
			descriptors = descriptors.stream().filter(each -> !(each instanceof CommandParameter parameter
					&& parameter.getEStructuralFeature() instanceof EReference reference && isGrouped(owner, reference)))
					.toList();
		}
		PresentationAdapterFactory.initializeNewChildren(owner, descriptors);
		return descriptors;
	}

	private boolean isGrouped(EObject owner, EReference reference) {
		Grouping grouping = factory.getPresentation().getGrouping(owner.eClass(), reference);
		return grouping != null && grouping.isGrouped();
	}

	@Override
	public List<IItemPropertyDescriptor> getPropertyDescriptors(Object object) {
		List<IItemPropertyDescriptor> descriptors = super.getPropertyDescriptors(object);
		if (!(object instanceof EObject eObject) || descriptors == null) {
			return descriptors;
		}
		List<IItemPropertyDescriptor> shaped = new ArrayList<>(descriptors.size());
		for (IItemPropertyDescriptor descriptor : descriptors) {
			shaped.add(factory.shape(eObject, descriptor));
		}
		return shaped;
	}

	@Override
	public IItemPropertyDescriptor getPropertyDescriptor(Object object, Object propertyId) {
		IItemPropertyDescriptor descriptor = super.getPropertyDescriptor(object, propertyId);
		return object instanceof EObject eObject && descriptor != null ? factory.shape(eObject, descriptor)
				: descriptor;
	}

	@Override
	public String getColumnText(Object object, int columnIndex) {
		return columnIndex == 0 ? getText(object) : super.getColumnText(object, columnIndex);
	}

	/**
	 * The navigator shows an ordered reference in its own order, so its values
	 * are not moved within it, such as by dragging.
	 */
	@Override
	public org.eclipse.emf.common.command.Command createCommand(Object object, EditingDomain domain,
			Class<? extends org.eclipse.emf.common.command.Command> commandClass, CommandParameter parameter) {
		if (commandClass == org.eclipse.emf.edit.command.MoveCommand.class
				&& parameter.getEStructuralFeature() instanceof EReference reference
				&& factory.getPresentation().getOrder(reference) != null) {
			return org.eclipse.emf.common.command.UnexecutableCommand.INSTANCE;
		}
		return super.createCommand(object, domain, commandClass, parameter);
	}

	@Override
	public Object getImage(Object object) {
		return factory.getImage(object);
	}

	@Override
	public Object getColumnImage(Object object, int columnIndex) {
		return columnIndex == 0 ? getImage(object) : super.getColumnImage(object, columnIndex);
	}

	// Adapter is implemented only because DecoratorAdapterFactory.adapt(Notifier, Object)
	// casts its result to Adapter. The decorator is never attached to a notifier.

	@Override
	public Notifier getTarget() {
		return null;
	}

	@Override
	public void setTarget(Notifier newTarget) {
		// Not attached to notifiers.
	}

	@Override
	public boolean isAdapterForType(Object type) {
		return factory.isFactoryForType(type);
	}
}

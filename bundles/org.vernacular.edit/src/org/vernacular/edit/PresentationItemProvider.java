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

import org.eclipse.emf.common.notify.Adapter;
import org.eclipse.emf.common.notify.Notifier;
import org.eclipse.emf.edit.provider.IEditingDomainItemProvider;
import org.eclipse.emf.edit.provider.IItemColorProvider;
import org.eclipse.emf.edit.provider.IItemFontProvider;
import org.eclipse.emf.edit.provider.IItemLabelProvider;
import org.eclipse.emf.edit.provider.IItemPropertySource;
import org.eclipse.emf.edit.provider.IStructuredItemContentProvider;
import org.eclipse.emf.edit.provider.ITableItemColorProvider;
import org.eclipse.emf.edit.provider.ITableItemFontProvider;
import org.eclipse.emf.edit.provider.ITableItemLabelProvider;
import org.eclipse.emf.edit.provider.ITreeItemContentProvider;
import org.eclipse.emf.edit.provider.ItemProviderDecorator;

/**
 * Decorates an object's item provider with its {@link Presentation}.
 */
public class PresentationItemProvider extends ItemProviderDecorator implements IEditingDomainItemProvider,
		IStructuredItemContentProvider, ITreeItemContentProvider, IItemLabelProvider, IItemPropertySource,
		ITableItemLabelProvider, IItemColorProvider, IItemFontProvider, ITableItemColorProvider,
		ITableItemFontProvider, Adapter {

	protected final PresentationAdapterFactory factory;

	public PresentationItemProvider(PresentationAdapterFactory factory) {
		super(factory);
		this.factory = factory;
	}

	@Override
	public String getText(Object object) {
		return factory.getText(object);
	}

	@Override
	public String getColumnText(Object object, int columnIndex) {
		return columnIndex == 0 ? getText(object) : super.getColumnText(object, columnIndex);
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

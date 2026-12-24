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

import org.eclipse.emf.common.notify.AdapterFactory;
import org.eclipse.emf.common.notify.Notification;
import org.eclipse.emf.edit.provider.DecoratorAdapterFactory;
import org.eclipse.emf.edit.provider.IChangeNotifier;
import org.eclipse.emf.edit.provider.INotifyChangedListener;
import org.eclipse.emf.edit.provider.ItemProviderDecorator;

/**
 * Item providers laid over others, such as overlays drawn on their icons, that
 * pass on every notification of the ones below.
 * <p>
 * EMF's own decorators pass on only what an object's item provider sends. A
 * {@link PresentationAdapterFactory} also sends updates of its own, such as for
 * a label that shows another object, or a decorator that depends on an
 * ancestor. A layer listens to the whole factory below instead, and its item
 * providers extend {@link LayerDecorator}, so that nothing arrives twice.
 */
public abstract class LayerAdapterFactory extends DecoratorAdapterFactory {

	private final INotifyChangedListener relay = this::fireNotifyChanged;

	/** @param decorated the item providers below */
	protected LayerAdapterFactory(AdapterFactory decorated) {
		super(decorated);
		listen(decorated, true);
	}

	@Override
	public void setDecoratedAdapterFactory(AdapterFactory decorated) {
		listen(getDecoratedAdapterFactory(), false);
		super.setDecoratedAdapterFactory(decorated);
		listen(decorated, true);
	}

	private void listen(AdapterFactory factory, boolean on) {
		if (factory instanceof IChangeNotifier notifier) {
			if (on) {
				notifier.addListener(relay);
			} else {
				notifier.removeListener(relay);
			}
		}
	}

	@Override
	public void dispose() {
		listen(getDecoratedAdapterFactory(), false);
		super.dispose();
	}

	/** An item provider of a layer: the layer, not it, passes on what the one below sends. */
	public static class LayerDecorator extends ItemProviderDecorator {

		public LayerDecorator(LayerAdapterFactory factory) {
			super(factory);
		}

		@Override
		public void notifyChanged(Notification notification) {
			if (((LayerAdapterFactory) adapterFactory).getDecoratedAdapterFactory() instanceof IChangeNotifier) {
				if (changeNotifier != null) {
					changeNotifier.fireNotifyChanged(notification);
				}
			} else {
				super.notifyChanged(notification);
			}
		}
	}
}

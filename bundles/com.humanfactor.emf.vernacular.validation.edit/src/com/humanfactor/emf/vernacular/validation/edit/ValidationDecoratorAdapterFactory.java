/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.validation.edit;

import java.net.URL;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

import org.eclipse.emf.common.notify.Adapter;
import org.eclipse.emf.common.notify.AdapterFactory;
import org.eclipse.emf.common.notify.Notifier;
import org.eclipse.emf.common.notify.Notification;
import org.eclipse.emf.common.notify.impl.NotificationImpl;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.ResourceSet;
import org.eclipse.emf.edit.provider.DecoratorAdapterFactory;
import org.eclipse.emf.edit.provider.IEditingDomainItemProvider;
import org.eclipse.emf.edit.provider.IItemColorProvider;
import org.eclipse.emf.edit.provider.IItemFontProvider;
import org.eclipse.emf.edit.provider.IItemLabelProvider;
import org.eclipse.emf.edit.provider.IItemPropertySource;
import org.eclipse.emf.edit.provider.IItemProviderDecorator;
import org.eclipse.emf.edit.provider.IStructuredItemContentProvider;
import org.eclipse.emf.edit.provider.ITableItemColorProvider;
import org.eclipse.emf.edit.provider.ITableItemFontProvider;
import org.eclipse.emf.edit.provider.ITableItemLabelProvider;
import org.eclipse.emf.edit.provider.ITreeItemContentProvider;
import org.eclipse.emf.edit.provider.IItemStyledLabelProvider;
import org.eclipse.emf.edit.provider.ItemProviderDecorator;
import org.eclipse.emf.edit.provider.StyledString;
import org.eclipse.emf.edit.provider.ViewerNotification;
import com.humanfactor.emf.vernacular.edit.IItemToolTipProvider;
import com.humanfactor.emf.vernacular.edit.PresentationAdapterFactory;
import com.humanfactor.emf.vernacular.edit.decorate.Corner;
import com.humanfactor.emf.vernacular.edit.decorate.DecoratedImage;
import com.humanfactor.emf.vernacular.edit.decorate.Decoration;
import com.humanfactor.emf.vernacular.validation.tracking.ValidationListener;
import com.humanfactor.emf.vernacular.validation.tracking.ValidationTracker;

/**
 * Wraps an adapter factory so every item provider's icon shows the worst
 * validation severity of its object and everything below it, without changing
 * the item providers themselves.
 * <p>
 * Non-model intermediaries (grouping nodes that are not {@link EObject}s) show
 * the worst severity of their children. When a severity changes, the factory
 * sends viewers a label update for the object and any intermediaries above it.
 *
 * <pre>
 * AdapterFactory decorated = new ValidationDecoratorAdapterFactory(composedAdapterFactory, tracker);
 * viewer.setLabelProvider(new AdapterFactoryLabelProvider(decorated));
 * viewer.setContentProvider(new AdapterFactoryContentProvider(decorated));
 * </pre>
 */
public class ValidationDecoratorAdapterFactory extends DecoratorAdapterFactory implements ValidationListener {

	private static final int MAX_INTERMEDIARY_DEPTH = 32;

	private final ValidationTracker tracker;
	private final Map<Integer, Object> overlays = new ConcurrentHashMap<>();
	private volatile Corner overlayCorner = Corner.BOTTOM_LEFT;
	private volatile int overlayPriority = 100;

	public ValidationDecoratorAdapterFactory(AdapterFactory decoratedAdapterFactory, ValidationTracker tracker) {
		super(decoratedAdapterFactory);
		this.tracker = Objects.requireNonNull(tracker, "tracker");
		overlays.put(Diagnostic.ERROR, icon("error_ovr.png"));
		overlays.put(Diagnostic.WARNING, icon("warning_ovr.png"));
		overlays.put(Diagnostic.INFO, icon("info_ovr.png"));
		tracker.addListener(this);
	}

	public ValidationTracker getTracker() {
		return tracker;
	}

	/**
	 * Replaces the overlay image for a severity. The image may be anything EMF's
	 * image registry accepts, such as a {@link URL}.
	 */
	public void setOverlay(int severity, Object image) {
		if (image == null) {
			overlays.remove(severity);
		} else {
			overlays.put(severity, image);
		}
	}

	/**
	 * Returns the overlay image for a severity, or {@code null} for none.
	 */
	public Object getOverlay(int severity) {
		return overlays.get(severity);
	}

	/** Returns the corner the overlay is drawn in; bottom left unless set. */
	public Corner getOverlayCorner() {
		return overlayCorner;
	}

	/**
	 * Sets the corner the overlay is drawn in, and its priority there against
	 * the {@link com.humanfactor.emf.vernacular.edit.Presentation#decorate decorators} the
	 * application declares: the decoration with the highest priority is drawn
	 * in each corner. The priority is 100 unless set.
	 */
	public void setOverlayCorner(Corner corner, int priority) {
		overlayCorner = Objects.requireNonNull(corner, "corner");
		overlayPriority = priority;
	}

	/** Returns the overlay's priority in its corner. */
	public int getOverlayPriority() {
		return overlayPriority;
	}

	/**
	 * Returns the worst severity to show for a tree element: from the tracker for
	 * model objects, and from the children for intermediaries.
	 */
	public int getSeverity(Object element) {
		return severity(element, 0);
	}

	/**
	 * Returns an image with the overlay for a severity drawn in the
	 * {@link #getOverlayCorner() overlay's corner}, or the image itself when
	 * there is no overlay. Decorations already on the image stay in their
	 * corners.
	 */
	public Object overlay(Object image, int severity) {
		Object overlay = overlays.get(severity);
		if (image == null || overlay == null) {
			return image;
		}
		return DecoratedImage.decorate(image, List.of(new Decoration(overlay, overlayCorner, overlayPriority)));
	}

	@Override
	protected IItemProviderDecorator createItemProviderDecorator(Object target, Object type) {
		return new Decorator(this);
	}

	@Override
	public void severityChanged(EObject object, int oldSeverity, int newSeverity) {
		fireLabelUpdate(object);
		Object element = object;
		for (int i = 0; i < MAX_INTERMEDIARY_DEPTH; i++) {
			Object parent = parentOf(element);
			if (parent == null || parent instanceof EObject) {
				break;
			}
			fireLabelUpdate(parent);
			if (parent instanceof Resource || parent instanceof ResourceSet) {
				// A root object's tree parent; nothing above it shows this object's severity.
				break;
			}
			element = parent;
		}
	}

	@Override
	public void dispose() {
		tracker.removeListener(this);
		super.dispose();
	}

	private int severity(Object element, int depth) {
		if (element instanceof EObject object) {
			return tracker.getSeverity(object);
		}
		if (depth >= MAX_INTERMEDIARY_DEPTH
				|| !(decoratedAdapterFactory.adapt(element, ITreeItemContentProvider.class) instanceof ITreeItemContentProvider tree)) {
			return Diagnostic.OK;
		}
		int worst = Diagnostic.OK;
		Collection<?> children = tree.getChildren(element);
		if (children != null) {
			for (Object child : children) {
				worst = Math.max(worst, severity(child, depth + 1));
				if (worst >= Diagnostic.ERROR) {
					break;
				}
			}
		}
		return worst;
	}

	private Object parentOf(Object element) {
		if (decoratedAdapterFactory.adapt(element, ITreeItemContentProvider.class) instanceof ITreeItemContentProvider tree) {
			return tree.getParent(element);
		}
		return null;
	}

	private void fireLabelUpdate(Object element) {
		Notification change = new NotificationImpl(Notification.SET, null, null) {
			@Override
			public Object getNotifier() {
				return element;
			}
		};
		fireNotifyChanged(new ViewerNotification(change, element, false, true));
	}

	@Override
	public boolean isFactoryForType(Object type) {
		return PresentationAdapterFactory.isLabelExtension(type) || super.isFactoryForType(type);
	}

	@Override
	public Object adapt(Object target, Object type) {
		if (PresentationAdapterFactory.isLabelExtension(type)) {
			Object adapter = super.adapt(target, IItemLabelProvider.class);
			return ((Class<?>) type).isInstance(adapter) ? adapter : null;
		}
		return super.adapt(target, type);
	}

	private static URL icon(String name) {
		return ValidationDecoratorAdapterFactory.class.getResource("/icons/ovr16/" + name);
	}

	/**
	 * Adds the validation overlay to the decorated item provider's image.
	 */
	static final class Decorator extends ItemProviderDecorator implements IEditingDomainItemProvider,
			IStructuredItemContentProvider, ITreeItemContentProvider, IItemLabelProvider, IItemPropertySource,
			ITableItemLabelProvider, IItemColorProvider, IItemFontProvider, ITableItemColorProvider,
			ITableItemFontProvider, IItemStyledLabelProvider, IItemToolTipProvider, Adapter {

		private final ValidationDecoratorAdapterFactory factory;

		Decorator(ValidationDecoratorAdapterFactory factory) {
			super(factory);
			this.factory = factory;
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

		@Override
		public Object getStyledText(Object object) {
			return decoratedItemProvider instanceof IItemStyledLabelProvider styled ? styled.getStyledText(object)
					: new StyledString(getText(object));
		}

		@Override
		public String getToolTipText(Object object) {
			return decoratedItemProvider instanceof IItemToolTipProvider tooltips ? tooltips.getToolTipText(object)
					: null;
		}

		@Override
		public Object getImage(Object object) {
			return factory.overlay(super.getImage(object), factory.getSeverity(object));
		}

		@Override
		public Object getColumnImage(Object object, int columnIndex) {
			Object image = super.getColumnImage(object, columnIndex);
			return columnIndex == 0 ? factory.overlay(image, factory.getSeverity(object)) : image;
		}
	}
}

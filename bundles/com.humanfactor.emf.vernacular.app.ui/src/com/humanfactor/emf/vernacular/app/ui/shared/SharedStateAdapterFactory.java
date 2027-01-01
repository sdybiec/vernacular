/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.app.ui.shared;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.Predicate;
import java.util.function.Supplier;

import org.eclipse.emf.common.notify.Adapter;
import org.eclipse.emf.common.notify.AdapterFactory;
import org.eclipse.emf.common.notify.Notification;
import org.eclipse.emf.common.notify.Notifier;
import org.eclipse.emf.common.notify.impl.NotificationImpl;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.edit.provider.IEditingDomainItemProvider;
import org.eclipse.emf.edit.provider.IItemColorProvider;
import org.eclipse.emf.edit.provider.IItemFontProvider;
import org.eclipse.emf.edit.provider.IItemLabelProvider;
import org.eclipse.emf.edit.provider.IItemPropertySource;
import org.eclipse.emf.edit.provider.IItemProviderDecorator;
import org.eclipse.emf.edit.provider.IItemStyledLabelProvider;
import org.eclipse.emf.edit.provider.IStructuredItemContentProvider;
import org.eclipse.emf.edit.provider.ITableItemColorProvider;
import org.eclipse.emf.edit.provider.ITableItemFontProvider;
import org.eclipse.emf.edit.provider.ITableItemLabelProvider;
import org.eclipse.emf.edit.provider.ITreeItemContentProvider;
import org.eclipse.emf.edit.provider.StyledString;
import org.eclipse.emf.edit.provider.ViewerNotification;
import org.eclipse.osgi.util.NLS;
import com.humanfactor.emf.vernacular.edit.IItemToolTipProvider;
import com.humanfactor.emf.vernacular.edit.LayerAdapterFactory;
import com.humanfactor.emf.vernacular.edit.PresentationAdapterFactory;
import com.humanfactor.emf.vernacular.edit.decorate.Corner;
import com.humanfactor.emf.vernacular.edit.decorate.DecoratedImage;
import com.humanfactor.emf.vernacular.edit.decorate.Decoration;

import com.humanfactor.emf.bindery.core.EDocument;
import com.humanfactor.emf.bindery.core.EDocumentLocks;
import com.humanfactor.emf.bindery.core.EDocumentObjectState;
import com.humanfactor.emf.bindery.ui.EDocumentImages;
import com.humanfactor.emf.vernacular.app.ui.messages.Messages;

/**
 * Adds Bindery's state overlays to the icons of a shared model's objects: New
 * and Changed in the top left, Conflict in the top right, and the lock overlays
 * in the bottom right, as a Bindery editor draws them; and Out of date in the
 * top right of the model's top objects, where the engine tells
 * ({@link #setOutOfDate}). They join the
 * application's decorators and validation's overlay through the decorator
 * layer, one decoration per corner by priority, and each can be moved with
 * {@link #setOverlay}. Objects in a model that isn't shared, and objects not
 * yet loaded, get none.
 * <p>
 * A state changes without a notification, such as when Commit makes every
 * object clean, so {@link #refresh()} checks the objects shown so far again and
 * updates the labels of those whose overlays changed.
 */
public class SharedStateAdapterFactory extends LayerAdapterFactory {

	/** The overlays drawn. */
	public enum Overlay {
		/** Created and not yet committed. */
		NEW,
		/** Changed and not yet committed. */
		CHANGED,
		/** Changed by another user as well. */
		CONFLICT,
		/** Locked by this user. */
		LOCKED_BY_YOU,
		/** Locked by another user; outranks {@link #LOCKED_BY_YOU}. */
		LOCKED_BY_OTHERS,
		/**
		 * On the model's top objects, the server has a newer version than the
		 * local copy, until Update or Sync brings it in; Conflict outranks it.
		 */
		OUT_OF_DATE
	}

	/** Above validation's overlay, so a shared state shows in a corner they share. */
	public static final int DEFAULT_PRIORITY = 150;

	private record Placement(Object image, Corner corner, int priority) {
	}

	private final Supplier<EDocument> document;
	private final Map<Overlay, Placement> placements = Collections.synchronizedMap(new EnumMap<>(Overlay.class));
	/** The objects of {@link #followed} shown so far, with their overlays. */
	private final Map<EObject, Set<Overlay>> shown = Collections.synchronizedMap(new WeakHashMap<>());
	/** Guarded by {@link #shown}. */
	private EDocument followed;
	private volatile Predicate<EDocument> outOfDate = shared -> false;

	/**
	 * @param decorated the item providers below
	 * @param document  the open Bindery document, or {@code null} while none is
	 *                  open
	 */
	public SharedStateAdapterFactory(AdapterFactory decorated, Supplier<EDocument> document) {
		super(decorated);
		this.document = Objects.requireNonNull(document, "document");
		EDocumentImages images = EDocumentImages.getDefault();
		place(Overlay.NEW, images.getOverlay(EDocumentObjectState.NEW), Corner.TOP_LEFT);
		place(Overlay.CHANGED, images.getOverlay(EDocumentObjectState.CHANGED), Corner.TOP_LEFT);
		place(Overlay.CONFLICT, images.getOverlay(EDocumentObjectState.CONFLICT), Corner.TOP_RIGHT);
		place(Overlay.LOCKED_BY_YOU, images.get("ovr_locked_by_you"), Corner.BOTTOM_RIGHT);
		place(Overlay.LOCKED_BY_OTHERS, images.get("ovr_locked_by_others"), Corner.BOTTOM_RIGHT);
		placements.put(Overlay.OUT_OF_DATE,
				new Placement(images.get("ovr_out_of_date"), Corner.TOP_RIGHT, DEFAULT_PRIORITY - 1));
	}

	/**
	 * Tells whether the open document is out of date, for the Out of date
	 * overlay on its top objects. Bindery's document interface doesn't say, so
	 * the engine's own front end supplies it, such as Vellum's; by default
	 * never.
	 */
	public void setOutOfDate(Predicate<EDocument> outOfDate) {
		this.outOfDate = Objects.requireNonNull(outOfDate, "outOfDate");
		refresh();
	}

	private void place(Overlay overlay, Object image, Corner corner) {
		placements.put(overlay, new Placement(image, corner, DEFAULT_PRIORITY));
	}

	/**
	 * Draws an overlay with another image, in another corner or with another
	 * priority; a {@code null} image draws none.
	 */
	public void setOverlay(Overlay overlay, Object image, Corner corner, int priority) {
		placements.put(Objects.requireNonNull(overlay, "overlay"),
				new Placement(image, Objects.requireNonNull(corner, "corner"), priority));
		refreshAll();
	}

	/** "Locked by Bo" for an object another user has locked, "Locked by you" for yours; else {@code null}. */
	public String lockToolTip(Object object) {
		EDocument shared = document.get();
		if (!(object instanceof EObject eObject) || shared == null || !shared.isOpen() || shared.getLocks() == null) {
			return null;
		}
		EDocumentLocks locks = shared.getLocks();
		return switch (locks.getLockState(eObject)) {
		case OTHERS -> {
			String holder = locks.getLockHolder(eObject);
			yield holder == null || holder.isBlank() ? Messages.SharedStateAdapterFactory_lockedByAnotherUser
					: NLS.bind(Messages.SharedStateAdapterFactory_lockedBy, holder);
		}
		case YOURS -> Messages.SharedStateAdapterFactory_lockedByYou;
		case NONE -> null;
		};
	}

	/** @return the overlays an object shows now; none for anything but a shared model's object */
	public Set<Overlay> getOverlays(Object object) {
		EDocument shared = document.get();
		if (!(object instanceof EObject eObject) || shared == null || !shared.isOpen()
				|| shared.getConflicts() == null) {
			return Set.of();
		}
		Set<Overlay> overlays = EnumSet.noneOf(Overlay.class);
		EDocumentObjectState state = shared.getObjectState(eObject);
		if (state == EDocumentObjectState.NEW) {
			overlays.add(Overlay.NEW);
		} else if (state == EDocumentObjectState.CHANGED) {
			overlays.add(Overlay.CHANGED);
		} else if (state == EDocumentObjectState.CONFLICT) {
			overlays.add(Overlay.CONFLICT);
		}
		if (eObject.eContainer() == null && eObject.eResource() == shared.getRootResource()
				&& outOfDate.test(shared)) {
			overlays.add(Overlay.OUT_OF_DATE);
		}
		EDocumentLocks locks = shared.getLocks();
		EDocumentLocks.LockState lock = locks == null ? EDocumentLocks.LockState.NONE : locks.getLockState(eObject);
		if (lock == EDocumentLocks.LockState.OTHERS) {
			overlays.add(Overlay.LOCKED_BY_OTHERS);
		} else if (lock == EDocumentLocks.LockState.YOURS) {
			overlays.add(Overlay.LOCKED_BY_YOU);
		}
		return overlays;
	}

	/** Adds an object's overlays to its icon, and remembers them for {@link #refresh()}. */
	public Object decorate(Object image, Object object) {
		Set<Overlay> overlays = getOverlays(object);
		if (object instanceof EObject eObject) {
			remember(eObject, overlays);
		}
		if (image == null || overlays.isEmpty()) {
			return image;
		}
		List<Decoration> decorations = new ArrayList<>();
		for (Overlay overlay : overlays) {
			Placement placement = placements.get(overlay);
			if (placement != null && placement.image() != null) {
				decorations.add(new Decoration(placement.image(), placement.corner(), placement.priority()));
			}
		}
		return DecoratedImage.decorate(image, decorations);
	}

	private void remember(EObject object, Set<Overlay> overlays) {
		synchronized (shown) {
			EDocument shared = follow();
			Resource resource = object.eResource();
			if (shared == null || !shared.isOpen() || resource == null
					|| resource.getResourceSet() != shared.getEditingDomain().getResourceSet()) {
				return; // nothing to refresh, or a view still shows the model that was open before
			}
			if (overlays.isEmpty()) {
				shown.putIfAbsent(object, overlays);
			} else {
				shown.put(object, overlays);
			}
		}
	}

	/** Forgets the objects of a document that isn't open any more: those of a closed CDO model can't be read. */
	private EDocument follow() {
		EDocument shared = document.get();
		if (shared != followed) {
			shown.clear();
			followed = shared;
		}
		return shared;
	}

	/**
	 * Checks the objects shown so far again, and updates the label of each one
	 * whose overlays changed, such as after Commit, Rollback or another user's
	 * commit. Call it on the display thread.
	 */
	public void refresh() {
		List<EObject> changed = new ArrayList<>();
		synchronized (shown) {
			follow();
			for (Map.Entry<EObject, Set<Overlay>> entry : shown.entrySet()) {
				Set<Overlay> now = getOverlays(entry.getKey());
				if (!now.equals(entry.getValue())) {
					entry.setValue(now);
					changed.add(entry.getKey());
				}
			}
		}
		changed.forEach(this::fireLabelUpdate);
	}

	private void refreshAll() {
		List<EObject> all;
		synchronized (shown) {
			follow();
			all = new ArrayList<>(shown.keySet());
		}
		all.forEach(this::fireLabelUpdate);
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
	protected IItemProviderDecorator createItemProviderDecorator(Object target, Object type) {
		return new Decorator(this);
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

	/** Adds the state overlays to the decorated item provider's image. */
	static final class Decorator extends LayerDecorator implements IEditingDomainItemProvider,
			IStructuredItemContentProvider, ITreeItemContentProvider, IItemLabelProvider, IItemPropertySource,
			ITableItemLabelProvider, IItemColorProvider, IItemFontProvider, ITableItemColorProvider,
			ITableItemFontProvider, IItemStyledLabelProvider, IItemToolTipProvider, Adapter {

		private final SharedStateAdapterFactory factory;

		Decorator(SharedStateAdapterFactory factory) {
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
			String own = decoratedItemProvider instanceof IItemToolTipProvider tooltips
					? tooltips.getToolTipText(object)
					: null;
			String lock = factory.lockToolTip(object);
			return lock == null ? own : own == null || own.isBlank() ? lock : own + "\n" + lock;
		}

		@Override
		public Object getImage(Object object) {
			return factory.decorate(super.getImage(object), object);
		}

		@Override
		public Object getColumnImage(Object object, int columnIndex) {
			Object image = super.getColumnImage(object, columnIndex);
			return columnIndex == 0 ? factory.decorate(image, object) : image;
		}
	}
}

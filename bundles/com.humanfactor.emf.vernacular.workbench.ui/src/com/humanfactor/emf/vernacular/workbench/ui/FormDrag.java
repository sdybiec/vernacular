/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.workbench.ui;

import java.util.function.Function;
import java.util.function.Supplier;

import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.swt.dnd.ByteArrayTransfer;
import org.eclipse.swt.dnd.DND;
import org.eclipse.swt.dnd.DragSource;
import org.eclipse.swt.dnd.DragSourceAdapter;
import org.eclipse.swt.dnd.DragSourceEvent;
import org.eclipse.swt.dnd.DropTarget;
import org.eclipse.swt.dnd.DropTargetListener;
import org.eclipse.swt.dnd.Transfer;
import org.eclipse.swt.dnd.TransferData;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;

import com.humanfactor.emf.vernacular.workbench.FormDesign.Item;

/**
 * Dragging a part of a form, or a feature that isn't placed yet, within one
 * Form Designer. What a drop does is done when the drag has finished, since it
 * draws the form afresh, and so disposes the control that the drag started from.
 */
final class FormDrag {

	/**
	 * A type of its own, which nothing else takes. It must not be text, or anything
	 * that other views drop: GTK's text boxes take dropped text even while disabled.
	 */
	private static final class PartTransfer extends ByteArrayTransfer {

		static final Transfer INSTANCE = new PartTransfer();

		private static final String TYPE = "vernacular-form-part";
		private static final int ID = registerType(TYPE);

		@Override
		protected int[] getTypeIds() {
			return new int[] { ID };
		}

		@Override
		protected String[] getTypeNames() {
			return new String[] { TYPE };
		}

		/** Hands over a mark only: what is dragged stays in the view. */
		@Override
		protected void javaToNative(Object object, TransferData transferData) {
			super.javaToNative(new byte[] { 1 }, transferData);
		}
	}

	private final Runnable finished;
	private Object dragged;
	private Runnable drop;

	/** @param finished run when a drag has ended, wherever */
	FormDrag(Runnable finished) {
		this.finished = finished;
	}

	/** The {@link Item} or {@link EStructuralFeature} being dragged, or {@code null}. */
	Object getDragged() {
		return dragged;
	}

	/** Has something done once the drag has finished. */
	void dropped(Runnable change) {
		drop = change;
	}

	/** Lets a control be dragged from. @param at what is at a point of the display, or {@code null} */
	void from(Control control, Function<Point, Object> at) {
		DragSource source = new DragSource(control, DND.DROP_MOVE);
		source.setTransfer(PartTransfer.INSTANCE);
		source.addDragListener(new DragSourceAdapter() {
			@Override
			public void dragStart(DragSourceEvent event) {
				drop = null;
				dragged = at.apply(control.toDisplay(event.x, event.y));
				event.doit = dragged != null;
			}

			@Override
			public void dragSetData(DragSourceEvent event) {
				event.data = dragged;
			}

			@Override
			public void dragFinished(DragSourceEvent event) {
				Runnable change = drop;
				drop = null;
				dragged = null;
				finished.run();
				if (change != null) {
					control.getDisplay().asyncExec(change);
				}
			}
		});
	}

	/**
	 * Lets a control be dropped on, and everything in it: GTK's text boxes would
	 * keep a drop from what they are in.
	 */
	static void onto(Control control, Supplier<? extends DropTargetListener> listeners) {
		if (control.getData(DND.DROP_TARGET_KEY) == null) {
			DropTarget target = new DropTarget(control, DND.DROP_MOVE);
			target.setTransfer(PartTransfer.INSTANCE);
			target.addDropListener(listeners.get());
		}
		if (control instanceof Composite composite) {
			for (Control child : composite.getChildren()) {
				onto(child, listeners);
			}
		}
	}

	static Transfer getTransfer() {
		return PartTransfer.INSTANCE;
	}
}

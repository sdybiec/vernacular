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

import java.util.function.Supplier;

import org.eclipse.jface.util.LocalSelectionTransfer;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.swt.dnd.DragSourceAdapter;
import org.eclipse.swt.dnd.DragSourceEvent;

import com.humanfactor.emf.vernacular.icons.LibraryEntry;

/** Dragging an icon out of the icon library. */
final class LibraryDrag extends DragSourceAdapter {

	private final Supplier<LibraryEntry> icon;

	/** @param icon gives the icon to drag, or {@code null} for none */
	LibraryDrag(Supplier<LibraryEntry> icon) {
		this.icon = icon;
	}

	/** The library icon being dragged, or {@code null}. */
	static LibraryEntry getIcon() {
		return LocalSelectionTransfer.getTransfer().getSelection() instanceof IStructuredSelection selection
				&& selection.getFirstElement() instanceof LibraryEntry entry ? entry : null;
	}

	@Override
	public void dragStart(DragSourceEvent event) {
		LibraryEntry dragged = icon.get();
		event.doit = dragged != null;
		if (event.doit) {
			LocalSelectionTransfer.getTransfer().setSelection(new StructuredSelection(dragged));
		}
	}

	@Override
	public void dragSetData(DragSourceEvent event) {
		event.data = LocalSelectionTransfer.getTransfer().getSelection();
	}

	@Override
	public void dragFinished(DragSourceEvent event) {
		LocalSelectionTransfer.getTransfer().setSelection(null);
	}
}

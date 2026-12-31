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

import java.util.function.Supplier;

import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.emf.edit.ui.action.RedoAction;
import org.eclipse.emf.edit.ui.action.UndoAction;
import org.eclipse.jface.action.Action;
import org.eclipse.jface.action.IAction;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Event;
import org.eclipse.ui.IActionBars;
import org.eclipse.ui.IWorkbenchPartSite;
import org.eclipse.ui.actions.ActionFactory;
import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.app.ui.messages.Messages;

/**
 * The Edit menu's actions that a part brings for the document it shows, so
 * they work in any workbench: Undo and Redo for views without an editing
 * context menu, and Find where no Vernacular application offers its own.
 */
public final class PartActions {

	private final IActionBars bars;
	private final UndoAction undo = new UndoAction() {
		@Override
		public void run() {
			leaveField();
			update();
			if (isEnabled()) {
				super.run();
			}
		}
	};
	private final RedoAction redo = new RedoAction();
	private final Control area;
	private EditingDomain domain;
	private boolean disposed;

	/** @param area the part's controls: Undo first takes over text still being typed in them */
	public PartActions(IActionBars bars, Control area) {
		this.bars = bars;
		this.area = area;
		undo.setEnabled(false);
		redo.setEnabled(false);
	}

	/** Undoes and redoes in the open model of a document, or nowhere for {@code null}. */
	public void setDocument(ModelDocument document) {
		if (disposed) {
			return;
		}
		domain = document == null || !document.isOpen() ? null : document.getEditingDomain();
		undo.setEditingDomain(domain);
		redo.setEditingDomain(domain);
		bars.setGlobalActionHandler(ActionFactory.UNDO.getId(), domain == null ? null : undo);
		bars.setGlobalActionHandler(ActionFactory.REDO.getId(), domain == null ? null : redo);
		bars.updateActionBars();
		update();
	}

	/** Leaves the action bars alone from now on: their part is closing. */
	public void dispose() {
		disposed = true;
		domain = null;
	}

	/** Follows a change on the command stack. */
	public void update() {
		if (domain != null) {
			undo.update();
			redo.update();
		}
	}

	/** Sets text still being typed as leaving its field does, so Undo undoes it rather than what came before. */
	private void leaveField() {
		Control focus = area.isDisposed() ? null : area.getDisplay().getFocusControl();
		for (Control at = focus; at != null; at = at.getParent()) {
			if (at == area) {
				focus.notifyListeners(SWT.FocusOut, new Event());
				return;
			}
		}
	}

	/** Gives a part Edit &gt; Find for the document it shows, unless a running application has it. */
	public static void addFind(IActionBars bars, IWorkbenchPartSite site, Supplier<ModelDocument> document) {
		if (ModelWorkbenchAdvisor.getRunning() != null) {
			return;
		}
		IAction find = new Action(Messages.PartActions_find) {
			@Override
			public void run() {
				ModelDocument searched = document.get();
				if (searched != null) {
					DocumentFind.ask(searched, site, DocumentHost.getInteraction(searched), site::getPage);
				}
			}
		};
		find.setActionDefinitionId("org.eclipse.ui.edit.findReplace");
		bars.setGlobalActionHandler(ActionFactory.FIND.getId(), find);
	}
}

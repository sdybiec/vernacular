/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.vernacular.validation.ui;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import org.eclipse.emf.common.ui.viewer.IViewerProvider;
import org.eclipse.emf.edit.domain.AdapterFactoryEditingDomain;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.emf.edit.domain.IEditingDomainProvider;
import org.eclipse.jface.dialogs.MessageDialog;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.ui.IEditorPart;
import org.eclipse.ui.IPartListener2;
import org.eclipse.ui.IWorkbenchPart;
import org.eclipse.ui.IWorkbenchPartReference;
import org.eclipse.ui.part.ISetSelectionTarget;
import org.eclipse.ui.part.ViewPart;
import org.vernacular.validation.edit.FixCommands;
import org.vernacular.validation.tracking.ProblemList;
import org.vernacular.validation.tracking.ProblemList.Problem;
import org.vernacular.validation.tracking.ValidationTracker;

/**
 * The Model Problems view: lists the problems of the active editor's model.
 * <p>
 * An editor takes part by adapting to {@link ValidationTracker}. Opening a
 * problem selects its element in the editor, if the editor is an
 * {@link ISetSelectionTarget} or an {@link IViewerProvider}. Element names
 * and icons come from the editor's adapter factory when its editing domain
 * is an {@link AdapterFactoryEditingDomain}. Quick fixes from the context menu
 * run on the editor's command stack, so they can be undone, when the editor is
 * an {@link IEditingDomainProvider}.
 */
public class ProblemsView extends ViewPart {

	/** The view's id. */
	public static final String ID = "org.vernacular.validation.ui.problems";

	private final Map<IEditorPart, ProblemList> lists = new IdentityHashMap<>();
	private ProblemsTable table;
	private IEditorPart editor;

	private final IPartListener2 partListener = new IPartListener2() {
		@Override
		public void partActivated(IWorkbenchPartReference reference) {
			if (reference.getPart(false) instanceof IEditorPart part) {
				show(part);
			}
		}

		@Override
		public void partClosed(IWorkbenchPartReference reference) {
			IWorkbenchPart part = reference.getPart(false);
			if (part instanceof IEditorPart closed) {
				ProblemList list = lists.remove(closed);
				if (closed == editor) {
					show(null);
				}
				if (list != null) {
					list.dispose();
				}
			}
		}
	};

	@Override
	public void createPartControl(Composite parent) {
		table = new ProblemsTable(parent);
		table.addOpenListener(this::open);
		getSite().setSelectionProvider(table.getViewer());
		getSite().getPage().addPartListener(partListener);
		show(getSite().getPage().getActiveEditor());
	}

	@Override
	public void setFocus() {
		table.getViewer().getControl().setFocus();
	}

	@Override
	public void dispose() {
		getSite().getPage().removePartListener(partListener);
		lists.values().forEach(ProblemList::dispose);
		lists.clear();
		super.dispose();
	}

	/** Returns the table, for tests and for subclasses. */
	public ProblemsTable getTable() {
		return table;
	}

	private void show(IEditorPart part) {
		ValidationTracker tracker = part == null ? null : part.getAdapter(ValidationTracker.class);
		if (tracker == null) {
			if (part == null) {
				editor = null;
				table.setInput(null);
			}
			// Keep showing the last model while a non-model editor is active.
			return;
		}
		editor = part;
		ProblemList list = lists.get(part);
		if (list == null || list.getTracker() != tracker) {
			if (list != null) {
				list.dispose();
			}
			list = new ProblemList(tracker);
			lists.put(part, list);
		}
		EditingDomain domain = part instanceof IEditingDomainProvider provider ? provider.getEditingDomain() : null;
		table.setAdapterFactory(
				domain instanceof AdapterFactoryEditingDomain factoryDomain ? factoryDomain.getAdapterFactory() : null);
		table.setFixHandler(domain == null ? null : (problem, fix) -> {
			if (!FixCommands.execute(domain, fix)) {
				MessageDialog.openInformation(getSite().getShell(), "Quick Fix",
						"\"" + fix.getLabel() + "\" can't be applied. The model may be read-only, or it has changed.");
			}
		});
		table.setInput(list);
		setContentDescription(part.getTitle());
	}

	private void open(Problem problem) {
		if (editor == null) {
			return;
		}
		StructuredSelection selection = new StructuredSelection(List.of(problem.object()));
		getSite().getPage().activate(editor);
		ISetSelectionTarget target = editor.getAdapter(ISetSelectionTarget.class);
		if (target == null && editor instanceof ISetSelectionTarget direct) {
			target = direct;
		}
		if (target != null) {
			target.selectReveal(selection);
		} else if (editor instanceof IViewerProvider provider && provider.getViewer() != null) {
			provider.getViewer().setSelection(selection, true);
		}
	}
}

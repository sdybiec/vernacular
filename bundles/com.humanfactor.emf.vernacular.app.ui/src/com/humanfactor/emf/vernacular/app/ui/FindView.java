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

import java.util.List;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.edit.ui.provider.AdapterFactoryLabelProvider;
import org.eclipse.jface.viewers.ArrayContentProvider;
import org.eclipse.jface.viewers.ColumnLabelProvider;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.viewers.TableViewer;
import org.eclipse.jface.viewers.TableViewerColumn;
import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.ui.part.ViewPart;
import com.humanfactor.emf.vernacular.edit.ui.ControlNames;
import com.humanfactor.emf.vernacular.edit.ui.FilesFollower;
import com.humanfactor.emf.vernacular.app.DocumentListener;
import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.app.ui.messages.Messages;
import com.humanfactor.emf.vernacular.edit.find.FindMatch;
import com.humanfactor.emf.vernacular.edit.find.FindResult;
import com.humanfactor.emf.vernacular.edit.ui.ModelItemLabelProvider;

/**
 * Lists what Edit &gt; Find found, and stays open like the Problems view.
 * Opening a match selects and reveals its object in the navigator showing
 * its document, switching to the tab that shows it. Where several documents
 * are open, a navigator that follows the active editor shows the match's
 * document first.
 */
public class FindView extends ViewPart {

	/** The view's id, as {@code plugin.xml} declares it. */
	public static final String ID = "com.humanfactor.emf.vernacular.app.ui.find";

	private TableViewer viewer;
	private AdapterFactoryLabelProvider labels;
	private ModelDocument document;
	private FindResult result;

	private final DocumentListener listener = new DocumentListener() {
		@Override
		public void opened(ModelDocument d) {
			clear();
		}

		@Override
		public void closed(ModelDocument d) {
			clear();
		}
	};

	@Override
	public void createPartControl(Composite parent) {
		viewer = new TableViewer(parent, SWT.SINGLE | SWT.FULL_SELECTION | SWT.H_SCROLL | SWT.V_SCROLL | SWT.VIRTUAL);
		ControlNames.set(viewer.getTable(), Messages.FindView_objectsFound);
		viewer.getTable().setHeaderVisible(true);
		viewer.getTable().setLinesVisible(true);
		viewer.setContentProvider(ArrayContentProvider.getInstance());
		column(Messages.FindView_object, 240, new ColumnLabelProvider() {
			@Override
			public String getText(Object element) {
				return labels == null ? "" : labels.getText(((FindMatch) element).object());
			}

			@Override
			public Image getImage(Object element) {
				return labels == null ? null : labels.getImage(((FindMatch) element).object());
			}
		});
		column(Messages.FindView_matched, 120, new ColumnLabelProvider() {
			@Override
			public String getText(Object element) {
				return ((FindMatch) element).where();
			}
		});
		column(Messages.FindView_in, 200, new ColumnLabelProvider() {
			@Override
			public String getText(Object element) {
				EObject container = ((FindMatch) element).object().eContainer();
				return labels == null || container == null ? "" : labels.getText(container);
			}
		});
		viewer.addOpenListener(event -> {
			if (event.getSelection() instanceof IStructuredSelection selection
					&& selection.getFirstElement() instanceof FindMatch match) {
				open(match);
			}
		});
		getSite().setSelectionProvider(viewer);
		PartActions.addFind(getViewSite().getActionBars(), getSite(), () -> ShownDocument.of(getSite().getPage()));
		FilesFollower.follow(viewer.getControl(), viewer::refresh);
		setContentDescription(Messages.FindView_useEditFindToSearchThe);
	}

	private void column(String title, int width, ColumnLabelProvider provider) {
		TableViewerColumn column = new TableViewerColumn(viewer, SWT.LEFT);
		column.getColumn().setText(title);
		column.getColumn().setWidth(width);
		column.setLabelProvider(provider);
	}

	/** Shows what a search of a document found. */
	public void show(ModelDocument searched, FindResult found) {
		if (document != searched) {
			if (document != null) {
				document.removeListener(listener);
			}
			document = searched;
			document.addListener(listener);
			if (labels != null) {
				labels.dispose();
			}
			labels = new ModelItemLabelProvider(document.getLabelAdapterFactory());
		}
		result = found;
		viewer.setInput(found.matches());
		String description = found.problem() != null ? found.problem() : found.describe();
		for (String note : found.notes()) {
			description += " " + note;
		}
		setContentDescription(description);
	}

	/** The result shown, or {@code null}. */
	public FindResult getResult() {
		return result;
	}

	/** Returns the table, for tests. */
	public TableViewer getViewer() {
		return viewer;
	}

	/**
	 * Selects and reveals a match's object in the navigator showing its
	 * document; does nothing if the object has since been deleted.
	 */
	public void open(FindMatch match) {
		if (document == null || match.object().eResource() == null) {
			return;
		}
		ShownDocument.reveal(getSite().getPage(), document, match.object(), null);
	}

	private void clear() {
		result = null;
		if (viewer != null && !viewer.getControl().isDisposed()) {
			viewer.setInput(List.of());
			setContentDescription(Messages.FindView_useEditFindToSearchThe);
		}
	}

	@Override
	public void setFocus() {
		viewer.getControl().setFocus();
	}

	@Override
	public void dispose() {
		if (document != null) {
			document.removeListener(listener);
		}
		if (labels != null) {
			labels.dispose();
		}
		super.dispose();
	}
}

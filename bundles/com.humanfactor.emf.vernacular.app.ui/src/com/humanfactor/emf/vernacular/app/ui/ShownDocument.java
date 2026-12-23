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

import java.util.Objects;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.ui.IEditorReference;
import org.eclipse.ui.IPartListener2;
import org.eclipse.ui.ISaveablePart;
import org.eclipse.ui.IViewReference;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.IWorkbenchPart;
import org.eclipse.ui.IWorkbenchPartReference;
import org.eclipse.ui.part.ISetSelectionTarget;
import com.humanfactor.emf.vernacular.app.ModelDocument;

/**
 * The document a workbench page shows now, where several can be open: that of
 * the editor used last. An application with one document always shows that
 * one, and a window {@linkplain ModelWorkbenchAdvisor#openWindow opened on a
 * document} its own.
 * <p>
 * A part says what it edits by adapting to {@link ModelDocument}. Only parts
 * that save, such as editors and {@link ModelNavigator}s, decide which document
 * is shown; views such as the form, which follow others, don't. Activating a
 * part without a document, such as a text editor, changes nothing. When the
 * part whose document is shown closes, the active editor's is shown next, or
 * that of any part still open.
 * <p>
 * Dispose of it when done.
 */
public final class ShownDocument {

	private final IWorkbenchPage page;
	private final Runnable changed;
	private IWorkbenchPart source;
	private ModelDocument document;

	private final IPartListener2 partListener = new IPartListener2() {
		@Override
		public void partActivated(IWorkbenchPartReference reference) {
			follow(reference.getPart(false));
		}

		@Override
		public void partOpened(IWorkbenchPartReference reference) {
			if (source == null) {
				follow(reference.getPart(false));
			}
		}

		@Override
		public void partClosed(IWorkbenchPartReference reference) {
			IWorkbenchPart closed = reference.getPart(false);
			if (closed != null && closed == source) {
				set(find(page, closed));
			}
		}
	};

	/** @param changed called on the display thread when another document is shown, or none */
	public ShownDocument(IWorkbenchPage page, Runnable changed) {
		this.page = Objects.requireNonNull(page, "page");
		this.changed = Objects.requireNonNull(changed, "changed");
		source = find(page, null);
		document = documentNow();
		page.addPartListener(partListener);
	}

	/** The document shown, or {@code null} for none. */
	public ModelDocument get() {
		return document;
	}

	public void dispose() {
		page.removePartListener(partListener);
	}

	private void follow(IWorkbenchPart part) {
		if (editedBy(part) != null) {
			set(part);
		}
	}

	private void set(IWorkbenchPart newSource) {
		source = newSource;
		ModelDocument now = documentNow();
		if (now != document) {
			document = now;
			changed.run();
		}
	}

	private ModelDocument documentNow() {
		return document(page, source);
	}

	/** The document a page shows now, or {@code null}. */
	public static ModelDocument of(IWorkbenchPage page) {
		return document(page, find(page, null));
	}

	private static ModelDocument document(IWorkbenchPage page, IWorkbenchPart source) {
		ModelDocument own = ModelWorkbenchAdvisor.getWindowDocument(page.getWorkbenchWindow());
		if (own != null) {
			return own;
		}
		ModelDocument edited = editedBy(source);
		return edited != null ? edited : ModelWorkbenchAdvisor.documentOf(page.getWorkbenchWindow());
	}

	/** The part whose document to show: the active one, the active editor, or any that is open. */
	private static IWorkbenchPart find(IWorkbenchPage page, IWorkbenchPart closed) {
		for (IWorkbenchPart part : new IWorkbenchPart[] { page.getActivePart(), page.getActiveEditor() }) {
			if (part != closed && editedBy(part) != null) {
				return part;
			}
		}
		for (IEditorReference reference : page.getEditorReferences()) {
			IWorkbenchPart part = reference.getPart(false);
			if (part != closed && editedBy(part) != null) {
				return part;
			}
		}
		for (IViewReference reference : page.getViewReferences()) {
			IWorkbenchPart part = reference.getPart(false);
			if (part != closed && editedBy(part) != null) {
				return part;
			}
		}
		return null;
	}

	/** The document a part edits and saves, or {@code null}; not that of a navigator which itself follows the others. */
	private static ModelDocument editedBy(IWorkbenchPart part) {
		if (part instanceof ModelNavigator navigator && navigator.getDocument() == null) {
			return null;
		}
		return part instanceof ISaveablePart ? part.getAdapter(ModelDocument.class) : null;
	}

	/**
	 * Selects and reveals an object in a part that shows its document: the
	 * preferred one if it still does, else a view such as the navigator. If
	 * another document is shown, its editor is activated first, so views that
	 * follow it show this one.
	 *
	 * @param preferred the part to use if it can, or {@code null}
	 * @return whether a part could show it
	 */
	public static boolean reveal(IWorkbenchPage page, ModelDocument document, EObject object,
			IWorkbenchPart preferred) {
		if (reveal(preferred, document, object)) {
			return true;
		}
		if (revealInViews(page, document, object)) {
			return true;
		}
		for (IEditorReference reference : page.getEditorReferences()) {
			IWorkbenchPart editor = reference.getPart(false);
			if (editedBy(editor) == document) {
				page.activate(editor);
				return revealInViews(page, document, object) || reveal(editor, document, object);
			}
		}
		return false;
	}

	private static boolean revealInViews(IWorkbenchPage page, ModelDocument document, EObject object) {
		for (IViewReference reference : page.getViewReferences()) {
			if (reveal(reference.getPart(false), document, object)) {
				return true;
			}
		}
		return false;
	}

	private static boolean reveal(IWorkbenchPart part, ModelDocument document, EObject object) {
		if (part == null || part.getSite().getPage().getReference(part) == null
				|| part.getAdapter(ModelDocument.class) != document) {
			return false;
		}
		ISetSelectionTarget target = part instanceof ISetSelectionTarget direct ? direct
				: part.getAdapter(ISetSelectionTarget.class);
		if (target == null) {
			return false;
		}
		part.getSite().getPage().activate(part);
		target.selectReveal(new StructuredSelection(object));
		return true;
	}
}

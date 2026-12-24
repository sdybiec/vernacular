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

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

import org.eclipse.ui.IPartListener2;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.IWorkbenchPart;
import org.eclipse.ui.IWorkbenchPartReference;

/** Tells a view which model file was edited last, among those with an open editor. */
final class EditedModelFile implements IPartListener2 {

	private final IWorkbenchPage page;
	private final Consumer<ModelFileDocument> changed;

	/** @param changed given the file, or {@code null} when no editor is left; it may be the same as before */
	EditedModelFile(IWorkbenchPage page, Consumer<ModelFileDocument> changed) {
		this.page = page;
		this.changed = changed;
	}

	/** Gives the file now, and again as the user moves to another. */
	void start() {
		page.addPartListener(this);
		changed.accept(find(null));
	}

	void stop() {
		page.removePartListener(this);
	}

	@Override
	public void partActivated(IWorkbenchPartReference reference) {
		follow(reference.getPart(false));
	}

	@Override
	public void partBroughtToTop(IWorkbenchPartReference reference) {
		follow(reference.getPart(false));
	}

	@Override
	public void partClosed(IWorkbenchPartReference reference) {
		if (reference.getPart(false) instanceof ModelFileEditor closing) {
			// Another editor of the file, or of another, may be there to follow.
			changed.accept(find(closing));
		}
	}

	private void follow(IWorkbenchPart part) {
		if (part instanceof ModelFileEditor editor && editor.getFile() != null) {
			changed.accept(editor.getFile());
		}
	}

	/** The file of the active editor or else of another one, leaving out an editor that is closing. */
	private ModelFileDocument find(IWorkbenchPart closing) {
		List<IWorkbenchPart> editors = new ArrayList<>();
		editors.add(page.getActiveEditor());
		for (var reference : page.getEditorReferences()) {
			editors.add(reference.getPart(false));
		}
		return editors.stream().filter(part -> part != closing).filter(ModelFileEditor.class::isInstance)
				.map(part -> ((ModelFileEditor) part).getFile()).filter(Objects::nonNull).findFirst().orElse(null);
	}
}

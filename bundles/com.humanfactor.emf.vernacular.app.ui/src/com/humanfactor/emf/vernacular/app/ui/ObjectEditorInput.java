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
import org.eclipse.emf.edit.provider.IItemLabelProvider;
import org.eclipse.jface.resource.ImageDescriptor;
import org.eclipse.ui.IEditorInput;
import org.eclipse.ui.IPersistableElement;
import com.humanfactor.emf.vernacular.edit.DisplayNames;
import com.humanfactor.emf.vernacular.app.ModelDocument;

/** An editor's input: one object of an open document, as a {@link ModelTreeTableEditor} shows it. */
public final class ObjectEditorInput implements IEditorInput {

	private final ModelDocument document;
	private final EObject object;

	public ObjectEditorInput(ModelDocument document, EObject object) {
		this.document = Objects.requireNonNull(document);
		this.object = Objects.requireNonNull(object);
	}

	public ModelDocument getDocument() {
		return document;
	}

	public EObject getObject() {
		return object;
	}

	@Override
	public boolean exists() {
		return false;
	}

	@Override
	public ImageDescriptor getImageDescriptor() {
		return null;
	}

	/** The object's label, as the navigator shows it, or its class's name if it has none. */
	@Override
	public String getName() {
		String label = document.getLabelAdapterFactory().adapt(object,
				IItemLabelProvider.class) instanceof IItemLabelProvider provider ? provider.getText(object) : null;
		return label == null || label.isBlank() ? DisplayNames.name(object.eClass()) : label;
	}

	/** Objects are not reopened at startup: the document may not be open then. */
	@Override
	public IPersistableElement getPersistable() {
		return null;
	}

	@Override
	public String getToolTipText() {
		return getName();
	}

	@Override
	public <T> T getAdapter(Class<T> adapter) {
		return null;
	}

	@Override
	public boolean equals(Object other) {
		return other instanceof ObjectEditorInput input && input.document == document && input.object == object;
	}

	@Override
	public int hashCode() {
		return Objects.hash(System.identityHashCode(document), System.identityHashCode(object));
	}
}

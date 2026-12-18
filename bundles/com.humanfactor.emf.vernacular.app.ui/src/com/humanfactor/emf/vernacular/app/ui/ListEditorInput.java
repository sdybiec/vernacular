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
import org.eclipse.emf.ecore.EReference;
import org.eclipse.jface.resource.ImageDescriptor;
import org.eclipse.ui.IEditorInput;
import org.eclipse.ui.IPersistableElement;
import com.humanfactor.emf.vernacular.app.ModelDocument;

/**
 * One list of a document's model, such as a library's books, to edit. Inputs
 * for the same list are equal, so opening a list twice shows the editor
 * already open on it.
 */
public final class ListEditorInput implements IEditorInput {

	private final ModelDocument document;
	private final EObject owner;
	private final EReference reference;

	public ListEditorInput(ModelDocument document, EObject owner, EReference reference) {
		this.document = Objects.requireNonNull(document);
		this.owner = Objects.requireNonNull(owner);
		this.reference = Objects.requireNonNull(reference);
		if (!reference.isMany() || !owner.eClass().getEAllReferences().contains(reference)) {
			throw new IllegalArgumentException(reference.getName() + " is not a list of " + owner.eClass().getName());
		}
	}

	public ModelDocument getDocument() {
		return document;
	}

	public EObject getOwner() {
		return owner;
	}

	public EReference getReference() {
		return reference;
	}

	@Override
	public boolean exists() {
		return false;
	}

	@Override
	public ImageDescriptor getImageDescriptor() {
		return null;
	}

	/** The reference's name, capitalized: "Books". */
	@Override
	public String getName() {
		String name = reference.getName();
		return name.isEmpty() ? name : Character.toUpperCase(name.charAt(0)) + name.substring(1);
	}

	/** Lists are not reopened at startup: the document may not be open then. */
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
		return other instanceof ListEditorInput input && input.document == document && input.owner == owner
				&& input.reference == reference;
	}

	@Override
	public int hashCode() {
		return Objects.hash(System.identityHashCode(document), System.identityHashCode(owner), reference);
	}
}

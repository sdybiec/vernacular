/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.diagram.ui;

import java.util.Objects;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.jface.resource.ImageDescriptor;
import org.eclipse.ui.IEditorInput;
import org.eclipse.ui.IPersistableElement;
import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.edit.diagram.DiagramDefinition;

/** One diagram of one object, for {@link DiagramEditor}. */
public final class DiagramEditorInput implements IEditorInput {

	private final ModelDocument document;
	private final EObject root;
	private final DiagramDefinition diagram;

	/**
	 * @throws IllegalArgumentException if the diagram isn't declared on the
	 *                                  root's class or one of its supertypes
	 */
	public DiagramEditorInput(ModelDocument document, EObject root, DiagramDefinition diagram) {
		this.document = Objects.requireNonNull(document);
		this.root = Objects.requireNonNull(root);
		this.diagram = Objects.requireNonNull(diagram);
		if (!diagram.rootClass().isSuperTypeOf(root.eClass())) {
			throw new IllegalArgumentException("The diagram '" + diagram.name() + "' shows a "
					+ diagram.rootClass().getName() + ", not a " + root.eClass().getName());
		}
	}

	public ModelDocument getDocument() {
		return document;
	}

	public EObject getRoot() {
		return root;
	}

	public DiagramDefinition getDiagram() {
		return diagram;
	}

	@Override
	public boolean exists() {
		return false;
	}

	@Override
	public ImageDescriptor getImageDescriptor() {
		return null;
	}

	/** The diagram's name, then the root's label when it has one. */
	@Override
	public String getName() {
		String label = DiagramModel.text(document.getLabelAdapterFactory(), root);
		return label == null || label.isBlank() ? diagram.name() : diagram.name() + " (" + label + ")";
	}

	/** Diagrams are not reopened at startup: the document may not be open then. */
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
		return other instanceof DiagramEditorInput input && input.document == document && input.root == root
				&& input.diagram.name().equals(diagram.name());
	}

	@Override
	public int hashCode() {
		return Objects.hash(System.identityHashCode(document), System.identityHashCode(root), diagram.name());
	}
}

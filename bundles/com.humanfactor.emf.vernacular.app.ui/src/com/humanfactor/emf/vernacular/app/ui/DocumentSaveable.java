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

import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.emf.common.util.BasicDiagnostic;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.util.URI;
import org.eclipse.jface.resource.ImageDescriptor;
import org.eclipse.ui.Saveable;
import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.app.ui.messages.Messages;

/**
 * The document as the workbench saves it. Every part showing the document
 * returns an equal saveable, so the workbench saves it once and asks about it
 * once, and only when the last of those parts closes.
 */
public final class DocumentSaveable extends Saveable {

	private final ModelDocument document;

	public DocumentSaveable(ModelDocument document) {
		this.document = document;
	}

	public ModelDocument getDocument() {
		return document;
	}

	@Override
	public String getName() {
		URI uri = document.getURI();
		return uri == null ? Messages.DocumentSaveable_model : uri.lastSegment();
	}

	@Override
	public String getToolTipText() {
		URI uri = document.getURI();
		return uri == null ? getName() : uri.isFile() ? uri.toFileString() : uri.toString();
	}

	@Override
	public ImageDescriptor getImageDescriptor() {
		return null;
	}

	/**
	 * Saves the document; a failure is reported as the exception's status,
	 * and a save the user declined at the save participants' warnings
	 * ({@link ModelDocument#SAVE_DECLINED}) cancels the monitor.
	 */
	@Override
	public void doSave(IProgressMonitor monitor) throws CoreException {
		Diagnostic diagnostic = document.save();
		if (diagnostic.getSeverity() == Diagnostic.CANCEL && ModelDocument.DIAGNOSTIC_SOURCE.equals(diagnostic.getSource())
				&& diagnostic.getCode() == ModelDocument.SAVE_DECLINED) {
			if (monitor != null) {
				monitor.setCanceled(true);
			}
			return;
		}
		if (diagnostic.getSeverity() >= Diagnostic.ERROR) {
			throw new CoreException(BasicDiagnostic.toIStatus(diagnostic));
		}
	}

	@Override
	public boolean isDirty() {
		return document.isDirty();
	}

	@Override
	public boolean equals(Object other) {
		return other instanceof DocumentSaveable saveable && saveable.document == document;
	}

	@Override
	public int hashCode() {
		return System.identityHashCode(document);
	}
}

/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.app.ui.shared;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.swt.widgets.Shell;

import com.humanfactor.emf.bindery.core.EDocumentKeyConflict;

import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.edit.value.ValueEditors;

/** Asks the user about a document's duplicate keys and applies the answer, for shared and offline models alike. */
public final class DuplicateKeys {

	private DuplicateKeys() {
	}

	/**
	 * Asks which to keep of the objects that share a key, if any do, and does
	 * as chosen. Combining two objects can bring together two inside them that
	 * share a key; those are asked about next. What the user leaves undecided
	 * isn't asked about again.
	 *
	 * @param documentName the document's name, as the dialog shows it
	 * @return OK, also when the user cancels, or why the choices failed
	 */
	public static Diagnostic resolve(ModelDocument document, String documentName, Shell shell,
			ConflictResolver resolver, Function<Object, String> labels, ValueEditors editors) {
		List<EDocumentKeyConflict> asked = new ArrayList<>();
		while (true) {
			List<EDocumentKeyConflict> duplicates = document.getKeyConflicts().stream()
					.filter(conflict -> !asked.contains(conflict)).toList();
			if (duplicates.isEmpty()) {
				return Diagnostic.OK_INSTANCE;
			}
			asked.addAll(duplicates);
			KeyConflictChoices choices = new KeyConflictChoices(duplicates, documentName, labels, editors,
					document::getKeyDifferences);
			if (!resolver.resolveKeys(shell, choices, documentName)) {
				return Diagnostic.OK_INSTANCE;
			}
			Diagnostic result = document.resolveKeys(choices.getChoices(), choices.getTakenValues());
			if (result.getSeverity() >= Diagnostic.ERROR) {
				return result;
			}
		}
	}
}

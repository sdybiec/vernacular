/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.vernacular.app.ui;

import java.io.File;
import java.util.List;

import org.eclipse.emf.common.util.BasicDiagnostic;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.util.URI;
import org.eclipse.jface.dialogs.ErrorDialog;
import org.eclipse.jface.dialogs.MessageDialog;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.FileDialog;
import org.eclipse.swt.widgets.Shell;

/**
 * The questions the File actions ask the user. {@link #dialogs()} asks with the
 * platform's dialogs; tests and other front ends can answer differently.
 */
public interface Interaction {

	/** What to do with unsaved changes. */
	enum Answer {
		SAVE, DISCARD, CANCEL
	}

	/**
	 * Asks for a model file to open.
	 *
	 * @param extensions the model's file extensions, without dots
	 * @return the file, or {@code null} if the user cancelled
	 */
	URI chooseToOpen(Shell shell, List<String> extensions);

	/**
	 * Asks where to save a model.
	 *
	 * @param current where it is now, or {@code null}
	 * @return the file, or {@code null} if the user cancelled
	 */
	URI chooseToSave(Shell shell, List<String> extensions, URI current);

	/** Asks what to do with a model's unsaved changes. */
	Answer askToSave(Shell shell, String name);

	/** Reports a failure. */
	void showError(Shell shell, String title, Diagnostic diagnostic);

	/** Asks with file dialogs and message boxes. */
	static Interaction dialogs() {
		return new Interaction() {
			@Override
			public URI chooseToOpen(Shell shell, List<String> extensions) {
				FileDialog dialog = new FileDialog(shell, SWT.OPEN);
				dialog.setFilterExtensions(filters(extensions));
				String path = dialog.open();
				return path == null ? null : URI.createFileURI(path);
			}

			@Override
			public URI chooseToSave(Shell shell, List<String> extensions, URI current) {
				FileDialog dialog = new FileDialog(shell, SWT.SAVE);
				dialog.setFilterExtensions(filters(extensions));
				dialog.setOverwrite(true);
				if (current != null && current.isFile()) {
					File file = new File(current.toFileString());
					dialog.setFilterPath(file.getParent());
					dialog.setFileName(file.getName());
				}
				String path = dialog.open();
				if (path == null) {
					return null;
				}
				if (!extensions.isEmpty() && extensions.stream().noneMatch(e -> path.endsWith("." + e))) {
					return URI.createFileURI(path + "." + extensions.get(0));
				}
				return URI.createFileURI(path);
			}

			@Override
			public Answer askToSave(Shell shell, String name) {
				MessageDialog dialog = new MessageDialog(shell, "Save Changes", null,
						"'" + name + "' has been modified. Save changes?", MessageDialog.QUESTION,
						new String[] { "&Save", "Do&n't Save", "Cancel" }, 0);
				return switch (dialog.open()) {
				case 0 -> Answer.SAVE;
				case 1 -> Answer.DISCARD;
				default -> Answer.CANCEL;
				};
			}

			@Override
			public void showError(Shell shell, String title, Diagnostic diagnostic) {
				ErrorDialog.openError(shell, title, null, BasicDiagnostic.toIStatus(diagnostic));
			}

			private static String[] filters(List<String> extensions) {
				String models = String.join(";", extensions.stream().map(e -> "*." + e).toList());
				return extensions.isEmpty() ? new String[] { "*.*" } : new String[] { models, "*.*" };
			}
		};
	}
}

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

import java.io.File;
import java.util.List;

import org.eclipse.emf.common.util.BasicDiagnostic;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.util.URI;
import org.eclipse.jface.dialogs.ErrorDialog;
import org.eclipse.jface.dialogs.IInputValidator;
import org.eclipse.jface.dialogs.InputDialog;
import org.eclipse.jface.dialogs.MessageDialog;
import org.eclipse.jface.window.Window;
import org.eclipse.jface.wizard.WizardDialog;
import org.eclipse.osgi.util.NLS;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.FileDialog;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Text;
import com.humanfactor.emf.vernacular.app.Exporter;
import com.humanfactor.emf.vernacular.app.Importer;

import com.humanfactor.emf.bindery.core.EDocument;
import com.humanfactor.emf.bindery.core.EDocumentDiagnostic;
import com.humanfactor.emf.bindery.core.EDocumentEngine;
import com.humanfactor.emf.bindery.core.EDocumentWarningHandler.Decision;
import com.humanfactor.emf.bindery.ui.EDocumentLocationChooser;
import com.humanfactor.emf.bindery.ui.dialogs.EDocumentDialogs;
import com.humanfactor.emf.vernacular.app.ui.messages.Messages;
import com.humanfactor.emf.vernacular.edit.ui.ControlNames;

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

	/**
	 * Answers a warning partway through a Bindery action, such as whether to
	 * replace a model that is already stored where a new one goes (EDOC-103) or
	 * to upgrade a model saved with an older metamodel version (EDOC-202).
	 */
	Decision answerWarning(Shell shell, EDocumentDiagnostic warning);

	/**
	 * Asks whether to save despite save participants' warnings; by default
	 * with a question box listing them.
	 */
	default boolean confirmSave(Shell shell, List<String> warnings) {
		return MessageDialog.openQuestion(shell, Messages.Interaction_saveAnyway2,
				String.join("\n\n", warnings) + "\n\n" + Messages.Interaction_saveAnyway);
	}

	/**
	 * Asks whether to replace a model's unsaved changes with what its file now
	 * holds, after something else changed the file; by default with a question
	 * box.
	 *
	 * @param name the model's name
	 */
	default boolean confirmReload(Shell shell, String name) {
		return new MessageDialog(shell, Messages.Interaction_fileChanged, null,
				NLS.bind(Messages.Interaction_changedOnDisk, name) + "\n\n" + Messages.Interaction_replaceQuestion,
				MessageDialog.QUESTION, 1, Messages.Interaction_replace,
				Messages.Interaction_keepMyChanges).open() == 0;
	}

	/**
	 * Asks what to find, by default with a {@link FindDialog}; {@code null} if
	 * the user cancels.
	 *
	 * @param selectionLabel the selected object's label, offered as the place to
	 *                       search, or {@code null}
	 */
	default FindDialog.Request askFind(Shell shell, String selectionLabel) {
		FindDialog dialog = new FindDialog(shell, selectionLabel);
		return dialog.open() == FindDialog.OK ? dialog.getRequest() : null;
	}

	/**
	 * Asks which importer to use and the file to read, by default with a
	 * {@link TransferWizard}; {@code null} if the user cancels.
	 */
	default TransferWizard.Request<Importer> askImport(Shell shell, List<Importer> importers) {
		TransferWizard<Importer> wizard = new TransferWizard<>(true, importers, Importer::getName,
				Importer::getExtensions);
		return new WizardDialog(shell, wizard).open() == WizardDialog.OK ? wizard.getRequest() : null;
	}

	/**
	 * Asks which exporter to use and the file to write, by default with a
	 * {@link TransferWizard}; {@code null} if the user cancels.
	 */
	default TransferWizard.Request<Exporter> askExport(Shell shell, List<Exporter> exporters) {
		TransferWizard<Exporter> wizard = new TransferWizard<>(false, exporters, Exporter::getName,
				Exporter::getExtensions);
		return new WizardDialog(shell, wizard).open() == WizardDialog.OK ? wizard.getRequest() : null;
	}

	/**
	 * Asks where a model is stored on a server, by default with Bindery's
	 * location dialog over the engines offered.
	 *
	 * @return the model's URI, or {@code null} if the user cancelled
	 */
	default URI chooseShared(Shell shell, List<EDocumentEngine> engines) {
		return EDocumentDialogs.locationChooser(() -> shell)
				.choose(new EDocumentLocationChooser.Request(EDocumentLocationChooser.Purpose.OPEN_FROM, null, engines));
	}

	/**
	 * Asks where on a server to save the open model, by default with Bindery's
	 * location dialog over the engines offered.
	 *
	 * @param document the open model
	 * @return the new model's URI, or {@code null} if the user cancelled
	 */
	default URI chooseToShare(Shell shell, EDocument document, List<EDocumentEngine> engines) {
		return EDocumentDialogs.locationChooser(() -> shell).choose(new EDocumentLocationChooser.Request(
				engines.contains(document.getEngine()) ? EDocumentLocationChooser.Purpose.SAVE_AS
						: EDocumentLocationChooser.Purpose.SAVE_ON,
				document, engines));
	}

	/**
	 * Asks for a server's address, by default with an input box.
	 *
	 * @param initial what the box holds at first
	 * @param problem what is wrong with a text, in a sentence for the user, or {@code null} if it is an address
	 * @return the address, or {@code null} if the user cancelled
	 */
	default String askAddress(Shell shell, String title, String message, String initial,
			java.util.function.UnaryOperator<String> problem) {
		String address = ask(shell, title, message, initial, problem::apply);
		return address == null ? null : address.strip();
	}

	/**
	 * Asks whether to discard the changes not yet committed to a shared model,
	 * by default with a question box in Bindery's words.
	 *
	 * @param question the question, such as "Discard the uncommitted changes to
	 *                 Orders?"
	 */
	default boolean confirmRollback(Shell shell, String question) {
		return new MessageDialog(shell, Messages.Interaction_rollback, null, question, MessageDialog.QUESTION, 0,
				Messages.Interaction_rollBack, Messages.Interaction_cancel)
				.open() == 0;
	}

	/**
	 * Shows who may use the open model and lets the user change it, by
	 * default with an {@link com.humanfactor.emf.vernacular.app.ui.shared.AccessDialog}.
	 *
	 * @param access each user's role now, by user name
	 */
	default void showAccess(Shell shell, com.humanfactor.emf.vernacular.app.ModelDocument document,
			java.util.Map<String, com.humanfactor.emf.bindery.core.EDocumentAdministration.Role> access) {
		new com.humanfactor.emf.vernacular.app.ui.shared.AccessDialog(shell, document, access).open();
	}

	/**
	 * Asks for a comment to record with a commit to a shared model, by default
	 * with an input dialog.
	 *
	 * @param name the model's display name
	 * @return the comment, possibly empty, or {@code null} if the user
	 *         cancelled the commit
	 */
	default String askCommitComment(Shell shell, String name) {
		return ask(shell, Messages.Interaction_commit, NLS.bind(Messages.Interaction_commentFor, name), "", null);
	}

	/**
	 * Asks which branch of a shared model's repository to use, by default
	 * with a list to choose from.
	 *
	 * @param title    the question's title, such as "Switch Branch"
	 * @param message  the question, such as "Switch Orders to:"
	 * @param branches the branches' paths to choose from
	 * @return the branch chosen, or {@code null} if the user cancelled
	 */
	default String chooseBranch(Shell shell, String title, String message, List<String> branches) {
		org.eclipse.ui.dialogs.ElementListSelectionDialog dialog = new org.eclipse.ui.dialogs.ElementListSelectionDialog(
				shell, new org.eclipse.jface.viewers.LabelProvider());
		dialog.setTitle(title);
		dialog.setMessage(message);
		dialog.setElements(branches.toArray());
		dialog.setMultipleSelection(false);
		return dialog.open() == org.eclipse.jface.window.Window.OK && dialog.getFirstResult() instanceof String chosen
				? chosen
				: null;
	}

	/**
	 * Asks for a new branch's name, by default with an input dialog.
	 *
	 * @param message the question, such as "Name of the new branch from MAIN:"
	 * @return the name, or {@code null} if the user cancelled
	 */
	default String askBranchName(Shell shell, String message) {
		String name = ask(shell, Messages.Interaction_newBranch, message, "",
				text -> text.isBlank() ? Messages.Interaction_enterAName : text.contains("/")
						? Messages.Interaction_aNameCantContain : null);
		return name == null ? null : name.strip();
	}

	/** Asks for a line of text, in a box that screen readers name after the question. */
	private static String ask(Shell shell, String title, String message, String initial, IInputValidator problem) {
		InputDialog dialog = new InputDialog(shell, title, message, initial, problem) {
			@Override
			protected Control createDialogArea(Composite parent) {
				Control area = super.createDialogArea(parent);
				ControlNames.set(getText(), message);
				for (Control child : ((Composite) area).getChildren()) {
					// What is wrong with the text, in a read-only text of its own.
					if (child instanceof Text problems && problems != getText()) {
						ControlNames.set(problems, () -> problems.getText().isBlank() ? title : problems.getText());
					}
				}
				return area;
			}
		};
		return dialog.open() == Window.OK ? dialog.getValue() : null;
	}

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
				// Bindery asks before it replaces a stored model (EDOC-103).
				dialog.setOverwrite(false);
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
				MessageDialog dialog = new MessageDialog(shell, Messages.Interaction_saveChanges, null,
						NLS.bind(Messages.Interaction_saveChangesQuestion, name), MessageDialog.QUESTION,
						new String[] { Messages.Interaction_save, Messages.Interaction_dontSave,
								Messages.Interaction_cancel }, 0);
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

			@Override
			public Decision answerWarning(Shell shell, EDocumentDiagnostic warning) {
				return EDocumentDialogs.warningHandler(() -> shell).handle(warning);
			}

			private static String[] filters(List<String> extensions) {
				String models = String.join(";", extensions.stream().map(e -> "*." + e).toList());
				return extensions.isEmpty() ? new String[] { "*.*" } : new String[] { models, "*.*" };
			}
		};
	}
}

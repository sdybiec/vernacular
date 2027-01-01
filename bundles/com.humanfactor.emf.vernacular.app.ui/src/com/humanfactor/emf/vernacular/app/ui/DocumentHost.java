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

import java.util.Collections;
import java.util.Map;
import java.util.Objects;
import java.util.WeakHashMap;

import org.eclipse.jface.window.IShellProvider;
import org.eclipse.swt.widgets.Display;

import com.humanfactor.emf.bindery.ui.EDocumentDisplayThread;
import com.humanfactor.emf.vernacular.app.ModelDocument;

/**
 * What a document needs from the program that shows it: someone to ask, and a
 * thread to report other users' changes on. {@link ModelWorkbenchAdvisor} and
 * {@link DocumentActions} see to it for an application's one document. Where
 * something else opens documents, such as an editor in the Eclipse IDE, it
 * {@linkplain #connect connects} each one it opens, and closes it when done.
 */
public final class DocumentHost {

	private static final Map<ModelDocument, Interaction> interactions = Collections.synchronizedMap(new WeakHashMap<>());

	private DocumentHost() {
	}

	/**
	 * Asks a document's questions, such as whether to upgrade an old model or
	 * to save despite a warning, and brings in and reports other users'
	 * changes on the current display's thread.
	 *
	 * @param shell where the questions are asked
	 */
	public static void connect(ModelDocument document, IShellProvider shell, Interaction interaction) {
		setInteraction(document, interaction);
		askOver(document, shell);
		deliverOn(document, Objects.requireNonNull(Display.getCurrent(), "call this on the display thread"));
	}

	static void askOver(ModelDocument document, IShellProvider shell) {
		document.setWarningHandler(warning -> getInteraction(document).answerWarning(shell.getShell(), warning));
		document.setSaveConfirmer(warnings -> getInteraction(document).confirmSave(shell.getShell(), warnings));
	}

	static void deliverOn(ModelDocument document, Display display) {
		document.setSharedEventExecutor(new EDocumentDisplayThread(display));
	}

	/** Has someone else answer a document's questions from now on. */
	public static void setInteraction(ModelDocument document, Interaction interaction) {
		interactions.put(document, Objects.requireNonNull(interaction, "interaction"));
	}

	/** Who answers a document's questions: as connected, else the platform's dialogs. */
	public static Interaction getInteraction(ModelDocument document) {
		Interaction interaction = document == null ? null : interactions.get(document);
		return interaction == null ? Interaction.dialogs() : interaction;
	}
}

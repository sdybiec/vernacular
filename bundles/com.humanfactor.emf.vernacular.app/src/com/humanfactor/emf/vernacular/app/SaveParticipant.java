/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.app;

import org.eclipse.emf.common.command.Command;

/**
 * Takes part in saving a {@link ModelDocument}, before the model is written.
 * Each participant first {@linkplain #check checks} the save: any refusal
 * stops it, and warnings are put to the user, who can save anyway. Then each
 * gives the changes to make {@linkplain #beforeSave just before saving}, such
 * as stamping who changed the model and when; they run as one command, so the
 * saved document is clean.
 */
public interface SaveParticipant {

	/** Whether the save may go ahead; {@link SaveCheck#OK} by default. */
	default SaveCheck check(ModelDocument document) {
		return SaveCheck.OK;
	}

	/** The changes to make just before saving, or {@code null} for none. */
	default Command beforeSave(ModelDocument document) {
		return null;
	}
}

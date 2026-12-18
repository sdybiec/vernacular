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

import java.util.Objects;

/**
 * A {@link SaveParticipant}'s answer: the save may go ahead, goes ahead only
 * if the user agrees, or is refused.
 *
 * @param kind    the answer
 * @param message why, for the user; {@code null} for {@link Kind#OK}
 */
public record SaveCheck(Kind kind, String message) {

	/** The answers. */
	public enum Kind {
		OK, WARN, REFUSE
	}

	/** The save may go ahead. */
	public static final SaveCheck OK = new SaveCheck(Kind.OK, null);

	public SaveCheck {
		Objects.requireNonNull(kind, "kind");
		if (kind != Kind.OK) {
			Objects.requireNonNull(message, "message");
		}
	}

	/** The save goes ahead only if the user agrees, having read the message. */
	public static SaveCheck warn(String message) {
		return new SaveCheck(Kind.WARN, message);
	}

	/** The save is refused, for the reason given. */
	public static SaveCheck refuse(String message) {
		return new SaveCheck(Kind.REFUSE, message);
	}
}

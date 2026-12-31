/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit.value;

import com.humanfactor.emf.vernacular.edit.messages.Messages;

/**
 * How a value is shown and typed: its text in the user's locale, which can
 * differ from the text it is stored as.
 */
public interface DisplayFormat {

	/** The value as the user sees it; never called with {@code null}. */
	String format(Object value);

	/**
	 * The value the user typed; never called with empty text.
	 *
	 * @throws IllegalArgumentException if the text is not a valid value
	 */
	Object parse(String text);

	/** What a valid value is, to complete "must be …": for example "a whole number". */
	default String describe() {
		return Messages.DisplayFormat_describe;
	}
}

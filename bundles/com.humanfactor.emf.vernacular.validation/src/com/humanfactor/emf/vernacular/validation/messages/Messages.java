/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.validation.messages;

import org.eclipse.osgi.util.NLS;

/** What the bundle says to an application's users, in the language Eclipse was started in, from messages.properties. */
public final class Messages extends NLS {
	public static String KeyProblems_and;
	public static String KeyProblems_mustBeUnique;
	public static String KeyProblems_shouldBeUnique;
	public static String KeyProblems_used;
	public static String KeyProblems_usedByMore;
	public static String KeyProblems_usedTogether;
	public static String KeyProblems_usedTogetherByMore;
	public static String KeyProblems_value;
	public static String Rules_atLeast;
	public static String Rules_atMost;
	public static String Rules_between;
	public static String Rules_notBlank;
	public static String Rules_pattern;
	public static String Rules_set;
	public static String Rules_unique;

	static {
		NLS.initializeMessages("com.humanfactor.emf.vernacular.validation.messages.messages", Messages.class);
	}

	private Messages() {
	}
}

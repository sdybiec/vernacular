/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.validation.ui.messages;

import org.eclipse.osgi.util.NLS;

/** What the bundle says to an application's users, in the language Eclipse was started in, from messages.properties. */
public final class Messages extends NLS {
	public static String ProblemsTable_description;
	public static String ProblemsTable_element;
	public static String ProblemsTable_errors;
	public static String ProblemsTable_field;
	public static String ProblemsTable_infos;
	public static String ProblemsTable_noModelSelected;
	public static String ProblemsTable_noProblems;
	public static String ProblemsTable_noQuickFixesAvailable;
	public static String ProblemsTable_noRule;
	public static String ProblemsTable_oneError;
	public static String ProblemsTable_oneInfo;
	public static String ProblemsTable_oneWarning;
	public static String ProblemsTable_problems;
	public static String ProblemsTable_rule;
	public static String ProblemsTable_shown;
	public static String ProblemsTable_warnings;
	public static String ProblemsView_element;
	public static String ProblemsView_fixFailed;
	public static String ProblemsView_groupBy;
	public static String ProblemsView_none;
	public static String ProblemsView_quickFix;
	public static String ProblemsView_rule;
	public static String ProblemsView_showErrors;
	public static String ProblemsView_showInfos;
	public static String ProblemsView_showOnlyTheSelectedElement;
	public static String ProblemsView_showWarnings;

	static {
		NLS.initializeMessages("com.humanfactor.emf.vernacular.validation.ui.messages.messages", Messages.class);
	}

	private Messages() {
	}
}

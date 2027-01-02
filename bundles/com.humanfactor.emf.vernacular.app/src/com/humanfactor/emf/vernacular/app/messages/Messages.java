/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.app.messages;

import org.eclipse.osgi.util.NLS;

/** What the bundle says to an application's users, in the language Eclipse was started in, from messages.properties. */
public final class Messages extends NLS {
	public static String ModelDocument_aBranchCantBeMergedInto;
	public static String ModelDocument_aBranchNameCantBeEmpty;
	public static String ModelDocument_anotherChangeMadeThatChoiceImpossible;
	public static String ModelDocument_beforeSaving;
	public static String ModelDocument_branchNotShown;
	public static String ModelDocument_commitFirst;
	public static String ModelDocument_createdBranch;
	public static String ModelDocument_disconnected;
	public static String ModelDocument_fileBranches;
	public static String ModelDocument_fileHistory;
	public static String ModelDocument_import;
	public static String ModelDocument_importRefused;
	public static String ModelDocument_lockedBy;
	public static String ModelDocument_lockedByAnother;
	public static String ModelDocument_noBranches;
	public static String ModelDocument_noHistory;
	public static String ModelDocument_noModelIsOpen;
	public static String ModelDocument_noPastRoot;
	public static String ModelDocument_noRoot;
	public static String ModelDocument_noSharedModelIsOpen;
	public static String ModelDocument_notImported;
	public static String ModelDocument_notSharedBranches;
	public static String ModelDocument_notSharedHistory;
	public static String ModelDocument_notWritten;
	public static String ModelDocument_nothingToImport;
	public static String ModelDocument_oneError;
	public static String ModelDocument_readOnly;
	public static String ModelDocument_savedDespiteWarnings;
	public static String ModelDocument_severalErrors;
	public static String ModelDocument_theChangesToMakeBeforeSaving;
	public static String ModelDocument_theModelWasNotSaved;
	public static String ModelDocument_wrongDomains;
	public static String ModelDocument_wrongNewRoot;
	public static String ModelDocument_wrongPastRoot;
	public static String ModelDocument_wrongRoot;
	public static String OfflineModels_enterAUserName;
	public static String OfflineModels_noEngine;
	public static String OfflineModels_theOpenModelIsntALocal;
	public static String OfflineModels_theOpenModelIsntOnA;
	public static String OfflineModels_theOpenModelsEngineAlwaysKeeps;
	public static String QuerySearch_partialNote;
	public static String QuerySearch_searchedHere;
	public static String QuerySearch_textNote;

	static {
		NLS.initializeMessages("com.humanfactor.emf.vernacular.app.messages.messages", Messages.class);
	}

	private Messages() {
	}
}

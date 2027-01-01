/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.cdo.ui.messages;

import org.eclipse.osgi.util.NLS;

/** What the bundle says to an application's users, in the language Eclipse was started in, from messages.properties. */
public final class Messages extends NLS {
	public static String CdoOffline_noBranches;
	public static String CdoOffline_noHistory;
	public static String RepositoryInformationDialog_branches;
	public static String RepositoryInformationDialog_copy;
	public static String RepositoryInformationDialog_editing;
	public static String RepositoryInformationDialog_everything;
	public static String RepositoryInformationDialog_feature;
	public static String RepositoryInformationDialog_history;
	public static String RepositoryInformationDialog_missingLine;
	public static String RepositoryInformationDialog_name;
	public static String RepositoryInformationDialog_needs;
	public static String RepositoryInformationDialog_no;
	public static String RepositoryInformationDialog_note;
	public static String RepositoryInformationDialog_offered;
	public static String RepositoryInformationDialog_offeredLine;
	public static String RepositoryInformationDialog_offers;
	public static String RepositoryInformationDialog_offline;
	public static String RepositoryInformationDialog_some;
	public static String RepositoryInformationDialog_table;
	public static String RepositoryInformationDialog_title;
	public static String RepositoryInformationDialog_yes;
	public static String SharedModels_addRepository;
	public static String SharedModels_addRepositoryFailed;
	public static String SharedModels_addRepositoryTitle;
	public static String SharedModels_commit;
	public static String SharedModels_commitFailed;
	public static String SharedModels_discard;
	public static String SharedModels_lock;
	public static String SharedModels_lockFailed;
	public static String SharedModels_lockedBy;
	public static String SharedModels_lockedByAnother;
	public static String SharedModels_lockedByYou;
	public static String SharedModels_noBranches;
	public static String SharedModels_noHistory;
	public static String SharedModels_noRepository;
	public static String SharedModels_notAnAddress;
	public static String SharedModels_notASharedModel;
	public static String SharedModels_notLockedByYou;
	public static String SharedModels_openShared;
	public static String SharedModels_repositoryAddress;
	public static String SharedModels_repositoryFailed;
	public static String SharedModels_repositoryInformation;
	public static String SharedModels_resolveConflicts;
	public static String SharedModels_resolveFailed;
	public static String SharedModels_rollback;
	public static String SharedModels_saveOnServer;
	public static String SharedModels_unlock;

	static {
		NLS.initializeMessages("com.humanfactor.emf.vernacular.cdo.ui.messages.messages", Messages.class);
	}

	private Messages() {
	}
}

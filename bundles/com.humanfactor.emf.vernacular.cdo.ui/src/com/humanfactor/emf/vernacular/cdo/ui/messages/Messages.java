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
	public static String SharedModels_commit;
	public static String SharedModels_commitFailed;
	public static String SharedModels_discard;
	public static String SharedModels_lock;
	public static String SharedModels_lockFailed;
	public static String SharedModels_lockedBy;
	public static String SharedModels_lockedByAnother;
	public static String SharedModels_lockedByYou;
	public static String SharedModels_notASharedModel;
	public static String SharedModels_notLockedByYou;
	public static String SharedModels_openShared;
	public static String SharedModels_resolveConflicts;
	public static String SharedModels_resolveFailed;
	public static String SharedModels_rollback;
	public static String SharedModels_unlock;

	static {
		NLS.initializeMessages("com.humanfactor.emf.vernacular.cdo.ui.messages.messages", Messages.class);
	}

	private Messages() {
	}
}

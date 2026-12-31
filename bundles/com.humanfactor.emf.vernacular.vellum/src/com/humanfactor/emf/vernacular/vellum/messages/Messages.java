/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.vellum.messages;

import org.eclipse.osgi.util.NLS;

/** What the bundle says to an application's users, in the language Eclipse was started in, from messages.properties. */
public final class Messages extends NLS {
	public static String VellumOffline_theServerDoesntCheckUserNames;

	static {
		NLS.initializeMessages("com.humanfactor.emf.vernacular.vellum.messages.messages", Messages.class);
	}

	private Messages() {
	}
}

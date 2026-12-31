/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.diagram.ui.messages;

import org.eclipse.osgi.util.NLS;

/** What the bundle says to an application's users, in the language Eclipse was started in, from messages.properties. */
public final class Messages extends NLS {
	public static String DiagramCommands_reconnect;
	public static String DiagramEditor_saveFailed;
	public static String DiagramModel_edge;
	public static String DiagramPalette_connects;
	public static String DiagramPalette_createsNode;
	public static String DiagramPalette_lineOf;
	public static String DiagramPalette_lines;
	public static String DiagramPalette_nodeIn;
	public static String DiagramPalette_objects;
	public static String DiagramPalette_tools;
	public static String DiagramPane_arrangeAll;
	public static String DiagramPane_moveEnd;
	public static String DiagramPane_moveNode;
	public static String DiagramPane_moveStart;
	public static String DiagramPane_name;
	public static String DiagramPane_palette;
	public static String DiagramPane_removeLine;
	public static String DiagramPane_removeLine2;
	public static String DiagramPane_removeLines;
	public static String DiagramPane_rename;
	public static String DiagramParts_connect;
	public static String DiagramParts_create;
	public static String DiagramParts_move;
	public static String DiagramParts_readOnly;
	public static String DiagramTools_cantConnect;
	public static String DiagramTools_cantEnd;
	public static String DiagramTools_cantMove;
	public static String DiagramTools_cantStart;
	public static String DiagramTools_chooseEnd;
	public static String DiagramTools_chooseOwner;
	public static String DiagramTools_chooseStart;
	public static String DiagramTools_moveEnd;
	public static String DiagramTools_moveNode;
	public static String DiagramTools_moveStart;
	public static String DiagramTools_placeNew;
	public static String OpenDiagramItems_openDiagram;
	public static String OpenDiagramItems_openDiagram2;

	static {
		NLS.initializeMessages("com.humanfactor.emf.vernacular.diagram.ui.messages.messages", Messages.class);
	}

	private Messages() {
	}
}

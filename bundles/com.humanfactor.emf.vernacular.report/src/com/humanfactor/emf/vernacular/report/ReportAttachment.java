/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.report;

import java.io.IOException;

/**
 * A file that can go with a problem report, such as a copy of what is open. It
 * is left out until the user ticks it. It can have the people in it replaced by
 * invented ones, which it does unless the user chooses otherwise.
 */
public interface ReportAttachment {

	/** What the user knows it as, such as {@code Copy of the library}. */
	String getTitle();

	/** Its name in the report's zip file, such as {@code copy.library}. It should name no one. */
	String getFileName();

	/** What will be in it, and what can still be told from it. */
	String describe(boolean invented);

	/** The file. It is asked for on the display thread, as the report is saved. */
	byte[] write(boolean invented) throws IOException;
}

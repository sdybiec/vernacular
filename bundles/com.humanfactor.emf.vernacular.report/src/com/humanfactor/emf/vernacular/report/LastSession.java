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

import java.time.Instant;
import java.util.List;

/**
 * What is known of a session that didn't end normally.
 *
 * @param version   of the application then, or empty
 * @param started   when it started
 * @param lastAlive when it was last seen running, to about half a minute
 * @param problems  its errors, without what they said, and the freeze it ended in, if it did
 * @param actions   the last things done
 * @param freeze    what every thread was doing when the display thread stopped answering, or empty
 * @param crash     what Java wrote of its own crash, or empty
 */
public record LastSession(String version, Instant started, Instant lastAlive, List<Problem> problems, List<RecentActions.Action> actions,
		String freeze, String crash) {
}

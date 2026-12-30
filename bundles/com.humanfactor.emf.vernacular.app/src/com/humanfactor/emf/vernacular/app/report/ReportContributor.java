/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.app.report;

/**
 * Adds an application's own parts to a problem report, or replaces or removes
 * others. If it throws, the report says so and goes on without it. It is
 * called on the display thread while the user waits, so it shouldn't ask a
 * server.
 */
@FunctionalInterface
public interface ReportContributor {

	void contribute(ProblemReport report);
}

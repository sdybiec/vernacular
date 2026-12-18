/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.file.ui;

import org.eclipse.ui.IStartup;

/** Starts checking Vernacular model files when the IDE starts. */
public final class FileCheckStartup implements IStartup {

	@Override
	public void earlyStartup() {
		FileCheckJob.install();
	}
}

/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.app.codegen.ui;

import org.eclipse.emf.codegen.ecore.genmodel.GenModel;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.util.Monitor;
import com.humanfactor.emf.vernacular.app.codegen.BrowserApplicationGenerator;

/**
 * Generates the browser application for the selected GenModel, or the GenModel in the selected file, and shows any
 * problems found in its settings.
 */
public class GenerateBrowserApplicationHandler extends GenerateHandler {

	/** A handler for the Generate Browser Application command. */
	public GenerateBrowserApplicationHandler() {
		super("Generate Browser Application", "browser application");
	}

	@Override
	Diagnostic generate(GenModel genModel, Monitor monitor) {
		return BrowserApplicationGenerator.generate(genModel, monitor);
	}
}

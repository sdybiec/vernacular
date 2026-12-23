/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.workbench.ui;

import org.eclipse.swt.widgets.Composite;

import com.humanfactor.emf.vernacular.app.ui.ModelNavigator;

/**
 * The model file open in the editor used last, with a tab for each of its
 * contexts: what it says about language, icons, navigation and so on. The
 * editor shows the same settings by the parts of the model they are about.
 */
public class ModelFileNavigator extends ModelNavigator {

	public static final String ID = "com.humanfactor.emf.vernacular.workbench.ui.navigator";

	@Override
	public void createPartControl(Composite parent) {
		super.createPartControl(parent);
		setListsOpenInTables(true);
	}
}

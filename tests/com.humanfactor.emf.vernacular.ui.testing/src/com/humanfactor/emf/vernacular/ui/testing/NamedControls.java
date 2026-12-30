/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.ui.testing;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.eclipse.swt.widgets.Display;
import org.junit.jupiter.api.extension.AfterEachCallback;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;

import com.humanfactor.emf.vernacular.edit.ui.NameCheck;

/**
 * Fails a test that shows a control which a screen reader has no name for, in
 * any view, editor, wizard or dialog the test opens.
 */
public final class NamedControls implements BeforeEachCallback, AfterEachCallback {

	private NameCheck names;

	@Override
	public void beforeEach(ExtensionContext context) {
		names = Display.getCurrent() == null ? null : NameCheck.watch(Display.getCurrent());
	}

	@Override
	public void afterEach(ExtensionContext context) {
		if (names != null) {
			assertEquals(List.of(), names.finish(), "controls without a name");
		}
	}
}

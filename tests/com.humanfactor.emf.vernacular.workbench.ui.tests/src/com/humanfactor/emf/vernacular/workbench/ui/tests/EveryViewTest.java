/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.workbench.ui.tests;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.ide.IDE;
import org.eclipse.ui.views.IViewDescriptor;
import org.junit.jupiter.api.Test;

import com.humanfactor.emf.vernacular.ui.testing.NamedControls;

class EveryViewTest extends EditorTestCase {

	/** {@link NamedControls} then checks what each view shows of a file. */
	@Test
	void everyViewOpensOnAModelFile() throws Exception {
		IDE.openEditor(page(), librarian());
		settle();
		List<String> opened = new ArrayList<>();
		for (IViewDescriptor view : PlatformUI.getWorkbench().getViewRegistry().getViews()) {
			if (view.getId().startsWith("com.humanfactor.emf.vernacular.workbench.")) {
				assertNotNull(page().showView(view.getId()), view.getId());
				settle();
				opened.add(view.getId());
			}
		}
		assertTrue(opened.size() >= 9, opened::toString);
	}
}

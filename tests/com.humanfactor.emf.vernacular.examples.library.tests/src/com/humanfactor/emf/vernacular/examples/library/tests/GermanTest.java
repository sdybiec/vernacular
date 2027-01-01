/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.examples.library.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

import org.eclipse.emf.common.util.URI;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.commands.ICommandService;
import org.eclipse.ui.views.IViewDescriptor;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;

import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.app.NavigatorTabs.Tab;
import com.humanfactor.emf.vernacular.ui.testing.NamedControls;
import com.humanfactor.emf.vernacular.examples.library.Library;
import com.humanfactor.emf.vernacular.examples.library.LibraryNavigator;

/** Librarian in German, in an Eclipse started with {@code -nl de}; see this bundle's pom.xml. */
@ExtendWith(NamedControls.class)
class GermanTest {

	private final ModelDocument document = Library.getDocument();

	@TempDir
	Path folder;

	@AfterEach
	void tearDown() {
		document.close();
	}

	@Test
	void theApplicationIsInGerman() throws Exception {
		document.createNew(URI.createFileURI(folder.resolve("city.library").toString()));
		LibraryNavigator navigator = (LibraryNavigator) PlatformUI.getWorkbench().getActiveWorkbenchWindow()
				.getActivePage().findView(LibraryNavigator.ID);
		assertEquals("Bibliothek", navigator.getPartName(), "from Librarian's plugin_de.properties");
		assertEquals(List.of("Personen", "Bestand"), navigator.getTabs().stream().map(Tab::title).toList());
		List<String> views = Arrays.stream(PlatformUI.getWorkbench().getViewRegistry().getViews())
				.filter(view -> view.getId().startsWith("com.humanfactor.")).map(IViewDescriptor::getLabel).toList();
		assertTrue(views.containsAll(List.of("Modellprobleme", "Formular", "Verweise", "Suchen", "Verlauf")),
				"Vernacular's own views: " + views);
		assertEquals("Unter Wissenschaft einordnen", PlatformUI.getWorkbench().getService(ICommandService.class)
				.getCommand("com.humanfactor.emf.vernacular.examples.library.fileUnderScience").getName());
	}
}

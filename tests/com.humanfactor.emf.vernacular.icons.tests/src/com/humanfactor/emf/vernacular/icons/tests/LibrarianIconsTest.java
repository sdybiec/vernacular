/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.icons.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.resource.ResourceSet;
import org.eclipse.emf.ecore.resource.impl.ResourceSetImpl;
import org.junit.jupiter.api.Test;

import com.humanfactor.emf.vernacular.icons.IconSet;

/**
 * Librarian's committed icons are the ones its model file designs. Run with
 * {@code -Dcom.humanfactor.emf.vernacular.icons.update=true} to write them again after changing a
 * design, the palette or the model. It isn't one of Librarian's own tests, which run in Librarian:
 * Librarian doesn't start while an icon is missing.
 */
class LibrarianIconsTest {

	@Test
	void theIconsAreCurrent() throws IOException {
		Path model = Path.of(System.getProperty("vernacular.root"), "examples/com.humanfactor.emf.vernacular.examples.library/model");
		ResourceSet resourceSet = new ResourceSetImpl();
		EPackage library = (EPackage) resourceSet
				.getResource(URI.createFileURI(model.resolve("versions/2.0.0/library.ecore").toString()), true).getContents().getFirst();
		IconSet icons = IconSet.load(List.of(library), URI.createFileURI(model.resolve("library.vernacular").toString()));
		assertEquals(List.of(), icons.check());
		assertEquals(List.of(), icons.findMissing());
		assertEquals(List.of(), icons.findOutdated());
		assertEquals(List.of(), icons.findLookalikes().stream().map(Object::toString).toList(), "each is told from the others");
	}
}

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
 * Athenaeum's committed icons are the ones its four model files design between them. Run with
 * {@code -Dcom.humanfactor.emf.vernacular.icons.update=true} to write them again after changing a
 * design, the palette or the model.
 */
class AthenaeumIconsTest {

	@Test
	void theIconsAreCurrent() throws IOException {
		Path model = Path.of(System.getProperty("vernacular.root"),
				"examples/com.humanfactor.emf.vernacular.examples.athenaeum.model/model");
		ResourceSet resourceSet = new ResourceSetImpl();
		List<String> names = List.of("athenaeum", "catalog", "people", "circulation");
		List<EPackage> packages = names.stream().map(name -> (EPackage) resourceSet
				.getResource(URI.createFileURI(model.resolve(name + ".ecore").toString()), true).getContents().getFirst()).toList();
		IconSet icons = IconSet.load(packages, names.stream()
				.map(name -> URI.createFileURI(model.resolve(name + ".vernacular").toString())).toArray(URI[]::new));
		assertEquals(List.of(), icons.check());
		assertEquals(List.of(), icons.findMissing());
		assertEquals(List.of(), icons.findOutdated());
		assertEquals(List.of(), icons.findLookalikes().stream().map(Object::toString).toList(), "each is told from the others");
	}
}

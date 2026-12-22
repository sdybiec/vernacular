/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.app.codegen.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.Arrays;

import org.eclipse.core.runtime.IConfigurationElement;
import org.eclipse.core.runtime.Platform;
import org.junit.jupiter.api.Test;
import com.humanfactor.emf.vernacular.app.codegen.ui.GenerateApplicationHandler;
import com.humanfactor.emf.vernacular.app.codegen.ui.GenerateBrowserApplicationHandler;

/**
 * The Generate Application and Generate Browser Application commands are
 * contributed with their handlers, and the generators are registered with
 * EMF's code generation.
 */
class GenerateApplicationCommandTest {

	@Test
	void contributesTheCommandWithItsHandler() throws Exception {
		IConfigurationElement command = Arrays
				.stream(Platform.getExtensionRegistry().getConfigurationElementsFor("org.eclipse.ui.commands"))
				.filter(element -> "com.humanfactor.emf.vernacular.app.codegen.ui.generate".equals(element.getAttribute("id")))
				.findFirst().orElse(null);
		assertNotNull(command, "command contributed");
		assertEquals("Generate Application", command.getAttribute("name"));
		assertInstanceOf(GenerateApplicationHandler.class, command.createExecutableExtension("defaultHandler"));
	}

	@Test
	void contributesTheBrowserCommandWithItsHandler() throws Exception {
		IConfigurationElement command = Arrays
				.stream(Platform.getExtensionRegistry().getConfigurationElementsFor("org.eclipse.ui.commands"))
				.filter(element -> "com.humanfactor.emf.vernacular.app.codegen.ui.generateBrowser"
						.equals(element.getAttribute("id")))
				.findFirst().orElse(null);
		assertNotNull(command, "command contributed");
		assertEquals("Generate Browser Application", command.getAttribute("name"));
		assertInstanceOf(GenerateBrowserApplicationHandler.class, command.createExecutableExtension("defaultHandler"));
	}

	@Test
	void registersTheGeneratorAdapterFactory() {
		IConfigurationElement[] adapters = Platform.getExtensionRegistry()
				.getConfigurationElementsFor("org.eclipse.emf.codegen.ecore.generatorAdapters");
		assertEquals(1, Arrays.stream(adapters)
				.filter(element -> "com.humanfactor.emf.vernacular.app.codegen.ApplicationGeneratorAdapterFactory"
						.equals(element.getAttribute("class")))
				.count());
		assertEquals(1, Arrays.stream(adapters)
				.filter(element -> "com.humanfactor.emf.vernacular.app.codegen.BrowserApplicationGeneratorAdapterFactory"
						.equals(element.getAttribute("class")))
				.count());
	}
}

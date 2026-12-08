/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.vernacular.app.codegen.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.Arrays;

import org.eclipse.core.runtime.IConfigurationElement;
import org.eclipse.core.runtime.Platform;
import org.junit.jupiter.api.Test;
import org.vernacular.app.codegen.ui.GenerateApplicationHandler;

/**
 * The Generate Application command is contributed with its handler, and the
 * generator is registered with EMF's code generation.
 */
class GenerateApplicationCommandTest {

	@Test
	void contributesTheCommandWithItsHandler() throws Exception {
		IConfigurationElement command = Arrays
				.stream(Platform.getExtensionRegistry().getConfigurationElementsFor("org.eclipse.ui.commands"))
				.filter(element -> "org.vernacular.app.codegen.ui.generate".equals(element.getAttribute("id")))
				.findFirst().orElse(null);
		assertNotNull(command, "command contributed");
		assertEquals("Generate Application", command.getAttribute("name"));
		assertInstanceOf(GenerateApplicationHandler.class, command.createExecutableExtension("defaultHandler"));
	}

	@Test
	void registersTheGeneratorAdapterFactory() {
		IConfigurationElement[] adapters = Platform.getExtensionRegistry()
				.getConfigurationElementsFor("org.eclipse.emf.codegen.ecore.generatorAdapters");
		assertEquals(1, Arrays.stream(adapters)
				.filter(element -> "org.vernacular.app.codegen.ApplicationGeneratorAdapterFactory"
						.equals(element.getAttribute("class")))
				.count());
	}
}

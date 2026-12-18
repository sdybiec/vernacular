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

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;

import org.eclipse.emf.codegen.ecore.generator.Generator;
import org.eclipse.emf.codegen.ecore.generator.GeneratorAdapterFactory;
import org.eclipse.emf.codegen.ecore.genmodel.GenModelPackage;
import org.eclipse.emf.common.util.BasicMonitor;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.resource.URIConverter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import com.humanfactor.emf.vernacular.app.codegen.ApplicationGenerator;
import com.humanfactor.emf.vernacular.app.codegen.ApplicationGeneratorAdapterFactory;

/**
 * The application generator's factory as ModelForge creates it: from its own {@code DESCRIPTOR}, alone in the
 * generator's registry, with the application project's workspace directory mapped to a directory of its choosing.
 */
class GeneratorDescriptorTest {

	@Test
	void theDescriptorCreatesAnApplicationFactoryEachTime() {
		GeneratorAdapterFactory first = ApplicationGeneratorAdapterFactory.DESCRIPTOR.createAdapterFactory();
		GeneratorAdapterFactory second = ApplicationGeneratorAdapterFactory.DESCRIPTOR.createAdapterFactory();
		assertInstanceOf(ApplicationGeneratorAdapterFactory.class, first, "not EMF's factory");
		assertNotSame(first, second);
	}

	@Test
	void generatesThroughTheDescriptorAloneWhereTheUriMapSendsIt(@TempDir Path out) throws Exception {
		LibraryGenModel model = new LibraryGenModel("lib.descriptor");
		URI project = URI.createURI("platform:/resource/lib.descriptor.app/");
		URIConverter.URI_MAP.put(project, URI.createFileURI(out.toString()).appendSegment(""));
		Generator generator = new Generator();
		try {
			model.genModel.setCanGenerate(true);
			generator.getAdapterFactoryDescriptorRegistry().addDescriptor(GenModelPackage.eNS_URI,
					ApplicationGeneratorAdapterFactory.DESCRIPTOR);
			generator.setInput(model.genModel);
			Diagnostic diagnostic = generator.generate(model.genModel, ApplicationGenerator.PROJECT_TYPE,
					new BasicMonitor());
			assertTrue(diagnostic.getSeverity() < Diagnostic.WARNING, diagnostic::toString);
		} finally {
			generator.dispose();
			URIConverter.URI_MAP.remove(project);
		}
		String source = "src/" + model.basePackage().replace('.', '/') + "/app/";
		for (String file : new String[] { "plugin.xml", "META-INF/MANIFEST.MF", "build.properties",
				source + "LibraryNavigator.java" }) {
			assertTrue(Files.isRegularFile(out.resolve(file)), file + " in the mapped directory");
		}
	}
}

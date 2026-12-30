/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.humanfactor.emf.vernacular.edit.DisplayNames;
import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.edit.file.FileReloader;
import com.humanfactor.emf.vernacular.edit.file.VernacularFiles;

/** Model files loaded again as they are saved. */
class FileReloaderTest {

	@TempDir
	Path folder;

	private EPackage shop;
	private EClass item;
	private Path file;
	private final BlockingQueue<Runnable> modelThread = new LinkedBlockingQueue<>();
	private final List<String> reported = new CopyOnWriteArrayList<>();
	private FileReloader reloader;

	@BeforeEach
	void load() throws IOException {
		shop = EcoreFactory.eINSTANCE.createEPackage();
		shop.setName("shop");
		shop.setNsPrefix("shop");
		shop.setNsURI("http://example.org/shop/1.0");
		item = EcoreFactory.eINSTANCE.createEClass();
		item.setName("Item");
		EAttribute name = EcoreFactory.eINSTANCE.createEAttribute();
		name.setName("name");
		name.setEType(EcorePackage.Literals.ESTRING);
		item.getEStructuralFeatures().add(name);
		shop.getEClassifiers().add(item);
		file = folder.resolve("shop.vernacular");
		write("label=\"{name}\"");
		VernacularFiles.load(shop, URI.createFileURI(file.toString()));
		reloader = FileReloader.start(modelThread::add, reported::add);
	}

	@AfterEach
	void close() {
		reloader.close();
		VernacularFiles.unregister(shop);
	}

	private void write(String settings) throws IOException {
		Files.writeString(file, """
				<?xml version="1.0" encoding="UTF-8"?>
				<vernacular:VernacularModel xmi:version="2.0" xmlns:xmi="http://www.omg.org/XMI"
				    xmlns:vernacular="http://www.humanfactor.com/vernacular/file/1.0"
				    packageURI="http://example.org/shop" modelVersion="1.0">
				  <language name="Item" %s/>
				</vernacular:VernacularModel>
				""".formatted(settings));
	}

	private void reload() throws InterruptedException {
		Runnable next = modelThread.poll(20, TimeUnit.SECONDS);
		assertTrue(next != null, "the change is noticed");
		next.run();
	}

	private String label() {
		return String.valueOf(Presentation.fromAnnotations().getLabel(item));
	}

	@Test
	void appliesASavedChangeOnTheModelsThread() throws Exception {
		write("label=\"{name}, changed\"");
		Runnable next = modelThread.poll(20, TimeUnit.SECONDS);
		assertEquals("{name}", label(), "not before the model's thread gets to it");
		next.run();
		assertEquals("{name}, changed", label());
		write("label=\"{name}, changed again\"");
		reload();
		assertEquals("{name}, changed again", label());
		assertEquals(List.of(), reported);
		assertEquals(null, modelThread.poll(1200, TimeUnit.MILLISECONDS), "once for each change");
	}

	@Test
	void changesWhatWasReadBeforeItApplies() throws Exception {
		reloader.close();
		reloader = FileReloader.start(modelThread::add, reported::add, (ePackage, files) -> {
			assertEquals(shop, ePackage);
			files.get(0).getLanguage().get(0).setDisplayName("Prepared");
		});
		reload();
		assertEquals("Prepared", DisplayNames.name(item), "once at the start, though nothing changed");
		assertEquals(null, modelThread.poll(1200, TimeUnit.MILLISECONDS), "only once");
		write("label=\"{name}, changed\"");
		reload();
		assertEquals("{name}, changed", label());
		assertEquals("Prepared", DisplayNames.name(item));
		assertEquals(List.of(), reported);
	}

	@Test
	void leavesOutMistakesAndKeepsWhatItCannotReplace() throws Exception {
		write("label=\"{nam}\" displayName=\"Thing\"");
		reload();
		assertEquals("Thing", DisplayNames.name(item), "what is right applies");
		assertEquals(1, reported.size());
		assertTrue(reported.get(0).contains("nam"), reported.toString());

		Files.writeString(file, "<half");
		reload();
		assertEquals("Thing", DisplayNames.name(item));
		assertEquals(2, reported.size(), reported.toString());

		write("label=\"{name}\" displayName=\"Article\"");
		reload();
		assertEquals("Article", DisplayNames.name(item), "mended");
	}

	@Test
	void followsTheTranslationsBesideTheFile() throws Exception {
		Path translations = folder.resolve("shop.properties");
		Files.writeString(translations, "item=Thing");
		write("displayName=\"%item\"");
		reload();
		assertEquals("Thing", DisplayNames.name(item));
		Files.writeString(translations, "item=Article");
		reload();
		assertEquals("Article", DisplayNames.name(item));
	}

	@Test
	void leavesSettingsThatNoLongerComeFromTheFile() throws Exception {
		VernacularFiles.unregister(shop);
		write("label=\"{name}, changed\"");
		assertEquals(null, modelThread.poll(1500, TimeUnit.MILLISECONDS));
	}
}

/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.app.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.util.EList;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.app.ModelEvolution;
import com.humanfactor.emf.vernacular.edit.delete.DeletionRules;
import com.humanfactor.emf.vernacular.edit.file.VernacularFiles;
import com.humanfactor.emf.vernacular.model.ClassLanguage;
import com.humanfactor.emf.vernacular.model.ClassTables;
import com.humanfactor.emf.vernacular.model.FeatureLanguage;
import com.humanfactor.emf.vernacular.model.FeatureColumn;
import com.humanfactor.emf.vernacular.model.VernacularFactory;
import com.humanfactor.emf.vernacular.model.VernacularModel;

import com.humanfactor.emf.bindery.core.EDocumentDiagnostic;
import com.humanfactor.emf.bindery.core.EDocumentWarningHandler.Decision;

/**
 * A shelf model in two versions, read from {@code model/versions}: in 2.0.0 the
 * class {@code Volume} became {@code Book} and its {@code caption} became
 * {@code title}.
 */
class ModelEvolutionTest {

	private static final String V1 = "http://www.humanfactor.com/vernacular/shelf/1.0.0";
	private static final String V2 = "http://www.humanfactor.com/vernacular/shelf/2.0.0";

	private static ModelEvolution evolution;

	private final List<String> warnings = new ArrayList<>();
	private ModelDocument document;

	@TempDir
	Path folder;

	@BeforeAll
	static void evolve() {
		evolution = ModelEvolution
				.builder(URI.createPlatformPluginURI("/com.humanfactor.emf.vernacular.app.tests/model/versions/", true), "shelf")
				.versions("1.0.0", "2.0.0")
				.migrator(ModelEvolution.renaming(V1, V2, "Volume:Book", "Volume/caption:title"))
				.build();
		evolution.register();
	}

	@AfterEach
	void tearDown() {
		if (document != null) {
			document.close();
		}
	}

	private EClass shelf() {
		return (EClass) evolution.getCurrentPackage().getEClassifier("Shelf");
	}

	private ModelDocument document(Decision answer) {
		document = new ModelDocument(shelf(), new ReflectiveItemProviderAdapterFactory(), DeletionRules.clearAll());
		document.setWarningHandler(warning -> {
			warnings.add(warning.getError().getCode());
			return answer;
		});
		return document;
	}

	/** A shelf saved with 1.0.0, holding one volume. */
	private URI oldShelf() throws IOException {
		Path file = folder.resolve("old.shelf");
		Files.writeString(file, """
				<?xml version="1.0" encoding="UTF-8"?>
				<shelf:Shelf xmi:version="2.0" xmlns:xmi="http://www.omg.org/XMI" xmlns:shelf="%s">
				  <items caption="Dune" shelfMark="F-HER"/>
				</shelf:Shelf>
				""".formatted(V1), StandardCharsets.UTF_8);
		return URI.createFileURI(file.toString());
	}

	@Test
	void readsEveryVersion() {
		assertEquals(V2, evolution.getCurrentNsURI());
		EPackage current = evolution.getCurrentPackage();
		assertEquals(V2, current.getNsURI());
		assertNotNull(current.getEClassifier("Book"));
		EPackage first = evolution.getPackage(V1);
		assertNotNull(first.getEClassifier("Volume"));
		assertNull(first.getEClassifier("Book"));
		assertSame(current, EPackage.Registry.INSTANCE.getEPackage(V2), "registered");
		assertSame(first, EPackage.Registry.INSTANCE.getEPackage(V1), "registered");
		assertThrows(IllegalArgumentException.class, () -> evolution.getPackage("http://www.humanfactor.com/vernacular/shelf/3.0.0"));
	}

	@Test
	void refusesMalformedRenamesAndVersions() {
		assertThrows(IllegalArgumentException.class, () -> ModelEvolution.renaming(V1, V2, "caption->title"));
		assertThrows(IllegalStateException.class,
				() -> ModelEvolution.builder(URI.createURI("platform:/plugin/com.humanfactor.emf.vernacular.app.tests/model/versions/"),
						"shelf").versions("one").build());
		assertThrows(IllegalStateException.class,
				() -> ModelEvolution.builder(URI.createURI("platform:/plugin/com.humanfactor.emf.vernacular.app.tests/model/versions/"),
						"shelf").build());
	}

	@Test
	void opensAnOlderModelUpgradedOnceAsked() throws IOException {
		ModelDocument shelves = document(Decision.CONTINUE);
		Diagnostic result = shelves.open(oldShelf());
		assertTrue(result.getSeverity() < Diagnostic.ERROR, result::getMessage);
		assertEquals(List.of("EDOC-202"), warnings);

		EObject root = shelves.getRoot();
		assertSame(shelf(), root.eClass());
		@SuppressWarnings("unchecked")
		EList<EObject> items = (EList<EObject>) root.eGet(shelf().getEStructuralFeature("items"));
		assertEquals(1, items.size());
		EObject book = items.get(0);
		assertEquals("Book", book.eClass().getName());
		assertEquals("Dune", book.eGet(book.eClass().getEStructuralFeature("title")));
		assertEquals("F-HER", book.eGet(book.eClass().getEStructuralFeature("shelfMark")));
		assertTrue(shelves.isDirty(), "the upgrade is not saved yet");

		assertTrue(shelves.save().getSeverity() < Diagnostic.ERROR);
		String saved = Files.readString(Path.of(Objects.requireNonNull(shelves.getURI().toFileString())));
		assertTrue(saved.contains(V2), saved);
		assertTrue(saved.contains("title=\"Dune\""), saved);
		assertFalse(saved.contains(V1), saved);
	}

	@Test
	void leavesAnOlderModelAloneWhenTheUpgradeIsDeclined() throws IOException {
		ModelDocument shelves = document(Decision.CANCEL);
		URI uri = oldShelf();
		String before = Files.readString(Path.of(uri.toFileString()));
		Diagnostic result = shelves.open(uri);
		assertEquals(Diagnostic.CANCEL, result.getSeverity());
		assertEquals("EDOC-202", ((EDocumentDiagnostic) result.getData().get(0)).getError().getCode());
		assertFalse(shelves.isOpen());
		assertEquals(before, Files.readString(Path.of(uri.toFileString())));
	}

	/** A Vernacular model file for the shelf, checked against 1.0.0. */
	private static VernacularModel shelfFile(String version) {
		VernacularFactory files = VernacularFactory.eINSTANCE;
		VernacularModel file = files.createVernacularModel();
		file.setPackageURI("http://www.humanfactor.com/vernacular/shelf");
		file.setModelVersion(version);
		ClassLanguage volume = files.createClassLanguage();
		volume.setName("Volume");
		volume.setLabel("caption: {caption}[ ({shelfMark})]");
		FeatureLanguage caption = files.createFeatureLanguage();
		caption.setName("caption");
		volume.getFeatures().add(caption);
		FeatureColumn column = files.createFeatureColumn();
		column.setFeature("caption");
		ClassTables volumeTables = files.createClassTables();
		volumeTables.setName("Volume");
		volumeTables.getColumns().add(column);
		file.getTables().add(volumeTables);
		file.getLanguage().add(volume);
		ClassLanguage shelf = files.createClassLanguage();
		shelf.setName("Shelf");
		shelf.setLabel("{items#} volumes");
		file.getLanguage().add(shelf);
		return file;
	}

	@Test
	void updateFileRenamesWhatTheMigratorsRenameAndRecordsTheCurrentVersion() {
		VernacularModel file = shelfFile("1.0.0");

		ModelEvolution.FileUpdate update = evolution.updateFile(file);

		assertEquals("1.0.0", update.fromVersion());
		assertEquals("2.0.0", update.toVersion());
		assertEquals("2.0.0", file.getModelVersion());
		ClassLanguage book = file.getLanguage().get(0);
		assertEquals("Book", book.getName(), "Volume:Book");
		assertEquals("caption: {title}[ ({shelfMark})]", book.getLabel(), "Volume/caption:title, in the template only");
		assertEquals("title", book.getFeatures().get(0).getName());
		assertEquals("title", ((FeatureColumn) file.getTables().get(0).getColumns().get(0)).getFeature());
		assertEquals("{items#} volumes", file.getLanguage().get(1).getLabel(), "items wasn't renamed");
		assertEquals(List.of(), update.unmapped());
		assertEquals(5, update.renamed().size(), update.renamed().toString());
		// The updated file is one the current version accepts.
		assertNotNull(VernacularFiles.check(evolution.getCurrentPackage(), List.of(file)));
	}

	@Test
	void updateFileLeavesAFileAtTheCurrentVersionAsItIs() {
		VernacularModel file = shelfFile("2.0.0");

		ModelEvolution.FileUpdate update = evolution.updateFile(file);

		assertTrue(update.isCurrent());
		assertEquals("Volume", file.getLanguage().get(0).getName());
	}

	@Test
	void updateFileNeedsTheFilesPackageAndAVersionTheModelHas() {
		VernacularModel other = shelfFile("1.0.0");
		other.setPackageURI("http://www.humanfactor.com/vernacular/other");
		assertThrows(IllegalArgumentException.class, () -> evolution.updateFile(other));
		assertThrows(IllegalArgumentException.class, () -> evolution.updateFile(shelfFile(null)));
		assertThrows(IllegalArgumentException.class, () -> evolution.updateFile(shelfFile("1.5.0")));
		assertThrows(IllegalArgumentException.class, () -> evolution.updateFile(shelfFile("3.0.0")));
	}
}

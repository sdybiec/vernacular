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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;

import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.edit.command.AddCommand;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import com.humanfactor.emf.vernacular.app.Exporter;
import com.humanfactor.emf.vernacular.app.Importer;
import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.edit.delete.DeletionRules;
import com.humanfactor.emf.vernacular.validation.tests.LibraryModel;

/** Importing into and exporting from a document. */
class ImportExportTest {

	private final LibraryModel m = LibraryModel.INSTANCE;
	private ReflectiveItemProviderAdapterFactory itemProviders;
	private ModelDocument document;

	@TempDir
	Path folder;

	/** Reads one book title a line. */
	private final Importer titles = new Importer() {
		@Override
		public String getName() {
			return "Titles, one a line";
		}

		@Override
		public List<String> getExtensions() {
			return List.of("txt");
		}

		@Override
		public Command read(ModelDocument d, URI source) throws IOException {
			List<EObject> books = Files.readAllLines(Path.of(source.toFileString()), StandardCharsets.UTF_8).stream()
					.filter(line -> !line.isBlank()).map(m::newBook).toList();
			return books.isEmpty() ? null : AddCommand.create(d.getEditingDomain(), d.getRoot(), m.libraryBooks, books);
		}
	};

	/** Writes one book title a line. */
	private final Exporter catalog = new Exporter() {
		@Override
		public String getName() {
			return "Catalog";
		}

		@Override
		public void write(ModelDocument d, URI target) throws IOException {
			Files.writeString(Path.of(target.toFileString()), m.books(d.getRoot()).stream()
					.map(b -> (String) b.eGet(m.bookTitle)).collect(Collectors.joining("\n")));
		}
	};

	@BeforeEach
	void setUp() {
		itemProviders = new ReflectiveItemProviderAdapterFactory();
		document = new ModelDocument(m.library, itemProviders, DeletionRules.clearAll());
		document.createNew(URI.createFileURI(folder.resolve("city.library").toString()));
	}

	@AfterEach
	void tearDown() {
		document.close();
		itemProviders.dispose();
	}

	private URI write(String name, String text) throws IOException {
		return URI.createFileURI(Files.writeString(folder.resolve(name), text).toString());
	}

	@Test
	void anImportIsOneCommandThatUndoesWhole() throws IOException {
		document.addImporter(titles);
		assertEquals(List.of(titles), document.getImporters());
		Diagnostic result = document.importFrom(titles, write("new.txt", "Dune\nSolaris\n"));
		assertEquals(Diagnostic.OK, result.getSeverity());
		assertEquals(2, m.books(document.getRoot()).size());
		assertTrue(document.isDirty());
		assertEquals("Import from new.txt",
				document.getEditingDomain().getCommandStack().getUndoCommand().getLabel());

		document.getEditingDomain().getCommandStack().undo();
		assertEquals(0, m.books(document.getRoot()).size(), "one Undo reverses the whole import");
	}

	@Test
	void anImportThatFailsChangesNothingAndSaysWhy() throws IOException {
		Diagnostic missing = document.importFrom(titles, URI.createFileURI(folder.resolve("gone.txt").toString()));
		assertEquals(Diagnostic.ERROR, missing.getSeverity());
		assertTrue(missing.getMessage().startsWith("gone.txt could not be imported: "), missing.getMessage());

		Diagnostic empty = document.importFrom(titles, write("empty.txt", "\n"));
		assertEquals("empty.txt has nothing to import.", empty.getMessage());
		assertEquals(0, m.books(document.getRoot()).size());
		assertTrue(!document.getEditingDomain().getCommandStack().canUndo());
	}

	@Test
	void anExportWritesTheModel() throws IOException {
		document.importFrom(titles, write("new.txt", "Dune\nSolaris"));
		document.addExporter(catalog);
		URI target = URI.createFileURI(folder.resolve("catalog.txt").toString());
		assertEquals(Diagnostic.OK, document.exportTo(catalog, target).getSeverity());
		assertEquals("Dune\nSolaris", Files.readString(folder.resolve("catalog.txt")));

		Diagnostic failed = document.exportTo(catalog, URI.createFileURI(folder.resolve("no/such/dir.txt").toString()));
		assertEquals(Diagnostic.ERROR, failed.getSeverity());
		assertTrue(failed.getMessage().startsWith("dir.txt could not be written: "), failed.getMessage());
	}
}

/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.app.ui.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.edit.command.AddCommand;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.eclipse.jface.action.IAction;
import org.eclipse.jface.action.IContributionItem;
import org.eclipse.jface.action.MenuManager;
import org.eclipse.jface.dialogs.DialogSettings;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import com.humanfactor.emf.vernacular.app.Exporter;
import com.humanfactor.emf.vernacular.app.Importer;
import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.app.ui.DocumentActions;
import com.humanfactor.emf.vernacular.app.ui.Interaction;
import com.humanfactor.emf.vernacular.app.ui.Interaction.Answer;
import com.humanfactor.emf.vernacular.app.ui.RecentDocuments;
import com.humanfactor.emf.vernacular.app.ui.TransferWizard;
import com.humanfactor.emf.vernacular.edit.delete.DeletionRules;
import com.humanfactor.emf.vernacular.ui.testing.NamedControls;
import com.humanfactor.emf.vernacular.validation.tests.LibraryModel;

import com.humanfactor.emf.bindery.core.EDocumentDiagnostic;
import com.humanfactor.emf.bindery.core.EDocumentWarningHandler.Decision;

@ExtendWith(NamedControls.class)
class DocumentActionsTest {

	/** Answers from queues, and records what it was asked. */
	static final class Script implements Interaction {
		final Deque<URI> files = new ArrayDeque<>();
		final Deque<Answer> answers = new ArrayDeque<>();
		final Deque<Decision> warnings = new ArrayDeque<>();
		final List<String> asked = new ArrayList<>();
		final List<String> errors = new ArrayList<>();

		@Override
		public URI chooseToOpen(Shell shell, List<String> extensions) {
			asked.add("open " + extensions);
			return files.poll();
		}

		@Override
		public URI chooseToSave(Shell shell, List<String> extensions, URI current) {
			asked.add("save " + (current == null ? null : current.lastSegment()));
			return files.poll();
		}

		@Override
		public Answer askToSave(Shell shell, String name) {
			asked.add("ask " + name);
			return answers.poll();
		}

		@Override
		public void showError(Shell shell, String title, Diagnostic diagnostic) {
			errors.add(title);
		}

		@Override
		public Decision answerWarning(Shell shell, EDocumentDiagnostic warning) {
			asked.add(warning.getError().getCode());
			return warnings.isEmpty() ? Decision.CANCEL : warnings.pop();
		}

		TransferWizard.Request<Importer> importRequest;
		TransferWizard.Request<Exporter> exportRequest;

		@Override
		public TransferWizard.Request<Importer> askImport(Shell shell, List<Importer> importers) {
			asked.add("import " + importers.stream().map(Importer::getName).toList());
			return importRequest;
		}

		@Override
		public TransferWizard.Request<Exporter> askExport(Shell shell, List<Exporter> exporters) {
			asked.add("export " + exporters.stream().map(Exporter::getName).toList());
			return exportRequest;
		}
	}

	private final LibraryModel m = LibraryModel.INSTANCE;
	private ReflectiveItemProviderAdapterFactory itemProviders;
	private ModelDocument document;
	private Shell shell;
	private RecentDocuments recent;
	private Script script;
	private DocumentActions actions;

	@TempDir
	Path folder;

	@BeforeEach
	void setUp() {
		itemProviders = new ReflectiveItemProviderAdapterFactory();
		document = new ModelDocument(m.library, itemProviders, DeletionRules.clearAll());
		shell = new Shell(Display.getDefault());
		recent = new RecentDocuments(new DialogSettings("test"), 3);
		script = new Script();
		actions = new DocumentActions(document, () -> shell, List.of("library"), recent).setInteraction(script);
	}

	@AfterEach
	void tearDown() {
		actions.dispose();
		shell.dispose();
		itemProviders.dispose();
		document.close();
	}

	private URI file(String name) {
		return URI.createFileURI(folder.resolve(name).toString());
	}

	private void edit() {
		EditingDomain domain = document.getEditingDomain();
		domain.getCommandStack().execute(SetCommand.create(domain, document.getRoot(), m.libraryName, "Changed"));
	}

	private void saved(String name) {
		document.createNew(file(name));
		document.save();
	}

	@Test
	void actionsFollowTheDocument() {
		assertFalse(actions.getSaveAction().isEnabled());
		assertFalse(actions.getSaveAsAction().isEnabled());
		assertFalse(actions.getCloseAction().isEnabled());
		assertTrue(actions.getOpenAction().isEnabled());
		saved("city.library");
		assertTrue(actions.getSaveAsAction().isEnabled());
		assertTrue(actions.getCloseAction().isEnabled());
		assertFalse(actions.getSaveAction().isEnabled());
		edit();
		assertTrue(actions.getSaveAction().isEnabled());
		actions.getSaveAction().run();
		assertFalse(document.isDirty());
		assertFalse(actions.getSaveAction().isEnabled());
	}

	@Test
	void newAsksWhereAndRemembersIt() {
		script.files.add(file("new.library"));
		actions.getNewAction().run();
		assertEquals(List.of("save null"), script.asked);
		assertEquals(file("new.library"), document.getURI());
		assertTrue(Files.exists(folder.resolve("new.library")), "Bindery stores a new model at once");
		assertFalse(document.isDirty());
		assertEquals(List.of(file("new.library")), recent.get());
	}

	@Test
	void cancellingTheFileDialogChangesNothing() {
		saved("city.library");
		actions.getOpenAction().run();
		actions.getNewAction().run();
		actions.getSaveAsAction().run();
		assertEquals(List.of("open [library]", "save null", "save city.library"), script.asked);
		assertEquals(file("city.library"), document.getURI());
	}

	@Test
	void unsavedChangesAreSavedDiscardedOrKept() {
		saved("city.library");
		EObject root = document.getRoot();
		edit();
		script.answers.add(Answer.CANCEL);
		actions.getCloseAction().run();
		assertSame(root, document.getRoot(), "cancelled");

		script.answers.add(Answer.SAVE);
		actions.getCloseAction().run();
		assertFalse(document.isOpen());
		assertTrue(Files.exists(folder.resolve("city.library")));
		document.open(file("city.library"));
		assertEquals("Changed", document.getRoot().eGet(m.libraryName));

		edit();
		script.answers.add(Answer.DISCARD);
		script.files.add(file("other.library"));
		actions.getNewAction().run();
		assertEquals(file("other.library"), document.getURI());
		assertEquals(List.of("ask city.library", "ask city.library", "ask city.library", "save null"),
				script.asked);
	}

	@Test
	void aFailedSaveKeepsTheModel() throws Exception {
		saved("city.library");
		edit();
		Files.delete(folder.resolve("city.library"));
		Files.createDirectory(folder.resolve("city.library"));
		script.answers.add(Answer.SAVE);
		// Bindery first asks whether to write over a file that changed on disk (EDOC-403).
		script.warnings.add(Decision.CONTINUE);
		actions.getCloseAction().run();
		assertTrue(document.isOpen());
		assertEquals(List.of("Save Failed"), script.errors);
	}

	@Test
	void openAndSaveAsRememberModels() {
		saved("a.library");
		saved("b.library");
		document.close();
		script.files.add(file("a.library"));
		actions.getOpenAction().run();
		assertEquals(file("a.library"), document.getURI());
		script.files.add(file("c.library"));
		actions.getSaveAsAction().run();
		assertEquals(file("c.library"), document.getURI());
		script.files.add(file("b.library"));
		actions.getOpenAction().run();
		assertEquals(List.of(file("b.library"), file("c.library"), file("a.library")), recent.get());

		List<IAction> items = actions.getRecentActions();
		assertEquals("&1 b.library", items.get(0).getText());
		assertEquals(folder.resolve("c.library").toString(), items.get(1).getToolTipText());
		items.get(2).run();
		assertEquals(file("a.library"), document.getURI());
		assertEquals(file("a.library"), recent.get().get(0));
	}

	@Test
	void aMissingRecentModelIsForgotten() throws Exception {
		saved("gone.library");
		recent.add(file("gone.library"));
		document.close();
		Files.delete(folder.resolve("gone.library"));
		actions.getRecentActions().get(0).run();
		assertEquals(List.of("Open Failed"), script.errors);
		assertTrue(recent.get().isEmpty());
		assertNull(document.getURI());
	}

	@Test
	void recentListsAreBoundedAndPersistent() {
		DialogSettings settings = new DialogSettings("test");
		RecentDocuments list = new RecentDocuments(settings, 2);
		list.add(file("a.library"));
		list.add(file("b.library"));
		list.add(file("a.library"));
		list.add(file("c.library"));
		assertEquals(List.of(file("c.library"), file("a.library")), new RecentDocuments(settings, 2).get());
	}

	@Test
	void fillsAFileMenu() {
		recent.add(file("a.library"));
		MenuManager menu = new MenuManager("&File");
		actions.fillFileMenu(menu);
		List<String> texts = new ArrayList<>();
		menu.createContextMenu(shell);
		menu.updateAll(true);
		for (org.eclipse.swt.widgets.MenuItem item : menu.getMenu().getItems()) {
			texts.add(item.getText().replaceAll("\t.*", ""));
		}
		assertEquals(List.of("&New...", "&Open...", "", "&Close", "", "&Save", "Save &As...", "", "&1 a.library"),
				texts);
		for (IContributionItem item : menu.getItems()) {
			item.dispose();
		}
	}

	@Test
	void importAndExportRunWhatTheUserChose() throws Exception {
		Importer books = new Importer() {
			@Override
			public String getName() {
				return "Books";
			}

			@Override
			public Command read(ModelDocument d, URI source) {
				return AddCommand.create(d.getEditingDomain(), d.getRoot(), m.libraryBooks, m.newBook(source.lastSegment()));
			}
		};
		List<URI> written = new ArrayList<>();
		Exporter report = new Exporter() {
			@Override
			public String getName() {
				return "Report";
			}

			@Override
			public void write(ModelDocument d, URI target) throws IOException {
				if (target.lastSegment().startsWith("bad")) {
					throw new IOException("disk full");
				}
				written.add(target);
			}
		};
		assertFalse(actions.getImportAction().isEnabled(), "no model is open");
		document.addImporter(books);
		document.addExporter(report);
		document.createNew(file("city.library"));
		assertTrue(actions.getImportAction().isEnabled());
		assertTrue(actions.getExportAction().isEnabled());

		script.importRequest = new TransferWizard.Request<>(books, file("dune.txt"));
		actions.getImportAction().run();
		assertEquals("dune.txt", m.books(document.getRoot()).get(0).eGet(m.bookTitle));

		script.exportRequest = new TransferWizard.Request<>(report, file("report.html"));
		actions.getExportAction().run();
		assertEquals(List.of(file("report.html")), written);
		assertEquals(List.of("import [Books]", "export [Report]"), script.asked.stream()
				.filter(a -> a.startsWith("import") || a.startsWith("export")).toList());
		assertEquals(List.of(), script.errors);

		script.exportRequest = new TransferWizard.Request<>(report, file("bad.html"));
		actions.getExportAction().run();
		assertEquals(List.of("Export Failed"), script.errors);

		script.importRequest = null;
		actions.getImportAction().run();
		assertEquals(1, m.books(document.getRoot()).size(), "cancelled");
	}

	@Test
	void importAndExportAreDisabledWithoutImportersOrExporters() {
		document.createNew(file("city.library"));
		assertFalse(actions.getImportAction().isEnabled());
		assertFalse(actions.getExportAction().isEnabled());
	}

	@Test
	void theFileMenuShowsImportAndExportOnlyWhenThereAreSome() {
		document.addExporter(new Exporter() {
			@Override
			public String getName() {
				return "Report";
			}

			@Override
			public void write(ModelDocument d, URI target) {
			}
		});
		MenuManager menu = new MenuManager("&File");
		actions.fillFileMenu(menu);
		menu.createContextMenu(shell);
		menu.updateAll(true);
		List<String> texts = new ArrayList<>();
		for (org.eclipse.swt.widgets.MenuItem item : menu.getMenu().getItems()) {
			texts.add(item.getText().replaceAll("\t.*", ""));
		}
		assertEquals(List.of("&New...", "&Open...", "", "&Close", "", "&Save", "Save &As...", "", "&Export...", ""),
				texts);
	}
}

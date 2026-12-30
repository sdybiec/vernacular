/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit.ui.table;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.emf.common.command.BasicCommandStack;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.impl.ResourceImpl;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.edit.domain.AdapterFactoryEditingDomain;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.eclipse.jface.viewers.CellLabelProvider;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.Text;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.edit.PresentationAdapterFactory;
import com.humanfactor.emf.vernacular.edit.file.VernacularFiles;
import com.humanfactor.emf.vernacular.model.ClassTables;
import com.humanfactor.emf.vernacular.model.FeatureColumn;
import com.humanfactor.emf.vernacular.model.VernacularFactory;
import com.humanfactor.emf.vernacular.model.VernacularModel;
import com.humanfactor.emf.vernacular.ui.testing.NamedControls;
import com.humanfactor.emf.vernacular.validation.tests.LibraryModel;

/** Path columns, computed columns and columns' own tooltips. */
@ExtendWith(NamedControls.class)
class ComputedColumnsTest {

	private final LibraryModel m = LibraryModel.INSTANCE;
	private ReflectiveItemProviderAdapterFactory itemProviders;
	private PresentationAdapterFactory factory;
	private EditingDomain domain;
	private Shell shell;
	private EObject library;
	private EObject herbert;
	private EObject dune;
	private EObject emma;

	@BeforeEach
	void setUp() {
		itemProviders = new ReflectiveItemProviderAdapterFactory();
		factory = new PresentationAdapterFactory(itemProviders,
				Presentation.empty().label(m.writer, "{name}").label(m.book, "{title}"));
		domain = new AdapterFactoryEditingDomain(factory, new BasicCommandStack());
		Resource resource = new ResourceImpl(URI.createURI("test:library"));
		domain.getResourceSet().getResources().add(resource);
		library = m.newLibrary("City");
		herbert = m.newWriter("Frank Herbert");
		dune = m.newBook("Dune");
		dune.eSet(m.bookPages, 90);
		dune.eSet(m.bookAuthor, herbert);
		emma = m.newBook("Emma");
		emma.eSet(m.bookPages, 474);
		m.writers(library).add(herbert);
		m.books(library).addAll(List.of(dune, emma));
		resource.getContents().add(library);
		shell = new Shell(Display.getDefault());
	}

	@AfterEach
	void tearDown() {
		shell.dispose();
		factory.dispose();
		itemProviders.dispose();
	}

	private ModelTable table(Column... columns) {
		ModelTable table = new ModelTable(shell, domain, factory, List.of(columns));
		table.setInput(library, m.libraryBooks);
		return table;
	}

	private static List<String> column(ModelTable table, int index) {
		Table control = table.getViewer().getTable();
		List<String> texts = new ArrayList<>();
		for (int i = 0; i < control.getItemCount(); i++) {
			texts.add(control.getItem(i).getText(index));
		}
		return texts;
	}

	/** Types into the cell editor a table has open, and applies it. */
	private static void type(ModelTable table, String value) {
		Text text = null;
		for (Control child : table.getViewer().getTable().getChildren()) {
			if (child instanceof Text t) {
				text = t;
			}
		}
		assertNotNull(text, "a text cell editor");
		text.setText(value);
		text.notifyListeners(SWT.DefaultSelection, new Event());
	}

	@Test
	void pathColumnsShowFollowAndEditWhatThePathReaches() {
		Column author = Column.path(m.book, "author.name");
		assertEquals("author.name", author.id());
		assertTrue(author.isPath());
		assertEquals(Column.of(m.bookTitle), Column.path(m.book, "title"), "one step is a feature column");
		assertThrows(IllegalArgumentException.class, () -> Column.path(m.book, "^"),
				"a path must end with a feature");
		ModelTable table = table(Column.label(), author);
		assertEquals("Author Name", table.getViewer().getTable().getColumn(1).getText());
		assertEquals(List.of("Frank Herbert", ""), column(table, 1));

		domain.getCommandStack().execute(SetCommand.create(domain, herbert, m.writerName, "F. Herbert"));
		assertEquals(List.of("F. Herbert", ""), column(table, 1), "refreshed though the writer is no row");

		table.getViewer().editElement(dune, 1);
		type(table, "Frank Patrick Herbert");
		assertEquals("Frank Patrick Herbert", herbert.eGet(m.writerName), "edits the writer");
		domain.getCommandStack().undo();
		assertEquals("F. Herbert", herbert.eGet(m.writerName));
		table.getViewer().editElement(emma, 1);
		assertFalse(table.getViewer().isCellEditorActive(), "no author to edit");
	}

	@Test
	void computedColumnsShowSortEditAndRefresh() {
		Column length = Column.computed(m.book, "length", "Length",
				book -> (Integer) book.eGet(m.bookPages), "pages")
				.withText(value -> value + " pp.")
				.withEdit((book, text) -> SetCommand.create(domain, book, m.bookPages,
						Integer.valueOf(text.replace("pp.", "").strip())))
				.withToolTip(book -> "Pages of " + book.eGet(m.bookTitle));
		Column byline = Column.computed(m.book, "byline", "Byline", book -> book.eGet(m.bookAuthor), "author.name");
		ModelTable table = table(Column.label(), length, byline);
		Table control = table.getViewer().getTable();
		assertEquals(List.of("Length", "Byline"), List.of(control.getColumn(1).getText(), control.getColumn(2).getText()));
		assertEquals(List.of("90 pp.", "474 pp."), column(table, 1));
		assertEquals(List.of("Frank Herbert", ""), column(table, 2), "objects show their labels");

		table.sortBy(length);
		table.sortBy(length);
		assertEquals(List.of("Emma", "Dune"), column(table, 0), "by value, not text: 474 > 90");

		domain.getCommandStack().execute(SetCommand.create(domain, herbert, m.writerName, "F. Herbert"));
		assertEquals(List.of("", "F. Herbert"), column(table, 2), "refreshed by its path");

		table.getViewer().editElement(dune, 1);
		type(table, "120 pp.");
		assertEquals(120, dune.eGet(m.bookPages));
		assertTrue(domain.getCommandStack().canUndo());
		domain.getCommandStack().undo();
		assertEquals(90, dune.eGet(m.bookPages));
		table.getViewer().editElement(dune, 2);
		assertFalse(table.getViewer().isCellEditorActive(), "no edit function");

		CellLabelProvider labels = table.getViewer().getLabelProvider(1);
		assertEquals("Pages of Dune", labels.getToolTipText(dune));
		assertNull(table.getViewer().getLabelProvider(2).getToolTipText(dune));
	}

	@Test
	void anyColumnCanHaveItsOwnTooltips() {
		ModelTable table = table(Column.label().withToolTip(book -> "A book"),
				Column.of(m.bookPages).withToolTip(book -> book.eGet(m.bookPages) + " pages"));
		assertEquals("A book", table.getViewer().getLabelProvider(0).getToolTipText(dune));
		assertEquals("90 pages", table.getViewer().getLabelProvider(1).getToolTipText(dune));
		assertThrows(IllegalStateException.class, () -> Column.of(m.bookPages).withText(Object::toString));
	}

	@Test
	void specsAndFilesAcceptPaths() {
		assertEquals(List.of(Column.label(), Column.path(m.book, "author.name")),
				TableColumns.parse(m.book, "label, author.name"));
		IllegalArgumentException wrong = assertThrows(IllegalArgumentException.class,
				() -> TableColumns.parse(m.book, "author.nam"));
		assertTrue(wrong.getMessage().startsWith("In column 'author.nam' of Book, "), wrong.getMessage());
		assertEquals(List.of(Column.label(), Column.path(m.book, "author.name")),
				TableColumns.parseTree(m.library, "label, author.name"), "found below the root");

		VernacularFactory files = VernacularFactory.eINSTANCE;
		VernacularModel file = files.createVernacularModel();
		file.setPackageURI(m.book.getEPackage().getNsURI());
		ClassTables bookEntry = files.createClassTables();
		bookEntry.setName("Book");
		FeatureColumn author = files.createFeatureColumn();
		author.setFeature("author.name");
		bookEntry.getColumns().add(author);
		file.getTables().add(bookEntry);
		VernacularFiles.register(m.book.getEPackage(), file);
		try {
			assertEquals(List.of(Column.path(m.book, "author.name")),
					TableColumns.fromAnnotations().getColumns(m.book));
		} finally {
			VernacularFiles.unregister(m.book.getEPackage());
		}
	}
}

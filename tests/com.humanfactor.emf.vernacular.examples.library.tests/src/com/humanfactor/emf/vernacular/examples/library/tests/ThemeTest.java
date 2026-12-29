/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.examples.library.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.List;

import org.eclipse.e4.ui.css.swt.theme.IThemeEngine;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.edit.command.AddCommand;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.jface.dialogs.Dialog;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.swt.custom.StyleRange;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.Tree;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.PlatformUI;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.app.ui.ModelTableEditor;
import com.humanfactor.emf.vernacular.edit.ui.ModelColors;
import com.humanfactor.emf.vernacular.examples.library.Library;
import com.humanfactor.emf.vernacular.examples.library.LibraryNavigator;

/** Librarian in Eclipse's light and dark themes: everything a view colors itself can be read in both. */
class ThemeTest {

	private static final String LIGHT = "org.eclipse.e4.ui.css.theme.e4_default";
	private static final String DARK = "org.eclipse.e4.ui.css.theme.e4_dark";
	/** What WCAG 2 asks of text. */
	private static final double READABLE = 4.5;

	private IWorkbenchPage page;
	private IThemeEngine themes;
	private final ModelDocument document = Library.getDocument();

	@TempDir
	Path folder;

	@BeforeEach
	void open() {
		page = PlatformUI.getWorkbench().getActiveWorkbenchWindow().getActivePage();
		themes = page.getWorkbenchWindow().getService(IThemeEngine.class);
		assertNotNull(themes, "runs with -cssTheme " + LIGHT);
		document.createNew(URI.createFileURI(folder.resolve("city.library").toString()));
	}

	@AfterEach
	void close() throws Exception {
		show(LIGHT);
		document.close();
	}

	private void show(String theme) throws Exception {
		themes.setTheme(theme, false);
		settle();
		assertEquals(theme, themes.getActiveTheme().getId());
	}

	private static void settle() throws Exception {
		Display display = Display.getCurrent();
		long end = System.currentTimeMillis() + 300;
		while (System.currentTimeMillis() < end) {
			if (!display.readAndDispatch()) {
				Thread.sleep(5);
			}
		}
	}

	private static double luminance(Color color) {
		double[] parts = { color.getRed(), color.getGreen(), color.getBlue() };
		for (int i = 0; i < 3; i++) {
			double part = parts[i] / 255;
			parts[i] = part <= 0.03928 ? part / 12.92 : Math.pow((part + 0.055) / 1.055, 2.4);
		}
		return 0.2126 * parts[0] + 0.7152 * parts[1] + 0.0722 * parts[2];
	}

	private static double contrast(Color one, Color other) {
		double a = luminance(one);
		double b = luminance(other);
		return (Math.max(a, b) + 0.05) / (Math.min(a, b) + 0.05);
	}

	private static void assertReadable(String name, Control on) {
		Color background = on.getBackground();
		double contrast = contrast(ModelColors.get(name), background);
		assertTrue(contrast >= READABLE, "%s on %s: %.2f".formatted(name, background, contrast));
	}

	private EObject addBook() {
		EditingDomain domain = document.getEditingDomain();
		EObject writer = EcoreUtil.create(Library.WRITER);
		writer.eSet(Library.WRITER.getEStructuralFeature("name"), "Frank Herbert");
		EObject book = EcoreUtil.create(Library.BOOK);
		book.eSet(Library.BOOK.getEStructuralFeature("title"), "Dune");
		domain.getCommandStack().execute(AddCommand.create(domain, document.getRoot(), Library.LIBRARY_WRITERS, writer));
		domain.getCommandStack().execute(AddCommand.create(domain, document.getRoot(), Library.LIBRARY_BOOKS, book));
		domain.getCommandStack().execute(SetCommand.create(domain, book, Library.BOOK.getEStructuralFeature("author"), writer));
		return book;
	}

	private Table openTable(EObject book) {
		LibraryNavigator navigator = (LibraryNavigator) page.findView(LibraryNavigator.ID);
		page.activate(navigator);
		navigator.showTab(navigator.getTabs().get(1));
		navigator.getViewer().setSelection(new StructuredSelection(book), true);
		navigator.getOpenInTableAction().run();
		return ((ModelTableEditor) page.getActiveEditor()).getTable().getViewer().getTable();
	}

	@Test
	void namedColorsCanBeReadInEveryTheme() throws Exception {
		Table table = openTable(addBook());
		Tree tree = ((LibraryNavigator) page.findView(LibraryNavigator.ID)).getViewer().getTree();
		for (String theme : List.of(LIGHT, DARK)) {
			show(theme);
			assertEquals(theme.equals(DARK), luminance(tree.getBackground()) < 0.2, theme);
			for (Control on : List.of(tree, table)) {
				for (String name : List.of(ModelColors.QUALIFIER, ModelColors.COUNTER, ModelColors.DECORATIONS)) {
					assertReadable(name, on);
				}
				assertTrue(contrast(ModelColors.get(ModelColors.QUALIFIER), on.getBackground())
						<= contrast(on.getForeground(), on.getBackground()), "matters less than the text beside it");
			}
			Dialog dialog = new Dialog(page.getWorkbenchWindow().getShell()) {
			};
			dialog.setBlockOnOpen(false);
			dialog.open();
			settle();
			assertReadable(ModelColors.ERROR, dialog.getShell());
			dialog.close();
		}
	}

	@Test
	void labelsFollowTheThemeAtOnce() throws Exception {
		Table table = openTable(addBook());
		settle();
		Color light = qualifier(table);
		assertEquals(ModelColors.get(ModelColors.QUALIFIER), light);
		show(DARK);
		assertNotEquals(light, qualifier(table));
		assertEquals(ModelColors.get(ModelColors.QUALIFIER), qualifier(table));
	}

	/** The color of "by Frank Herbert". */
	private static Color qualifier(Table table) {
		assertEquals("Dune by Frank Herbert", table.getItem(0).getText(0));
		StyleRange[] ranges = (StyleRange[]) table.getItem(0).getData("org.eclipse.jfacestyled_label_key_0");
		return ranges[ranges.length - 1].foreground;
	}
}

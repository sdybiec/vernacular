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
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

import org.eclipse.core.runtime.Platform;
import org.eclipse.e4.ui.css.swt.theme.IThemeEngine;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.edit.command.AddCommand;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.draw2d.IFigure;
import org.eclipse.gef.EditDomain;
import org.eclipse.gef.GraphicalEditPart;
import org.eclipse.gef.palette.PaletteContainer;
import org.eclipse.gef.palette.ToolEntry;
import org.eclipse.jface.dialogs.Dialog;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.swt.custom.StyleRange;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.RGB;
import org.eclipse.swt.layout.FillLayout;
import org.eclipse.swt.widgets.Combo;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.Tree;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.PlatformUI;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;

import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.app.ui.ModelTableEditor;
import com.humanfactor.emf.vernacular.app.ui.PreferencePages;
import com.humanfactor.emf.vernacular.app.ui.ThemeChoice;
import com.humanfactor.emf.vernacular.diagram.ui.DiagramEditor;
import com.humanfactor.emf.vernacular.diagram.ui.DiagramPane;
import com.humanfactor.emf.vernacular.diagram.ui.DiagramPositions;
import com.humanfactor.emf.vernacular.diagram.ui.NodeFigure;
import com.humanfactor.emf.vernacular.edit.diagram.DiagramDefinition;
import com.humanfactor.emf.vernacular.edit.diagram.Diagrams;
import com.humanfactor.emf.vernacular.edit.diagram.Style;
import com.humanfactor.emf.vernacular.edit.ui.ModelColors;
import com.humanfactor.emf.vernacular.examples.library.Library;
import com.humanfactor.emf.vernacular.examples.library.LibraryNavigator;
import com.humanfactor.emf.vernacular.ui.testing.NamedControls;

/** Librarian in Eclipse's light and dark themes: everything a view colors itself can be read in both. */
@ExtendWith(NamedControls.class)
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
		// On a busy machine the time can be up before what is waiting to run, such as a refresh, has.
		boolean ran = true;
		while (ran || System.currentTimeMillis() < end) {
			ran = display.readAndDispatch();
			if (!ran) {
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

	/** The tests are started with the theme; users get it from the product. */
	@Test
	void theProductStartsWithTheThemes() {
		org.eclipse.core.runtime.IExtension product = Platform.getExtensionRegistry()
				.getExtension("org.eclipse.core.runtime.products", "com.humanfactor.emf.vernacular.examples.library.product");
		String theme = Arrays.stream(product.getConfigurationElements()[0].getChildren("property"))
				.filter(property -> "cssTheme".equals(property.getAttribute("name")))
				.map(property -> property.getAttribute("value")).findFirst().orElse(null);
		assertEquals(LIGHT, theme);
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

	/** The rest of what a book without an author adds to {@link #addBook()}. */
	private EObject addAnonymousBook() {
		EditingDomain domain = document.getEditingDomain();
		EObject book = EcoreUtil.create(Library.BOOK);
		book.eSet(Library.BOOK.getEStructuralFeature("title"), "Beowulf");
		domain.getCommandStack().execute(AddCommand.create(domain, document.getRoot(), Library.LIBRARY_BOOKS, book));
		return book;
	}

	private static RGB rgb(String hex) {
		int value = Integer.parseInt(hex.substring(1), 16);
		return new RGB(value >> 16, value >> 8 & 255, value & 255);
	}

	private static Color canvas(DiagramPane pane) {
		return ((GraphicalEditPart) pane.getViewer().getContents()).getFigure().getBackgroundColor();
	}

	/** The colors of a node: what fills it, and its name's and outline's. */
	private static List<RGB> colors(DiagramPane pane, EObject object) {
		NodeFigure figure = pane.getFigure(object);
		assertEquals(figure.getForegroundColor(), figure.getLabel().getForegroundColor());
		return List.of(figure.getBackgroundColor().getRGB(), figure.getForegroundColor().getRGB());
	}

	private static IFigure palette(DiagramPane pane) {
		return ((GraphicalEditPart) pane.getPaletteViewer().getContents()).getFigure();
	}

	private static ToolEntry tool(DiagramPane pane, String label) {
		return pane.getPalette().getChildren().stream().filter(PaletteContainer.class::isInstance)
				.flatMap(drawer -> ((PaletteContainer) drawer).getChildren().stream()).filter(ToolEntry.class::isInstance)
				.map(ToolEntry.class::cast).filter(tool -> label.equals(tool.getLabel())).findFirst().orElseThrow();
	}

	private DiagramDefinition diagram() {
		return Diagrams.fromAnnotations().getDiagrams(Library.LIBRARY).get(0);
	}

	@Test
	void aDiagramHasTheThemesColors() throws Exception {
		EObject dune = addBook();
		EObject beowulf = addAnonymousBook();
		EObject writer = (EObject) dune.eGet(Library.BOOK.getEStructuralFeature("author"));
		DiagramPane pane = DiagramEditor.open(page, document, document.getRoot(), diagram()).getPane();
		settle();
		RGB white = new RGB(255, 255, 255);
		assertEquals(white, canvas(pane).getRGB());
		assertEquals(rgb("#e6eefc"), colors(pane, writer).get(0));
		assertEquals(List.of(rgb("#fff6d8"), rgb("#b42318")), colors(pane, beowulf));

		ToolEntry writers = tool(pane, "Writer");
		pane.getPaletteViewer().setActiveTool(writers);
		assertTrue(luminance(palette(pane).getBackgroundColor()) > 0.5, "a light palette");
		show(DARK);
		assertTrue(luminance(palette(pane).getBackgroundColor()) < 0.1, "a dark palette");
		assertTrue(contrast(palette(pane).getForegroundColor(), palette(pane).getBackgroundColor()) >= READABLE);
		assertSame(writers, pane.getPaletteViewer().getActiveTool(), "the tool in use");
		assertEquals(ModelColors.get(ModelColors.DIAGRAM_BACKGROUND), canvas(pane));
		assertTrue(luminance(canvas(pane)) < 0.05, "a dark canvas");
		assertEquals(rgb("#1f3354"), colors(pane, writer).get(0));
		assertEquals(List.of(rgb("#453a12"), rgb("#ff9d94")), colors(pane, beowulf));
		for (EObject each : List.of(dune, beowulf, writer)) {
			NodeFigure figure = pane.getFigure(each);
			assertTrue(contrast(figure.getForegroundColor(), figure.getBackgroundColor()) >= READABLE, each.toString());
		}

		show(LIGHT);
		assertEquals(white, canvas(pane).getRGB());
		assertEquals(rgb("#e6eefc"), colors(pane, writer).get(0));
	}

	@Test
	void aDiagramWithAColorForLightThemesOnlyStaysLight() throws Exception {
		EObject dune = addBook();
		DiagramDefinition light = DiagramDefinition.on(Library.LIBRARY, "Light").node("writers")
				.node("books", node -> node.style(Style.of().background("#fff6d8"))).build();
		Shell shell = new Shell(page.getWorkbenchWindow().getShell());
		shell.setLayout(new FillLayout());
		DiagramPane pane = new DiagramPane(shell, new EditDomain(), document.getEditingDomain(),
				document.getEditingDomain().getAdapterFactory(), document.getRoot(), light, DiagramPositions.unsaved());
		shell.setSize(700, 400);
		shell.open();
		show(DARK);
		assertEquals(new RGB(255, 255, 255), canvas(pane).getRGB());
		EObject writer = (EObject) dune.eGet(Library.BOOK.getEStructuralFeature("author"));
		assertEquals(List.of(new RGB(255, 255, 255), new RGB(64, 64, 64)), colors(pane, writer));
		assertEquals(List.of(rgb("#fff6d8"), new RGB(64, 64, 64)), colors(pane, dune));
		shell.dispose();
	}

	@Test
	void theDiagramsColorsCanBeReadOnItsCanvasInEveryTheme() throws Exception {
		for (String theme : List.of(LIGHT, DARK)) {
			show(theme);
			assertTrue(contrast(ModelColors.get(ModelColors.DIAGRAM_TEXT), ModelColors.get(ModelColors.DIAGRAM_NODE)) >= READABLE);
			// WCAG 2 asks 3:1 of what isn't text.
			assertTrue(contrast(ModelColors.get(ModelColors.DIAGRAM_LINE), ModelColors.get(ModelColors.DIAGRAM_BACKGROUND)) >= 3);
		}
	}

	@Test
	void preferencesOfferTheThemes() throws Exception {
		assertTrue(ThemeChoice.isOffered());
		PreferencePages.Page preferences = new PreferencePages.Page("Librarian", null);
		Shell shell = new Shell(page.getWorkbenchWindow().getShell());
		try {
			preferences.createControl(shell);
			Combo combo = combo(shell);
			assertEquals(List.of("System", "Light", "Dark"), List.of(combo.getItems()));
			assertEquals("System", combo.getText());
			combo.select(2);
			assertEquals(LIGHT, themes.getActiveTheme().getId(), "not before OK");
			preferences.performOk();
			settle();
			assertEquals(DARK, themes.getActiveTheme().getId());
			assertEquals(ThemeChoice.DARK, ThemeChoice.get());
			themes.setTheme(LIGHT, false);
			themes.restore(LIGHT);
			assertEquals(DARK, themes.getActiveTheme().getId(), "what Eclipse shows at the next start");
			combo.select(0);
			preferences.performOk();
			settle();
			assertEquals(ThemeChoice.SYSTEM, ThemeChoice.get());
			assertEquals(Display.isSystemDarkTheme() ? DARK : LIGHT, themes.getActiveTheme().getId());
		} finally {
			ThemeChoice.SYSTEM.choose();
			shell.dispose();
		}
	}

	private static Combo combo(Composite parent) {
		for (Control child : parent.getChildren()) {
			if (child instanceof Combo combo) {
				return combo;
			}
			if (child instanceof Composite composite && combo(composite) != null) {
				return combo(composite);
			}
		}
		return null;
	}
}

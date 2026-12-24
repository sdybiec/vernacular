/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.eclipse.emf.common.command.BasicCommandStack;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.edit.command.AddCommand;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.edit.provider.ComposedAdapterFactory;
import org.eclipse.emf.edit.provider.ITreeItemContentProvider;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.eclipse.emf.edit.provider.resource.ResourceItemProviderAdapterFactory;
import org.eclipse.emf.edit.ui.provider.AdapterFactoryContentProvider;
import org.eclipse.emf.edit.ui.provider.AdapterFactoryLabelProvider;
import org.eclipse.jface.action.Action;
import org.eclipse.jface.action.ActionContributionItem;
import org.eclipse.jface.action.IAction;
import org.eclipse.jface.action.IContributionItem;
import org.eclipse.jface.action.MenuManager;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.swt.graphics.ImageData;
import org.eclipse.swt.graphics.RGB;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import com.humanfactor.emf.vernacular.edit.DisplayNames;
import com.humanfactor.emf.vernacular.edit.FeatureGroup;
import com.humanfactor.emf.vernacular.edit.Interaction;
import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.edit.PresentationAdapterFactory;
import com.humanfactor.emf.vernacular.edit.VernacularEditingDomain;
import com.humanfactor.emf.vernacular.edit.action.ObjectAction;
import com.humanfactor.emf.vernacular.edit.delete.DeletionRules;
import com.humanfactor.emf.vernacular.edit.init.Initialization;
import com.humanfactor.emf.vernacular.validation.tests.LibraryModel;

class EditorContextMenuTest {

	private final LibraryModel m = LibraryModel.INSTANCE;
	private ComposedAdapterFactory itemProviders;
	private PresentationAdapterFactory factory;
	private VernacularEditingDomain domain;
	private EditorContextMenu menu;
	private Shell shell;
	private EObject library;
	private EObject herbert;
	private EObject dune;
	private FeatureGroup books;

	@BeforeEach
	void setUp() {
		itemProviders = new ComposedAdapterFactory(List.of(new ResourceItemProviderAdapterFactory(),
				new ReflectiveItemProviderAdapterFactory()));
		factory = new PresentationAdapterFactory(itemProviders,
				Presentation.empty().label(m.writer, "{name}").label(m.book, "{title}"));
		domain = new VernacularEditingDomain(factory, new BasicCommandStack(), DeletionRules.clearAll());
		Resource resource = domain.getResourceSet().createResource(URI.createURI("memory:/city.xmi"));
		library = m.newLibrary("City");
		herbert = m.newWriter("Frank Herbert");
		dune = m.newBook("Dune");
		m.writers(library).add(herbert);
		m.books(library).add(dune);
		resource.getContents().add(library);
		ITreeItemContentProvider tree = (ITreeItemContentProvider) factory.adapt(library,
				ITreeItemContentProvider.class);
		books = (FeatureGroup) List.copyOf(tree.getChildren(library)).get(1);
		menu = new EditorContextMenu(domain, Initialization.empty());
		shell = new Shell(Display.getCurrent());
	}

	@AfterEach
	void tearDown() {
		menu.dispose();
		shell.dispose();
		factory.dispose();
		itemProviders.dispose();
	}

	@Test
	void groupsHaveTheirOwnIcon() {
		assertTrue(books.getImage(books).toString().endsWith("group.png"), "the usual one");
		factory.getPresentation().groupImage(m.libraryBooks, "books.svg");
		assertEquals("books.svg", books.getImage(books));
	}

	@Test
	void actionsShowTheirIconAndTheOneMadeForDisabled(@TempDir Path folder) throws IOException {
		svg(folder.resolve("lose.svg"), "#ff0000");
		svg(folder.resolve("lose-disabled.svg"), "#0000ff");
		svg(folder.resolve("plain.svg"), "#ff0000");
		RGB red = new RGB(255, 0, 0), blue = new RGB(0, 0, 255);
		ObjectAction lose = ObjectAction.on(m.book, "lose", "Lose").command((d, book) -> null)
				.withImage(URI.createFileURI(folder.resolve("lose.svg").toString()));
		assertEquals(red, color(new ObjectActionItem(lose.enabledWhen(chosen -> null), List.of(dune), domain)));
		ObjectAction disabled = lose.enabledWhen(chosen -> "It is lost.");
		assertEquals(blue, color(new ObjectActionItem(disabled, List.of(dune), domain)));
		assertEquals(red, color(new ObjectActionItem(
				disabled.withImage(URI.createFileURI(folder.resolve("plain.svg").toString())), List.of(dune), domain)),
				"without one, the platform grays the icon");
		assertNull(new ObjectActionItem(disabled.withImage(null), List.of(dune), domain).getImageDescriptor());
	}

	private static void svg(Path file, String color) throws IOException {
		Files.writeString(file, "<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"16\" height=\"16\">"
				+ "<rect width=\"16\" height=\"16\" fill=\"" + color + "\"/></svg>");
	}

	private static RGB color(ObjectActionItem item) {
		ImageData image = item.getImageDescriptor().getImageData(100);
		return image.palette.getRGB(image.getPixel(8, 8));
	}

	private MenuManager open(Object... selection) {
		menu.setSelection(new StructuredSelection(selection));
		MenuManager manager = new MenuManager();
		menu.menuAboutToShow(manager);
		return manager;
	}

	/** The menu's entries as text; submenus as "Text >". */
	private static List<String> entries(MenuManager manager) {
		List<String> entries = new ArrayList<>();
		for (IContributionItem item : manager.getItems()) {
			if (item instanceof MenuManager submenu) {
				entries.add(submenu.getMenuText() + " >");
			} else if (item instanceof ActionContributionItem action) {
				entries.add(action.getAction().getText());
			} else if (item.isSeparator() || item.isGroupMarker()) {
				entries.add("--" + item.getId());
			}
		}
		return entries;
	}

	private static List<IAction> submenu(MenuManager manager, String text) {
		for (IContributionItem item : manager.getItems()) {
			if (item instanceof MenuManager submenu && submenu.getMenuText().equals(text)) {
				List<IAction> actions = new ArrayList<>();
				for (IContributionItem child : submenu.getItems()) {
					actions.add(((ActionContributionItem) child).getAction());
				}
				return actions;
			}
		}
		return List.of();
	}

	private static IAction action(MenuManager manager, String text) {
		for (IContributionItem item : manager.getItems()) {
			if (item instanceof ActionContributionItem action && text.equals(action.getAction().getText())) {
				return action.getAction();
			}
		}
		return null;
	}

	@Test
	void newChildOnAGroupCreatesItsObjects() {
		MenuManager manager = open(books);
		List<IAction> children = submenu(manager, "&New Child");
		assertEquals(2, children.size(), "Book and Novel");
		IAction newBook = children.stream().filter(a -> a.getText().contains("Book")).findFirst().orElseThrow();
		assertInstanceOf(InitializingCreateChildAction.class, newBook);
		assertNotNull(newBook.getImageDescriptor());
		newBook.run();
		assertEquals(2, m.books(library).size());
		assertTrue(menu.getUndoAction().isEnabled(), "the creation can be undone");
	}

	@Test
	void anObjectOffersWhatItsGroupsDo() {
		List<IAction> children = submenu(open(library), "&New Child");
		assertEquals(3, children.size(), "Writer, Book and Novel");
		children.stream().filter(a -> a.getText().contains("Novel")).findFirst().orElseThrow().run();
		assertEquals(2, m.books(library).size());
	}

	@Test
	void aGroupHasNoSiblings() {
		MenuManager manager = open(books);
		assertTrue(submenu(manager, "N&ew Sibling").isEmpty());
		assertEquals(2, submenu(manager, "&New Child").size());
	}

	@Test
	void aClassInTwoGroupsIsNamedWithTheGroup() {
		EPackage ePackage = EcoreFactory.eINSTANCE.createEPackage();
		ePackage.setName("catalog");
		ePackage.setNsURI("http://www.humanfactor.com/vernacular/tests/menu");
		EClass catalog = EcoreFactory.eINSTANCE.createEClass(), entry = EcoreFactory.eINSTANCE.createEClass();
		catalog.setName("Catalog");
		entry.setName("Entry");
		ePackage.getEClassifiers().addAll(List.of(catalog, entry));
		for (String name : List.of("current", "retired")) {
			EReference reference = EcoreFactory.eINSTANCE.createEReference();
			reference.setName(name);
			reference.setEType(entry);
			reference.setContainment(true);
			reference.setUpperBound(-1);
			catalog.getEStructuralFeatures().add(reference);
		}
		factory.getPresentation().group((EReference) catalog.getEStructuralFeature("current"), "On the Shelves");
		EObject object = EcoreUtil.create(catalog);
		library.eResource().getContents().add(object);
		assertEquals(List.of("Entry (On the Shelves)", "Entry (Retired)"),
				submenu(open(object), "&New Child").stream().map(IAction::getText).toList());
		factory.getPresentation().group((EReference) catalog.getEStructuralFeature("current"), "Shelves ({current#})");
		assertEquals(List.of("Entry (Current)", "Entry (Retired)"),
				submenu(open(object), "&New Child").stream().map(IAction::getText).toList(), "a template is no name");
	}

	@Test
	void newChildEntriesUseDisplayNames() {
		try {
			DisplayNames.setName(m.novel, "Story");
			List<String> texts = submenu(open(books), "&New Child").stream().map(IAction::getText).toList();
			assertTrue(texts.contains("Story"), texts.toString());
			assertTrue(texts.stream().anyMatch(t -> t.contains("Book")), texts.toString());
		} finally {
			DisplayNames.setName(m.novel, null);
		}
	}

	@Test
	void newSiblingAddsNextToTheSelectedObject() {
		MenuManager manager = open(dune);
		assertTrue(submenu(manager, "&New Child").isEmpty(), "a book has no children");
		List<IAction> siblings = submenu(manager, "N&ew Sibling");
		assertEquals(2, siblings.size());
		assertInstanceOf(InitializingCreateSiblingAction.class, siblings.get(0));
		siblings.get(0).run();
		assertEquals(2, m.books(library).size());
		domain.getCommandStack().undo();
		assertEquals(List.of(dune), m.books(library));
	}

	@Test
	void menuLayout() {
		Action checkOut = new Action("Check Out") {
		};
		menu.contribute(m.book, (selection, d) -> List.of(checkOut));
		assertEquals(List.of("--new", "N&ew Sibling >", "--undo", menu.getUndoAction().getText(),
				menu.getRedoAction().getText(), "--clipboard", "Cu&t", "&Copy", "&Paste", "--delete", "&Delete",
				"--additions", "Check Out"), entries(open(dune)));
	}

	@Test
	void contributionsApplyWhenEverySelectedObjectIsAnInstance() {
		Action checkOut = new Action("Check Out") {
		};
		List<List<EObject>> asked = new ArrayList<>();
		menu.contribute(m.book, (selection, d) -> {
			asked.add(selection);
			return List.of(checkOut);
		});
		EObject emma = m.newNovel("Emma");
		m.books(library).add(emma);
		assertNotNull(action(open(dune), "Check Out"));
		assertNotNull(action(open(dune, emma), "Check Out"), "a novel is a book");
		assertEquals(List.of(dune, emma), asked.get(1));
		assertEquals(null, action(open(dune, herbert), "Check Out"));
		assertEquals(null, action(open(books), "Check Out"), "a group node is not a book");
		assertTrue(submenu(open(dune, emma), "&New Child").isEmpty(), "no New Child for several objects");
	}

	@Test
	void objectActionsAreOfferedRunAndExplainWhyTheyAreDisabled() {
		menu.setInteraction(Interaction.empty()
				.action(ObjectAction.on(m.book, "check-out", "Check Out")
						.enabledWhen(objects -> objects.stream().allMatch(b -> (Integer) b.eGet(m.bookPages) > 0) ? null
								: "Count the pages first")
						.command((d, book) -> SetCommand.create(d, book, m.bookIsbn, "out")))
				.action(ObjectAction.on(m.book, "weigh", "Weigh")
						.command((d, book) -> SetCommand.create(d, book, m.bookPages, 7))
						.placed(EditorContextMenu.GROUP_NEW, "Circulation", 0))
				.action(ObjectAction.on(m.writer, "honor", "Honor").command((d, w) -> null)));
		MenuManager manager = open(dune);
		List<String> entries = entries(manager);
		assertTrue(entries.indexOf("Circulation >") < entries.indexOf("--undo"), entries.toString());
		assertEquals("Check Out", entries.get(entries.size() - 1), entries.toString());
		assertFalse(entries.contains("Honor"), "only actions that apply to books");

		IAction checkOut = action(manager, "Check Out");
		assertFalse(checkOut.isEnabled());
		assertEquals("Count the pages first", checkOut.getToolTipText());
		submenu(manager, "Circulation").get(0).run();
		assertEquals(7, dune.eGet(m.bookPages));
		checkOut = action(open(dune), "Check Out");
		assertTrue(checkOut.isEnabled());
		checkOut.run();
		assertEquals("out", dune.eGet(m.bookIsbn));
		assertEquals("Check Out", domain.getCommandStack().getUndoCommand().getLabel());
		domain.getCommandStack().undo();
		assertEquals(null, dune.eGet(m.bookIsbn));
		assertEquals(null, action(open(dune, herbert), "Check Out"), "a writer is no book");
	}

	@Test
	void contributionsCanChooseTheirGroup() {
		menu.contribute(m.writer, new MenuContribution() {
			@Override
			public List<?> getItems(List<EObject> selection, org.eclipse.emf.edit.domain.EditingDomain d) {
				return List.of(new Action("Show Books") {
				});
			}

			@Override
			public String getGroup() {
				return EditorContextMenu.GROUP_NEW;
			}
		});
		List<String> entries = entries(open(herbert));
		assertTrue(entries.indexOf("Show Books") < entries.indexOf("--undo"), entries.toString());
	}

	@Test
	void navigatorsCanFilterChildrenAndHideSiblings() {
		menu.setChildFilter(descriptor -> ((EObject) descriptor.getValue()).eClass() == m.book)
				.setSiblingsShown(false);
		MenuManager manager = open(books);
		assertEquals(1, submenu(manager, "&New Child").size());
		assertTrue(submenu(open(dune), "N&ew Sibling").isEmpty());
	}

	@Test
	void editActionsFollowTheSelectionAndTheCommandStack() {
		menu.setSelection(new StructuredSelection(dune));
		assertTrue(menu.getDeleteAction().isEnabled());
		assertTrue(menu.getCopyAction().isEnabled());
		assertFalse(menu.getUndoAction().isEnabled());
		menu.getCopyAction().run();
		menu.setSelection(new StructuredSelection(books));
		assertTrue(menu.getPasteAction().isEnabled(), "paste the copied book into the group");
		menu.getPasteAction().run();
		assertEquals(2, m.books(library).size());
		assertTrue(menu.getUndoAction().isEnabled());
	}

	@Test
	void selectsWhatNewChildNewSiblingAndAnActionMade() {
		TreeViewer viewer = new TreeViewer(shell);
		viewer.setContentProvider(new AdapterFactoryContentProvider(factory));
		viewer.setLabelProvider(new AdapterFactoryLabelProvider(factory));
		viewer.setInput(domain.getResourceSet());
		MenuManager manager = menu.hook(viewer);
		viewer.setSelection(new StructuredSelection(library), true);
		viewer.expandAll();

		viewer.setSelection(new StructuredSelection(dune), true);
		menu.menuAboutToShow(manager);
		submenu(manager, "N&ew Sibling").get(0).run();
		assertSelected(viewer, m.books(library).get(1));

		manager.removeAll();
		viewer.setSelection(new StructuredSelection(books), true);
		menu.menuAboutToShow(manager);
		submenu(manager, "&New Child").get(0).run();
		assertSelected(viewer, m.books(library).get(2));

		ObjectAction addEmma = ObjectAction.on(m.book, "emma", "Add Emma")
				.command((d, book) -> AddCommand.create(d, library, null, m.newNovel("Emma")));
		for (boolean selects : new boolean[] { false, true }) {
			menu.setInteraction(Interaction.empty().action(selects ? addEmma.selectingAffected() : addEmma));
			viewer.setSelection(new StructuredSelection(dune), true);
			manager.removeAll();
			menu.menuAboutToShow(manager);
			action(manager, "Add Emma").run();
			assertSelected(viewer, selects ? m.books(library).get(4) : dune);
		}
	}

	private static void assertSelected(TreeViewer viewer, Object expected) {
		while (viewer.getControl().getDisplay().readAndDispatch()) {
			// Selecting waits for the viewer to show the new object.
		}
		assertEquals(List.of(expected), viewer.getStructuredSelection().toList());
	}

	@Test
	void hookGivesAViewerTheMenu() {
		TreeViewer viewer = new TreeViewer(shell);
		viewer.setContentProvider(new AdapterFactoryContentProvider(factory));
		viewer.setLabelProvider(new AdapterFactoryLabelProvider(factory));
		viewer.setInput(domain.getResourceSet());
		MenuManager manager = menu.hook(viewer);
		assertNotNull(viewer.getControl().getMenu());
		assertTrue(manager.getRemoveAllWhenShown());
		viewer.setSelection(new StructuredSelection(library), true);
		assertTrue(menu.getDeleteAction().isEnabled());
		viewer.getControl().dispose();
		domain.getCommandStack().execute(org.eclipse.emf.edit.command.SetCommand.create(domain, dune,
				m.bookTitle, "Dune Messiah")); // no listener left to fail
	}
}

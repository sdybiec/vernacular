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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

import org.eclipse.emf.edit.provider.StyledString;
import org.eclipse.emf.common.command.BasicCommandStack;
import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.ecore.EAnnotation;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EModelElement;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.edit.command.AddCommand;
import org.eclipse.emf.edit.command.CommandParameter;
import org.eclipse.emf.edit.command.CreateChildCommand;
import org.eclipse.emf.edit.command.DragAndDropFeedback;
import org.eclipse.emf.edit.command.DragAndDropCommand;
import org.eclipse.emf.edit.command.MoveCommand;
import org.eclipse.emf.edit.command.RemoveCommand;
import org.eclipse.emf.edit.domain.AdapterFactoryEditingDomain;
import org.eclipse.emf.edit.provider.IEditingDomainItemProvider;
import org.eclipse.emf.edit.provider.IItemLabelProvider;
import org.eclipse.emf.edit.provider.ITreeItemContentProvider;
import org.eclipse.emf.edit.provider.IViewerNotification;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import com.humanfactor.emf.vernacular.edit.decorate.Decoration;
import com.humanfactor.emf.vernacular.edit.decorate.DecoratedImage;
import com.humanfactor.emf.vernacular.edit.decorate.Corner;
import com.humanfactor.emf.vernacular.edit.FeatureGroup;
import com.humanfactor.emf.vernacular.edit.PartitionClassifier;
import com.humanfactor.emf.vernacular.edit.Partition;
import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.edit.Presentation.Classified;
import com.humanfactor.emf.vernacular.edit.Presentation.FixedSize;
import com.humanfactor.emf.vernacular.edit.Presentation.Grouping;
import com.humanfactor.emf.vernacular.edit.Presentation.Partitioning;
import com.humanfactor.emf.vernacular.edit.PresentationAdapterFactory;
import com.humanfactor.emf.vernacular.edit.tree.TreeFilter;
import com.humanfactor.emf.vernacular.validation.tests.LibraryModel;

class PresentationGroupsTest {

	private final LibraryModel m = LibraryModel.INSTANCE;
	private ReflectiveItemProviderAdapterFactory itemProviders;
	private PresentationAdapterFactory factory;
	private AdapterFactoryEditingDomain domain;
	private EObject library;

	@BeforeEach
	void setUp() {
		itemProviders = new ReflectiveItemProviderAdapterFactory();
		library = m.newLibrary("City");
	}

	private Presentation use(Presentation presentation) {
		factory = new PresentationAdapterFactory(itemProviders, presentation);
		domain = new AdapterFactoryEditingDomain(factory, new BasicCommandStack());
		return presentation;
	}

	private Presentation libraries() {
		return use(Presentation.empty().label(m.book, "{title}").label(m.writer, "{name}"));
	}

	@AfterEach
	void tearDown() {
		if (factory != null) {
			factory.dispose();
		}
		itemProviders.dispose();
	}

	private ITreeItemContentProvider tree(Object object) {
		if (object instanceof ITreeItemContentProvider provider) {
			return provider;
		}
		return (ITreeItemContentProvider) factory.adapt(object, ITreeItemContentProvider.class);
	}

	private List<Object> children(Object object) {
		return new ArrayList<>(tree(object).getChildren(object));
	}

	private Object parent(Object object) {
		return tree(object).getParent(object);
	}

	private String text(Object object) {
		IItemLabelProvider labels = object instanceof IItemLabelProvider provider ? provider
				: (IItemLabelProvider) factory.adapt(object, IItemLabelProvider.class);
		return labels.getText(object);
	}

	private List<String> texts(Collection<?> objects) {
		return objects.stream().map(this::text).toList();
	}

	private List<EObject> addBooks(EObject owner, String... titles) {
		List<EObject> books = new ArrayList<>();
		for (String title : titles) {
			EObject book = m.newBook(title);
			m.books(owner).add(book);
			books.add(book);
		}
		return books;
	}

	private FeatureGroup group(EObject owner, int index) {
		return assertInstanceOf(FeatureGroup.class, children(owner).get(index));
	}

	// --- grouping

	@Test
	void groupsByDefaultWhenAClassHasSeveralContainmentsAndOneIsMany() {
		libraries();
		assertTrue(factory.getPresentation().isGroupingReferences(m.library));
		assertFalse(factory.getPresentation().isGroupingReferences(m.book), "no containments");
		addBooks(library, "Dune");
		m.writers(library).add(m.newWriter("Frank Herbert"));

		List<Object> children = children(library);
		assertEquals(List.of("Writers", "Books"), texts(children));
		FeatureGroup books = group(library, 1);
		assertSame(library, books.getOwner());
		assertSame(m.libraryBooks, books.getReference());
		assertEquals(List.of("Dune"), texts(children(books)));
		assertSame(books, children(library).get(1), "one group per owner and reference");
	}

	@Test
	void showsEmptyGroupsSoTheyCanTakeNewChildren() {
		libraries();
		assertTrue(tree(library).hasChildren(library));
		assertEquals(List.of("Writers", "Books"), texts(children(library)));
		assertFalse(tree(group(library, 1)).hasChildren(group(library, 1)));
	}

	@Test
	void emptyGroupsCanBeLeftOutUntilTheyShowSomething() {
		TreeFilter longBooks = TreeFilter.when("Hide Long Books", m.book,
				book -> (Integer) book.eGet(m.bookPages) > 500, false, "pages");
		libraries().hideEmptyGroups(m.library, true).filter(longBooks);
		assertFalse(tree(library).hasChildren(library));
		assertEquals(List.of(), children(library));
		EObject dune = addBooks(library, "Dune").get(0);
		assertEquals(List.of("Books"), texts(children(library)));
		assertSame(children(library).get(0), parent(dune));

		List<Object> refreshed = new ArrayList<>();
		factory.addListener(n -> {
			if (n instanceof IViewerNotification viewer && viewer.isContentRefresh()) {
				refreshed.add(viewer.getElement());
			}
		});
		factory.setFilterOn(longBooks.name(), true);
		assertEquals(List.of("Books"), texts(children(library)));
		dune.eSet(m.bookPages, 612);
		assertTrue(refreshed.contains(library), "the owner's children, since the group goes");
		assertEquals(List.of(), children(library), "a group whose objects are all filtered out shows nothing either");
		assertFalse(tree(library).hasChildren(library));
		refreshed.clear();
		dune.eSet(m.bookPages, 412);
		assertTrue(refreshed.contains(library), "and when it comes back");
		assertEquals(List.of("Books"), texts(children(library)));
		refreshed.clear();
		m.books(library).clear();
		assertTrue(refreshed.contains(library));
		assertEquals(List.of(), children(library));
	}

	@Test
	void whatALeftOutGroupTakesIsDroppedAndCreatedOnTheOwner() {
		libraries().hideEmptyGroups(m.library, true);
		assertEquals(List.of(), children(library));
		List<EObject> books = addBooks(m.newLibrary("Other"), "Dune");
		execute(DragAndDropCommand.create(domain, library, 0.5f,
				DragAndDropFeedback.DROP_MOVE | DragAndDropFeedback.DROP_COPY, DragAndDropFeedback.DROP_MOVE, books));
		assertEquals(books, m.books(library));
		assertEquals(List.of("Books"), texts(children(library)));
	}

	@Test
	void leavingOutEmptyGroupsIsInheritedAndReadFromAnnotations() {
		Dynamic d = new Dynamic();
		annotate(d.catalog, Presentation.HIDE_EMPTY_GROUPS, "true");
		EClass special = EcoreFactory.eINSTANCE.createEClass();
		special.setName("Special");
		special.getESuperTypes().add(d.catalog);
		d.ePackage.getEClassifiers().add(special);
		assertTrue(Presentation.fromAnnotations().isHidingEmptyGroups(special));
		assertFalse(Presentation.empty().isHidingEmptyGroups(special), "not unless something says so");
		assertFalse(Presentation.fromAnnotations().hideEmptyGroups(special, false).isHidingEmptyGroups(special));
	}

	@Test
	void classAndReferenceSettingsOverrideTheDefault() {
		Presentation presentation = libraries().groupReferences(m.library, false);
		List<EObject> books = addBooks(library, "Dune");
		assertEquals(books, children(library), "not grouped: values as usual");
		assertNull(presentation.getGrouping(m.library, m.libraryBooks));
		presentation.group(m.libraryBooks, "Holdings");
		assertEquals(List.of("Holdings"), texts(children(library)));

		presentation.groupReferences(m.library, true).ungroup(m.libraryBooks);
		List<Object> children = children(library);
		assertEquals(List.of("Writers", "Dune"), texts(children));
	}

	@Test
	void onlyManyValuedContainmentsCanBeGrouped() {
		Presentation presentation = libraries();
		assertThrows(IllegalArgumentException.class, () -> presentation.group(m.bookAuthor, null));
		assertThrows(IllegalArgumentException.class, () -> presentation.partition(m.bookAuthor, 10));
		assertNull(presentation.getGrouping(m.book, m.bookAuthor));
	}

	// --- partitioning

	@Test
	void fixedSizePartitionsOnlyWhenThereAreMoreValuesThanTheSize() {
		libraries().partition(m.libraryBooks, 3);
		addBooks(library, "A", "B", "C");
		FeatureGroup books = group(library, 1);
		assertEquals(List.of("A", "B", "C"), texts(children(books)));

		addBooks(library, "D", "E", "F", "G");
		List<Object> partitions = children(books);
		assertEquals(List.of("1–3", "4–6", "7–7"), texts(partitions));
		assertEquals(List.of("D", "E", "F"), texts(children(partitions.get(1))));

		addBooks(library, "H");
		List<Object> again = children(books);
		assertSame(partitions.get(0), again.get(0), "partitions are kept while their key stays");
		assertEquals(List.of("G", "H"), texts(children(again.get(2))));
		assertEquals("7–8", text(again.get(2)));
	}

	@Test
	void classifierDecidesThePartitionsAndTheirValues() {
		PartitionClassifier bySize = new PartitionClassifier() {
			@Override
			public List<?> getPartitions(Context context, List<? extends EObject> values) {
				assertSame(library, context.owner());
				assertSame(m.libraryBooks, context.reference());
				return List.of("short", "long", "epic");
			}

			@Override
			public Object classify(Context context, EObject value) {
				int pages = (Integer) value.eGet(m.bookPages);
				return pages == 0 ? null : pages < 300 ? "short" : "long";
			}

			@Override
			public String getText(Object partition) {
				return "Books: " + partition;
			}
		};
		libraries().partition(m.libraryBooks, bySize);
		List<EObject> books = addBooks(library, "Dune", "Siddhartha", "Untitled");
		books.get(0).eSet(m.bookPages, 412);
		books.get(1).eSet(m.bookPages, 152);

		List<Object> nodes = children(group(library, 1));
		assertEquals(List.of("Books: short", "Books: long", "Books: epic", "Untitled"), texts(nodes),
				"partitions in the classifier's order, empty ones too, then values outside them");
		Partition shortBooks = assertInstanceOf(Partition.class, nodes.get(0));
		assertEquals("short", shortBooks.getKey());
		assertEquals(List.of(books.get(1)), children(shortBooks));
		assertFalse(tree(nodes.get(2)).hasChildren(nodes.get(2)));
		assertSame(books.get(2), nodes.get(3));
	}

	@Test
	void firstLetterClassifierUsesTheTreeLabels() {
		libraries().partition(m.libraryBooks, PartitionClassifier.byFirstLetter(2));
		addBooks(library, "dune", "Emma");
		assertEquals(List.of("dune", "Emma"), texts(children(group(library, 1))), "at most 2: no partitions");
		addBooks(library, "1984", "Dracula");
		List<Object> nodes = children(group(library, 1));
		assertEquals(List.of("D", "E", "#"), texts(nodes));
		assertEquals(List.of("dune", "Dracula"), texts(children(nodes.get(0))));
	}

	@Test
	void theUsersLanguageSaysWhetherAnAccentMakesAnotherLetter() {
		java.util.Locale before = java.util.Locale.getDefault();
		try {
			java.util.Locale.setDefault(java.util.Locale.ENGLISH);
			libraries().partition(m.libraryBooks, PartitionClassifier.byFirstLetter(0));
			addBooks(library, "Émile", "Emma", "Zadig", "Ångström", "Йога", "Идиот");
			assertEquals(List.of("A", "E", "Z", "И", "Й"), texts(children(group(library, 1))));
			assertEquals(List.of("Émile", "Emma"), texts(children(children(group(library, 1)).get(1))));

			java.util.Locale.setDefault(java.util.Locale.forLanguageTag("sv"));
			libraries().partition(m.libraryBooks, PartitionClassifier.byFirstLetter(0));
			assertEquals(List.of("E", "Z", "Å", "И", "Й"), texts(children(group(library, 1))), "after Z in Swedish");
		} finally {
			java.util.Locale.setDefault(before);
		}
	}

	@Test
	void partitionsWithoutAGroupNodeSitUnderTheOwner() {
		libraries().ungroup(m.libraryBooks).partition(m.libraryBooks, 2);
		List<EObject> books = addBooks(library, "A", "B", "C");
		List<Object> children = children(library);
		assertEquals(List.of("Writers", "1–2", "3–3"), texts(children));
		assertSame(library, parent(children.get(1)));
		assertSame(children.get(2), parent(books.get(2)));
	}

	@Test
	void parentsLeadBackThroughPartitionAndGroup() {
		libraries().partition(m.libraryBooks, 2);
		List<EObject> books = addBooks(library, "A", "B", "C");
		FeatureGroup group = group(library, 1);
		Object partition = children(group).get(1);
		assertSame(partition, parent(books.get(2)));
		assertSame(group, parent(partition));
		assertSame(library, parent(group));
		assertSame(group, domain.getParent(children(group).get(0)));
		EObject writer = m.newWriter("Anon");
		m.writers(library).add(writer);
		assertSame(group(library, 0), parent(writer));
	}

	// --- annotations

	@Test
	void readsAnnotations() {
		Dynamic d = new Dynamic();
		annotate(d.entries, Presentation.GROUP, "Catalog entries");
		annotate(d.entries, Presentation.PARTITION, "size:10");
		annotate(d.notes, Presentation.PARTITION, "classifier:firstLetter");
		Presentation presentation = Presentation.fromAnnotations();
		assertEquals(new Grouping("Catalog entries", new FixedSize(10)),
				presentation.getGrouping(d.catalog, d.entries));
		Grouping notes = presentation.getGrouping(d.catalog, d.notes);
		assertEquals("Notes", notes.groupLabel(), "grouped by default");
		assertInstanceOf(Classified.class, notes.partitioning());

		annotate(d.catalog, Presentation.GROUP_REFERENCES, "false");
		annotate(d.notes, Presentation.PARTITION, "none");
		presentation = Presentation.fromAnnotations();
		assertNull(presentation.getGrouping(d.catalog, d.notes));
		assertEquals(List.of(d.entries), presentation.getGroupedReferences(d.catalog),
				"the reference's own group setting wins over the class's");
		assertEquals(new Grouping("Entries", Partitioning.NONE),
				Presentation.empty().getGrouping(d.catalog, d.entries), "an empty presentation reads no annotations");
		assertEquals(new Grouping(null, Partitioning.NONE), new Grouping(null, null));
	}

	@Test
	void classAnnotationsAreInherited() {
		Dynamic d = new Dynamic();
		annotate(d.catalog, Presentation.GROUP_REFERENCES, "false");
		EClass special = EcoreFactory.eINSTANCE.createEClass();
		special.setName("Special");
		special.getESuperTypes().add(d.catalog);
		d.ePackage.getEClassifiers().add(special);
		assertFalse(Presentation.fromAnnotations().isGroupingReferences(special));
		assertTrue(Presentation.empty().isGroupingReferences(special));
	}

	@Test
	void rejectsBadPartitionAnnotations() {
		Dynamic d = new Dynamic();
		Presentation presentation = Presentation.fromAnnotations();
		for (String bad : List.of("size:0", "size:x", "-3", "alphabetic", "classifier:nope")) {
			annotate(d.entries, Presentation.PARTITION, bad);
			presentation.classifier("other", PartitionClassifier.byFirstLetter(0)); // resets the cache
			IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
					() -> presentation.getGrouping(d.catalog, d.entries), bad);
			assertTrue(e.getMessage().toLowerCase().contains("partition"), e.getMessage());
		}
		annotate(d.entries, Presentation.PARTITION, "classifier:other");
		presentation.classifier("other", PartitionClassifier.byFirstLetter(5));
		assertInstanceOf(Classified.class, presentation.getGrouping(d.catalog, d.entries).partitioning());
	}

	// --- editing through the nodes

	@Test
	void newChildrenAreOfferedOnTheGroupAndItsOwner() {
		libraries();
		FeatureGroup books = group(library, 1);
		Collection<?> onGroup = books.getNewChildDescriptors(books, domain, null);
		assertFalse(onGroup.isEmpty());
		for (Object descriptor : onGroup) {
			assertSame(m.libraryBooks, ((CommandParameter) descriptor).getEStructuralFeature());
		}
		IEditingDomainItemProvider provider = (IEditingDomainItemProvider) factory.adapt(library,
				IEditingDomainItemProvider.class);
		assertEquals(Set.of(m.libraryBooks, m.libraryWriters), provider.getNewChildDescriptors(library, domain, null).stream()
				.map(each -> ((CommandParameter) each).getEStructuralFeature()).collect(Collectors.toSet()));

		CommandParameter novel = onGroup.stream().map(CommandParameter.class::cast)
				.filter(p -> ((EObject) p.getValue()).eClass() == m.novel).findFirst().orElseThrow();
		Command create = CreateChildCommand.create(domain, books, novel, List.of(books));
		execute(create);
		assertEquals(1, m.books(library).size());
		assertSame(m.novel, m.books(library).get(0).eClass());
		domain.getCommandStack().undo();
		assertTrue(m.books(library).isEmpty());
	}

	@Test
	void addMoveAndRemoveThroughTheNodes() {
		libraries().partition(m.libraryBooks, 2);
		List<EObject> books = addBooks(library, "A", "B", "C");
		FeatureGroup group = group(library, 1);
		Object secondPartition = children(group).get(1);

		EObject added = m.newBook("D");
		Command add = AddCommand.create(domain, secondPartition, null, List.of(added));
		execute(add);
		assertEquals(4, m.books(library).size());
		assertSame(added, m.books(library).get(3), "added at the end, not at an index in the partition");
		assertTrue(add.getAffectedObjects().contains(secondPartition) || add.getAffectedObjects().contains(added));

		Command move = MoveCommand.create(domain, group, null, books.get(2), 0);
		execute(move);
		assertEquals(List.of("C", "A", "B", "D"), texts(m.books(library)));

		Command remove = RemoveCommand.create(domain, List.of(books.get(0), added));
		execute(remove);
		assertEquals(List.of("C", "B"), texts(m.books(library)));
		domain.getCommandStack().undo();
		assertEquals(List.of("C", "A", "B", "D"), texts(m.books(library)));

		assertFalse(AddCommand.create(domain, group, m.libraryWriters, List.of(m.newWriter("X"))).canExecute(),
				"a group only takes its own reference");
	}

	@Test
	void dropsOntoAGroupMoveValuesIntoItsReference() {
		libraries();
		EObject other = m.newLibrary("Other");
		List<EObject> books = addBooks(other, "Dune");
		FeatureGroup target = group(library, 1);
		Command drop = DragAndDropCommand.create(domain, target, 0.5f,
				DragAndDropFeedback.DROP_MOVE | DragAndDropFeedback.DROP_COPY, DragAndDropFeedback.DROP_MOVE,
				List.of(books.get(0)));
		execute(drop);
		assertEquals(books, m.books(library));
		assertTrue(m.books(other).isEmpty());
		domain.getCommandStack().undo();
		assertEquals(books, m.books(other));
	}

	private void execute(Command command) {
		assertTrue(command.canExecute(), String.valueOf(command));
		domain.getCommandStack().execute(command);
	}

	// --- notifications and disposal

	@Test
	void refreshesGroupsAndPartitionsWhenValuesChange() {
		libraries().partition(m.libraryBooks, 2);
		addBooks(library, "A", "B", "C");
		FeatureGroup group = group(library, 1);
		children(group);
		List<Object> refreshed = new ArrayList<>();
		factory.addListener(n -> {
			if (n instanceof IViewerNotification viewer && viewer.isContentRefresh()) {
				refreshed.add(viewer.getElement());
			}
		});
		addBooks(library, "D");
		assertTrue(refreshed.contains(library), "the second partition is another, from 3 to 4: " + refreshed);
		assertEquals(group.getPartitions(), children(group));
		assertEquals(List.of("1\u20132", "3\u20134"), group.getPartitions().stream().map(each -> each.getText(each)).toList());
	}

	@Test
	void disposeRemovesGroupsFromTheirOwners() {
		libraries();
		children(library);
		assertTrue(library.eAdapters().stream().anyMatch(FeatureGroup.class::isInstance));
		factory.dispose();
		assertFalse(library.eAdapters().stream().anyMatch(FeatureGroup.class::isInstance));
		factory = null;
	}

	// --- a dynamic model for annotations

	/** Collects the elements whose labels are refreshed. */
	private List<Object> labelUpdates() {
		List<Object> updated = new ArrayList<>();
		factory.addListener(n -> {
			if (n instanceof IViewerNotification viewer && viewer.isLabelUpdate()) {
				updated.add(viewer.getElement());
			}
		});
		return updated;
	}

	@Test
	void aGroupsLabelCanSayWhatItsOwnerHolds() {
		libraries().group(m.libraryBooks, "Books[ <counter>({books#})</counter>][ in {name}]");
		FeatureGroup books = group(library, 1);
		assertEquals("Books (0) in City", text(books), "none is a number to show too");
		List<Object> updated = labelUpdates();
		addBooks(library, "Dune", "Emma");
		assertTrue(updated.contains(books), "its values changed");
		assertEquals("Books (2) in City", text(books));
		StyledString styled = (StyledString) books.getStyledText(books);
		assertEquals(StyledString.Style.COUNTER_STYLER, StreamSupport.stream(styled.spliterator(), false)
				.filter(each -> each.getString().equals("2")).findFirst().orElseThrow().getStyle());

		updated.clear();
		library.eSet(m.libraryName, "Town");
		assertEquals(1, updated.stream().filter(each -> each == books).count(), "the owner changed: one refresh");
		assertEquals("Books (2) in Town", text(books));
		assertEquals("Writers", text(group(library, 0)), "others keep their names");

		factory.dispose();
		updated.clear();
		library.eSet(m.libraryName, "Village");
		assertEquals(List.of(), updated, "nothing is watched any more");
	}

	@Test
	void aGroupsLabelFollowsTheObjectsItNames() {
		libraries().group(m.libraryBooks, "Books: {books}");
		EObject dune = addBooks(library, "Dune").get(0);
		FeatureGroup books = group(library, 1);
		assertEquals("Books: Dune", text(books));
		List<Object> updated = labelUpdates();
		dune.eSet(m.bookTitle, "Dune Messiah");
		assertTrue(updated.contains(books), "it shows the book's own label");
		assertEquals("Books: Dune Messiah", text(books));
	}

	@Test
	void aGroupsLabelWithoutBracesIsItsNameAndABadTemplateIsRefused() {
		Presentation presentation = libraries().group(m.libraryBooks, "Books [all] <old>");
		assertEquals("Books [all] <old>", text(group(library, 1)));
		assertNull(presentation.getGroupTemplate(m.library, m.libraryBooks));
		assertEquals("Books [all] <old>", presentation.getGroupName(m.library, m.libraryBooks));
		IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
				() -> presentation.group(m.libraryBooks, "Books ({boks#})"));
		assertTrue(e.getMessage().contains("boks"), e.getMessage());
		assertEquals("Books", presentation.group(m.libraryBooks, "{books#} books").getGroupName(m.library, m.libraryBooks),
				"where there is no object to ask");
	}

	@Test
	void groupsAreDecoratedWhileAConditionOnTheirOwnerHolds() {
		libraries().decorateGroup(m.libraryBooks, "any books: no author", "alert", Corner.BOTTOM_RIGHT, 0);
		FeatureGroup books = group(library, 1);
		Object plain = books.getImage(books);
		assertFalse(plain instanceof DecoratedImage);
		List<Object> updated = labelUpdates();
		EObject dune = addBooks(library, "Dune").get(0);
		assertTrue(updated.contains(books));
		assertEquals(Map.of(Corner.BOTTOM_RIGHT, new Decoration("alert", Corner.BOTTOM_RIGHT, 0)),
				assertInstanceOf(DecoratedImage.class, books.getImage(books)).getDecorations());
		FeatureGroup writers = group(library, 0);
		assertFalse(writers.getImage(writers) instanceof DecoratedImage, "only the books' group");

		updated.clear();
		EObject herbert = m.newWriter("Frank Herbert");
		dune.eSet(m.bookAuthor, herbert);
		assertTrue(updated.contains(books), "a book's author is on the condition's path");
		assertEquals(plain, books.getImage(books));
	}

	@Test
	void groupLabelsAndDecoratorsAreReadFromAnnotations() {
		Dynamic d = new Dynamic();
		annotate(d.entries, Presentation.GROUP, "Entries ({entries#})");
		annotate(d.entries, Presentation.DECORATORS, "http://example.org/none.png when no entries at topLeft");
		use(Presentation.fromAnnotations());
		EObject catalog = EcoreUtil.create(d.catalog);
		FeatureGroup entries = group(catalog, 0);
		assertEquals("Entries (0)", text(entries));
		assertEquals(Set.of(Corner.TOP_LEFT),
				assertInstanceOf(DecoratedImage.class, entries.getImage(entries)).getDecorations().keySet());
	}

	private static final class Dynamic {
		final EPackage ePackage = EcoreFactory.eINSTANCE.createEPackage();
		final EClass catalog = EcoreFactory.eINSTANCE.createEClass();
		final EClass entry = EcoreFactory.eINSTANCE.createEClass();
		final EReference entries = containment("entries");
		final EReference notes = containment("notes");

		Dynamic() {
			ePackage.setName("catalog");
			ePackage.setNsURI("http://www.humanfactor.com/vernacular/tests/catalog/" + EcoreUtil.generateUUID());
			ePackage.setNsPrefix("catalog");
			catalog.setName("Catalog");
			entry.setName("Entry");
			EAttribute name = EcoreFactory.eINSTANCE.createEAttribute();
			name.setName("name");
			name.setEType(EcorePackage.Literals.ESTRING);
			entry.getEStructuralFeatures().add(name);
			catalog.getEStructuralFeatures().add(entries);
			catalog.getEStructuralFeatures().add(notes);
			ePackage.getEClassifiers().add(catalog);
			ePackage.getEClassifiers().add(entry);
		}

		private EReference containment(String name) {
			EReference reference = EcoreFactory.eINSTANCE.createEReference();
			reference.setName(name);
			reference.setEType(entry);
			reference.setContainment(true);
			reference.setUpperBound(-1);
			return reference;
		}
	}

	private static void annotate(EModelElement element, String key, String value) {
		EAnnotation annotation = element.getEAnnotation(Presentation.SOURCE);
		if (annotation == null) {
			annotation = EcoreFactory.eINSTANCE.createEAnnotation();
			annotation.setSource(Presentation.SOURCE);
			element.getEAnnotations().add(annotation);
		}
		annotation.getDetails().put(key, value);
	}
}

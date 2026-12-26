/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.workbench.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.stream.Collectors;

import org.eclipse.emf.common.command.BasicCommandStack;
import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.impl.ResourceImpl;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.edit.domain.AdapterFactoryEditingDomain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.model.ClassTables;
import com.humanfactor.emf.vernacular.model.Column;
import com.humanfactor.emf.vernacular.model.FeatureColumn;
import com.humanfactor.emf.vernacular.model.VernacularFactory;
import com.humanfactor.emf.vernacular.model.VernacularModel;
import com.humanfactor.emf.vernacular.model.provider.VernacularItemProviderAdapterFactory;
import com.humanfactor.emf.vernacular.workbench.ApplicationDesign;
import com.humanfactor.emf.vernacular.workbench.TableDesign;
import com.humanfactor.emf.vernacular.workbench.TableDesign.Kind;
import com.humanfactor.emf.vernacular.workbench.design.Application;

/** Arranging the columns of a shop's Books, which are Articles, in its model file. */
class TableDesignTest {

	private final EPackage shop = EcoreFactory.eINSTANCE.createEPackage();
	private final EClass article = eClass("Article", "title", "price");
	private final EClass book = eClass("Book", "isbn", "pages");
	private final EClass store = eClass("Store", "name");
	private final VernacularModel file = VernacularFactory.eINSTANCE.createVernacularModel();
	private final BasicCommandStack stack = new BasicCommandStack();
	private AdapterFactoryEditingDomain domain;
	private Application application;

	private EClass eClass(String name, String... attributes) {
		EClass eClass = EcoreFactory.eINSTANCE.createEClass();
		eClass.setName(name);
		for (String attribute : attributes) {
			var feature = EcoreFactory.eINSTANCE.createEAttribute();
			feature.setName(attribute);
			feature.setEType(EcorePackage.Literals.ESTRING);
			eClass.getEStructuralFeatures().add(feature);
		}
		shop.getEClassifiers().add(eClass);
		return eClass;
	}

	private void reference(EClass from, String name, EClass to, boolean containment) {
		EReference reference = EcoreFactory.eINSTANCE.createEReference();
		reference.setName(name);
		reference.setEType(to);
		reference.setContainment(containment);
		reference.setUpperBound(-1);
		from.getEStructuralFeatures().add(reference);
	}

	@BeforeEach
	void open() {
		shop.setName("shop");
		shop.setNsPrefix("shop");
		shop.setNsURI("http://example.org/shop");
		book.getESuperTypes().add(article);
		reference(book, "extras", article, true);
		reference(book, "related", article, false);
		reference(store, "articles", article, true);
		file.setPackageURI("http://example.org/shop");
		domain = new AdapterFactoryEditingDomain(new VernacularItemProviderAdapterFactory(), stack);
		Resource resource = new ResourceImpl(URI.createURI("shop.vernacular"));
		domain.getResourceSet().getResources().add(resource);
		resource.getContents().add(file);
		application = ApplicationDesign.open(file, shop);
	}

	@AfterEach
	void close() {
		ApplicationDesign.close(file);
	}

	private TableDesign table() {
		return new TableDesign(application, book, Kind.TABLE);
	}

	/** The columns' features, each with its width if it has one. */
	private static String text(TableDesign design) {
		return design.getColumns().stream()
				.map(each -> (each instanceof FeatureColumn feature ? feature.getFeature() : "label")
						+ (each.getWidth() == 0 ? "" : ":" + each.getWidth()))
				.collect(Collectors.joining(" "));
	}

	private static List<String> unplaced(TableDesign design) {
		return design.getUnplaced().stream().map(EStructuralFeature::getName).toList();
	}

	private static Column column(TableDesign design, String feature) {
		return design.getColumns().stream().filter(each -> each instanceof FeatureColumn it && feature.equals(it.getFeature()))
				.findFirst().orElseThrow();
	}

	private Column execute(Command command) {
		assertTrue(command.canExecute());
		stack.execute(command);
		return command.getResult().isEmpty() ? null : (Column) command.getResult().iterator().next();
	}

	/** Undoes the last command, does it again, and checks that each time the file is as it was. */
	private void undoes(String before) {
		String after = text(table());
		EObject changed = EcoreUtil.copy(file);
		stack.undo();
		assertEquals(before, text(table()));
		stack.redo();
		assertEquals(after, text(table()));
		assertTrue(EcoreUtil.equals(changed, file));
	}

	private void write(EClass eClass, String... features) {
		ClassTables entry = VernacularFactory.eINSTANCE.createClassTables();
		entry.setName(eClass.getName());
		for (String feature : features) {
			FeatureColumn column = VernacularFactory.eINSTANCE.createFeatureColumn();
			column.setFeature(feature);
			entry.getColumns().add(column);
		}
		file.getTables().add(entry);
	}

	@Test
	void aClassWithoutColumnsShowsThoseMadeFromTheModel() {
		TableDesign design = table();
		assertEquals("label title price isbn pages", text(design));
		assertEquals(List.of("related"), unplaced(design), "what is contained has tables of its own");
		assertFalse(design.isWritten());
		assertFalse(design.isShared());
		assertFalse(design.canReset());
		assertTrue(design.hasLabel());
	}

	@Test
	void theFirstChangeWritesTheColumns() {
		TableDesign design = table();
		Column moved = execute(design.shift(column(design, "isbn"), true, false));
		assertEquals("isbn", ((FeatureColumn) moved).getFeature());
		assertEquals("label title isbn price pages", text(table()));
		assertTrue(table().isWritten());
		undoes("label title price isbn pages");
		stack.undo();
		assertEquals(0, file.getTables().size());
		assertFalse(stack.canUndo(), "one command");
	}

	@Test
	void columnsAreAddedMovedAndRemoved() {
		write(book, "isbn", "pages", "title");
		assertEquals(List.of("price", "related"), unplaced(table()));
		execute(table().place(article.getEStructuralFeature("price"), column(table(), "pages"), true, false));
		assertEquals("isbn price pages title", text(table()));
		undoes("isbn pages title");
		execute(table().newLabel(null, false));
		assertEquals("isbn price pages title label", text(table()));
		assertFalse(table().newLabel(null, false).canExecute(), "one is enough");
		execute(table().move(column(table(), "isbn"), column(table(), "title"), false, false));
		assertEquals("price pages title isbn label", text(table()));
		undoes("isbn price pages title label");
		Column next = execute(table().delete(column(table(), "pages"), false));
		assertEquals("title", ((FeatureColumn) next).getFeature(), "the one that takes its place is next");
		assertEquals("price title isbn label", text(table()));
		execute(table().newColumn(column(table(), "price"), false));
		assertEquals("price null title isbn label", text(table()), "its feature is still to be given");
	}

	@Test
	void whatChangesNothingCannotBeDone() {
		write(book, "isbn", "pages");
		TableDesign design = table();
		Column isbn = column(design, "isbn");
		Column pages = column(design, "pages");
		assertFalse(design.shift(isbn, true, false).canExecute());
		assertFalse(design.shift(pages, false, false).canExecute());
		assertFalse(design.canMove(isbn, pages, true), "it is there");
		assertFalse(design.canMove(isbn, isbn, true));
		assertTrue(design.canMove(isbn, pages, false));
		assertFalse(design.place(book.getEStructuralFeature("isbn"), null, false, false).canExecute(), "it has a column");
		assertFalse(design.place(book.getEStructuralFeature("extras"), null, false, false).canExecute());
		assertFalse(design.setWidth(isbn, 0, false).canExecute());
		assertFalse(design.setWidth(isbn, -1, false).canExecute());
		execute(design.delete(isbn, false));
		assertFalse(table().delete(column(table(), "pages"), false).canExecute(), "a table has a column");
	}

	@Test
	void aWidthIsSetAndCleared() {
		TableDesign design = table();
		execute(design.setWidth(column(design, "title"), 250, false));
		assertEquals("label title:250 price isbn pages", text(table()));
		undoes("label title price isbn pages");
		execute(table().setWidth(column(table(), "title"), 0, false));
		assertEquals("label title price isbn pages", text(table()));
	}

	@Test
	void aSuperclasssColumnsAreChangedThereOrCopied() {
		write(article, "title", "price");
		assertEquals("title price", text(table()));
		assertTrue(table().isShared());
		assertTrue(table().canChangeShared());
		assertEquals(article, table().getOwner());
		assertFalse(table().canReset());
		execute(table().shift(column(table(), "price"), true, true));
		assertEquals("price title", text(table()));
		assertEquals("price title", text(new TableDesign(application, article, Kind.TABLE)));
		execute(table().delete(column(table(), "price"), false));
		assertEquals("title", text(table()));
		assertFalse(table().isShared());
		assertEquals("price title", text(new TableDesign(application, article, Kind.TABLE)), "its own is as it was");
		execute(table().reset());
		assertEquals("price title", text(table()));
		assertTrue(table().isShared());
		assertEquals(1, file.getTables().size());
	}

	@Test
	void annotatedColumnsAreWrittenByTheFirstChange() {
		EcoreUtil.setAnnotation(article, Presentation.SOURCE, "columns", "label, price, related.title");
		TableDesign design = table();
		assertEquals("label price related.title", text(design));
		assertFalse(design.isWritten());
		execute(design.customize(design.getColumns().get(0), true));
		assertEquals("Article", file.getTables().get(0).getName());
		assertTrue(table().isWritten());
		assertFalse(table().customize(table().getColumns().get(0), true).canExecute(), "it is");
		write(book, "isbn");
		assertEquals("isbn", text(table()));
	}

	@Test
	void aTreeTableHasTheFeaturesOfWhatIsBelow() {
		TableDesign design = new TableDesign(application, store, Kind.TREE);
		assertEquals("label title price isbn pages", text(design), "the root isn't a row");
		assertEquals(List.of("related"), unplaced(design));
		execute(design.place(book.getEStructuralFeature("related"), design.getColumns().get(0), false, false));
		ClassTables entry = file.getTables().get(0);
		assertEquals(6, entry.getTreeColumns().size());
		assertEquals(0, entry.getColumns().size());
		assertEquals("label name", text(new TableDesign(application, store, Kind.TABLE)));
		execute(new TableDesign(application, store, Kind.TREE).reset());
		assertEquals(0, file.getTables().size());
	}

	@Test
	void theLastEntryWithColumnsIsTheOneChanged() {
		write(book, "isbn");
		write(book, "pages", "title");
		write(book);
		assertEquals("pages title", text(table()), "as the application reads them");
		execute(table().shift(column(table(), "title"), true, false));
		assertEquals("title pages", text(table()));
		execute(table().reset());
		assertEquals("label title price isbn pages", text(table()));
	}

	@Test
	void aReadOnlyFileIsNotChanged() {
		domain.setResourceToReadOnlyMap(new java.util.HashMap<>(java.util.Map.of(file.eResource(), true)));
		TableDesign design = table();
		assertFalse(design.shift(column(design, "isbn"), true, false).canExecute());
		assertFalse(design.setWidth(column(design, "isbn"), 50, false).canExecute());
	}
}

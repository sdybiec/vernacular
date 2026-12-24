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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.emf.common.command.BasicCommandStack;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EDataType;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.InternalEObject;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.ResourceSet;
import org.eclipse.emf.ecore.resource.impl.ResourceImpl;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.edit.command.AddCommand;
import org.eclipse.emf.edit.command.DeleteCommand;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.edit.domain.AdapterFactoryEditingDomain;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.humanfactor.emf.vernacular.edit.assist.ExpressionAssist;
import com.humanfactor.emf.vernacular.edit.assist.TextAssist.Proposal;
import com.humanfactor.emf.vernacular.edit.label.LabelTemplate;
import com.humanfactor.emf.vernacular.expression.Condition;
import com.humanfactor.emf.vernacular.expression.dependency.ChangeBatches;
import com.humanfactor.emf.vernacular.expression.dependency.Dependencies;
import com.humanfactor.emf.vernacular.expression.path.ModelPath;

/**
 * Paths back along references, {@code ~item}, on a library whose loans know
 * their book, though the book doesn't know its loans:
 *
 * <pre>
 * Library: books : Book[*], loans : Loan[*], holds : Hold[*] (containment), best -> Book
 * Book (title): sequelTo -> Book; notes : Note[*] (containment); shelf -> Shelf, opposite of books
 * Loan (due, overdue): item -> Book
 * Hold: book -> Book, wanted -> Book
 * Note: wanted -> Book
 * Shelf: books -> Book[*]
 * </pre>
 */
class IncomingReferencesTest {

	private final EPackage ePackage = EcoreFactory.eINSTANCE.createEPackage();
	private final EClass library = eClass("Library");
	private final EClass book = eClass("Book");
	private final EClass loan = eClass("Loan");
	private final EClass hold = eClass("Hold");
	private final EClass note = eClass("Note");
	private final EClass shelf = eClass("Shelf");
	private final EReference books = reference(library, "books", book, true, true);
	private final EReference loans = reference(library, "loans", loan, true, true);
	private final EReference holds = reference(library, "holds", hold, true, true);
	private final EReference best = reference(library, "best", book, false, false);
	private final EAttribute title = attribute(book, "title", EcorePackage.Literals.ESTRING);
	private final EReference sequelTo = reference(book, "sequelTo", book, false, false);
	private final EReference notes = reference(book, "notes", note, true, true);
	private final EReference shelfOf = reference(book, "shelf", shelf, false, false);
	private final EAttribute due = attribute(loan, "due", EcorePackage.Literals.ESTRING);
	private final EAttribute overdue = attribute(loan, "overdue", EcorePackage.Literals.EBOOLEAN);
	private final EReference item = reference(loan, "item", book, false, false);
	private final EReference holdBook = reference(hold, "book", book, false, false);
	private final EReference holdWanted = reference(hold, "wanted", book, false, false);
	private final EReference noteWanted = reference(note, "wanted", book, false, false);
	private final EReference shelved = reference(shelf, "books", book, false, true);

	private final ReflectiveItemProviderAdapterFactory itemProviders = new ReflectiveItemProviderAdapterFactory();
	private final AdapterFactoryEditingDomain domain = new AdapterFactoryEditingDomain(itemProviders, new BasicCommandStack());
	private final ResourceSet resourceSet = domain.getResourceSet();
	private final Dependencies dependencies = new Dependencies();
	private Resource resource;
	private EObject city;
	private EObject emma;
	private EObject persuasion;

	IncomingReferencesTest() {
		ePackage.setName("lending");
		ePackage.setNsURI("test:lending");
		shelfOf.setEOpposite(shelved);
		shelved.setEOpposite(shelfOf);
	}

	@BeforeEach
	void setUp() {
		resource = resource("test:city");
		city = EcoreUtil.create(library);
		resource.getContents().add(city);
		emma = book("Emma");
		persuasion = book("Persuasion");
	}

	@AfterEach
	void tearDown() {
		dependencies.dispose();
		assertFalse(dependencies.isWatching());
		itemProviders.dispose();
	}

	@Test
	void readsIncomingSteps() {
		assertEquals("~item.due", ModelPath.parse(book, " ~ item . due ").toString());
		assertEquals("~wanted(Hold)", ModelPath.parse(book, "~wanted(Hold)").toString());
		assertEquals("~sequelTo*.title", ModelPath.parse(book, "~sequelTo*.title").toString());
		assertEquals("~item.^.best", ModelPath.parse(book, "~item.^.best").toString());
		assertEquals(loan, ModelPath.parse(book, "~item").last().reached());
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', value = { //
			"~|'~' needs the name of a reference, as in '~item'", //
			"~itm|no reference 'itm' can refer to Book; what can is best, sequelTo, item, book, wanted", //
			"~wanted|more than one class refers to Book with 'wanted' (Hold, Note); name the one you mean, as in ~wanted(Hold)", //
			"~wanted(Loan)|no Loan has a reference 'wanted' to Book; what has is Hold, Note", //
			"~wanted(Hold|'~wanted(Hold' should be '~reference' or '~reference(Class)'", //
			"~books(Library)|Library.books contains the object, so use '^'", //
			"~books(Shelf)|Shelf.books has an opposite, so use 'shelf'", //
			"~item*|repeats a step, but nothing refers to a Loan with 'item'", //
			"~item.title|Loan has no feature 'title'" })
	void rejectsMistakesWithAClearMessage(String path, String problem) {
		IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> ModelPath.parse(book, path));
		assertTrue(e.getMessage().contains(problem), e.getMessage());
	}

	@Test
	void reachesWhatRefersToAnObject() {
		EObject first = loan(emma, "May");
		EObject second = loan(emma, "June");
		loan(persuasion, "July");
		assertEquals(List.of(first, second), ModelPath.parse(book, "~item").reach(emma));
		assertEquals(List.of("May", "June"), ModelPath.parse(book, "~item.due").reach(emma));
		persuasion.eSet(sequelTo, emma);
		EObject third = book("Sanditon");
		third.eSet(sequelTo, persuasion);
		assertEquals(List.of("Emma", "Persuasion", "Sanditon"), ModelPath.parse(book, "~sequelTo*.title").reach(emma));
	}

	@Test
	void anObjectInNoResourceSetIsFoundInItsTree() {
		EObject one = loan(emma, "May");
		resource.getContents().clear();
		assertEquals(List.of(one), ModelPath.parse(book, "~item").reach(emma));
	}

	@Test
	void labelsAndConditionsUseThem() {
		LabelTemplate label = LabelTemplate.compile("{title}[ ({~item#} loans)]", book);
		assertEquals("Emma (0 loans)", label.render(emma, String::valueOf));
		Condition late = Condition.parse(book, "any ~item: overdue");
		EObject one = loan(emma, "May");
		assertEquals("Emma (1 loans)", label.render(emma, String::valueOf));
		assertFalse(late.test(emma));
		one.eSet(overdue, true);
		assertTrue(late.test(emma));
		assertTrue(Condition.parse(book, "~item").test(emma));
		assertTrue(Condition.parse(book, "no ~item").test(persuasion));
	}

	@Test
	void onlyWhatIsReferredToIsUpdated() {
		ChangeBatches.install(resourceSet);
		int[] ofEmma = watch(emma, "~item.due");
		int[] ofPersuasion = watch(persuasion, "~item.due");
		EObject one = loan(emma, "May");
		assertEquals(1, ofEmma[0], "a loan of it");
		one.eSet(due, "June");
		assertEquals(2, ofEmma[0]);
		assertEquals(0, ofPersuasion[0], "none of its business");
		one.eSet(item, persuasion);
		assertEquals(3, ofEmma[0], "no longer");
		assertEquals(1, ofPersuasion[0]);
		one.eSet(due, "July");
		assertEquals(3, ofEmma[0]);
		assertEquals(2, ofPersuasion[0]);
	}

	@Test
	void undoAndDeletingWhatRefersToItUpdateIt() {
		ChangeBatches.install(resourceSet);
		int[] fired = watch(emma, "~item.due");
		EObject one = EcoreUtil.create(loan);
		one.eSet(item, emma);
		domain.getCommandStack().execute(AddCommand.create(domain, city, loans, one));
		assertEquals(List.of(one), ModelPath.parse(book, "~item").reach(emma));
		domain.getCommandStack().undo();
		assertEquals(List.of(), ModelPath.parse(book, "~item").reach(emma));
		domain.getCommandStack().redo();
		domain.getCommandStack().execute(SetCommand.create(domain, one, item, persuasion));
		assertEquals(List.of(), ModelPath.parse(book, "~item").reach(emma));
		domain.getCommandStack().undo();
		int before = fired[0];
		domain.getCommandStack().execute(DeleteCommand.create(domain, one));
		assertEquals(before + 1, fired[0]);
		assertEquals(List.of(), ModelPath.parse(book, "~item").reach(emma));
		domain.getCommandStack().undo();
		assertEquals(List.of(one), ModelPath.parse(book, "~item").reach(emma));
		one.eSet(due, "June");
		assertEquals(before + 3, fired[0], "it is followed again");
	}

	@Test
	void anObjectPutInAModelFindsWhatRefersToIt() {
		ChangeBatches batches = ChangeBatches.install(resourceSet);
		int[] fired = watch(emma, "~item.due");
		loan(emma, "May");
		batches.run(() -> list(city, books).remove(emma));
		batches.run(() -> list(city, books).add(emma));
		fired[0] = 0;
		loan(emma, "June");
		assertEquals(1, fired[0]);
	}

	@Test
	void anObjectAtTheTopOfAResourceDoesToo() {
		ChangeBatches batches = ChangeBatches.install(resourceSet);
		EObject alone = EcoreUtil.create(book);
		resource.getContents().add(alone);
		int[] fired = watch(alone, "~item.due");
		batches.run(() -> resource.getContents().remove(alone));
		batches.run(() -> resource.getContents().add(alone));
		fired[0] = 0;
		loan(alone, "June");
		assertEquals(1, fired[0]);
	}

	@Test
	void anotherResourceCountsOnceItIsLoaded() {
		int[] fired = watch(emma, "~item");
		EObject elsewhere = EcoreUtil.create(library);
		EObject one = EcoreUtil.create(loan);
		one.eSet(item, emma);
		list(elsewhere, loans).add(one);
		Resource branch = resource("test:branch");
		branch.getContents().add(elsewhere);
		assertEquals(List.of(one), ModelPath.parse(book, "~item").reach(emma));
		assertTrue(fired[0] > 0);
		branch.getContents().clear();
		assertEquals(List.of(), ModelPath.parse(book, "~item").reach(emma));
	}

	@Test
	void aReferenceToAnObjectThatIsNotLoadedIsFoundOnceItIs() {
		Resource later = new ResourceImpl(URI.createURI("test:later")) {
			@Override
			protected void doLoad(java.io.InputStream in, java.util.Map<?, ?> options) {
				EObject there = EcoreUtil.create(book);
				there.eSet(title, "Later");
				getContents().add(there);
			}
		};
		resourceSet.getResources().add(later);
		EObject proxy = EcoreUtil.create(book);
		((InternalEObject) proxy).eSetProxyURI(URI.createURI("test:later#/"));
		EObject one = loan(proxy, "May");
		assertEquals(List.of(), ModelPath.parse(book, "~item").reach(emma));
		assertFalse(later.isLoaded(), "looking loads nothing");
		try {
			later.load(new java.io.ByteArrayInputStream(new byte[0]), null);
		} catch (java.io.IOException e) {
			throw new AssertionError(e);
		}
		assertEquals(List.of(one), ModelPath.parse(book, "~item").reach(later.getContents().get(0)));
	}

	@Test
	void manyBooksAndLoansCostNoMoreThanTheirNumber() {
		ChangeBatches.install(resourceSet);
		int count = 5000;
		int[] fired = new int[1];
		List<EObject> all = new ArrayList<>();
		for (int i = 0; i < count; i++) {
			EObject each = book("Book " + i);
			all.add(each);
			loan(each, "May");
			dependencies.watch(each, List.of(ModelPath.parse(book, "~item.due")), () -> fired[0]++);
		}
		loan(all.get(17), "June");
		assertEquals(1, fired[0], "one book, however many there are");
	}

	@Test
	void theyAreOffered() {
		List<String> offered = ExpressionAssist.path(List.of(book), feature -> true, "~", 1).stream().map(Proposal::text)
				.toList();
		assertTrue(offered.containsAll(List.of("~item", "~book", "~wanted(Hold)", "~wanted(Note)", "~sequelTo*")),
				offered.toString());
		assertFalse(offered.contains("~wanted"), offered.toString());
		assertEquals(List.of("{~item}", "{~item#}"), ExpressionAssist.template(book, List.of(), "{~i", 3).stream()
				.map(Proposal::text).toList());
		assertTrue(ExpressionAssist.condition(book, List.of(), "any ~item: ov", 13).stream()
				.anyMatch(each -> each.text().equals("any ~item: overdue")));
		assertTrue(ExpressionAssist.path(List.of(book), feature -> true, "~item.", 6).stream()
				.anyMatch(each -> each.text().equals("~item.due")));
	}

	private int[] watch(EObject object, String path) {
		int[] fired = new int[1];
		dependencies.watch(object, List.of(ModelPath.parse(object.eClass(), path)), () -> fired[0]++);
		return fired;
	}

	private EObject book(String name) {
		EObject added = EcoreUtil.create(book);
		added.eSet(title, name);
		list(city, books).add(added);
		return added;
	}

	private EObject loan(EObject of, String until) {
		EObject added = EcoreUtil.create(loan);
		added.eSet(item, of);
		added.eSet(due, until);
		list(city, loans).add(added);
		return added;
	}

	private Resource resource(String uri) {
		Resource added = new ResourceImpl(URI.createURI(uri));
		resourceSet.getResources().add(added);
		return added;
	}

	@SuppressWarnings("unchecked")
	private static List<EObject> list(EObject owner, EStructuralFeature feature) {
		return (List<EObject>) owner.eGet(feature);
	}

	private EClass eClass(String name) {
		EClass eClass = EcoreFactory.eINSTANCE.createEClass();
		eClass.setName(name);
		ePackage.getEClassifiers().add(eClass);
		return eClass;
	}

	private static EAttribute attribute(EClass owner, String name, EDataType type) {
		EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
		attribute.setName(name);
		attribute.setEType(type);
		owner.getEStructuralFeatures().add(attribute);
		return attribute;
	}

	private static EReference reference(EClass owner, String name, EClass type, boolean containment, boolean many) {
		EReference reference = EcoreFactory.eINSTANCE.createEReference();
		reference.setName(name);
		reference.setEType(type);
		reference.setContainment(containment);
		reference.setUpperBound(many ? -1 : 1);
		owner.getEStructuralFeatures().add(reference);
		return reference;
	}
}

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
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.emf.edit.domain.AdapterFactoryEditingDomain;
import org.eclipse.emf.common.command.BasicCommandStack;
import org.eclipse.emf.common.notify.Notification;
import org.eclipse.emf.common.notify.impl.AdapterImpl;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EEnumLiteral;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.impl.ResourceImpl;
import org.eclipse.emf.edit.command.AddCommand;
import org.eclipse.emf.edit.command.DeleteCommand;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.edit.provider.ComposedAdapterFactory;
import org.eclipse.emf.edit.provider.IItemLabelProvider;
import org.eclipse.emf.edit.provider.ITreeItemContentProvider;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.humanfactor.emf.vernacular.edit.Interaction;
import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.edit.PresentationAdapterFactory;
import com.humanfactor.emf.vernacular.edit.VernacularEditingDomain;
import com.humanfactor.emf.vernacular.edit.action.ObjectAction;
import com.humanfactor.emf.vernacular.edit.behavior.Behavior;
import com.humanfactor.emf.vernacular.edit.behavior.Reactions;
import com.humanfactor.emf.vernacular.edit.behavior.ReactiveCommandStack;
import com.humanfactor.emf.vernacular.edit.delete.DeletionRules;
import com.humanfactor.emf.vernacular.edit.derived.DerivedFeatureNotifier;
import com.humanfactor.emf.vernacular.edit.derived.DerivedFeatures;
import com.humanfactor.emf.vernacular.edit.file.FileReferences;
import com.humanfactor.emf.vernacular.expression.dependency.ChangeBatches;
import com.humanfactor.emf.vernacular.model.ClassForms;
import com.humanfactor.emf.vernacular.model.ClassIcons;
import com.humanfactor.emf.vernacular.model.ClassLanguage;
import com.humanfactor.emf.vernacular.model.VernacularFactory;
import com.humanfactor.emf.vernacular.model.VernacularModel;
import com.humanfactor.emf.vernacular.model.VernacularPackage;
import com.humanfactor.emf.vernacular.model.provider.VernacularItemProviderAdapterFactory;
import com.humanfactor.emf.vernacular.workbench.ApplicationDesign;
import com.humanfactor.emf.vernacular.workbench.DesignItemProviderAdapterFactory;
import com.humanfactor.emf.vernacular.workbench.design.Application;
import com.humanfactor.emf.vernacular.workbench.design.DesignPackage;
import com.humanfactor.emf.vernacular.workbench.design.DomainClass;
import com.humanfactor.emf.vernacular.workbench.design.DomainElement;
import com.humanfactor.emf.vernacular.workbench.design.DomainPackage;

/** An application's classes, features and enumerations, with what its model file says about each. */
class ApplicationDesignTest {

	private static final VernacularPackage P = VernacularPackage.eINSTANCE;
	private static final DesignPackage D = DesignPackage.eINSTANCE;

	private EPackage shop;
	private VernacularModel file;
	private PresentationAdapterFactory itemProviders;
	private VernacularEditingDomain domain;
	private DerivedFeatureNotifier notifier;
	private Interaction interaction;
	private Application application;

	/** Item {name}, a Book of it with an author and kind, and the enumeration Kind; only Item has a label. */
	@BeforeEach
	void setUp() {
		shop = EcoreFactory.eINSTANCE.createEPackage();
		shop.setName("shop");
		EClass item = eClass("Item");
		attribute(item, "name");
		EClass book = eClass("Book");
		book.getESuperTypes().add(item);
		EReference related = EcoreFactory.eINSTANCE.createEReference();
		related.setName("related");
		related.setEType(book);
		related.setUpperBound(-1);
		book.getEStructuralFeatures().add(related);
		attribute(book, "isbn");
		EEnum kind = EcoreFactory.eINSTANCE.createEEnum();
		kind.setName("Kind");
		for (String name : List.of("New", "Used")) {
			EEnumLiteral literal = EcoreFactory.eINSTANCE.createEEnumLiteral();
			literal.setName(name);
			kind.getELiterals().add(literal);
		}
		shop.getEClassifiers().add(kind);

		file = VernacularFactory.eINSTANCE.createVernacularModel();
		ClassLanguage language = VernacularFactory.eINSTANCE.createClassLanguage();
		language.setName("Item");
		language.setLabel("{name}");
		file.getLanguage().add(language);
		open();
	}

	private void open(VernacularModel... others) {
		interaction = ApplicationDesign.addActions(Interaction.empty());
		Behavior behavior = ApplicationDesign.addTo(FileReferences.addTo(Behavior.create(), settings -> shop));
		behavior.install(P);
		itemProviders = new PresentationAdapterFactory(new ComposedAdapterFactory(
				List.of(new DesignItemProviderAdapterFactory(), new VernacularItemProviderAdapterFactory())),
				Presentation.fromAnnotations());
		domain = new VernacularEditingDomain(itemProviders, new BasicCommandStack(), DeletionRules.clearAll());
		ChangeBatches.install(domain.getResourceSet());
		notifier = DerivedFeatures.empty().including(behavior).attach(domain.getResourceSet());
		Resource resource = new ResourceImpl(URI.createURI("memory:/shop.vernacular"));
		domain.getResourceSet().getResources().add(resource);
		resource.getContents().add(file);
		for (int i = 0; i < others.length; i++) {
			Resource beside = new ResourceImpl(URI.createURI("memory:/other" + i + ".vernacular"));
			domain.getResourceSet().getResources().add(beside);
			beside.getContents().add(others[i]);
		}
		application = ApplicationDesign.open(file, shop, others);
	}

	@AfterEach
	void tearDown() {
		notifier.detach();
		itemProviders.dispose();
		Behavior.uninstall(D);
		Behavior.uninstall(P);
	}

	private EClass eClass(String name) {
		EClass eClass = EcoreFactory.eINSTANCE.createEClass();
		eClass.setName(name);
		shop.getEClassifiers().add(eClass);
		return eClass;
	}

	private static void attribute(EClass owner, String name) {
		EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
		attribute.setName(name);
		attribute.setEType(EcorePackage.Literals.ESTRING);
		owner.getEStructuralFeatures().add(attribute);
	}

	private DomainElement type(String name) {
		return application.getTypes().stream().filter(type -> type.getName().equals(name)).findFirst().orElseThrow();
	}

	private DomainElement feature(String owner, String name) {
		return ((DomainClass) type(owner)).getFeatures().stream().filter(f -> f.getName().equals(name)).findFirst()
				.orElseThrow();
	}

	private void run(String action, EObject... objects) {
		ObjectAction found = interaction.getActions().stream().filter(a -> a.getLabel().equals(action)).findFirst()
				.orElseThrow(() -> new AssertionError(action + " is not one of "
						+ interaction.getActions().stream().map(ObjectAction::getLabel).toList()));
		assertTrue(found.appliesTo(List.of(objects)), action);
		domain.getCommandStack().execute(found.createCommand(domain, List.of(objects)));
	}

	private List<String> offered(EObject object) {
		return interaction.getActions().stream().filter(a -> "Customize".equals(a.getSubmenu()))
				.filter(a -> a.appliesTo(List.of(object))).map(ObjectAction::getLabel).toList();
	}

	private String text(Object object) {
		return ((IItemLabelProvider) itemProviders.adapt(object, IItemLabelProvider.class)).getText(object);
	}

	@Test
	void aGeneratedIconDesignIsItsDesignersOnceChanged() {
		Behavior behavior = ApplicationDesign.addTo(Behavior.create());
		ReactiveCommandStack stack = new ReactiveCommandStack();
		AdapterFactoryEditingDomain editing = new AdapterFactoryEditingDomain(new VernacularItemProviderAdapterFactory(),
				stack);
		Reactions reactions = Reactions.attach(editing, behavior);
		stack.setReactions(reactions);
		try {
			ClassIcons icons = VernacularFactory.eINSTANCE.createClassIcons();
			icons.setIcon(VernacularFactory.eINSTANCE.createIconDesign());
			icons.getIcon().setShape(VernacularFactory.eINSTANCE.createShapeDesign());
			icons.getIcon().setGenerated(true);
			file.getIcons().add(icons);
			editing.getResourceSet().getResources().add(new ResourceImpl());
			editing.getResourceSet().getResources().get(0).getContents().add(file);

			editing.getCommandStack().execute(SetCommand.create(editing, icons, P.getClassIcons_Image(), "icons/Item.svg"));
			assertTrue(icons.getIcon().isGenerated(), "its image isn't its design");
			editing.getCommandStack().execute(
					SetCommand.create(editing, icons.getIcon().getShape(), P.getShapeDesign_Fill(), "orange"));
			assertFalse(icons.getIcon().isGenerated());
			editing.getCommandStack().undo();
			assertTrue(icons.getIcon().isGenerated(), "undone with the change");
			assertEquals(null, icons.getIcon().getShape().getFill());
		} finally {
			reactions.detach();
		}
	}

	@Test
	void hasEveryPartOfTheModelCustomizedOrNot() {
		assertEquals("shop", application.getName());
		assertEquals(List.of("Item", "Book", "Kind"), application.getTypes().stream().map(DomainElement::getName).toList());
		assertEquals(List.of("related", "isbn"),
				((DomainClass) type("Book")).getFeatures().stream().map(DomainElement::getName).toList(), "its own only");
		assertTrue(type("Item").isCustomized());
		assertFalse(type("Book").isCustomized());
		assertEquals("Item  Language", text(type("Item")).stripTrailing());
		assertEquals("Book", text(type("Book")));
		assertEquals("related : Book [*]", text(feature("Book", "related")));
		assertEquals("Item", ((DomainClass) type("Book")).getSuperTypes());
		assertEquals("New, Used", type("Kind").eGet(D.getDomainEnum_Values()));
		assertSame(application, ApplicationDesign.of(file));
	}

	@Test
	void customizesAndResetsAClassAsUndoableCommands() {
		assertEquals(List.of("Icons", "Navigation", "Forms", "Tables", "Diagrams", "Actions", "Privacy"), offered(type("Item")));
		run("Forms", type("Item"));
		assertEquals("Item", file.getForms().get(0).getName());
		assertEquals("Language, Forms", type("Item").getContexts());
		assertEquals(List.of("Icons", "Navigation", "Tables", "Diagrams", "Actions", "Privacy"), offered(type("Item")));

		run("Reset to Default", type("Item"));
		assertTrue(file.getForms().isEmpty() && file.getLanguage().isEmpty());
		assertFalse(type("Item").isCustomized());
		domain.getCommandStack().undo();
		assertEquals("Language, Forms", type("Item").getContexts());
		domain.getCommandStack().undo();
		assertEquals("Language", type("Item").getContexts());
		domain.getCommandStack().redo();
		domain.getCommandStack().redo();
		assertFalse(type("Item").isCustomized());
	}

	@Test
	void customizingAFeatureCustomizesItsClassAndResettingItLeavesNothingEmpty() {
		assertEquals(List.of("Language", "Navigation", "Forms", "Privacy"), offered(feature("Book", "isbn")));
		EReference related = (EReference) feature("Book", "related").getElement();
		related.setContainment(true);
		assertEquals(List.of("Language", "Icons", "Navigation", "Forms", "Privacy"), offered(feature("Book", "related")),
				"its group node has an icon");
		related.setContainment(false);
		run("Forms", feature("Book", "isbn"));
		ClassForms forms = file.getForms().get(0);
		assertEquals("Book", forms.getName());
		assertEquals("isbn", forms.getFeatures().get(0).getName());
		assertEquals(List.of(forms.getFeatures().get(0)), feature("Book", "isbn").getEntries());
		run("Forms", feature("Book", "related"));
		assertEquals(2, forms.getFeatures().size(), "in the class's entry that is there");

		run("Reset to Default", feature("Book", "isbn"));
		assertEquals(List.of(forms), file.getForms(), "the other feature's entry keeps it");
		run("Reset to Default", feature("Book", "related"));
		assertTrue(file.getForms().isEmpty(), "nothing is left that says nothing");
		domain.getCommandStack().undo();
		assertEquals("Forms", feature("Book", "related").getContexts());
	}

	@Test
	void followsTheFileAndTellsOfEachChangeOnce() {
		List<String> told = new ArrayList<>();
		for (DomainElement element : List.of(type("Item"), type("Book"))) {
			element.eAdapters().add(new AdapterImpl() {
				@Override
				public void notifyChanged(Notification notification) {
					if (notification.getEventType() == Notification.SET && notification.getFeature() == D.getDomainElement_Entries()) {
						told.add(element.getName());
					}
				}
			});
		}
		ClassLanguage language = file.getLanguage().get(0);
		domain.getCommandStack().execute(SetCommand.create(domain, language, P.getClassEntry_Name(), "Book"));
		assertEquals(List.of("Item", "Book"), told);
		assertEquals(List.of(language), type("Book").getEntries());

		domain.getCommandStack().execute(SetCommand.create(domain, language, P.getClassEntry_Name(), "Bok"));
		assertEquals(List.of(language), application.getUnresolved());
		domain.getCommandStack().undo();
		assertEquals(List.of(), application.getUnresolved());
		assertSame(type("Book"), ApplicationDesign.subjectOf(application, language));
	}

	@Test
	void saysWhatAClassInherits() {
		DomainClass book = (DomainClass) type("Book");
		assertEquals(List.of("Label from Item: {name}"), book.getInherited());
		ClassLanguage own = VernacularFactory.eINSTANCE.createClassLanguage();
		own.setName("Book");
		domain.getCommandStack().execute(AddCommand.create(domain, file, P.getVernacularModel_Language(), own));
		assertEquals(List.of("Label from Item: {name}"), book.getInherited(), "it has no label of its own yet");
		domain.getCommandStack().execute(SetCommand.create(domain, own, P.getClassLanguage_Label(), "{isbn}"));
		assertEquals(List.of(), book.getInherited());
		assertEquals(List.of(), ((DomainClass) type("Item")).getInherited());
	}

	/** Moves Item to a package of its own, {@code base}, which the shop's Book extends. */
	private EPackage splitOffItem() {
		tearDown();
		EPackage base = EcoreFactory.eINSTANCE.createEPackage();
		base.setName("base");
		base.setNsURI("http://example.org/base/1.0");
		base.getEClassifiers().add(shop.getEClassifier("Item"));
		file.getLanguage().clear();
		return base;
	}

	@Test
	void showsEveryPackageOfTheModelWithItsOwnFile() {
		EPackage base = splitOffItem();
		VernacularModel other = VernacularFactory.eINSTANCE.createVernacularModel();
		other.setPackageURI("http://example.org/base");
		ClassLanguage language = VernacularFactory.eINSTANCE.createClassLanguage();
		language.setName("Item");
		language.setLabel("{name}");
		other.getLanguage().add(language);
		open(other);
		assertEquals(List.of("Book", "Kind"), application.getTypes().stream().map(DomainElement::getName).toList());
		DomainPackage second = application.getPackages().get(0);
		assertEquals(1, application.getPackages().size());
		assertSame(base, second.getDescribed());
		assertEquals("base  other0.vernacular", text(second));
		DomainElement item = second.getTypes().get(0);
		assertEquals("Language", item.getContexts());
		assertSame(item, ApplicationDesign.subjectOf(application, language));
		assertSame(second, ApplicationDesign.packageOf(application, language));
		assertSame(application, ApplicationDesign.of(other));
		assertEquals(List.of("Label from Item: {name}"), ((DomainClass) type("Book")).getInherited(),
				"from the other package's file");

		run("Forms", item);
		assertEquals("Item", other.getForms().get(0).getName());
		assertTrue(file.getForms().isEmpty(), "in its own package's file");
		domain.getCommandStack().undo();
		domain.getCommandStack().execute(SetCommand.create(domain, language, P.getClassLanguage_Label(), "{name}!"));
		assertEquals(List.of("Label from Item: {name}!"), ((DomainClass) type("Book")).getInherited());
		domain.getCommandStack().execute(SetCommand.create(domain, language, P.getClassEntry_Name(), "Book"));
		assertEquals(List.of(language), second.getUnresolved(), "Book is the other package's");
		assertFalse(type("Book").isCustomized());
	}

	@Test
	void aPackageWithoutAFileIsShownAndNotCustomizable() {
		splitOffItem();
		open();
		DomainPackage second = application.getPackages().get(0);
		assertEquals("base", text(second).strip());
		assertEquals(List.of(), offered(second.getTypes().get(0)));
		assertFalse(second.getTypes().get(0).isCustomized());
		assertEquals(List.of(), ((DomainClass) type("Book")).getInherited());
	}

	@Test
	void theModelsPartsCantBeDeletedButTheirEntriesCan() {
		assertFalse(DeleteCommand.create(domain, type("Item")).canExecute());
		assertFalse(DeleteCommand.create(domain, feature("Book", "isbn")).canExecute());
		ITreeItemContentProvider tree = (ITreeItemContentProvider) itemProviders.adapt(type("Item"),
				ITreeItemContentProvider.class);
		assertEquals(List.of(file.getLanguage().get(0), feature("Item", "name")), List.copyOf(tree.getChildren(type("Item"))));
		assertTrue(domain.getNewChildDescriptors(type("Item"), null).isEmpty());
		domain.getCommandStack().execute(DeleteCommand.create(domain, file.getLanguage().get(0)));
		assertFalse(type("Item").isCustomized());
	}

	@Test
	void staysQuickForALargeModel() {
		tearDown();
		for (int c = 0; c < 200; c++) {
			EClass eClass = eClass("C" + c);
			ClassLanguage language = VernacularFactory.eINSTANCE.createClassLanguage();
			language.setName("C" + c);
			file.getLanguage().add(language);
			for (int f = 0; f < 20; f++) {
				attribute(eClass, "f" + f);
				var entry = VernacularFactory.eINSTANCE.createFeatureLanguage();
				entry.setName("f" + f);
				language.getFeatures().add(entry);
			}
		}
		long start = System.nanoTime();
		open();
		long opened = System.nanoTime();
		for (int i = 0; i < 10; i++) {
			domain.getCommandStack().execute(
					SetCommand.create(domain, file.getLanguage().get(5), P.getClassEntry_Name(), i % 2 == 0 ? "X" : "C4"));
		}
		long changed = System.nanoTime();
		System.out.printf("4000 features: opened in %d ms, each rename %d ms%n", (opened - start) / 1_000_000,
				(changed - opened) / 10_000_000);
		assertEquals(List.of(file.getLanguage().get(5)), type("C4").getEntries(), "named back");
		assertTrue(opened - start < 5_000_000_000L, "opening");
		assertTrue(changed - opened < 5_000_000_000L, "ten renames");
	}
}

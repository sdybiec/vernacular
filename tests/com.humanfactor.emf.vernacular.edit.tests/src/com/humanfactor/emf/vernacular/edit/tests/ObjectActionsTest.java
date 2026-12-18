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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.eclipse.emf.common.command.BasicCommandStack;
import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EEnumLiteral;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.edit.domain.AdapterFactoryEditingDomain;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import com.humanfactor.emf.vernacular.edit.Interaction;
import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.edit.action.ObjectAction;
import com.humanfactor.emf.vernacular.edit.action.ObjectAction.Selection;
import com.humanfactor.emf.vernacular.edit.action.SetValues;

/** Object actions, headless: what they apply to, enablement, commands, and declared set-value actions. */
class ObjectActionsTest {

	private EClass item;
	private EClass book;
	private EClass dvd;
	private EAttribute title;
	private EAttribute lost;
	private EAttribute pages;
	private EAttribute status;
	private EEnum statusType;
	private EditingDomain domain;

	@BeforeEach
	void setUp() {
		EcoreFactory f = EcoreFactory.eINSTANCE;
		EPackage ePackage = f.createEPackage();
		ePackage.setName("shelf");
		ePackage.setNsPrefix("shelf");
		ePackage.setNsURI("http://www.humanfactor.com/vernacular/test/actions");
		item = f.createEClass();
		item.setName("Item");
		title = attribute(item, "title", EcorePackage.Literals.ESTRING);
		lost = attribute(item, "lost", EcorePackage.Literals.EBOOLEAN);
		statusType = f.createEEnum();
		statusType.setName("Status");
		for (String name : List.of("shelved", "onLoan")) {
			EEnumLiteral literal = f.createEEnumLiteral();
			literal.setName(name);
			literal.setLiteral(name.equals("onLoan") ? "On Loan" : name);
			literal.setValue(statusType.getELiterals().size());
			statusType.getELiterals().add(literal);
		}
		ePackage.getEClassifiers().add(statusType);
		status = attribute(item, "status", statusType);
		book = f.createEClass();
		book.setName("Book");
		book.getESuperTypes().add(item);
		pages = attribute(book, "pages", EcorePackage.Literals.EINT);
		dvd = f.createEClass();
		dvd.setName("Dvd");
		dvd.getESuperTypes().add(item);
		ePackage.getEClassifiers().addAll(List.of(item, book, dvd));
		domain = new AdapterFactoryEditingDomain(new ReflectiveItemProviderAdapterFactory(), new BasicCommandStack());
	}

	private static EAttribute attribute(EClass owner, String name, org.eclipse.emf.ecore.EClassifier type) {
		EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
		attribute.setName(name);
		attribute.setEType(type);
		owner.getEStructuralFeatures().add(attribute);
		return attribute;
	}

	private EObject newBook(String name) {
		EObject object = EcoreUtil.create(book);
		object.eSet(title, name);
		return object;
	}

	private void run(ObjectAction action, List<EObject> objects) {
		Command command = action.createCommand(domain, objects);
		assertTrue(command.canExecute());
		domain.getCommandStack().execute(command);
	}

	@Test
	void actionsApplyByClassOrPredicateAndSelectionSize() {
		EObject dune = newBook("Dune");
		EObject film = EcoreUtil.create(dvd);
		ObjectAction onBooks = ObjectAction.on(book, "weigh", "Weigh");
		assertTrue(onBooks.appliesTo(List.of(dune)));
		assertFalse(onBooks.appliesTo(List.of(dune, film)), "every object must be a book");
		assertFalse(onBooks.appliesTo(List.of()));
		ObjectAction similar = ObjectAction.matching(o -> o.eClass().getEStructuralFeature("title") != null,
				"rename", "Rename");
		assertTrue(similar.appliesTo(List.of(dune, film)), "similar objects share no class but title");
		assertFalse(onBooks.withSelection(Selection.SEVERAL).appliesTo(List.of(dune)));
		assertTrue(onBooks.withSelection(Selection.ONE).appliesTo(List.of(dune)));
		assertFalse(onBooks.withSelection(Selection.ONE).appliesTo(List.of(dune, newBook("Emma"))));
		assertFalse(onBooks.visibleWhen(objects -> false).appliesTo(List.of(dune)));
	}

	@Test
	void commandsForOneOrSeveralRunAsOneUndoableChange() {
		EObject dune = newBook("Dune");
		EObject emma = newBook("Emma");
		ObjectAction lose = ObjectAction.on(item, "lose", "Lose")
				.command((d, object) -> SetCommand.create(d, object, lost, true))
				.enabledWhen(objects -> objects.stream().anyMatch(o -> (Boolean) o.eGet(lost)) ? "Already lost"
						: null);
		assertNull(lose.whyDisabled(List.of(dune, emma)));
		run(lose, List.of(dune, emma));
		assertTrue((Boolean) dune.eGet(lost) && (Boolean) emma.eGet(lost));
		assertEquals("Lose", domain.getCommandStack().getUndoCommand().getLabel());
		assertEquals("Already lost", lose.whyDisabled(List.of(dune)));
		domain.getCommandStack().undo();
		assertFalse((Boolean) dune.eGet(lost) || (Boolean) emma.eGet(lost), "one undo for both");

		ObjectAction count = ObjectAction.on(book, "sum", "Sum Pages")
				.command((d, object) -> SetCommand.create(d, object, pages, 1))
				.commandForSeveral((d, objects) -> SetCommand.create(d, objects.get(0), pages, objects.size()));
		run(count, List.of(dune, emma));
		assertEquals(2, dune.eGet(pages), "the command for several");
		run(count, List.of(emma));
		assertEquals(1, emma.eGet(pages), "the command for one");
		assertEquals("Nothing to do", ObjectAction.on(book, "none", "None").whyDisabled(List.of(dune)));
	}

	@Test
	void setValueActionsAreDeclared() {
		ObjectAction lose = SetValues.parse(item, null, "Mark as Lost: lost = true, status = On Loan when not lost");
		assertEquals("mark-as-lost", lose.getId());
		assertEquals("Mark as Lost", lose.getLabel());
		assertEquals(item, lose.getEClass());
		EObject dune = newBook("Dune");
		EObject emma = newBook("Emma");
		run(lose, List.of(dune, emma));
		assertEquals(true, dune.eGet(lost));
		assertEquals("onLoan", ((org.eclipse.emf.common.util.Enumerator) emma.eGet(status)).getName());
		assertEquals("Only when not lost", lose.whyDisabled(List.of(dune)));
		domain.getCommandStack().undo();
		assertEquals(false, emma.eGet(lost));
		assertNull(lose.whyDisabled(List.of(dune)));

		ObjectAction clear = SetValues.parse(book, "clear", "Clear: title = null, pages = 0");
		run(clear, List.of(dune));
		assertNull(dune.eGet(title));
		assertEquals("clear", clear.getId());

		for (String wrong : List.of("No colon", "Lose: lots = true", "Lose: lost = maybe", "Lose: status = gone",
				"Lose: pages = null", "Lose: lost = true when lots", ": lost = true", "Lose: when lost")) {
			assertThrows(IllegalArgumentException.class, () -> SetValues.parse(book, null, wrong), wrong);
		}
		IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
				() -> SetValues.parseList(item, "Lose: lost = true; Find: lots = false"));
		assertTrue(e.getMessage().startsWith("In 'Find: lots = false', "), e.getMessage());
	}

	@Test
	void interactionOffersActionsFromCodeAndAnnotations() {
		EcoreUtil.setAnnotation(item, Presentation.SOURCE, Interaction.ACTIONS,
				"Mark as Lost: lost = true when not lost; Found: lost = false when lost");
		EcoreUtil.setAnnotation(book, Presentation.SOURCE, Interaction.ACTIONS, "Clear Pages: pages = 0");
		try {
			EObject dune = newBook("Dune");
			EObject film = EcoreUtil.create(dvd);
			Interaction interaction = Interaction.fromAnnotations()
					.action(ObjectAction.on(book, "found", "Found It").command((d, o) -> null)
							.placed(null, null, -1));
			assertEquals(List.of("Found It", "Clear Pages", "Mark as Lost"),
					interaction.getActions(List.of(dune)).stream().map(ObjectAction::getLabel).toList(),
					"code wins for an id; order, then label");
			assertEquals(List.of("Found", "Mark as Lost"),
					interaction.getActions(List.of(dune, film)).stream().map(ObjectAction::getLabel).toList(),
					"only what applies to both");
			assertEquals("Found It", interaction.getAction("found", List.of(dune)).getLabel());
			assertEquals(List.of("Found It"), Interaction.empty().action(interaction.getActions().get(0))
					.getActions(List.of(dune)).stream().map(ObjectAction::getLabel).toList(), "annotations ignored");
		} finally {
			EcoreUtil.setAnnotation(item, Presentation.SOURCE, Interaction.ACTIONS, null);
			EcoreUtil.setAnnotation(book, Presentation.SOURCE, Interaction.ACTIONS, null);
		}
	}
}

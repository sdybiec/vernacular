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
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EAnnotation;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EEnumLiteral;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.edit.provider.ComposedImage;
import org.eclipse.emf.edit.provider.IItemLabelProvider;
import org.eclipse.emf.edit.provider.IViewerNotification;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.edit.PresentationAdapterFactory;
import com.humanfactor.emf.vernacular.edit.decorate.Corner;
import com.humanfactor.emf.vernacular.edit.decorate.DecoratedImage;
import com.humanfactor.emf.vernacular.edit.decorate.Decoration;
import com.humanfactor.emf.vernacular.edit.decorate.Decorator;
import com.humanfactor.emf.vernacular.expression.Condition;

/** Conditions, decorated icons, and icons and decorators from code and annotations. */
class DecoratorsTest {

	private EPackage lending;
	private EClass member;
	private EClass loan;
	private EClass renewal;
	private EAttribute overdue;
	private EAttribute status;
	private EAttribute title;
	private EReference loans;
	private EEnumLiteral closed;
	private ReflectiveItemProviderAdapterFactory itemProviders;
	private PresentationAdapterFactory factory;
	private final List<Object> updated = new ArrayList<>();

	@BeforeEach
	void setUp() {
		EcoreFactory ecore = EcoreFactory.eINSTANCE;
		lending = ecore.createEPackage();
		lending.setName("lending");
		lending.setNsURI("http://example.org/lending");
		EEnum loanStatus = ecore.createEEnum();
		loanStatus.setName("LoanStatus");
		for (String name : List.of("open", "closed")) {
			EEnumLiteral literal = ecore.createEEnumLiteral();
			literal.setName(name);
			literal.setValue(loanStatus.getELiterals().size());
			loanStatus.getELiterals().add(literal);
		}
		closed = loanStatus.getEEnumLiteral("closed");
		lending.getEClassifiers().add(loanStatus);
		loan = eClass("Loan");
		title = attribute(loan, "title", EcorePackage.Literals.ESTRING);
		overdue = attribute(loan, "overdue", EcorePackage.Literals.EBOOLEAN);
		status = attribute(loan, "status", loanStatus);
		renewal = eClass("Renewal");
		renewal.getESuperTypes().add(loan);
		member = eClass("Member");
		loans = ecore.createEReference();
		loans.setName("loans");
		loans.setEType(loan);
		loans.setContainment(true);
		loans.setUpperBound(-1);
		member.getEStructuralFeatures().add(loans);

		itemProviders = new ReflectiveItemProviderAdapterFactory();
	}

	private void use(Presentation presentation) {
		factory = new PresentationAdapterFactory(itemProviders, presentation);
		factory.addListener(notification -> {
			if (notification instanceof IViewerNotification viewer && viewer.isLabelUpdate()) {
				updated.add(viewer.getElement());
			}
		});
	}

	@AfterEach
	void tearDown() {
		if (factory != null) {
			factory.dispose();
		}
		itemProviders.dispose();
	}

	private EClass eClass(String name) {
		EClass eClass = EcoreFactory.eINSTANCE.createEClass();
		eClass.setName(name);
		lending.getEClassifiers().add(eClass);
		return eClass;
	}

	private static EAttribute attribute(EClass owner, String name, org.eclipse.emf.ecore.EClassifier type) {
		EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
		attribute.setName(name);
		attribute.setEType(type);
		owner.getEStructuralFeatures().add(attribute);
		return attribute;
	}

	private static void annotate(EClass eClass, String key, String value) {
		EAnnotation annotation = eClass.getEAnnotation(Presentation.SOURCE);
		if (annotation == null) {
			annotation = EcoreFactory.eINSTANCE.createEAnnotation();
			annotation.setSource(Presentation.SOURCE);
			eClass.getEAnnotations().add(annotation);
		}
		annotation.getDetails().put(key, value);
	}

	private Object image(Object object) {
		return ((IItemLabelProvider) factory.adapt(object, IItemLabelProvider.class)).getImage(object);
	}

	private Object itemProviderImage(Object object) {
		return ((IItemLabelProvider) itemProviders.adapt(object, IItemLabelProvider.class)).getImage(object);
	}

	private EObject newLoan(EClass eClass, String name) {
		EObject loan = EcoreUtil.create(eClass);
		loan.eSet(title, name);
		return loan;
	}

	@Test
	void conditionsTestValuesBooleansEnumerationsAndChildren() {
		EObject dune = newLoan(loan, "Dune");
		assertFalse(Condition.parse(loan, "overdue").test(dune));
		assertTrue(Condition.parse(loan, "no overdue").test(dune));
		assertTrue(Condition.parse(loan, "title").test(dune), "a value that is set");
		assertTrue(Condition.parse(loan, "status = open").test(dune));
		dune.eSet(overdue, true);
		dune.eSet(status, closed.getInstance());
		assertTrue(Condition.parse(loan, "overdue").test(dune));
		assertTrue(Condition.parse(loan, "overdue = true").test(dune));
		assertTrue(Condition.parse(loan, "status = closed").test(dune));
		assertFalse(Condition.parse(loan, "not status = closed").test(dune));
		assertTrue(Condition.parse(loan, "title and not status = open").test(dune));
		assertFalse(Condition.parse(loan, "not overdue = true").test(dune));
		assertEquals(List.of("status"), Condition.parse(loan, "not status = open").getPaths().stream().map(Object::toString)
				.toList());

		EObject alice = EcoreUtil.create(member);
		Condition anyOverdue = Condition.parse(member, "any loans: overdue");
		assertFalse(anyOverdue.test(alice), "no loans");
		assertTrue(Condition.parse(member, "no loans").test(alice), "an empty list has no value");
		@SuppressWarnings("unchecked")
		List<EObject> list = (List<EObject>) alice.eGet(loans);
		list.add(newLoan(loan, "Emma"));
		assertFalse(anyOverdue.test(alice));
		list.add(dune);
		assertTrue(anyOverdue.test(alice));
		assertEquals(List.of("loans", "loans.overdue"), anyOverdue.getPaths().stream().map(Object::toString).toList(),
				"refreshes when a loan is added or one becomes overdue");
	}

	@Test
	void malformedConditionsAreReported() {
		assertProblem(loan, "", "the condition is empty");
		assertProblem(loan, "overdu", "overdu");
		assertProblem(loan, "status = lost", "LoanStatus has no value 'lost'");
		assertProblem(loan, "overdue = maybe", "'overdue' is true or false, not 'maybe'");
		assertProblem(loan, "not status = lost", "LoanStatus has no value 'lost'");
		assertProblem(loan, "title = Dune", "'=' compares enumerations and booleans");
		assertProblem(member, "any loans", "'any' needs a path, ':' and a condition");
		assertProblem(loan, "any title: overdue", "'title' must reach objects for 'any'");
	}

	private static void assertProblem(EClass eClass, String condition, String expected) {
		IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
				() -> Condition.parse(eClass, condition));
		assertTrue(e.getMessage().contains(expected), e.getMessage());
	}

	@Test
	void eachCornerDrawsItsHighestPriorityDecoration() {
		Object decorated = DecoratedImage.decorate("base", List.of(new Decoration("low", Corner.TOP_RIGHT, 1),
				new Decoration("high", Corner.TOP_RIGHT, 5), new Decoration("flag", Corner.BOTTOM_LEFT, 0)));
		DecoratedImage image = assertInstanceOf(DecoratedImage.class, decorated);
		assertEquals("base", image.getBase());
		assertEquals(List.of("base", "high", "flag"), image.getImages(), "corners in order: top right, bottom left");

		ComposedImage.Size icon = size(16, 16);
		image.getSize(List.of(icon, size(8, 8), size(6, 6)));
		List<ComposedImage.Point> points = image.getDrawPoints(icon);
		assertEquals("0,0 8,0 0,10", points.stream().map(p -> p.x + "," + p.y).reduce((a, b) -> a + " " + b)
				.orElseThrow());

		Object again = DecoratedImage.decorate(image, List.of(new Decoration("middle", Corner.TOP_RIGHT, 3),
				new Decoration("tie", Corner.BOTTOM_LEFT, 0)));
		assertEquals(Map.of(Corner.TOP_RIGHT, new Decoration("high", Corner.TOP_RIGHT, 5), Corner.BOTTOM_LEFT,
				new Decoration("flag", Corner.BOTTOM_LEFT, 0)), ((DecoratedImage) again).getDecorations(),
				"decorations already drawn keep their corners; the first wins a tie");
		assertEquals(image, again);
		assertSame("base", DecoratedImage.decorate("base", List.of()), "no decorations, no new image");
	}

	private static ComposedImage.Size size(int width, int height) {
		ComposedImage.Size size = new ComposedImage.Size();
		size.width = width;
		size.height = height;
		return size;
	}

	@Test
	void decoratorsFollowTheirConditionsAndRefreshTheIcon() {
		use(Presentation.empty().decorate(loan, "overdue", "late", Corner.BOTTOM_RIGHT, 0).decorate(member,
				"any loans: overdue", "late", Corner.TOP_RIGHT, 0));
		EObject alice = EcoreUtil.create(member);
		EObject dune = newLoan(loan, "Dune");
		@SuppressWarnings("unchecked")
		List<EObject> list = (List<EObject>) alice.eGet(loans);
		list.add(dune);
		assertEquals(itemProviderImage(dune), image(dune), "nothing to draw yet");
		assertEquals(itemProviderImage(alice), image(alice));

		updated.clear();
		dune.eSet(overdue, true);
		assertTrue(updated.contains(dune) && updated.contains(alice), "both icons refresh: " + updated);
		DecoratedImage duneImage = assertInstanceOf(DecoratedImage.class, image(dune));
		assertEquals(Map.of(Corner.BOTTOM_RIGHT, new Decoration("late", Corner.BOTTOM_RIGHT, 0)),
				duneImage.getDecorations());
		assertEquals(itemProviderImage(dune), duneImage.getBase());
		assertEquals(Corner.TOP_RIGHT,
				assertInstanceOf(DecoratedImage.class, image(alice)).getDecorations().keySet().iterator().next());
	}

	@Test
	void iconsAndDecoratorsAreInheritedAndCombined() {
		use(Presentation.empty().image(loan, "loan.png")
				.image(renewal, l -> Boolean.TRUE.equals(l.eGet(overdue)) ? "late-renewal.png" : null, "overdue")
				.decorate(loan, "overdue", "late", Corner.TOP_RIGHT, 0)
				.decorate(renewal, l -> true, "renewed", Corner.TOP_LEFT, 0));
		EObject renewed = newLoan(renewal, "Emma");
		DecoratedImage image = assertInstanceOf(DecoratedImage.class, image(renewed));
		assertEquals(itemProviderImage(renewed), image.getBase(),
				"a function returning null leaves the item provider's icon, not the inherited one");
		assertEquals(List.of(Corner.TOP_LEFT), List.copyOf(image.getDecorations().keySet()));

		updated.clear();
		renewed.eSet(overdue, true);
		assertTrue(updated.contains(renewed), "the icon refreshes");
		image = assertInstanceOf(DecoratedImage.class, image(renewed));
		assertEquals("late-renewal.png", image.getBase());
		assertEquals(2, image.getDecorations().size(), "its own decorator and Loan's");
		assertEquals("loan.png", image(newLoan(loan, "Dune")));
	}

	@Test
	void decoratorAnnotationsAreReadAndResolvedAgainstTheModel() {
		annotate(loan, Presentation.IMAGE, "icons/loan.png");
		annotate(loan, Presentation.DECORATORS,
				"icons/late.png when overdue at bottomRight priority 10; icons/closed.png when status = closed");
		org.eclipse.emf.ecore.resource.Resource resource = new org.eclipse.emf.ecore.resource.impl.ResourceImpl(
				URI.createURI("platform:/plugin/example.lending/model/lending.ecore"));
		resource.getContents().add(lending);
		use(Presentation.fromAnnotations());

		EObject dune = newLoan(loan, "Dune");
		assertEquals(URI.createURI("platform:/plugin/example.lending/model/icons/loan.png"), image(dune));
		dune.eSet(overdue, true);
		dune.eSet(status, closed.getInstance());
		DecoratedImage image = assertInstanceOf(DecoratedImage.class, image(dune));
		assertEquals(Map.of(Corner.BOTTOM_RIGHT,
				new Decoration(URI.createURI("platform:/plugin/example.lending/model/icons/late.png"),
						Corner.BOTTOM_RIGHT, 10),
				Decorator.DEFAULT_CORNER,
				new Decoration(URI.createURI("platform:/plugin/example.lending/model/icons/closed.png"),
						Decorator.DEFAULT_CORNER, 0)),
				image.getDecorations());
	}

	@Test
	void malformedDecoratorAnnotationsAreReported() {
		assertEntryProblem("late.png overdue", "expected IMAGE when CONDITION [at CORNER] [priority N]");
		assertEntryProblem("late.png when overdue at middle", "there is no corner 'middle'");
		assertEntryProblem("late.png when overdu", "In decorator 'overdu'");
		assertEquals(List.of(new Decorator.Entry("a.png", "any loans: overdue", Corner.BOTTOM_LEFT, -2)),
				Decorator.parseEntries("a.png when any loans: overdue at bottom-left priority -2;"));
	}

	private void assertEntryProblem(String spec, String expected) {
		IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
				() -> Decorator.parseList(loan, spec, path -> path));
		assertTrue(e.getMessage().contains(expected), e.getMessage());
	}
}

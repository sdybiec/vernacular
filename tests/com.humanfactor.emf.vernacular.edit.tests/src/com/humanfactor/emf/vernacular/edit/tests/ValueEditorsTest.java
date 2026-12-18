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
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

import org.eclipse.emf.ecore.EAnnotation;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EDataType;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.ecore.util.ExtendedMetaData;
import org.junit.jupiter.api.Test;
import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.edit.init.Initialization;
import com.humanfactor.emf.vernacular.edit.init.InitializationForm;
import com.humanfactor.emf.vernacular.edit.init.InitializationForm.Field;
import com.humanfactor.emf.vernacular.edit.value.DisplayFormat;
import com.humanfactor.emf.vernacular.edit.value.DisplayFormats;
import com.humanfactor.emf.vernacular.edit.value.EditedValue;
import com.humanfactor.emf.vernacular.edit.value.Facets;
import com.humanfactor.emf.vernacular.edit.value.ValueEditor;
import com.humanfactor.emf.vernacular.edit.value.ValueEditor.Widget;
import com.humanfactor.emf.vernacular.edit.value.ValueEditors;

class ValueEditorsTest {

	private static final EcoreFactory F = EcoreFactory.eINSTANCE;
	private static final EcorePackage E = EcorePackage.eINSTANCE;

	private static final EPackage ITEMS = F.createEPackage();
	private static final EDataType DAY = dataType("Day", LocalDate.class);
	private static final EDataType CODE = dataType("Code", String.class);
	private static final EDataType RATING = dataType("Rating", int.class);
	private static final EClass ITEM = F.createEClass();
	private static final EAttribute NAME = attribute("name", E.getEString());
	private static final EAttribute COUNT = attribute("count", E.getEInt());
	private static final EAttribute PRICE = attribute("price", E.getEDoubleObject());
	private static final EAttribute DUE = attribute("due", DAY);
	private static final EAttribute SKU = attribute("sku", CODE);
	private static final EAttribute STARS = attribute("stars", RATING);
	private static final EAttribute ACTIVE = attribute("active", E.getEBoolean());
	private static final EAttribute TAGS = attribute("tags", E.getEString());
	private static final EReference OWNER = F.createEReference();

	static {
		ITEMS.setName("items");
		ITEMS.setNsURI("test:values");
		ITEMS.setNsPrefix("items");
		ITEM.setName("Item");
		TAGS.setUpperBound(-1);
		OWNER.setName("owner");
		OWNER.setEType(ITEM);
		ITEM.getEStructuralFeatures().addAll(List.of(NAME, COUNT, PRICE, DUE, SKU, STARS, ACTIVE, TAGS, OWNER));
		ITEMS.getEClassifiers().addAll(List.of(DAY, CODE, RATING, ITEM));
		ExtendedMetaData.INSTANCE.setMaxLengthFacet(CODE, 3);
		ExtendedMetaData.INSTANCE.setPatternFacet(CODE, List.of("[A-Z]*"));
		ExtendedMetaData.INSTANCE.setMinInclusiveFacet(RATING, "1");
		ExtendedMetaData.INSTANCE.setMaxInclusiveFacet(RATING, "5");
	}

	private static EDataType dataType(String name, Class<?> instance) {
		EDataType type = F.createEDataType();
		type.setName(name);
		type.setInstanceClass(instance);
		return type;
	}

	private static EAttribute attribute(String name, EDataType type) {
		EAttribute attribute = F.createEAttribute();
		attribute.setName(name);
		attribute.setEType(type);
		return attribute;
	}

	private final EObject item = EcoreUtil.create(ITEM);

	private EditedValue edit(ValueEditors editors, EStructuralFeature feature) {
		return editors.edit(item, feature);
	}

	@Test
	void choosesDefaultsByKind() {
		ValueEditors editors = ValueEditors.empty();
		assertEquals(Widget.TEXT, editors.find(NAME).getWidget());
		assertEquals(Widget.CHECK_BOX, editors.find(ACTIVE).getWidget());
		assertEquals(Widget.DROP_DOWN, editors.find(OWNER).getWidget());
		assertEquals(Widget.VALUES, editors.find(TAGS).getWidget());
		assertEquals(Widget.CHECK_BOX, editors.find(E.getEBoolean()).getWidget(), "for a parameter's type");
		assertEquals(Widget.DATE, editors.find(DUE).getWidget(), "a date gets a calendar");
		assertEquals(Widget.DATE, edit(editors, DUE).getWidget());
		assertEquals(Widget.TEXT, editors.find(COUNT).getWidget(), "numbers are typed unless asked otherwise");
	}

	@Test
	void datesSpinnersAndSlidersFallBackWhereTheyCannotShowTheValue() {
		ValueEditors editors = ValueEditors.empty();
		assertEquals(Widget.DATE, edit(editors, DUE).getWidget());
		assertEquals(Widget.SPINNER, editors.edit(item, COUNT, "spinner").getWidget(), "by name");
		assertEquals(Widget.SLIDER, editors.edit(item, STARS, "slider").getWidget());
		assertEquals(Widget.DATE, editors.edit(item, DUE, "date").getWidget());

		ValueEditors asked = ValueEditors.empty().feature(NAME, ValueEditor.date())
				.feature(COUNT, ValueEditor.slider()).feature(STARS, ValueEditor.slider())
				.feature(PRICE, ValueEditor.spinner());
		assertEquals(Widget.TEXT, edit(asked, NAME).getWidget(), "text isn't a date");
		assertEquals(Widget.SPINNER, edit(asked, COUNT).getWidget(), "an int without bounds can't slide");
		assertEquals(Widget.SLIDER, edit(asked, STARS).getWidget(), "1 to 5 can");
		assertEquals(Widget.TEXT, edit(asked, PRICE).getWidget(), "a decimal isn't a whole number");

		EAttribute optional = attribute("optional", E.getEIntegerObject());
		ITEM.getEStructuralFeatures().add(optional);
		try {
			ValueEditors spin = ValueEditors.empty().feature(optional, ValueEditor.spinner());
			assertEquals(Widget.TEXT, edit(spin, optional).getWidget(), "an optional number may be empty");
			optional.setLowerBound(1);
			assertEquals(Widget.SPINNER, edit(spin, optional).getWidget(), "unless it is required");
		} finally {
			ITEM.getEStructuralFeatures().remove(optional);
		}
	}

	@Test
	void choosersChecklistsAndPasswordsFallBackWhereTheyDontFit() {
		ValueEditors editors = ValueEditors.empty();
		assertEquals(Widget.FILE, editors.edit(item, NAME, "file").getWidget());
		assertEquals(Widget.FOLDER, editors.edit(item, NAME, "folder").getWidget());
		assertEquals(Widget.PASSWORD, editors.edit(item, NAME, "password").getWidget());
		assertEquals(Widget.TEXT, editors.edit(item, COUNT, "file").getWidget(), "a number isn't a path");
		assertEquals(Widget.TEXT, editors.edit(item, COUNT, "password").getWidget(), "only strings are masked");
		assertEquals(Widget.VALUES, editors.edit(item, TAGS, "checklist").getWidget(),
				"many strings have no choices to check");
		assertEquals(Widget.DROP_DOWN, editors.edit(item, OWNER, "checklist").getWidget(), "one reference");
		assertEquals(List.of("*.csv", "*.txt"), ValueEditor.file("*.csv", "*.txt").getPatterns());
		assertEquals(List.of("*.csv"), ValueEditor.file("*.csv").withFormat(DisplayFormats.stored(E.getEString())).getPatterns());
		EditedValue name = editors.edit(item, NAME, "file");
		assertEquals("/tmp/a.csv", name.fromPath("/tmp/a.csv"));
		assertEquals("/tmp/a.csv", EditedValue.toPath("/tmp/a.csv"));
		assertEquals("/tmp/a.csv", EditedValue.toPath(org.eclipse.emf.common.util.URI.createFileURI("/tmp/a.csv")));
		assertNull(EditedValue.toPath(org.eclipse.emf.common.util.URI.createURI("http://example.com/a")));
	}

	@Test
	void wholeNumberRangesComeFromTheTypeAndItsFacets() {
		Facets.Range stars = Facets.range(RATING);
		assertEquals(1, stars.min());
		assertEquals(5, stars.max());
		assertTrue(stars.bounded());
		Facets.Range count = Facets.range(E.getEInt());
		assertEquals(Integer.MIN_VALUE, count.min());
		assertEquals(Integer.MAX_VALUE, count.max());
		assertFalse(count.bounded());
		assertEquals(Byte.MAX_VALUE, Facets.range(E.getEByte()).max());
		assertNull(Facets.range(E.getEDouble()), "not a whole number");
		assertNull(Facets.range(E.getEString()));
	}

	@Test
	void picksDaysAndWholeNumbersOfTheEditedType() {
		EditedValue due = edit(ValueEditors.empty(), DUE);
		assertEquals(LocalDate.of(2026, 3, 14), due.withDay(null, LocalDate.of(2026, 3, 14)));
		assertEquals(LocalDate.of(2026, 3, 14), EditedValue.toDay(java.time.LocalDateTime.of(2026, 3, 14, 9, 0)));
		assertNull(EditedValue.toDay(null));
		assertEquals(Integer.valueOf(7), edit(ValueEditors.empty(), COUNT).fromWhole(7));
	}

	@Test
	void choosesByFeatureThenNameThenDataTypeThenClass() {
		EAnnotation annotation = F.createEAnnotation();
		annotation.setSource(Presentation.SOURCE);
		annotation.getDetails().put(ValueEditors.EDITOR, "suggest");
		ValueEditor multiLine = ValueEditor.multiLine();
		ValueEditor colors = ValueEditor.color();
		ValueEditors editors = ValueEditors.fromAnnotations().type(String.class, multiLine);
		assertSame(multiLine, editors.find(NAME), "by Java class");
		editors.type(CODE, colors);
		assertSame(colors, editors.find(SKU), "the data type before its class");
		NAME.getEAnnotations().add(annotation);
		try {
			assertEquals(Widget.SUGGEST, editors.find(NAME).getWidget(), "a name before the type");
			assertSame(multiLine, ValueEditors.empty().type(String.class, multiLine).find(NAME),
					"names ignored without annotations");
			ValueEditor own = ValueEditor.text();
			assertSame(own, editors.feature(NAME, own).find(NAME), "the feature first");
			annotation.getDetails().put(ValueEditors.EDITOR, "dial");
			IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
					() -> ValueEditors.fromAnnotations().find(NAME));
			assertTrue(error.getMessage().startsWith("No value editor 'dial' for name"), error.getMessage());
			assertSame(own, ValueEditors.fromAnnotations().named("dial", own).find(NAME), "a name code added");
		} finally {
			NAME.getEAnnotations().remove(annotation);
		}
	}

	@Test
	void showsAndReadsNumbersInTheLocale() {
		ValueEditors editors = ValueEditors.empty().locale(Locale.GERMANY);
		EditedValue count = edit(editors, COUNT);
		EditedValue price = edit(editors, PRICE);
		assertEquals("1234", count.toText(1234), "no grouping");
		assertEquals(-12, count.parse(" -12 ", "Count"));
		assertEquals("3,5", price.toText(3.5));
		assertEquals(3.25, price.parse("3,25", "Price"));
		assertEquals("", price.toText(null));
		assertNull(price.parse("", "Price"), "empty text is no value");
		assertEquals("Count must be a whole number.",
				assertThrows(IllegalArgumentException.class, () -> count.parse("1,5", "Count")).getMessage());
		assertEquals("Price must be a number.",
				assertThrows(IllegalArgumentException.class, () -> price.parse("cheap", "Price")).getMessage());
		assertEquals("3.5", edit(ValueEditors.empty().locale(Locale.US), PRICE).toText(3.5));
	}

	@Test
	void showsAndReadsDatesInTheLocale() {
		EditedValue due = edit(ValueEditors.empty().locale(Locale.US), DUE);
		LocalDate day = LocalDate.of(2026, 12, 9);
		assertEquals("Dec 9, 2026", due.toText(day));
		assertEquals(day, due.parse("Dec 9, 2026", "Due"));
		assertEquals(day, due.parse("12/9/26", "Due"), "the short style");
		assertEquals(day, due.parse("2026-12-09", "Due"), "ISO");
		assertEquals("Due must be a date.",
				assertThrows(IllegalArgumentException.class, () -> due.parse("soon", "Due")).getMessage());
	}

	@Test
	void checksFacets() {
		ValueEditors editors = ValueEditors.empty();
		EditedValue stars = edit(editors, STARS);
		EditedValue sku = edit(editors, SKU);
		assertEquals(4, stars.parse("4", "Stars"));
		assertEquals("Stars must be at most 5.",
				assertThrows(IllegalArgumentException.class, () -> stars.parse("7", "Stars")).getMessage());
		assertEquals("Stars must be at least 1.", stars.check(0, "Stars"));
		assertEquals("Sku must be at most 3 characters long.",
				assertThrows(IllegalArgumentException.class, () -> sku.parse("ABCD", "Sku")).getMessage());
		assertEquals("Sku must match [A-Z]*.", sku.check("ab", "Sku"));
		assertNull(sku.check("ABC", "Sku"));
	}

	@Test
	void formatsSetInCodeComeFirst() {
		DisplayFormat pages = new DisplayFormat() {
			@Override
			public String format(Object value) {
				return value + " pages";
			}

			@Override
			public Object parse(String text) {
				return Integer.valueOf(text.replace("pages", "").strip());
			}
		};
		ValueEditors editors = ValueEditors.empty().format(Integer.class, pages);
		EditedValue count = edit(editors, COUNT);
		assertEquals("12 pages", count.toText(12), "a format for the boxed class serves int");
		assertEquals(12, count.parse("12 pages", "Count"));
		assertTrue(edit(ValueEditors.empty(), NAME).isStoredText());
		EditedValue name = edit(ValueEditors.empty().feature(NAME, ValueEditor.text().withFormat(pages)), NAME);
		assertSame(pages, name.getFormat(), "the editor's own format");
		assertSame(pages, ValueEditors.empty().format(CODE, pages).formatFor(CODE));
		assertTrue(DisplayFormats.isStored(ValueEditors.empty().formatFor(CODE)));
	}

	@Test
	void formsUseTheEditors() {
		InitializationForm form = new InitializationForm(item, null,
				Initialization.parse("Details: name, stars, price, active", ITEM), null);
		form.setValueEditors(ValueEditors.empty().locale(Locale.GERMANY));
		List<Field> fields = form.getPages().get(0).fields();
		assertEquals(List.of(Widget.TEXT, Widget.TEXT, Widget.TEXT, Widget.CHECK_BOX),
				fields.stream().map(Field::getWidget).toList());
		Field stars = fields.get(1);
		assertEquals("Stars must be at most 5.", stars.setText("9"));
		assertEquals(0, item.eGet(STARS), "a value that breaks a facet is not set");
		assertNull(stars.setText("3"));
		assertEquals(3, item.eGet(STARS));
		Field price = fields.get(2);
		assertNull(price.setText("2,5"));
		assertEquals(2.5, item.eGet(PRICE));
		assertEquals("2,5", price.getText());
	}
}

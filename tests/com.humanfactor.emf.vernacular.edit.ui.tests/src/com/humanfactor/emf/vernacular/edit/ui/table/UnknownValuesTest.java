/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit.ui.table;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.eclipse.emf.common.command.BasicCommandStack;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EDataType;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.impl.ResourceImpl;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.edit.domain.AdapterFactoryEditingDomain;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.CCombo;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.Text;
import org.eclipse.ui.views.properties.IPropertyDescriptor;
import org.eclipse.ui.views.properties.IPropertySource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.edit.PresentationAdapterFactory;
import com.humanfactor.emf.vernacular.edit.init.Initialization.Page;
import com.humanfactor.emf.vernacular.edit.init.InitializationForm.Field;
import com.humanfactor.emf.vernacular.edit.init.ObjectForm;
import com.humanfactor.emf.vernacular.edit.label.LabelTemplate;
import com.humanfactor.emf.vernacular.edit.ui.NameCheckTest;
import com.humanfactor.emf.vernacular.edit.ui.ObjectFormControl;
import com.humanfactor.emf.vernacular.edit.ui.properties.ModelPropertySourceProvider;
import com.humanfactor.emf.vernacular.edit.value.ValueEditors;
import com.humanfactor.emf.vernacular.expression.Condition;
import com.humanfactor.emf.vernacular.expression.path.KnownValues;
import com.humanfactor.emf.vernacular.ui.testing.NamedControls;

/**
 * Values nobody knows: an unsettable attribute that isn't set is no value,
 * whatever its default, in tables, forms, the property sheet, labels and
 * conditions. Tables show a check mark for yes.
 */
@ExtendWith(NamedControls.class)
class UnknownValuesTest {

	private static final EPackage TOWN = EcoreFactory.eINSTANCE.createEPackage();
	private static final EClass TOWN_CLASS = EcoreFactory.eINSTANCE.createEClass();
	private static final EClass PERSON = EcoreFactory.eINSTANCE.createEClass();
	private static final EReference PEOPLE = EcoreFactory.eINSTANCE.createEReference();
	private static final EAttribute NAME = attribute("name", EcorePackage.Literals.ESTRING, false);
	private static final EAttribute BORN = attribute("born", EcorePackage.Literals.EINT, true);
	private static final EAttribute RANK = attribute("rank", EcorePackage.Literals.EINT, true);
	private static final EAttribute HEIGHT = attribute("height", EcorePackage.Literals.EINT, false);
	private static final EAttribute ALIVE = attribute("alive", EcorePackage.Literals.EBOOLEAN, true);
	private static final EAttribute MEMBER = attribute("member", EcorePackage.Literals.EBOOLEAN, false);

	static {
		TOWN.setName("town");
		TOWN.setNsPrefix("town");
		TOWN.setNsURI("test:town");
		TOWN_CLASS.setName("Town");
		PERSON.setName("Person");
		RANK.setDefaultValueLiteral("5");
		PEOPLE.setName("people");
		PEOPLE.setEType(PERSON);
		PEOPLE.setContainment(true);
		PEOPLE.setUpperBound(-1);
		TOWN_CLASS.getEStructuralFeatures().add(PEOPLE);
		PERSON.getEStructuralFeatures().addAll(List.of(NAME, BORN, RANK, HEIGHT, ALIVE, MEMBER));
		TOWN.getEClassifiers().addAll(List.of(TOWN_CLASS, PERSON));
	}

	private static EAttribute attribute(String name, EDataType type, boolean unsettable) {
		EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
		attribute.setName(name);
		attribute.setEType(type);
		attribute.setUnsettable(unsettable);
		return attribute;
	}

	private ReflectiveItemProviderAdapterFactory itemProviders;
	private PresentationAdapterFactory factory;
	private AdapterFactoryEditingDomain domain;
	private Shell shell;
	private EObject town;
	/** Only the name is known. */
	private EObject ann;
	/** Born in the year 0, alive and a member. */
	private EObject bob;

	@BeforeEach
	void setUp() {
		itemProviders = new ReflectiveItemProviderAdapterFactory();
		factory = new PresentationAdapterFactory(itemProviders, Presentation.empty().label(PERSON, "{name}"));
		domain = new AdapterFactoryEditingDomain(factory, new BasicCommandStack());
		town = EcoreUtil.create(TOWN_CLASS);
		ann = person("Ann");
		bob = person("Bob");
		bob.eSet(BORN, 0);
		bob.eSet(ALIVE, true);
		bob.eSet(MEMBER, true);
		Resource resource = new ResourceImpl(URI.createURI("test:town"));
		domain.getResourceSet().getResources().add(resource);
		resource.getContents().add(town);
		shell = new Shell(Display.getDefault());
		shell.setSize(700, 500);
	}

	@AfterEach
	void tearDown() {
		shell.dispose();
		factory.dispose();
		itemProviders.dispose();
	}

	@SuppressWarnings("unchecked")
	private EObject person(String name) {
		EObject made = EcoreUtil.create(PERSON);
		made.eSet(NAME, name);
		((List<EObject>) town.eGet(PEOPLE)).add(made);
		return made;
	}

	private ModelTable table() {
		ModelTable table = new ModelTable(shell, domain, factory,
				List.of(Column.of(NAME), Column.of(BORN), Column.of(RANK), Column.of(HEIGHT), Column.of(ALIVE), Column.of(MEMBER)));
		table.setInput(town, PEOPLE);
		return table;
	}

	private static List<List<String>> rows(ModelTable table) {
		return Arrays.stream(table.getViewer().getTable().getItems()).map(item -> {
			List<String> texts = new ArrayList<>();
			for (int i = 0; i < table.getColumns().size(); i++) {
				texts.add(item.getText(i));
			}
			return texts;
		}).toList();
	}

	private static void settle() {
		while (Display.getCurrent().readAndDispatch()) {
			// run what waits
		}
	}

	private static <T extends Control> T editor(ModelTable table, Class<T> type) {
		T found = null;
		for (Control child : table.getViewer().getTable().getChildren()) {
			if (type.isInstance(child)) {
				found = type.cast(child);
			}
		}
		return found;
	}

	@Test
	void aTableShowsUnknownValuesEmptyAndAMarkForYes() {
		ModelTable table = table();
		assertEquals(List.of(List.of("Ann", "", "", "0", "\u2013", ""), List.of("Bob", "0", "", "0", "\u2713", "\u2713")),
				rows(table));
		assertEquals(SWT.CENTER, table.getTableColumn(table.getColumns().get(4)).getAlignment());
		assertEquals(SWT.LEFT, table.getTableColumn(table.getColumns().get(1)).getAlignment());
		assertEquals(SWT.RIGHT, Column.of(MEMBER).withAlignment(SWT.RIGHT).alignment(), "code wins");
		Column tall = Column.computed(PERSON, "tall", "Tall", each -> (Integer) each.eGet(HEIGHT) > 0, "height");
		assertEquals("", table.getText(tall, ann));
		ann.eSet(HEIGHT, 2);
		assertEquals("\u2713", table.getText(tall, ann), "a computed yes");
	}

	@Test
	void aTableIsNamedAsItsListOrTheCellThatHasTheFocus() {
		ModelTable table = table();
		Table control = table.getViewer().getTable();
		assertEquals("People", NameCheckTest.name(control));
		table.getViewer().editElement(ann, 0);
		assertEquals("Ann", NameCheckTest.name(control));
		table.getViewer().editElement(ann, 1);
		assertEquals("People", NameCheckTest.name(control), "an unknown value is empty");
		table.getViewer().editElement(bob, 4);
		assertEquals("People: \u2713", NameCheckTest.name(control));
	}

	@Test
	void unknownValuesSortFirst() {
		EObject cy = person("Cy");
		cy.eSet(BORN, -40);
		ModelTable table = table();
		table.sortBy(table.getColumns().get(1));
		assertEquals(List.of("Ann", "Cy", "Bob"), rows(table).stream().map(row -> row.get(0)).toList());
	}

	@Test
	void emptyingACellUnsetsAndTypingZeroSets() {
		ModelTable table = table();
		table.getViewer().editElement(ann, 1);
		Text text = editor(table, Text.class);
		assertEquals("", text.getText());
		text.setText("0");
		text.notifyListeners(SWT.DefaultSelection, new Event());
		settle();
		assertTrue(ann.eIsSet(BORN));
		assertEquals("0", rows(table).get(0).get(1), "the table follows, though the value was 0 before");

		table.getViewer().editElement(ann, 1);
		text = editor(table, Text.class);
		assertEquals("0", text.getText());
		text.setText("");
		text.notifyListeners(SWT.DefaultSelection, new Event());
		settle();
		assertFalse(ann.eIsSet(BORN));
		assertEquals("", rows(table).get(0).get(1));
		domain.getCommandStack().undo();
		assertTrue(ann.eIsSet(BORN));

		int commands = undoable();
		table.getViewer().editElement(bob, 2);
		editor(table, Text.class).notifyListeners(SWT.DefaultSelection, new Event());
		assertFalse(bob.eIsSet(RANK), "opening an unknown value's cell doesn't set its default");
		assertEquals(commands, undoable());
	}

	private int undoable() {
		int count = 0;
		while (domain.getCommandStack().canUndo()) {
			domain.getCommandStack().undo();
			count++;
		}
		for (int i = 0; i < count; i++) {
			domain.getCommandStack().redo();
		}
		return count;
	}

	@Test
	void aYesOrNoThatCanBeUnknownIsPickedFromThree() {
		ModelTable table = table();
		table.getViewer().editElement(bob, 4);
		CCombo combo = editor(table, CCombo.class);
		assertEquals(List.of("", "true", "false"), List.of(combo.getItems()));
		combo.select(0);
		combo.notifyListeners(SWT.Selection, new Event());
		combo.notifyListeners(SWT.DefaultSelection, new Event());
		settle();
		assertFalse(bob.eIsSet(ALIVE));
		assertEquals("\u2013", rows(table).get(1).get(4));
	}

	@Test
	void aFormShowsUnknownValuesEmptyAndACheckBoxNeitherOnNorOff() {
		ObjectForm form = new ObjectForm(ann, domain, List.of(new Page("Person", List.of(BORN, RANK, ALIVE, MEMBER))), factory);
		try {
			ObjectFormControl control = new ObjectFormControl(shell, form);
			Field born = form.getField(BORN);
			Text text = (Text) control.getValueField(born).getControl();
			assertEquals("", text.getText());
			assertNull(born.getValue());
			text.setText("0");
			text.notifyListeners(SWT.DefaultSelection, new Event());
			assertTrue(ann.eIsSet(BORN));
			text.setText("");
			text.notifyListeners(SWT.DefaultSelection, new Event());
			assertFalse(ann.eIsSet(BORN));

			Button alive = (Button) control.getValueField(form.getField(ALIVE)).getControl();
			assertTrue(alive.getGrayed(), "neither on nor off");
			List<Object> values = new ArrayList<>();
			for (int i = 0; i < 3; i++) {
				alive.notifyListeners(SWT.Selection, new Event());
				settle();
				values.add(KnownValues.get(ann, ALIVE));
				assertEquals(values.get(i) == null, alive.getGrayed());
				assertEquals(!Boolean.FALSE.equals(values.get(i)), alive.getSelection());
			}
			assertEquals(Arrays.asList(true, false, null), values);
			assertFalse(((Button) control.getValueField(form.getField(MEMBER)).getControl()).getGrayed());
		} finally {
			form.dispose();
		}
	}

	@Test
	void thePropertySheetShowsUnknownValuesEmpty() {
		IPropertySource source = new ModelPropertySourceProvider(factory, ValueEditors.empty()).getPropertySource(ann);
		Object born = id(source, "Born");
		assertNull(source.getPropertyValue(born));
		source.setPropertyValue(born, 0);
		assertTrue(ann.eIsSet(BORN));
		source.setPropertyValue(born, null);
		assertFalse(ann.eIsSet(BORN));
		domain.getCommandStack().undo();
		assertTrue(ann.eIsSet(BORN));
	}

	private static Object id(IPropertySource source, String name) {
		return Arrays.stream(source.getPropertyDescriptors()).filter(each -> name.equals(each.getDisplayName()))
				.map(IPropertyDescriptor::getId).findFirst().orElseThrow();
	}

	@Test
	void labelsAndConditionsSeeNoValue() {
		LabelTemplate label = LabelTemplate.compile("{name}[, born {born}][, rank {rank}]", PERSON);
		assertEquals("Ann", label.render(ann, String::valueOf));
		assertEquals("Bob, born 0", label.render(bob, String::valueOf));

		assertFalse(Condition.parse(PERSON, "rank").test(ann));
		assertFalse(Condition.parse(PERSON, "alive = false").test(ann), "nobody knows");
		assertTrue(Condition.parse(PERSON, "alive = true").test(bob));
	}
}

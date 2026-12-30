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
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.function.BiFunction;

import org.eclipse.emf.common.command.BasicCommandStack;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EDataType;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EEnumLiteral;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.ecore.util.ExtendedMetaData;
import org.eclipse.emf.edit.domain.AdapterFactoryEditingDomain;
import org.eclipse.emf.edit.provider.IItemPropertyDescriptor;
import org.eclipse.emf.edit.provider.IItemPropertySource;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.eclipse.jface.viewers.CellEditor;
import org.eclipse.jface.viewers.ICellEditorListener;
import org.eclipse.swt.SWT;
import org.eclipse.swt.layout.FillLayout;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Scale;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Spinner;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.TableItem;
import org.eclipse.swt.widgets.Text;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import com.humanfactor.emf.vernacular.edit.init.Initialization;
import com.humanfactor.emf.vernacular.edit.init.ObjectForm;
import com.humanfactor.emf.vernacular.edit.ui.ValueFields.Commit;
import com.humanfactor.emf.vernacular.edit.ui.properties.ModelPropertySourceProvider;
import com.humanfactor.emf.vernacular.edit.ui.properties.ValueCellEditors;
import com.humanfactor.emf.vernacular.edit.ui.ValueFields.ValueField;
import com.humanfactor.emf.vernacular.edit.value.EditedValue;
import com.humanfactor.emf.vernacular.edit.value.ValueEditor;
import com.humanfactor.emf.vernacular.edit.value.ValueEditors;
import com.humanfactor.emf.vernacular.ui.testing.NamedControls;
import com.humanfactor.emf.vernacular.validation.tests.ReadingModel;

@ExtendWith(NamedControls.class)
class ValueFieldsTest {

	private static final EcoreFactory F = EcoreFactory.eINSTANCE;
	private static final EcorePackage E = EcorePackage.eINSTANCE;
	private static final EPackage EVENTS = F.createEPackage();
	private static final EDataType DAY = dataType("Day", LocalDate.class);
	private static final EDataType MOMENT = dataType("Moment", LocalDateTime.class);
	private static final EDataType PERCENT = dataType("Percent", int.class);
	private static final EClass EVENT = F.createEClass();
	private static final EAttribute ON = attribute("on", DAY);
	private static final EAttribute STARTS = attribute("starts", MOMENT);
	private static final EAttribute SEATS = attribute("seats", E.getEInt());
	private static final EAttribute LIMIT = attribute("limit", E.getEIntegerObject());
	private static final EAttribute FULL = attribute("full", PERCENT);
	private static final EDataType LOCATION = dataType("Location", java.net.URI.class);
	private static final EAttribute REPORT = attribute("report", E.getEString());
	private static final EAttribute ARCHIVE = attribute("archive", LOCATION);
	private static final EAttribute SECRET = attribute("secret", E.getEString());
	private static final EEnum DAYS = F.createEEnum();
	private static final EAttribute OPEN = attribute("open", DAYS);

	static {
		EVENTS.setName("events");
		EVENTS.setNsURI("test:fields");
		EVENTS.setNsPrefix("events");
		EVENT.setName("Event");
		DAYS.setName("Days");
		for (String day : List.of("monday", "tuesday", "wednesday")) {
			EEnumLiteral literal = F.createEEnumLiteral();
			literal.setName(day);
			literal.setValue(DAYS.getELiterals().size());
			DAYS.getELiterals().add(literal);
		}
		OPEN.setUpperBound(-1);
		EVENT.getEStructuralFeatures().addAll(List.of(ON, STARTS, SEATS, LIMIT, FULL, REPORT, ARCHIVE, SECRET, OPEN));
		EVENTS.getEClassifiers().addAll(List.of(DAY, MOMENT, PERCENT, LOCATION, DAYS, EVENT));
		ExtendedMetaData.INSTANCE.setMinInclusiveFacet(PERCENT, "0");
		ExtendedMetaData.INSTANCE.setMaxInclusiveFacet(PERCENT, "100");
	}

	private static EDataType dataType(String name, Class<?> instance) {
		EDataType type = F.createEDataType();
		type.setName(name);
		type.setInstanceClass(instance);
		return type;
	}

	private static EAttribute attribute(String name, EClassifier type) {
		EAttribute attribute = F.createEAttribute();
		attribute.setName(name);
		attribute.setEType(type);
		return attribute;
	}

	private final EObject event = EcoreUtil.create(EVENT);
	private final ValueEditors editors = ValueEditors.empty().locale(Locale.US)
			.feature(SEATS, ValueEditor.spinner()).feature(LIMIT, ValueEditor.spinner())
			.feature(FULL, ValueEditor.slider()).feature(REPORT, ValueEditor.file("*.csv"))
			.feature(ARCHIVE, ValueEditor.folder()).feature(SECRET, ValueEditor.password())
			.feature(OPEN, ValueEditor.checklist());
	private final BiFunction<Shell, LocalDate, LocalDate> realPicker = ValueFields.dayPicker;
	private final ValueFields.PathPicker realPathPicker = ValueFields.pathPicker;
	private Shell shell;
	private int changes;

	@BeforeEach
	void setUp() {
		shell = new Shell(Display.getCurrent());
		shell.setLayout(new FillLayout());
	}

	@AfterEach
	void tearDown() {
		ValueFields.dayPicker = realPicker;
		ValueFields.pathPicker = realPathPicker;
		shell.dispose();
	}

	private ValueFields.Binding binding(EStructuralFeature feature) {
		EditedValue editing = editors.edit(event, feature);
		return new ValueFields.Binding() {
			@Override
			public EditedValue getEditing() {
				return editing;
			}

			@Override
			public Object getValue() {
				return event.eGet(feature);
			}

			@Override
			public void setValue(Object value) {
				event.eSet(feature, value);
			}

			@Override
			public String getText() {
				return editing.toText(getValue());
			}

			@Override
			public String setText(String text) {
				try {
					setValue(editing.parse(text, feature.getName()));
					return null;
				} catch (IllegalArgumentException e) {
					return e.getMessage();
				}
			}

			@Override
			public List<Object> getChoices() {
				List<Object> choices = new java.util.ArrayList<>();
				choices.add(null);
				if (feature.getEType() instanceof EEnum eEnum) {
					eEnum.getELiterals().forEach(literal -> choices.add(literal.getInstance()));
				}
				return choices;
			}
		};
	}

	private ValueField field(EStructuralFeature feature, Commit commit) {
		return ValueFields.create(shell, binding(feature), String::valueOf, () -> changes++, commit);
	}

	private static Button pickButton(Control layout) {
		for (Control child : ((Composite) layout).getChildren()) {
			if (child instanceof Button button) {
				return button;
			}
		}
		throw new AssertionError("no button");
	}

	/** The Edit button of a field for a feature map, whose dialog the test drives as the user does. */
	@Test
	void aMixedListIsEditedInItsOneOrder() {
		ReadingModel m = new ReadingModel();
		ReflectiveItemProviderAdapterFactory items = new ReflectiveItemProviderAdapterFactory();
		AdapterFactoryEditingDomain domain = new AdapterFactoryEditingDomain(items, new BasicCommandStack());
		ObjectForm form = ObjectForm.of(m.list, domain, Initialization.empty().form(m.readingList, "items"), items);
		ValueField field = ValueFields.create(shell, InitializationWizard.binding(form.getField(m.items)), form::getText,
				() -> changes++, Commit.ON_LEAVE);
		Text text = assertInstanceOf(Text.class, field.getControl());
		assertEquals("Book Emma, Recording Aida, Book Persuasion", text.getText());
		List<String> shown = new java.util.ArrayList<>();
		shell.getDisplay().asyncExec(() -> {
			Shell dialog = java.util.Arrays.stream(shell.getDisplay().getShells())
					.filter(each -> each.getText().startsWith("Items")).findFirst().orElseThrow();
			try {
				List<Table> tables = all(dialog, Table.class);
				Table values = tables.get(1);
				for (TableItem item : values.getItems()) {
					shown.add(item.getText());
				}
				values.setSelection(1);
				values.notifyListeners(SWT.Selection, new Event());
				press(dialog, "&Up");
				press(dialog, "OK");
			} finally {
				if (!dialog.isDisposed()) {
					dialog.close();
				}
			}
		});
		pickButton(field.getLayoutControl()).notifyListeners(SWT.Selection, new Event());
		assertEquals(List.of("Book Emma (Books)", "Recording Aida", "Book Persuasion (Books)"), shown);
		assertEquals(List.of("recordings Aida", "books Emma", "books Persuasion"), m.contents());
		assertEquals("Recording Aida, Book Emma, Book Persuasion", text.getText());
		assertEquals(1, changes);
		domain.getCommandStack().undo();
		field.refresh();
		assertEquals("Book Emma, Recording Aida, Book Persuasion", text.getText());
		form.dispose();
		items.dispose();
	}

	private static void press(Shell dialog, String button) {
		all(dialog, Button.class).stream().filter(each -> each.getText().equals(button)).findFirst().orElseThrow()
				.notifyListeners(SWT.Selection, new Event());
	}

	private static <T> List<T> all(Composite parent, Class<T> type) {
		List<T> found = new java.util.ArrayList<>();
		for (Control child : parent.getChildren()) {
			if (type.isInstance(child)) {
				found.add(type.cast(child));
			}
			if (child instanceof Composite composite) {
				found.addAll(all(composite, type));
			}
		}
		return found;
	}

	@Test
	void aDateIsTextWithACalendar() {
		ValueField field = field(ON, Commit.ON_LEAVE);
		Text text = assertInstanceOf(Text.class, field.getControl());
		LocalDate[] offered = { LocalDate.MIN };
		ValueFields.dayPicker = (shell, start) -> {
			offered[0] = start;
			return LocalDate.of(2026, 3, 14);
		};
		pickButton(field.getLayoutControl()).notifyListeners(SWT.Selection, new Event());
		assertNull(offered[0], "no value yet: the calendar starts at today");
		assertEquals(LocalDate.of(2026, 3, 14), event.eGet(ON), "a picked day is handed over at once");
		assertEquals(1, changes);
		assertEquals("Mar 14, 2026", text.getText());

		text.setText("");
		text.notifyListeners(SWT.DefaultSelection, new Event());
		assertNull(event.eGet(ON), "empty text is no value");

		ValueFields.dayPicker = (shell, start) -> null;
		pickButton(field.getLayoutControl()).notifyListeners(SWT.Selection, new Event());
		assertNull(event.eGet(ON), "cancelling changes nothing");
	}

	private IItemPropertyDescriptor descriptor(EStructuralFeature feature) {
		IItemPropertySource source = (IItemPropertySource) new ReflectiveItemProviderAdapterFactory().adapt(event,
				IItemPropertySource.class);
		return source.getPropertyDescriptor(event, feature);
	}

	@Test
	void aDateCellHasTheSameCalendar() {
		CellEditor cell = ValueCellEditors.create(shell, editors, event, descriptor(ON));
		Composite composite = assertInstanceOf(Composite.class, cell.getControl());
		Text text = assertInstanceOf(Text.class, composite.getChildren()[0]);
		cell.setValue(LocalDate.of(2026, 1, 2));
		assertEquals("Jan 2, 2026", text.getText());
		text.setText("Feb 3, 2026");
		assertEquals(LocalDate.of(2026, 2, 3), cell.getValue(), "it can still be typed");

		LocalDate[] offered = { null };
		ValueFields.dayPicker = (shell, start) -> {
			offered[0] = start;
			return LocalDate.of(2026, 3, 14);
		};
		Object[] applied = { null };
		cell.addListener(new ICellEditorListener() {
			@Override
			public void applyEditorValue() {
				applied[0] = cell.getValue();
			}

			@Override
			public void cancelEditor() {
			}

			@Override
			public void editorValueChanged(boolean oldValidState, boolean newValidState) {
			}
		});
		cell.activate();
		pickButton(composite).notifyListeners(SWT.Selection, new Event());
		assertEquals(LocalDate.of(2026, 2, 3), offered[0], "the calendar starts at the typed day");
		assertEquals(LocalDate.of(2026, 3, 14), applied[0], "a picked day is applied at once");
	}

	@Test
	void aSpinnerCellKeepsToItsRange() {
		ValueEditors bounded = ValueEditors.empty().feature(FULL, ValueEditor.spinner());
		CellEditor cell = ValueCellEditors.create(shell, bounded, event, descriptor(FULL));
		Spinner spinner = assertInstanceOf(Spinner.class, cell.getControl());
		assertEquals(0, spinner.getMinimum());
		assertEquals(100, spinner.getMaximum());
		cell.setValue(140);
		assertEquals(100, cell.getValue(), "kept within the type's facets");
		spinner.setSelection(42);
		assertEquals(42, cell.getValue());
	}

	@Test
	void pickingADayKeepsTheTime() {
		event.eSet(STARTS, LocalDateTime.of(2026, 1, 2, 18, 30));
		ValueField field = field(STARTS, Commit.EACH_CHANGE);
		LocalDate[] offered = { null };
		ValueFields.dayPicker = (shell, start) -> {
			offered[0] = start;
			return LocalDate.of(2026, 5, 9);
		};
		pickButton(field.getLayoutControl()).notifyListeners(SWT.Selection, new Event());
		assertEquals(LocalDate.of(2026, 1, 2), offered[0]);
		assertEquals(LocalDateTime.of(2026, 5, 9, 18, 30), event.eGet(STARTS));
	}

	@Test
	void aRequiredWholeNumberIsASpinner() {
		ValueField field = field(SEATS, Commit.EACH_CHANGE);
		Spinner spinner = assertInstanceOf(Spinner.class, field.getControl());
		spinner.setSelection(42);
		spinner.notifyListeners(SWT.Modify, new Event());
		assertEquals(42, event.eGet(SEATS));
		event.eSet(SEATS, 7);
		field.refresh();
		assertEquals(7, spinner.getSelection(), "it shows changes made elsewhere");
	}

	@Test
	void anOptionalNumberStaysText() {
		assertInstanceOf(Text.class, field(LIMIT, Commit.EACH_CHANGE).getControl(),
				"a spinner can't show that there is no value");
	}

	@Test
	void aBoundedNumberIsASliderHandedOverOnLeaving() {
		ValueField field = field(FULL, Commit.ON_LEAVE);
		Scale scale = assertInstanceOf(Scale.class, field.getControl());
		assertEquals(100, scale.getMaximum());
		scale.setSelection(60);
		scale.notifyListeners(SWT.Selection, new Event());
		assertEquals(0, event.eGet(FULL), "not handed over while sliding");
		Label shown = (Label) ((Composite) field.getLayoutControl()).getChildren()[1];
		assertEquals("60", shown.getText());
		scale.notifyListeners(SWT.FocusOut, new Event());
		assertEquals(60, event.eGet(FULL));
		assertEquals(1, changes);
	}

	@Test
	void aFileIsPickedWithItsPatterns() {
		event.eSet(REPORT, "/data/old.csv");
		ValueField field = field(REPORT, Commit.ON_LEAVE);
		Text text = assertInstanceOf(Text.class, field.getControl());
		Object[] asked = new Object[3];
		ValueFields.pathPicker = (shell, folder, patterns, start) -> {
			asked[0] = folder;
			asked[1] = patterns;
			asked[2] = start;
			return "/data/new.csv";
		};
		pickButton(field.getLayoutControl()).notifyListeners(SWT.Selection, new Event());
		assertEquals(false, asked[0]);
		assertEquals(List.of("*.csv"), asked[1]);
		assertEquals("/data/old.csv", asked[2], "the chooser starts at the current file");
		assertEquals("/data/new.csv", event.eGet(REPORT), "a picked file is handed over at once");
		assertEquals("/data/new.csv", text.getText());
	}

	@Test
	void aFolderIsStoredAsAUriWhenTheTypeIsOne() {
		ValueField field = field(ARCHIVE, Commit.EACH_CHANGE);
		boolean[] folder = { false };
		ValueFields.pathPicker = (shell, isFolder, patterns, start) -> {
			folder[0] = isFolder;
			return "/backups";
		};
		pickButton(field.getLayoutControl()).notifyListeners(SWT.Selection, new Event());
		assertEquals(true, folder[0]);
		assertEquals(java.nio.file.Path.of("/backups").toUri(), event.eGet(ARCHIVE));
	}

	@Test
	void aPasswordIsMasked() {
		event.eSet(SECRET, "hunter2");
		ValueField field = field(SECRET, Commit.EACH_CHANGE);
		Text text = assertInstanceOf(Text.class, field.getControl());
		assertEquals(SWT.PASSWORD, text.getStyle() & SWT.PASSWORD);
		text.setText("swordfish");
		assertEquals("swordfish", event.eGet(SECRET));
		assertEquals(ModelPropertySourceProvider.ModelPropertyDescriptor.MASK,
				ModelPropertySourceProvider.ModelPropertyDescriptor.formatted(editors, event, SECRET, "swordfish"),
				"labels in the property sheet and tables don't show it");
	}

	@Test
	void aChecklistHasABoxForEachChoice() {
		ValueField field = field(OPEN, Commit.EACH_CHANGE);
		Composite composite = assertInstanceOf(Composite.class, field.getControl());
		Control[] boxes = composite.getChildren();
		assertEquals(3, boxes.length, "no box for 'none'");
		Button tuesday = (Button) boxes[1];
		tuesday.setSelection(true);
		tuesday.notifyListeners(SWT.Selection, new Event());
		assertEquals(List.of(DAYS.getEEnumLiteral("tuesday").getInstance()), event.eGet(OPEN));
		assertEquals(1, changes);
		@SuppressWarnings("unchecked")
		List<Object> open = (List<Object>) event.eGet(OPEN);
		open.add(DAYS.getEEnumLiteral("monday").getInstance());
		field.refresh();
		assertEquals(true, ((Button) boxes[0]).getSelection(), "it shows changes made elsewhere");
	}
}

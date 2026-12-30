/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit.ui.properties;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import org.eclipse.emf.common.command.BasicCommandStack;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.impl.ResourceImpl;
import org.eclipse.emf.edit.domain.AdapterFactoryEditingDomain;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.emf.edit.provider.AdapterFactoryItemDelegator;
import org.eclipse.emf.edit.provider.IItemPropertyDescriptor;
import org.eclipse.emf.edit.provider.ItemPropertyDescriptor;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.eclipse.jface.viewers.LabelProvider;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.jface.viewers.TableViewer;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.TableItem;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import com.humanfactor.emf.vernacular.edit.ui.ControlNames;
import com.humanfactor.emf.vernacular.ui.testing.NamedControls;
import com.humanfactor.emf.vernacular.validation.tests.ReadingModel;
import com.humanfactor.emf.vernacular.validation.tests.TeamModel;
import com.humanfactor.emf.vernacular.edit.value.ValueEditors;

@ExtendWith(NamedControls.class)
class FeatureValuesDialogTest {

	private final TeamModel m = TeamModel.INSTANCE;
	private ReflectiveItemProviderAdapterFactory itemProviders;
	private EditingDomain domain;
	private Shell shell;
	private EObject ann;
	private EObject bob;
	private EObject cy;
	private FeatureValuesDialog dialog;

	@BeforeEach
	void setUp() {
		itemProviders = new ReflectiveItemProviderAdapterFactory();
		domain = new AdapterFactoryEditingDomain(itemProviders, new BasicCommandStack());
		Resource resource = new ResourceImpl(URI.createURI("test:team"));
		domain.getResourceSet().getResources().add(resource);
		EObject team = m.newTeam("Crew");
		ann = m.newPerson("Ann", "Lee", 30);
		bob = m.newPerson("Bob", "Kay", 40);
		cy = m.newPerson("Cy", "Ng", 20);
		m.members(team).addAll(List.of(ann, bob, cy));
		resource.getContents().add(team);
		shell = new Shell(Display.getDefault());
	}

	@AfterEach
	void tearDown() {
		if (dialog != null) {
			dialog.close();
		}
		shell.dispose();
		itemProviders.dispose();
	}

	private IItemPropertyDescriptor descriptor(EObject object, EStructuralFeature feature) {
		for (IItemPropertyDescriptor descriptor : new AdapterFactoryItemDelegator(itemProviders)
				.getPropertyDescriptors(object)) {
			if (descriptor.getFeature(object) == feature) {
				return descriptor;
			}
		}
		throw new AssertionError("No descriptor for " + feature.getName());
	}

	private FeatureValuesDialog open(EObject object, EStructuralFeature feature) {
		dialog = FeatureValuesDialog.forProperty(shell, object, descriptor(object, feature));
		dialog.setBlockOnOpen(false);
		dialog.open();
		return dialog;
	}

	private static List<String> texts(TableViewer viewer) {
		List<String> texts = new ArrayList<>();
		for (TableItem item : viewer.getTable().getItems()) {
			texts.add(item.getText());
		}
		return texts;
	}

	@Test
	void choosesFilteredReferencesOnce() {
		FeatureValuesDialog dialog = open(ann, m.personFriends);
		TableViewer choices = dialog.getChoicesViewer();
		assertEquals(3, choices.getTable().getItemCount());
		dialog.getFilterText().setText("BO");
		assertEquals(1, choices.getTable().getItemCount(), "filtered by any part of the label, in any case");
		choices.setSelection(new StructuredSelection(bob));
		assertTrue(dialog.canAdd());
		dialog.add();
		dialog.getFilterText().setText("");
		choices.setSelection(new StructuredSelection(cy));
		dialog.add();
		assertEquals(List.of(bob, cy), dialog.getValues());
		assertEquals(1, choices.getTable().getItemCount(), "a unique feature's values are not offered again");
		assertEquals(2, texts(dialog.getValuesViewer()).size());
		assertTrue(dialog.canFinish());
	}

	@Test
	void arrangesAndRemovesValues() {
		ann.eSet(m.personFriends, List.of(bob, cy, ann));
		FeatureValuesDialog dialog = open(ann, m.personFriends);
		dialog.getValuesViewer().setSelection(new StructuredSelection(List.of(cy, ann)));
		dialog.move(-1);
		assertEquals(List.of(cy, ann, bob), dialog.getValues(), "moved together, in order");
		dialog.move(-1);
		assertEquals(List.of(cy, ann, bob), dialog.getValues(), "already at the top");
		dialog.getValuesViewer().setSelection(new StructuredSelection(cy));
		dialog.move(1);
		assertEquals(List.of(ann, cy, bob), dialog.getValues());
		dialog.remove();
		assertEquals(List.of(ann, bob), dialog.getValues());
		assertEquals(List.of(cy), dialog.getChoicesViewer().getStructuredSelection().toList(),
				"offered again, and selected");
		assertEquals(List.of(bob, cy, ann), ann.eGet(m.personFriends), "the model is not changed");
	}

	@Test
	void checksTypedValuesAndBounds() {
		FeatureValuesDialog dialog = open(ann, m.personScores);
		assertNull(dialog.getChoicesViewer());
		assertFalse(dialog.canFinish(), "scores needs a value");
		assertEquals("Scores needs at least 1 value.", dialog.getErrorMessage());
		dialog.getValueText().setText("ten");
		assertFalse(dialog.canAdd());
		assertEquals("'ten' is not a valid int.", dialog.getErrorMessage());
		for (String score : List.of("10", "20", "30")) {
			dialog.getValueText().setText(score);
			assertTrue(dialog.canAdd(), score);
			dialog.add();
		}
		assertEquals(List.of(10, 20, 30), dialog.getValues());
		assertEquals("", dialog.getValueText().getText(), "cleared for the next value");
		dialog.getValueText().setText("40");
		assertFalse(dialog.canAdd(), "three at most");
		assertTrue(dialog.getMessage().contains("as many values as it can hold (3)"), dialog.getMessage());
		assertTrue(dialog.canFinish());
		dialog.getValueText().setText("");
		dialog.getValuesViewer().setSelection(new StructuredSelection(20));
		dialog.remove();
		assertEquals("20", dialog.getValueText().getText(), "a removed value is put back to correct");
		dialog.getValueText().setText("10");
		assertEquals("'10' is already a value.", dialog.getErrorMessage());
	}

	@Test
	void typedValuesNeedADataType() {
		assertThrows(IllegalArgumentException.class, () -> new FeatureValuesDialog(shell,
				FeatureValuesDialog.labelProvider(descriptor(ann, m.personFriends).getLabelProvider(ann)), ann,
				m.personFriends, "Friends", List.of(), null));
	}

	@Test
	void multiValuedPropertiesAreEditedInTheDialog() {
		ValueEditors editors = ValueEditors.fromAnnotations();
		assertInstanceOf(FeatureValuesCellEditor.class,
				ValueCellEditors.create(shell, editors, ann, descriptor(ann, m.personFriends)));
		assertInstanceOf(FeatureValuesCellEditor.class,
				ValueCellEditors.create(shell, editors, ann, descriptor(ann, m.personScores)));
		EObject team = ann.eContainer();
		IItemPropertyDescriptor members = new ItemPropertyDescriptor(itemProviders, "Members", "", m.teamMembers);
		assertTrue(members.canSetProperty(team));
		assertNull(ValueCellEditors.create(shell, editors, team, members), "containment lists are edited in the tree");
	}

	@Test
	void theCellReturnsTheValuesOnOk() {
		TestCell cell = new TestCell(shell, ann, d -> {
			d.getChoicesViewer().setSelection(new StructuredSelection(bob));
			d.add();
		});
		assertEquals(List.of(bob), cell.openDialog());
		assertNull(new TestCell(shell, ann, null).openDialog(), "nothing on Cancel");
	}

	/** A cell whose dialog runs a script, then presses OK, or Cancel without one. */
	private final class TestCell extends FeatureValuesCellEditor {
		TestCell(Shell parent, EObject object, Consumer<FeatureValuesDialog> script) {
			super(parent, FeatureValuesDialog.labelProvider(descriptor(object, m.personFriends).getLabelProvider(object)),
					shell -> new FeatureValuesDialog(shell,
							FeatureValuesDialog.labelProvider(
									descriptor(object, m.personFriends).getLabelProvider(object)),
							object, m.personFriends, "Friends", List.of(), List.of(ann, bob, cy)) {
						@Override
						public int open() {
							setBlockOnOpen(false);
							super.open();
							if (script == null) {
								cancelPressed();
							} else {
								script.accept(this);
								okPressed();
							}
							return getReturnCode();
						}
					});
			ControlNames.setAll(getControl(), "Friends");
		}

		Object openDialog() {
			return openDialogBox((Control) shell);
		}
	}

	private FeatureValuesDialog openMixed(ReadingModel r) {
		Map<EStructuralFeature, List<Object>> choices = new LinkedHashMap<>();
		choices.put(r.books, List.of(r.emma, r.persuasion, r.ulysses));
		choices.put(r.recordings, List.of(r.aida, r.tosca));
		choices.put(r.extras, List.of(r.emma, r.persuasion, r.ulysses));
		dialog = FeatureValuesDialog.forLists(shell, new LabelProvider() {
			@Override
			public String getText(Object element) {
				return String.valueOf(((EObject) element).eGet(((EObject) element).eClass().getEStructuralFeature("title")));
			}
		}, null, r.items, "Items", new ArrayList<>(r.map()), choices);
		dialog.setBlockOnOpen(false);
		dialog.open();
		return dialog;
	}

	private void choose(Object... chosen) {
		dialog.getChoicesViewer().setSelection(new StructuredSelection(chosen));
		dialog.add();
	}

	@Test
	void aMixedListIsOrderedAcrossItsLists() {
		ReadingModel r = new ReadingModel();
		FeatureValuesDialog dialog = openMixed(r);
		assertEquals(List.of("Emma (Books)", "Aida", "Persuasion (Books)"), texts(dialog.getValuesViewer()),
				"a book could be in two lists, a recording in one");
		dialog.getValuesViewer().setSelection(new StructuredSelection(ReadingModel.entry(r.recordings, r.aida)));
		dialog.move(-1);
		assertEquals(List.of("Aida", "Emma (Books)", "Persuasion (Books)"), texts(dialog.getValuesViewer()));
		dialog.setListChooser((value, lists) -> {
			throw new AssertionError("only one list fits");
		});
		choose(r.tosca);
		assertEquals(List.of("Aida", "Tosca", "Emma (Books)", "Persuasion (Books)"), texts(dialog.getValuesViewer()),
				"added after the selected value");
		assertFalse(texts(dialog.getChoicesViewer()).contains("Tosca"), "no list takes it twice");
		assertEquals(List.of("books Emma", "recordings Aida", "books Persuasion"), r.contents(), "not set until OK");
		dialog.okPressed();
		assertEquals(ReadingModel.entry(r.recordings, r.aida), dialog.getResult().get(0));
	}

	@Test
	void aValueThatFitsSeveralListsAsksWhich() {
		ReadingModel r = new ReadingModel();
		FeatureValuesDialog dialog = openMixed(r);
		List<Object> asked = new ArrayList<>();
		dialog.setListChooser((value, lists) -> {
			asked.add(value);
			asked.addAll(lists);
			return null;
		});
		choose(r.ulysses);
		assertEquals(List.of(r.ulysses, r.books, r.extras), asked);
		assertEquals(3, dialog.getValues().size(), "nothing is added if no list is picked");
		dialog.setListChooser((value, lists) -> r.extras);
		choose(r.ulysses);
		assertTrue(texts(dialog.getValuesViewer()).contains("Ulysses (Extras)"));
		dialog.setListChooser((value, lists) -> {
			throw new AssertionError("extras is full, so only books fits");
		});
		choose(r.ulysses);
		assertTrue(texts(dialog.getValuesViewer()).contains("Ulysses (Books)"));
	}

	@Test
	void eachListsBoundsAreKept() {
		ReadingModel r = new ReadingModel();
		FeatureValuesDialog dialog = openMixed(r);
		dialog.getValuesViewer().setSelection(new StructuredSelection(
				List.of(ReadingModel.entry(r.books, r.emma), ReadingModel.entry(r.books, r.persuasion))));
		dialog.remove();
		assertEquals("Books needs at least 1 value.", dialog.getErrorMessage());
		assertFalse(dialog.canFinish());
		assertEquals(List.of(r.emma, r.persuasion), dialog.getChoicesViewer().getStructuredSelection().toList(),
				"offered again, and selected");
	}

	@Test
	void cancelledDialogsReturnNothing() {
		FeatureValuesDialog dialog = open(ann, m.personFriends);
		dialog.close();
		assertNull(dialog.getResult());
	}
}

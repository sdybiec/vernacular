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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.eclipse.emf.common.command.BasicCommandStack;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.edit.domain.AdapterFactoryEditingDomain;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.edit.PresentationAdapterFactory;
import com.humanfactor.emf.vernacular.edit.VernacularEditingDomain;
import com.humanfactor.emf.vernacular.edit.delete.DeletionPlan;
import com.humanfactor.emf.vernacular.edit.delete.DeletionRules;
import com.humanfactor.emf.vernacular.edit.delete.DeletionRules.Action;
import com.humanfactor.emf.vernacular.edit.delete.SafeDeleteCommand;
import com.humanfactor.emf.vernacular.edit.ui.SafeDeleteAction.Confirmation;
import com.humanfactor.emf.vernacular.ui.testing.NamedControls;
import com.humanfactor.emf.vernacular.validation.tests.LibraryModel;

@ExtendWith(NamedControls.class)
class SafeDeleteUiTest {

	private final LibraryModel m = LibraryModel.INSTANCE;
	private ReflectiveItemProviderAdapterFactory itemProviders;
	private PresentationAdapterFactory factory;
	private DeletionRules rules;
	private VernacularEditingDomain domain;
	private Shell shell;
	private EObject library;
	private EObject herbert;
	private EObject dune;
	private EObject emma;

	/** Records the plans it is asked about, and answers as told. */
	private final class RecordingAction extends SafeDeleteAction {
		final List<DeletionPlan> asked = new ArrayList<>();
		boolean answer;

		RecordingAction(org.eclipse.emf.edit.domain.EditingDomain domain) {
			super(domain);
		}

		@Override
		protected boolean ask(DeletionPlan plan) {
			asked.add(plan);
			return answer && plan.isAllowed();
		}
	}

	@BeforeEach
	void setUp() {
		itemProviders = new ReflectiveItemProviderAdapterFactory();
		factory = new PresentationAdapterFactory(itemProviders,
				Presentation.empty().label(m.book, "{title}").label(m.writer, "{name}"));
		rules = DeletionRules.clearAll();
		domain = new VernacularEditingDomain(factory, new BasicCommandStack(), rules);
		shell = new Shell(Display.getCurrent());
		library = m.newLibrary("City");
		herbert = m.newWriter("Frank Herbert");
		dune = m.newBook("Dune");
		emma = m.newBook("Emma");
		m.writers(library).add(herbert);
		m.books(library).addAll(List.of(dune, emma));
		dune.eSet(m.bookAuthor, herbert);
	}

	@AfterEach
	void tearDown() {
		shell.dispose();
		factory.dispose();
		itemProviders.dispose();
	}

	private RecordingAction action(Object... selection) {
		RecordingAction action = new RecordingAction(domain);
		action.selectionChanged(new StructuredSelection(selection));
		return action;
	}

	private String text(Object object) {
		return new org.eclipse.emf.edit.provider.AdapterFactoryItemDelegator(factory).getText(object);
	}

	// --- the action

	@Test
	void asksWhenOtherObjectsChange() {
		RecordingAction action = action(herbert);
		assertTrue(action.isEnabled());
		action.run();
		assertEquals(1, action.asked.size());
		assertTrue(m.writers(library).contains(herbert), "the user said no");
		assertSame(herbert, dune.eGet(m.bookAuthor));

		action.answer = true;
		action.run();
		assertFalse(m.writers(library).contains(herbert));
		assertNull(dune.eGet(m.bookAuthor));
		domain.getCommandStack().undo();
		assertSame(herbert, dune.eGet(m.bookAuthor));
	}

	@Test
	void deletesWithoutAskingWhenOnlyTheSelectionGoes() {
		RecordingAction action = action(emma);
		action.run();
		assertTrue(action.asked.isEmpty());
		assertEquals(List.of(dune), m.books(library));
	}

	@Test
	void confirmationCanBeAlwaysOrNever() {
		RecordingAction always = action(emma);
		always.setConfirmation(Confirmation.ALWAYS);
		always.run();
		assertEquals(1, always.asked.size());
		assertTrue(m.books(library).contains(emma));

		RecordingAction never = action(herbert);
		never.setConfirmation(Confirmation.NEVER);
		never.run();
		assertTrue(never.asked.isEmpty());
		assertNull(dune.eGet(m.bookAuthor));
	}

	@Test
	void aRefusedDeletionIsExplainedNotDisabled() {
		rules.onDelete(m.bookAuthor, Action.RESTRICT);
		RecordingAction action = action(herbert);
		assertTrue(action.isEnabled(), "enabled so it can say why");
		action.answer = true;
		action.run();
		assertEquals(1, action.asked.size());
		assertFalse(action.asked.get(0).isAllowed());
		assertTrue(m.writers(library).contains(herbert));
	}

	@Test
	void disabledWithoutModelObjects() {
		assertFalse(action("text").isEnabled());
		assertFalse(action().isEnabled());
	}

	@Test
	void worksWithAnyEditingDomain() {
		AdapterFactoryEditingDomain plain = new AdapterFactoryEditingDomain(factory, new BasicCommandStack());
		SafeDeleteAction action = new SafeDeleteAction(plain);
		action.selectionChanged(new StructuredSelection(herbert));
		assertTrue(action.createCommand(List.of(herbert)) instanceof SafeDeleteCommand);
		assertEquals("Frank Herbert", action.label(herbert), "labels from the domain's adapter factory");
	}

	// --- the dialog

	@Test
	void dialogListsWhatTheDeletionDoes() {
		DeletionPlan plan = DeletionPlan.create(List.of(herbert), rules, null);
		DeletionDialog dialog = new DeletionDialog(shell, plan, this::text);
		dialog.setBlockOnOpen(false);
		dialog.open();
		try {
			assertEquals(List.of("Delete Frank Herbert.", "Clear the Author of Dune (was Frank Herbert)."),
					Arrays.asList(dialog.getEffectList().getItems()));
			assertEquals("Deleting Frank Herbert also changes other objects. This can be undone.",
					dialog.getMessage());
			assertEquals(java.util.Set.of("&Delete", "Cancel"), new java.util.HashSet<>(buttons(dialog.getShell())),
					"in the platform's order");
		} finally {
			dialog.close();
		}
	}

	@Test
	void dialogExplainsARefusal() {
		rules.onDelete(m.bookAuthor, Action.RESTRICT);
		DeletionPlan plan = DeletionPlan.create(List.of(herbert), rules, null);
		DeletionDialog dialog = new DeletionDialog(shell, plan, this::text);
		dialog.setBlockOnOpen(false);
		dialog.open();
		try {
			assertEquals("Cannot Delete", dialog.getShell().getText());
			assertEquals("Frank Herbert cannot be deleted while other objects refer to it:", dialog.getMessage());
			assertEquals("Cannot delete Frank Herbert: the Author of Dune refers to it.",
					dialog.getEffectList().getItem(0));
			assertEquals(List.of("OK"), buttons(dialog.getShell()));
		} finally {
			dialog.close();
		}
	}

	private static List<String> buttons(Control control) {
		List<String> labels = new ArrayList<>();
		if (control instanceof Button button && (button.getStyle() & org.eclipse.swt.SWT.PUSH) != 0) {
			labels.add(button.getText());
		}
		if (control instanceof org.eclipse.swt.widgets.Composite composite) {
			for (Control child : composite.getChildren()) {
				labels.addAll(buttons(child));
			}
		}
		return labels;
	}
}

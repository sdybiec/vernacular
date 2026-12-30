/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.app.ui.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.core.runtime.preferences.InstanceScope;
import org.eclipse.jface.preference.IPreferenceNode;
import org.eclipse.jface.preference.PreferenceManager;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Combo;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Text;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import com.humanfactor.emf.vernacular.app.ui.PreferencePages;
import com.humanfactor.emf.vernacular.edit.preference.Preference;
import com.humanfactor.emf.vernacular.edit.preference.PreferenceType;
import com.humanfactor.emf.vernacular.edit.preference.Preferences;
import com.humanfactor.emf.vernacular.ui.testing.NamedControls;

/** Preference pages built from declared preferences, and the workbench store. */
@ExtendWith(NamedControls.class)
class PreferencePagesTest {

	private static final String QUALIFIER = "com.humanfactor.emf.vernacular.app.ui.tests.preferences";
	private final Preferences preferences = Preferences.getDefault();
	private Shell shell;

	@BeforeEach
	void setUp() {
		preferences.setStore(Preferences.memory());
		preferences.declare(Preference.of("showPages", PreferenceType.BOOLEAN, "true"));
		preferences.declare(Preference.of("pageLimit", PreferenceType.INTEGER, "300"));
		preferences.declare(Preference.choice("currency", List.of("EUR", "USD")).inCategory("Money"));
		shell = new Shell(Display.getDefault());
	}

	@AfterEach
	void tearDown() throws Exception {
		shell.dispose();
		for (Preference preference : List.copyOf(preferences.getDeclared())) {
			preferences.undeclare(preference.name());
		}
		preferences.setStore(Preferences.memory());
		InstanceScope.INSTANCE.getNode(QUALIFIER).removeNode();
	}

	private static <T extends Control> List<T> find(Control control, Class<T> type) {
		List<T> found = new ArrayList<>();
		if (type.isInstance(control)) {
			found.add(type.cast(control));
		}
		if (control instanceof Composite composite) {
			for (Control child : composite.getChildren()) {
				found.addAll(find(child, type));
			}
		}
		return found;
	}

	@Test
	void pagesFollowCategories() {
		PreferenceManager manager = new PreferenceManager();
		assertTrue(PreferencePages.addTo(manager, "Librarian"));
		IPreferenceNode[] roots = manager.getRootSubNodes();
		assertEquals(1, roots.length);
		assertEquals("Librarian", roots[0].getLabelText());
		assertEquals(List.of("Money"), List.of(roots[0].getSubNodes()).stream().map(IPreferenceNode::getLabelText).toList());

		for (Preference preference : List.copyOf(preferences.getDeclared())) {
			preferences.undeclare(preference.name());
		}
		assertFalse(PreferencePages.addTo(new PreferenceManager(), "Librarian"), "no pages without preferences");
	}

	@Test
	void aPageEditsItsPreferences() {
		PreferencePages.Page page = new PreferencePages.Page("Librarian", null);
		assertEquals(List.of("showPages", "pageLimit"), page.getPreferences().stream().map(Preference::name).toList());
		page.createControl(shell);
		Button check = find(page.getControl(), Button.class).get(0);
		Text limit = find(page.getControl(), Text.class).get(0);
		assertTrue(check.getSelection());
		assertEquals("300", limit.getText());

		limit.setText("lots");
		assertFalse(page.isValid(), "not a whole number");
		limit.setText("500");
		assertTrue(page.isValid());
		check.setSelection(false);
		assertTrue(page.performOk());
		assertFalse(preferences.getBoolean("showPages"));
		assertEquals(500, preferences.getInteger("pageLimit"));
	}

	@Test
	void aChoiceIsADropDown() {
		PreferencePages.Page page = new PreferencePages.Page("Money", "Money");
		page.createControl(shell);
		Combo combo = find(page.getControl(), Combo.class).get(0);
		assertEquals(List.of("EUR", "USD"), List.of(combo.getItems()));
		assertEquals("EUR", combo.getText());
		combo.select(1);
		page.performOk();
		assertEquals("USD", preferences.getString("currency"));
	}

	@Test
	void theWorkbenchStoreKeepsValues() {
		PreferencePages.useWorkbenchStore(QUALIFIER);
		preferences.set("pageLimit", 42);
		assertEquals("42", InstanceScope.INSTANCE.getNode(QUALIFIER).get("pageLimit", null));
		preferences.set("pageLimit", 300);
		assertEquals(null, InstanceScope.INSTANCE.getNode(QUALIFIER).get("pageLimit", null));
		InstanceScope.INSTANCE.getNode(QUALIFIER).put("showPages", "false");
		assertFalse(preferences.getBoolean("showPages"));
	}
}

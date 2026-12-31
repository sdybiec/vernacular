/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.app.ui;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.eclipse.core.runtime.preferences.IEclipsePreferences;
import org.eclipse.core.runtime.preferences.InstanceScope;
import org.eclipse.jface.layout.GridDataFactory;
import org.eclipse.jface.layout.GridLayoutFactory;
import org.eclipse.jface.preference.PreferenceManager;
import org.eclipse.jface.preference.PreferenceNode;
import org.eclipse.jface.preference.PreferencePage;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Combo;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Text;
import org.osgi.service.prefs.BackingStoreException;
import com.humanfactor.emf.vernacular.app.ui.messages.Messages;
import com.humanfactor.emf.vernacular.edit.preference.Preference;
import com.humanfactor.emf.vernacular.edit.preference.Preferences;

/**
 * The application's preference pages, built from the declared
 * {@linkplain Preferences preferences}: one page for those without a category,
 * named after the application, and one beneath it for each category. Values
 * are kept in the workbench's instance preferences, so they last between
 * sessions.
 */
public final class PreferencePages {

	private PreferencePages() {
	}

	/**
	 * Keeps the application's preference values in the workbench's instance
	 * preferences, under a qualifier such as the application's bundle name.
	 */
	public static void useWorkbenchStore(String qualifier) {
		IEclipsePreferences node = InstanceScope.INSTANCE.getNode(qualifier);
		Preferences.getDefault().setStore(new Preferences.Store() {
			@Override
			public String get(String name) {
				return node.get(name, null);
			}

			@Override
			public void put(String name, String value) {
				if (value == null) {
					node.remove(name);
				} else {
					node.put(name, value);
				}
				try {
					node.flush();
				} catch (BackingStoreException e) {
					// The value stays for this session.
				}
			}
		});
	}

	/**
	 * Adds the pages to a preference manager, such as the workbench's; adds
	 * nothing if there is nothing to choose: no preference is declared, and the
	 * application has no {@linkplain ThemeChoice themes}.
	 *
	 * @return whether pages were added
	 */
	public static boolean addTo(PreferenceManager manager, String applicationName) {
		List<Preference> declared = Preferences.getDefault().getDeclared();
		if (!areAny()) {
			return false;
		}
		Set<String> categories = new LinkedHashSet<>();
		declared.stream().map(Preference::category).filter(Objects::nonNull).forEach(categories::add);
		PreferenceNode main = new PreferenceNode("com.humanfactor.emf.vernacular.preferences", new Page(applicationName, null));
		manager.addToRoot(main);
		for (String category : categories) {
			main.add(new PreferenceNode("com.humanfactor.emf.vernacular.preferences." + category, new Page(category, category)));
		}
		return true;
	}

	/** Whether there are preferences for the user to set. */
	static boolean areAny() {
		return !Preferences.getDefault().getDeclared().isEmpty() || ThemeChoice.isOffered();
	}

	/** One page: the declared preferences of one category, or of none. */
	public static final class Page extends PreferencePage {

		private final String category;
		private final Map<Preference, Control> controls = new HashMap<>();
		private Combo theme;

		public Page(String title, String category) {
			super(title);
			this.category = category;
		}

		/** The preferences on this page. */
		public List<Preference> getPreferences() {
			List<Preference> shown = new ArrayList<>();
			for (Preference preference : Preferences.getDefault().getDeclared()) {
				if (Objects.equals(category, preference.category())) {
					shown.add(preference);
				}
			}
			return shown;
		}

		@Override
		protected Control createContents(Composite parent) {
			Composite area = new Composite(parent, SWT.NONE);
			GridLayoutFactory.fillDefaults().numColumns(2).applyTo(area);
			if (category == null && ThemeChoice.isOffered()) {
				new Label(area, SWT.NONE).setText(Messages.PreferencePages_theme);
				theme = new Combo(area, SWT.READ_ONLY | SWT.DROP_DOWN);
				for (ThemeChoice choice : ThemeChoice.values()) {
					theme.add(choice.getLabel());
				}
				theme.select(ThemeChoice.get().ordinal());
			}
			for (Preference preference : getPreferences()) {
				Object value = Preferences.getDefault().get(preference.name());
				switch (preference.type()) {
				case BOOLEAN -> {
					Button check = new Button(area, SWT.CHECK);
					check.setText(preference.label());
					check.setSelection(Boolean.TRUE.equals(value));
					GridDataFactory.fillDefaults().span(2, 1).applyTo(check);
					controls.put(preference, check);
				}
				case CHOICE -> {
					new Label(area, SWT.NONE).setText(preference.label() + ":");
					Combo combo = new Combo(area, SWT.READ_ONLY | SWT.DROP_DOWN);
					preference.choices().forEach(combo::add);
					combo.select(preference.choices().indexOf(value));
					controls.put(preference, combo);
				}
				default -> {
					new Label(area, SWT.NONE).setText(preference.label() + ":");
					Text text = new Text(area, SWT.BORDER);
					text.setText(String.valueOf(value));
					GridDataFactory.fillDefaults().grab(true, false).applyTo(text);
					text.addModifyListener(e -> validate());
					controls.put(preference, text);
				}
				}
			}
			if (controls.isEmpty() && theme == null) {
				new Label(area, SWT.NONE).setText(Messages.PreferencePages_thereAreNoPreferencesHere);
			}
			return area;
		}

		/** Whether each value typed fits its preference; says which doesn't. */
		private void validate() {
			for (Map.Entry<Preference, Control> entry : controls.entrySet()) {
				Preference preference = entry.getKey();
				try {
					preference.type().parse(preference.name(), text(entry.getValue()), preference.choices());
				} catch (IllegalArgumentException e) {
					setErrorMessage(preference.label() + ": " + e.getMessage());
					setValid(false);
					return;
				}
			}
			setErrorMessage(null);
			setValid(true);
		}

		private static String text(Control control) {
			if (control instanceof Button check) {
				return String.valueOf(check.getSelection());
			}
			if (control instanceof Combo combo) {
				return combo.getText();
			}
			return ((Text) control).getText();
		}

		@Override
		protected void performDefaults() {
			if (theme != null) {
				theme.select(ThemeChoice.SYSTEM.ordinal());
			}
			for (Map.Entry<Preference, Control> entry : controls.entrySet()) {
				Object value = entry.getKey().getDefault();
				Control control = entry.getValue();
				if (control instanceof Button check) {
					check.setSelection(Boolean.TRUE.equals(value));
				} else if (control instanceof Combo combo) {
					combo.select(entry.getKey().choices().indexOf(value));
				} else {
					((Text) control).setText(String.valueOf(value));
				}
			}
			super.performDefaults();
		}

		@Override
		public boolean performOk() {
			if (theme != null) {
				ThemeChoice.values()[theme.getSelectionIndex()].choose();
			}
			for (Map.Entry<Preference, Control> entry : controls.entrySet()) {
				Preferences.getDefault().set(entry.getKey().name(), text(entry.getValue()));
			}
			return true;
		}
	}
}

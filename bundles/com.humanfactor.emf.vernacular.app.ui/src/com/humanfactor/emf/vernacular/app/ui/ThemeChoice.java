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

import java.util.Arrays;
import java.util.List;

import org.eclipse.core.runtime.IConfigurationElement;
import org.eclipse.core.runtime.Platform;
import org.eclipse.core.runtime.preferences.IEclipsePreferences;
import org.eclipse.core.runtime.preferences.InstanceScope;
import org.eclipse.e4.ui.css.swt.theme.IThemeEngine;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Display;
import org.eclipse.ui.PlatformUI;
import org.osgi.service.prefs.BackingStoreException;

import com.humanfactor.emf.vernacular.app.ui.messages.Messages;

/**
 * The themes a user chooses from in the preferences of an application that has
 * Eclipse's: the light one, the dark one, or whichever the system uses. Eclipse
 * itself keeps the choice, and has the theme in place before the first window
 * opens.
 */
public enum ThemeChoice {

	SYSTEM(Messages.ThemeChoice_system, null), LIGHT(Messages.ThemeChoice_light, "org.eclipse.e4.ui.css.theme.e4_default"),
	DARK(Messages.ThemeChoice_dark, "org.eclipse.e4.ui.css.theme.e4_dark");

	/** Where Eclipse's theme engine is declared, and keeps the theme chosen. */
	private static final String THEMES = "org.eclipse.e4.ui.css.swt.theme";
	private static final String CHOSEN = "themeid";

	private final String label;
	private final String theme;

	ThemeChoice(String label, String theme) {
		this.label = label;
		this.theme = theme;
	}

	/** The choice's name, for the user. */
	public String getLabel() {
		return label;
	}

	/**
	 * Whether there is a choice: the application has Eclipse's light and dark
	 * themes, and is started with a theme (its product's {@code cssTheme}).
	 */
	public static boolean isOffered() {
		String started = startedWith();
		if (started == null || started.equals("none")) {
			return false;
		}
		List<String> themes = Arrays.stream(Platform.getExtensionRegistry().getConfigurationElementsFor(THEMES))
				.filter(element -> element.getName().equals("theme")).map(ThemeChoice::id).toList();
		return themes.contains(LIGHT.theme) && themes.contains(DARK.theme);
	}

	private static String id(IConfigurationElement theme) {
		return theme.getAttribute("id");
	}

	private static String startedWith() {
		List<String> arguments = List.of(Platform.getApplicationArgs());
		int at = arguments.indexOf("-cssTheme");
		if (at >= 0 && at + 1 < arguments.size()) {
			return arguments.get(at + 1);
		}
		return Platform.getProduct() == null ? null : Platform.getProduct().getProperty("cssTheme");
	}

	/** What the user has chosen; the system's theme until then. */
	public static ThemeChoice get() {
		String chosen = kept().get(CHOSEN, null);
		return chosen == null ? SYSTEM : chosen.contains("dark") ? DARK : LIGHT;
	}

	/** Shows the application in this theme from now on. */
	public void choose() {
		IThemeEngine engine = engine();
		if (engine == null || get() == this) {
			return;
		}
		if (this != SYSTEM) {
			engine.setTheme(theme, true);
			return;
		}
		kept().remove(CHOSEN);
		try {
			kept().flush();
		} catch (BackingStoreException e) {
			// The choice stays for this session.
		}
		engine.restore(LIGHT.theme); // the dark one where the system is dark
	}

	/** Has the application follow the system from light to dark and back while it runs, unless the user chose a theme. */
	static void followSystem(Display display) {
		boolean[] dark = { Display.isSystemDarkTheme() };
		display.addListener(SWT.Settings, event -> {
			boolean now = Display.isSystemDarkTheme();
			IThemeEngine engine = engine();
			if (now != dark[0] && engine != null && get() == SYSTEM) {
				engine.restore(LIGHT.theme);
			}
			dark[0] = now;
		});
	}

	private static IThemeEngine engine() {
		return isOffered() && PlatformUI.isWorkbenchRunning() ? PlatformUI.getWorkbench().getService(IThemeEngine.class) : null;
	}

	private static IEclipsePreferences kept() {
		return InstanceScope.INSTANCE.getNode(THEMES);
	}
}

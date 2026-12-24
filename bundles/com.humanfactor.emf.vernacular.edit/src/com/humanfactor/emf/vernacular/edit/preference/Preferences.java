/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit.preference;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

import org.eclipse.emf.ecore.EClass;

import com.humanfactor.emf.vernacular.expression.Condition;

/**
 * The application's preferences: their declarations, from Vernacular model
 * files or code, and their values, kept in a {@link Store}.
 * <p>
 * Conditions read a preference as {@code $name}, as in {@code not lost or
 * $showLost}, and label templates as {@code {$currency}}. Views that show them
 * refresh when a preference changes. There is one set of preferences for the
 * application, {@link #getDefault()}; the application's UI keeps its values in
 * the workbench's preferences.
 *
 * <pre>
 * Preferences.getDefault().declare(Preference.of("showLost", PreferenceType.BOOLEAN, "false"));
 * boolean show = Preferences.getDefault().getBoolean("showLost");
 * </pre>
 */
public final class Preferences {

	/** Where values are kept, as text; a value not stored is the default. */
	public interface Store {

		/** The stored text, or {@code null}. */
		String get(String name);

		/** Stores text, or removes it if {@code null}. */
		void put(String name, String value);
	}

	private static final Preferences DEFAULT = new Preferences();

	private final Map<String, Preference> declared = new LinkedHashMap<>();
	private final List<Consumer<String>> listeners = new CopyOnWriteArrayList<>();
	private Store store = memory();

	/** The application's preferences. */
	public static Preferences getDefault() {
		return DEFAULT;
	}

	/**
	 * Reads a condition on objects of a class, which can read the
	 * {@linkplain #getDefault() application's preferences} as {@code $name}.
	 *
	 * @throws IllegalArgumentException with a message naming the problem
	 */
	public static Condition condition(EClass eClass, String text) {
		return Condition.parse(eClass, text, DEFAULT::get);
	}

	/** A store that keeps values in memory only. */
	public static Store memory() {
		Map<String, String> values = new ConcurrentHashMap<>();
		return new Store() {
			@Override
			public String get(String name) {
				return values.get(name);
			}

			@Override
			public void put(String name, String value) {
				if (value == null) {
					values.remove(name);
				} else {
					values.put(name, value);
				}
			}
		};
	}

	/**
	 * Declares a preference, replacing one of the same name. If its value
	 * changes as a result, listeners hear of it.
	 */
	public synchronized Preferences declare(Preference preference) {
		Object before = declared.containsKey(preference.name()) ? get(preference.name()) : null;
		declared.put(preference.name(), preference);
		if (before != null && !before.equals(get(preference.name()))) {
			fire(preference.name());
		}
		return this;
	}

	/** Removes a declaration, as when the files declaring it are unloaded. */
	public synchronized void undeclare(String name) {
		declared.remove(name);
	}

	/** The declared preferences, in the order they were declared. */
	public synchronized List<Preference> getDeclared() {
		return List.copyOf(declared.values());
	}

	/** A declared preference, or {@code null}. */
	public synchronized Preference getPreference(String name) {
		return declared.get(name);
	}

	/**
	 * Where values are kept from now on; listeners hear of every preference
	 * whose value differs there.
	 */
	public void setStore(Store newStore) {
		Map<String, Object> before = new LinkedHashMap<>();
		List<String> changed = new ArrayList<>();
		synchronized (this) {
			declared.keySet().forEach(name -> before.put(name, get(name)));
			store = Objects.requireNonNull(newStore, "store");
			before.forEach((name, value) -> {
				if (!value.equals(get(name))) {
					changed.add(name);
				}
			});
		}
		changed.forEach(this::fire);
	}

	/**
	 * The current value: stored, or else the default; {@code null} if the
	 * preference is not declared. A stored value that no longer fits the
	 * declaration counts as unset.
	 */
	public synchronized Object get(String name) {
		Preference preference = declared.get(name);
		if (preference == null) {
			return null;
		}
		String text = store.get(name);
		if (text != null) {
			try {
				return preference.type().parse(name, text, preference.choices());
			} catch (IllegalArgumentException e) {
				// A value stored for an earlier declaration.
			}
		}
		return preference.getDefault();
	}

	public boolean getBoolean(String name) {
		return Boolean.TRUE.equals(get(name));
	}

	public int getInteger(String name) {
		return get(name) instanceof Integer value ? value : 0;
	}

	public String getString(String name) {
		Object value = get(name);
		return value == null ? null : String.valueOf(value);
	}

	/**
	 * Sets a value, given as text or typed, and tells listeners if it changed.
	 *
	 * @throws IllegalArgumentException if the preference is not declared or
	 *                                  the value doesn't fit it
	 */
	public void set(String name, Object value) {
		boolean changed;
		synchronized (this) {
			Preference preference = declared.get(name);
			if (preference == null) {
				throw new IllegalArgumentException("There is no preference '" + name + "'");
			}
			String text = String.valueOf(value);
			Object typed = preference.type().parse(name, text, preference.choices());
			Object before = get(name);
			store.put(name, typed.equals(preference.getDefault()) ? null : String.valueOf(typed));
			changed = !before.equals(typed);
		}
		if (changed) {
			fire(name);
		}
	}

	/** Sets a preference back to its default. */
	public void reset(String name) {
		Preference preference = getPreference(name);
		if (preference != null) {
			set(name, preference.defaultValue());
		}
	}

	/** Hears the name of each preference whose value changes. */
	public void addListener(Consumer<String> listener) {
		listeners.add(listener);
	}

	public void removeListener(Consumer<String> listener) {
		listeners.remove(listener);
	}

	private void fire(String name) {
		for (Consumer<String> listener : listeners) {
			listener.accept(name);
		}
	}
}

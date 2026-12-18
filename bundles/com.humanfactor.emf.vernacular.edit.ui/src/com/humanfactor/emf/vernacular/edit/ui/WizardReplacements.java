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

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.WeakHashMap;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.jface.wizard.IWizard;
import org.eclipse.jface.wizard.IWizardPage;
import com.humanfactor.emf.vernacular.edit.init.Initialization;
import com.humanfactor.emf.vernacular.edit.init.InitializationForm;
import com.humanfactor.emf.vernacular.edit.init.InitializationForm.FormPage;

/**
 * Replaces, with SWT code, what a layout can't express: the whole wizard for
 * new objects of a class, or one of its pages by its title. Replacements work
 * on the same {@link InitializationForm}, so the class's initializer still
 * checks the form and creates the object on Finish. Subclasses use their
 * superclasses' replacements unless they have their own.
 *
 * <pre>
 * WizardReplacements.of(initialization)
 *         .page(BOOK, "Details", (form, page) -&gt; new BookDetailsPage(form))
 *         .wizard(WRITER, (form, title) -&gt; new WriterWizard(form, title));
 * </pre>
 */
public final class WizardReplacements {

	/** Makes the wizard for a form in place of {@link InitializationWizard}. */
	@FunctionalInterface
	public interface WizardFactory {
		IWizard create(InitializationForm form, String windowTitle);
	}

	/** Makes a page in place of the fields of one of a form's pages. */
	@FunctionalInterface
	public interface PageFactory {
		IWizardPage create(InitializationForm form, FormPage page);
	}

	private static final Map<Initialization, WizardReplacements> ALL = new WeakHashMap<>();

	private final Map<EClass, WizardFactory> wizards = new HashMap<>();
	private final Map<EClass, Map<String, PageFactory>> pages = new HashMap<>();

	private WizardReplacements() {
	}

	/** The replacements used with an initialization, made empty the first time. */
	public static synchronized WizardReplacements of(Initialization initialization) {
		return ALL.computeIfAbsent(Objects.requireNonNull(initialization), key -> new WizardReplacements());
	}

	/**
	 * Replaces the whole wizard for new objects of a class and its
	 * subclasses. It opens even if the class has no pages.
	 */
	public WizardReplacements wizard(EClass eClass, WizardFactory factory) {
		wizards.put(Objects.requireNonNull(eClass), Objects.requireNonNull(factory));
		return this;
	}

	/** Replaces the page with a title in the wizard for a class and its subclasses. */
	public WizardReplacements page(EClass eClass, String title, PageFactory factory) {
		pages.computeIfAbsent(Objects.requireNonNull(eClass), key -> new HashMap<>())
				.put(Objects.requireNonNull(title), Objects.requireNonNull(factory));
		return this;
	}

	/** The wizard replacing a class's: its own, or its nearest superclass's; {@code null} if none. */
	public WizardFactory getWizard(EClass eClass) {
		for (EClass each : lineage(eClass)) {
			WizardFactory factory = wizards.get(each);
			if (factory != null) {
				return factory;
			}
		}
		return null;
	}

	/** The page replacing one with a title: its class's, or its nearest superclass's; {@code null} if none. */
	public PageFactory getPage(EClass eClass, String title) {
		for (EClass each : lineage(eClass)) {
			PageFactory factory = pages.getOrDefault(each, Map.of()).get(title);
			if (factory != null) {
				return factory;
			}
		}
		return null;
	}

	/** Makes the wizard for a form: its replacement, or an {@link InitializationWizard} using these pages. */
	public IWizard createWizard(InitializationForm form, String windowTitle) {
		WizardFactory factory = getWizard(form.getObject().eClass());
		return factory != null ? factory.create(form, windowTitle)
				: new InitializationWizard(form, windowTitle, this);
	}

	/** The class, then its superclasses nearest first. */
	private static List<EClass> lineage(EClass eClass) {
		List<EClass> supertypes = eClass.getEAllSuperTypes();
		ArrayList<EClass> classes = new ArrayList<>(supertypes.size() + 1);
		classes.add(eClass);
		for (int i = supertypes.size() - 1; i >= 0; i--) {
			classes.add(supertypes.get(i));
		}
		return classes;
	}
}

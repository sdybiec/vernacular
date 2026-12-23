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

import java.util.List;
import java.util.function.Predicate;

import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.common.notify.AdapterFactory;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.edit.domain.AdapterFactoryEditingDomain;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.jface.window.Window;
import org.eclipse.jface.wizard.WizardDialog;
import org.eclipse.swt.widgets.Display;
import com.humanfactor.emf.vernacular.edit.DisplayNames;
import com.humanfactor.emf.vernacular.edit.init.Initialization;
import com.humanfactor.emf.vernacular.edit.init.Initialization.Page;
import com.humanfactor.emf.vernacular.edit.init.Creation;
import com.humanfactor.emf.vernacular.edit.init.CreationCommand;
import com.humanfactor.emf.vernacular.edit.init.InitializationForm;
import com.humanfactor.emf.vernacular.edit.init.Initializer;
import com.humanfactor.emf.vernacular.edit.value.ValueEditors;

/** What the New Child and New Sibling actions share. */
final class NewObjects {

	private NewObjects() {
	}

	/**
	 * Prepares a new object with its class's initializer, lets the user fill
	 * it in if its class has wizard pages, its own or from its features'
	 * categories, or a replacement wizard, and returns the command to run:
	 * the given one, or with an initializer one that also creates or changes
	 * related objects. Returns {@code null} if the user cancelled.
	 *
	 * @param anchor where the object goes: its parent, or its sibling
	 */
	static Command initialize(EObject child, Object anchor, Command command, Initialization initialization,
			EditingDomain domain, Predicate<InitializationForm> initialize) {
		if (child == null || command == null || !command.canExecute()) {
			return command;
		}
		Initializer initializer = initialization.getInitializer(child.eClass());
		Creation creation = new Creation(child, anchor, domain);
		if (initializer != null) {
			initializer.prepare(creation);
		}
		AdapterFactory adapterFactory = domain instanceof AdapterFactoryEditingDomain adapterDomain
				? adapterDomain.getAdapterFactory()
				: null;
		List<Page> pages = initialization.getPages(child, adapterFactory);
		if (!pages.isEmpty() || WizardReplacements.of(initialization).getWizard(child.eClass()) != null) {
			InitializationForm form = new InitializationForm(child, anchor, pages, adapterFactory);
			form.setValueEditors(ValueEditors.of(domain));
			form.setInitializer(initializer, creation);
			if (!initialize.test(form)) {
				form.revert();
				return null;
			}
		}
		return initializer == null ? command : new CreationCommand(command, initializer, creation);
	}

	/**
	 * Opens the wizard for a form, an {@link InitializationWizard} unless the
	 * initialization's {@link WizardReplacements} replace it; returns whether
	 * the user chose Finish.
	 */
	static boolean openWizard(InitializationForm form, Initialization initialization) {
		String title = "New " + DisplayNames.name(form.getObject().eClass());
		Display display = Display.getCurrent();
		WizardDialog dialog = new WizardDialog(display == null ? null : display.getActiveShell(),
				WizardReplacements.of(initialization).createWizard(form, title));
		return dialog.open() == Window.OK;
	}
}

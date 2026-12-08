/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.vernacular.edit.ui;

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
import org.vernacular.edit.Presentation;
import org.vernacular.edit.init.Initialization;
import org.vernacular.edit.init.Initialization.Page;
import org.vernacular.edit.init.InitializationForm;

/** What the New Child and New Sibling actions share. */
final class NewObjects {

	private NewObjects() {
	}

	/**
	 * Lets the user fill in a new object if its class has wizard pages.
	 * Returns whether to go ahead and create it.
	 *
	 * @param anchor where the object goes: its parent, or its sibling
	 */
	static boolean initialize(EObject child, Object anchor, Command command, Initialization initialization,
			EditingDomain domain, Predicate<InitializationForm> initialize) {
		List<Page> pages = child == null || command == null || !command.canExecute() ? List.of()
				: initialization.getPages(child.eClass());
		if (pages.isEmpty()) {
			return true;
		}
		AdapterFactory adapterFactory = domain instanceof AdapterFactoryEditingDomain adapterDomain
				? adapterDomain.getAdapterFactory()
				: null;
		InitializationForm form = new InitializationForm(child, anchor, pages, adapterFactory);
		if (initialize.test(form)) {
			return true;
		}
		form.revert();
		return false;
	}

	/** Opens an {@link InitializationWizard} for a form; returns whether the user chose Finish. */
	static boolean openWizard(InitializationForm form) {
		String title = "New " + Presentation.humanize(form.getObject().eClass().getName());
		Display display = Display.getCurrent();
		WizardDialog dialog = new WizardDialog(display == null ? null : display.getActiveShell(),
				new InitializationWizard(form, title));
		return dialog.open() == Window.OK;
	}
}

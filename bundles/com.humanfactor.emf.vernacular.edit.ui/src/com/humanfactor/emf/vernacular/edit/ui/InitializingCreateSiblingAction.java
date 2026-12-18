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

import java.util.Collection;

import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.edit.command.CommandParameter;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.emf.edit.ui.action.CreateSiblingAction;
import org.eclipse.jface.viewers.ISelection;
import org.eclipse.ui.IWorkbenchPart;
import com.humanfactor.emf.vernacular.edit.init.Initialization;
import com.humanfactor.emf.vernacular.edit.init.InitializationForm;

/**
 * EMF's New Sibling action, which first lets the user fill in the new object,
 * as {@link InitializingCreateChildAction} does.
 */
public class InitializingCreateSiblingAction extends CreateSiblingAction {

	private Initialization initialization;
	// Set by createActionCommand, which the superclass constructor calls: no initializer.
	private Object sibling;

	public InitializingCreateSiblingAction(IWorkbenchPart part, ISelection selection, Object descriptor,
			Initialization initialization) {
		super(part, selection, descriptor);
		this.initialization = initialization;
	}

	public InitializingCreateSiblingAction(EditingDomain domain, ISelection selection, Object descriptor,
			Initialization initialization) {
		super(domain, selection, descriptor);
		this.initialization = initialization;
	}

	@Override
	protected Command createActionCommand(EditingDomain editingDomain, Collection<?> collection) {
		sibling = collection.size() == 1 ? collection.iterator().next() : null;
		return super.createActionCommand(editingDomain, collection);
	}

	/** The new object, if the descriptor makes one. */
	public EObject getChild() {
		return descriptor instanceof CommandParameter parameter && parameter.getValue() instanceof EObject child
				? child
				: null;
	}

	@Override
	public void run() {
		Command toRun = NewObjects.initialize(getChild(), sibling, command, initialization, editingDomain,
				this::initialize);
		if (toRun != null) {
			command = toRun;
			super.run();
		}
	}

	/** Lets the user fill in the form; see {@link InitializingCreateChildAction#initialize}. */
	protected boolean initialize(InitializationForm form) {
		return NewObjects.openWizard(form, initialization);
	}
}

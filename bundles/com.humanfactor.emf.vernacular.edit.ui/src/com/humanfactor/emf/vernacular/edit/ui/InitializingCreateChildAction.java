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
import java.util.Collection;
import java.util.List;
import java.util.function.Consumer;

import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.edit.command.CommandParameter;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.emf.edit.ui.action.CreateChildAction;
import org.eclipse.jface.action.IAction;
import org.eclipse.jface.viewers.ISelection;
import org.eclipse.ui.IWorkbenchPart;
import com.humanfactor.emf.vernacular.edit.init.Initialization;
import com.humanfactor.emf.vernacular.edit.init.InitializationForm;

/**
 * EMF's New Child action, which first lets the user fill in the new object
 * in an {@link InitializationWizard} when its class has wizard pages. Cancel
 * creates nothing; Finish creates the object with its values, as one
 * undoable command.
 * <p>
 * In an EMF-generated action bar contributor:
 *
 * <pre>
 * protected Collection&lt;IAction&gt; generateCreateChildActions(Collection&lt;?&gt; descriptors, ISelection selection) {
 *     return InitializingCreateChildAction.createActions(activeEditorPart, descriptors, selection,
 *             Initialization.fromAnnotations());
 * }
 * </pre>
 */
public class InitializingCreateChildAction extends CreateChildAction {

	private Initialization initialization;
	private Consumer<Collection<?>> selector;
	// Set by createActionCommand, which the superclass constructor calls: no initializer.
	private Object parent;

	public InitializingCreateChildAction(IWorkbenchPart part, ISelection selection, Object descriptor,
			Initialization initialization) {
		super(part, selection, descriptor);
		this.initialization = initialization;
	}

	public InitializingCreateChildAction(EditingDomain domain, ISelection selection, Object descriptor,
			Initialization initialization) {
		super(domain, selection, descriptor);
		this.initialization = initialization;
	}

	/** Makes one action per new child descriptor, as EMF's contributors do. */
	public static Collection<IAction> createActions(IWorkbenchPart part, Collection<?> descriptors,
			ISelection selection, Initialization initialization) {
		List<IAction> actions = new ArrayList<>();
		if (descriptors != null) {
			for (Object descriptor : descriptors) {
				actions.add(new InitializingCreateChildAction(part, selection, descriptor, initialization));
			}
		}
		return actions;
	}

	@Override
	protected Command createActionCommand(EditingDomain editingDomain, Collection<?> collection) {
		parent = collection.size() == 1 ? collection.iterator().next() : null;
		return super.createActionCommand(editingDomain, collection);
	}

	/** The new object, if the descriptor makes one. */
	public EObject getChild() {
		return descriptor instanceof CommandParameter parameter && parameter.getValue() instanceof EObject child
				? child
				: null;
	}

	/** Sets what selects the new object once it is made. */
	void setSelector(Consumer<Collection<?>> selector) {
		this.selector = selector;
	}

	@Override
	public void run() {
		Command toRun = NewObjects.initialize(getChild(), parent, NewObjects.ownerOf(parent), descriptor, command,
				initialization, editingDomain, this::initialize);
		if (toRun != null) {
			command = toRun;
			super.run();
			if (selector != null && getChild() != null) {
				selector.accept(List.of(getChild()));
			}
		}
	}

	/**
	 * Lets the user fill in the form, and returns whether to create the object.
	 * Opens an {@link InitializationWizard}, or the one that
	 * {@link WizardReplacements} put in its place; override to fill it in another
	 * way.
	 */
	protected boolean initialize(InitializationForm form) {
		return NewObjects.openWizard(form, initialization);
	}

}

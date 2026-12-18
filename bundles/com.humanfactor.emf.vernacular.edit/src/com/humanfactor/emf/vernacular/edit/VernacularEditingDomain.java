/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit;

import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.common.command.CommandStack;
import org.eclipse.emf.common.notify.AdapterFactory;
import org.eclipse.emf.ecore.resource.ResourceSet;
import org.eclipse.emf.edit.command.CommandParameter;
import org.eclipse.emf.edit.domain.AdapterFactoryEditingDomain;
import com.humanfactor.emf.vernacular.edit.delete.DeletionRules;

/**
 * An editing domain for models shown with a {@link PresentationAdapterFactory},
 * whose commands {@link VernacularCommands} makes: safe deletion with the
 * domain's {@link DeletionRules}, group and partition nodes taken as their
 * values, the {@link Interaction}'s drop, copy and paste policies, and command
 * names for Undo and Redo.
 */
public class VernacularEditingDomain extends AdapterFactoryEditingDomain implements VernacularDomain {

	private final VernacularCommands commands;

	public VernacularEditingDomain(AdapterFactory adapterFactory, CommandStack commandStack,
			DeletionRules deletionRules) {
		super(adapterFactory, commandStack);
		this.commands = new VernacularCommands(deletionRules);
	}

	public VernacularEditingDomain(AdapterFactory adapterFactory, CommandStack commandStack,
			ResourceSet resourceSet, DeletionRules deletionRules) {
		super(adapterFactory, commandStack, resourceSet);
		this.commands = new VernacularCommands(deletionRules);
	}

	@Override
	public VernacularCommands getCommands() {
		return commands;
	}

	public DeletionRules getDeletionRules() {
		return commands.getDeletionRules();
	}

	/** Sets the drop, copy and paste policies; by default {@link Interaction#fromAnnotations()}. */
	public void setInteraction(Interaction interaction) {
		commands.setInteraction(interaction);
	}

	public Interaction getInteraction() {
		return commands.getInteraction();
	}

	@Override
	public Command createCommand(Class<? extends Command> commandClass, CommandParameter commandParameter) {
		return commands.createCommand(this, commandClass, commandParameter, super::createCommand);
	}
}

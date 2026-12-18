/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.validation.edit;

import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.common.command.CompoundCommand;
import org.eclipse.emf.common.command.UnexecutableCommand;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.edit.command.AddCommand;
import org.eclipse.emf.edit.command.DeleteCommand;
import org.eclipse.emf.edit.command.RemoveCommand;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.edit.domain.EditingDomain;
import com.humanfactor.emf.vernacular.edit.access.ModelAccess;
import com.humanfactor.emf.vernacular.validation.fix.Fix;
import com.humanfactor.emf.vernacular.validation.fix.ModelChanges;

/**
 * Turns {@link Fix}es into EMF commands, so applying a fix is one step on the
 * editing domain's command stack and can be undone.
 */
public final class FixCommands {

	private FixCommands() {
	}

	/**
	 * Creates the command for a fix. The command's label is the fix's label. A
	 * fix that makes no change, or a change the domain refuses (for example on
	 * a read-only resource), gives a command that cannot execute.
	 */
	public static Command create(EditingDomain domain, Fix fix) {
		CompoundCommand command = new CompoundCommand(CompoundCommand.LAST_COMMAND_ALL, fix.getLabel(),
				fix.getLabel());
		fix.apply(new CommandChanges(domain, command));
		return command.isEmpty() ? UnexecutableCommand.INSTANCE : command;
	}

	/**
	 * Applies a fix as one change that can be undone, through the domain's
	 * {@link ModelAccess}.
	 *
	 * @return whether the fix could be applied
	 */
	public static boolean execute(EditingDomain domain, Fix fix) {
		return ModelAccess.of(domain).execute(create(domain, fix));
	}

	private record CommandChanges(EditingDomain domain, CompoundCommand command) implements ModelChanges {

		@Override
		public void set(EObject object, EStructuralFeature feature, Object value) {
			command.append(SetCommand.create(domain, object, feature, value));
		}

		@Override
		public void unset(EObject object, EStructuralFeature feature) {
			command.append(SetCommand.create(domain, object, feature, SetCommand.UNSET_VALUE));
		}

		@Override
		public void add(EObject owner, EStructuralFeature feature, Object value) {
			command.append(AddCommand.create(domain, owner, feature, value));
		}

		@Override
		public void remove(EObject owner, EStructuralFeature feature, Object value) {
			command.append(RemoveCommand.create(domain, owner, feature, value));
		}

		@Override
		public void delete(EObject object) {
			command.append(DeleteCommand.create(domain, object));
		}
	}
}

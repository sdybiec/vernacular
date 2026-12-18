/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit.init;

import java.util.Collection;
import java.util.Objects;

import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.common.command.CompoundCommand;

/**
 * Creates a new object and then its related objects, as one undoable
 * command: the command that adds the object, followed by what its
 * {@link Initializer} relates once the object is in the model. Undo reverses
 * both. Its label and affected objects are those of the command that adds
 * the object, so the new object is what an editor selects.
 */
public class CreationCommand extends CompoundCommand {

	private final Command create;
	private final Initializer initializer;
	private final Creation creation;

	public CreationCommand(Command create, Initializer initializer, Creation creation) {
		super(0, create.getLabel(), create.getDescription());
		this.create = Objects.requireNonNull(create);
		this.initializer = Objects.requireNonNull(initializer);
		this.creation = Objects.requireNonNull(creation);
	}

	@Override
	protected boolean prepare() {
		return create.canExecute();
	}

	@Override
	public void execute() {
		appendAndExecute(create);
		Command related = initializer.relate(creation);
		if (related != null) {
			if (related.canExecute()) {
				appendAndExecute(related);
			} else {
				related.dispose();
			}
		}
	}

	@Override
	public Collection<?> getResult() {
		return create.getResult();
	}

	@Override
	public Collection<?> getAffectedObjects() {
		return create.getAffectedObjects();
	}
}

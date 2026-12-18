/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit.behavior;

import org.eclipse.emf.common.command.BasicCommandStack;
import org.eclipse.emf.common.command.Command;

/**
 * EMF's basic command stack, telling {@link Reactions} when it executes,
 * undoes and redoes a command, for an editing domain that isn't a model
 * document's.
 */
public class ReactiveCommandStack extends BasicCommandStack {

	private Reactions reactions;

	/** Sets the reactions to tell, or {@code null} for none. */
	public void setReactions(Reactions reactions) {
		this.reactions = reactions;
	}

	@Override
	public void execute(Command command) {
		Reactions told = reactions;
		if (told == null) {
			super.execute(command);
			return;
		}
		told.started(Reactions.Kind.EXECUTE, command);
		boolean done = false;
		try {
			super.execute(command);
			done = getMostRecentCommand() == command && getUndoCommand() == command;
		} finally {
			told.ended(Reactions.Kind.EXECUTE, command, done);
		}
	}

	@Override
	public void undo() {
		Reactions told = reactions;
		Command command = getUndoCommand();
		if (told == null || command == null) {
			super.undo();
			return;
		}
		told.started(Reactions.Kind.UNDO, command);
		try {
			super.undo();
		} finally {
			told.ended(Reactions.Kind.UNDO, command, getRedoCommand() == command);
		}
	}

	@Override
	public void redo() {
		Reactions told = reactions;
		Command command = getRedoCommand();
		if (told == null || command == null) {
			super.redo();
			return;
		}
		told.started(Reactions.Kind.REDO, command);
		try {
			super.redo();
		} finally {
			told.ended(Reactions.Kind.REDO, command, getUndoCommand() == command);
		}
	}
}

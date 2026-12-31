/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.app.report;

import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.stream.Collectors;

import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.common.command.CommandWrapper;
import org.eclipse.emf.common.command.CompoundCommand;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.edit.command.AddCommand;
import org.eclipse.emf.edit.command.MoveCommand;
import org.eclipse.emf.edit.command.RemoveCommand;
import org.eclipse.emf.edit.command.SetCommand;
import com.humanfactor.emf.bindery.core.EDocumentCommandStack;
import com.humanfactor.emf.vernacular.app.DocumentListener;
import com.humanfactor.emf.vernacular.app.ModelDocument;

/**
 * Tells what is done to a document, for a problem report. Commands are named
 * by their type and the feature they change, such as {@code Set Book.title}:
 * never with a value, a label or a file's name.
 */
public final class DocumentActivity {

	/** How many parts of a compound command are named. */
	private static final int MOST_PARTS = 3;
	private static final int DEEPEST = 5;

	private final Consumer<String> notes;

	private final EDocumentCommandStack.ExecutionListener commands = new EDocumentCommandStack.ExecutionListener() {
		@Override
		public void started(EDocumentCommandStack stack, EDocumentCommandStack.Execution execution, Command command) {
			add(name(execution, command));
		}

		@Override
		public void failed(EDocumentCommandStack stack, EDocumentCommandStack.Execution execution, Command command,
				Exception exception) {
			add(name(execution, command) + " failed: " + exception.getClass().getName());
		}
	};

	private final DocumentListener documents = new DocumentListener() {
		@Override
		public void opened(ModelDocument document) {
			add("Opened a model");
			listen(document);
		}

		@Override
		public void saved(ModelDocument document) {
			add("Saved");
		}

		@Override
		public void committed(ModelDocument document) {
			add("Committed");
		}

		@Override
		public void branchChanged(ModelDocument document, String branch) {
			add("Switched to another branch");
		}

		@Override
		public void closed(ModelDocument document) {
			add("Closed the model");
		}

		@Override
		public void changedByOthers(ModelDocument document) {
			add("Others' changes arrived");
		}
	};

	/** @param notes told what is done, on the thread that does it */
	public DocumentActivity(Consumer<String> notes) {
		this.notes = Objects.requireNonNull(notes, "notes");
	}

	private void add(String what) {
		notes.accept(what);
	}

	/** Notes what is done to a document from now on. */
	public void watch(ModelDocument document) {
		document.addListener(documents);
		if (document.isOpen()) {
			listen(document);
		}
	}

	/** Stops noting what is done to a document. */
	public void unwatch(ModelDocument document) {
		document.removeListener(documents);
		if (document.isOpen()) {
			document.getEDocument().getCommandStack().removeExecutionListener(commands);
		}
	}

	private void listen(ModelDocument document) {
		EDocumentCommandStack stack = document.getEDocument().getCommandStack();
		stack.removeExecutionListener(commands);
		stack.addExecutionListener(commands);
	}

	private static String name(EDocumentCommandStack.Execution execution, Command command) {
		String what;
		try {
			what = describe(command, 0);
		} catch (RuntimeException e) {
			// A command may not be able to say yet what it changes.
			what = simpleName(command);
		}
		return switch (execution) {
		case EXECUTE -> what;
		case UNDO -> "Undo " + what;
		case REDO -> "Redo " + what;
		};
	}

	/** What a command does, by type and feature, without a value. */
	static String describe(Command command, int depth) {
		if (command instanceof SetCommand set) {
			return "Set " + feature(set.getOwner(), set.getFeature());
		}
		if (command instanceof AddCommand add) {
			return "Add to " + feature(add.getOwner(), add.getFeature());
		}
		if (command instanceof RemoveCommand remove) {
			return "Remove from " + feature(remove.getOwner(), remove.getFeature());
		}
		if (command instanceof MoveCommand move) {
			return "Move in " + feature(move.getOwner(), move.getFeature());
		}
		if (depth < DEEPEST && command instanceof CompoundCommand compound) {
			List<Command> parts = compound.getCommandList();
			if (parts.size() == 1 && compound.getClass() == CompoundCommand.class) {
				return describe(parts.get(0), depth + 1);
			}
			String named = parts.stream().limit(MOST_PARTS).map(part -> describe(part, depth + 1))
					.collect(Collectors.joining(", "));
			String more = parts.size() > MOST_PARTS ? ", and " + (parts.size() - MOST_PARTS) + " more" : "";
			return parts.isEmpty() ? simpleName(command) : simpleName(command) + " (" + named + more + ")";
		}
		if (depth < DEEPEST && command instanceof CommandWrapper wrapper && wrapper.getCommand() != null) {
			String wrapped = describe(wrapper.getCommand(), depth + 1);
			return command.getClass() == CommandWrapper.class ? wrapped : simpleName(command) + " (" + wrapped + ")";
		}
		return simpleName(command);
	}

	private static String simpleName(Command command) {
		if (command == null) {
			return "a command";
		}
		// An anonymous command is named after the class that makes it.
		String name = command.getClass().getName();
		return name.substring(name.lastIndexOf('.') + 1);
	}

	private static String feature(EObject owner, EStructuralFeature feature) {
		return (owner == null ? "?" : owner.eClass().getName()) + "." + (feature == null ? "?" : feature.getName());
	}
}

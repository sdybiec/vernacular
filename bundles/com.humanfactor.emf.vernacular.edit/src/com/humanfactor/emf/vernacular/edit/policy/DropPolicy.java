/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit.policy;

import java.util.List;
import java.util.Objects;

import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.common.command.UnexecutableCommand;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.edit.command.DragAndDropFeedback;
import org.eclipse.emf.edit.domain.EditingDomain;

/**
 * Decides what dropping objects on an object of a class does: whether the
 * drop is allowed, whether it moves, copies or links, and the one command it
 * runs. Returning {@code null} leaves the drop to the item providers.
 */
@FunctionalInterface
public interface DropPolicy {

	/**
	 * What a drop would do.
	 *
	 * @return the drop, {@link Drop#refuse()}, or {@code null} for the item
	 *         providers' own drop
	 */
	Drop drop(Request request);

	/**
	 * A drop being considered.
	 *
	 * @param domain     the editing domain
	 * @param target     the object dropped on, or the owner of the group node
	 *                   dropped on
	 * @param reference  the group node's reference, or {@code null} when
	 *                   dropped on the object itself
	 * @param objects    the dropped objects
	 * @param location   where in the target's row, from 0 (top) to 1 (bottom)
	 * @param operations the operations the drag source allows, as
	 *                   {@link DragAndDropFeedback} bits
	 * @param operation  the operation the user asked for
	 */
	record Request(EditingDomain domain, EObject target, EReference reference, List<EObject> objects,
			float location, int operations, int operation) {

		public Request {
			objects = List.copyOf(objects);
		}

		/** Whether the drag source allows an operation. */
		public boolean allows(int anOperation) {
			return (operations & anOperation) != 0;
		}
	}

	/**
	 * What a drop does: its operation, shown to the user while dragging, and
	 * its command.
	 */
	record Drop(int operation, Command command) {

		public Drop {
			Objects.requireNonNull(command, "command");
		}

		/** Moves the objects with a command. */
		public static Drop move(Command command) {
			return new Drop(DragAndDropFeedback.DROP_MOVE, command);
		}

		/** Copies the objects with a command. */
		public static Drop copy(Command command) {
			return new Drop(DragAndDropFeedback.DROP_COPY, command);
		}

		/** Links to the objects with a command. */
		public static Drop link(Command command) {
			return new Drop(DragAndDropFeedback.DROP_LINK, command);
		}

		/** Refuses the drop. */
		public static Drop refuse() {
			return new Drop(DragAndDropFeedback.DROP_NONE, UnexecutableCommand.INSTANCE);
		}
	}
}

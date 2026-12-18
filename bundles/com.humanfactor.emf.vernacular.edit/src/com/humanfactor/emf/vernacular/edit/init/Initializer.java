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

import java.util.List;

import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.ecore.EStructuralFeature;

/**
 * Code that provisions new objects of a class, independent of any user
 * interface: it prepares the object, checks the wizard's form as a whole,
 * and on Finish creates or changes related objects in the same undoable
 * command as the new object.
 *
 * <p>
 * Register one with {@link Initialization#initializer}. It applies to the
 * class and its subclasses, whether or not they have wizard pages: New
 * without a wizard prepares the object and adds the related changes too.
 */
public interface Initializer {

	/**
	 * A problem with the form as a whole.
	 *
	 * @param feature the field it belongs beside, or {@code null} for the form
	 * @param message what is wrong, for the user
	 */
	record Problem(EStructuralFeature feature, String message) {
	}

	/**
	 * Prepares the new object before the user fills it in, after its
	 * behavior's initial values are set. Changes here are not commands: the
	 * object is not in the model yet.
	 */
	default void prepare(Creation creation) {
	}

	/**
	 * Checks the values together, for what no single field can say: for
	 * example, that an end comes after a start. Called as the user types;
	 * Finish waits until it returns no problems.
	 */
	default List<Problem> check(Creation creation) {
		return List.of();
	}

	/**
	 * The command that creates or changes related objects, run once the new
	 * object is in the model, in the same undoable command; {@code null} for
	 * none. A command that cannot run is left out.
	 */
	default Command relate(Creation creation) {
		return null;
	}
}

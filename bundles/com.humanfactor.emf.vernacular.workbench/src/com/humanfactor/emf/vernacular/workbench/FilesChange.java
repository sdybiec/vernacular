/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.workbench;

import java.util.Collection;
import java.util.List;
import java.util.function.Supplier;

import org.eclipse.emf.edit.command.ChangeCommand;

import com.humanfactor.emf.vernacular.workbench.design.Application;

/** One undoable change to an application's files, with what it was about as its result. */
class FilesChange<T> extends ChangeCommand {

	private final Supplier<T> change;
	private T result;

	FilesChange(Application application, String text, Supplier<T> change) {
		super(List.copyOf(ApplicationIcons.filesOf(application)));
		this.change = change;
		setLabel(text);
	}

	@Override
	protected void doExecute() {
		result = change.get();
	}

	/** What the change was about, or {@code null}. */
	T about() {
		return result;
	}

	@Override
	public Collection<?> getResult() {
		return result == null ? List.of() : List.of(result);
	}

	@Override
	public Collection<?> getAffectedObjects() {
		return List.of();
	}
}

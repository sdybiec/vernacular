/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit.access;

import java.util.function.Supplier;

import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.edit.domain.EditingDomain;
import com.humanfactor.emf.vernacular.expression.dependency.ChangeBatches;

/**
 * Changes the model as an EMF editor does: commands are executed on the
 * domain's command stack, and other changes are made directly, as one batch.
 * Reading needs nothing.
 */
public final class CommandStackAccess implements ModelAccess {

	private final EditingDomain domain;

	public CommandStackAccess(EditingDomain domain) {
		this.domain = domain;
	}

	@Override
	public boolean execute(Command command) {
		if (!command.canExecute()) {
			command.dispose();
			return false;
		}
		domain.getCommandStack().execute(command);
		return true;
	}

	@Override
	public void change(Runnable change) {
		if (domain.getResourceSet() == null) {
			change.run();
			return;
		}
		ChangeBatches.of(domain.getResourceSet()).run(change);
	}

	@Override
	public <T> T read(Supplier<T> reader) {
		return reader.get();
	}
}

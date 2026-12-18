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
import org.eclipse.emf.common.notify.Adapter;
import org.eclipse.emf.edit.domain.EditingDomain;

/**
 * How Vernacular's own code changes and reads the model of an editing domain.
 * <p>
 * Actions, table cells and validation fixes change the model through this
 * rather than through the command stack, so an application can change how
 * changes are made in one place. The usual access, {@link CommandStackAccess},
 * executes commands on the domain's command stack, as an EMF editor does; an
 * optional transactional one runs them in transactions.
 * <p>
 * Get a domain's access with {@link #of(EditingDomain)}, and give a domain
 * another one with {@link #install(EditingDomain, ModelAccess)}.
 */
public interface ModelAccess {

	/**
	 * Executes a command as one change that can be undone. A command that
	 * cannot execute is disposed of, and nothing changes.
	 *
	 * @return whether the command was executed
	 */
	boolean execute(Command command);

	/**
	 * Makes a change that is not undone with the commands, such as loading or
	 * upgrading a model, as one batch of changes: what depends on the model is
	 * updated once, when it is over.
	 */
	void change(Runnable change);

	/** Reads the model, and returns what the reader gives. */
	<T> T read(Supplier<T> reader);

	/**
	 * Whether this access may be used from any thread, such as from a
	 * background job; by default {@code false}, so the model is read and
	 * changed only on the thread that owns it (the user interface's). The
	 * transactional access of {@code com.humanfactor.emf.vernacular.transaction} is.
	 */
	default boolean isThreadSafe() {
		return false;
	}

	/**
	 * Returns the access installed for a domain, or, if none is, one that uses
	 * the domain's command stack.
	 */
	static ModelAccess of(EditingDomain domain) {
		if (domain.getResourceSet() != null) {
			for (Adapter adapter : domain.getResourceSet().eAdapters()) {
				if (adapter instanceof InstalledAccess installed && installed.domain() == domain) {
					return installed.access();
				}
			}
		}
		return new CommandStackAccess(domain);
	}

	/**
	 * Makes an access the one {@link #of(EditingDomain)} returns for a domain,
	 * in place of any installed before.
	 *
	 * @return the access
	 */
	static ModelAccess install(EditingDomain domain, ModelAccess access) {
		domain.getResourceSet().eAdapters()
				.removeIf(adapter -> adapter instanceof InstalledAccess installed && installed.domain() == domain);
		domain.getResourceSet().eAdapters().add(new InstalledAccess(domain, access));
		return access;
	}
}

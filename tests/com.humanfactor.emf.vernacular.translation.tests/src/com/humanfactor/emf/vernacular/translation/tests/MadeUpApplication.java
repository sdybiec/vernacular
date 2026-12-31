/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.translation.tests;

import org.eclipse.equinox.app.IApplicationContext;

import com.humanfactor.emf.vernacular.examples.library.LibraryApplication;

/** Librarian, in {@link MadeUpLanguage}. */
public class MadeUpApplication extends LibraryApplication {

	@Override
	public Object start(IApplicationContext context) {
		try {
			MadeUpLanguage.speak();
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
		return super.start(context);
	}
}

/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.app;

/**
 * Something a server offers for its models beside storing them, if its engine
 * can and it was set up for it. {@link ModelDocument#whyMissing} says why the
 * open model hasn't got it.
 */
public enum ServerFeature {
	/** The model's commits, and the model as each left it: {@link ModelDocument#getHistory()}. */
	HISTORY,
	/** Branches: {@link ModelDocument#getBranches()}. */
	BRANCHES
}

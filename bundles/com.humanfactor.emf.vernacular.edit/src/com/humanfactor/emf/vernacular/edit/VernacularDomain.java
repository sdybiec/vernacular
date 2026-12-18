/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit;

/**
 * An editing domain that makes Vernacular's commands, such as safe deletion
 * and the editing policies: {@link VernacularEditingDomain}, or a
 * transactional domain.
 */
public interface VernacularDomain {

	/** The domain's command factory, with its deletion rules and interaction. */
	VernacularCommands getCommands();
}

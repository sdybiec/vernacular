/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
/**
 * The dependency engine: {@link org.vernacular.edit.dependency.Dependencies}
 * watches the objects a {@link org.vernacular.edit.path.ModelPath} reaches, and
 * {@link org.vernacular.edit.dependency.ChangeBatches} holds what depends on a
 * change until the command that made it has finished, so each dependent is
 * updated once per command.
 */
package org.vernacular.edit.dependency;

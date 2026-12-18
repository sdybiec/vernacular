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
 * Vernacular model files: the presentation and interaction settings for a
 * domain model, kept in {@code .vernacular} files apart from its
 * {@code .ecore}.
 * <p>
 * {@link com.humanfactor.emf.vernacular.edit.file.VernacularFiles#load} checks files against
 * the model they describe, combines them, and registers the result on the
 * model's package, where {@link com.humanfactor.emf.vernacular.edit.file.FileSettings#of}
 * finds it. Code wins over files, and files win over annotations.
 */
package com.humanfactor.emf.vernacular.edit.file;

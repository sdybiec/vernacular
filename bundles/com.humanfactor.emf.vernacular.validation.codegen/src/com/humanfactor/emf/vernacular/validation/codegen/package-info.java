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
 * Generates Vernacular validators from an EMF GenModel.
 * <p>
 * For each package the generator writes a {@code <Prefix>Validators} class that
 * registers one {@code <Class>Validator} per class. Constraints declared in the
 * Ecore model with {@link ValidationAnnotations#SOURCE} annotations become rules;
 * every other rule is written by hand in the generated classes and survives
 * regeneration.
 *
 * @see ValidationGenerator
 */
package com.humanfactor.emf.vernacular.validation.codegen;

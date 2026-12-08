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
 * Validation rules for EMF models, written in the domain's own terms.
 * <p>
 * A {@link org.vernacular.validation.Rule} checks one kind of object and reports
 * problems through a {@link org.vernacular.validation.ProblemReporter}. Rules are
 * grouped per {@link org.eclipse.emf.ecore.EClass} in a
 * {@link org.vernacular.validation.ClassValidator}, collected in a
 * {@link org.vernacular.validation.ValidatorRegistry} (where subclasses inherit
 * the rules of their supertypes), and run by
 * {@link org.vernacular.validation.VernacularValidator}, which is a standard EMF
 * {@link org.eclipse.emf.ecore.EValidator} and so works with EMF's
 * {@link org.eclipse.emf.ecore.util.Diagnostician}.
 * <p>
 * Problem messages use {@link org.vernacular.validation.Labels} so that they name
 * objects and features the way the user does.
 */
package org.vernacular.validation;

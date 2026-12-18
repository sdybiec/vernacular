/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit.init;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.edit.domain.EditingDomain;

/**
 * A new object being created: the object, where it goes, and the editing
 * domain whose commands change the model.
 *
 * @param object the new object
 * @param parent what it is added to: a model object, a group or partition
 *               node, or a resource; its sibling, for New Sibling; or
 *               {@code null} if not known
 * @param domain the editing domain, or {@code null} outside an editor
 */
public record Creation(EObject object, Object parent, EditingDomain domain) {
}

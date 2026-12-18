/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit.diagram;

import java.util.Objects;

import com.humanfactor.emf.vernacular.edit.decorate.Condition;

/**
 * A change to a node's or an edge's style while a condition, read on the
 * node's object or the edge's source, holds.
 */
public record ConditionalStyle(Condition condition, Style style) {

	public ConditionalStyle {
		Objects.requireNonNull(condition, "condition");
		Objects.requireNonNull(style, "style");
	}
}

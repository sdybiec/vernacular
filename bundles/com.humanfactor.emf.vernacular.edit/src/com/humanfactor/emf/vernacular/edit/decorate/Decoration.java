/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit.decorate;

import java.util.Objects;

/**
 * An image drawn in a corner of an icon. Where several decorations share a
 * corner, the one with the highest priority is drawn; on a tie, the first.
 *
 * @param image    anything EMF's image registry accepts, such as a URL
 * @param corner   where it is drawn
 * @param priority higher wins its corner
 */
public record Decoration(Object image, Corner corner, int priority) {

	public Decoration {
		Objects.requireNonNull(image, "image");
		Objects.requireNonNull(corner, "corner");
	}
}

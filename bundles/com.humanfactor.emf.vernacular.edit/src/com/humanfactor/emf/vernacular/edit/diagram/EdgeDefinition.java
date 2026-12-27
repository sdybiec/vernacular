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

import java.util.List;
import java.util.Objects;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import com.humanfactor.emf.vernacular.edit.FeatureMaps;

/**
 * A reference a diagram shows as lines, from each node of a class to the nodes
 * it refers to.
 *
 * @param source    the class whose objects the lines start from
 * @param reference the reference the lines show
 * @param tool      whether the palette has a tool for connecting nodes with
 *                  it, or {@code null} for when it can
 * @param toolLabel the tool's name, or {@code null} for the reference's
 * @param toolImage the tool's icon, or {@code null} for none
 * @param style     its style, over {@link Style#EDGE}
 * @param styles    changes to the style while conditions, read on the source
 *                  object, hold, later ones winning
 */
public record EdgeDefinition(EClass source, EReference reference, Boolean tool, String toolLabel, Object toolImage, Style style,
		List<ConditionalStyle> styles) {

	public EdgeDefinition {
		Objects.requireNonNull(source, "source");
		Objects.requireNonNull(reference, "reference");
		if (!reference.getEContainingClass().isSuperTypeOf(source)) {
			throw new IllegalArgumentException(source.getName() + " has no reference '" + reference.getName() + "'");
		}
		style = style == null ? Style.NONE : style;
		styles = List.copyOf(styles);
	}

	/** The class of the objects the lines end at. */
	public EClass target() {
		return reference.getEReferenceType();
	}

	/**
	 * Whether the palette has a tool for connecting nodes with this reference:
	 * the reference can be changed and isn't a containment or container
	 * reference, which would move objects, and the tool isn't turned off.
	 */
	public boolean canConnect() {
		return !Boolean.FALSE.equals(tool) && reference.isChangeable() && !FeatureMaps.isComputed(reference)
				&& !reference.isContainment() && !reference.isContainer();
	}

	/** This edge's style for a source object: its conditional styles that hold, over its style, over the defaults. */
	public Style styleOf(EObject sourceObject) {
		Style result = style.over(Style.EDGE);
		for (ConditionalStyle conditional : styles) {
			if (conditional.condition().test(sourceObject)) {
				result = conditional.style().over(result);
			}
		}
		return result;
	}
}

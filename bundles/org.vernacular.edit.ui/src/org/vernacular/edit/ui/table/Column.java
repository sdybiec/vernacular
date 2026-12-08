/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.vernacular.edit.ui.table;

import java.util.Objects;

import org.eclipse.emf.ecore.EStructuralFeature;

/**
 * One column of a {@link ModelTable}: either a feature of the rows, or the
 * rows' own labels and icons.
 *
 * @param id      how the column is saved and named in a spec: {@code label}, or
 *                the feature's name
 * @param feature the feature it shows, or {@code null} for the label column
 */
public record Column(String id, EStructuralFeature feature) {

	/** The label column's id. */
	public static final String LABEL = "label";

	public Column {
		Objects.requireNonNull(id);
	}

	/** A column of the rows' labels and icons, as the navigator shows them. */
	public static Column label() {
		return new Column(LABEL, null);
	}

	/** A column of one feature's values. */
	public static Column of(EStructuralFeature feature) {
		return new Column(feature.getName(), feature);
	}

	/** Whether this is the label column. */
	public boolean isLabel() {
		return feature == null;
	}
}

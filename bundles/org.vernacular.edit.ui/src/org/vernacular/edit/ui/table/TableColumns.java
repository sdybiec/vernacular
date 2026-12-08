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

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.vernacular.edit.Presentation;

/**
 * Which columns a table of a class's objects shows.
 * <p>
 * Declare them with a {@code columns} annotation on the class (source
 * {@link Presentation#SOURCE}), or in code, which wins. List feature names, and
 * {@code label} for the objects' labels and icons:
 *
 * <pre>
 * columns = "label, pages, author"
 * </pre>
 *
 * A class without columns of its own uses its nearest superclass's. With none
 * at all, a table shows the label, then every attribute and single
 * non-containment reference that is stored and changeable.
 */
public final class TableColumns {

	/** Annotation key for a class's table columns. */
	public static final String COLUMNS = "columns";

	private final boolean annotations;
	private final Map<EClass, List<Column>> configured = new HashMap<>();

	private TableColumns(boolean annotations) {
		this.annotations = annotations;
	}

	/** Columns read from the model's annotations. */
	public static TableColumns fromAnnotations() {
		return new TableColumns(true);
	}

	/** Columns set up only in code. */
	public static TableColumns empty() {
		return new TableColumns(false);
	}

	/**
	 * Sets a class's columns, in the annotation's syntax.
	 *
	 * @throws IllegalArgumentException if the spec names no feature of the class
	 */
	public TableColumns columns(EClass eClass, String spec) {
		return columns(eClass, parse(eClass, spec));
	}

	/** Sets a class's columns. */
	public TableColumns columns(EClass eClass, List<Column> columns) {
		configured.put(eClass, List.copyOf(columns));
		return this;
	}

	/**
	 * Returns the columns for a table of a class's objects.
	 *
	 * @throws IllegalArgumentException if a {@code columns} annotation is
	 *                                  malformed
	 */
	public List<Column> getColumns(EClass eClass) {
		List<EClass> classes = new ArrayList<>();
		classes.addAll(eClass.getEAllSuperTypes());
		classes.add(eClass);
		Collections.reverse(classes);
		for (EClass candidate : classes) {
			List<Column> columns = configured.get(candidate);
			if (columns != null) {
				return columns;
			}
		}
		if (annotations) {
			for (EClass candidate : classes) {
				String spec = EcoreUtil.getAnnotation(candidate, Presentation.SOURCE, COLUMNS);
				if (spec != null) {
					return parse(eClass, spec);
				}
			}
		}
		return defaults(eClass);
	}

	/**
	 * Reads a list of feature names, and {@code label}, separated by commas.
	 *
	 * @throws IllegalArgumentException if a name is no feature of the class
	 */
	public static List<Column> parse(EClass eClass, String spec) {
		List<Column> columns = new ArrayList<>();
		for (String name : spec.split(",")) {
			name = name.strip();
			if (name.isEmpty()) {
				continue;
			}
			if (name.equals(Column.LABEL)) {
				columns.add(Column.label());
				continue;
			}
			EStructuralFeature feature = eClass.getEStructuralFeature(name);
			if (feature == null) {
				throw new IllegalArgumentException(eClass.getName() + " has no feature '" + name + "' for a column");
			}
			columns.add(Column.of(feature));
		}
		if (columns.isEmpty()) {
			throw new IllegalArgumentException("No columns for " + eClass.getName());
		}
		return List.copyOf(columns);
	}

	/** The label, then every stored, changeable attribute and single non-containment reference. */
	public static List<Column> defaults(EClass eClass) {
		List<Column> columns = new ArrayList<>();
		columns.add(Column.label());
		for (EStructuralFeature feature : eClass.getEAllStructuralFeatures()) {
			if (feature.isDerived() || feature.isTransient() || !feature.isChangeable()
					|| feature.getEContainingClass() == EcorePackage.Literals.EOBJECT) {
				continue;
			}
			if (feature instanceof EAttribute attribute && !attribute.isMany()
					|| feature instanceof EReference reference && !reference.isMany()
							&& !reference.isContainment() && !reference.isContainer()) {
				columns.add(Column.of(feature));
			}
		}
		return List.copyOf(columns);
	}
}

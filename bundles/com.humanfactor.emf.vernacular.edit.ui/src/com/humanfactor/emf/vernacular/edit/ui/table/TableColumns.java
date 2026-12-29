/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit.ui.table;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.swt.SWT;
import com.humanfactor.emf.vernacular.edit.DefaultColumns;
import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.edit.file.FileSettings;
import com.humanfactor.emf.vernacular.expression.path.ModelPackages;
import com.humanfactor.emf.vernacular.expression.path.ModelPath;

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
 * <p>
 * A {@link ModelTreeTable} shows objects of many classes, so its columns are
 * declared on the class at its root, with a {@code treeColumns} annotation,
 * and name features of the classes below it. One column shows every row's
 * feature of that name, such as the {@code name} of writers and the
 * {@code name} of publishers.
 */
public final class TableColumns {

	/** Annotation key for a class's table columns. */
	public static final String COLUMNS = "columns";

	/** Annotation key for the columns of a tree table rooted at a class. */
	public static final String TREE_COLUMNS = "treeColumns";

	private final boolean annotations;
	private final Map<EClass, List<Column>> configured = new HashMap<>();
	private final Map<EClass, List<Column>> configuredTrees = new HashMap<>();

	private TableColumns(boolean annotations) {
		this.annotations = annotations;
	}

	/** Columns read from the model's Vernacular model files, then its annotations. */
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
				FileSettings settings = FileSettings.of(candidate);
				if (settings != null && !settings.getColumns(candidate).isEmpty()) {
					return fromFile(settings.getColumns(candidate), List.of(eClass));
				}
			}
			for (EClass candidate : classes) {
				String spec = EcoreUtil.getAnnotation(candidate, Presentation.SOURCE, COLUMNS);
				if (spec != null) {
					return parse(eClass, spec);
				}
			}
		}
		return defaults(eClass);
	}

	/** Columns from a Vernacular model file, finding each feature among the row classes. */
	private static List<Column> fromFile(List<com.humanfactor.emf.vernacular.model.Column> fileColumns, List<EClass> rowClasses) {
		List<Column> columns = new ArrayList<>();
		for (com.humanfactor.emf.vernacular.model.Column column : fileColumns) {
			Column found = fromFile(column, rowClasses);
			if (found != null) {
				columns.add(found);
			}
		}
		return List.copyOf(columns);
	}

	/**
	 * The column that a Vernacular model file declares, for rows of some classes, or
	 * {@code null} if none of them has its feature.
	 *
	 * @throws IllegalArgumentException if it has a path that applies to none of them
	 */
	public static Column fromFile(com.humanfactor.emf.vernacular.model.Column column, List<EClass> rowClasses) {
		Column found = Column.label();
		if (column instanceof com.humanfactor.emf.vernacular.model.FeatureColumn featureColumn) {
			String name = featureColumn.getFeature();
			if (name == null) {
				return null;
			}
			found = isPath(name) ? pathAmong(rowClasses, name)
					: rowClasses.stream().map(c -> c.getEStructuralFeature(name)).filter(Objects::nonNull).findFirst()
							.map(Column::of).orElse(null);
		}
		if (found == null) {
			return null;
		}
		int own = found.alignment();
		return found.withWidth(Math.max(0, column.getWidth())).withAlignment(switch (column.getAlignment()) {
		case AUTO -> own;
		case CENTER -> SWT.CENTER;
		case RIGHT -> SWT.RIGHT;
		default -> SWT.LEFT;
		});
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
			if (isPath(name)) {
				try {
					columns.add(Column.path(eClass, name));
				} catch (IllegalArgumentException e) {
					throw new IllegalArgumentException("In column '" + name + "' of " + eClass.getName() + ", "
							+ e.getMessage(), e);
				}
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

	/** Whether a column's name is a path, such as {@code author.name} or {@code ^.name}. */
	static boolean isPath(String name) {
		return ModelPath.isPath(name);
	}

	/**
	 * A path column from the first of some classes the path applies to.
	 *
	 * @throws IllegalArgumentException with the first class's problem if it
	 *                                  applies to none
	 */
	static Column pathAmong(List<EClass> classes, String name) {
		IllegalArgumentException first = null;
		for (EClass candidate : classes) {
			try {
				return Column.path(candidate, name);
			} catch (IllegalArgumentException e) {
				if (first == null) {
					first = e;
				}
			}
		}
		throw new IllegalArgumentException("In column '" + name + "', "
				+ (first == null ? "there is no class to start from" : first.getMessage()), first);
	}

	/** The label, then every stored, changeable attribute and single non-containment reference. */
	public static List<Column> defaults(EClass eClass) {
		return withLabel(DefaultColumns.of(eClass));
	}

	/**
	 * Sets the columns of a tree table rooted at a class, in the annotation's
	 * syntax.
	 *
	 * @throws IllegalArgumentException if a name is no feature of the classes
	 *                                  below the root
	 */
	public TableColumns treeColumns(EClass rootType, String spec) {
		return treeColumns(rootType, parseTree(rootType, spec));
	}

	/** Sets the columns of a tree table rooted at a class. */
	public TableColumns treeColumns(EClass rootType, List<Column> columns) {
		configuredTrees.put(rootType, List.copyOf(columns));
		return this;
	}

	/**
	 * Returns the columns for a tree table of everything below an object of a
	 * class: those set in code, or else the {@code treeColumns} annotation on
	 * the class or its nearest superclass, or else the label and then every
	 * default column of the classes below it, once per name.
	 *
	 * @throws IllegalArgumentException if a {@code treeColumns} annotation is
	 *                                  malformed
	 */
	public List<Column> getTreeColumns(EClass rootType) {
		List<EClass> classes = new ArrayList<>();
		classes.addAll(rootType.getEAllSuperTypes());
		classes.add(rootType);
		Collections.reverse(classes);
		for (EClass candidate : classes) {
			List<Column> columns = configuredTrees.get(candidate);
			if (columns != null) {
				return columns;
			}
		}
		if (annotations) {
			for (EClass candidate : classes) {
				FileSettings settings = FileSettings.of(candidate);
				if (settings != null && !settings.getTreeColumns(candidate).isEmpty()) {
					return fromFile(settings.getTreeColumns(candidate), ModelPackages.descendants(rootType));
				}
			}
			for (EClass candidate : classes) {
				String spec = EcoreUtil.getAnnotation(candidate, Presentation.SOURCE, TREE_COLUMNS);
				if (spec != null) {
					return parseTree(rootType, spec);
				}
			}
		}
		return treeDefaults(rootType);
	}

	/**
	 * Reads a list of feature names, and {@code label}, separated by commas,
	 * finding each among the classes below a root: its own features are not
	 * shown, as the root is not a row.
	 *
	 * @throws IllegalArgumentException if a name is no feature of those classes
	 */
	public static List<Column> parseTree(EClass rootType, String spec) {
		List<EClass> classes = ModelPackages.descendants(rootType);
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
			if (isPath(name)) {
				columns.add(pathAmong(classes, name));
				continue;
			}
			String featureName = name;
			EStructuralFeature feature = classes.stream().map(c -> c.getEStructuralFeature(featureName))
					.filter(Objects::nonNull).findFirst().orElseThrow(() -> new IllegalArgumentException(
							"Nothing below " + rootType.getName() + " has a feature '" + featureName + "' for a column"));
			columns.add(Column.of(feature));
		}
		if (columns.isEmpty()) {
			throw new IllegalArgumentException("No columns for " + rootType.getName());
		}
		return List.copyOf(columns);
	}

	/** The label, then the default columns of the classes below a root, once per name. */
	public static List<Column> treeDefaults(EClass rootType) {
		return withLabel(DefaultColumns.below(rootType));
	}

	private static List<Column> withLabel(List<EStructuralFeature> features) {
		return Stream.concat(Stream.of(Column.label()), features.stream().map(Column::of)).toList();
	}
}

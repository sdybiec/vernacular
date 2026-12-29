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

import java.util.List;
import java.util.Objects;
import java.util.function.BiFunction;
import java.util.function.Function;

import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.swt.SWT;
import com.humanfactor.emf.vernacular.expression.path.ModelPath;

/**
 * One column of a {@link ModelTable} or {@link ModelTreeTable}: the rows' own
 * labels and icons, a feature of the rows, the value a path reaches from each
 * row, or a value computed in code.
 *
 * <p>
 * Any column can have a tooltip of its own, with {@link #withToolTip}, and
 * its cells can be centered or right-aligned, with {@link #withAlignment}, and
 * it can have a width, with {@link #withWidth}.
 *
 * @param id       how the column is saved and named in a spec: {@code label},
 *                 the feature's name, or the path
 * @param feature  the feature it shows, or the last feature of its path;
 *                 {@code null} for the label column and computed columns
 * @param path     the path it follows from each row, or {@code null}
 * @param computed how a computed column finds its cells, or {@code null}
 * @param toolTip  the column's own tooltips, or {@code null}: the label
 *                 column then shows the rows' tooltips, and other columns none
 * @param alignment how the column's cells and header are aligned:
 *                  {@link SWT#LEFT}, {@link SWT#CENTER} or {@link SWT#RIGHT}
 * @param width     the column's width until the user changes it, in points, or
 *                  0 for the table's usual width
 */
public record Column(String id, EStructuralFeature feature, ModelPath path, Computed computed,
		Function<? super EObject, String> toolTip, int alignment, int width) {

	/** The label column's id. */
	public static final String LABEL = "label";

	/**
	 * How a computed column finds its cells.
	 *
	 * @param header the column's header
	 * @param value  a row's value; sorting compares values of the same
	 *               comparable type, and anything else by text
	 * @param text   a value's text, or {@code null} for objects' labels and other
	 *               values' {@code toString}
	 * @param image  a row's icon, anything EMF's image registry accepts, or
	 *               {@code null} for none
	 * @param edit   the command that sets a row's cell to the text typed in it,
	 *               or {@code null} if the column can't be edited
	 * @param paths  what the value, text and icon read, so that cells are
	 *               refreshed when it changes
	 */
	public record Computed(String header, Function<? super EObject, ?> value, Function<Object, String> text,
			Function<? super EObject, ?> image, BiFunction<? super EObject, String, ? extends Command> edit,
			List<ModelPath> paths) {

		public Computed {
			Objects.requireNonNull(header, "header");
			Objects.requireNonNull(value, "value");
			paths = List.copyOf(paths);
		}
	}

	public Column {
		Objects.requireNonNull(id);
		if (alignment != SWT.LEFT && alignment != SWT.CENTER && alignment != SWT.RIGHT) {
			throw new IllegalArgumentException("Not SWT.LEFT, SWT.CENTER or SWT.RIGHT: " + alignment);
		}
		if (width < 0) {
			throw new IllegalArgumentException("A column's width can't be negative: " + width);
		}
	}

	/** A column of the table's usual width. */
	public Column(String id, EStructuralFeature feature, ModelPath path, Computed computed,
			Function<? super EObject, String> toolTip, int alignment) {
		this(id, feature, path, computed, toolTip, alignment, 0);
	}

	/** A left-aligned column. */
	public Column(String id, EStructuralFeature feature, ModelPath path, Computed computed,
			Function<? super EObject, String> toolTip) {
		this(id, feature, path, computed, toolTip, SWT.LEFT);
	}

	/** A label or feature column. */
	public Column(String id, EStructuralFeature feature) {
		this(id, feature, null, null, null);
	}

	/** A column of the rows' labels and icons, as the navigator shows them. */
	public static Column label() {
		return new Column(LABEL, null);
	}

	/** A column of one feature's values; one of check marks, for a feature that is yes or no, is centered. */
	public static Column of(EStructuralFeature feature) {
		return new Column(feature.getName(), feature, null, null, null, alignmentFor(feature));
	}

	/**
	 * A column of what a path reaches from each row, such as
	 * {@code author.name}: one value, shown and edited as its feature's values
	 * are, or, past a many-valued step, every value it reaches. A path of one
	 * feature is that feature's column.
	 *
	 * @throws IllegalArgumentException if the path is wrong for the class, or
	 *                                  doesn't end with a feature
	 */
	public static Column path(EClass rowType, String text) {
		ModelPath path = ModelPath.parse(rowType, text);
		if (!(path.last() instanceof ModelPath.FeatureStep last) || last.repeated()) {
			throw new IllegalArgumentException("A column's path must end with a feature, not '" + path.last() + "'");
		}
		if (path.steps().size() == 1) {
			return of(last.feature());
		}
		return new Column(path.toString(), last.feature(), path, null, null,
				path.isSingleBeforeLast() ? alignmentFor(last.feature()) : SWT.LEFT);
	}

	private static int alignmentFor(EStructuralFeature feature) {
		return Cells.isYesOrNo(feature) ? SWT.CENTER : SWT.LEFT;
	}

	/**
	 * A column whose cells are computed from each row in code.
	 *
	 * @param rowType what the paths start from
	 * @param paths   what the value reads, such as {@code "loans.due"}, so
	 *                that cells are refreshed when it changes
	 * @throws IllegalArgumentException if a path is wrong for the class
	 */
	public static Column computed(EClass rowType, String id, String header, Function<? super EObject, ?> value,
			String... paths) {
		List<ModelPath> parsed = paths.length == 0 ? List.of() : ModelPath.parseList(rowType, String.join(",", paths));
		return new Column(id, null, null, new Computed(header, value, null, null, null, parsed), null);
	}

	/** This computed column, showing its values as the function gives them. */
	public Column withText(Function<Object, String> text) {
		Computed c = requireComputed();
		return new Column(id, null, null, new Computed(c.header(), c.value(), text, c.image(), c.edit(), c.paths()),
				toolTip, alignment, width);
	}

	/** This computed column, with an icon in each cell. */
	public Column withImage(Function<? super EObject, ?> image) {
		Computed c = requireComputed();
		return new Column(id, null, null, new Computed(c.header(), c.value(), c.text(), image, c.edit(), c.paths()),
				toolTip, alignment, width);
	}

	/**
	 * This computed column, edited as text: the function returns the one
	 * command that applies what was typed, which is executed so that it can be
	 * undone, or {@code null} to change nothing.
	 */
	public Column withEdit(BiFunction<? super EObject, String, ? extends Command> edit) {
		Computed c = requireComputed();
		return new Column(id, null, null, new Computed(c.header(), c.value(), c.text(), c.image(), edit, c.paths()),
				toolTip, alignment, width);
	}

	/** This column, with tooltips of its own; {@code null} from the function shows none. */
	public Column withToolTip(Function<? super EObject, String> toolTip) {
		return new Column(id, feature, path, computed, toolTip, alignment, width);
	}

	/**
	 * This column, with its cells and header aligned as given: {@link SWT#LEFT},
	 * {@link SWT#CENTER} or {@link SWT#RIGHT}. A {@link ModelTreeTable}'s first
	 * column, which holds the tree, stays left-aligned.
	 */
	public Column withAlignment(int alignment) {
		return new Column(id, feature, path, computed, toolTip, alignment, width);
	}

	/**
	 * This column, with a width in points until the user changes it, or 0 for the
	 * table's usual width. A {@link ModelGrid} doesn't fit a column with a width
	 * to its cells.
	 */
	public Column withWidth(int width) {
		return new Column(id, feature, path, computed, toolTip, alignment, width);
	}

	/** Whether this is the label column. */
	public boolean isLabel() {
		return feature == null && computed == null;
	}

	/** Whether this column follows a path of more than one step. */
	public boolean isPath() {
		return path != null;
	}

	/** Whether this column is computed in code. */
	public boolean isComputed() {
		return computed != null;
	}

	/** What the column's cells read beyond the row's own features. */
	public List<ModelPath> getPaths() {
		return path != null ? List.of(path) : computed != null ? computed.paths() : List.of();
	}

	private Computed requireComputed() {
		if (computed == null) {
			throw new IllegalStateException("Column '" + id + "' is not computed");
		}
		return computed;
	}
}

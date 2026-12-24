/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit.tree;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

import org.eclipse.emf.common.util.Enumerator;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import com.humanfactor.emf.vernacular.expression.path.ModelPath;

/**
 * How the navigator orders the values of a reference: by the label shown, by
 * the first value a path reaches, or by a comparator in code. Ordering only
 * changes what the tree shows; the model keeps its own order.
 */
public final class TreeOrder {

	private final String source;
	private final boolean byLabel;
	private final List<ModelPath> paths;
	private final Comparator<? super EObject> comparator;
	private final boolean descending;

	private TreeOrder(String source, boolean byLabel, List<ModelPath> paths, Comparator<? super EObject> comparator,
			boolean descending) {
		this.source = source;
		this.byLabel = byLabel;
		this.paths = List.copyOf(paths);
		this.comparator = comparator;
		this.descending = descending;
	}

	/**
	 * Reads an order for values of a class: {@code label}, or a path such as
	 * {@code title} or {@code author.name}, either followed by
	 * {@code descending} to reverse it. Text is compared as people read it,
	 * ignoring case; missing values come last.
	 *
	 * @throws IllegalArgumentException naming the problem
	 */
	public static TreeOrder parse(EClass eClass, String spec) {
		String text = spec == null ? "" : spec.strip();
		boolean descending = false;
		if (text.endsWith(" descending")) {
			descending = true;
			text = text.substring(0, text.length() - " descending".length()).strip();
		} else if (text.endsWith(" ascending")) {
			text = text.substring(0, text.length() - " ascending".length()).strip();
		}
		if (text.isEmpty()) {
			throw new IllegalArgumentException("Order for " + eClass.getName()
					+ ": expected 'label' or a path, optionally followed by 'descending'");
		}
		if (text.equals("label")) {
			return new TreeOrder(spec.strip(), true, List.of(), null, descending);
		}
		ModelPath path;
		try {
			path = ModelPath.parse(eClass, text);
		} catch (IllegalArgumentException e) {
			throw new IllegalArgumentException("Order for " + eClass.getName() + ": " + e.getMessage(), e);
		}
		Comparator<EObject> byPath = (a, b) -> compareValues(first(path, a), first(path, b));
		return new TreeOrder(spec.strip(), false, List.of(path), byPath, descending);
	}

	/**
	 * An order computed in code.
	 *
	 * @param paths the paths the comparator reads, such as {@code "due"}; the
	 *              tree is reordered when a value on one changes
	 */
	public static TreeOrder of(EClass eClass, Comparator<? super EObject> comparator, String... paths) {
		Objects.requireNonNull(comparator, "comparator");
		List<ModelPath> parsed = new ArrayList<>();
		for (String path : paths) {
			parsed.add(ModelPath.parse(eClass, path));
		}
		return new TreeOrder(null, false, parsed, comparator, false);
	}

	/** The text this order was read from, or {@code null} for one in code. */
	public String getSource() {
		return source;
	}

	/** Whether values are ordered by their labels, which change as labels do. */
	public boolean isByLabel() {
		return byLabel;
	}

	/** The paths, from a value, that the order reads. */
	public List<ModelPath> getPaths() {
		return paths;
	}

	/**
	 * Returns the comparator.
	 *
	 * @param labels the label shown for a value, for ordering by label
	 */
	public Comparator<EObject> comparator(Function<EObject, String> labels) {
		Comparator<EObject> order = byLabel ? (a, b) -> compareValues(labels.apply(a), labels.apply(b))
				: comparator::compare;
		return descending ? order.reversed() : order;
	}

	/** Returns a copy of values in this order; equal values keep their model order. */
	public List<EObject> sort(List<? extends EObject> values, Function<EObject, String> labels) {
		List<EObject> sorted = new ArrayList<>(values);
		sorted.sort(comparator(labels));
		return sorted;
	}

	private static Object first(ModelPath path, EObject object) {
		Iterator<Object> values = path.reach(object).iterator();
		return values.hasNext() ? values.next() : null;
	}

	private static final Collator TEXT = Collator.getInstance();
	static {
		TEXT.setStrength(Collator.SECONDARY);
	}

	@SuppressWarnings({ "unchecked", "rawtypes" })
	static int compareValues(Object a, Object b) {
		if (a == null || b == null) {
			return a == null ? (b == null ? 0 : 1) : -1;
		}
		if (a instanceof String x && b instanceof String y) {
			return TEXT.compare(x, y);
		}
		if (a instanceof Enumerator x && b instanceof Enumerator y) {
			return Integer.compare(x.getValue(), y.getValue());
		}
		if (a instanceof Comparable x && a.getClass().isInstance(b)) {
			return x.compareTo(b);
		}
		return TEXT.compare(String.valueOf(a), String.valueOf(b));
	}

	@Override
	public String toString() {
		return source != null ? source : "code";
	}
}

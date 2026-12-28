/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;

/**
 * Decides how a list is split into partitions: which partitions there are,
 * and which partition each value belongs in. Each partition is shown as its
 * own tree node, holding its values.
 * <p>
 * Partitions are identified by keys of the classifier's choosing; keys are
 * compared with {@code equals}, and a tree keeps a partition's node, and so
 * its expansion state, for as long as its key stays.
 */
public interface PartitionClassifier {

	/**
	 * What a classifier is asked about: the owner, its reference, and a way to
	 * get a value's label as the tree shows it.
	 */
	record Context(EObject owner, EReference reference, Function<Object, String> labels) {

		/** Returns the label the tree shows for an object. */
		public String getText(Object object) {
			return labels.apply(object);
		}
	}

	/**
	 * Returns the partitions to show, in order, given the reference's current
	 * values. A partition may be empty. An empty list means the values are not
	 * partitioned and are shown as usual.
	 */
	List<?> getPartitions(Context context, List<? extends EObject> values);

	/**
	 * Returns the key of the partition a value belongs in. A value whose key is
	 * {@code null}, or is not one of {@link #getPartitions}, is shown after the
	 * partitions, outside any of them.
	 */
	Object classify(Context context, EObject value);

	/**
	 * Whether a value's partition, and which partitions there are, depend on
	 * nothing but the values and their labels. If so, they are asked for again
	 * only when one of those changes. By default they may depend on anything, and
	 * are asked for each time the list is shown.
	 */
	default boolean isByLabel() {
		return false;
	}

	/** Returns a partition's label. By default, the key as text. */
	default String getText(Object partition) {
		return String.valueOf(partition);
	}

	/**
	 * A classifier by the first letter of each value's label, in alphabetical
	 * order, with "#" last for labels that do not start with a letter. Only the
	 * letters in use are shown, a letter with an accent under the one without
	 * unless the user's language has them as two letters, and only once there are more than
	 * {@code threshold} values.
	 */
	static PartitionClassifier byFirstLetter(int threshold) {
		if (threshold < 0) {
			throw new IllegalArgumentException("Threshold must not be negative: " + threshold);
		}
		Initials initials = new Initials();
		return new PartitionClassifier() {
			@Override
			public List<?> getPartitions(Context context, List<? extends EObject> values) {
				if (values.size() <= threshold) {
					return List.of();
				}
				Set<String> letters = new HashSet<>();
				boolean other = false;
				for (EObject value : values) {
					String letter = initials.of(context.getText(value));
					if (letter.equals(OTHER)) {
						other = true;
					} else {
						letters.add(letter);
					}
				}
				List<String> partitions = new ArrayList<>(letters);
				partitions.sort(initials); // only the letters: comparing by language is slow
				if (other) {
					partitions.add(OTHER);
				}
				return partitions;
			}

			@Override
			public Object classify(Context context, EObject value) {
				return initials.of(context.getText(value));
			}

			@Override
			public boolean isByLabel() {
				return true;
			}

			@Override
			public String toString() {
				return "byFirstLetter(" + threshold + ")";
			}
		};
	}

	/** The key {@link #byFirstLetter} uses for labels that do not start with a letter. */
	String OTHER = "#";
}

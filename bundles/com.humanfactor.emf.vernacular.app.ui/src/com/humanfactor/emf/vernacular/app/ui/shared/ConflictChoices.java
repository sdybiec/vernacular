/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.app.ui.shared;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import com.humanfactor.emf.vernacular.edit.DisplayNames;
import com.humanfactor.emf.vernacular.edit.value.ValueEditors;

import com.humanfactor.emf.bindery.core.EDocumentConflict;
import com.humanfactor.emf.bindery.core.EDocumentConflict.Resolution;
import com.humanfactor.emf.vernacular.app.ui.messages.Messages;

/**
 * What the conflict dialog shows and what the user chooses in it: each object
 * in conflict by its label, each feature both users changed with my value and
 * theirs as text, and for each object whether to keep mine (the default) or
 * theirs. An object another user deleted can only keep theirs.
 */
public final class ConflictChoices {

	/** How the user left the dialog. */
	public enum Outcome {
		/** Resolve each object as chosen, then commit again. */
		RESOLVE,
		/** Discard every uncommitted change, where {@linkplain #isRollBackOffered() offered}. */
		ROLL_BACK,
		/** Leave the conflicts for later. */
		CANCEL
	}

	/** One feature both users changed, with each value as text. */
	public record Feature(EStructuralFeature feature, String name, String mine, String theirs) {
	}

	/** One object in conflict. */
	public record Row(EObject element, String label, boolean deleted, List<Feature> features) {
	}

	private final List<Row> rows;
	private final Map<EObject, Resolution> choices = new LinkedHashMap<>();
	private boolean rollBack = true;

	/**
	 * @param conflicts the conflicts Bindery reports
	 * @param labels    each object's label, as the views show it
	 * @param editors   the value editors that turn values into text
	 */
	public ConflictChoices(List<EDocumentConflict> conflicts, Function<Object, String> labels, ValueEditors editors) {
		List<Row> made = new ArrayList<>();
		for (EDocumentConflict conflict : conflicts) {
			List<Feature> features = new ArrayList<>();
			for (EDocumentConflict.FeatureConflict feature : conflict.features()) {
				features.add(new Feature(feature.feature(), DisplayNames.name(feature.feature()),
						text(conflict.element(), feature.feature(), feature.mine(), labels, editors),
						text(conflict.element(), feature.feature(), feature.theirs(), labels, editors)));
			}
			made.add(new Row(conflict.element(), labels.apply(conflict.element()), conflict.deleted(),
					List.copyOf(features)));
			choices.put(conflict.element(), conflict.deleted() ? Resolution.KEEP_THEIRS : Resolution.KEEP_MINE);
		}
		rows = List.copyOf(made);
	}

	/** A value as the value editors show it: none as Messages.ConflictChoices_none, lists joined with commas, passwords hidden. */
	public static String text(EObject object, EStructuralFeature feature, Object value, Function<Object, String> labels,
			ValueEditors editors) {
		if (value == null) {
			return Messages.ConflictChoices_none;
		}
		if (value instanceof Collection<?> many) {
			List<String> each = new ArrayList<>();
			for (Object one : many) {
				each.add(text(object, feature, one, labels, editors));
			}
			return each.isEmpty() ? Messages.ConflictChoices_none : String.join(", ", each);
		}
		if (feature instanceof EAttribute) {
			if (ValueEditors.isPassword(feature)) {
				return ValueEditors.hidden(value);
			}
			try {
				return editors.edit(object, feature).toText(value);
			} catch (RuntimeException e) {
				return String.valueOf(value);
			}
		}
		return labels.apply(value);
	}

	/** The objects in conflict, in the order Bindery reports them. */
	public List<Row> getRows() {
		return rows;
	}

	/** What the user chose for an object. */
	public Resolution getChoice(EObject element) {
		return choices.get(element);
	}

	/**
	 * Chooses what to keep for an object.
	 *
	 * @throws IllegalArgumentException for keeping mine of an object another
	 *                                  user deleted, or an object not in
	 *                                  conflict
	 */
	public void choose(EObject element, Resolution resolution) {
		Objects.requireNonNull(resolution, "resolution");
		Row row = rows.stream().filter(r -> r.element() == element).findFirst()
				.orElseThrow(() -> new IllegalArgumentException("Not in conflict: " + element));
		if (row.deleted() && resolution == Resolution.KEEP_MINE) {
			throw new IllegalArgumentException("Another user deleted " + row.label() + "; only theirs can be kept");
		}
		choices.put(element, resolution);
	}

	/**
	 * Whether Roll Back is offered: true by default, for engines that can
	 * discard uncommitted changes, such as CDO's; false for those that can't,
	 * such as Vellum's, whose conflicts are resolved or left for later.
	 */
	public boolean isRollBackOffered() {
		return rollBack;
	}

	/** Offers Roll Back or not. */
	public ConflictChoices setRollBackOffered(boolean offered) {
		this.rollBack = offered;
		return this;
	}

	/** Every choice, to hand to Bindery's {@code resolve}. */
	public Map<EObject, Resolution> getChoices() {
		return Map.copyOf(choices);
	}
}

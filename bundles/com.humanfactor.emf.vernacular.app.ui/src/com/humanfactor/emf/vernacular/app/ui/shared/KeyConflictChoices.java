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
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.StringJoiner;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.util.EcoreUtil;

import com.humanfactor.emf.bindery.core.EDocumentKeyConflict;
import com.humanfactor.emf.bindery.core.EDocumentKeyConflict.Resolution;
import com.humanfactor.emf.bindery.ui.dialogs.EDocumentKeyConflictChoices;

import com.humanfactor.emf.vernacular.app.ui.shared.ConflictChoices.Feature;
import com.humanfactor.emf.vernacular.edit.DisplayNames;
import com.humanfactor.emf.vernacular.edit.value.ValueEditors;

/**
 * What the duplicate keys dialog shows and what the user chooses in it: each
 * key that several objects share, the list they are in, what differs between
 * my objects and theirs, and whether to keep all of them, mine or theirs.
 * Nothing is chosen to begin with, since equal keys don't prove that two
 * objects are the same thing; a duplicate left undecided stays.
 */
public final class KeyConflictChoices {

	/** Between the values of several objects that are all mine, or all theirs. */
	private static final String BETWEEN = " / ";

	/**
	 * One key that several objects share.
	 *
	 * @param key      the key's values, as the value editors show them
	 * @param in       the list the objects are in, or the document's name
	 *                 when the whole document is compared
	 * @param mine     my objects' labels
	 * @param theirs   the labels of those committed; empty when all are mine
	 * @param features the features in which the objects differ
	 */
	public record Row(EDocumentKeyConflict conflict, String key, String in, String mine, String theirs,
			List<Feature> features) {
	}

	private final List<Row> rows;
	private final EDocumentKeyConflictChoices choices;

	/**
	 * @param conflicts    the duplicates Bindery reports
	 * @param documentName the document's name, for keys compared in all of it
	 * @param labels       each object's label, as the views show it
	 * @param editors      the value editors that turn values into text
	 */
	public KeyConflictChoices(List<EDocumentKeyConflict> conflicts, String documentName,
			Function<Object, String> labels, ValueEditors editors) {
		Objects.requireNonNull(documentName, "documentName");
		List<Row> made = new ArrayList<>();
		for (EDocumentKeyConflict conflict : conflicts) {
			EObject first = conflict.mine().get(0);
			List<String> key = new ArrayList<>();
			for (int i = 0; i < conflict.keys().size(); i++) {
				key.add(ConflictChoices.text(first, conflict.keys().get(i), conflict.values().get(i), labels, editors));
			}
			List<Feature> features = new ArrayList<>();
			for (EStructuralFeature feature : differing(conflict)) {
				features.add(new Feature(feature, DisplayNames.name(feature),
						values(conflict.mine(), feature, labels, editors),
						values(conflict.theirs(), feature, labels, editors)));
			}
			made.add(new Row(conflict, String.join(", ", key),
					conflict.owner() == null ? documentName
							: labels.apply(conflict.owner()) + ", " + DisplayNames.name(conflict.reference()),
					conflict.mine().stream().map(labels).collect(Collectors.joining(BETWEEN)),
					conflict.theirs().stream().map(labels).collect(Collectors.joining(BETWEEN)),
					List.copyOf(features)));
		}
		rows = List.copyOf(made);
		choices = new EDocumentKeyConflictChoices(conflicts);
	}

	private static String values(List<EObject> objects, EStructuralFeature feature, Function<Object, String> labels,
			ValueEditors editors) {
		return objects.stream()
				.map(object -> has(object, feature)
						? ConflictChoices.text(object, feature, object.eGet(feature), labels, editors)
						: "")
				.collect(Collectors.joining(BETWEEN));
	}

	/** The stored features whose values aren't the same in all the objects, contained ones compared by content. */
	private static Set<EStructuralFeature> differing(EDocumentKeyConflict conflict) {
		List<EObject> objects = new ArrayList<>(conflict.mine());
		objects.addAll(conflict.theirs());
		Set<EStructuralFeature> features = new LinkedHashSet<>();
		objects.forEach(object -> features.addAll(object.eClass().getEAllStructuralFeatures()));
		features.removeIf(feature -> feature.isDerived() || feature.isTransient()
				|| feature instanceof EReference reference && reference.isContainer());
		features.removeIf(feature -> objects.stream().allMatch(object -> same(objects.get(0), object, feature)));
		return features;
	}

	private static boolean has(EObject object, EStructuralFeature feature) {
		return object.eClass().getEAllStructuralFeatures().contains(feature);
	}

	@SuppressWarnings("unchecked")
	private static boolean same(EObject one, EObject other, EStructuralFeature feature) {
		if (!has(one, feature) || !has(other, feature)) {
			return false;
		}
		Object left = one.eGet(feature);
		Object right = other.eGet(feature);
		if (!(feature instanceof EReference reference) || !reference.isContainment()) {
			return Objects.equals(left, right);
		}
		return feature.isMany() ? EcoreUtil.equals((List<EObject>) left, (List<EObject>) right)
				: EcoreUtil.equals((EObject) left, (EObject) right);
	}

	/** The duplicates, in the order Bindery reports them. */
	public List<Row> getRows() {
		return rows;
	}

	/** What the user chose for a duplicate, or {@code null} while it is undecided. */
	public Resolution getChoice(Row row) {
		return choices.getChoice(row.conflict());
	}

	/**
	 * Whether a choice would work. Keeping all doesn't where the key policy
	 * rejects duplicates; keeping mine or theirs doesn't where all of the
	 * objects are mine, or where the one to keep is inside one that would be
	 * deleted.
	 */
	public boolean canChoose(Row row, Resolution resolution) {
		return choices.canChoose(row.conflict(), resolution);
	}

	/**
	 * Chooses what to keep.
	 *
	 * @throws IllegalArgumentException where {@link #canChoose} says no
	 */
	public void choose(Row row, Resolution resolution) {
		Objects.requireNonNull(resolution, "resolution");
		if (!choices.choose(row.conflict(), resolution)) {
			throw new IllegalArgumentException(resolution + " isn't possible for " + row.key());
		}
	}

	/** What each choice would do to a duplicate, and why one can't be made. */
	public String getNote(Row row) {
		EDocumentKeyConflict conflict = row.conflict();
		boolean mine = canChoose(row, Resolution.KEEP_MINE);
		boolean theirs = canChoose(row, Resolution.KEEP_THEIRS);
		StringJoiner note = new StringJoiner(" ");
		if (conflict.theirs().isEmpty()) {
			note.add("All of them are yours.");
		}
		if (conflict.rejected()) {
			note.add("They can't be committed with the same key.");
		}
		if (mine || theirs) {
			String keep = mine && theirs ? "Keep Mine or Keep Theirs" : mine ? "Keep Mine" : "Keep Theirs";
			note.add(conflict.reference().isContainment()
					? keep + " deletes the others with everything in them. References to them will point to the one kept,"
							+ " but those in documents that aren't open will break."
					: keep + " takes the others out of this list. They stay in the document.");
		} else {
			note.add(conflict.rejected() ? "Cancel, and give one of them another key."
					: "Keep them all, or cancel and give one of them another key.");
		}
		if (mine && conflict.mine().size() > 1 || theirs && conflict.theirs().size() > 1) {
			note.add("Where several are on the side you keep, they still share the key.");
		}
		if (!conflict.theirs().isEmpty() && !(mine && theirs)) {
			note.add("One of them is inside another, which can't be deleted without it.");
		}
		return note.toString();
	}

	/** The choices made, to hand to the document's {@code resolveKeys}. */
	public Map<EDocumentKeyConflict, Resolution> getChoices() {
		return choices.getChoices();
	}
}

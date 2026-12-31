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
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.StringJoiner;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.osgi.util.NLS;

import com.humanfactor.emf.bindery.core.EDocumentKeyConflict;
import com.humanfactor.emf.bindery.core.EDocumentKeyConflict.Difference;
import com.humanfactor.emf.bindery.core.EDocumentKeyConflict.Resolution;
import com.humanfactor.emf.bindery.ui.dialogs.EDocumentKeyConflictChoices;
import com.humanfactor.emf.vernacular.app.ui.messages.Messages;

import com.humanfactor.emf.vernacular.app.ui.shared.ConflictChoices.Feature;
import com.humanfactor.emf.vernacular.edit.DisplayNames;
import com.humanfactor.emf.vernacular.edit.value.ValueEditors;
import com.humanfactor.emf.vernacular.expression.path.KnownValues;

/**
 * What the duplicate keys dialog shows and what the user chooses in it: each
 * key that several objects share, the list they are in, what differs between
 * my objects and theirs, and whether to keep all of them, mine or theirs, or
 * to combine them, with whose value to take where they differ. Nothing is chosen to begin with, since equal keys don't
 * prove that two objects are the same thing; a duplicate left undecided stays.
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

	/**
	 * Something the objects of a duplicate differ in when they are combined.
	 *
	 * @param name     the feature's name, with the key for an entry of a map
	 * @param mine     my objects' values as text
	 * @param theirs   the value of the one of theirs that is kept
	 * @param readOnly whether there is nothing to choose, because the value
	 *                 kept can't be changed; the others are lost
	 */
	public record Value(Difference difference, String name, String mine, String theirs, boolean readOnly) {
	}

	private final List<Row> rows;
	private final Map<Row, List<Value>> values = new HashMap<>();
	private final EDocumentKeyConflictChoices choices;
	private final Function<Object, String> labels;
	private final ValueEditors editors;

	/**
	 * @param conflicts    the duplicates Bindery reports
	 * @param documentName the document's name, for keys compared in all of it
	 * @param labels       each object's label, as the views show it
	 * @param editors      the value editors that turn values into text
	 * @param differences  what combining a duplicate has to ask, as
	 *                     {@code ModelDocument.getKeyDifferences} says; asked
	 *                     once the user wants to combine it
	 */
	public KeyConflictChoices(List<EDocumentKeyConflict> conflicts, String documentName,
			Function<Object, String> labels, ValueEditors editors,
			Function<EDocumentKeyConflict, List<Difference>> differences) {
		Objects.requireNonNull(documentName, "documentName");
		this.labels = Objects.requireNonNull(labels, "labels");
		this.editors = Objects.requireNonNull(editors, "editors");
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
		choices = new EDocumentKeyConflictChoices(conflicts, differences);
	}

	private static String values(List<EObject> objects, EStructuralFeature feature, Function<Object, String> labels,
			ValueEditors editors) {
		return objects.stream()
				.map(object -> has(object, feature)
						? ConflictChoices.text(object, feature, KnownValues.get(object, feature), labels, editors)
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
		Object left = KnownValues.get(one, feature);
		Object right = KnownValues.get(other, feature);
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
	 * deleted. Combining doesn't there either, nor in a list that only refers
	 * to its objects.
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

	/**
	 * What the objects of a duplicate differ in when they are combined. What
	 * only one of them has isn't here: it is kept without asking.
	 */
	public List<Value> getValues(Row row) {
		return values.computeIfAbsent(row, each -> choices.getDifferences(each.conflict()).stream()
				.map(difference -> value(each, difference)).toList());
	}

	private Value value(Row row, Difference difference) {
		String name = DisplayNames.name(difference.feature());
		if (difference.key() != null) {
			name += " " + text(difference.elements().get(0), key(difference), difference.key());
		}
		List<EObject> theirs = row.conflict().theirs();
		return new Value(difference, name,
				row.conflict().mine().stream().map(object -> text(object, difference)).collect(Collectors.joining(BETWEEN)),
				theirs.isEmpty() ? "" : text(theirs.get(0), difference), difference.readOnly());
	}

	private String text(EObject object, Difference difference) {
		if (!has(object, difference.feature())) {
			return "";
		}
		Object value = KnownValues.get(object, difference.feature());
		if (difference.key() == null) {
			return text(object, difference.feature(), value);
		}
		EStructuralFeature key = key(difference);
		return ((List<?>) value).stream().map(EObject.class::cast)
				.filter(entry -> difference.key().equals(entry.eGet(key))).findFirst().map(entry -> {
					EStructuralFeature held = entry.eClass().getEStructuralFeature("value");
					return text(entry, held, entry.eGet(held));
				}).orElseGet(() -> text(object, difference.feature(), null));
	}

	private String text(EObject object, EStructuralFeature feature, Object value) {
		return ConflictChoices.text(object, feature, value, labels, editors);
	}

	private static EStructuralFeature key(Difference difference) {
		return ((EReference) difference.feature()).getEReferenceType().getEStructuralFeature("key");
	}

	/** The object whose value the user takes, or {@code null} while that is undecided. */
	public EObject getTaken(Row row, Value value) {
		return choices.getValue(row.conflict(), value.difference());
	}

	/** Whether an object has a value of its own to take. */
	public boolean canTake(Value value, EObject object) {
		return !value.readOnly() && value.difference().elements().contains(object);
	}

	/**
	 * Takes an object's value when the duplicate is combined.
	 *
	 * @throws IllegalArgumentException where {@link #canTake} says no
	 */
	public void take(Row row, Value value, EObject object) {
		if (!choices.take(row.conflict(), value.difference(), object)) {
			throw new IllegalArgumentException("There is no " + value.name() + " to take from " + object);
		}
	}

	/** The objects that have a value the user can take, mine first. */
	public List<EObject> getSources(Row row) {
		return Stream.concat(row.conflict().mine().stream(), row.conflict().theirs().stream())
				.filter(object -> getValues(row).stream().anyMatch(value -> canTake(value, object))).toList();
	}

	/** Whose an object is: "Mine" or "Theirs", numbered where there are several. */
	public String getWhose(Row row, EObject object) {
		boolean mine = row.conflict().mine().contains(object);
		List<EObject> side = mine ? row.conflict().mine() : row.conflict().theirs();
		// Of several of theirs only the first is combined, so there is no other to tell it from.
		return !mine ? Messages.KeyConflictChoices_theirs : side.size() > 1
				? NLS.bind(Messages.KeyConflictChoices_mineNumbered, side.indexOf(object) + 1)
				: Messages.KeyConflictChoices_mine;
	}

	/** Whether a duplicate is to be combined and a value is still to be chosen. */
	public boolean isIncomplete(Row row) {
		return choices.isIncomplete(row.conflict());
	}

	/** Whether there is a choice to apply, and none lacks a value. */
	public boolean canResolve() {
		return choices.canResolve();
	}

	/** What each choice would do to a duplicate, and why one can't be made. */
	public String getNote(Row row) {
		EDocumentKeyConflict conflict = row.conflict();
		boolean mine = canChoose(row, Resolution.KEEP_MINE);
		boolean theirs = canChoose(row, Resolution.KEEP_THEIRS);
		boolean combined = canChoose(row, Resolution.COMBINE);
		StringJoiner note = new StringJoiner(" ");
		if (conflict.theirs().isEmpty()) {
			note.add(Messages.KeyConflictChoices_allOfThemAreYours);
		}
		if (conflict.rejected()) {
			note.add(Messages.KeyConflictChoices_theyCantBeCommittedWithThe);
		}
		if (mine || theirs) {
			String keep = mine && theirs ? Messages.KeyConflictChoices_keepMineOrKeepTheirs : mine
					? Messages.KeyConflictChoices_keepMine : Messages.KeyConflictChoices_keepTheirs;
			note.add(conflict.reference().isContainment()
					? NLS.bind(Messages.KeyConflictChoices_deletes, keep)
							: NLS.bind(Messages.KeyConflictChoices_takesOut, keep));
		}
		if (combined) {
			note.add(conflict.theirs().isEmpty()
					? Messages.KeyConflictChoices_combineMakesOneOfThemThe
					: Messages.KeyConflictChoices_combineMakesOneOfThemTheirs);
			note.add(Messages.KeyConflictChoices_whereTheyDifferYouChooseWhose);
		}
		if (!mine && !theirs && !combined) {
			note.add(conflict.rejected() ? Messages.KeyConflictChoices_cancelAndGiveOneOfThem
					: Messages.KeyConflictChoices_keepThemAllOrCancelAnd);
		}
		if (mine && conflict.mine().size() > 1 || theirs && conflict.theirs().size() > 1) {
			note.add(Messages.KeyConflictChoices_whereSeveralAreOnTheSide);
		}
		if (!conflict.theirs().isEmpty() && !(mine && theirs)) {
			note.add(Messages.KeyConflictChoices_oneOfThemIsInsideAnother);
		}
		return note.toString();
	}

	/** The values taken for the duplicates to combine, to hand to the document's {@code resolveKeys}. */
	public Map<EDocumentKeyConflict, Map<Difference, EObject>> getTakenValues() {
		return choices.getValues();
	}

	/** The choices made, to hand to the document's {@code resolveKeys}. */
	public Map<EDocumentKeyConflict, Resolution> getChoices() {
		return choices.getChoices();
	}
}

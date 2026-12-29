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
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Function;

import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.edit.DisplayNames;
import com.humanfactor.emf.vernacular.edit.value.ValueEditors;

import com.humanfactor.emf.bindery.core.EDocumentCommit;
import com.humanfactor.emf.vernacular.expression.path.KnownValues;

/**
 * What changed in a shared model between a past commit and now, for the
 * History view's Compare: each object added since, deleted since, or with
 * features changed since, and for a changed object each feature's value then
 * and now as text, as the conflict dialog shows values. Derived, transient
 * and containment features are left out: an object added to or removed from
 * a list is listed itself.
 */
public final class HistoryComparison {

	/** How an object changed between the commit and now. */
	public enum Change {
		/** Added since the commit. */
		ADDED,
		/** Deleted since the commit. */
		DELETED,
		/** Its features changed since the commit. */
		CHANGED
	}

	/** One feature that changed, with its value then and now as text. */
	public record Feature(EStructuralFeature feature, String name, String then, String now) {
	}

	/**
	 * One object that changed.
	 *
	 * @param now  the object now, or {@code null} if it was deleted
	 * @param then the object as the commit left it, or {@code null} if it was
	 *             added since; it can be read only while the past document is
	 *             open, which
	 *             {@link HistoryComparison#compare(ModelDocument, EDocumentCommit, Function, ValueEditors, Consumer)}
	 *             closes before it returns
	 */
	public record Row(EObject now, EObject then, String label, Change change, List<Feature> features) {
	}

	private final List<Row> rows;

	private HistoryComparison(List<Row> rows) {
		this.rows = List.copyOf(rows);
	}

	/**
	 * Compares a past commit's model with the model now.
	 *
	 * @param past    a document showing the model as a commit left it
	 *                ({@link ModelDocument#openPast})
	 * @param present the document of the model now
	 * @param labels  each object's label, as the views show it
	 * @param editors the value editors that turn values into text
	 */
	public static HistoryComparison compare(ModelDocument past, ModelDocument present, Function<Object, String> labels,
			ValueEditors editors) {
		Objects.requireNonNull(past, "past");
		Objects.requireNonNull(present, "present");
		List<Row> rows = new ArrayList<>();
		for (EObject now : all(present.getRoot())) {
			EObject then = present.getCounterpart(now, past);
			if (then == null) {
				rows.add(new Row(now, null, labels.apply(now), Change.ADDED, List.of()));
				continue;
			}
			List<Feature> features = new ArrayList<>();
			for (EStructuralFeature feature : now.eClass().getEAllStructuralFeatures()) {
				if (!compared(feature)) {
					continue;
				}
				Object nowValue = KnownValues.get(now, feature);
				Object thenValue = KnownValues.get(then, feature);
				if (!same(feature, thenValue, nowValue, past, present)) {
					features.add(new Feature(feature, DisplayNames.name(feature),
							ConflictChoices.text(then, feature, thenValue, labels, editors),
							ConflictChoices.text(now, feature, nowValue, labels, editors)));
				}
			}
			if (!features.isEmpty()) {
				rows.add(new Row(now, then, labels.apply(now), Change.CHANGED, List.copyOf(features)));
			}
		}
		for (EObject then : all(past.getRoot())) {
			if (past.getCounterpart(then, present) == null) {
				rows.add(new Row(null, then, labels.apply(then), Change.DELETED, List.of()));
			}
		}
		return new HistoryComparison(rows);
	}

	/**
	 * Opens the model as a commit left it, compares it with the model now,
	 * and closes it again.
	 *
	 * @param document the document of the model now, or one showing it as
	 *                 another commit left it
	 * @return the comparison, or {@code null} after reporting why the commit
	 *         couldn't be opened to {@code failed}
	 */
	public static HistoryComparison compare(ModelDocument document, EDocumentCommit commit,
			Function<Object, String> labels, ValueEditors editors, Consumer<Diagnostic> failed) {
		ModelDocument present = document.getPresent() != null ? document.getPresent() : document;
		ModelDocument past = present.newDocument();
		Diagnostic opened = past.openPast(present, commit);
		if (opened.getSeverity() >= Diagnostic.ERROR) {
			failed.accept(opened);
			return null;
		}
		try {
			return compare(past, present, labels, editors);
		} finally {
			past.close();
		}
	}

	/** The root and everything it contains, in tree order. */
	private static List<EObject> all(EObject root) {
		List<EObject> all = new ArrayList<>();
		if (root != null) {
			all.add(root);
			for (Iterator<EObject> contents = root.eAllContents(); contents.hasNext();) {
				all.add(contents.next());
			}
		}
		return all;
	}

	/** Whether a feature is compared: stored, not derived, and not a containment or its container. */
	private static boolean compared(EStructuralFeature feature) {
		if (feature.isDerived() || feature.isTransient() || feature.isVolatile()) {
			return false;
		}
		return !(feature instanceof EReference reference) || !reference.isContainment() && !reference.isContainer();
	}

	/** Whether a feature's value then and now are the same: references by the identity of the objects. */
	private static boolean same(EStructuralFeature feature, Object then, Object now, ModelDocument past,
			ModelDocument present) {
		if (feature instanceof EAttribute) {
			return Objects.equals(then, now);
		}
		if (then instanceof Collection<?> thens && now instanceof Collection<?> nows) {
			if (thens.size() != nows.size()) {
				return false;
			}
			Iterator<?> each = nows.iterator();
			for (Object one : thens) {
				if (!sameObject(one, each.next(), past, present)) {
					return false;
				}
			}
			return true;
		}
		return sameObject(then, now, past, present);
	}

	private static boolean sameObject(Object then, Object now, ModelDocument past, ModelDocument present) {
		if (then == null || now == null) {
			return then == now;
		}
		if (!(then instanceof EObject thenObject) || !(now instanceof EObject nowObject)) {
			return Objects.equals(then, now);
		}
		EObject counterpart = past.getCounterpart(thenObject, present);
		// An object outside the shared model, such as in another resource, has no counterpart: compare it as is.
		return counterpart != null ? counterpart == nowObject : thenObject == nowObject;
	}

	/** The objects that changed: those of the model now in tree order, then those deleted since. */
	public List<Row> getRows() {
		return rows;
	}

	/** Whether nothing compared changed between the commit and now. */
	public boolean isEmpty() {
		return rows.isEmpty();
	}
}

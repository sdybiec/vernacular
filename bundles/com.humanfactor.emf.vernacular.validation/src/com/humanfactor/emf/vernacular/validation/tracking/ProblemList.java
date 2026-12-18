/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.validation.tracking;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.ResourceSet;
import com.humanfactor.emf.vernacular.validation.RuleDiagnostic;
import com.humanfactor.emf.vernacular.validation.fix.Fix;

/**
 * A flat, sorted list of the problems a {@link ValidationTracker} has found,
 * kept up to date as the model changes. This is the model behind a problems
 * view: the worst problems come first, then problems in model order.
 * <p>
 * Like the tracker, a problem list is not thread safe; use it on the thread
 * that changes the model.
 */
public final class ProblemList {

	/**
	 * One problem: a single diagnostic without children.
	 *
	 * @param object   the object the problem is about
	 * @param feature  the feature the problem is about, or {@code null} if it is
	 *                 about the whole object
	 * @param severity {@link Diagnostic#INFO}, {@link Diagnostic#WARNING} or
	 *                 {@link Diagnostic#ERROR}
	 * @param message  the message for the user
	 * @param ruleId   the id of the rule that found it, or {@code null} for
	 *                 other checks, such as EMF's structural constraints
	 * @param source   the diagnostic's source
	 * @param fixes    the fixes offered, best first; empty if there are none
	 */
	public record Problem(EObject object, EStructuralFeature feature, int severity, String message, String ruleId,
			String source, List<Fix> fixes) {

		public Problem {
			fixes = List.copyOf(fixes);
		}

		/** Whether the problem can be fixed by choosing a fix. */
		public boolean hasFixes() {
			return !fixes.isEmpty();
		}
	}

	/** Told when the list changes. */
	public interface Listener {
		void problemsChanged(ProblemList problems);
	}

	private final ValidationTracker tracker;
	private final Map<EObject, List<Problem>> byObject = new IdentityHashMap<>();
	private final List<Listener> listeners = new CopyOnWriteArrayList<>();
	private final ValidationListener trackerListener = new ValidationListener() {
		@Override
		public void diagnosticChanged(EObject object, Diagnostic oldDiagnostic, Diagnostic newDiagnostic) {
			update(object, newDiagnostic);
			fireChanged();
		}
	};
	private List<Problem> sorted;
	private boolean disposed;

	/** Creates a list holding the tracker's current problems, kept up to date. */
	public ProblemList(ValidationTracker tracker) {
		this.tracker = tracker;
		for (EObject object : tracker.getObjectsWithProblems()) {
			update(object, tracker.getDiagnostic(object));
		}
		tracker.addListener(trackerListener);
	}

	public ValidationTracker getTracker() {
		return tracker;
	}

	/** Returns the problems, worst first and then in model order. */
	public List<Problem> getProblems() {
		if (sorted == null) {
			List<Problem> all = new ArrayList<>();
			byObject.values().forEach(all::addAll);
			Map<EObject, List<Integer>> paths = new IdentityHashMap<>();
			all.sort(Comparator.comparingInt(Problem::severity).reversed()
					.thenComparing(problem -> paths.computeIfAbsent(problem.object(), ProblemList::path),
							ProblemList::comparePaths));
			sorted = Collections.unmodifiableList(all);
		}
		return sorted;
	}

	/** Returns the number of problems with the given severity. */
	public int count(int severity) {
		int count = 0;
		for (List<Problem> problems : byObject.values()) {
			for (Problem problem : problems) {
				if (problem.severity() == severity) {
					count++;
				}
			}
		}
		return count;
	}

	/** Returns the number of problems. */
	public int size() {
		int size = 0;
		for (List<Problem> problems : byObject.values()) {
			size += problems.size();
		}
		return size;
	}

	public void addListener(Listener listener) {
		listeners.add(listener);
	}

	public void removeListener(Listener listener) {
		listeners.remove(listener);
	}

	/** Stops following the tracker. */
	public void dispose() {
		if (!disposed) {
			disposed = true;
			tracker.removeListener(trackerListener);
			listeners.clear();
		}
	}

	/**
	 * Breaks a diagnostic into problems: every descendant without children whose
	 * severity is info or worse.
	 *
	 * @param owner the object the diagnostic was produced for, used when the
	 *              diagnostic does not name one
	 */
	public static List<Problem> problems(EObject owner, Diagnostic diagnostic) {
		List<Problem> problems = new ArrayList<>();
		collect(owner, diagnostic, problems);
		return problems;
	}

	private void update(EObject object, Diagnostic diagnostic) {
		List<Problem> problems = diagnostic == null ? List.of() : problems(object, diagnostic);
		if (problems.isEmpty()) {
			byObject.remove(object);
		} else {
			byObject.put(object, problems);
		}
		sorted = null;
	}

	private void fireChanged() {
		for (Listener listener : listeners) {
			listener.problemsChanged(this);
		}
	}

	private static void collect(EObject owner, Diagnostic diagnostic, List<Problem> problems) {
		if (diagnostic.getSeverity() < Diagnostic.INFO) {
			return;
		}
		if (diagnostic.getChildren().isEmpty()) {
			problems.add(toProblem(owner, diagnostic));
			return;
		}
		for (Diagnostic child : diagnostic.getChildren()) {
			collect(owner, child, problems);
		}
	}

	private static Problem toProblem(EObject owner, Diagnostic diagnostic) {
		EObject object = null;
		EStructuralFeature feature = null;
		String ruleId = null;
		List<Fix> fixes = List.of();
		if (diagnostic instanceof RuleDiagnostic rule) {
			object = rule.getObject();
			feature = rule.getFeature();
			ruleId = rule.getRuleId();
			fixes = rule.getFixes();
		} else {
			for (Object data : diagnostic.getData()) {
				if (object == null && data instanceof EObject eObject) {
					object = eObject;
				} else if (feature == null && data instanceof EStructuralFeature structuralFeature) {
					feature = structuralFeature;
				}
			}
		}
		int severity = Math.min(diagnostic.getSeverity(), Diagnostic.ERROR);
		return new Problem(object != null ? object : owner, feature, severity, diagnostic.getMessage(), ruleId,
				diagnostic.getSource(), fixes);
	}

	/** The object's position in its model: resource, then containment indexes. */
	private static List<Integer> path(EObject object) {
		List<Integer> path = new ArrayList<>();
		EObject current = object;
		while (current.eContainer() != null) {
			EObject container = current.eContainer();
			EStructuralFeature feature = current.eContainingFeature();
			int featureIndex = container.eClass().getFeatureID(feature);
			int index = feature.isMany() ? ((List<?>) container.eGet(feature, false)).indexOf(current) : 0;
			path.add(0, index);
			path.add(0, featureIndex);
			current = container;
		}
		Resource resource = current.eResource();
		if (resource != null) {
			path.add(0, resource.getContents().indexOf(current));
			ResourceSet resourceSet = resource.getResourceSet();
			path.add(0, resourceSet == null ? 0 : resourceSet.getResources().indexOf(resource));
		} else {
			path.add(0, -1);
			path.add(0, System.identityHashCode(current));
		}
		return path;
	}

	private static int comparePaths(List<Integer> a, List<Integer> b) {
		for (int i = 0; i < Math.min(a.size(), b.size()); i++) {
			int compare = Integer.compare(a.get(i), b.get(i));
			if (compare != 0) {
				return compare;
			}
		}
		return Integer.compare(a.size(), b.size());
	}
}

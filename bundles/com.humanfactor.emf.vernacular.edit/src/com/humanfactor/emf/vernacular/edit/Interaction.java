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
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.util.EcoreUtil;
import com.humanfactor.emf.vernacular.edit.action.ObjectAction;
import com.humanfactor.emf.vernacular.edit.action.SetValues;
import com.humanfactor.emf.vernacular.edit.file.FileSettings;
import com.humanfactor.emf.vernacular.edit.policy.CopyPolicy;
import com.humanfactor.emf.vernacular.edit.policy.DropPolicy;
import com.humanfactor.emf.vernacular.edit.policy.PastePolicy;

/**
 * What users can do with model objects: the {@link ObjectAction}s offered for
 * a selection. Like {@link Presentation}, it reads code first, then the
 * Vernacular model files registered on a model's package, then the model's
 * {@value #ACTIONS} annotations:
 *
 * <pre>
 * actions = "Mark as Lost: lost = true when not lost; Found: lost = false when lost"
 * </pre>
 *
 * An action declared on a class applies to its subclasses too. Where two
 * actions offered for a selection have the same id, the first found is kept:
 * code, then files, then annotations, and a class's own before its
 * superclasses'.
 */
public final class Interaction {

	/** Annotation key, on {@value Presentation#SOURCE}, for a class's set-value actions. */
	public static final String ACTIONS = "actions";

	private final boolean useAnnotations;
	private final List<ObjectAction> actions = new ArrayList<>();
	private final Map<EClass, DropPolicy> dropPolicies = new LinkedHashMap<>();
	private final Map<EClass, CopyPolicy> copyPolicies = new LinkedHashMap<>();
	private final Map<EClass, PastePolicy> pastePolicies = new LinkedHashMap<>();
	private boolean commitComment;

	private Interaction(boolean useAnnotations) {
		this.useAnnotations = useAnnotations;
	}

	/** Actions from code, the model's Vernacular model files and its annotations. */
	public static Interaction fromAnnotations() {
		return new Interaction(true);
	}

	/** Actions from code only. */
	public static Interaction empty() {
		return new Interaction(false);
	}

	/** Adds an action, offered wherever it applies. */
	public Interaction action(ObjectAction action) {
		actions.add(action);
		return this;
	}

	/**
	 * Adds set-value actions on a class, in the annotation's syntax.
	 *
	 * @throws IllegalArgumentException if one is wrong
	 */
	public Interaction actions(EClass eClass, String spec) {
		actions.addAll(SetValues.parseList(eClass, spec));
		return this;
	}

	/**
	 * Sets what dropping objects on an object of a class (or a subclass), or on
	 * one of its group nodes, does. The editing domain asks the policy before
	 * the item providers.
	 */
	public Interaction drop(EClass eClass, DropPolicy policy) {
		dropPolicies.put(eClass, policy);
		return this;
	}

	/** Sets what a copy of an object of a class (or a subclass) contains and how it is set up. */
	public Interaction copy(EClass eClass, CopyPolicy policy) {
		copyPolicies.put(eClass, policy);
		return this;
	}

	/** Sets what may be pasted into an object of a class (or a subclass), and what changes on the way in. */
	public Interaction paste(EClass eClass, PastePolicy policy) {
		pastePolicies.put(eClass, policy);
		return this;
	}

	/** The drop policy for a class: its own, or its nearest superclass's; or {@code null}. */
	public DropPolicy getDropPolicy(EClass eClass) {
		return nearest(dropPolicies, eClass);
	}

	/** The copy policy for a class: its own, or its nearest superclass's; or {@code null}. */
	public CopyPolicy getCopyPolicy(EClass eClass) {
		return nearest(copyPolicies, eClass);
	}

	/** The paste policy for a class: its own, or its nearest superclass's; or {@code null}. */
	public PastePolicy getPastePolicy(EClass eClass) {
		return nearest(pastePolicies, eClass);
	}

	/**
	 * Whether Commit asks for a comment to record with a shared model's
	 * commit, which its history then shows (ON-06); by default it doesn't.
	 */
	public Interaction commitComment(boolean ask) {
		this.commitComment = ask;
		return this;
	}

	/** Whether Commit asks for a comment; see {@link #commitComment(boolean)}. */
	public boolean isCommitComment() {
		return commitComment;
	}

	/** Whether any drop, copy or paste policy is set. */
	public boolean hasPolicies() {
		return !dropPolicies.isEmpty() || !copyPolicies.isEmpty() || !pastePolicies.isEmpty();
	}

	/** The entry for a class, else for the nearest of its superclasses, breadth first. */
	private static <T> T nearest(Map<EClass, T> policies, EClass eClass) {
		if (policies.isEmpty() || eClass == null) {
			return null;
		}
		List<EClass> level = List.of(eClass);
		java.util.Set<EClass> seen = new java.util.HashSet<>();
		while (!level.isEmpty()) {
			for (EClass candidate : level) {
				T policy = policies.get(candidate);
				if (policy != null) {
					return policy;
				}
			}
			List<EClass> next = new ArrayList<>();
			for (EClass candidate : level) {
				for (EClass superType : candidate.getESuperTypes()) {
					if (seen.add(superType)) {
						next.add(superType);
					}
				}
			}
			level = next;
		}
		return null;
	}

	/** The actions added in code. */
	public List<ObjectAction> getActions() {
		return List.copyOf(actions);
	}

	/** The action with an id that is offered for a selection, or {@code null}. */
	public ObjectAction getAction(String id, List<EObject> selection) {
		return getActions(selection).stream().filter(action -> action.getId().equals(id)).findFirst().orElse(null);
	}

	/**
	 * The actions offered for a selection: those that apply to every object
	 * and are visible, once per id, ordered by group, order and label.
	 *
	 * @throws IllegalArgumentException if an {@value #ACTIONS} annotation is
	 *                                  wrong
	 */
	public List<ObjectAction> getActions(List<EObject> selection) {
		if (selection.isEmpty()) {
			return List.of();
		}
		Map<String, ObjectAction> byId = new LinkedHashMap<>();
		List<ObjectAction> candidates = new ArrayList<>(actions);
		candidates.addAll(declaredActions(selection.get(0).eClass()));
		for (ObjectAction action : candidates) {
			if (!byId.containsKey(action.getId()) && action.appliesTo(selection)) {
				byId.put(action.getId(), action);
			}
		}
		List<ObjectAction> offered = new ArrayList<>(byId.values());
		offered.sort(Comparator.comparing((ObjectAction a) -> a.getGroup() == null ? "" : a.getGroup())
				.thenComparingInt(ObjectAction::getOrder).thenComparing(ObjectAction::getLabel));
		return offered;
	}

	/** The actions a class and its superclasses declare in files and annotations. */
	private List<ObjectAction> declaredActions(EClass eClass) {
		if (!useAnnotations) {
			return List.of();
		}
		List<ObjectAction> result = new ArrayList<>(ownDeclared(eClass));
		for (EClass superType : eClass.getEAllSuperTypes()) {
			result.addAll(ownDeclared(superType));
		}
		return result;
	}

	private static List<ObjectAction> ownDeclared(EClass eClass) {
		List<ObjectAction> own = new ArrayList<>();
		FileSettings settings = FileSettings.of(eClass);
		if (settings != null) {
			own.addAll(settings.getActions(eClass));
		}
		String annotation = EcoreUtil.getAnnotation(eClass, Presentation.SOURCE, ACTIONS);
		if (annotation != null) {
			own.addAll(SetValues.parseList(eClass, annotation));
		}
		return own;
	}
}

/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit.delete;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

import org.eclipse.emf.common.notify.Notifier;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature.Setting;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.ResourceSet;
import org.eclipse.emf.ecore.util.ECrossReferenceAdapter;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.edit.domain.AdapterFactoryEditingDomain;
import org.eclipse.osgi.util.NLS;
import com.humanfactor.emf.vernacular.edit.DisplayNames;
import com.humanfactor.emf.vernacular.edit.FeatureGroup;
import com.humanfactor.emf.vernacular.edit.FeatureMaps;
import com.humanfactor.emf.vernacular.edit.Partition;
import com.humanfactor.emf.vernacular.edit.delete.DeletionRules.Action;
import com.humanfactor.emf.vernacular.edit.messages.Messages;

/**
 * What deleting some objects would do, worked out without changing anything:
 * which objects go (the selection, their contents, and objects that cascade),
 * which references to them are cleared, and which references forbid the
 * deletion. Show it to the user before deleting; {@link SafeDeleteCommand}
 * carries it out.
 * <p>
 * References are found in a resource set (through its
 * {@link ECrossReferenceAdapter} if it has one) and in the trees of any
 * selected objects outside it.
 */
public final class DeletionPlan {

	/** A reference from {@code object} to {@code target}, an object being deleted. */
	public record Usage(EObject object, EReference reference, EObject target) {
	}

	/** An object deleted because of its rule for a reference to a deleted object. */
	/**
	 * An object the deletion would change that can't be changed now, such as
	 * one another user has locked, and why: a phrase that completes
	 * "{label} is …".
	 */
	public record Refusal(EObject target, EObject object, String reason) {
	}

	public record Cascade(EObject object, Usage cause) {
	}

	private final List<EObject> selected;
	private final Set<EObject> deleted = new LinkedHashSet<>();
	private final List<Cascade> cascades = new ArrayList<>();
	private final List<Usage> cleared = new ArrayList<>();
	private final List<Usage> vetoes = new ArrayList<>();
	private final List<EObject> roots = new ArrayList<>();
	private final List<Refusal> refusals = new ArrayList<>();

	private DeletionPlan(List<EObject> selected) {
		this.selected = selected;
	}

	/**
	 * Plans the deletion of a selection. Group and partition nodes in it stand
	 * for their values; anything that is not a model object is ignored.
	 *
	 * @param resourceSet where to look for references; may be {@code null}
	 * @throws IllegalArgumentException if a deletion rule is malformed
	 */
	public static DeletionPlan create(Collection<?> selection, DeletionRules rules, ResourceSet resourceSet) {
		return create(selection, rules, resourceSet, object -> null);
	}

	/**
	 * Plans the deletion of a selection, refused if it would change an object
	 * that {@code guard} says can't be changed now: a deleted object, the
	 * container it is removed from, or an object whose reference is cleared.
	 * An object that is {@linkplain #isFixed fixed} in its container is always
	 * refused.
	 *
	 * @param guard why an object can't be changed, or {@code null} if it can
	 */
	public static DeletionPlan create(Collection<?> selection, DeletionRules rules, ResourceSet resourceSet,
			Function<EObject, String> guard) {
		DeletionPlan plan = new DeletionPlan(expand(selection));
		plan.work(rules, scope(plan.selected, resourceSet), resourceSet);
		plan.guard(guard);
		return plan;
	}

	private void guard(Function<EObject, String> guard) {
		Set<EObject> refused = new java.util.HashSet<>();
		for (EObject object : deleted) {
			refuse(guard, object, object, refused);
		}
		for (EObject root : roots) {
			if (isFixed(root) && refused.add(root)) {
				refusals.add(new Refusal(root, root, FIXED));
			}
			refuse(guard, root, root.eContainer(), refused);
		}
		for (Usage usage : cleared) {
			refuse(guard, usage.target(), usage.object(), refused);
		}
	}

	private void refuse(Function<EObject, String> guard, EObject target, EObject object, Set<EObject> refused) {
		if (object != null && !refused.contains(object)) {
			String reason = guard.apply(object);
			if (reason != null) {
				refused.add(object);
				refusals.add(new Refusal(target, object, reason));
			}
		}
	}

	/** Why an object can't be taken out of a list the model says can't change. */
	private static final String FIXED = Messages.DeletionPlan_fixed;

	/**
	 * Whether the model fixes an object in its container: the containment
	 * reference that holds it is not changeable, so the object can't be
	 * deleted, cut or moved.
	 */
	public static boolean isFixed(EObject object) {
		return object.eContainer() != null && !object.eContainmentFeature().isChangeable();
	}

	/** The model objects a selection stands for, in order, once each. */
	public static List<EObject> expand(Collection<?> selection) {
		Set<EObject> objects = new LinkedHashSet<>();
		for (Object item : selection) {
			Object value = AdapterFactoryEditingDomain.unwrap(item);
			if (value instanceof FeatureGroup group) {
				objects.addAll(group.getValues());
			} else if (value instanceof Partition partition) {
				objects.addAll(partition.getValues());
			} else if (value instanceof EObject eObject) {
				objects.add(eObject);
			}
		}
		return new ArrayList<>(objects);
	}

	private static Collection<Notifier> scope(List<EObject> objects, ResourceSet resourceSet) {
		Set<Notifier> scope = new LinkedHashSet<>();
		if (resourceSet != null) {
			scope.add(resourceSet);
		}
		for (EObject object : objects) {
			Resource resource = object.eResource();
			if (resource == null) {
				scope.add(EcoreUtil.getRootContainer(object));
			} else if (resource.getResourceSet() != resourceSet || resourceSet == null) {
				scope.add(resource.getResourceSet() != null ? resource.getResourceSet() : resource);
			}
		}
		return scope;
	}

	private void work(DeletionRules rules, Collection<Notifier> scope, ResourceSet resourceSet) {
		List<EObject> added = new ArrayList<>();
		for (EObject object : selected) {
			addWithContents(object, added);
		}
		List<Usage> usages = new ArrayList<>();
		while (!added.isEmpty()) {
			List<EObject> batch = added;
			added = new ArrayList<>();
			for (Usage usage : findUsages(batch, scope, resourceSet)) {
				usages.add(usage);
				if (!deleted.contains(usage.object()) && rules.getAction(usage.reference()) == Action.CASCADE) {
					cascades.add(new Cascade(usage.object(), usage));
					addWithContents(usage.object(), added);
				}
			}
		}
		for (Usage usage : usages) {
			if (deleted.contains(usage.object())) {
				continue;
			}
			if (rules.getAction(usage.reference()) == Action.RESTRICT) {
				vetoes.add(usage);
			} else {
				cleared.add(usage);
			}
		}
		for (EObject object : deleted) {
			if (object.eContainer() == null || !deleted.contains(object.eContainer())) {
				roots.add(object);
			}
		}
	}

	private void addWithContents(EObject object, List<EObject> added) {
		if (deleted.add(object)) {
			added.add(object);
		}
		for (Iterator<EObject> contents = object.eAllContents(); contents.hasNext();) {
			EObject content = contents.next();
			if (deleted.add(content)) {
				added.add(content);
			}
		}
	}

	private static List<Usage> findUsages(List<EObject> targets, Collection<Notifier> scope,
			ResourceSet resourceSet) {
		List<Usage> usages = new ArrayList<>();
		ECrossReferenceAdapter adapter = resourceSet == null ? null
				: ECrossReferenceAdapter.getCrossReferenceAdapter(resourceSet);
		if (adapter != null && scope.size() == 1) {
			for (EObject target : targets) {
				for (Setting setting : adapter.getInverseReferences(target, true)) {
					addUsage(usages, setting, target);
				}
			}
		} else {
			Map<EObject, Collection<Setting>> found = EcoreUtil.UsageCrossReferencer.findAll(targets, scope);
			for (EObject target : targets) {
				for (Setting setting : found.getOrDefault(target, List.of())) {
					addUsage(usages, setting, target);
				}
			}
		}
		return usages;
	}

	private static void addUsage(List<Usage> usages, Setting setting, EObject target) {
		if (setting.getEStructuralFeature() instanceof EReference reference && !reference.isContainment()
				&& !reference.isContainer() && reference.isChangeable() && !FeatureMaps.isComputed(reference)) {
			usages.add(new Usage(setting.getEObject(), reference, target));
		}
	}

	/** The model objects the user chose to delete. */
	public List<EObject> getSelected() {
		return List.copyOf(selected);
	}

	/** Every object that goes, contents and cascades included. */
	public Set<EObject> getDeleted() {
		return java.util.Collections.unmodifiableSet(deleted);
	}

	/** The deleted objects whose containers stay: these are removed from their containers. */
	public List<EObject> getRoots() {
		return List.copyOf(roots);
	}

	/** Objects deleted because they refer to deleted objects through cascading references. */
	public List<Cascade> getCascades() {
		return List.copyOf(cascades);
	}

	/** References from staying objects to deleted ones, which are cleared. */
	public List<Usage> getClearedReferences() {
		return List.copyOf(cleared);
	}

	/** References from staying objects that forbid the deletion. */
	public List<Usage> getVetoes() {
		return List.copyOf(vetoes);
	}

	/** Objects the deletion would change that can't be changed now, such as locked ones. */
	public List<Refusal> getRefusals() {
		return List.copyOf(refusals);
	}

	/** Whether the deletion may go ahead: something is deleted and nothing forbids it. */
	public boolean isAllowed() {
		return !selected.isEmpty() && vetoes.isEmpty() && refusals.isEmpty();
	}

	/**
	 * Describes the plan in sentences for the user, one per effect: what is
	 * refused, what is deleted, and which references are cleared.
	 *
	 * @param labels the objects' labels, as the user sees them
	 */
	public List<String> describe(Function<Object, String> labels) {
		List<String> lines = new ArrayList<>();
		for (Refusal refusal : refusals) {
			lines.add(refusal.object() == refusal.target() ? NLS.bind(Messages.DeletionPlan_refused,
					labels.apply(refusal.target()), refusal.reason()) : NLS.bind(Messages.DeletionPlan_refusedFor,
					new Object[] { labels.apply(refusal.target()), labels.apply(refusal.object()), refusal.reason() }));
		}
		for (Usage veto : vetoes) {
			lines.add(NLS.bind(Messages.DeletionPlan_vetoed, new Object[] { labels.apply(veto.target()),
					name(veto.reference()), labels.apply(veto.object()) }));
		}
		for (EObject object : selected) {
			lines.add(NLS.bind(Messages.DeletionPlan_delete, labels.apply(object)));
		}
		for (Cascade cascade : cascades) {
			lines.add(NLS.bind(Messages.DeletionPlan_alsoDelete, new Object[] { labels.apply(cascade.object()),
					name(cascade.cause().reference()), labels.apply(cascade.cause().target()) }));
		}
		for (Usage usage : cleared) {
			lines.add(usage.reference().isMany()
					? NLS.bind(Messages.DeletionPlan_removeFrom, new Object[] { labels.apply(usage.target()),
							name(usage.reference()), labels.apply(usage.object()) })
							: NLS.bind(Messages.DeletionPlan_clear, new Object[] { name(usage.reference()),
							labels.apply(usage.object()), labels.apply(usage.target()) }));
		}
		return lines;
	}

	private static String name(EReference reference) {
		return DisplayNames.name(reference).toLowerCase(java.util.Locale.ROOT);
	}
}

/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit.init;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BiFunction;
import java.util.function.Predicate;

import org.eclipse.emf.common.notify.Notifier;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.ecore.util.InternalEList;
import org.eclipse.osgi.util.NLS;

import com.humanfactor.emf.bindery.keys.EDocumentDuplicateKey;
import com.humanfactor.emf.bindery.keys.EDocumentKeyCheck;
import com.humanfactor.emf.bindery.keys.EDocumentKeyPolicies;
import com.humanfactor.emf.bindery.keys.EDocumentKeyPolicy;
import com.humanfactor.emf.bindery.keys.EDocumentKeyPolicy.Scope;
import com.humanfactor.emf.vernacular.edit.DisplayNames;
import com.humanfactor.emf.vernacular.edit.messages.Messages;

/**
 * Finds objects that already have the key of the object in a form, in the lists
 * that hold it: the one it is contained in or will be added to, and those at
 * the other end of its own references. It loads nothing.
 */
final class KeyChecks {

	/** A list an object is in, or will be. */
	private record Holder(EObject owner, EReference reference) {
	}

	private final EDocumentKeyPolicies policies;
	private final EObject object;
	private final BiFunction<EAttribute, Object, String> text;
	private Holder target;
	private Notifier document;
	private EDocumentKeyPolicy across;
	private Set<EObject> elementsAcross;

	/** @param text how a key's value is shown */
	KeyChecks(EDocumentKeyPolicies policies, EObject object, BiFunction<EAttribute, Object, String> text) {
		this.policies = policies;
		this.object = object;
		this.text = text;
	}

	/**
	 * Says which list a new object will be added to.
	 *
	 * @param document where to compare a key that is unique in the whole
	 *                 document; read once, since nothing else changes while a
	 *                 new object is filled in
	 */
	void setTarget(EObject owner, EReference reference, Notifier document) {
		target = new Holder(owner, reference);
		this.document = document;
	}

	/** The keys that other objects have too, of the policies wanted. */
	List<KeyProblem> find(Predicate<EDocumentKeyPolicy> wanted) {
		List<KeyProblem> problems = new ArrayList<>();
		for (Holder holder : holders()) {
			EDocumentKeyPolicy policy = policies.getPolicy(holder.reference()).filter(wanted).orElse(null);
			Set<EObject> elements = policy == null ? null : elements(holder, policy);
			if (elements == null) {
				continue;
			}
			elements.add(object);
			for (EDocumentDuplicateKey duplicate : EDocumentKeyCheck.checkElements(policy, holder.owner(), elements)) {
				if (duplicate.elements().contains(object)) {
					EObject other = duplicate.elements().stream().filter(each -> each != object).findFirst().orElseThrow();
					problems.add(new KeyProblem(policy, other, message(policy, other)));
				}
			}
		}
		return problems;
	}

	private List<Holder> holders() {
		Set<Holder> holders = new LinkedHashSet<>();
		if (target != null) {
			holders.add(target);
		}
		if (object.eContainer() != null) {
			holders.add(new Holder(object.eContainer(), object.eContainmentFeature()));
		}
		for (EReference reference : object.eClass().getEAllReferences()) {
			EReference list = reference.getEOpposite();
			if (list == null || !list.isMany() || reference.isContainer()) {
				continue;
			}
			Object owners = object.eGet(reference, false);
			for (Object owner : reference.isMany() ? (Collection<?>) owners : owners == null ? List.of() : List.of(owners)) {
				if (owner instanceof EObject held && !held.eIsProxy()) {
					holders.add(new Holder(held, list));
				}
			}
		}
		return holders.stream().filter(holder -> holder.reference().isMany()).toList();
	}

	/**
	 * The elements to compare the object with, or {@code null} for an existing
	 * object whose key is compared across the document: validation finds those,
	 * and a form would read the whole document at every change.
	 */
	private Set<EObject> elements(Holder holder, EDocumentKeyPolicy policy) {
		if (policy.scope() == Scope.OWNER) {
			Set<EObject> elements = new LinkedHashSet<>();
			collect(holder.owner(), holder.reference(), elements);
			return elements;
		}
		if (!holder.equals(target) || document == null) {
			return null;
		}
		if (across != policy) {
			across = policy;
			elementsAcross = new LinkedHashSet<>();
			for (Iterator<Object> all = EcoreUtil.getAllContents(List.of(document), false); all.hasNext();) {
				if (all.next() instanceof EObject owner && policy.reference().getEContainingClass().isInstance(owner)) {
					collect(owner, policy.reference(), elementsAcross);
				}
			}
		}
		return new LinkedHashSet<>(elementsAcross);
	}

	private static void collect(EObject owner, EReference reference, Set<EObject> elements) {
		List<?> list = (List<?>) owner.eGet(reference, false);
		Iterator<?> each = list instanceof InternalEList<?> internal ? internal.basicIterator() : list.iterator();
		while (each.hasNext()) {
			if (each.next() instanceof EObject element && !element.eIsProxy()) {
				elements.add(element);
			}
		}
	}

	private String message(EDocumentKeyPolicy policy, EObject other) {
		String keys = policy.keys().stream()
				.map(key -> NLS.bind(Messages.KeyChecks_value, DisplayNames.name(key), text.apply(key, object.eGet(key))))
				.reduce((first, next) -> NLS.bind(Messages.KeyChecks_and, first, next)).orElse("");
		return policy.keys().size() == 1 ? NLS.bind(Messages.KeyChecks_used, keys, DisplayNames.name(other.eClass()))
				: NLS.bind(Messages.KeyChecks_usedTogether, keys, DisplayNames.name(other.eClass()));
	}
}

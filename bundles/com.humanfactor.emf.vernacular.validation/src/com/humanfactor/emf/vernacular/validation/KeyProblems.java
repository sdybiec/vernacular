/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.validation;

import java.util.ArrayList;
import java.util.Collection;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.eclipse.emf.common.notify.Notifier;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.ResourceSet;
import org.eclipse.emf.ecore.util.EObjectValidator;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.osgi.util.NLS;

import com.humanfactor.emf.bindery.keys.EDocumentDuplicateKey;
import com.humanfactor.emf.bindery.keys.EDocumentKeyCheck;
import com.humanfactor.emf.bindery.keys.EDocumentKeyPolicies;
import com.humanfactor.emf.bindery.keys.EDocumentKeyPolicy;
import com.humanfactor.emf.bindery.keys.EDocumentKeyPolicy.OnDuplicate;
import com.humanfactor.emf.bindery.keys.EDocumentKeyPolicy.Scope;
import com.humanfactor.emf.vernacular.expression.path.ModelPath;
import com.humanfactor.emf.vernacular.validation.messages.Messages;

/**
 * The problems that key policies find, in place of EMF's own for {@code eKeys}.
 * Its methods are synchronized, because {@link EDocumentKeyPolicies} remembers
 * what it works out and isn't for several threads.
 */
final class KeyProblems {

	private final EDocumentKeyPolicies policies;
	private final EDocumentKeyCheck check;
	/** The policies of each class's lists that report something. */
	private final Map<EClass, List<EDocumentKeyPolicy>> byClass = new IdentityHashMap<>();

	KeyProblems(EDocumentKeyPolicies policies) {
		this.policies = policies;
		check = new EDocumentKeyCheck(policies);
	}

	EDocumentKeyPolicies getPolicies() {
		return policies;
	}

	private List<EDocumentKeyPolicy> of(EClass eClass) {
		return byClass.computeIfAbsent(eClass, type -> type.getEAllReferences().stream().filter(EReference::isMany)
				.flatMap(reference -> policies.getPolicy(reference).stream())
				.filter(policy -> policy.onDuplicate() != OnDuplicate.ALLOW).toList());
	}

	/** Whether EMF's checks may report a key of a class that a policy answers for, even one that allows duplicates. */
	synchronized boolean replacesEmf(EClass eClass) {
		return eClass.getEAllReferences().stream().anyMatch(this::replacesEmf);
	}

	private boolean replacesEmf(EReference reference) {
		return reference.isMany() && !reference.getEKeys().isEmpty() && policies.getPolicy(reference).isPresent();
	}

	/** Whether a problem is EMF's own about a key that a policy answers for. */
	synchronized boolean replaces(Diagnostic problem) {
		return problem.getCode() == EObjectValidator.EOBJECT__EVERY_KEY_UNIQUE
				&& EObjectValidator.DIAGNOSTIC_SOURCE.equals(problem.getSource()) && problem.getData().size() > 1
				&& problem.getData().get(1) instanceof EReference reference && replacesEmf(reference);
	}

	/** Whether the lists of a class have keys that are compared across the document. */
	synchronized boolean comparesAcross(EClass eClass) {
		return of(eClass).stream().anyMatch(policy -> policy.scope() == Scope.DOCUMENT);
	}

	/**
	 * The paths from an owner to the keys of the elements that its lists refer
	 * to. Those of elements it contains aren't needed: a container is checked
	 * again when they change.
	 */
	synchronized List<ModelPath> getPaths(EClass eClass) {
		return of(eClass).stream()
				.filter(policy -> policy.scope() == Scope.OWNER && !policy.reference().isContainment())
				.flatMap(policy -> policy.keys().stream()
						.map(key -> ModelPath.parse(eClass, policy.reference().getName() + "." + key.getName())))
				.toList();
	}

	/** Reports the duplicates in an object's own lists, on the object. */
	synchronized void checkLists(EObject owner, ValidatorRegistry registry, DiagnosticReporter reporter) {
		if (of(owner.eClass()).isEmpty()) {
			return;
		}
		for (EDocumentDuplicateKey duplicate : check.checkLists(owner)) {
			if (!isReported(duplicate, owner, registry)) {
				EReference reference = duplicate.policy().reference();
				int severity = severity(duplicate.policy());
				reporter.report(id(duplicate.policy()), severity,
						NLS.bind(severity == Diagnostic.ERROR ? Messages.KeyProblems_mustBeUnique
								: Messages.KeyProblems_shouldBeUnique,
								new Object[] { reporter.getLabels().featureLabel(owner, reference), values(duplicate),
								duplicate.elements().size() }),
						reference, List.of());
			}
		}
	}

	/**
	 * The duplicates of keys compared across the document: a problem for each
	 * object under {@code root} whose key another object has.
	 *
	 * @param document what holds the document, or {@code null} if it is only {@code root}
	 */
	synchronized List<RuleDiagnostic> checkAcross(EObject root, Notifier document, ValidatorRegistry registry,
			Labels labels) {
		List<EObject> roots = roots(root, document);
		if (!comparesAcross(roots)) {
			return List.of();
		}
		List<RuleDiagnostic> problems = new ArrayList<>();
		for (EDocumentDuplicateKey duplicate : check.check(roots)) {
			EDocumentKeyPolicy policy = duplicate.policy();
			if (duplicate.owner() != null || isReported(duplicate, commonOwner(duplicate), registry)) {
				continue; // found in one object's list
			}
			for (EObject element : duplicate.elements()) {
				if (!EcoreUtil.isAncestor(root, element)) {
					continue;
				}
				List<EObject> others = duplicate.elements().stream().filter(other -> other != element).toList();
				String keys = IntStream.range(0, policy.keys().size())
						.mapToObj(i -> NLS.bind(Messages.KeyProblems_value, labels.featureLabel(element,
								policy.keys().get(i)), value(policy.keys().get(i), element.eGet(policy.keys().get(i)))))
						.reduce((first, next) -> NLS.bind(Messages.KeyProblems_and, first, next)).orElse("");
				problems.add(new RuleDiagnostic(severity(policy), id(policy),
						used(policy.keys().size() == 1, keys, labels.objectLabel(others.get(0)), others.size() - 1),
						element, policy.keys().get(0)));
			}
		}
		return problems;
	}

	/** Whether anything in the document has a list whose keys are compared across it; much quicker than the check. */
	private boolean comparesAcross(Collection<EObject> roots) {
		Map<EClass, Boolean> known = new IdentityHashMap<>();
		for (Iterator<EObject> all = EcoreUtil.getAllContents(roots, false); all.hasNext();) {
			if (known.computeIfAbsent(all.next().eClass(), this::comparesAcross)) {
				return true;
			}
		}
		return false;
	}

	private static List<EObject> roots(EObject root, Notifier document) {
		if (document instanceof EObject object) {
			return List.of(object);
		}
		if (document instanceof Resource resource) {
			return List.copyOf(resource.getContents());
		}
		if (document instanceof ResourceSet resources) {
			return List.copyOf(resources.getResources()).stream().flatMap(each -> List.copyOf(each.getContents()).stream())
					.toList();
		}
		return List.of(root);
	}

	/** The object that contains all the elements in the policy's list, or {@code null} if there isn't one. */
	private static EObject commonOwner(EDocumentDuplicateKey duplicate) {
		EObject owner = duplicate.elements().get(0).eContainer();
		return duplicate.policy().reference().isContainment()
				&& duplicate.elements().stream().allMatch(element -> element.eContainer() == owner) ? owner : null;
	}

	/**
	 * Whether a rule reports the duplicate already. A rule compares values as
	 * they are and within one list, so it doesn't stand for a policy that finds
	 * more than that.
	 */
	private static boolean isReported(EDocumentDuplicateKey duplicate, EObject owner, ValidatorRegistry registry) {
		EDocumentKeyPolicy policy = duplicate.policy();
		return owner != null
				&& duplicate.elements().stream()
						.map(element -> policy.keys().stream().map(element::eGet).toList()).distinct().count() == 1
				&& registry.getValidators(owner.eClass()).stream().flatMap(validator -> validator.getRules().stream())
						.anyMatch(rule -> rule.checksKey(policy.reference(), policy.keys()));
	}

	private static int severity(EDocumentKeyPolicy policy) {
		return policy.onDuplicate() == OnDuplicate.WARN ? Diagnostic.WARNING : Diagnostic.ERROR;
	}

	/** As a rule's id is: {@code library.Library.books.key}. */
	private static String id(EDocumentKeyPolicy policy) {
		EClass owner = policy.reference().getEContainingClass();
		return owner.getEPackage().getNsPrefix() + "." + owner.getName() + "." + policy.reference().getName() + ".key";
	}

	private static String values(EDocumentDuplicateKey duplicate) {
		List<EAttribute> keys = duplicate.policy().keys();
		return IntStream.range(0, keys.size()).mapToObj(i -> value(keys.get(i), duplicate.values().get(i)))
				.collect(Collectors.joining(", "));
	}

	private static String used(boolean oneKey, String keys, String other, int more) {
		if (more == 0) {
			return oneKey ? NLS.bind(Messages.KeyProblems_used, keys, other)
					: NLS.bind(Messages.KeyProblems_usedTogether, keys, other);
		}
		return oneKey ? NLS.bind(Messages.KeyProblems_usedByMore, new Object[] { keys, other, more })
				: NLS.bind(Messages.KeyProblems_usedTogetherByMore, new Object[] { keys, other, more });
	}

	private static String value(EAttribute key, Object value) {
		return value == null ? "" : EcoreUtil.convertToString(key.getEAttributeType(), value);
	}
}

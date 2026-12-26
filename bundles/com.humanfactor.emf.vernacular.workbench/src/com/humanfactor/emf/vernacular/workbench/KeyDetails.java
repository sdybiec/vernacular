/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.workbench;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.eclipse.emf.common.util.Enumerator;
import org.eclipse.emf.ecore.EAnnotation;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.ENamedElement;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.util.EcoreUtil;

import com.humanfactor.emf.bindery.keys.EDocumentKeyPolicies;
import com.humanfactor.emf.bindery.keys.EDocumentKeyProblem.Source;
import com.humanfactor.emf.bindery.keys.EDocumentKeySettings;
import com.humanfactor.emf.vernacular.workbench.rules.EmptyKeys;
import com.humanfactor.emf.vernacular.workbench.rules.KeyComparison;
import com.humanfactor.emf.vernacular.workbench.rules.KeyPolicy;
import com.humanfactor.emf.vernacular.workbench.rules.KeyScope;
import com.humanfactor.emf.vernacular.workbench.rules.OnDuplicate;
import com.humanfactor.emf.vernacular.workbench.rules.OtherDetail;
import com.humanfactor.emf.vernacular.workbench.rules.RulesFactory;

/**
 * What an {@code .ecore} says about a reference's key, in its {@code eKeys} and
 * in the annotation that {@link EDocumentKeyPolicies} reads, and the {@link
 * KeyPolicy} it declares. As with {@link RuleDetails}, reading loses nothing,
 * and writing changes only what the policy says otherwise. The annotation can
 * hold more than keys; that is neither shown nor changed.
 */
final class KeyDetails {

	private static final RulesFactory F = RulesFactory.eINSTANCE;

	/**
	 * What is declared on a reference.
	 *
	 * @param eKeys   the names of its {@code eKeys}
	 * @param details all the details of the annotation, in order
	 */
	record Declared(List<String> eKeys, Map<String, String> details) {

		static final Declared NOTHING = new Declared(List.of(), Map.of());

		/** Whether it says anything about keys, right or wrong. */
		boolean hasKeys() {
			return !eKeys.isEmpty() || details.keySet().stream().anyMatch(KeyDetails::isAboutKeys);
		}
	}

	private KeyDetails() {
	}

	private static boolean isAboutKeys(String detail) {
		return detail != null && (detail.equals(EDocumentKeySettings.KEY) || detail.startsWith("key."));
	}

	/** The names in a text, which spaces separate. */
	static List<String> names(String text) {
		return text == null || text.isBlank() ? List.of()
				: Arrays.stream(text.strip().split("\\s+")).distinct().toList();
	}

	/** The names of the attributes compared: those of the annotation if it has any, or else the {@code eKeys}. */
	static List<String> keys(KeyPolicy policy) {
		List<String> keys = names(policy.getKey());
		return keys.isEmpty() ? names(policy.getEKeys()) : keys;
	}

	// --- reading

	static Declared of(ENamedElement element) {
		if (!(element instanceof EReference reference)) {
			return Declared.NOTHING;
		}
		Map<String, String> details = new LinkedHashMap<>();
		EAnnotation annotation = reference.getEAnnotation(EDocumentKeyPolicies.ANNOTATION);
		if (annotation != null) {
			// The list, since its map isn't in order.
			annotation.getDetails().forEach(detail -> details.put(detail.getKey(), detail.getValue()));
		}
		return new Declared(reference.getEKeys().stream().map(KeyDetails::nameOf).toList(), details);
	}

	private static String nameOf(EAttribute key) {
		if (!key.eIsProxy()) {
			return key.getName();
		}
		// In a file that isn't there.
		String place = String.valueOf(EcoreUtil.getURI(key).fragment());
		return place.substring(place.lastIndexOf('/') + 1);
	}

	/** The policy that is declared, or {@code null} if nothing is said about keys. */
	static KeyPolicy read(Declared declared) {
		if (!declared.hasKeys()) {
			return null;
		}
		KeyPolicy policy = F.createKeyPolicy();
		policy.setEKeys(declared.eKeys().isEmpty() ? null : String.join(" ", declared.eKeys()));
		declared.details().forEach((detail, value) -> {
			if (isAboutKeys(detail) && !set(policy, detail, value == null ? "" : value.strip())) {
				OtherDetail other = F.createOtherDetail();
				other.setKey(detail);
				other.setValue(value);
				policy.getOthers().add(other);
			}
		});
		return policy;
	}

	/** Takes over a detail, unless it says nothing or something wrong. */
	private static boolean set(KeyPolicy policy, String detail, String value) {
		switch (detail) {
		case EDocumentKeySettings.KEY:
			if (value.isEmpty()) {
				return false;
			}
			policy.setKey(value);
			return true;
		case EDocumentKeySettings.ON_DUPLICATE:
			OnDuplicate onDuplicate = OnDuplicate.get(value);
			policy.setOnDuplicate(onDuplicate == null ? policy.getOnDuplicate() : onDuplicate);
			return onDuplicate != null;
		case EDocumentKeySettings.SCOPE:
			KeyScope scope = KeyScope.get(value);
			policy.setScope(scope == null ? policy.getScope() : scope);
			return scope != null;
		case EDocumentKeySettings.COMPARE:
			KeyComparison comparison = KeyComparison.get(value);
			policy.setComparison(comparison == null ? policy.getComparison() : comparison);
			return comparison != null;
		case EDocumentKeySettings.EMPTY:
			EmptyKeys emptyKeys = EmptyKeys.get(value);
			policy.setEmptyKeys(emptyKeys == null ? policy.getEmptyKeys() : emptyKeys);
			return emptyKeys != null;
		default:
			return false;
		}
	}

	// --- writing

	/**
	 * What declares a policy.
	 *
	 * @param policy the policy, or {@code null} for none
	 * @param before what was declared, which is returned if it says the same already
	 */
	static Declared write(KeyPolicy policy, Declared before) {
		KeyPolicy now = read(before);
		if (now == null ? policy == null : policy != null && EcoreUtil.equals(now, policy)) {
			return before;
		}
		Map<String, String> said = new LinkedHashMap<>();
		if (policy != null) {
			if (!names(policy.getKey()).isEmpty()) {
				said.put(EDocumentKeySettings.KEY, policy.getKey().strip());
			}
			settings(policy).forEach((detail, value) -> {
				// The default is left out, unless it was written.
				if (value.getValue() != 0 || value.getLiteral().equals(strip(before.details().get(detail)))) {
					said.put(detail, value.getLiteral());
				}
			});
			policy.getOthers().forEach(other -> said.putIfAbsent(other.getKey(), other.getValue()));
		}
		Map<String, String> details = new LinkedHashMap<>();
		before.details().forEach((detail, value) -> {
			if (!isAboutKeys(detail)) {
				details.put(detail, value);
			} else if (said.containsKey(detail)) {
				String text = said.remove(detail);
				details.put(detail, text != null && text.equals(strip(value)) ? value : text);
			}
		});
		details.putAll(said);
		return new Declared(policy == null ? List.of() : names(policy.getEKeys()), details);
	}

	private static String strip(String value) {
		return value == null ? null : value.strip();
	}

	private static Map<String, Enumerator> settings(KeyPolicy policy) {
		Map<String, Enumerator> settings = new LinkedHashMap<>();
		settings.put(EDocumentKeySettings.ON_DUPLICATE, policy.getOnDuplicate());
		settings.put(EDocumentKeySettings.SCOPE, policy.getScope());
		settings.put(EDocumentKeySettings.COMPARE, policy.getComparison());
		settings.put(EDocumentKeySettings.EMPTY, policy.getEmptyKeys());
		return settings;
	}

	// --- checking

	/** All a policy says, its defaults too, so that it stands for whatever its reference declares. */
	static EDocumentKeySettings settingsOf(KeyPolicy policy) {
		Map<String, String> details = settings(policy).entrySet().stream()
				.collect(Collectors.toMap(Map.Entry::getKey, each -> each.getValue().getLiteral()));
		details.put(EDocumentKeySettings.KEY, String.join(" ", keys(policy)));
		return EDocumentKeySettings.parse(details);
	}

	/** What is wrong with attributes as the key of a reference, or {@code null}. */
	static String problemWith(String keys, EReference reference) {
		EClass type = reference.getEReferenceType();
		if (names(keys).isEmpty() || type == null || type.eIsProxy()) {
			return null;
		}
		EDocumentKeySettings settings = EDocumentKeySettings.parse(Map.of(EDocumentKeySettings.KEY, keys));
		return new EDocumentKeyPolicies(each -> each == reference ? settings : null, null)
				.getProblems(List.of(reference.getEContainingClass().getEPackage())).stream()
				.filter(problem -> problem.reference() == reference && problem.source() == Source.PROJECT)
				.map(problem -> sentence(problem.message())).findFirst().orElse(null);
	}

	/** What is wrong with a detail that isn't part of the policy, or {@code null} if it only says nothing. */
	static String problemWith(OtherDetail other) {
		try {
			EDocumentKeySettings.parse(Map.of(other.getKey(), other.getValue() == null ? "" : other.getValue()));
			return null;
		} catch (IllegalArgumentException e) {
			return sentence(e.getMessage());
		}
	}

	private static String sentence(String text) {
		return text.endsWith(".") ? text : text + ".";
	}

	/** The attributes that names stand for in a reference's type, or {@code null} if it doesn't have them all. */
	static List<EAttribute> attributes(List<String> names, EReference reference) {
		EClass type = reference.getEReferenceType();
		List<EAttribute> attributes = names.stream()
				.map(name -> type == null ? null : type.getEStructuralFeature(name))
				.filter(EAttribute.class::isInstance).map(EAttribute.class::cast).toList();
		return attributes.size() == names.size() ? attributes : null;
	}
}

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

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.eclipse.emf.ecore.ENamedElement;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.util.EcoreUtil;

import com.humanfactor.emf.bindery.keys.EDocumentKeyPolicies;
import com.humanfactor.emf.bindery.keys.EDocumentKeyPolicy;
import com.humanfactor.emf.bindery.keys.EDocumentKeySettings;
import com.humanfactor.emf.vernacular.edit.DisplayNames;
import com.humanfactor.emf.vernacular.validation.ClassValidator;
import com.humanfactor.emf.vernacular.validation.ModelRules;
import com.humanfactor.emf.vernacular.validation.ModelRules.Declared;
import com.humanfactor.emf.vernacular.validation.RuleDiagnostic;
import com.humanfactor.emf.vernacular.validation.ValidatorRegistry;
import com.humanfactor.emf.vernacular.validation.VernacularValidator;
import com.humanfactor.emf.vernacular.workbench.RuleDetails.Content;
import com.humanfactor.emf.vernacular.workbench.rules.ConditionRule;
import com.humanfactor.emf.vernacular.workbench.rules.KeyPolicy;
import com.humanfactor.emf.vernacular.workbench.rules.OnDuplicate;
import com.humanfactor.emf.vernacular.workbench.rules.Rule;
import com.humanfactor.emf.vernacular.workbench.rules.RuledElement;
import com.humanfactor.emf.vernacular.workbench.rules.RuledFeature;
import com.humanfactor.emf.vernacular.workbench.rules.RuledPackage;

/**
 * What the rules and key policies of an {@code .ecore} find, as they are being edited, in the
 * objects that a preview shows. Only these rules run: not EMF's own checks,
 * and not rules in code.
 */
public final class RuleRun {

	/**
	 * What one rule found.
	 *
	 * @param rule     the rule, or the key policy
	 * @param name     what the rule is about and says, such as {@code Book.title not blank}
	 * @param problems what it found, in the order of the model
	 * @param notRun   why it didn't run, or {@code null} if it did
	 */
	public record Outcome(EObject rule, String name, List<RuleDiagnostic> problems, String notRun) {

		/** How many objects it found; one object can have several problems. */
		public int objects() {
			return (int) problems.stream().map(RuleDiagnostic::getObject).distinct().count();
		}
	}

	private RuleRun() {
	}

	/** Runs rules on what a preview {@linkplain ApplicationPreview#shows shows} of their model, one outcome for each, in order. */
	public static List<Outcome> run(RuledPackage rules, ApplicationPreview preview) {
		Map<Rule, Declared> ready = new HashMap<>();
		Map<EObject, String> notRun = new HashMap<>();
		Map<KeyPolicy, EReference> keys = new HashMap<>();
		List<EObject> all = new ArrayList<>();
		Set<String> ids = new HashSet<>();
		RulesResource.each(rules, element -> {
			for (Rule rule : element.getRules()) {
				all.add(rule);
				String reason = read(element, rule, preview, ready);
				if (reason == null && !ids.add(ready.get(rule).ruleId())) {
					ready.remove(rule);
					reason = "There is already such a rule.";
				}
				if (reason != null) {
					notRun.put(rule, reason);
				}
			}
			if (element instanceof RuledFeature feature && feature.getKeyPolicy() != null) {
				all.add(feature.getKeyPolicy());
				String reason = readKeys(feature, preview, keys);
				if (reason != null) {
					notRun.put(feature.getKeyPolicy(), reason);
				}
			}
		});
		Map<String, List<RuleDiagnostic>> found = check(ready.values(), preview);
		found.putAll(checkKeys(keys, preview));
		return all.stream().map(rule -> new Outcome(rule, name(rule),
				ready.containsKey(rule) ? found.getOrDefault(ready.get(rule).ruleId(), List.of())
						: keys.containsKey(rule) ? found.getOrDefault(idOf(keys.get(rule)), List.of()) : List.of(),
				notRun.get(rule))).toList();
	}

	/** Reads a rule for the preview's copy of what it is on, or says why it can't run. */
	private static String read(RuledElement element, Rule rule, ApplicationPreview preview, Map<Rule, Declared> ready) {
		String missing = RulesDesign.missing(rule);
		if (missing != null) {
			return sentence(missing);
		}
		ENamedElement on = preview.find(element.getElement());
		if (on == null) {
			return "The previewed model has no " + RulesResource.nameOf(element.getElement()) + ".";
		}
		ModelRules.Result result = ModelRules.read(on,
				RuleDetails.write(RuleDetails.isOnClass(element), new Content(List.of(rule), List.of()), Map.of()));
		if (!result.problems().isEmpty() || result.rules().isEmpty()) {
			String problem = result.problems().isEmpty() ? "it says nothing to check." : result.problems().get(0);
			return sentence(RulesDesign.about(problem, RulesResource.nameOf(on), rule));
		}
		Declared declared = result.rules().get(0);
		for (EStructuralFeature read : declared.features()) {
			if (preview.isPlaceholder(read)) {
				return computed(read);
			}
		}
		ready.put(rule, declared);
		return null;
	}

	/** Finds the preview's copy of the reference a key policy is on, or says why it can't be checked. */
	private static String readKeys(RuledFeature feature, ApplicationPreview preview, Map<KeyPolicy, EReference> ready) {
		KeyPolicy policy = feature.getKeyPolicy();
		String missing = RulesDesign.missing(feature);
		if (missing != null) {
			return sentence(missing);
		}
		if (!(preview.find(feature.getElement()) instanceof EReference on)) {
			return "The previewed model has no " + RulesResource.nameOf(feature.getElement()) + ".";
		}
		List<RuleDiagnostic> problems = new ArrayList<>();
		RulesDesign.checkKeys(on, policy, problems);
		if (!problems.isEmpty()) {
			return problems.get(0).getMessage();
		}
		List<String> keys = KeyDetails.keys(policy);
		if (keys.isEmpty()) {
			return "It names no attributes.";
		}
		for (String key : keys) {
			EStructuralFeature read = on.getEReferenceType().getEStructuralFeature(key);
			if (preview.isPlaceholder(read)) {
				return computed(read);
			}
		}
		if (policy.getOnDuplicate() == OnDuplicate.ALLOW) {
			return "It allows several with the same key.";
		}
		ready.put(policy, on);
		return null;
	}

	private static String computed(EStructuralFeature read) {
		return "Code computes " + DisplayNames.name(read.getEContainingClass()) + "'s "
				+ DisplayNames.name(read).toLowerCase() + ", which it reads.";
	}

	/** What the policies find, by the ids that {@link VernacularValidator} gives the problems of a reference's key. */
	private static Map<String, List<RuleDiagnostic>> checkKeys(Map<KeyPolicy, EReference> policies,
			ApplicationPreview preview) {
		Map<String, List<RuleDiagnostic>> found = new HashMap<>();
		if (policies.isEmpty() || preview.getRoot() == null) {
			return found;
		}
		Map<EReference, EDocumentKeySettings> settings = new HashMap<>();
		policies.forEach((policy, on) -> settings.put(on, KeyDetails.settingsOf(policy)));
		// Each says everything, so that it stands for what the preview's model declares; no other one counts.
		EDocumentKeySettings none = EDocumentKeySettings.onDuplicate(EDocumentKeyPolicy.OnDuplicate.ALLOW);
		VernacularValidator validator = new VernacularValidator(new ValidatorRegistry());
		validator.setKeyPolicies(new EDocumentKeyPolicies(reference -> settings.getOrDefault(reference, none), null));
		validator.setLabels(preview.getValidation().getValidator().getLabels());
		Set<String> ids = policies.values().stream().map(RuleRun::idOf).collect(Collectors.toSet());
		for (RuleDiagnostic problem : RuleDiagnostic.collect(validator.validateTree(preview.getRoot()))) {
			if (ids.contains(problem.getRuleId())) {
				found.computeIfAbsent(problem.getRuleId(), id -> new ArrayList<>()).add(problem);
			}
		}
		return found;
	}

	private static String idOf(EReference reference) {
		return reference.getEContainingClass().getEPackage().getNsPrefix() + "." + RulesResource.nameOf(reference) + ".key";
	}

	private static Map<String, List<RuleDiagnostic>> check(Iterable<Declared> rules, ApplicationPreview preview) {
		ValidatorRegistry registry = new ValidatorRegistry();
		for (Declared each : rules) {
			registry.register(ClassValidator.of(each.eClass(), each.toRule()));
		}
		VernacularValidator validator = new VernacularValidator(registry);
		validator.setStructuralChecks(false);
		validator.setLabels(preview.getValidation().getValidator().getLabels());
		Map<String, List<RuleDiagnostic>> found = new HashMap<>();
		if (preview.getRoot() != null) {
			check(preview.getRoot(), validator, found);
			for (Iterator<EObject> all = EcoreUtil.getAllProperContents(preview.getRoot(), true); all.hasNext();) {
				check(all.next(), validator, found);
			}
		}
		return found;
	}

	private static void check(EObject object, VernacularValidator validator, Map<String, List<RuleDiagnostic>> found) {
		for (RuleDiagnostic problem : RuleDiagnostic.collect(validator.validate(object))) {
			found.computeIfAbsent(problem.getRuleId(), id -> new ArrayList<>()).add(problem);
		}
	}

	private static String name(EObject rule) {
		ENamedElement on = ((RuledElement) rule.eContainer()).getElement();
		return RulesResource.nameOf(on) + (rule instanceof ConditionRule ? "." : " ")
				+ (rule instanceof KeyPolicy policy ? policy.getDescription() : ((Rule) rule).getDescription());
	}

	private static String sentence(String text) {
		return Character.toUpperCase(text.charAt(0)) + text.substring(1);
	}
}

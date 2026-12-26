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
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.eclipse.emf.common.notify.AdapterFactory;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.ENamedElement;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.ResourceSet;
import org.eclipse.emf.edit.domain.AdapterFactoryEditingDomain;

import com.humanfactor.emf.bindery.core.EDocumentCommandStack;
import com.humanfactor.emf.bindery.core.EDocumentStackOperation;
import com.humanfactor.emf.vernacular.app.DocumentDomains;
import com.humanfactor.emf.vernacular.edit.assist.ExpressionAssist;
import com.humanfactor.emf.vernacular.edit.assist.TextAssist.Proposal;
import com.humanfactor.emf.vernacular.edit.behavior.Behavior;
import com.humanfactor.emf.vernacular.edit.delete.DeletionRules;
import com.humanfactor.emf.vernacular.edit.file.VernacularFiles;
import com.humanfactor.emf.vernacular.edit.value.ValueEditor;
import com.humanfactor.emf.vernacular.edit.value.ValueEditors;
import com.humanfactor.emf.vernacular.validation.ModelCheck;
import com.humanfactor.emf.vernacular.validation.ModelRules;
import com.humanfactor.emf.vernacular.validation.RuleDiagnostic;
import com.humanfactor.emf.vernacular.workbench.KeyDetails.Declared;
import com.humanfactor.emf.vernacular.workbench.RuleDetails.Content;
import com.humanfactor.emf.vernacular.workbench.rules.ConditionRule;
import com.humanfactor.emf.vernacular.workbench.rules.KeyPolicy;
import com.humanfactor.emf.vernacular.workbench.rules.KeyScope;
import com.humanfactor.emf.vernacular.workbench.rules.NotBlankRule;
import com.humanfactor.emf.vernacular.workbench.rules.OtherDetail;
import com.humanfactor.emf.vernacular.workbench.rules.PatternRule;
import com.humanfactor.emf.vernacular.workbench.rules.RangeRule;
import com.humanfactor.emf.vernacular.workbench.rules.Rule;
import com.humanfactor.emf.vernacular.workbench.rules.RuledClass;
import com.humanfactor.emf.vernacular.workbench.rules.RuledElement;
import com.humanfactor.emf.vernacular.workbench.rules.RuledFeature;
import com.humanfactor.emf.vernacular.workbench.rules.RuledPackage;
import com.humanfactor.emf.vernacular.workbench.rules.RulesPackage;
import com.humanfactor.emf.vernacular.workbench.rules.UniqueRule;

/**
 * What a document of validation rules, which a {@link RulesResource} reads from
 * an {@code .ecore}, computes, checks and offers.
 */
public final class RulesDesign {

	/** The rule identifier of the problems that {@link #check} finds. */
	public static final String RULE_ID = "vernacular.rules";

	private static final RulesPackage R = RulesPackage.eINSTANCE;

	private RulesDesign() {
	}

	/**
	 * Adds what the rules compute to the behavior of the documents that will show
	 * them, and returns it. It also takes effect for them, and loads their labels
	 * and forms from this bundle's own Vernacular model file.
	 */
	public static Behavior addTo(Behavior behavior) {
		behavior.derived(R.getRule_Description(), rule -> describe((Rule) rule), "")
				.derived(R.getRuledClass_Inherited(), type -> inherited((RuledClass) type),
						"superTypes.rules.description, superTypes.features.rules.description, "
								+ "superTypes.features.keyPolicy.description")
				.derived(R.getRuledClass_Summary(), type -> count((RuledClass) type),
						"rules, features.rules, features.keyPolicy")
				.derived(R.getRuledFeature_Summary(), feature -> summary((RuledFeature) feature),
						"rules.description, keyPolicy.description")
				.derived(R.getKeyPolicy_Description(), policy -> describe((KeyPolicy) policy), "key, eKeys, scope")
				.derived(R.getKeyPolicy_SavedReferences(), policy -> savedReferences((KeyPolicy) policy), "eKeys")
				.editable(R.getOtherDetail_Key(), detail -> false)
				.editable(R.getOtherDetail_Value(), detail -> false)
				.initial(R.getConditionRule_Name(), RulesDesign::newName);
		behavior.install(R);
		VernacularFiles.load(R, URI.createPlatformPluginURI(
				"/com.humanfactor.emf.vernacular.workbench/model/rules.vernacular", true));
		return behavior;
	}

	/** The domains for a document of rules: they read and write an {@code .ecore} as a {@link RulesResource}. */
	public static DocumentDomains domains() {
		return new DocumentDomains() {
			@Override
			public EDocumentCommandStack createCommandStack(EDocumentStackOperation operation) {
				return STANDARD.createCommandStack(operation);
			}

			@Override
			public AdapterFactoryEditingDomain createDomain(AdapterFactory adapterFactory, EDocumentCommandStack stack,
					ResourceSet resourceSet, DeletionRules deletionRules, Predicate<Resource> readOnly) {
				AdapterFactoryEditingDomain domain = STANDARD.createDomain(adapterFactory, stack, resourceSet, deletionRules,
						readOnly);
				domain.getResourceSet().getResourceFactoryRegistry().getExtensionToFactoryMap().put("ecore",
						RulesResource.FACTORY);
				return domain;
			}
		};
	}

	private static String newName(EObject rule, EObject owner) {
		Set<String> taken = owner instanceof RuledElement element ? element.getRules().stream()
				.filter(ConditionRule.class::isInstance).map(each -> ((ConditionRule) each).getName())
				.collect(Collectors.toSet()) : Set.of();
		String name = "rule";
		for (int i = 2; taken.contains(name); i++) {
			name = "rule" + i;
		}
		return name;
	}

	/** The element a rule is on, or will be. */
	static RuledElement ownerOf(EObject rule) {
		return Behavior.parentOf(rule) instanceof RuledElement owner ? owner : null;
	}

	// --- what they say

	private static String describe(Rule rule) {
		if (rule instanceof NotBlankRule) {
			return "not blank";
		} else if (rule instanceof PatternRule pattern) {
			return "matches " + text(pattern.getPattern());
		} else if (rule instanceof RangeRule range) {
			boolean min = isThere(range.getMin());
			boolean max = isThere(range.getMax());
			return min && max ? "from " + range.getMin() + " to " + range.getMax()
					: min ? "at least " + range.getMin() : max ? "at most " + range.getMax() : "from ... to ...";
		} else if (rule instanceof UniqueRule unique) {
			return "unique by " + text(unique.getKey());
		}
		ConditionRule condition = (ConditionRule) rule;
		return text(condition.getName()) + ": " + text(condition.getCondition());
	}

	private static String describe(KeyPolicy policy) {
		List<String> keys = KeyDetails.keys(policy);
		return "keyed by " + (keys.isEmpty() ? "..." : String.join(" and ", keys))
				+ (policy.getScope() == KeyScope.DOCUMENT ? " in the whole document" : "");
	}

	/** How EMF writes references to the objects of a list, which its {@code eKeys} change. */
	private static String savedReferences(KeyPolicy policy) {
		if (!(Behavior.parentOf(policy) instanceof RuledFeature feature)
				|| !(feature.getElement() instanceof EReference reference) || reference.getEReferenceType() == null) {
			return null;
		}
		List<String> eKeys = KeyDetails.names(policy.getEKeys());
		EAttribute id = reference.getEReferenceType().getEIDAttribute();
		return !reference.isContainment() ? "not affected, since this list doesn't contain its objects"
				: id != null ? "by " + id.getName() + ", which is their ID"
						: eKeys.isEmpty() ? "by the object's place in the list"
								: "by " + String.join(" and ", eKeys) + "; those in other documents break when it changes";
	}

	private static String count(RuledClass type) {
		int count = type.getRules().size() + type.getFeatures().stream()
				.mapToInt(each -> each.getRules().size() + (each.getKeyPolicy() == null ? 0 : 1)).sum();
		return count == 0 ? null : count == 1 ? "1 rule" : count + " rules";
	}

	private static String summary(RuledFeature feature) {
		String summary = describe(feature.getRules(), feature.getKeyPolicy()).collect(Collectors.joining(", "));
		return summary.isEmpty() ? null : summary;
	}

	private static Stream<String> describe(List<Rule> rules, KeyPolicy policy) {
		return Stream.concat(rules.stream().map(RulesDesign::describe), Stream.ofNullable(policy).map(RulesDesign::describe));
	}

	private static String text(String value) {
		return isThere(value) ? value : "...";
	}

	private static boolean isThere(String value) {
		return value != null && !value.isBlank();
	}

	/** One line for each rule of the classes that a class extends, those in other files included. */
	private static List<String> inherited(RuledClass type) {
		if (!(type.getElement() instanceof EClass eClass)) {
			return List.of();
		}
		List<String> lines = new ArrayList<>();
		for (EClass superType : eClass.getEAllSuperTypes()) {
			RuledClass here = type.getSuperTypes().stream().filter(each -> each.getElement() == superType).findFirst()
					.orElse(null);
			for (EStructuralFeature feature : superType.getEStructuralFeatures()) {
				(here == null
						? describe(RuleDetails.read(false, RulesResource.detailsOf(feature)).rules(),
								KeyDetails.read(KeyDetails.of(feature)))
						: here.getFeatures().stream().filter(each -> each.getElement() == feature)
								.flatMap(each -> describe(each.getRules(), each.getKeyPolicy())))
						.forEach(rule -> lines.add(superType.getName() + "." + feature.getName() + " " + rule));
			}
			(here == null ? RuleDetails.read(true, RulesResource.detailsOf(superType)).rules() : here.getRules())
					.forEach(rule -> lines.add(superType.getName() + "." + describe(rule)));
		}
		return lines;
	}

	// --- what can be added

	/** The kinds of rule that an element can have besides those it has, and a key policy if it can have one. */
	public static List<EClass> newKinds(RuledElement element) {
		if (element.getElement() instanceof EClass) {
			return List.of(R.getConditionRule());
		}
		EStructuralFeature feature = (EStructuralFeature) element.getElement();
		List<EClass> kinds = new ArrayList<>();
		Class<?> type = feature.getEType() == null ? null : feature.getEType().getInstanceClass();
		if (type == null || !type.isPrimitive()) {
			add(kinds, element, R.getNotBlankRule(), Map.of("notBlank", "true"));
			if (type == null || type != Boolean.class && !Number.class.isAssignableFrom(type)) {
				add(kinds, element, R.getPatternRule(), Map.of("pattern", "."));
			}
		}
		add(kinds, element, R.getRangeRule(), Map.of("min", "0"));
		if (feature instanceof EReference reference && reference.isMany() && !keys(reference).isEmpty()) {
			add(kinds, element, R.getUniqueRule(), Map.of("uniqueBy", keys(reference).get(0)));
			if (((RuledFeature) element).getKeyPolicy() == null) {
				kinds.add(R.getKeyPolicy());
			}
		}
		return kinds;
	}

	/** Adds a kind if the feature has no such rule, and an example of it is right for the feature. */
	private static void add(List<EClass> kinds, RuledElement element, EClass kind,
			Map<String, String> example) {
		if (element.getRules().stream().noneMatch(kind::isInstance)
				&& ModelRules.read(element.getElement(), example).problems().isEmpty()) {
			kinds.add(kind);
		}
	}

	/** The names of the attributes that can identify the objects a reference is to. */
	private static List<String> keys(EReference reference) {
		return reference.getEReferenceType() == null ? List.of()
				: reference.getEReferenceType().getEAllAttributes().stream().filter(each -> !each.isMany())
						.map(EAttribute::getName).toList();
	}

	// --- editing

	/** The editors for a document of rules, which complete paths, conditions and names from the model. */
	public static ValueEditors editors() {
		return ValueEditors.fromAnnotations()
				.feature(R.getConditionRule_Condition(), ValueEditor.text().withAssist((rule, text, caret) -> {
					EClass eClass = classOf(rule);
					return eClass == null ? List.of() : ExpressionAssist.condition(eClass, List.of(), text, caret);
				}))
				.feature(R.getConditionRule_Feature(), ValueEditor.text().withAssist((rule, text, caret) -> {
					EClass eClass = classOf(rule);
					return eClass == null ? List.of() : names(eClass.getEAllStructuralFeatures().stream()
							.map(ENamedElement::getName), text, caret);
				}))
				.feature(R.getUniqueRule_Key(), ValueEditor.text().withAssist((rule, text, caret) -> {
					RuledElement owner = ownerOf(rule);
					return owner != null && owner.getElement() instanceof EReference reference
							? names(keys(reference).stream(), text, caret) : List.of();
				}))
				.feature(R.getKeyPolicy_Key(), ValueEditor.text().withAssist(RulesDesign::nextKey))
				.feature(R.getKeyPolicy_EKeys(), ValueEditor.text().withAssist(RulesDesign::nextKey));
	}

	/** Completes the name at the caret, among others that spaces separate. */
	private static List<Proposal> nextKey(EObject policy, String text, int caret) {
		if (!(Behavior.parentOf(policy) instanceof RuledFeature owner)
				|| !(owner.getElement() instanceof EReference reference)) {
			return List.of();
		}
		int from = text.lastIndexOf(' ', caret - 1) + 1;
		int to = text.indexOf(' ', caret) < 0 ? text.length() : text.indexOf(' ', caret);
		String before = text.substring(0, from);
		String after = text.substring(to);
		List<String> used = KeyDetails.names(before + after);
		return names(keys(reference).stream().filter(name -> !used.contains(name)), text.substring(from, caret), caret - from)
				.stream().map(each -> new Proposal(before + each.text() + after, from + each.caret(), each.label(),
						each.description())).toList();
	}

	/** The class a condition is on, or {@code null} before it is on one. */
	static EClass classOf(EObject rule) {
		RuledElement owner = ownerOf(rule);
		return owner != null && owner.getElement() instanceof EClass eClass ? eClass : null;
	}

	private static List<Proposal> names(Stream<String> names, String text, int caret) {
		String typed = text.substring(0, caret).strip().toLowerCase(Locale.ROOT);
		return names.filter(name -> name.toLowerCase(Locale.ROOT).startsWith(typed))
				.map(name -> new Proposal(name, name.length(), name, null)).toList();
	}

	// --- checking

	/** The mistakes that would stop rules from running, each on the rule that has it, and its setting to change. */
	public static ModelCheck check() {
		return root -> {
			List<RuleDiagnostic> problems = new ArrayList<>();
			if (root instanceof RuledPackage rules) {
				RulesResource.each(rules, element -> check(element, problems));
			}
			return problems;
		};
	}

	/** What keeps rules from being written at all, one line for each; saving would lose them. */
	public static List<String> incomplete(RuledPackage root) {
		List<String> lines = new ArrayList<>();
		RulesResource.each(root, element -> element.getRules().stream().filter(rule -> missing(rule) != null)
				.forEach(rule -> lines.add(RulesResource.nameOf(element.getElement()) + ": " + missing(rule))));
		RulesResource.each(root, element -> {
			String missing = element instanceof RuledFeature feature ? missing(feature) : null;
			if (missing != null) {
				lines.add(RulesResource.nameOf(element.getElement()) + ": " + missing);
			}
		});
		return lines;
	}

	static String missing(Rule rule) {
		if (!RuleDetails.keysOf(rule).isEmpty()) {
			return null;
		}
		return rule instanceof PatternRule ? "the pattern rule needs a regular expression."
				: rule instanceof RangeRule ? "the range rule needs a least or a greatest value."
						: rule instanceof UniqueRule ? "the unique rule needs an attribute." : "a condition needs a name.";
	}

	/** What keeps a feature's key policy from being written. */
	static String missing(RuledFeature feature) {
		KeyPolicy policy = feature.getKeyPolicy();
		if (policy == null) {
			return null;
		}
		Declared before = KeyDetails.of(feature.getElement());
		Declared after = KeyDetails.write(policy, before);
		if (!after.hasKeys()) {
			return "the key policy needs an attribute.";
		}
		return after.eKeys().equals(before.eKeys()) || !(feature.getElement() instanceof EReference reference)
				|| KeyDetails.attributes(after.eKeys(), reference) != null ? null
						: unnamed(KeyDetails.problemWith(policy.getEKeys(), reference), reference);
	}

	/** The first mistake that stops a key policy from being followed, on what it is in, or nothing. */
	static void checkKeys(EReference on, KeyPolicy policy, List<RuleDiagnostic> found) {
		String where = RulesResource.nameOf(on);
		for (EStructuralFeature setting : List.of(R.getKeyPolicy_Key(), R.getKeyPolicy_EKeys())) {
			String problem = KeyDetails.problemWith((String) policy.eGet(setting), on);
			if (problem != null) {
				found.add(problem(problem, where, policy, setting));
			}
		}
		for (OtherDetail other : policy.getOthers()) {
			String problem = KeyDetails.problemWith(other);
			if (problem != null) {
				found.add(problem(problem, where, other, null));
			}
		}
	}

	private static String unnamed(String problem, EReference reference) {
		return problem == null ? "its eKeys name an attribute that isn't there."
				: about(problem, RulesResource.nameOf(reference), null);
	}

	private static void check(RuledElement element, List<RuleDiagnostic> found) {
		if (element instanceof RuledFeature feature && feature.getKeyPolicy() != null
				&& feature.getElement() instanceof EReference reference) {
			KeyPolicy policy = feature.getKeyPolicy();
			if (missing(feature) != null && KeyDetails.names(policy.getEKeys()).isEmpty()) {
				found.add(problem(missing(feature), RulesResource.nameOf(reference), policy, R.getKeyPolicy_Key()));
			} else if (KeyDetails.keys(policy).isEmpty()) {
				found.add(new RuleDiagnostic(Diagnostic.WARNING, RULE_ID,
						"No attributes are named, so it says nothing unless a shared project's settings name them.", policy,
						R.getKeyPolicy_Key()));
			}
			checkKeys(reference, policy, found);
		}
		if (element.getRules().isEmpty() && element.getOthers().isEmpty()) {
			return;
		}
		ENamedElement on = element.getElement();
		boolean onClass = RuleDetails.isOnClass(element);
		String where = RulesResource.nameOf(on);
		Set<String> reported = new LinkedHashSet<>();
		Set<Object> taken = new LinkedHashSet<>();
		for (Rule rule : element.getRules()) {
			String missing = missing(rule);
			if (missing != null) {
				found.add(problem(missing, where, rule, main(rule)));
				continue;
			}
			Object same = rule instanceof ConditionRule condition ? condition.getName() : rule.eClass();
			if (!taken.add(same)) {
				found.add(problem(onClass ? "there is already a rule '" + same + "'." : "there is already such a rule.",
						where, rule, onClass ? R.getConditionRule_Name() : null));
				continue;
			}
			Map<String, String> alone = RuleDetails.write(onClass, new Content(List.of(rule), List.of()), Map.of());
			for (String text : ModelRules.read(on, alone).problems()) {
				reported.add(text);
				found.add(problem(text, where, rule, cause(text, on, where, rule)));
			}
		}
		Map<String, String> all = RuleDetails.write(onClass, Content.of(element), RulesResource.detailsOf(on));
		for (String text : ModelRules.read(on, all).problems()) {
			if (reported.add(text)) {
				EObject cause = element.getOthers().stream()
						.filter(other -> mentions(text, other)).findFirst().map(EObject.class::cast).orElse(element);
				found.add(problem(text, where, cause, null));
			}
		}
	}

	/** The setting without which a kind of rule says nothing. */
	private static EStructuralFeature main(Rule rule) {
		return rule instanceof PatternRule ? R.getPatternRule_Pattern()
				: rule instanceof RangeRule range ? isThere(range.getMin()) || !isThere(range.getMax()) ? R.getRangeRule_Min()
						: R.getRangeRule_Max()
						: rule instanceof UniqueRule ? R.getUniqueRule_Key()
								: rule instanceof ConditionRule ? R.getConditionRule_Name() : null;
	}

	/** The setting of a rule that a mistake is in: the one without which, or with another value, it isn't made. */
	private static EStructuralFeature cause(String text, ENamedElement on, String where, Rule rule) {
		if (!isMade(text, on, rule, R.getRule_Message(), "-")) {
			return R.getRule_Message();
		}
		if (rule instanceof ConditionRule) {
			return text.startsWith(where + ": ") ? R.getConditionRule_Name()
					: isMade(text, on, rule, R.getConditionRule_Feature(), null) ? R.getConditionRule_Condition()
							: R.getConditionRule_Feature();
		}
		if (rule instanceof RangeRule range && isThere(range.getMin()) && isThere(range.getMax())
				&& !isMade(text, on, rule, R.getRangeRule_Max(), null)) {
			return R.getRangeRule_Max();
		}
		return main(rule);
	}

	/** Whether a rule would still have a mistake if one of its settings were another. */
	private static boolean isMade(String text, ENamedElement on, Rule rule, EStructuralFeature setting, String value) {
		Rule other = EcoreUtil.copy(rule);
		other.eSet(setting, value);
		return ModelRules.read(on, RuleDetails.write(on instanceof EClass, new Content(List.of(other), List.of()), Map.of()))
				.problems().contains(text);
	}

	private static boolean mentions(String problem, OtherDetail other) {
		return Stream.of(problem.split("[^\\p{L}\\p{N}_.]+")).map(word -> word.endsWith(".") ? word.substring(0, word.length() - 1) : word)
				.anyMatch(word -> word.equals(other.getKey()) || word.endsWith("." + other.getKey()));
	}

	/** What a problem says about the object it is shown on, which needn't be named again. */
	static String about(String text, String where, EObject on) {
		String named = on instanceof ConditionRule rule ? where + "." + rule.getName() + ": " : where + ": ";
		return text.startsWith(named) ? text.substring(named.length())
				: text.startsWith(where + ": ") ? text.substring(where.length() + 2) : text;
	}

	/** A problem as a sentence about the object it is shown on. */
	private static RuleDiagnostic problem(String text, String where, EObject on, EStructuralFeature setting) {
		String about = about(text, where, on);
		return new RuleDiagnostic(Diagnostic.ERROR, RULE_ID,
				Character.toUpperCase(about.charAt(0)) + about.substring(1), on, setting);
	}
}

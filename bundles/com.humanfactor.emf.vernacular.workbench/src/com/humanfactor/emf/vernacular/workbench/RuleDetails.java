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
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.util.EcoreUtil;

import com.humanfactor.emf.vernacular.workbench.rules.ConditionRule;
import com.humanfactor.emf.vernacular.workbench.rules.NotBlankRule;
import com.humanfactor.emf.vernacular.workbench.rules.OtherDetail;
import com.humanfactor.emf.vernacular.workbench.rules.PatternRule;
import com.humanfactor.emf.vernacular.workbench.rules.RangeRule;
import com.humanfactor.emf.vernacular.workbench.rules.Rule;
import com.humanfactor.emf.vernacular.workbench.rules.RuledElement;
import com.humanfactor.emf.vernacular.workbench.rules.RulesFactory;
import com.humanfactor.emf.vernacular.workbench.rules.Severity;
import com.humanfactor.emf.vernacular.workbench.rules.UniqueRule;

/**
 * The details of a validation annotation, as {@link
 * com.humanfactor.emf.vernacular.validation.ModelRules} reads them, and the
 * rules they declare. Reading loses nothing: what isn't part of a rule becomes
 * an {@link OtherDetail}, mistakes included. Writing changes nothing if the
 * details already say what the rules do.
 */
final class RuleDetails {

	private static final RulesFactory F = RulesFactory.eINSTANCE;
	private static final List<String> SETTINGS = List.of("message", "severity");

	/** What an annotation says: its rules, in order, and the rest. */
	record Content(List<Rule> rules, List<OtherDetail> others) {

		static Content of(RuledElement element) {
			return new Content(element.getRules(), element.getOthers());
		}

		boolean sameAs(Content other) {
			return new EcoreUtil.EqualityHelper().equals(List.<EObject>copyOf(rules), List.<EObject>copyOf(other.rules))
					&& new EcoreUtil.EqualityHelper().equals(List.<EObject>copyOf(others),
							List.<EObject>copyOf(other.others));
		}
	}

	private RuleDetails() {
	}

	// --- reading

	static Content read(boolean onClass, Map<String, String> details) {
		return onClass ? readClass(details) : readFeature(details);
	}

	private static Content readClass(Map<String, String> details) {
		List<Rule> rules = new ArrayList<>();
		Set<String> used = new HashSet<>();
		for (String key : details.keySet()) {
			if (key.indexOf('.') < 0) {
				ConditionRule rule = F.createConditionRule();
				rule.setName(key);
				rule.setCondition(details.get(key));
				used.add(key);
				readSettings(rule, details, used, List.of(key), false);
				String feature = key + ".feature";
				if (isThere(details, feature)) {
					rule.setFeature(details.get(feature).trim());
					used.add(feature);
				}
				rules.add(rule);
			}
		}
		return new Content(rules, others(details, used));
	}

	private static Content readFeature(Map<String, String> details) {
		List<Rule> rules = new ArrayList<>();
		Set<String> used = new HashSet<>();
		Set<Class<?>> kinds = new HashSet<>();
		for (String key : details.keySet()) {
			Rule rule = rule(key, details);
			if (rule != null && kinds.add(rule.getClass())) {
				List<String> keys = keysOf(rule);
				used.addAll(keys);
				readSettings(rule, details, used, keys, true);
				rules.add(rule);
			}
		}
		return new Content(rules, others(details, used));
	}

	/** The rule that a key is about, or {@code null}. */
	private static Rule rule(String key, Map<String, String> details) {
		switch (key) {
		case "notBlank":
			return "true".equalsIgnoreCase(String.valueOf(details.get(key)).trim()) ? F.createNotBlankRule() : null;
		case "pattern":
			if (details.get(key) == null) {
				return null;
			}
			PatternRule pattern = F.createPatternRule();
			pattern.setPattern(details.get(key));
			return pattern;
		case "min", "max":
			if (!isThere(details, key)) {
				return null;
			}
			RangeRule range = F.createRangeRule();
			range.setMin(isThere(details, "min") ? details.get("min").trim() : null);
			range.setMax(isThere(details, "max") ? details.get("max").trim() : null);
			return range;
		case "uniqueBy":
			if (!isThere(details, key)) {
				return null;
			}
			UniqueRule unique = F.createUniqueRule();
			unique.setKey(details.get(key).trim());
			return unique;
		default:
			return null;
		}
	}

	private static void readSettings(Rule rule, Map<String, String> details, Set<String> used, List<String> keys,
			boolean shared) {
		for (String setting : SETTINGS) {
			String found = null;
			for (String key : keys) {
				String own = key + "." + setting;
				// Another for the same rule that differs is a mistake, which stays to be seen.
				if (isThere(details, own) && (found == null || details.get(own).equals(details.get(found)))) {
					found = found == null ? own : found;
					if (isRight(setting, details.get(own))) {
						used.add(own);
					}
				}
			}
			if (found == null && shared && isThere(details, setting)) {
				found = setting;
				if (isRight(setting, details.get(setting))) {
					used.add(setting);
				}
			}
			if (found != null && isRight(setting, details.get(found))) {
				set(rule, setting, details.get(found));
			}
		}
	}

	private static boolean isRight(String setting, String value) {
		return setting.equals("message") || Severity.get(value.trim().toLowerCase(Locale.ROOT)) != null;
	}

	private static void set(Rule rule, String setting, String value) {
		if (setting.equals("message")) {
			rule.setMessage(value);
		} else {
			rule.setSeverity(Severity.get(value.trim().toLowerCase(Locale.ROOT)));
		}
	}

	private static boolean isThere(Map<String, String> details, String key) {
		return details.get(key) != null && !details.get(key).isBlank();
	}

	private static List<OtherDetail> others(Map<String, String> details, Set<String> used) {
		List<OtherDetail> others = new ArrayList<>();
		details.forEach((key, value) -> {
			if (!used.contains(key)) {
				OtherDetail other = F.createOtherDetail();
				other.setKey(key);
				other.setValue(value);
				others.add(other);
			}
		});
		return others;
	}

	// --- writing

	/**
	 * The details that declare some rules.
	 *
	 * @param before the details there were, which are returned if they say the
	 *               same already, and otherwise show how they were written
	 */
	static Map<String, String> write(boolean onClass, Content content, Map<String, String> before) {
		if (read(onClass, before).sameAs(content)) {
			return before;
		}
		Map<String, String> details = new LinkedHashMap<>();
		Map<String, Map<String, String>> settings = new LinkedHashMap<>();
		if (!onClass) {
			SETTINGS.forEach(setting -> settings.put(setting, settingsOf(content.rules(), setting, before)));
		}
		for (Rule rule : content.rules()) {
			List<String> keys = keysOf(rule);
			valuesOf(rule).forEach((key, value) -> details.putIfAbsent(key, value));
			for (String setting : SETTINGS) {
				if (onClass) {
					String value = valueOf(rule, setting);
					keys.stream().filter(key -> value != null).forEach(key -> details.putIfAbsent(key + "." + setting, value));
				} else {
					settings.get(setting).forEach((key, value) -> {
						if (key.indexOf('.') > 0 && keys.contains(key.substring(0, key.indexOf('.')))) {
							details.putIfAbsent(key, value);
						}
					});
				}
			}
			if (rule instanceof ConditionRule condition && text(condition.getFeature()) != null && !keys.isEmpty()) {
				details.putIfAbsent(condition.getName() + ".feature", condition.getFeature());
			}
		}
		settings.forEach((setting, values) -> values.forEach(details::putIfAbsent));
		content.others().forEach(other -> details.putIfAbsent(other.getKey(), other.getValue()));
		return details;
	}

	/** How the rules of a feature say one of their settings: shared, or each its own. */
	private static Map<String, String> settingsOf(List<Rule> rules, String setting, Map<String, String> before) {
		// As it was, if that still says it.
		Map<String, String> kept = new LinkedHashMap<>();
		Set<String> keys = new LinkedHashSet<>();
		rules.forEach(rule -> keys.addAll(keysOf(rule)));
		boolean own = false;
		for (String key : keys) {
			if (isThere(before, key + "." + setting)) {
				kept.put(key + "." + setting, before.get(key + "." + setting));
				own = true;
			}
		}
		if (isThere(before, setting) && isRight(setting, before.get(setting))) {
			kept.put(setting, before.get(setting));
		}
		if (rules.stream().allMatch(rule -> Objects.equals(valueOf(rule, setting), effective(rule, setting, kept)))) {
			return kept;
		}
		Set<String> values = new LinkedHashSet<>();
		rules.forEach(rule -> values.add(valueOf(rule, setting)));
		Map<String, String> written = new LinkedHashMap<>();
		for (Rule rule : rules) {
			String value = valueOf(rule, setting);
			if (value != null && !keysOf(rule).isEmpty()) {
				String key = keysOf(rule).stream().filter(each -> isThere(before, each + "." + setting)).findFirst()
						.orElse(keysOf(rule).get(0));
				written.put(own || values.size() > 1 ? key + "." + setting : setting, value);
			}
		}
		return written;
	}

	private static String effective(Rule rule, String setting, Map<String, String> details) {
		Rule read = F.createNotBlankRule();
		readSettings(read, details, new HashSet<>(), keysOf(rule), true);
		return valueOf(read, setting);
	}

	/** What a rule says for a setting, or {@code null} for the default. */
	private static String valueOf(Rule rule, String setting) {
		if (setting.equals("message")) {
			return text(rule.getMessage());
		}
		return rule.getSeverity() == Severity.ERROR ? null : rule.getSeverity().getLiteral();
	}

	/** The keys that declare a rule, or none while it isn't complete enough to be declared. */
	static List<String> keysOf(Rule rule) {
		return List.copyOf(valuesOf(rule).keySet());
	}

	private static Map<String, String> valuesOf(Rule rule) {
		Map<String, String> values = new LinkedHashMap<>();
		if (rule instanceof NotBlankRule) {
			values.put("notBlank", "true");
		} else if (rule instanceof PatternRule pattern && pattern.getPattern() != null) {
			values.put("pattern", pattern.getPattern());
		} else if (rule instanceof RangeRule range) {
			if (text(range.getMin()) != null) {
				values.put("min", range.getMin());
			}
			if (text(range.getMax()) != null) {
				values.put("max", range.getMax());
			}
		} else if (rule instanceof UniqueRule unique && text(unique.getKey()) != null) {
			values.put("uniqueBy", unique.getKey());
		} else if (rule instanceof ConditionRule condition && text(condition.getName()) != null) {
			values.put(condition.getName(), condition.getCondition() == null ? "" : condition.getCondition());
		}
		return values;
	}

	private static String text(String value) {
		return value == null || value.isBlank() ? null : value;
	}

	static boolean isOnClass(RuledElement element) {
		return element.getElement() instanceof EClass;
	}
}

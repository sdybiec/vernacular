/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit.assist;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;

import com.humanfactor.emf.vernacular.edit.action.SetValues;
import com.humanfactor.emf.vernacular.edit.assist.TextAssist.Proposal;
import com.humanfactor.emf.vernacular.edit.label.LabelTemplate;
import com.humanfactor.emf.vernacular.edit.preference.Preference;
import com.humanfactor.emf.vernacular.edit.preference.PreferenceType;
import com.humanfactor.emf.vernacular.edit.preference.Preferences;
import com.humanfactor.emf.vernacular.edit.tree.TreeOrder;
import com.humanfactor.emf.vernacular.expression.Condition;
import com.humanfactor.emf.vernacular.expression.path.ModelPath;
import com.humanfactor.emf.vernacular.expression.path.ModelPath.FeatureStep;

/**
 * Completes the texts that refer to a model: {@linkplain ModelPath paths},
 * {@linkplain Condition conditions}, {@linkplain LabelTemplate label
 * templates}, {@linkplain TreeOrder orders} and the {@linkplain SetValues
 * values an action sets}. Each reads the text before the caret as its parser
 * does, so what it offers is what the parser accepts there. Where the text
 * before the caret is wrong, it offers nothing.
 */
public final class ExpressionAssist {

	private final String text;
	private final int caret;
	private final Collection<Preference> preferences;
	private final Map<String, Proposal> proposals = new LinkedHashMap<>();
	private Proposal exact;

	private ExpressionAssist(String text, int caret, Collection<Preference> preferences) {
		this.text = text == null ? "" : text;
		this.caret = Math.max(0, Math.min(caret, this.text.length()));
		this.preferences = preferences;
	}

	/**
	 * Completes a path.
	 *
	 * @param from   the classes it can start from; one that applies to any of
	 *               them is offered
	 * @param offers which features to offer; a reference to an object is always
	 *               offered, since a path can go on from it
	 */
	public static List<Proposal> path(Collection<EClass> from, Predicate<EStructuralFeature> offers, String text,
			int caret) {
		ExpressionAssist assist = new ExpressionAssist(text, caret, List.of());
		assist.path(from, assist.skipSpace(0), offers);
		return assist.found();
	}

	/**
	 * Completes a condition on objects of a class.
	 *
	 * @param preferences the preferences it can name
	 */
	public static List<Proposal> condition(EClass eClass, Collection<Preference> preferences, String text, int caret) {
		ExpressionAssist assist = new ExpressionAssist(text, caret, preferences);
		assist.condition(eClass, 0);
		return assist.found();
	}

	/**
	 * Completes a label template for objects of a class.
	 *
	 * @param preferences the preferences it can show
	 */
	public static List<Proposal> template(EClass eClass, Collection<Preference> preferences, String text, int caret) {
		ExpressionAssist assist = new ExpressionAssist(text, caret, preferences);
		assist.template(eClass);
		return assist.found();
	}

	/** Completes how the navigator orders values of a class. */
	public static List<Proposal> order(EClass eClass, String text, int caret) {
		ExpressionAssist assist = new ExpressionAssist(text, caret, List.of());
		assist.order(eClass);
		return assist.found();
	}

	/** Completes the values an action sets on objects of a class. */
	public static List<Proposal> values(EClass eClass, String text, int caret) {
		ExpressionAssist assist = new ExpressionAssist(text, caret, List.of());
		assist.values(eClass);
		return assist.found();
	}

	/** What is found, with what is already typed in full first, so that accepting the first changes nothing. */
	private List<Proposal> found() {
		List<Proposal> found = new ArrayList<>(proposals.values());
		if (exact != null && found.remove(exact)) {
			found.add(0, exact);
		}
		return List.copyOf(found);
	}

	private int skipSpace(int from) {
		int at = from;
		while (at < caret && Character.isWhitespace(text.charAt(at))) {
			at++;
		}
		return at;
	}

	private void add(int start, String insert, String label, String description) {
		add(start, insert, insert.length(), label, description);
	}

	/**
	 * Offers text in place of what is typed from {@code start}, if it starts
	 * with that. The rest of a word the caret is in goes too.
	 *
	 * @param within where the caret goes in the inserted text
	 */
	private void add(int start, String insert, int within, String label, String description) {
		String typed = text.substring(start, caret);
		if (!insert.regionMatches(true, 0, typed, 0, typed.length())) {
			return;
		}
		int end = caret;
		if (!typed.isEmpty()) {
			while (end < text.length() && Character.isJavaIdentifierPart(text.charAt(end))) {
				end++;
			}
		}
		char last = insert.charAt(insert.length() - 1);
		if ((last == ' ' || last == ')' && !typed.isEmpty()) && end < text.length() && text.charAt(end) == last) {
			end++; // already there
		}
		Proposal proposal = new Proposal(text.substring(0, start) + insert + text.substring(end), start + within, label,
				description);
		proposals.putIfAbsent(insert, proposal);
		if (insert.strip().equals(typed) && !typed.isEmpty()) {
			exact = proposal;
		}
	}

	// Paths

	private void path(Collection<EClass> from, int start, Predicate<EStructuralFeature> offers) {
		int step = stepStart(start);
		for (EClass eClass : from) {
			Set<EClass> classes = classesAt(eClass, start, step);
			for (EStructuralFeature feature : common(classes)) {
				if (offers.test(feature) || isObjects(feature)) {
					add(step, feature.getName(), described(feature), help(feature));
					if (feature instanceof EReference reference
							&& reference.getEReferenceType().getEAllStructuralFeatures().contains(reference)) {
						add(step, feature.getName() + "*", feature.getName() + "*",
								"Follows " + feature.getName() + " any number of times, including none");
					}
				}
			}
			containers(classes, step, true, "");
			incoming(classes, step, true, "");
		}
	}

	private int stepStart(int start) {
		return skipSpace(Math.max(start, text.lastIndexOf('.', caret - 1) + 1));
	}

	/** The classes the step being typed starts from; none if the steps before it are wrong or end at a value. */
	private Set<EClass> classesAt(EClass eClass, int start, int step) {
		int dot = text.lastIndexOf('.', step - 1);
		try {
			return dot < start || step == start ? Set.of(eClass) : ModelPath.classesAfter(eClass, text.substring(start, dot));
		} catch (IllegalArgumentException e) {
			return Set.of();
		}
	}

	private static List<EStructuralFeature> common(Set<EClass> classes) {
		if (classes.isEmpty()) {
			return List.of();
		}
		return classes.iterator().next().getEAllStructuralFeatures().stream()
				.filter(feature -> classes.stream().allMatch(c -> c.getEStructuralFeature(feature.getName()) == feature))
				.toList();
	}

	/**
	 * Offers the steps to an object's container.
	 *
	 * @param close what to add after them, before which the caret stays
	 */
	private void containers(Set<EClass> classes, int step, boolean repeats, String close) {
		if (classes.isEmpty()) {
			return;
		}
		Set<EClass> containers = ModelPath.containersOf(classes);
		if (containers.isEmpty()) {
			return;
		}
		String names = containers.stream().map(EClass::getName).collect(Collectors.joining(", "));
		add(step, "^" + close, 1, "^ : " + names, "The object that contains it");
		if (containers.size() > 1) {
			for (EClass container : containers) {
				String named = "^(" + container.getName() + ")";
				add(step, named + close, named.length(), named,
						"The object that contains it, when that is a " + container.getName());
			}
		}
		if (repeats) {
			add(step, "^*", "^*", "The object and everything that contains it");
		}
	}

	/**
	 * Offers the steps to the objects that refer to an object.
	 *
	 * @param close what to add after them, before which the caret stays
	 */
	private void incoming(Set<EClass> classes, int step, boolean repeats, String close) {
		List<EReference> references = ModelPath.incomingOf(classes);
		for (EReference reference : references) {
			EClass owner = reference.getEContainingClass();
			boolean named = references.stream().anyMatch(each -> each != reference && each.getName().equals(reference.getName()));
			String inserted = "~" + reference.getName() + (named ? "(" + owner.getName() + ")" : "");
			try {
				classes.forEach(eClass -> ModelPath.parse(eClass, inserted));
			} catch (IllegalArgumentException e) {
				continue; // such as where another reference of the name can't be followed back
			}
			if (close.startsWith("#")) {
				add(step, inserted + close, inserted + "#", "How many " + owner.getName() + " objects have it as " + reference.getName());
				continue;
			}
			add(step, inserted + close, inserted.length(), inserted + " : " + owner.getName() + " [*]",
					"Each " + owner.getName() + " whose " + reference.getName() + " is this object");
			if (repeats && classes.stream().anyMatch(eClass -> eClass.isSuperTypeOf(owner) || owner.isSuperTypeOf(eClass))
					&& reference.getEReferenceType().isSuperTypeOf(owner)) {
				add(step, inserted + "*", inserted + "*", "Follows " + inserted + " any number of times, including none");
			}
		}
	}

	private static boolean isObjects(EStructuralFeature feature) {
		return feature instanceof EReference;
	}

	private static String described(EStructuralFeature feature) {
		EClassifier type = feature.getEType();
		return feature.getName() + (type == null ? "" : " : " + type.getName()) + (feature.isMany() ? " [*]" : "");
	}

	private static String help(EStructuralFeature feature) {
		String documentation = org.eclipse.emf.ecore.util.EcoreUtil.getDocumentation(feature);
		String declared = "Declared by " + feature.getEContainingClass().getName();
		return documentation == null || documentation.isBlank() ? declared : documentation.strip() + "\n\n" + declared;
	}

	// Conditions

	/** Completes the condition that starts at a place, split as {@link Condition} splits it. */
	private void condition(EClass eClass, int from) {
		int start = skipSpace(from);
		String before = text.substring(start, caret);
		if (!before.startsWith("any ")) {
			for (String word : List.of(" or ", " and ")) {
				int last = before.lastIndexOf(word);
				if (last >= 0) {
					condition(eClass, start + last + word.length());
					return;
				}
			}
			simple(eClass, start, before);
			return;
		}
		int path = skipSpace(start + "any ".length());
		int colon = before.indexOf(':');
		if (colon < 0) {
			int word = wordStart();
			if (word <= path) {
				path(List.of(eClass), path, ExpressionAssist::isObjects);
			} else if (reached(eClass, text.substring(path, word)) != null) {
				colon(word);
			}
			return;
		}
		EClass reached = reached(eClass, before.substring("any ".length(), colon));
		if (reached != null) {
			condition(reached, start + colon + 1);
		}
	}

	/** Offers the colon right after a path, in place of the space typed there. */
	private void colon(int word) {
		if (word < caret) {
			return;
		}
		String before = text.substring(0, caret).stripTrailing();
		String after = text.substring(caret);
		proposals.put(":", new Proposal(before + ": " + after, before.length() + 2, ":", "What some object there meets"));
	}

	private void simple(EClass eClass, int start, String before) {
		boolean negated = before.startsWith("not ") || before.startsWith("no ");
		boolean compares = !before.startsWith("no ");
		int term = negated ? skipSpace(start + before.indexOf(' ') + 1) : start;
		int word = wordStart();
		int equals = text.indexOf('=', term);
		if (equals >= 0 && equals < caret) {
			int literal = skipSpace(equals + 1);
			if (word > literal) {
				if (isCondition(eClass, text.substring(start, word))) {
					joiners(word);
				}
			} else if (compares) {
				String left = text.substring(term, equals).strip();
				if (left.startsWith("$")) {
					preferenceValues(left.substring(1).strip(), literal);
				} else {
					literals(last(eClass, left), literal, false);
				}
			}
			return;
		}
		if (word > term) {
			if (isCondition(eClass, text.substring(start, word))) {
				String left = text.substring(term, word).strip();
				if (compares && (left.startsWith("$") || isCompared(last(eClass, left)))) {
					add(word, "= ", "=", "Has a value");
				}
				joiners(word);
			}
			return;
		}
		if (!text.startsWith("$", term)) {
			path(List.of(eClass), term, feature -> true);
		}
		if (!negated) {
			add(term, "not ", "not", "A boolean is false, something has no value, or a comparison doesn't hold");
			add(term, "no ", "no", "There is none, as in no author");
			add(term, "any ", "any", "Some object a path reaches meets a condition, as in any books: overdue");
		}
		preferences(term, "");
	}

	/** Where the word being typed starts: after the last space. */
	private int wordStart() {
		int at = caret;
		while (at > 0 && !Character.isWhitespace(text.charAt(at - 1))) {
			at--;
		}
		return at;
	}

	private void joiners(int start) {
		add(start, "and ", "and", "Both conditions hold");
		add(start, "or ", "or", "Either condition holds");
	}

	private static boolean isCondition(EClass eClass, String text) {
		try {
			Preferences.condition(eClass, text);
			return true;
		} catch (IllegalArgumentException e) {
			return false;
		}
	}

	/** The class of the objects a path reaches, or {@code null}. */
	private static EClass reached(EClass eClass, String path) {
		try {
			var last = ModelPath.parse(eClass, path.strip()).last();
			return last instanceof ModelPath.ContainerStep ? null : last.reached();
		} catch (IllegalArgumentException e) {
			return null;
		}
	}

	/** The feature a path ends with, or {@code null}. */
	private static EStructuralFeature last(EClass eClass, String path) {
		try {
			return ModelPath.parse(eClass, path).last() instanceof FeatureStep step ? step.feature() : null;
		} catch (IllegalArgumentException e) {
			return null;
		}
	}

	private static boolean isCompared(EStructuralFeature feature) {
		return feature != null && (feature.getEType() instanceof EEnum || isBoolean(feature));
	}

	private static boolean isBoolean(EStructuralFeature feature) {
		Class<?> type = feature.getEType().getInstanceClass();
		return type == boolean.class || type == Boolean.class;
	}

	private void literals(EStructuralFeature feature, int start, boolean nullable) {
		if (feature == null) {
			return;
		}
		if (feature.getEType() instanceof EEnum eEnum) {
			eEnum.getELiterals().forEach(literal -> add(start, literal.getName(), literal.getName(),
					"A value of " + eEnum.getName()));
		} else if (isBoolean(feature)) {
			add(start, "true", "true", null);
			add(start, "false", "false", null);
		}
		Class<?> type = feature.getEType().getInstanceClass();
		if (nullable && (type == null || !type.isPrimitive())) {
			add(start, "null", "null", "Clears it");
		}
	}

	// Preferences

	private void preferences(int start, String after) {
		for (Preference preference : preferences) {
			add(start, "$" + preference.name() + after, "$" + preference.name(),
					"A preference" + (preference.label() == null ? "" : ": " + preference.label()));
		}
	}

	private void preferenceValues(String name, int start) {
		for (Preference preference : preferences) {
			if (!preference.name().equals(name)) {
				continue;
			}
			if (preference.type() == PreferenceType.BOOLEAN) {
				add(start, "true", "true", null);
				add(start, "false", "false", null);
			}
			preference.choices().stream().filter(choice -> !choice.isBlank()).forEach(choice -> add(start, choice, choice, null));
		}
	}

	// Label templates

	private void template(EClass eClass) {
		List<String> open = new ArrayList<>();
		int at = 0;
		while (at < caret) {
			char c = text.charAt(at);
			if (c == '\\') {
				at += 2;
			} else if (c == '{') {
				int end = text.indexOf('}', at);
				if (end < 0 || end >= caret) {
					value(eClass, skipSpace(at + 1));
					return;
				}
				at = end + 1;
			} else if (c == '<') {
				int name = at + (text.startsWith("</", at) ? 2 : 1);
				if (name < caret && !Character.isLetter(text.charAt(name))) {
					at++; // just a character
					continue;
				}
				int end = text.indexOf('>', at);
				if (end < 0 || end >= caret) {
					tags(at, open);
					return;
				}
				String tag = text.substring(Math.min(name, end), end);
				if (name - at == 1) {
					open.add(tag);
				} else if (!open.isEmpty()) {
					open.remove(open.size() - 1);
				}
				at = end + 1;
			} else {
				at++;
			}
		}
		if (at > caret) {
			return; // after a backslash
		}
		for (EStructuralFeature feature : eClass.getEAllStructuralFeatures()) {
			String shown = "{" + feature.getName() + "}";
			add(caret, shown, shown.length() - (isPassable(feature) ? 1 : 0), shown, help(feature));
		}
		add(caret, "[]", 1, "[ ]", "A part left out when a value in it is missing");
		tags(caret, open);
	}

	/** Completes what is inside braces: one value, without steps that reach many. */
	private void value(EClass eClass, int start) {
		if (text.startsWith("$", start)) {
			preferences(start, closing());
			return;
		}
		int step = stepStart(start);
		Set<EClass> classes = classesAt(eClass, start, step);
		int dot = text.lastIndexOf('.', step - 1);
		if (dot > start && ModelPath.parse(eClass, text.substring(start, dot)).steps().stream()
				.anyMatch(ModelPath.Step::isMany)) {
			return;
		}
		String close = closing();
		for (EStructuralFeature feature : common(classes)) {
			String name = feature.getName();
			add(step, name + close, name.length() + (isPassable(feature) ? 0 : close.length()), described(feature),
					help(feature));
			if (feature.isMany()) {
				add(step, name + "#" + close, name + "#", "How many " + name + " there are");
			}
		}
		containers(classes, step, false, close);
		incoming(classes, step, false, close);
		incoming(classes, step, false, "#" + close);
		if (step == start) {
			preferences(start, close);
		}
	}

	/** Whether a path in a template can go on from a feature. */
	private static boolean isPassable(EStructuralFeature feature) {
		return isObjects(feature) && !feature.isMany();
	}

	/** The brace to add after a value: none if there is one. */
	private String closing() {
		int close = text.indexOf('}', caret);
		int next = text.indexOf('{', caret);
		return close < 0 || next >= 0 && next < close ? "}" : "";
	}

	private void tags(int start, List<String> open) {
		if (!open.isEmpty()) {
			String close = "</" + open.get(open.size() - 1) + ">";
			add(start, close, close, "Ends the style");
		}
		for (String style : LabelTemplate.stylesInside(open)) {
			String tag = "<" + style + ">";
			add(start, tag + "</" + style + ">", tag.length(), tag, "Shows what is inside it in this style");
		}
	}

	// Orders

	private void order(EClass eClass) {
		int start = skipSpace(0);
		String before = text.substring(start, caret);
		int space = before.indexOf(' ');
		if (space < 0) {
			add(start, "label", "label", "By the text shown");
			path(List.of(eClass), start, feature -> true);
			return;
		}
		try {
			TreeOrder.parse(eClass, before.substring(0, space));
			add(skipSpace(start + space), "descending", "descending", "Last first");
		} catch (IllegalArgumentException e) {
			// No order to reverse.
		}
	}

	// An action's values

	private void values(EClass eClass) {
		int start = skipSpace(text.lastIndexOf(',', caret - 1) + 1);
		int equals = text.indexOf('=', start);
		if (equals >= 0 && equals < caret) {
			EStructuralFeature feature = eClass.getEStructuralFeature(text.substring(start, equals).strip());
			if (feature != null && SetValues.isSettable(feature)) {
				literals(feature, skipSpace(equals + 1), true);
			}
			return;
		}
		Set<String> others = new HashSet<>();
		int from = 0;
		for (String assignment : text.split(",", -1)) {
			int end = from + assignment.length();
			if (assignment.indexOf('=') >= 0 && (caret < from || caret > end)) {
				others.add(assignment.substring(0, assignment.indexOf('=')).strip());
			}
			from = end + 1;
		}
		int comma = text.indexOf(',', caret);
		boolean compared = equals >= 0 && (comma < 0 || equals < comma);
		for (EStructuralFeature feature : eClass.getEAllStructuralFeatures()) {
			if (SetValues.isSettable(feature) && !others.contains(feature.getName())) {
				add(start, feature.getName() + (compared ? "" : " = "), described((EAttribute) feature), help(feature));
			}
		}
	}
}

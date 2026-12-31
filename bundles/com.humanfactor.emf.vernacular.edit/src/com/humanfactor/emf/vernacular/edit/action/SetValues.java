/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit.action;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.eclipse.emf.common.command.CompoundCommand;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EDataType;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.osgi.util.NLS;
import com.humanfactor.emf.vernacular.edit.messages.Messages;
import com.humanfactor.emf.vernacular.edit.preference.Preferences;
import com.humanfactor.emf.vernacular.expression.Condition;

/**
 * Object actions declared without code: each sets some of an object's
 * attributes to fixed values, on one object or several at once, while a
 * condition holds:
 *
 * <pre>
 * Mark as Lost: lost = true, shelf = null when not lost
 * </pre>
 *
 * A value is written as the attribute's type reads it from a string: an
 * enumeration's name or literal, {@code true} or {@code false}, a number, or
 * text as it stands; {@code null} clears it. Values can't contain {@code ,}
 * or {@code ;}. The condition is a decorator condition
 * ({@link Condition}); without one the action is always enabled.
 */
public final class SetValues {

	private SetValues() {
	}

	/**
	 * Reads one action, such as {@code Mark as Lost: lost = true when not lost}.
	 *
	 * @param id the action's id, or {@code null} to make one from its label
	 * @throws IllegalArgumentException if the action has no label or values, a
	 *                                  name is no single-valued, changeable
	 *                                  attribute of the class, a value isn't one
	 *                                  of its type, or the condition is wrong
	 */
	public static ObjectAction parse(EClass eClass, String id, String text) {
		Parts parts = split(text);
		return of(eClass, id, parts.label(), parts.values(), parts.condition());
	}

	/**
	 * An action's text in parts, as {@link #parse} reads it.
	 *
	 * @param condition {@code null} if there is none
	 */
	public record Parts(String label, String values, String condition) {
	}

	/**
	 * Splits one action's text into its label, values and condition, without
	 * checking them against a class.
	 *
	 * @throws IllegalArgumentException if there is no {@code :}
	 */
	public static Parts split(String text) {
		int colon = text.indexOf(':');
		if (colon < 0) {
			throw new IllegalArgumentException("expected LABEL: FEATURE = VALUE, ... [when CONDITION]");
		}
		String label = text.substring(0, colon).strip();
		String rest = text.substring(colon + 1).strip();
		String condition = null;
		int when = rest.indexOf(" when ");
		if (when >= 0) {
			condition = rest.substring(when + " when ".length()).strip();
			rest = rest.substring(0, when).strip();
		} else if (rest.startsWith("when ")) {
			condition = rest.substring("when ".length()).strip();
			rest = "";
		}
		return new Parts(label, rest, condition);
	}

	/**
	 * Makes one action from its parts.
	 *
	 * @param values    {@code FEATURE = VALUE} separated by commas
	 * @param condition a decorator condition, or {@code null} or blank for none
	 * @throws IllegalArgumentException as {@link #parse} does
	 */
	public static ObjectAction of(EClass eClass, String id, String label, String values, String condition) {
		if (label == null || label.isBlank()) {
			throw new IllegalArgumentException("an action needs a label");
		}
		Map<EAttribute, Object> assignments = assignments(eClass, values == null ? "" : values);
		ObjectAction action = ObjectAction.on(eClass, id == null || id.isBlank() ? idOf(label) : id.strip(),
				label.strip()).command((domain, object) -> {
					CompoundCommand command = new CompoundCommand(CompoundCommand.MERGE_COMMAND_ALL);
					assignments.forEach((attribute, value) -> command
							.append(SetCommand.create(domain, object, attribute, value)));
					return command;
				});
		if (condition != null && !condition.isBlank()) {
			Condition check = Preferences.condition(eClass, condition.strip());
			String reason = NLS.bind(Messages.SetValues_onlyWhen, check.getSource());
			action = action.enabledWhen(objects -> objects.stream().allMatch(check) ? null : reason);
		}
		return action;
	}

	/**
	 * Reads actions separated by {@code ;}.
	 *
	 * @throws IllegalArgumentException if one is wrong; the message starts
	 *                                  with it, as in {@code In 'Lose: lsot = true', ...}
	 */
	public static List<ObjectAction> parseList(EClass eClass, String spec) {
		List<ObjectAction> actions = new ArrayList<>();
		for (String text : spec.split(";")) {
			text = text.strip();
			if (!text.isEmpty()) {
				try {
					actions.add(parse(eClass, null, text));
				} catch (IllegalArgumentException e) {
					throw new IllegalArgumentException("In '" + text + "', " + e.getMessage(), e);
				}
			}
		}
		return List.copyOf(actions);
	}

	/** An id made from a label: {@code Mark as Lost} becomes {@code mark-as-lost}. */
	public static String idOf(String label) {
		String id = label.strip().toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]+", "-")
				.replaceAll("^-+|-+$", "");
		return id.isEmpty() ? "action" : id;
	}

	/** Whether an action can set a feature: a single-valued, changeable attribute. */
	public static boolean isSettable(EStructuralFeature feature) {
		return feature instanceof EAttribute && !feature.isMany() && feature.isChangeable();
	}

	private static Map<EAttribute, Object> assignments(EClass eClass, String values) {
		Map<EAttribute, Object> assignments = new LinkedHashMap<>();
		for (String assignment : values.split(",")) {
			assignment = assignment.strip();
			if (assignment.isEmpty()) {
				continue;
			}
			int equals = assignment.indexOf('=');
			if (equals < 0) {
				throw new IllegalArgumentException("expected FEATURE = VALUE, not '" + assignment + "'");
			}
			String name = assignment.substring(0, equals).strip();
			String literal = assignment.substring(equals + 1).strip();
			EStructuralFeature feature = eClass.getEStructuralFeature(name);
			if (!(feature instanceof EAttribute attribute) || !isSettable(feature)) {
				throw new IllegalArgumentException(eClass.getName() + " has no single, changeable attribute '" + name
						+ "' to set");
			}
			assignments.put(attribute, value(attribute, literal));
		}
		if (assignments.isEmpty()) {
			throw new IllegalArgumentException("no values to set");
		}
		return assignments;
	}

	private static Object value(EAttribute attribute, String literal) {
		if (literal.equals("null")) {
			if (attribute.getEAttributeType().getInstanceClass() != null
					&& attribute.getEAttributeType().getInstanceClass().isPrimitive()) {
				throw new IllegalArgumentException(attribute.getName() + " can't be null");
			}
			return null;
		}
		EDataType type = attribute.getEAttributeType();
		try {
			if (type instanceof org.eclipse.emf.ecore.EEnum eEnum) {
				var enumLiteral = eEnum.getEEnumLiteral(literal);
				if (enumLiteral == null) {
					enumLiteral = eEnum.getEEnumLiteralByLiteral(literal);
				}
				if (enumLiteral == null) {
					throw new IllegalArgumentException(literal + " is no literal of " + eEnum.getName());
				}
				return EcoreUtil.createFromString(eEnum, enumLiteral.getLiteral());
			}
			Object value = EcoreUtil.createFromString(type, literal);
			if (value instanceof Boolean && !literal.equals("true") && !literal.equals("false")) {
				throw new IllegalArgumentException("not true or false");
			}
			return value;
		} catch (RuntimeException e) {
			if (e instanceof IllegalArgumentException && e.getMessage() != null
					&& e.getMessage().endsWith(type.getName())) {
				throw e;
			}
			throw new IllegalArgumentException("'" + literal + "' is no value of " + attribute.getName() + "'s type "
					+ type.getName(), e);
		}
	}
}

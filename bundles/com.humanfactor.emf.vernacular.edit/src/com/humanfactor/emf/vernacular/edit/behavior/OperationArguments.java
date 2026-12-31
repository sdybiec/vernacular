/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit.behavior;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

import org.eclipse.emf.common.util.Enumerator;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EDataType;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EOperation;
import org.eclipse.emf.ecore.EParameter;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.osgi.util.NLS;
import com.humanfactor.emf.vernacular.edit.DisplayNames;
import com.humanfactor.emf.vernacular.edit.messages.Messages;
import com.humanfactor.emf.vernacular.edit.value.EditedValue;
import com.humanfactor.emf.vernacular.edit.value.ValueEditor.Widget;
import com.humanfactor.emf.vernacular.edit.value.ValueEditors;

/**
 * The arguments of one call of an operation, filled in by the user: one
 * {@link Argument} per parameter, with the same kinds of field as the
 * initialization wizard. Text is converted to the parameter's type; an
 * enumeration offers its literals, and a class the objects of that class in
 * the target's model.
 */
public final class OperationArguments {

	private final EObject target;
	private final EOperation operation;
	private final Function<Object, String> labels;
	private final List<Argument> arguments = new ArrayList<>();
	private ValueEditors editors = ValueEditors.fromAnnotations();

	/**
	 * The arguments for calling an operation on an object, showing objects
	 * with a label function.
	 *
	 * @throws IllegalArgumentException if the operation takes a parameter that
	 *                                  {@link #supports} rejects
	 */
	public OperationArguments(EObject target, EOperation operation, Function<Object, String> labels) {
		this.target = Objects.requireNonNull(target, "target");
		this.operation = Objects.requireNonNull(operation, "operation");
		this.labels = labels == null ? String::valueOf : labels;
		if (!supports(operation)) {
			throw new IllegalArgumentException(Behavior.name(operation) + " takes a parameter that can't be asked for");
		}
		for (EParameter parameter : operation.getEParameters()) {
			arguments.add(new Argument(parameter));
		}
	}

	/**
	 * Whether every parameter of an operation can be asked for: it takes one
	 * value, of an enumeration, a class, or a data type with a Java class.
	 */
	public static boolean supports(EOperation operation) {
		for (EParameter parameter : operation.getEParameters()) {
			EClassifier type = parameter.getEType();
			if (parameter.isMany() || type == null
					|| type instanceof EDataType && !(type instanceof EEnum) && type.getInstanceClass() == null) {
				return false;
			}
		}
		return true;
	}

	public EObject getTarget() {
		return target;
	}

	public EOperation getOperation() {
		return operation;
	}

	/** How the arguments' values are edited, by the parameters' types. */
	public ValueEditors getValueEditors() {
		return editors;
	}

	public void setValueEditors(ValueEditors editors) {
		this.editors = Objects.requireNonNull(editors);
	}

	public List<Argument> getArguments() {
		return List.copyOf(arguments);
	}

	/** The values, in the order of the operation's parameters. */
	public List<Object> getValues() {
		return arguments.stream().map(Argument::getValue).toList();
	}

	/** The first problem: text that isn't valid, or a required argument without a value; {@code null} if none. */
	public String getProblem() {
		for (Argument argument : arguments) {
			if (argument.getError() != null) {
				return argument.getError();
			}
		}
		for (Argument argument : arguments) {
			if (argument.isMissing()) {
				return NLS.bind(Messages.OperationArguments_required, argument.getLabel());
			}
		}
		return null;
	}

	public boolean isComplete() {
		return getProblem() == null;
	}

	/** How a value is shown: an object's label, an enumeration literal's name, or text. */
	public String getText(Object value) {
		if (value == null) {
			return "";
		}
		if (value instanceof Enumerator enumerator) {
			for (Argument argument : arguments) {
				if (argument.parameter.getEType() instanceof EEnum eEnum && eEnum.getELiterals().stream()
						.anyMatch(literal -> literal == value || literal.getInstance() == value)) {
					String name = DisplayNames.enumerator(eEnum, enumerator);
					return name != null ? name : enumerator.getLiteral();
				}
			}
			return enumerator.getLiteral();
		}
		return value instanceof EObject ? labels.apply(value) : String.valueOf(value);
	}

	/** One parameter's value. */
	public final class Argument {

		private final EParameter parameter;
		private Object value;
		private String error;

		Argument(EParameter parameter) {
			this.parameter = parameter;
			EClassifier type = parameter.getEType();
			Class<?> instance = type.getInstanceClass();
			if (instance != null && instance.isPrimitive()) {
				value = type.getDefaultValue();
			} else if (type instanceof EEnum eEnum && isRequired() && !eEnum.getELiterals().isEmpty()) {
				value = eEnum.getELiterals().get(0).getInstance();
			}
		}

		public EParameter getParameter() {
			return parameter;
		}

		public String getLabel() {
			return DisplayNames.name(parameter);
		}

		/** The parameter's description, shown as help, or {@code null}. */
		public String getDescription() {
			return DisplayNames.description(parameter);
		}

		/** Whether a value is needed: the parameter's lower bound is one, or its type is primitive. */
		public boolean isRequired() {
			Class<?> instance = parameter.getEType().getInstanceClass();
			return parameter.getLowerBound() >= 1 || instance != null && instance.isPrimitive();
		}

		/** How the argument's value is edited: its widget, display format and facets. */
		public EditedValue getEditing() {
			return editors.edit(parameter.getEType());
		}

		public Widget getWidget() {
			return getEditing().getWidget();
		}

		public Object getValue() {
			return value;
		}

		/** Sets a value of the parameter's type: for check boxes and choices. */
		public void setValue(Object value) {
			error = null;
			this.value = value;
		}

		/** The value as text: in the display format if it is typed, else as the dialog shows it. */
		public String getText() {
			if (value == null) {
				return "";
			}
			EditedValue editing = getEditing();
			return editing.isText() ? editing.toText(value) : OperationArguments.this.getText(value);
		}

		/**
		 * Reads text in the display format and sets it; empty text clears it.
		 * Returns the problem, or {@code null} if the text is valid.
		 */
		public String setText(String text) {
			if (!(parameter.getEType() instanceof EDataType type) || type instanceof EEnum) {
				throw new IllegalStateException(getLabel() + " is not typed as text");
			}
			if (text == null || text.isEmpty()) {
				Class<?> instance = type.getInstanceClass();
				setValue(instance != null && instance.isPrimitive() ? type.getDefaultValue() : null);
				return null;
			}
			try {
				setValue(getEditing().parse(text, getLabel()));
				return null;
			} catch (IllegalArgumentException e) {
				error = e.getMessage();
				return error;
			}
		}

		/** The conversion problem with the last text, or {@code null}. */
		public String getError() {
			return error;
		}

		/** Whether a required argument has no value. */
		public boolean isMissing() {
			return isRequired() && (value == null || value instanceof String string && string.isBlank());
		}

		/** The values to choose from, with {@code null} first if the argument is optional. */
		public List<Object> getChoices() {
			List<Object> choices = new ArrayList<>();
			if (!isRequired()) {
				choices.add(null);
			}
			EClassifier type = parameter.getEType();
			if (type instanceof EEnum eEnum) {
				eEnum.getELiterals().forEach(literal -> choices.add(literal.getInstance()));
			} else if (type instanceof EClass) {
				EObject root = EcoreUtil.getRootContainer(target);
				List<Object> scope = root.eResource() == null ? List.of(root) : List.copyOf(root.eResource().getContents());
				for (Iterator<?> contents = EcoreUtil.getAllContents(scope, true); contents.hasNext();) {
					Object candidate = contents.next();
					if (type.isInstance(candidate)) {
						choices.add(candidate);
					}
				}
			}
			return choices;
		}

		@Override
		public String toString() {
			return "Argument[" + parameter.getName() + "]";
		}
	}
}

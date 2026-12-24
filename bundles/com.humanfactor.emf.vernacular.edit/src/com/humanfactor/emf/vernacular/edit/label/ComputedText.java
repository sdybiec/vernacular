/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit.label;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.edit.provider.StyledString;
import com.humanfactor.emf.vernacular.expression.path.ModelPath;

/**
 * Text computed from an object, such as a label or a tooltip: either a
 * {@link LabelTemplate} or a function written in code. Either way it names the
 * paths it reads, so that what shows it can be refreshed when they change.
 */
public interface ComputedText {

	/**
	 * The paths the text depends on, each starting at the object's class.
	 */
	List<ModelPath> getPaths();

	/**
	 * Computes the text with its styles.
	 *
	 * @param valueText turns a value into text, as for
	 *                  {@link LabelTemplate#render(EObject, Function)}
	 */
	StyledString renderStyled(EObject object, Function<Object, String> valueText);

	/** Computes the text without its styles. */
	default String render(EObject object, Function<Object, String> valueText) {
		return renderStyled(object, valueText).getString();
	}

	/**
	 * Text computed by a function in code.
	 *
	 * @param eClass   the class whose objects the function is given
	 * @param function returns a {@link String}, an EMF {@link StyledString},
	 *                 or {@code null} for no text; any other value is shown as
	 *                 {@link String#valueOf(Object) text}
	 * @param paths    the {@link ModelPath paths} the function reads, such as
	 *                 {@code "title"} or {@code "books.loans.due"}; when one
	 *                 changes, what shows the text is refreshed
	 * @throws IllegalArgumentException if a path does not fit the class
	 */
	static ComputedText of(EClass eClass, Function<? super EObject, ?> function, String... paths) {
		Objects.requireNonNull(function);
		List<ModelPath> parsed = new ArrayList<>();
		for (String path : paths) {
			parsed.add(ModelPath.parse(eClass, path));
		}
		List<ModelPath> fixed = List.copyOf(parsed);
		return new ComputedText() {
			@Override
			public List<ModelPath> getPaths() {
				return fixed;
			}

			@Override
			public StyledString renderStyled(EObject object, Function<Object, String> valueText) {
				Object result = function.apply(object);
				if (result instanceof StyledString styled) {
					return styled;
				}
				return new StyledString(result == null ? "" : String.valueOf(result));
			}

			@Override
			public String toString() {
				return "code for " + eClass.getName();
			}
		};
	}
}

/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit.decorate;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import com.humanfactor.emf.vernacular.expression.path.ModelPath;

/**
 * An object's undecorated icon: always the same image, or one chosen by code
 * from the paths it reads.
 *
 * @param function returns anything EMF's image registry accepts, such as a URL
 *                 or an EMF URI, or {@code null} for the item provider's icon
 * @param paths    the paths the function reads; when a value on one changes,
 *                 the icon is refreshed
 */
public record ComputedImage(Function<? super EObject, ?> function, List<ModelPath> paths) {

	public ComputedImage {
		Objects.requireNonNull(function, "function");
		paths = List.copyOf(paths);
	}

	/** Always the same image. */
	public static ComputedImage fixed(Object image) {
		Objects.requireNonNull(image, "image");
		return new ComputedImage(object -> image, List.of());
	}

	/**
	 * An image chosen by code.
	 *
	 * @throws IllegalArgumentException if a path does not fit the class
	 */
	public static ComputedImage of(EClass eClass, Function<? super EObject, ?> function, String... paths) {
		List<ModelPath> parsed = new ArrayList<>();
		for (String path : paths) {
			parsed.add(ModelPath.parse(eClass, path));
		}
		return new ComputedImage(function, parsed);
	}

	/** Returns the image for an object, or {@code null} for the item provider's. */
	public Object imageOf(EObject object) {
		return function.apply(object);
	}
}

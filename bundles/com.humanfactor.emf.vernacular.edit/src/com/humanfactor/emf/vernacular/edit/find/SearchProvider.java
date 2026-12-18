/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit.find;

import java.util.List;

import org.eclipse.emf.ecore.EObject;

/**
 * Finds objects that the built-in search does not, such as by values that are
 * computed or kept outside the model. A {@link Finder} asks each provider and
 * adds what it finds after its own matches, once per object.
 */
@FunctionalInterface
public interface SearchProvider {

	/** The objects within {@code scope}, including it, that match the query. */
	List<FindMatch> find(EObject scope, FindQuery query);
}

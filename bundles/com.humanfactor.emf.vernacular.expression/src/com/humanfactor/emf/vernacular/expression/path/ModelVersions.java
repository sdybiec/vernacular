/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.expression.path;

import java.util.regex.Pattern;

import org.eclipse.emf.ecore.EPackage;

/**
 * The version of a model that ends its package's nsURI, as in
 * {@code http://example.org/library/1.2.0}.
 */
public final class ModelVersions {

	private static final Pattern VERSION = Pattern.compile("\\d+(\\.\\d+)*");

	private ModelVersions() {
	}

	/** A package's nsURI without its model version, which every version of the package has. */
	public static String baseURI(EPackage ePackage) {
		String nsURI = ePackage.getNsURI() == null ? "" : ePackage.getNsURI();
		return of(ePackage) == null ? nsURI : nsURI.substring(0, nsURI.lastIndexOf('/'));
	}

	/** A package's model version, the last segment of its nsURI, or {@code null} if it has none. */
	public static String of(EPackage ePackage) {
		String nsURI = ePackage.getNsURI() == null ? "" : ePackage.getNsURI();
		int slash = nsURI.lastIndexOf('/');
		return slash > 0 && VERSION.matcher(nsURI.substring(slash + 1)).matches() ? nsURI.substring(slash + 1) : null;
	}

	/**
	 * Compares two model versions such as {@code 1.10.0} and {@code 1.9},
	 * number by number.
	 *
	 * @return negative, zero or positive as {@code a} is older than, the same
	 *         as, or newer than {@code b}
	 */
	public static int compare(String a, String b) {
		String[] left = a.split("\\.");
		String[] right = b.split("\\.");
		for (int i = 0; i < Math.max(left.length, right.length); i++) {
			int l = i < left.length ? number(left[i]) : 0;
			int r = i < right.length ? number(right[i]) : 0;
			if (l != r) {
				return Integer.compare(l, r);
			}
		}
		return 0;
	}

	private static int number(String text) {
		try {
			return Integer.parseInt(text.strip());
		} catch (NumberFormatException e) {
			return 0;
		}
	}
}

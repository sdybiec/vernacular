/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.vernacular.edit.value;

import java.math.BigDecimal;
import java.util.List;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

import org.eclipse.emf.ecore.EDataType;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.ecore.util.ExtendedMetaData;

/**
 * Checks a value against its data type's facets, as an XML Schema based
 * model declares them in extended metadata: bounds, lengths, patterns and
 * allowed values, including those of the types it restricts.
 */
public final class Facets {

	private Facets() {
	}

	/**
	 * What the value breaks, to complete "must …" (for example "be at least
	 * 1"), or {@code null} if it keeps every facet.
	 */
	public static String check(EDataType type, Object value) {
		if (value == null) {
			return null;
		}
		ExtendedMetaData metaData = ExtendedMetaData.INSTANCE;
		for (EDataType each = type; each != null; each = metaData.getBaseType(each)) {
			String problem = checkOne(metaData, each, value);
			if (problem != null) {
				return problem;
			}
		}
		return null;
	}

	private static String checkOne(ExtendedMetaData metaData, EDataType type, Object value) {
		List<String> enumeration = metaData.getEnumerationFacet(type);
		if (!enumeration.isEmpty() && !enumeration.contains(EcoreUtil.convertToString(type, value))) {
			return "be one of " + String.join(", ", enumeration);
		}
		if (value instanceof CharSequence text) {
			int length = text.length();
			int min = Math.max(metaData.getMinLengthFacet(type), metaData.getLengthFacet(type));
			int max = metaData.getLengthFacet(type) >= 0 ? metaData.getLengthFacet(type) : metaData.getMaxLengthFacet(type);
			if (min >= 0 && max == min && length != min) {
				return "be " + min + " characters long";
			}
			if (min > 0 && length < min) {
				return "be at least " + min + (min == 1 ? " character" : " characters") + " long";
			}
			if (max >= 0 && length > max) {
				return "be at most " + max + (max == 1 ? " character" : " characters") + " long";
			}
		}
		for (String pattern : metaData.getPatternFacet(type)) {
			try {
				if (!Pattern.matches(pattern, EcoreUtil.convertToString(type, value))) {
					return "match " + pattern;
				}
			} catch (PatternSyntaxException e) {
				// XML Schema syntax Java does not read: not checked here
			}
		}
		BigDecimal number = number(value);
		if (number != null) {
			Integer order = compare(number, metaData.getMinInclusiveFacet(type));
			if (order != null && order < 0) {
				return "be at least " + metaData.getMinInclusiveFacet(type);
			}
			order = compare(number, metaData.getMinExclusiveFacet(type));
			if (order != null && order <= 0) {
				return "be more than " + metaData.getMinExclusiveFacet(type);
			}
			order = compare(number, metaData.getMaxInclusiveFacet(type));
			if (order != null && order > 0) {
				return "be at most " + metaData.getMaxInclusiveFacet(type);
			}
			order = compare(number, metaData.getMaxExclusiveFacet(type));
			if (order != null && order >= 0) {
				return "be less than " + metaData.getMaxExclusiveFacet(type);
			}
		}
		return null;
	}

	/** How the number compares with a bound, or {@code null} if there is no numeric bound. */
	private static Integer compare(BigDecimal number, String bound) {
		if (bound == null) {
			return null;
		}
		try {
			return number.compareTo(new BigDecimal(bound.strip()));
		} catch (NumberFormatException e) {
			return null;
		}
	}

	private static BigDecimal number(Object value) {
		if (value instanceof BigDecimal decimal) {
			return decimal;
		}
		if (value instanceof Number number) {
			try {
				return new BigDecimal(number.toString());
			} catch (NumberFormatException e) {
				return null;
			}
		}
		return null;
	}
}

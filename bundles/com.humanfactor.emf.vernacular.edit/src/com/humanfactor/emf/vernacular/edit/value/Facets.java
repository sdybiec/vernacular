/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit.value;

import java.math.BigDecimal;
import java.util.List;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

import org.eclipse.emf.ecore.EDataType;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.ecore.util.ExtendedMetaData;
import org.eclipse.osgi.util.NLS;

import com.humanfactor.emf.vernacular.edit.messages.Messages;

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
			return NLS.bind(Messages.Facets_oneOf, String.join(", ", enumeration));
		}
		if (value instanceof CharSequence text) {
			int length = text.length();
			int min = Math.max(metaData.getMinLengthFacet(type), metaData.getLengthFacet(type));
			int max = metaData.getLengthFacet(type) >= 0 ? metaData.getLengthFacet(type) : metaData.getMaxLengthFacet(type);
			if (min >= 0 && max == min && length != min) {
				return NLS.bind(Messages.Facets_length, min);
			}
			if (min > 0 && length < min) {
				return min == 1 ? Messages.Facets_atLeastOneCharacter : NLS.bind(Messages.Facets_atLeastCharacters, min);
			}
			if (max >= 0 && length > max) {
				return max == 1 ? Messages.Facets_atMostOneCharacter : NLS.bind(Messages.Facets_atMostCharacters, max);
			}
		}
		for (String pattern : metaData.getPatternFacet(type)) {
			try {
				if (!Pattern.matches(pattern, EcoreUtil.convertToString(type, value))) {
					return NLS.bind(Messages.Facets_match, pattern);
				}
			} catch (PatternSyntaxException e) {
				// XML Schema syntax Java does not read: not checked here
			}
		}
		BigDecimal number = number(value);
		if (number != null) {
			Integer order = compare(number, metaData.getMinInclusiveFacet(type));
			if (order != null && order < 0) {
				return NLS.bind(Messages.Facets_atLeast, metaData.getMinInclusiveFacet(type));
			}
			order = compare(number, metaData.getMinExclusiveFacet(type));
			if (order != null && order <= 0) {
				return NLS.bind(Messages.Facets_moreThan, metaData.getMinExclusiveFacet(type));
			}
			order = compare(number, metaData.getMaxInclusiveFacet(type));
			if (order != null && order > 0) {
				return NLS.bind(Messages.Facets_atMost, metaData.getMaxInclusiveFacet(type));
			}
			order = compare(number, metaData.getMaxExclusiveFacet(type));
			if (order != null && order >= 0) {
				return NLS.bind(Messages.Facets_lessThan, metaData.getMaxExclusiveFacet(type));
			}
		}
		return null;
	}

	/**
	 * The whole numbers a type allows: its own range, such as an
	 * {@code int}'s, narrowed by its bounds facets and those of the types it
	 * restricts; {@code null} if it is not a type of whole numbers.
	 *
	 * @param bounded whether a lower and an upper bound were declared as
	 *                facets, not only the type's own range
	 */
	public record Range(long min, long max, boolean bounded) {
	}

	/** The whole numbers a type allows; see {@link Range}. */
	public static Range range(EDataType type) {
		Class<?> instance = type.getInstanceClass();
		long min;
		long max;
		if (instance == int.class || instance == Integer.class) {
			min = Integer.MIN_VALUE;
			max = Integer.MAX_VALUE;
		} else if (instance == long.class || instance == Long.class || instance == java.math.BigInteger.class) {
			min = Long.MIN_VALUE;
			max = Long.MAX_VALUE;
		} else if (instance == short.class || instance == Short.class) {
			min = Short.MIN_VALUE;
			max = Short.MAX_VALUE;
		} else if (instance == byte.class || instance == Byte.class) {
			min = Byte.MIN_VALUE;
			max = Byte.MAX_VALUE;
		} else {
			return null;
		}
		boolean lower = false;
		boolean upper = false;
		ExtendedMetaData metaData = ExtendedMetaData.INSTANCE;
		for (EDataType each = type; each != null; each = metaData.getBaseType(each)) {
			Long bound = whole(metaData.getMinInclusiveFacet(each), 0);
			if (bound == null) {
				bound = whole(metaData.getMinExclusiveFacet(each), 1);
			}
			if (bound != null && bound > min) {
				min = bound;
				lower = true;
			} else if (bound != null) {
				lower = true;
			}
			bound = whole(metaData.getMaxInclusiveFacet(each), 0);
			if (bound == null) {
				bound = whole(metaData.getMaxExclusiveFacet(each), -1);
			}
			if (bound != null && bound < max) {
				max = bound;
				upper = true;
			} else if (bound != null) {
				upper = true;
			}
		}
		return new Range(min, max, lower && upper);
	}

	/** A bound as a whole number, moved by {@code step} for an exclusive one; {@code null} if none. */
	private static Long whole(String bound, int step) {
		if (bound == null || bound.isBlank()) {
			return null;
		}
		try {
			BigDecimal value = new BigDecimal(bound.strip());
			value = step > 0 ? value.setScale(0, java.math.RoundingMode.FLOOR).add(BigDecimal.ONE)
					: step < 0 ? value.setScale(0, java.math.RoundingMode.CEILING).subtract(BigDecimal.ONE)
							: value;
			return value.setScale(0, java.math.RoundingMode.UNNECESSARY).longValueExact();
		} catch (NumberFormatException | ArithmeticException e) {
			return null;
		}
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

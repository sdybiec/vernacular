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
import java.math.BigInteger;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.NumberFormat;
import java.text.ParsePosition;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.FormatStyle;
import java.time.temporal.TemporalAccessor;
import java.time.temporal.TemporalQuery;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import org.eclipse.emf.ecore.EDataType;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.osgi.util.NLS;
import com.humanfactor.emf.vernacular.edit.DisplayNames;
import com.humanfactor.emf.vernacular.edit.messages.Messages;

/**
 * The display formats Vernacular provides: whole numbers, decimals, and
 * {@code java.time} dates and times in a locale, and the stored text for
 * everything else.
 */
public final class DisplayFormats {

	private DisplayFormats() {
	}

	/**
	 * The format for a data type when nothing else is registered: a built-in
	 * one for whole numbers, decimals and {@code java.time} values, unless the
	 * data type converts its values itself; otherwise its stored text.
	 */
	public static DisplayFormat forType(EDataType type, Locale locale) {
		Class<?> instance = type.getInstanceClass();
		if (instance != null && !converts(type)) {
			if (isWhole(instance)) {
				return whole(instance, locale);
			}
			if (isDecimal(instance)) {
				return decimal(instance, locale);
			}
			if (instance == LocalDate.class) {
				return date(locale);
			}
			if (instance == LocalDateTime.class) {
				return dateTime(locale);
			}
			if (instance == LocalTime.class) {
				return time(locale);
			}
		}
		return stored(type);
	}

	/** The text a value is stored as, converted by EMF. */
	public static DisplayFormat stored(EDataType type) {
		return new Stored(Objects.requireNonNull(type));
	}

	/** Whether a format is the stored text of {@link #stored(EDataType)}. */
	public static boolean isStored(DisplayFormat format) {
		return format instanceof Stored;
	}

	private record Stored(EDataType type) implements DisplayFormat {

		@Override
		public String format(Object value) {
			return EcoreUtil.convertToString(type, value);
		}

		@Override
		public Object parse(String text) {
			try {
				return EcoreUtil.createFromString(type, type.getInstanceClass() == String.class ? text : text.strip());
			} catch (RuntimeException e) {
				throw new IllegalArgumentException(describe(), e);
			}
		}

		@Override
		public String describe() {
			Class<?> instance = type.getInstanceClass();
			if (instance != null && isWhole(instance)) {
				return Messages.DisplayFormats_wholeNumber;
			}
			if (instance != null && isDecimal(instance)) {
				return Messages.DisplayFormats_number;
			}
			if (instance == Date.class) {
				return Messages.DisplayFormats_date;
			}
			return NLS.bind(Messages.DisplayFormats_ofType, DisplayNames.name(type).toLowerCase(Locale.ROOT),
					DisplayNames.name(type));
		}
	}

	/** Whole numbers without grouping, converted to the given class. */
	public static DisplayFormat whole(Class<?> type, Locale locale) {
		Objects.requireNonNull(type);
		Objects.requireNonNull(locale);
		return new DisplayFormat() {
			@Override
			public String format(Object value) {
				NumberFormat format = NumberFormat.getIntegerInstance(locale);
				format.setGroupingUsed(false);
				return format.format(value);
			}

			@Override
			public Object parse(String text) {
				DecimalFormat format = (DecimalFormat) NumberFormat.getIntegerInstance(locale);
				format.setGroupingUsed(false);
				format.setParseBigDecimal(true);
				BigDecimal number = parseFully(format, text);
				try {
					return convert(number.toBigIntegerExact(), type);
				} catch (ArithmeticException e) {
					throw new IllegalArgumentException(describe(), e);
				}
			}

			@Override
			public String describe() {
				return Messages.DisplayFormats_wholeNumber;
			}
		};
	}

	/** Decimal numbers with the locale's decimal separator, converted to the given class. */
	public static DisplayFormat decimal(Class<?> type, Locale locale) {
		Objects.requireNonNull(type);
		Objects.requireNonNull(locale);
		return new DisplayFormat() {
			@Override
			public String format(Object value) {
				DecimalFormat format = new DecimalFormat("0.##########", DecimalFormatSymbols.getInstance(locale));
				format.setMaximumFractionDigits(340);
				return format.format(value instanceof BigDecimal decimal ? decimal : new BigDecimal(value.toString()));
			}

			@Override
			public Object parse(String text) {
				DecimalFormat format = new DecimalFormat("0.#", DecimalFormatSymbols.getInstance(locale));
				format.setParseBigDecimal(true);
				return convert(parseFully(format, text), type);
			}

			@Override
			public String describe() {
				return Messages.DisplayFormats_number;
			}
		};
	}

	/** Dates in the locale's medium style; the short style and ISO dates are also accepted. */
	public static DisplayFormat date(Locale locale) {
		return temporal(locale, LocalDate::from, Messages.DisplayFormats_date,
				DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM),
				DateTimeFormatter.ofLocalizedDate(FormatStyle.SHORT), DateTimeFormatter.ISO_LOCAL_DATE);
	}

	/** Dates and times in the locale's medium style; the short style and ISO also accepted. */
	public static DisplayFormat dateTime(Locale locale) {
		return temporal(locale, LocalDateTime::from, Messages.DisplayFormats_dateAndTime,
				DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM),
				DateTimeFormatter.ofLocalizedDateTime(FormatStyle.SHORT), DateTimeFormatter.ISO_LOCAL_DATE_TIME);
	}

	/** Times in the locale's short style; the medium style and ISO times are also accepted. */
	public static DisplayFormat time(Locale locale) {
		return temporal(locale, LocalTime::from, Messages.DisplayFormats_time,
				DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT),
				DateTimeFormatter.ofLocalizedTime(FormatStyle.MEDIUM), DateTimeFormatter.ISO_LOCAL_TIME);
	}

	private static DisplayFormat temporal(Locale locale, TemporalQuery<?> query, String description,
			DateTimeFormatter... formatters) {
		Objects.requireNonNull(locale);
		List<DateTimeFormatter> localized = List.of(formatters).stream().map(f -> f.withLocale(locale)).toList();
		return new DisplayFormat() {
			@Override
			public String format(Object value) {
				return localized.get(0).format((TemporalAccessor) value);
			}

			@Override
			public Object parse(String text) {
				for (DateTimeFormatter formatter : localized) {
					try {
						return formatter.parse(text.strip(), query);
					} catch (DateTimeParseException e) {
						// try the next
					}
				}
				throw new IllegalArgumentException(description);
			}

			@Override
			public String describe() {
				return description;
			}
		};
	}

	private static BigDecimal parseFully(DecimalFormat format, String text) {
		String stripped = text.strip();
		ParsePosition position = new ParsePosition(0);
		Number number = format.parse(stripped, position);
		if (number == null || position.getIndex() != stripped.length()) {
			throw new IllegalArgumentException("not a number: " + text);
		}
		return (BigDecimal) number;
	}

	private static Object convert(Number number, Class<?> type) {
		try {
			if (type == int.class || type == Integer.class) {
				return new BigDecimal(number.toString()).intValueExact();
			}
			if (type == long.class || type == Long.class) {
				return new BigDecimal(number.toString()).longValueExact();
			}
			if (type == short.class || type == Short.class) {
				return new BigDecimal(number.toString()).shortValueExact();
			}
			if (type == byte.class || type == Byte.class) {
				return new BigDecimal(number.toString()).byteValueExact();
			}
		} catch (ArithmeticException e) {
			throw new IllegalArgumentException("out of range: " + number, e);
		}
		if (type == BigInteger.class) {
			return new BigDecimal(number.toString()).toBigInteger();
		}
		if (type == double.class || type == Double.class) {
			return number.doubleValue();
		}
		if (type == float.class || type == Float.class) {
			return number.floatValue();
		}
		return new BigDecimal(number.toString());
	}

	static boolean isWhole(Class<?> type) {
		return type == int.class || type == Integer.class || type == long.class || type == Long.class
				|| type == short.class || type == Short.class || type == byte.class || type == Byte.class
				|| type == BigInteger.class;
	}

	static boolean isDecimal(Class<?> type) {
		return type == double.class || type == Double.class || type == float.class || type == Float.class
				|| type == BigDecimal.class;
	}

	/** Whether a data type converts its values itself, through a conversion delegate. */
	private static boolean converts(EDataType type) {
		return type instanceof EDataType.Internal internal && internal.getConversionDelegate() != null;
	}
}

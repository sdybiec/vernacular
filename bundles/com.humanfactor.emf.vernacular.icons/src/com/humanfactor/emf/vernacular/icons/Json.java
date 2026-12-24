/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.icons;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Reads and writes JSON as maps, lists, strings, numbers, booleans and {@code null}, for an icon library's registry. */
final class Json {

	private static final int DEEPEST = 100;

	private final String text;
	private int at;

	private Json(String text) {
		this.text = text;
	}

	/** @throws IllegalArgumentException if the text isn't JSON, saying where */
	static Object read(String text) {
		Json json = new Json(text);
		Object value = json.value(0);
		json.space();
		if (json.at < text.length()) {
			throw json.wrong("the end");
		}
		return value;
	}

	private Object value(int depth) {
		if (depth > DEEPEST) {
			throw wrong("less nesting");
		}
		space();
		char next = at < text.length() ? text.charAt(at) : 0;
		return switch (next) {
		case '{' -> object(depth);
		case '[' -> array(depth);
		case '"' -> string();
		case 't' -> word("true", Boolean.TRUE);
		case 'f' -> word("false", Boolean.FALSE);
		case 'n' -> word("null", null);
		default -> number();
		};
	}

	private Map<String, Object> object(int depth) {
		Map<String, Object> object = new LinkedHashMap<>();
		at++;
		if (!is('}')) {
			do {
				space();
				String name = string();
				if (!is(':')) {
					throw wrong("a colon");
				}
				object.put(name, value(depth + 1));
			} while (is(','));
			if (!is('}')) {
				throw wrong("a comma or }");
			}
		}
		return object;
	}

	private List<Object> array(int depth) {
		List<Object> array = new ArrayList<>();
		at++;
		if (!is(']')) {
			do {
				array.add(value(depth + 1));
			} while (is(','));
			if (!is(']')) {
				throw wrong("a comma or ]");
			}
		}
		return array;
	}

	private String string() {
		if (at >= text.length() || text.charAt(at) != '"') {
			throw wrong("a quoted text");
		}
		StringBuilder string = new StringBuilder();
		for (at++; at < text.length() && text.charAt(at) != '"'; at++) {
			char c = text.charAt(at);
			string.append(c == '\\' ? escaped() : c);
		}
		if (at >= text.length()) {
			throw wrong("a closing quote");
		}
		at++;
		return string.toString();
	}

	private char escaped() {
		at++;
		char c = at < text.length() ? text.charAt(at) : 0;
		switch (c) {
		case '"', '\\', '/':
			return c;
		case 'b':
			return '\b';
		case 'f':
			return '\f';
		case 'n':
			return '\n';
		case 'r':
			return '\r';
		case 't':
			return '\t';
		case 'u':
			if (at + 4 < text.length() && text.substring(at + 1, at + 5).matches("[0-9a-fA-F]{4}")) {
				at += 4;
				return (char) Integer.parseInt(text.substring(at - 3, at + 1), 16);
			}
			throw wrong("four hexadecimal digits");
		default:
			throw wrong("an escape such as \\n");
		}
	}

	private Object word(String word, Object value) {
		if (!text.startsWith(word, at)) {
			throw wrong("a value");
		}
		at += word.length();
		return value;
	}

	private BigDecimal number() {
		int start = at;
		while (at < text.length() && "+-.eE0123456789".indexOf(text.charAt(at)) >= 0) {
			at++;
		}
		try {
			return new BigDecimal(text.substring(start, at));
		} catch (NumberFormatException e) {
			at = start;
			throw wrong("a value");
		}
	}

	private boolean is(char c) {
		space();
		if (at < text.length() && text.charAt(at) == c) {
			at++;
			return true;
		}
		return false;
	}

	private void space() {
		while (at < text.length() && " \t\r\n".indexOf(text.charAt(at)) >= 0) {
			at++;
		}
	}

	private IllegalArgumentException wrong(String expected) {
		long line = text.substring(0, Math.min(at, text.length())).chars().filter(c -> c == '\n').count() + 1;
		return new IllegalArgumentException("line " + line + " should have " + expected);
	}

	/** The text of a value, with each member of an object and each object in a list on lines of their own. */
	static String write(Object value) {
		StringBuilder out = new StringBuilder();
		write(value, "\n", out);
		return out.append('\n').toString();
	}

	private static void write(Object value, String line, StringBuilder out) {
		if (value instanceof Map<?, ?> object) {
			String separator = "";
			out.append('{');
			for (Map.Entry<?, ?> member : object.entrySet()) {
				out.append(separator).append(line).append("  ");
				quote((String) member.getKey(), out);
				out.append(": ");
				write(member.getValue(), line + "  ", out);
				separator = ",";
			}
			out.append(object.isEmpty() ? "}" : line + "}");
		} else if (value instanceof List<?> array) {
			boolean lines = array.stream().anyMatch(each -> each instanceof Map || each instanceof List);
			String separator = "";
			out.append('[');
			for (Object each : array) {
				out.append(separator).append(lines ? line + "  " : separator.isEmpty() ? "" : " ");
				write(each, line + "  ", out);
				separator = ",";
			}
			out.append(lines ? line + "]" : "]");
		} else if (value instanceof String string) {
			quote(string, out);
		} else {
			out.append(value);
		}
	}

	private static void quote(String string, StringBuilder out) {
		out.append('"');
		for (int i = 0; i < string.length(); i++) {
			char c = string.charAt(i);
			switch (c) {
			case '"' -> out.append("\\\"");
			case '\\' -> out.append("\\\\");
			case '\n' -> out.append("\\n");
			case '\r' -> out.append("\\r");
			case '\t' -> out.append("\\t");
			default -> out.append(c < ' ' ? String.format("\\u%04x", (int) c) : String.valueOf(c));
			}
		}
		out.append('"');
	}
}

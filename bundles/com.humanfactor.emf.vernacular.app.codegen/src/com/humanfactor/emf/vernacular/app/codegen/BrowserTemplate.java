/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.app.codegen;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The browser application's templates, and the renderer that fills them in. The templates are plain files in this
 * bundle's {@code browser} folder, rendered by this class and by the TypeScript renderer in Vernacular's {@code web/},
 * which must write the same bytes:
 * <ul>
 * <li>{@code {{name}}} is replaced by the value {@code name}, which must be text.</li>
 * <li>A line that holds only {@code {{#name}}} opens a section, closed by a line that holds only {@code {{/name}}}.
 * The section's lines are kept if {@code name} is {@code true}; if it is a list, they are written once for each of its
 * items, whose values come first inside the section; for an empty list or {@code false}, they are left out.</li>
 * <li>{@code {{^name}}} opens a section kept only if {@code name} is {@code false} or an empty list.</li>
 * <li>A line that holds a section's tag is not written; every line written ends with a line feed.</li>
 * </ul>
 * An unknown name, a section that isn't closed or a value of the wrong kind is an error.
 */
public final class BrowserTemplate {

	/** Where the templates are, beside this class. */
	static final String FOLDER = "browser/";

	private static final Pattern TAG = Pattern.compile("\\s*\\{\\{([#^/])(\\w+)\\}\\}\\s*");
	private static final Pattern PLACEHOLDER = Pattern.compile("\\{\\{(\\w+)\\}\\}");

	/** A file of the browser application: its template, where it goes, and whether it is written only once. */
	public record File(String template, String path, boolean once) {
	}

	private BrowserTemplate() {
	}

	/** The browser application's files, as {@code browser/files.txt} lists them. */
	public static List<File> files() {
		List<File> files = new ArrayList<>();
		for (String line : read("files.txt").split("\n")) {
			String trimmed = line.trim();
			if (trimmed.isEmpty() || trimmed.startsWith("#")) {
				continue;
			}
			String[] parts = trimmed.split("\\s+");
			files.add(new File(parts[0], parts[1], parts.length > 2 && "once".equals(parts[2])));
		}
		return files;
	}

	/** The versions a generated application asks for, as {@code browser/versions.properties} gives them. */
	public static Map<String, String> versions() {
		Properties properties = new Properties();
		try (InputStream in = open("versions.properties")) {
			properties.load(in);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
		Map<String, String> versions = new LinkedHashMap<>();
		properties.stringPropertyNames().stream().sorted().forEach(key -> versions.put(key, properties.getProperty(key)));
		return versions;
	}

	/** A file of the {@code browser} folder, as text. */
	public static String read(String name) {
		try (InputStream in = open(name)) {
			return new String(in.readAllBytes(), StandardCharsets.UTF_8).replace("\r\n", "\n");
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private static InputStream open(String name) throws IOException {
		InputStream in = BrowserTemplate.class.getResourceAsStream(FOLDER + name);
		if (in == null) {
			throw new IOException("The browser template " + name + " is missing");
		}
		return in;
	}

	/**
	 * Fills in a template.
	 *
	 * @param template the template's text
	 * @param values text, {@code Boolean}s and lists of maps of values, by name
	 * @throws IllegalArgumentException if the template names an unknown value, uses one of the wrong kind, or leaves a
	 *             section open
	 */
	public static String render(String template, Map<String, ?> values) {
		List<String> lines = new ArrayList<>(Arrays.asList(template.replace("\r\n", "\n").split("\n", -1)));
		if (!lines.isEmpty() && lines.get(lines.size() - 1).isEmpty()) {
			lines.remove(lines.size() - 1);
		}
		Deque<Map<String, ?>> scopes = new ArrayDeque<>();
		scopes.push(values);
		StringBuilder out = new StringBuilder();
		render(lines, 0, null, scopes, out, true);
		return out.toString();
	}

	private static int render(List<String> lines, int start, String closing, Deque<Map<String, ?>> scopes,
			StringBuilder out, boolean write) {
		int i = start;
		while (i < lines.size()) {
			String line = lines.get(i);
			Matcher tag = TAG.matcher(line);
			if (!tag.matches()) {
				if (write) {
					out.append(substitute(line, scopes, i)).append('\n');
				}
				i++;
				continue;
			}
			String kind = tag.group(1);
			String name = tag.group(2);
			if ("/".equals(kind)) {
				if (!name.equals(closing)) {
					throw new IllegalArgumentException("Line " + (i + 1) + " closes " + name + ", which isn't open");
				}
				return i + 1;
			}
			Object value = write ? lookup(name, scopes, i) : null;
			if ("#".equals(kind) && value instanceof List<?> items && !items.isEmpty()) {
				int next = i + 1;
				for (Object item : items) {
					if (!(item instanceof Map<?, ?> map)) {
						throw new IllegalArgumentException("The list " + name + " holds something other than values");
					}
					@SuppressWarnings("unchecked")
					Map<String, ?> scope = (Map<String, ?>) map;
					scopes.push(scope);
					next = render(lines, i + 1, name, scopes, out, true);
					scopes.pop();
				}
				i = next;
			} else {
				boolean on = write && ("#".equals(kind) ? isSet(name, value, i) : !isSet(name, value, i));
				i = render(lines, i + 1, name, scopes, out, on);
			}
		}
		if (closing != null) {
			throw new IllegalArgumentException("The section " + closing + " isn't closed");
		}
		return i;
	}

	private static boolean isSet(String name, Object value, int line) {
		if (value instanceof Boolean flag) {
			return flag;
		}
		if (value instanceof List<?> items) {
			return !items.isEmpty();
		}
		throw new IllegalArgumentException("Line " + (line + 1) + " opens a section on " + name
				+ ", which is neither true or false nor a list");
	}

	private static String substitute(String line, Deque<Map<String, ?>> scopes, int index) {
		Matcher placeholder = PLACEHOLDER.matcher(line);
		StringBuilder out = new StringBuilder();
		while (placeholder.find()) {
			Object value = lookup(placeholder.group(1), scopes, index);
			if (!(value instanceof String text)) {
				throw new IllegalArgumentException("Line " + (index + 1) + " puts " + placeholder.group(1)
						+ " in the text, but it isn't text");
			}
			placeholder.appendReplacement(out, Matcher.quoteReplacement(text));
		}
		placeholder.appendTail(out);
		return out.toString();
	}

	private static Object lookup(String name, Deque<Map<String, ?>> scopes, int line) {
		for (Map<String, ?> scope : scopes) {
			if (scope.containsKey(name)) {
				return scope.get(name);
			}
		}
		throw new IllegalArgumentException("Line " + (line + 1) + " names " + name + ", which has no value");
	}
}

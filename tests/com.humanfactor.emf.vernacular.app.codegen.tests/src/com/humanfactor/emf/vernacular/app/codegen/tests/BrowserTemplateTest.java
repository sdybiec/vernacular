/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.app.codegen.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;
import com.humanfactor.emf.vernacular.app.codegen.BrowserTemplate;

/** The browser templates' renderer, whose rules the TypeScript renderer in web/ follows too. */
class BrowserTemplateTest {

	@Test
	void fillsInPlaceholders() {
		assertEquals("const name = \"Library\"; // Library\n",
				BrowserTemplate.render("const name = \"{{name}}\"; // {{name}}\n", Map.of("name", "Library")));
		assertEquals("${a} {b} {{ c }}\n", BrowserTemplate.render("${a} {b} {{ c }}\n", Map.of()),
				"only {{name}} is a placeholder");
		assertEquals("$1 \\n\n", BrowserTemplate.render("{{text}}\n", Map.of("text", "$1 \\n")),
				"values are written as they are");
	}

	@Test
	void keepsOrLeavesOutSections() {
		String template = "a\n{{#on}}\nb\n{{/on}}\n  {{^on}}  \nc\n{{/on}}\nd\n";
		assertEquals("a\nb\nd\n", BrowserTemplate.render(template, Map.of("on", true)));
		assertEquals("a\nc\nd\n", BrowserTemplate.render(template, Map.of("on", false)));
	}

	@Test
	void writesAListSectionOnceForEachItem() {
		String template = "[\n{{#items}}\n  \"{{name}}\" in {{where}},\n{{/items}}\n]\n";
		assertEquals("[\n  \"a\" in model,\n  \"b\" in model,\n]\n", BrowserTemplate.render(template,
				Map.of("where", "model", "items", List.of(Map.of("name", "a"), Map.of("name", "b")))));
		assertEquals("[\n]\n", BrowserTemplate.render(template, Map.of("items", List.of())),
				"an empty list leaves the section out, without looking up what it names");
		assertEquals("none\n",
				BrowserTemplate.render("{{^items}}\nnone\n{{/items}}\n", Map.of("items", List.of())));
	}

	@Test
	void nestsSections() {
		String template = "{{#outer}}\n{{#items}}\n{{#inner}}\n{{name}}\n{{/inner}}\n{{/items}}\n{{/outer}}\n";
		assertEquals("x\n", BrowserTemplate.render(template, Map.of("outer", true, "inner", true, "items",
				List.of(Map.of("name", "x")))));
		assertEquals("", BrowserTemplate.render(template, Map.of("outer", false)), "nothing inside is looked up");
	}

	@Test
	void endsEveryLineWithALineFeed() {
		assertEquals("a\nb\n", BrowserTemplate.render("a\r\nb", Map.of()));
		assertEquals("a\n\n", BrowserTemplate.render("a\n\n", Map.of()));
		assertEquals("", BrowserTemplate.render("", Map.of()));
	}

	@Test
	void refusesMistakes() {
		assertTrue(assertThrows(IllegalArgumentException.class, () -> BrowserTemplate.render("{{missing}}\n", Map.of()))
				.getMessage().contains("missing"));
		assertTrue(assertThrows(IllegalArgumentException.class,
				() -> BrowserTemplate.render("{{#on}}\nx\n", Map.of("on", true))).getMessage().contains("isn't closed"));
		assertTrue(assertThrows(IllegalArgumentException.class,
				() -> BrowserTemplate.render("{{/on}}\n", Map.of("on", true))).getMessage().contains("isn't open"));
		assertThrows(IllegalArgumentException.class, () -> BrowserTemplate.render("{{#name}}\n{{/name}}\n",
				Map.of("name", "text")));
		assertThrows(IllegalArgumentException.class, () -> BrowserTemplate.render("{{on}}\n", Map.of("on", true)));
	}

	@Test
	void listsTheTemplatesAndTheirFiles() {
		List<BrowserTemplate.File> files = BrowserTemplate.files();
		assertEquals(List.of("package.json", "tsconfig.json", "build.mjs", "index.html", "src/main.ts",
				"src/behavior.ts", "README.md", ".gitignore"), files.stream().map(BrowserTemplate.File::path).toList());
		assertEquals(List.of("src/behavior.ts", "README.md", ".gitignore"),
				files.stream().filter(BrowserTemplate.File::once).map(BrowserTemplate.File::path).toList());
		for (BrowserTemplate.File file : files) {
			assertTrue(!BrowserTemplate.read(file.template()).isEmpty(), file.template());
		}
	}

	@Test
	void asksForTheVersionsWebUses() throws Exception {
		Map<String, String> versions = BrowserTemplate.versions();
		String web = Files.readString(CodegenBundle.webDirectory().resolve("package.json"), StandardCharsets.UTF_8);
		assertEquals(version(web, "\"version\""), versions.get("vernacularWebVersion"));
		assertEquals(version(web, "\"@emf-sapwood/core\""), versions.get("sapwoodVersion"));
		assertEquals(version(web, "\"@emf-vellum/client\""), versions.get("vellumVersion"));
		assertEquals(version(web, "\"elkjs\""), versions.get("elkjsVersion"));
		assertEquals(version(web, "\"esbuild\""), versions.get("esbuildVersion"));
		assertEquals(version(web, "\"typescript\""), versions.get("typescriptVersion"));
	}

	/** The version a package.json gives a key, without a range's ^ or ~. */
	private static String version(String json, String key) {
		Matcher matcher = Pattern.compile(Pattern.quote(key) + "\\s*:\\s*\"[\\^~]?([^\"]+)\"").matcher(json);
		assertTrue(matcher.find(), key);
		return matcher.group(1);
	}
}

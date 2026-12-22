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

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.eclipse.emf.codegen.ecore.genmodel.GenClass;
import org.eclipse.emf.codegen.ecore.genmodel.GenModel;

/**
 * The names, location and settings of a generated browser application, which go with the desktop application's in
 * {@link ApplicationNames}: the same name, root class and file extension, and the settings {@code webProjectDirectory},
 * {@code webVellum} and {@code webCheckouts} of the same GenModel annotation.
 */
public final class BrowserNames {

	/** The suffix of the browser application's folder, after the model project's. */
	public static final String DEFAULT_SUFFIX = "web";

	private BrowserNames() {
	}

	/** The workspace path of the browser application's folder, such as {@code /org.example.library.web}. */
	public static String projectDirectory(GenModel genModel) {
		String configured = ApplicationNames.setting(genModel, "webProjectDirectory");
		if (configured != null) {
			return configured.startsWith("/") ? configured : "/" + configured;
		}
		return genModel.getModelProjectDirectory() + "." + DEFAULT_SUFFIX;
	}

	/** Whether the browser application works offline on a Vellum server. */
	public static boolean vellum(GenModel genModel) {
		return "true".equals(ApplicationNames.setting(genModel, "webVellum"));
	}

	/**
	 * The folder of Vernacular's and Bindery's checkouts the browser application takes their browser packages from,
	 * as {@code file:} dependencies; {@code null} to take them from npm.
	 */
	public static String checkouts(GenModel genModel) {
		String configured = ApplicationNames.setting(genModel, "webCheckouts");
		return configured == null ? null : configured.replaceAll("/+$", "");
	}

	/** The application's npm package name: its folder's name in lower case, such as {@code org.example.library.web}. */
	public static String npmName(GenModel genModel) {
		String directory = projectDirectory(genModel);
		String name = directory.substring(directory.lastIndexOf('/') + 1).toLowerCase(Locale.ROOT)
				.replaceAll("[^a-z0-9._-]", "-").replaceAll("^[._]+", "");
		return name.isEmpty() ? "application" : name;
	}

	/** The name of the application's script, such as {@code library} for {@code library.js}. */
	public static String scriptName(GenModel genModel) {
		String name = ApplicationNames.prefix(genModel).toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_-]", "");
		return name.isEmpty() ? "application" : name;
	}

	/**
	 * The values the browser templates are filled in with.
	 *
	 * @param ecoreSources where each package's Ecore file is, relative to the application's folder, in the order of
	 *            {@link ApplicationNames#packages}
	 * @param modelFiles the folder of the Vernacular model files, relative to the application's folder
	 */
	public static Map<String, Object> values(GenModel genModel, List<String> ecoreSources, String modelFiles) {
		Map<String, Object> values = new LinkedHashMap<>(BrowserTemplate.versions());
		String name = ApplicationNames.applicationName(genModel);
		values.put("name", name);
		values.put("nameJs", js(name));
		values.put("nameHtml", html(name));
		values.put("genModel", genModel.getModelName());
		values.put("genModelJs", js(genModel.getModelName()));
		values.put("prefix", ApplicationNames.prefix(genModel));
		values.put("npmName", npmName(genModel));
		values.put("preferencesKey", npmName(genModel));
		values.put("script", scriptName(genModel));
		values.put("documentName", ApplicationNames.prefix(genModel) + "." + ApplicationNames.extension(genModel));
		GenClass root = ApplicationNames.rootClass(genModel);
		values.put("rootClass", root.getEcoreClass().getName());
		values.put("rootNsURI", js(root.getGenPackage().getNSURI()));
		values.put("validation", ApplicationNames.validation(genModel) != ApplicationNames.Validation.NONE);
		boolean vellum = vellum(genModel);
		values.put("vellum", vellum);
		String checkouts = checkouts(genModel);
		values.put("checkouts", checkouts != null);
		values.put("vernacularWeb",
				checkouts == null ? "^" + values.get("vernacularWebVersion") : js("file:" + checkouts + "/vernacular/web"));
		values.put("binderyWeb",
				checkouts == null ? "^" + values.get("binderyWebVersion") : js("file:" + checkouts + "/bindery/web"));
		values.put("binderyWebVellum",
				checkouts == null ? "^" + values.get("binderyWebVersion") : js("file:" + checkouts + "/bindery/web-vellum"));
		List<Map<String, Object>> packages = new ArrayList<>();
		var genPackages = ApplicationNames.packages(genModel);
		for (int i = 0; i < genPackages.size(); i++) {
			Map<String, Object> each = new LinkedHashMap<>();
			String source = ecoreSources.get(i);
			each.put("ecore", js(source.substring(source.lastIndexOf('/') + 1)));
			each.put("ecoreSource", js(source));
			each.put("vernacular", js(ApplicationNames.presentationFile(genPackages.get(i))));
			packages.add(each);
		}
		values.put("packages", packages);
		values.put("modelFiles", js(modelFiles));
		return values;
	}

	/** Text for a JavaScript or JSON string in double quotes. */
	static String js(String text) {
		StringBuilder out = new StringBuilder();
		for (char c : text.toCharArray()) {
			switch (c) {
			case '\\' -> out.append("\\\\");
			case '"' -> out.append("\\\"");
			case '\n' -> out.append("\\n");
			case '\r' -> out.append("\\r");
			case '\t' -> out.append("\\t");
			default -> {
				if (c < 0x20) {
					out.append(String.format("\\u%04x", (int) c));
				} else {
					out.append(c);
				}
			}
			}
		}
		return out.toString();
	}

	/** Text for HTML. */
	static String html(String text) {
		return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
	}
}

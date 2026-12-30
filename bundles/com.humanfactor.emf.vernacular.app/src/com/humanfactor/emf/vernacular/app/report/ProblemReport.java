/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.app.report;

import java.security.SecureRandom;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * What a user passes on to report a problem: a heading and named parts. The
 * user can change each part's text and leave parts out. {@link #toText()} is
 * all there is to it, so what the user was shown is what is passed on.
 */
public final class ProblemReport {

	/** The part with the user's own words. */
	public static final String WHAT_HAPPENED = "whatHappened";
	/** The part with the session's errors. */
	public static final String ERRORS = "errors";
	/** The part with the last actions. */
	public static final String ACTIONS = "actions";
	/** The part that says what is open. */
	public static final String STATE = "state";
	/** The part on the operating system, Java and the display. */
	public static final String SYSTEM = "system";
	/** The part with the installed bundles' versions. */
	public static final String BUNDLES = "bundles";
	/** The end of the error log, which is left out at first. */
	public static final String LOG = "log";

	/** Without 0, 1, I, L and O, which are mistaken for each other when read out. */
	private static final String LETTERS = "23456789ABCDEFGHJKMNPQRSTUVWXYZ";
	private static final SecureRandom RANDOM = new SecureRandom();
	private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm:ss xxx");

	/** A named part of the report. */
	public static final class Part {

		private final String id;
		private final String title;
		private String text;
		private boolean included;

		private Part(String id, String title, String text, boolean included) {
			this.id = Objects.requireNonNull(id, "id");
			this.title = Objects.requireNonNull(title, "title");
			this.included = included;
			setText(text);
		}

		public String getId() {
			return id;
		}

		public String getTitle() {
			return title;
		}

		public String getText() {
			return text;
		}

		/** Changes the text. The user's home folder in it becomes {@code ~}. */
		public void setText(String text) {
			this.text = withoutHome(text == null ? "" : text.replace("\r\n", "\n"));
		}

		public boolean isIncluded() {
			return included;
		}

		public void setIncluded(boolean included) {
			this.included = included;
		}
	}

	private final String reference;
	private final String application;
	private final ZonedDateTime time;
	private final List<Part> parts = new ArrayList<>();

	/** @param application its name and version */
	public ProblemReport(String application, ZonedDateTime time) {
		this.application = application;
		this.time = time;
		StringBuilder random = new StringBuilder();
		for (int i = 0; i < 8; i++) {
			random.append(LETTERS.charAt(RANDOM.nextInt(LETTERS.length())));
		}
		this.reference = "P-" + DateTimeFormatter.ofPattern("uuMMdd").format(time) + "-" + random;
	}

	/** Names this report, such as {@code P-261230-7KQ4XM2D}: no other has it. */
	public String getReference() {
		return reference;
	}

	/** The parts, in order, with those left out. */
	public List<Part> getParts() {
		return List.copyOf(parts);
	}

	/** The part with an ID, or {@code null}. */
	public Part getPart(String id) {
		return parts.stream().filter(part -> part.id.equals(id)).findFirst().orElse(null);
	}

	/**
	 * Puts in a part, in the place of the one with its ID if there is one.
	 *
	 * @param included whether it is passed on unless the user leaves it out; use {@code false} for what can be private
	 */
	public Part put(String id, String title, String text, boolean included) {
		Part part = new Part(id, title, text, included);
		for (int i = 0; i < parts.size(); i++) {
			if (parts.get(i).id.equals(id)) {
				parts.set(i, part);
				return part;
			}
		}
		parts.add(part);
		return part;
	}

	/** Takes out the part with an ID, if there is one. */
	public void remove(String id) {
		parts.removeIf(part -> part.id.equals(id));
	}

	/** Lets a contributor add its parts. If it fails, the report says so. */
	public void contribute(ReportContributor contributor) {
		try {
			contributor.contribute(this);
		} catch (RuntimeException | LinkageError e) {
			String name = contributor.getClass().getName();
			put("failed." + name, "Could not be gathered", name + ": " + e.getClass().getName(), true);
		}
	}

	/** The report as it is passed on: the heading, and the parts included that have any text. */
	public String toText() {
		StringBuilder text = new StringBuilder();
		text.append("Problem report ").append(reference).append('\n').append(application).append('\n')
				.append(TIME.format(time)).append('\n');
		for (Part part : parts) {
			if (part.included && !part.text.isBlank()) {
				text.append("\n== ").append(part.title).append(" ==\n").append(part.text.strip()).append('\n');
			}
		}
		return text.toString();
	}

	/** The user's home folder as {@code ~}, since its path usually has the user's name. */
	static String withoutHome(String text) {
		return withoutHome(text, System.getProperty("user.home"));
	}

	static String withoutHome(String text, String home) {
		if (home == null || home.length() < 4) {
			return text; // such as "/", which is no one's
		}
		String plain = home.replaceAll("[/\\\\]+$", "");
		// As a path, in a URI, and escaped in a properties file; not the start of a longer name.
		String[] ways = { plain, plain.replace('\\', '/'), plain.replace('\\', '/').replace(" ", "%20"),
				plain.replace("\\", "\\\\") };
		String result = text;
		for (String way : ways) {
			int flags = home.contains("\\") ? Pattern.CASE_INSENSITIVE : 0;
			result = Pattern.compile(Pattern.quote(way) + "(?![\\p{L}\\p{N}_-])", flags).matcher(result)
					.replaceAll(Matcher.quoteReplacement("~"));
		}
		return result;
	}
}

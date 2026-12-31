/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.report;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.GZIPOutputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * What a user passes on to report a problem: a heading and named parts. The
 * user can change each part's text and leave parts out. {@link #toText()} is
 * all there is to it, so what the user was shown is what is passed on.
 */
public final class ProblemReport {

	/** The part with the user's own words. */
	public static final String WHAT_HAPPENED = "whatHappened";
	/** The part on the session before, if it didn't end normally. */
	public static final String LAST_SESSION = "lastSession";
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

	/** An attachment, and what the user chose for it. */
	public static final class Attached {

		private final String id;
		private final ReportAttachment attachment;
		private boolean included;
		private boolean invented = true;

		private Attached(String id, ReportAttachment attachment) {
			this.id = Objects.requireNonNull(id, "id");
			this.attachment = Objects.requireNonNull(attachment, "attachment");
		}

		public String getId() {
			return id;
		}

		public ReportAttachment getAttachment() {
			return attachment;
		}

		/** Whether it goes with the report; at first, no. */
		public boolean isIncluded() {
			return included;
		}

		public void setIncluded(boolean included) {
			this.included = included;
		}

		/** Whether people's details in it are invented; at first, yes. */
		public boolean isInvented() {
			return invented;
		}

		public void setInvented(boolean invented) {
			this.invented = invented;
		}
	}

	private final String reference;
	/** The form of {@link #toJson()}, which a server has to know. */
	private static final int FORM = 1;

	private final String application;
	private final String version;
	private final ZonedDateTime time;
	private List<Problem> problems = List.of();
	private final List<Part> parts = new ArrayList<>();
	private final List<Attached> attachments = new ArrayList<>();

	/** @param application its name */
	public ProblemReport(String application, ZonedDateTime time) {
		this(application, null, time);
	}

	/**
	 * @param application its name
	 * @param version     of the application, or {@code null} if it isn't known
	 */
	public ProblemReport(String application, String version, ZonedDateTime time) {
		this.application = Objects.requireNonNull(application, "application");
		this.version = version;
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

	/** Offers a file to go with the report, in the place of the one with its ID if there is one. The user has to choose it. */
	public Attached attach(String id, ReportAttachment attachment) {
		attachments.removeIf(attached -> attached.id.equals(id));
		Attached attached = new Attached(id, attachment);
		attachments.add(attached);
		return attached;
	}

	/** The files offered, with those not chosen. */
	public List<Attached> getAttachments() {
		return List.copyOf(attachments);
	}

	/** Whether the user chose to have a file go with the report. */
	public boolean hasAttachments() {
		return attachments.stream().anyMatch(Attached::isIncluded);
	}

	/** The report and the files chosen, as a zip file. */
	public byte[] toZip() throws IOException {
		StringBuilder text = new StringBuilder(toText()).append("\n== Attached ==\n");
		ByteArrayOutputStream bytes = new ByteArrayOutputStream();
		try (ZipOutputStream zip = new ZipOutputStream(bytes, StandardCharsets.UTF_8)) {
			for (Attached attached : attachments) {
				if (attached.included) {
					byte[] content = attached.attachment.write(attached.invented);
					zip.putNextEntry(new ZipEntry(attached.attachment.getFileName()));
					zip.write(content);
					zip.closeEntry();
					text.append(attached.attachment.getFileName()).append(": ").append(attached.attachment.getTitle())
							.append(attached.invented ? ", with invented personal details" : ", with real personal details")
							.append('\n');
				}
			}
			zip.putNextEntry(new ZipEntry(reference + ".txt"));
			zip.write(text.toString().getBytes(StandardCharsets.UTF_8));
			zip.closeEntry();
		}
		return bytes.toByteArray();
	}

	/** Takes out the part with an ID, if there is one. */
	public void remove(String id) {
		parts.removeIf(part -> part.id.equals(id));
	}

	/** Sets the errors that the part with errors tells of, for a server to group reports by. */
	public void setProblems(List<Problem> problems) {
		this.problems = List.copyOf(problems);
	}

	/**
	 * The report and the files chosen, for a server. It has what the user was shown and nothing else. An error's class and
	 * methods come once more by themselves, unless the user left out the errors or took this one out of the text.
	 */
	public byte[] toJson() throws IOException {
		StringBuilder json = new StringBuilder("{\"form\":").append(FORM);
		member(json, "reference", reference);
		member(json, "application", application);
		member(json, "version", version == null ? "0" : version);
		member(json, "time", DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(time));
		json.append(",\"parts\":[");
		String separator = "";
		for (Part part : parts) {
			if (part.included && !part.text.isBlank()) {
				json.append(separator).append("{\"id\":");
				quote(json, part.id);
				member(json, "title", part.title);
				member(json, "text", part.text.strip());
				json.append('}');
				separator = ",";
			}
		}
		json.append("],\"errors\":[");
		separator = "";
		for (Problem problem : problems) {
			if (tells(ERRORS, problem) || tells(LAST_SESSION, problem)) {
				json.append(separator).append("{\"fingerprint\":");
				quote(json, problem.fingerprint());
				json.append(",\"count\":").append(problem.count()).append(",\"exceptions\":[");
				String comma = "";
				for (Problem.Thrown thrown : problem.exceptions()) {
					json.append(comma).append("{\"type\":");
					quote(json, thrown.type());
					json.append(",\"methods\":[");
					for (int i = 0; i < thrown.methods().size(); i++) {
						json.append(i == 0 ? "" : ",");
						quote(json, thrown.methods().get(i));
					}
					json.append("]}");
					comma = ",";
				}
				json.append("]}");
				separator = ",";
			}
		}
		json.append("],\"attached\":[");
		separator = "";
		for (Attached attached : attachments) {
			if (attached.included) {
				ByteArrayOutputStream packed = new ByteArrayOutputStream();
				try (GZIPOutputStream zip = new GZIPOutputStream(packed)) {
					zip.write(attached.attachment.write(attached.invented));
				}
				json.append(separator).append("{\"name\":");
				quote(json, attached.attachment.getFileName());
				member(json, "title", attached.attachment.getTitle());
				json.append(",\"invented\":").append(attached.invented);
				member(json, "content", Base64.getEncoder().encodeToString(packed.toByteArray()));
				json.append('}');
				separator = ",";
			}
		}
		return json.append("]}").toString().getBytes(StandardCharsets.UTF_8);
	}

	private boolean tells(String id, Problem problem) {
		Part part = getPart(id);
		return part != null && part.included && part.text.contains(problem.fingerprint());
	}

	private static void member(StringBuilder json, String name, String value) {
		json.append(",\"").append(name).append("\":");
		quote(json, value);
	}

	private static void quote(StringBuilder json, String text) {
		json.append('"');
		for (int i = 0; i < text.length(); i++) {
			char c = text.charAt(i);
			if (c == '"' || c == '\\') {
				json.append('\\').append(c);
			} else if (c < ' ' || c == 0x7f || Character.isSurrogate(c)) {
				// A surrogate without its other half can't be written as UTF-8
				json.append(String.format("\\u%04x", (int) c));
			} else {
				json.append(c);
			}
		}
		json.append('"');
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
		text.append("Problem report ").append(reference).append('\n').append(application)
				.append(version == null ? "" : " " + version).append('\n')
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

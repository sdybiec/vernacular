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

import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.UnaryOperator;

import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.IStatus;

/**
 * An error of this session, and how often it happened.
 *
 * @param fingerprint says whether two errors are the same one: see {@link #fingerprint(IStatus)}
 * @param details     the message and stack trace of the first, which can hold values from the model
 * @param exceptions  the exception and its causes, the innermost last; none if the error had no exception
 */
public record Problem(String fingerprint, Instant first, Instant last, int count, String details, List<Thrown> exceptions) {

	/** An exception's class and methods, without what it says. There is nothing private in it. */
	public record Thrown(String type, List<String> methods) {
	}

	private static final int FRAMES = 5;
	private static final int MOST_CAUSES = 20;
	private static final int MOST_METHODS = 30;
	private static final int LONGEST_NAME = 300;
	/** A stack overflow's trace has over a thousand lines. */
	private static final int MOST_LINES = 200;

	static Problem of(IStatus status, Instant time) {
		return new Problem(fingerprint(status), time, time, 1, details(status), exceptions(status));
	}

	Problem masked(UnaryOperator<String> mask) {
		return new Problem(fingerprint, first, last, count, mask.apply(details), exceptions);
	}

	Problem again(Instant time) {
		return new Problem(fingerprint, first, time, count + 1, details, exceptions);
	}

	/**
	 * A short hash of the innermost cause's class and its first methods. It has
	 * no messages, line numbers or compiler's numbers, so it stays the same from
	 * one build to the next unless the code around the error moves. An error
	 * without an exception goes by who reported it and its message, without
	 * numbers and what is in quotes.
	 */
	public static String fingerprint(IStatus status) {
		StringBuilder about = new StringBuilder();
		Throwable cause = innermost(exception(status));
		if (cause == null) {
			about.append(status.getPlugin()).append('\n').append(status.getCode()).append('\n')
					.append(String.valueOf(status.getMessage()).replaceAll("\"[^\"]*\"|(?<!\\p{L})'[^']*'|\\d+", "#"));
		} else {
			about.append(cause.getClass().getName());
			StackTraceElement[] frames = cause.getStackTrace();
			for (int i = 0; i < Math.min(FRAMES, frames.length); i++) {
				about.append('\n').append(withoutNumbers(frames[i].getClassName())).append('.')
						.append(withoutNumbers(frames[i].getMethodName()));
			}
		}
		try {
			byte[] hash = MessageDigest.getInstance("SHA-256").digest(about.toString().getBytes(StandardCharsets.UTF_8));
			return HexFormat.of().formatHex(hash, 0, 4);
		} catch (NoSuchAlgorithmException e) {
			throw new IllegalStateException(e); // every Java has it
		}
	}

	/** {@code lambda$save$3} as {@code lambda$save$}, and a hidden class without its address. */
	private static String withoutNumbers(String name) {
		return name.replaceAll("/0x[0-9a-f]+|/\\d+", "").replaceAll("\\$\\d+", "\\$");
	}

	/** The status's exception, or the first its children have. */
	private static Throwable exception(IStatus status) {
		if (status.getException() != null) {
			return status.getException();
		}
		for (IStatus child : status.getChildren()) {
			Throwable found = exception(child);
			if (found != null) {
				return found;
			}
		}
		return null;
	}

	private static Throwable innermost(Throwable exception) {
		List<Throwable> causes = causes(exception);
		return causes.isEmpty() ? null : causes.getLast();
	}

	/** An exception and its causes, the innermost last. Causes can go in a circle. */
	private static List<Throwable> causes(Throwable exception) {
		Map<Throwable, Boolean> seen = new IdentityHashMap<>();
		List<Throwable> causes = new ArrayList<>();
		Throwable current = exception;
		while (current != null && seen.put(current, true) == null) {
			causes.add(current);
			Throwable next = current.getCause();
			if (next == null && current instanceof CoreException core) {
				next = core.getStatus() == null ? null : exception(core.getStatus());
			}
			current = next;
		}
		return causes;
	}

	private static List<Thrown> exceptions(IStatus status) {
		List<Throwable> causes = causes(exception(status));
		return causes.subList(Math.max(0, causes.size() - MOST_CAUSES), causes.size()).stream()
				.map(cause -> new Thrown(name(cause.getClass().getName()), Arrays.stream(cause.getStackTrace())
						.limit(MOST_METHODS).map(frame -> name(frame.getClassName() + "." + frame.getMethodName())).toList()))
				.toList();
	}

	/** Only with what Java's own names have, which other languages' may not keep to. */
	private static String name(String name) {
		String plain = withoutNumbers(name).replaceAll("[^\\p{L}\\p{N}_$./<>-]", "_");
		return plain.length() > LONGEST_NAME ? plain.substring(0, LONGEST_NAME) : plain;
	}

	private static String details(IStatus status) {
		StringWriter text = new StringWriter();
		PrintWriter out = new PrintWriter(text);
		print(status, "", out);
		String all = text.toString().strip().replace("\r\n", "\n");
		String[] lines = all.split("\n", MOST_LINES + 1);
		if (lines.length <= MOST_LINES) {
			return all;
		}
		lines[MOST_LINES] = "... and " + lines[MOST_LINES].lines().count() + " more lines";
		return String.join("\n", lines);
	}

	private static void print(IStatus status, String indent, PrintWriter out) {
		out.println(indent + status.getMessage() + " (" + status.getPlugin() + ")");
		if (status.getException() != null) {
			status.getException().printStackTrace(out);
		}
		for (IStatus child : status.getChildren()) {
			print(child, indent + "  ", out);
		}
	}
}

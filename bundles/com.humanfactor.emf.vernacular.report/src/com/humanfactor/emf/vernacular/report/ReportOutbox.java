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

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Properties;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.humanfactor.emf.vernacular.report.messages.Messages;

/**
 * The reports the user chose to send. Each waits in a folder until the server
 * has it, through restarts too, and the server is asked once a day whether what
 * was reported is fixed. {@link ProblemReports#setServer} makes one; an
 * application doesn't need its own. Safe to use from any thread.
 */
public final class ReportOutbox implements AutoCloseable {

	/** What became of a report. */
	public enum State {
		/** It isn't at the server yet. */
		WAITING,
		/** The server has it. */
		SENT,
		/** The server won't take it, now or later. */
		REFUSED,
		/** What it reports is fixed in a version of the application. */
		FIXED
	}

	/**
	 * A report the user chose to send.
	 *
	 * @param since  when the user did
	 * @param detail why it was refused, or the version that has the fix, or {@code null}
	 */
	public record Entry(String reference, Instant since, State state, String detail) {
	}

	/** For so long it is tried, and then only kept. */
	private static final Duration TRIED = Duration.ofDays(30);
	/** For so long the server is asked about it. */
	private static final Duration ASKED = Duration.ofDays(90);
	private static final Duration BETWEEN_TRIES = Duration.ofMinutes(5);
	private static final Duration BETWEEN_QUESTIONS = Duration.ofDays(1);
	private static final Pattern REFERENCE = Pattern.compile("P-\\d{6}-[2-9A-Z]{8}");
	private static final Pattern MESSAGE = Pattern.compile("\"message\"\\s*:\\s*\"([^\"\\\\]{1,200})\"");
	private static final Pattern FIXED = Pattern.compile("\"fixedIn\"\\s*:\\s*\"([0-9A-Za-z._-]{1,60})\"");
	private static final int MOST_READ = 10_000;

	private final Path folder;
	private final URI server;
	private final Clock clock;
	private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(20))
			.followRedirects(HttpClient.Redirect.NEVER).build();
	private final ScheduledExecutorService work = Executors.newSingleThreadScheduledExecutor(task -> {
		Thread thread = new Thread(task, "Problem reports");
		thread.setDaemon(true);
		return thread;
	});
	private volatile BooleanSupplier paused = () -> false;
	private volatile Consumer<Entry> listener = entry -> {
	};
	/** Held while reports go, so that none goes twice. */
	private final Object exchanging = new Object();
	private Instant nextTry = Instant.MIN;
	private Instant nextQuestion = Instant.MIN;

	/**
	 * @param folder where the reports wait. It is made if it isn't there
	 * @param server the address the references go after, such as {@code https://example.org/reports/}. It has to be HTTPS,
	 *               but on this computer
	 */
	public ReportOutbox(Path folder, URI server, Clock clock) {
		this.folder = folder;
		this.server = checked(server);
		this.clock = clock;
	}

	private static URI checked(URI server) {
		boolean here = "http".equals(server.getScheme())
				&& ("localhost".equals(server.getHost()) || "127.0.0.1".equals(server.getHost()));
		if (!here && !"https".equals(server.getScheme()) || server.getHost() == null || server.getUserInfo() != null
				|| server.getQuery() != null || server.getFragment() != null) {
			throw new IllegalArgumentException("Not an address reports can go to: it has to be like https://example.org/reports/");
		}
		return server.toString().endsWith("/") ? server : URI.create(server + "/");
	}

	/** The page that says what becomes of a report. */
	public URI getAbout() {
		return server.resolve("about");
	}

	/** Doesn't try while this is so, such as while something is timed. */
	public void setPaused(BooleanSupplier paused) {
		this.paused = paused;
	}

	/** Is told, on a thread of its own, when a report has another state. */
	public void setListener(Consumer<Entry> listener) {
		this.listener = listener;
	}

	/** Tries what waits every few minutes from now on. */
	public void start() {
		work.scheduleWithFixedDelay(() -> {
			try {
				exchange();
			} catch (RuntimeException e) {
				// Reporting never causes a problem. It is tried again.
			}
		}, 10, 60, TimeUnit.SECONDS);
	}

	/** Stops trying. What waits is tried after the next start. */
	@Override
	public void close() {
		work.shutdownNow();
		http.shutdownNow();
	}

	/**
	 * Takes a report that the user chose to send, and tries at once, in the background.
	 *
	 * @throws IOException if it can't be kept
	 */
	public void send(ProblemReport report) throws IOException {
		put(report);
		try {
			work.execute(() -> {
				try {
					exchange();
				} catch (RuntimeException e) {
					// It waits.
				}
			});
		} catch (RejectedExecutionException e) {
			// The application is ending. It is sent after the next start.
		}
	}

	private synchronized void put(ProblemReport report) throws IOException {
		Files.createDirectories(folder);
		// The report first: without the other file it isn't in the list.
		write(content(report.getReference()), report.toJson());
		save(new Entry(report.getReference(), clock.instant(), State.WAITING, null));
		nextTry = Instant.MIN;
	}

	/** What the user chose to send, the last first. */
	public synchronized List<Entry> getEntries() {
		List<Entry> entries = new ArrayList<>();
		if (Files.isDirectory(folder)) {
			try (DirectoryStream<Path> files = Files.newDirectoryStream(folder, "P-*.properties")) {
				for (Path file : files) {
					Entry entry = read(file);
					if (entry != null) {
						entries.add(entry);
					}
				}
			} catch (IOException e) {
				throw new UncheckedIOException(e);
			}
		}
		entries.sort(Comparator.comparing(Entry::since).reversed());
		return entries;
	}

	/** Forgets a report here. If it still waits, it isn't sent. */
	public synchronized void delete(String reference) throws IOException {
		if (REFERENCE.matcher(reference).matches()) {
			Files.deleteIfExists(properties(reference));
			Files.deleteIfExists(content(reference));
		}
	}

	/**
	 * Sends what waits, and asks about what was sent, if it is time to. Waits for the answers, and first
	 * for another thread that does this.
	 */
	public void exchange() {
		synchronized (exchanging) {
			if (paused.getAsBoolean()) {
				return;
			}
			Instant now = clock.instant();
			if (!now.isBefore(nextTry())) {
				for (Entry entry : getEntries().reversed()) {
					if (entry.state() == State.WAITING && now.isBefore(entry.since().plus(TRIED)) && !tryOne(entry)) {
						break;
					}
				}
			}
			if (!now.isBefore(nextQuestion)) {
				nextQuestion = now.plus(BETWEEN_QUESTIONS);
				for (Entry entry : getEntries()) {
					if (entry.state() == State.SENT && !now.isBefore(entry.since().plus(BETWEEN_QUESTIONS))
							&& now.isBefore(entry.since().plus(ASKED)) && !askAbout(entry)) {
						nextQuestion = now.plus(BETWEEN_TRIES);
						break;
					}
				}
			}
		}
	}

	private synchronized Instant nextTry() {
		return nextTry;
	}

	private synchronized void waitUntil(Instant time) {
		nextTry = time;
	}

	/** @return whether to go on with the next one */
	private boolean tryOne(Entry entry) {
		byte[] content;
		synchronized (this) {
			try {
				content = Files.readAllBytes(content(entry.reference()));
			} catch (IOException e) {
				return true; // deleted meanwhile, or can't be read now
			}
		}
		HttpResponse<InputStream> response;
		String said;
		try {
			response = http.send(request(entry).timeout(Duration.ofMinutes(2)).header("Content-Type", "application/json")
					.PUT(HttpRequest.BodyPublishers.ofByteArray(content)).build(), HttpResponse.BodyHandlers.ofInputStream());
			said = body(response);
		} catch (IOException e) {
			waitUntil(clock.instant().plus(BETWEEN_TRIES));
			return false;
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			return false;
		}
		int status = response.statusCode();
		if (status == 200 || status == 201) {
			change(entry, State.SENT, null);
			return true;
		}
		if (status == 400 || status == 413 || status == 415 || status == 422) {
			Matcher message = MESSAGE.matcher(said);
			change(entry, State.REFUSED, message.find() ? message.group(1).replaceAll("\\p{Cntrl}", " ")
					: Messages.ReportOutbox_refused);
			return true;
		}
		// The server is too busy, or something else answers in its place.
		waitUntil(clock.instant().plus(retryAfter(response)));
		return false;
	}

	private static Duration retryAfter(HttpResponse<?> response) {
		String seconds = response.headers().firstValue("Retry-After").orElse("");
		Duration asked = seconds.matches("\\d{1,6}") ? Duration.ofSeconds(Integer.parseInt(seconds)) : BETWEEN_TRIES;
		return asked.compareTo(Duration.ofDays(1)) > 0 ? Duration.ofDays(1) : asked;
	}

	private boolean askAbout(Entry entry) {
		try {
			HttpResponse<InputStream> response = http.send(request(entry).timeout(Duration.ofSeconds(30)).build(),
					HttpResponse.BodyHandlers.ofInputStream());
			Matcher fixed = FIXED.matcher(body(response));
			if (response.statusCode() == 200 && fixed.find()) {
				change(entry, State.FIXED, fixed.group(1));
			}
			return response.statusCode() < 500 && response.statusCode() != 429;
		} catch (IOException e) {
			return false;
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			return false;
		}
	}

	private HttpRequest.Builder request(Entry entry) {
		return HttpRequest.newBuilder(server.resolve(entry.reference()));
	}

	private static String body(HttpResponse<InputStream> response) throws IOException {
		try (InputStream in = response.body()) {
			return new String(in.readNBytes(MOST_READ), java.nio.charset.StandardCharsets.UTF_8);
		}
	}

	private void change(Entry entry, State state, String detail) {
		Entry changed = new Entry(entry.reference(), entry.since(), state, detail);
		synchronized (this) {
			if (!Files.exists(properties(entry.reference()))) {
				return; // deleted meanwhile
			}
			try {
				save(changed);
				if (state == State.SENT) {
					Files.deleteIfExists(content(entry.reference()));
				}
			} catch (IOException e) {
				waitUntil(clock.instant().plus(BETWEEN_TRIES));
				return; // sent again, which makes no second report
			}
		}
		listener.accept(changed);
	}

	private Path properties(String reference) {
		return folder.resolve(reference + ".properties");
	}

	private Path content(String reference) {
		return folder.resolve(reference + ".json");
	}

	private void save(Entry entry) throws IOException {
		Properties properties = new Properties();
		properties.setProperty("since", entry.since().toString());
		properties.setProperty("state", entry.state().name());
		if (entry.detail() != null) {
			properties.setProperty("detail", entry.detail());
		}
		java.io.ByteArrayOutputStream bytes = new java.io.ByteArrayOutputStream();
		properties.store(bytes, null);
		write(properties(entry.reference()), bytes.toByteArray());
	}

	private Entry read(Path file) {
		String reference = file.getFileName().toString().replace(".properties", "");
		Properties properties = new Properties();
		try (InputStream in = Files.newInputStream(file)) {
			properties.load(in);
			return REFERENCE.matcher(reference).matches() ? new Entry(reference, Instant.parse(properties.getProperty("since")),
					State.valueOf(properties.getProperty("state")), properties.getProperty("detail")) : null;
		} catch (IOException | RuntimeException e) {
			return null; // not one of ours any more
		}
	}

	/** Whole or not at all. */
	private static void write(Path file, byte[] content) throws IOException {
		Path making = file.resolveSibling(file.getFileName() + ".new");
		try (OutputStream out = Files.newOutputStream(making)) {
			out.write(content);
		}
		Files.move(making, file, StandardCopyOption.REPLACE_EXISTING);
	}
}

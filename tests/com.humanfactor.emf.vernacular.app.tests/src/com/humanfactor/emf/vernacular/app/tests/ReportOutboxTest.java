/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.app.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.Status;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.humanfactor.emf.vernacular.report.Problem;
import com.humanfactor.emf.vernacular.report.ProblemLog;
import com.humanfactor.emf.vernacular.report.ProblemReport;
import com.humanfactor.emf.vernacular.report.ReportAttachment;
import com.humanfactor.emf.vernacular.report.ReportOutbox;
import com.humanfactor.emf.vernacular.report.ReportOutbox.State;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

/** Sending reports, against a server that does as each test says. */
class ReportOutboxTest {

	private static final ZonedDateTime NOON = ZonedDateTime.of(2026, 12, 30, 12, 0, 0, 0, ZoneOffset.UTC);

	@TempDir
	Path folder;

	private final Map<String, String> taken = Collections.synchronizedMap(new TreeMap<>());
	private final List<String> asked = Collections.synchronizedList(new ArrayList<>());
	private final List<ReportOutbox.Entry> changes = Collections.synchronizedList(new ArrayList<>());
	private volatile int status = 201;
	private volatile String answer = "{\"state\":\"received\"}";
	private volatile String retryAfter;
	private volatile Duration later = Duration.ZERO;
	private volatile Duration thinking = Duration.ZERO;
	private HttpServer server;
	private ReportOutbox outbox;

	@BeforeEach
	void start() throws IOException {
		server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
		server.createContext("/reports/", this::handle);
		server.start();
		outbox = outbox();
	}

	@AfterEach
	void stop() {
		outbox.close();
		server.stop(0);
	}

	private void handle(HttpExchange exchange) throws IOException {
		try (exchange) {
			String reference = exchange.getRequestURI().getPath().substring("/reports/".length());
			asked.add(exchange.getRequestMethod());
			byte[] sent = exchange.getRequestBody().readAllBytes();
			Thread.sleep(thinking);
			int with = status;
			if (exchange.getRequestMethod().equals("PUT") && with < 300) {
				taken.put(reference, new String(sent, StandardCharsets.UTF_8));
			}
			if (retryAfter != null) {
				exchange.getResponseHeaders().set("Retry-After", retryAfter);
			}
			if (with == 302) {
				exchange.getResponseHeaders().set("Location", "/reports/elsewhere");
			}
			byte[] bytes = answer.getBytes(StandardCharsets.UTF_8);
			exchange.sendResponseHeaders(with, bytes.length);
			exchange.getResponseBody().write(bytes);
		} catch (InterruptedException e) {
			throw new IOException(e);
		}
	}

	/** It isn't started, so it tries when a test says so. */
	private ReportOutbox outbox() {
		Clock clock = new Clock() {
			@Override
			public ZoneId getZone() {
				return ZoneOffset.UTC;
			}

			@Override
			public Clock withZone(ZoneId zone) {
				return this;
			}

			@Override
			public Instant instant() {
				return NOON.toInstant().plus(later);
			}
		};
		ReportOutbox made = new ReportOutbox(folder, URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/reports"),
				clock);
		made.setListener(changes::add);
		return made;
	}

	private static ProblemReport report() {
		ProblemReport report = new ProblemReport("Librarian", "1.2.3", NOON);
		report.put(ProblemReport.WHAT_HAPPENED, "What happened", "It \"broke\"\n\\ \u00e9 \ud83d\ude00", true);
		return report;
	}

	/** Puts one in the outbox and waits until its first try is over. */
	private String send() throws Exception {
		ProblemReport report = report();
		int before = asked.size();
		outbox.send(report);
		for (int i = 0; i < 500 && asked.size() == before; i++) {
			Thread.sleep(10);
		}
		assertTrue(asked.size() > before, "tried at once");
		outbox.exchange(); // after what goes on in the background, unless that is told to wait
		return report.getReference();
	}

	private State state(String reference) {
		return outbox.getEntries().stream().filter(entry -> entry.reference().equals(reference)).findFirst().orElseThrow().state();
	}

	private void waitFor(String reference, State state) throws InterruptedException {
		for (int i = 0; i < 500 && state(reference) != state; i++) {
			Thread.sleep(10);
		}
		assertEquals(state, state(reference));
	}

	private boolean isKept(String reference) {
		return Files.exists(folder.resolve(reference + ".json"));
	}

	@Test
	void whatIsSentIsWhatWasIncluded() throws Exception {
		ProblemLog log = new ProblemLog();
		IStatus failed = new Status(IStatus.ERROR, "org.example", "No Ann Lee",
				new IllegalArgumentException("Ann Lee", new IllegalStateException("Ann Lee again")));
		Problem problem = log.add(failed);
		assertEquals(List.of("java.lang.IllegalArgumentException", "java.lang.IllegalStateException"),
				problem.exceptions().stream().map(Problem.Thrown::type).toList());
		assertEquals(getClass().getName() + ".whatIsSentIsWhatWasIncluded", problem.exceptions().get(1).methods().get(0));

		ProblemReport report = report();
		report.put(ProblemReport.ERRORS, "Errors", "[" + problem.fingerprint() + "] once", true);
		report.put("log", "Error log", "Ann Lee", false);
		report.setProblems(List.of(problem));
		report.attach("copy", new ReportAttachment() {
			@Override
			public String getTitle() {
				return "Copy";
			}

			@Override
			public String getFileName() {
				return "copy.library";
			}

			@Override
			public String describe(boolean invented) {
				return "";
			}

			@Override
			public byte[] write(boolean invented) {
				return "<library/>".getBytes(StandardCharsets.UTF_8);
			}
		});
		String json = new String(report.toJson(), StandardCharsets.UTF_8);
		assertTrue(json.startsWith("{\"form\":1,\"reference\":\"" + report.getReference()
				+ "\",\"application\":\"Librarian\",\"version\":\"1.2.3\",\"time\":\"2026-12-30T12:00:00Z\",\"parts\":[{"), json);
		assertTrue(json.contains("It \\\"broke\\\"\\u000a\\\\ \u00e9 \\ud83d\\ude00"), json);
		assertTrue(json.contains("{\"fingerprint\":\"" + problem.fingerprint() + "\",\"count\":1,\"exceptions\":["), json);
		assertFalse(json.contains("Ann Lee"), json);
		assertTrue(json.endsWith("\"attached\":[]}"), "a file only if it is ticked");
		report.getAttachments().get(0).setIncluded(true);
		assertTrue(new String(report.toJson(), StandardCharsets.UTF_8)
				.contains("{\"name\":\"copy.library\",\"title\":\"Copy\",\"invented\":true,\"content\":\"H4sI"));

		// Taken out of the text, or left out with its part, an error isn't sent either
		report.getPart(ProblemReport.ERRORS).setText("I'd rather not say");
		assertFalse(new String(report.toJson(), StandardCharsets.UTF_8).contains(problem.fingerprint()));
		report.getPart(ProblemReport.ERRORS).setText(problem.fingerprint());
		report.getPart(ProblemReport.ERRORS).setIncluded(false);
		assertFalse(new String(report.toJson(), StandardCharsets.UTF_8).contains(problem.fingerprint()));
	}

	@Test
	void aReportGoesAtOnceAndIsNotKept() throws Exception {
		assertEquals(List.of(), outbox.getEntries());
		String reference = send();
		waitFor(reference, State.SENT);
		assertTrue(taken.get(reference).contains("broke"));
		assertFalse(isKept(reference));
		assertEquals(State.SENT, changes.get(0).state());
		outbox.exchange();
		assertEquals(List.of("PUT"), asked, "no question so soon");
	}

	@Test
	void aReportThatIsGoingIsNotSentTwice() throws Exception {
		thinking = Duration.ofMillis(300);
		String reference = send(); // tries again while the server still has the first
		assertEquals(State.SENT, state(reference));
		assertEquals(List.of("PUT"), asked);
	}

	@Test
	void itWaitsWhileTheServerCannotTakeIt() throws Exception {
		status = 503;
		String reference = send();
		assertEquals(State.WAITING, state(reference));
		int tries = asked.size();
		outbox.exchange();
		assertEquals(tries, asked.size(), "not again so soon");
		outbox.close();
		status = 201;
		outbox = outbox();
		outbox.exchange();
		assertEquals(State.SENT, state(reference), "after a restart");
		assertEquals(1, taken.size());
	}

	@Test
	void itWaitsAsLongAsTheServerSays() throws Exception {
		status = 429;
		retryAfter = "3600";
		String reference = send();
		Thread.sleep(200);
		status = 201;
		later = Duration.ofMinutes(59);
		outbox.exchange();
		assertEquals(State.WAITING, state(reference));
		later = Duration.ofMinutes(61);
		outbox.exchange();
		assertEquals(State.SENT, state(reference));
	}

	@Test
	void somethingElseThatAnswersIsNotTheServer() throws Exception {
		for (int other : new int[] { 302, 403, 404 }) {
			status = other;
			later = later.plusDays(1);
			String reference = send();
			Thread.sleep(100);
			assertEquals(State.WAITING, state(reference), "after " + other);
			assertTrue(isKept(reference));
		}
		assertEquals(Map.of(), taken);
	}

	@Test
	void aRefusedOneIsNotTriedAgain() throws Exception {
		status = 400;
		answer = "{\"message\":\"This program isn't known.\"}";
		String reference = send();
		waitFor(reference, State.REFUSED);
		assertEquals("This program isn't known.", outbox.getEntries().get(0).detail());
		int tries = asked.size();
		later = Duration.ofDays(2);
		outbox.exchange();
		assertEquals(tries, asked.size());
		assertTrue(isKept(reference));
	}

	@Test
	void nothingGoesWhileItIsPausedOrOnceItIsDeleted() throws Exception {
		outbox.setPaused(() -> true);
		ProblemReport report = report();
		outbox.send(report);
		Thread.sleep(200);
		assertEquals(List.of(), asked);
		outbox.delete(report.getReference());
		outbox.setPaused(() -> false);
		outbox.exchange();
		assertEquals(List.of(), asked);
		assertEquals(List.of(), outbox.getEntries());
		try (var files = Files.list(folder)) {
			assertEquals(0, files.count());
		}
		outbox.delete("../../something");
	}

	@Test
	void afterAMonthItIsNotTriedAnyMore() throws Exception {
		status = 503;
		String reference = send();
		Thread.sleep(100);
		int tries = asked.size();
		status = 201;
		later = Duration.ofDays(31);
		outbox.exchange();
		assertEquals(tries, asked.size());
		assertEquals(State.WAITING, state(reference));
	}

	@Test
	void theUserHearsOfAFixOnce() throws Exception {
		String reference = send();
		waitFor(reference, State.SENT);
		later = Duration.ofDays(1).plusMinutes(1);
		status = 200;
		outbox.exchange();
		assertEquals(State.SENT, state(reference));
		answer = "{\"state\":\"fixed\",\"fixedIn\":\"1.2.4\"}";
		outbox.exchange();
		assertEquals(State.SENT, state(reference), "asked once a day");
		later = Duration.ofDays(2).plusMinutes(2);
		outbox.exchange();
		assertEquals(State.FIXED, state(reference));
		assertEquals("1.2.4", outbox.getEntries().get(0).detail());
		int before = changes.size();
		later = Duration.ofDays(4);
		outbox.exchange();
		assertEquals(before, changes.size());
	}

	@Test
	void onlyASafeAddressWillDo() {
		for (String wrong : List.of("http://example.org/reports/", "ftp://example.org/", "https://user:secret@example.org/",
				"https:///reports/", "reports", "https://example.org/reports/?a=b")) {
			assertThrows(IllegalArgumentException.class, () -> new ReportOutbox(folder, URI.create(wrong), Clock.systemUTC()), wrong);
		}
		try (ReportOutbox made = new ReportOutbox(folder, URI.create("https://example.org/reports"), Clock.systemUTC())) {
			assertEquals("https://example.org/reports/about", made.getAbout().toString());
		}
	}
}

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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.BooleanSupplier;

import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.Status;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.humanfactor.emf.vernacular.report.LastSession;
import com.humanfactor.emf.vernacular.report.Problem;
import com.humanfactor.emf.vernacular.report.ProblemLog;
import com.humanfactor.emf.vernacular.report.RecentActions;
import com.humanfactor.emf.vernacular.report.SessionWatch;

/** Freezes and crashes, with a thread of its own in the display thread's place. */
class SessionWatchTest {

	@TempDir
	Path folder;

	private final List<LastSession> lasts = Collections.synchronizedList(new ArrayList<>());
	private final List<Exception> freezes = Collections.synchronizedList(new ArrayList<>());
	private final List<SessionWatch> watches = new ArrayList<>();
	private final RecentActions actions = new RecentActions();
	private final ProblemLog problems = new ProblemLog();
	private final Object lock = new Object();
	private ExecutorService display;
	private Thread displayThread;

	@BeforeEach
	void start() throws Exception {
		display = Executors.newSingleThreadExecutor();
		displayThread = display.submit(Thread::currentThread).get();
	}

	@AfterEach
	void stop() {
		watches.forEach(SessionWatch::close);
		display.shutdownNow();
	}

	private SessionWatch watch(Path in) {
		SessionWatch watch = new SessionWatch(in, "1.2.3", displayThread, display::execute, Duration.ofSeconds(2), actions,
				problems);
		watch.setOnLast(lasts::add);
		watch.setOnFreeze(freezes::add);
		watches.add(watch);
		watch.start();
		return watch;
	}

	private static void waitFor(BooleanSupplier done) throws InterruptedException {
		for (int i = 0; i < 1_500 && !done.getAsBoolean(); i++) {
			Thread.sleep(10);
		}
		assertTrue(done.getAsBoolean(), "timed out");
	}

	private Path session() throws IOException {
		try (var sessions = Files.list(folder)) {
			return sessions.findFirst().orElse(null);
		}
	}

	private boolean has(String name, String text) {
		try {
			Path session = session();
			return session != null && Files.exists(session.resolve(name)) && Files.readString(session.resolve(name)).contains(text);
		} catch (IOException e) {
			return false;
		}
	}

	/** What a crash would leave: the files as they are now, which no program has locked. */
	private Path crash() throws IOException {
		Path crashed = Files.createDirectories(folder.resolveSibling(folder.getFileName() + "-crashed"));
		Path to = Files.createDirectory(crashed.resolve("session-1"));
		try (var files = Files.list(session())) {
			for (Path file : files.toList()) {
				Files.write(to.resolve(file.getFileName()), file.endsWith("lock") ? new byte[0] : Files.readAllBytes(file));
			}
		}
		return crashed;
	}

	private void lendTheBook(CountDownLatch waiting) {
		waiting.countDown();
		synchronized (lock) {
			lock.notifyAll();
		}
	}

	@Test
	void aNormalEndLeavesNothing() throws Exception {
		SessionWatch watch = watch(folder);
		actions.add("Command open");
		waitFor(() -> has("actions", "Command open"));
		watch.close();
		assertEquals(null, session());
		watch(folder);
		waitFor(() -> has("started", "1.2.3"));
		assertEquals(List.of(), lasts);
	}

	@Test
	void aCrashIsToldOfOnceAtTheNextStart() throws Exception {
		watch(folder);
		problems.add(new Status(IStatus.ERROR, "org.example", "No Ann Lee", new IllegalStateException("Ann Lee")));
		actions.add("Command open");
		waitFor(() -> has("errors", "IllegalStateException"));
		waitFor(() -> has("actions", "Command open"));
		Path crashed = crash();
		SessionWatch next = watch(crashed);
		waitFor(() -> !lasts.isEmpty());
		LastSession last = lasts.get(0);
		assertEquals("1.2.3", last.version());
		assertEquals("Command open", last.actions().get(0).what());
		Problem problem = last.problems().get(0);
		assertEquals(problems.getProblems().get(0).fingerprint(), problem.fingerprint());
		assertEquals(problems.getProblems().get(0).exceptions(), problem.exceptions());
		assertFalse(last.toString().contains("Ann Lee"), last.toString());
		assertEquals("", last.freeze());
		next.close();
		watch(crashed);
		Thread.sleep(300);
		assertEquals(1, lasts.size());
	}

	@Test
	void aProgramThatStillRunsHasNotCrashed() throws Exception {
		watch(folder);
		waitFor(() -> has("started", "1.2.3"));
		Path first = session();
		watch(folder);
		waitFor(() -> {
			try (var sessions = Files.list(folder)) {
				return sessions.count() == 2;
			} catch (IOException e) {
				return false;
			}
		});
		Thread.sleep(200);
		assertTrue(Files.exists(first));
		assertEquals(List.of(), lasts);
	}

	@Test
	void aFreezeSaysWhatWasBeingDone() throws Exception {
		SessionWatch watch = watch(folder);
		Thread.sleep(1_500); // it has answered once
		CountDownLatch waiting = new CountDownLatch(1);
		Path crashed;
		synchronized (lock) {
			display.execute(() -> lendTheBook(waiting));
			waiting.await();
			waitFor(() -> has("frozen", "lendTheBook") && has("freeze", "Display thread (BLOCKED)"));
			assertEquals(List.of(), freezes, "it isn't over");
			crashed = crash();
		}
		waitFor(() -> !freezes.isEmpty());
		assertTrue(freezes.get(0).getMessage().matches("The windows didn't answer for \\d seconds"), freezes.get(0).getMessage());
		assertEquals("lendTheBook", freezes.get(0).getStackTrace()[0].getMethodName());
		assertTrue(watch.getFreeze().startsWith("Display thread"));
		assertFalse(has("frozen", ""), "it is over");
		assertEquals(1, freezes.size());

		// Had the user ended it meanwhile, the next start would tell, and as the same problem
		watch(crashed);
		waitFor(() -> !lasts.isEmpty());
		assertTrue(lasts.get(0).freeze().contains("lendTheBook"));
		assertEquals(Problem.fingerprint(new Status(IStatus.ERROR, "x", "x", freezes.get(0))),
				lasts.get(0).problems().get(0).fingerprint());
	}

	@Test
	void aShortPauseIsNoFreeze() throws Exception {
		watch(folder);
		Thread.sleep(1_200);
		display.execute(() -> {
			try {
				Thread.sleep(700);
			} catch (InterruptedException e) {
				Thread.currentThread().interrupt();
			}
		});
		Thread.sleep(2_500);
		assertEquals(List.of(), freezes);
	}

	@Test
	void aSlowStartIsNoFreeze() throws Exception {
		CountDownLatch started = new CountDownLatch(1);
		display.execute(() -> {
			try {
				started.await();
			} catch (InterruptedException e) {
				Thread.currentThread().interrupt();
			}
		});
		watch(folder);
		Thread.sleep(3_500);
		started.countDown();
		Thread.sleep(1_500);
		assertEquals(List.of(), freezes);
	}
}

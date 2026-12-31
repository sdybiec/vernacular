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
import java.io.UncheckedIOException;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.channels.OverlappingFileLockException;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Notices freezes and crashes. A thread of its own asks the display thread to
 * answer once a second. When there is no answer for a while, it writes down what every
 * thread is doing. It also keeps the last actions and the errors in a folder,
 * which a normal end deletes: a folder left behind, and in use by no running
 * program, is a session that didn't end normally.
 * <p>
 * It writes no messages of errors, since they can hold what is private.
 */
public final class SessionWatch implements AutoCloseable {

	/** For so long the display thread may not answer before it counts as a freeze. */
	public static final Duration PATIENCE = Duration.ofSeconds(10);

	private static final Duration TICK = Duration.ofSeconds(1);
	private static final Duration ALIVE = Duration.ofSeconds(30);
	private static final int MOST_LINES = 1_000;
	private static final int MOST_FRAMES = 100;

	private final Path folder;
	private final String version;
	private final Thread watched;
	private final Consumer<Runnable> display;
	private final Duration patience;
	private final RecentActions actions;
	private final ProblemLog problems;
	private final Path crashes;
	private final Thread thread = new Thread(this::watch, "Session watch");
	private final Thread hook = new Thread(this::ended, "Session end");

	private volatile Consumer<LastSession> onLast = last -> {
	};
	private volatile Consumer<Exception> onFreeze = freeze -> {
	};
	private volatile boolean closed;
	private volatile boolean frozen;
	private volatile boolean answered;
	private volatile String freeze = "";
	private boolean changed;

	private Path session;
	private FileChannel channel;
	private FileLock lock;

	/**
	 * @param folder   where sessions are kept. Programs that run at the same time can share it
	 * @param version  the application's, or {@code null}
	 * @param watched  the display thread
	 * @param display  runs something on the display thread, later
	 * @param patience how long it may not answer
	 * @param actions  the last things done
	 * @param problems the session's errors
	 */
	public SessionWatch(Path folder, String version, Thread watched, Consumer<Runnable> display, Duration patience,
			RecentActions actions, ProblemLog problems) {
		this.folder = folder;
		this.version = version == null ? "" : version;
		this.watched = watched;
		this.display = display;
		this.patience = patience;
		this.actions = actions;
		this.problems = problems;
		this.crashes = Path.of("").toAbsolutePath();
		thread.setDaemon(true);
	}

	/** Is told, on another thread, of the session before if it didn't end normally. Set it before {@link #start}. */
	public void setOnLast(Consumer<LastSession> listener) {
		onLast = listener;
	}

	/** Is told, on another thread, once the display thread answers again after a freeze. Set it before {@link #start}. */
	public void setOnFreeze(Consumer<Exception> listener) {
		onFreeze = listener;
	}

	/** Starts watching. The files are read and written on the thread that watches. */
	public void start() {
		actions.setListener(this::changed);
		Runtime.getRuntime().addShutdownHook(hook);
		thread.start();
	}

	/** There is a new action or error. Costs next to nothing, on any thread. */
	void changed() {
		synchronized (thread) {
			changed = true;
			thread.notifyAll();
		}
	}

	/** What every thread was doing in the last freeze, or empty. */
	public String getFreeze() {
		return freeze;
	}

	/** The session ends normally. */
	@Override
	public void close() {
		end();
		try {
			Runtime.getRuntime().removeShutdownHook(hook);
		} catch (IllegalStateException e) {
			// It is running.
		}
	}

	/**
	 * Java ends without the application having said so, such as when the user signs out. That is no crash, but it is
	 * the end of a freeze that somebody lost patience with.
	 */
	private void ended() {
		if (!frozen) {
			end();
		}
	}

	private void end() {
		closed = true;
		actions.setListener(null);
		changed();
		try {
			thread.join(2_000);
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
		}
		if (session != null) {
			release();
			delete(session);
		}
	}

	private void watch() {
		try {
			LastSession last = findLast();
			begin();
			if (last != null) {
				onLast.accept(last);
			}
		} catch (IOException | RuntimeException e) {
			// Without files it still notices freezes.
		}
		long before = System.nanoTime();
		long unanswered = 0;
		long aliveSince = 0;
		boolean once = false;
		StackTraceElement[] doing = null;
		ask();
		while (!closed) {
			boolean write;
			synchronized (thread) {
				if (!changed && !closed) {
					try {
						thread.wait(TICK.toMillis());
					} catch (InterruptedException e) {
						return;
					}
				}
				write = changed;
				changed = false;
			}
			if (closed) {
				return;
			}
			long now = System.nanoTime();
			// If this thread stood still too, the computer slept or was too busy: that is no freeze.
			long passed = Math.min(now - before, 2 * TICK.toNanos());
			before = now;
			if (write) {
				write("actions", actions.getActions().stream().map(action -> action.time() + "\t" + oneLine(action.what()))
						.collect(Collectors.joining("\n")));
				write("errors", format(problems.getProblems()));
			}
			aliveSince += passed;
			if (aliveSince >= ALIVE.toNanos()) {
				aliveSince = 0;
				write("alive", Instant.now().toString());
			}
			if (answered) {
				if (frozen) {
					frozen = false;
					remove("freeze");
					remove("frozen");
					tellOfFreeze(unanswered, doing);
				}
				once = true;
				unanswered = 0;
				ask();
			} else if (once) { // not while the application starts
				unanswered += passed;
				if (!frozen && unanswered >= patience.toNanos()) {
					frozen = true;
					doing = watched.getStackTrace();
					freeze = threads();
					write("freeze", freeze);
					write("frozen", format(List.of(problem(unanswered, doing))));
				}
			}
		}
	}

	private void ask() {
		answered = false;
		try {
			display.accept(() -> answered = true);
		} catch (RuntimeException e) {
			// The display is gone, and with it the application.
			closed = true;
		}
	}

	private void tellOfFreeze(long nanos, StackTraceElement[] doing) {
		try {
			onFreeze.accept(unresponsive(nanos, doing));
		} catch (RuntimeException | LinkageError e) {
			// Reporting never causes a problem.
		}
	}

	private static Unresponsive unresponsive(long nanos, StackTraceElement[] doing) {
		return new Unresponsive("The windows didn't answer for " + Duration.ofNanos(nanos).toSeconds() + " seconds", doing);
	}

	private static Problem problem(long nanos, StackTraceElement[] doing) {
		return Problem.of(new org.eclipse.core.runtime.Status(org.eclipse.core.runtime.IStatus.ERROR, "freeze", "Freeze",
				unresponsive(nanos, doing)), Instant.now());
	}

	/** What every thread is doing, the display thread first. */
	private String threads() {
		StringBuilder text = new StringBuilder();
		Map<Thread, StackTraceElement[]> all = Thread.getAllStackTraces();
		Stream.concat(Stream.of(watched), all.keySet().stream().filter(other -> other != watched && other != thread))
				.filter(all::containsKey).forEach(each -> {
					text.append(text.isEmpty() ? "" : "\n").append(each == watched ? "Display thread" : each.getName()).append(" (")
							.append(each.getState()).append(")\n");
					StackTraceElement[] frames = all.get(each);
					for (int i = 0; i < Math.min(frames.length, MOST_FRAMES); i++) {
						text.append("  ").append(frames[i]).append('\n');
					}
				});
		return text.toString().lines().limit(MOST_LINES).collect(Collectors.joining("\n"));
	}

	// Files

	private void begin() throws IOException {
		Files.createDirectories(folder);
		session = Files.createTempDirectory(folder, "session-");
		channel = FileChannel.open(session.resolve("lock"), StandardOpenOption.CREATE, StandardOpenOption.WRITE);
		lock = channel.tryLock();
		write("started", Instant.now() + "\n" + ProcessHandle.current().pid() + "\n" + version);
	}

	private void release() {
		try {
			if (lock != null) {
				lock.release();
			}
			if (channel != null) {
				channel.close();
			}
		} catch (IOException e) {
			// The end of the process releases it.
		}
	}

	/** Whole or not at all: the program can end at any moment. */
	private void write(String name, String text) {
		if (session == null) {
			return;
		}
		try {
			Path making = session.resolve(name + ".new");
			Files.writeString(making, text);
			Files.move(making, session.resolve(name), StandardCopyOption.REPLACE_EXISTING);
		} catch (IOException e) {
			// The next change tries again.
		}
	}

	private void remove(String name) {
		if (session != null) {
			try {
				Files.deleteIfExists(session.resolve(name));
			} catch (IOException e) {
				// It then tells of a freeze that was over.
			}
		}
	}

	/** The newest session that didn't end normally. All such are deleted once they are read: this one has them now. */
	private LastSession findLast() throws IOException {
		LastSession newest = null;
		if (!Files.isDirectory(folder)) {
			return null;
		}
		List<Path> left = new ArrayList<>();
		try (DirectoryStream<Path> sessions = Files.newDirectoryStream(folder, "session-*")) {
			sessions.forEach(left::add);
		}
		for (Path each : left) {
			if (isRunning(each)) {
				continue;
			}
			LastSession last = read(each);
			if (last != null && (newest == null || last.started().isAfter(newest.started()))) {
				newest = last;
			}
			delete(each);
		}
		return newest;
	}

	private static boolean isRunning(Path session) {
		Path file = session.resolve("lock");
		if (!Files.exists(file)) {
			// Another program can be just making it.
			try {
				return Files.getLastModifiedTime(session).toInstant().isAfter(Instant.now().minusSeconds(60));
			} catch (IOException e) {
				return true;
			}
		}
		try (FileChannel other = FileChannel.open(file, StandardOpenOption.WRITE); FileLock free = other.tryLock()) {
			return free == null;
		} catch (IOException | OverlappingFileLockException e) {
			return true;
		}
	}

	private LastSession read(Path from) {
		try {
			String[] started = text(from, "started").split("\n", -1);
			Instant start = Instant.parse(started[0]);
			String alive = text(from, "alive");
			List<RecentActions.Action> done = text(from, "actions").lines().map(line -> line.split("\t", 2))
					.filter(line -> line.length == 2).map(line -> new RecentActions.Action(Instant.parse(line[0]), line[1])).toList();
			List<Problem> found = new ArrayList<>(parse(text(from, "errors")));
			for (Problem ending : parse(text(from, "frozen"))) {
				found.removeIf(problem -> problem.fingerprint().equals(ending.fingerprint()));
				found.add(ending);
			}
			Instant last = alive.isEmpty() ? start : Instant.parse(alive);
			for (RecentActions.Action action : done) {
				last = action.time().isAfter(last) ? action.time() : last;
			}
			return new LastSession(started.length < 3 ? "" : started[2], start, last, List.copyOf(found), done, text(from, "freeze"),
					crash(started[1]));
		} catch (IOException | RuntimeException e) {
			return null; // it ended before it could write, or isn't ours
		}
	}

	private static String text(Path session, String name) throws IOException {
		Path file = session.resolve(name);
		return Files.exists(file) ? Files.readString(file) : "";
	}

	/** The part of Java's crash file that says where it was. The rest has the environment, which can hold anything. */
	private String crash(String process) {
		if (!process.matches("\\d+")) {
			return "";
		}
		for (Path place : List.of(crashes, Path.of(System.getProperty("java.io.tmpdir")))) {
			Path file = place.resolve("hs_err_pid" + process + ".log");
			if (Files.isRegularFile(file)) {
				StringBuilder text = new StringBuilder();
				boolean frames = false;
				try (Stream<String> lines = Files.lines(file, StandardCharsets.ISO_8859_1)) {
					for (String line : (Iterable<String>) lines.limit(MOST_LINES)::iterator) {
						frames = line.startsWith("Native frames") || line.startsWith("Java frames") || frames && !line.isBlank();
						if (frames || line.startsWith("# ") && !line.contains("ore dump") && !line.contains("http")) {
							text.append(line).append('\n');
						}
					}
				} catch (IOException | UncheckedIOException e) {
					return "";
				}
				return text.toString().replace(System.getProperty("user.home"), "~").strip();
			}
		}
		return "";
	}

	private static void delete(Path session) {
		try (Stream<Path> files = Files.list(session)) {
			for (Path file : files.toList()) {
				Files.deleteIfExists(file);
			}
			Files.deleteIfExists(session);
		} catch (IOException e) {
			// The next start tries again.
		}
	}

	private static String oneLine(String text) {
		return text.replaceAll("\\s+", " ");
	}

	/** Without details, which have the messages. */
	private static String format(List<Problem> problems) {
		StringBuilder text = new StringBuilder();
		for (Problem problem : problems) {
			text.append("error ").append(problem.fingerprint()).append(' ').append(problem.count()).append(' ')
					.append(problem.first()).append(' ').append(problem.last()).append('\n');
			for (Problem.Thrown thrown : problem.exceptions()) {
				text.append("type ").append(thrown.type()).append('\n');
				thrown.methods().forEach(method -> text.append("method ").append(method).append('\n'));
			}
		}
		return text.toString();
	}

	private static List<Problem> parse(String text) {
		List<Problem> problems = new ArrayList<>();
		List<Problem.Thrown> exceptions = new ArrayList<>();
		for (String line : text.lines().toList()) {
			String[] words = line.split(" ");
			switch (words[0]) {
			case "error" -> {
				exceptions = new ArrayList<>();
				problems.add(new Problem(words[1], Instant.parse(words[3]), Instant.parse(words[4]), Integer.parseInt(words[2]), "",
						exceptions));
			}
			case "type" -> exceptions.add(new Problem.Thrown(words[1], new ArrayList<>()));
			case "method" -> exceptions.getLast().methods().add(words[1]);
			default -> {
				// From another version
			}
			}
		}
		return problems;
	}
}

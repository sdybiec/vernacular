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
import java.io.RandomAccessFile;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.UnaryOperator;
import java.util.stream.Collectors;

import org.eclipse.core.commands.ExecutionEvent;
import org.eclipse.core.commands.ExecutionException;
import org.eclipse.core.commands.IExecutionListener;
import org.eclipse.core.commands.NotHandledException;
import org.eclipse.core.runtime.ILog;
import org.eclipse.core.runtime.ILogListener;
import org.eclipse.core.runtime.IProduct;
import org.eclipse.core.runtime.Platform;
import org.eclipse.jface.action.Action;
import org.eclipse.jface.action.IAction;
import org.eclipse.osgi.util.NLS;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.ui.IEditorReference;
import org.eclipse.ui.IViewReference;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.commands.ICommandService;
import org.osgi.framework.Bundle;
import org.osgi.framework.FrameworkUtil;
import org.osgi.framework.Version;

import com.humanfactor.emf.vernacular.report.messages.Messages;

/**
 * Notices the application's errors, and makes the reports users pass on. An
 * error that is logged puts a note in the main window's status line until a
 * report is looked at; Help &gt; Report a Problem shows the report. It is sent
 * only if the application names a server, and the user chooses to.
 */
public final class ProblemReports {

	/** The ID of the Help menu's action. */
	public static final String ACTION_ID = "com.humanfactor.emf.vernacular.app.ui.reportProblem";

	/** What the status line says after an error. */
	public static final String NOTICE = Messages.ProblemReports_notice;

	/** What the status line says after a session that didn't end normally. */
	public static final String LAST_NOTICE = Messages.ProblemReports_lastNotice;

	static final String UNMASKED = "unmasked";
	static final String FREEZE = "freeze";

	/** The parts gathered here without a value from the model, and what the user writes. */
	private static final Set<String> WITHOUT_VALUES = Set.of(ProblemReport.WHAT_HAPPENED, ProblemReport.ACTIONS,
			ProblemReport.STATE, ProblemReport.SYSTEM, ProblemReport.BUNDLES);
	private static final int LOG_BYTES = 60_000;
	private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss");
	private static final DateTimeFormatter DAY_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

	private final String applicationName;
	private final RecentActions actions = new RecentActions();
	private final ProblemLog problems = new ProblemLog();
	private final List<ReportContributor> contributors = new CopyOnWriteArrayList<>();
	private final List<UnaryOperator<String>> filters = new CopyOnWriteArrayList<>();
	private final List<Runnable> noticeListeners = new CopyOnWriteArrayList<>();
	private volatile String notice;
	private volatile boolean heldBack;
	private Display display;
	private ICommandService commandService;
	private ReportDialog dialog;
	/** Null while no server is named. */
	private ReportOutbox outbox;
	private volatile String news;
	/** Null in development. */
	private SessionWatch watch;
	private volatile LastSession last;
	private volatile boolean lastIsNews;

	/** On any thread, often in the middle of what went wrong: it may neither throw nor log. */
	private final ILogListener log = (status, plugin) -> {
		try {
			if (problems.add(status) != null) {
				SessionWatch watching = watch;
				if (watching != null) {
					watching.changed();
				}
				if (notice == null) {
					setNotice(NOTICE);
				}
			}
		} catch (RuntimeException | LinkageError e) {
			// The error is in the log whatever happens here.
		}
	};

	/** The commands of menus and keys, by ID. */
	private final IExecutionListener commands = new IExecutionListener() {
		@Override
		public void preExecute(String commandId, ExecutionEvent event) {
			actions.add("Command " + commandId);
		}

		@Override
		public void postExecuteFailure(String commandId, ExecutionException exception) {
			actions.add("Command " + commandId + " failed");
		}

		@Override
		public void postExecuteSuccess(String commandId, Object returnValue) {
			// Noted as it started.
		}

		@Override
		public void notHandled(String commandId, NotHandledException exception) {
			// Nothing was done.
		}
	};

	/**
	 * Reports for an application. A
	 * {@code com.humanfactor.emf.vernacular.app.ui.ModelWorkbenchAdvisor} makes its own; another
	 * workbench advisor calls {@link #start} as it initializes,
	 * {@link #watchCommands} before startup and {@link #stop} after shutdown, and
	 * shows {@link #getNotice()} where its users see it.
	 *
	 * @param applicationName the name users know it by
	 */
	public ProblemReports(String applicationName) {
		this.applicationName = Objects.requireNonNull(applicationName, "applicationName");
	}

	/**
	 * Starts noticing errors, and freezes and crashes too unless the application is started from the IDE, where a
	 * breakpoint is like a freeze, and the Terminate button like a crash.
	 */
	public void start(Display shownOn) {
		display = shownOn;
		Platform.addLogListener(log);
		if (!Platform.inDevelopmentMode()) {
			watchSession(folder("sessions"), SessionWatch.PATIENCE);
		}
	}

	/**
	 * Notices freezes and crashes, for an application that wants it in development too, or in a folder of its own. Call it
	 * after {@link #start}, on the display thread.
	 *
	 * @param folder   where it keeps what it needs to know after a crash
	 * @param patience how long the windows may not answer
	 */
	public void watchSession(Path folder, Duration patience) {
		if (watch != null) {
			watch.close();
		}
		SessionWatch made = new SessionWatch(folder, version(), display.getThread(), display::asyncExec, patience, actions, problems);
		made.setOnLast(found -> {
			last = found;
			lastIsNews = true;
			noticeChanged();
		});
		// Logged like any error, it gets the note, a place in the report and a line in the error log.
		made.setOnFreeze(freeze -> ILog.of(ProblemReports.class).error(freeze.getMessage(), freeze));
		watch = made;
		made.start();
	}

	private static Path folder(String name) {
		return Platform.getStateLocation(FrameworkUtil.getBundle(ProblemReports.class)).append(name).toPath();
	}

	/** Starts noting the workbench's commands, once it has its services. */
	public void watchCommands() {
		commandService = PlatformUI.getWorkbench().getService(ICommandService.class);
		if (commandService != null) {
			commandService.addExecutionListener(commands);
		}
	}

	/**
	 * Names the server that reports can be sent to, which puts a Send button in the report. Call it once, on the display
	 * thread, after {@link #start}. The design in {@code docs/problem-reports.md} says what the server does.
	 *
	 * @param server such as {@code https://example.org/reports/}. A report's reference goes after it, and {@code about} for a
	 *               page that says who reads reports and how long they are kept
	 * @throws IllegalArgumentException if it isn't an HTTPS address
	 */
	public void setServer(URI server) {
		setOutbox(new ReportOutbox(folder("outbox"), server, Clock.systemUTC()));
	}

	/** Like {@link #setServer}, with an outbox made by the caller, such as one in another folder. Starts and later closes it. */
	public void setOutbox(ReportOutbox with) {
		if (outbox != null) {
			outbox.close();
		}
		outbox = with;
		outbox.setPaused(() -> heldBack);
		outbox.setListener(this::changed);
		outbox.start();
	}

	/** Whether a server is named, so that the report has a Send button. */
	public boolean canSend() {
		return outbox != null;
	}

	/** On the outbox's thread, when it knows more of a report. */
	private void changed(ReportOutbox.Entry entry) {
		if (entry.state() == ReportOutbox.State.FIXED && !isIn(entry.detail())) {
			news = NLS.bind(Messages.ProblemReports_fixed, entry.reference(), entry.detail());
			noticeChanged();
		}
		Display shownOn = display;
		if (shownOn != null && !shownOn.isDisposed()) {
			shownOn.asyncExec(() -> {
				if (dialog != null) {
					dialog.changed(entry);
				}
			});
		}
	}

	/** Whether a version isn't newer than the one that runs. */
	private static boolean isIn(String fixed) {
		String running = version();
		try {
			return running != null && Version.parseVersion(running).compareTo(Version.parseVersion(fixed)) >= 0;
		} catch (IllegalArgumentException e) {
			return false;
		}
	}

	/** Stops noticing. */
	public void stop() {
		if (watch != null) {
			watch.close();
			watch = null;
		}
		if (outbox != null) {
			outbox.close();
		}
		Platform.removeLogListener(log);
		if (commandService != null) {
			commandService.removeExecutionListener(commands);
			commandService = null;
		}
	}

	/** The last things done. Add the application's own, without names or values from the model. */
	public RecentActions getRecentActions() {
		return actions;
	}

	/** The session's errors, the last one last. */
	public List<Problem> getProblems() {
		return problems.getProblems();
	}

	/** Adds the application's own parts to every report from now on. */
	public void addContributor(ReportContributor contributor) {
		contributors.add(Objects.requireNonNull(contributor, "contributor"));
	}

	public void removeContributor(ReportContributor contributor) {
		contributors.remove(contributor);
	}

	/**
	 * Changes the text of every part that can hold what isn't to be passed on,
	 * such as a name or a password: the errors, the error log and the
	 * application's own parts. It is asked on the display thread, last of all. If
	 * it fails, those parts are left out at first.
	 */
	public void addFilter(UnaryOperator<String> filter) {
		filters.add(Objects.requireNonNull(filter, "filter"));
	}

	public void removeFilter(UnaryOperator<String> filter) {
		filters.remove(filter);
	}

	/** Changes the errors noticed so far for good, while what must be taken out of them is still known. */
	public void maskErrors(UnaryOperator<String> mask) {
		problems.mask(mask);
	}

	/** What the status line should say about errors the user hasn't looked at, or a fix of one reported, or {@code null}. */
	public String getNotice() {
		return heldBack ? null : notice != null ? notice : lastIsNews ? LAST_NOTICE : news;
	}

	/**
	 * Holds back the status line's note while the user mustn't be distracted,
	 * such as while something is being timed. Errors are still noticed, and the
	 * note shows once this is called with {@code false}. The Help menu's
	 * command works all along. Can be called on any thread.
	 */
	public void setHeldBack(boolean heldBack) {
		if (this.heldBack != heldBack) {
			this.heldBack = heldBack;
			noticeChanged();
		}
	}

	private void setNotice(String text) {
		notice = text;
		noticeChanged();
	}

	private void noticeChanged() {
		Display shownOn = display;
		if (shownOn != null && !shownOn.isDisposed()) {
			shownOn.asyncExec(() -> noticeListeners.forEach(Runnable::run));
		}
	}

	/** Runs something on the display thread whenever {@link #getNotice()} changes. */
	public void addNoticeListener(Runnable listener) {
		noticeListeners.add(listener);
	}

	public void removeNoticeListener(Runnable listener) {
		noticeListeners.remove(listener);
	}

	/** A report on the session so far. Call it on the display thread. */
	public ProblemReport createReport() {
		ProblemReport report = new ProblemReport(applicationName, version(), ZonedDateTime.now());
		report.put(ProblemReport.WHAT_HAPPENED, "What happened", "", true);
		report.contribute(this::errors);
		report.contribute(this::lastSession);
		report.contribute(this::freeze);
		report.contribute(this::recentActions);
		report.contribute(this::state);
		report.contribute(this::system);
		report.contribute(ProblemReports::bundles);
		contributors.forEach(report::contribute);
		// Last, since it is the longest.
		report.contribute(ProblemReports::errorLog);
		filter(report);
		return report;
	}

	/** Filters wherever a part can hold what is private. If that fails, those parts are left out at first. */
	private void filter(ProblemReport report) {
		List<ProblemReport.Part> parts = report.getParts().stream()
				.filter(part -> !WITHOUT_VALUES.contains(part.getId())).toList();
		try {
			for (UnaryOperator<String> filter : filters) {
				parts.forEach(part -> part.setText(filter.apply(part.getText())));
			}
		} catch (RuntimeException | LinkageError e) {
			parts.forEach(part -> part.setIncluded(false));
			report.put(UNMASKED, "Private values", "They couldn't be masked, so the parts that can hold them were left out at first: "
					+ e.getClass().getName(), true);
		}
	}

	/** Shows a report on the session so far, in a window that doesn't block the others. */
	public void open(Shell parent) {
		if (dialog != null && dialog.getShell() != null && !dialog.getShell().isDisposed()) {
			dialog.getShell().forceActive();
			return;
		}
		dialog = new ReportDialog(parent, createReport(), outbox);
		dialog.open();
		if (notice != null || news != null || lastIsNews) {
			news = null;
			lastIsNews = false;
			setNotice(null);
		}
	}

	/** Help &gt; Report a Problem for a window. */
	public IAction createAction(IWorkbenchWindow window) {
		IAction action = new Action(Messages.ProblemReports_report) {
			@Override
			public void run() {
				open(window.getShell());
			}
		};
		action.setId(ACTION_ID);
		return action;
	}

	private static String version() {
		IProduct product = Platform.getProduct();
		Bundle bundle = product == null ? null : product.getDefiningBundle();
		return bundle == null ? null : bundle.getVersion().toString();
	}

	private static String time(java.time.Instant instant) {
		return TIME.format(instant.atZone(ZoneId.systemDefault()));
	}

	private void errors(ProblemReport report) {
		List<Problem> found = new ArrayList<>(problems.getProblems());
		java.util.Collections.reverse(found);
		// Both sessions' errors, each once. An older version's would look like this one's.
		List<Problem> both = new ArrayList<>(found);
		LastSession before = last;
		if (before != null && before.version().equals(Objects.requireNonNullElse(version(), ""))) {
			for (Problem problem : before.problems()) {
				if (found.stream().noneMatch(other -> other.fingerprint().equals(problem.fingerprint()))) {
					both.add(problem);
				}
			}
		}
		report.setProblems(both);
		report.put(ProblemReport.ERRORS, "Errors", found.isEmpty() ? "None were noticed."
				: found.stream().map(problem -> "[" + problem.fingerprint() + "] " + (problem.count() == 1
						? "at " + time(problem.first())
						: problem.count() + " times, from " + time(problem.first()) + " to " + time(problem.last()))
						+ "\n" + problem.details()).collect(Collectors.joining("\n\n")),
				true);
	}

	/** What the last session was doing, if it didn't end normally. Its errors have no messages, since what was private in them isn't known any more. */
	private void lastSession(ProblemReport report) {
		LastSession before = last;
		if (before == null) {
			return;
		}
		StringBuilder text = new StringBuilder("It didn't end normally.\nVersion: ").append(before.version()).append("\nStarted: ")
				.append(DAY_TIME.format(before.started().atZone(ZoneId.systemDefault()))).append("\nLast seen running: ")
				.append(DAY_TIME.format(before.lastAlive().atZone(ZoneId.systemDefault()))).append('\n');
		if (!before.crash().isEmpty()) {
			text.append("\nJava crashed:\n").append(before.crash()).append('\n');
		}
		for (Problem problem : before.problems()) {
			text.append("\n[").append(problem.fingerprint()).append("] ").append(time(problem.last())).append(", ")
					.append(problem.count()).append(problem.count() == 1 ? " time\n" : " times\n");
			for (Problem.Thrown thrown : problem.exceptions()) {
				text.append(thrown.type()).append('\n');
				thrown.methods().forEach(method -> text.append("  ").append(method).append('\n'));
			}
		}
		text.append("\nLast actions:\n");
		before.actions().forEach(action -> text.append(time(action.time())).append(' ').append(action.what()).append('\n'));
		if (!before.freeze().isEmpty()) {
			text.append("\nIt had stopped answering. What it was doing:\n").append(before.freeze()).append('\n');
		}
		report.put(ProblemReport.LAST_SESSION, "Last session", text.toString(), true);
	}

	private void freeze(ProblemReport report) {
		if (watch != null && !watch.getFreeze().isEmpty()) {
			report.put(FREEZE, "Freeze", watch.getFreeze(), true);
		}
	}

	private void recentActions(ProblemReport report) {
		report.put(ProblemReport.ACTIONS, "Recent actions", actions.getActions().stream()
				.map(action -> time(action.time()) + " " + action.what()).collect(Collectors.joining("\n")), true);
	}

	private void state(ProblemReport report) {
		StringBuilder text = new StringBuilder();
		for (IWorkbenchWindow window : PlatformUI.getWorkbench().getWorkbenchWindows()) {
			IWorkbenchPage page = window.getActivePage();
			if (page == null) {
				continue;
			}
			// By ID: a part's title can be an object's name.
			String active = page.getActivePartReference() == null ? "" : page.getActivePartReference().getId();
			text.append("Window: active part ").append(active).append('\n');
			for (IViewReference view : page.getViewReferences()) {
				text.append("  view ").append(view.getId()).append('\n');
			}
			for (IEditorReference editor : page.getEditorReferences()) {
				text.append("  editor ").append(editor.getId()).append('\n');
			}
		}
		report.put(ProblemReport.STATE, "State", text.toString(), true);
	}

	private void system(ProblemReport report) {
		Runtime runtime = Runtime.getRuntime();
		int megabyte = 1024 * 1024;
		report.put(ProblemReport.SYSTEM, "System", String.join("\n",
				"System: " + System.getProperty("os.name") + " " + System.getProperty("os.version") + ", "
						+ System.getProperty("os.arch"),
				"Desktop toolkit: " + SWT.getPlatform() + ", SWT " + SWT.getVersion(),
				"Java: " + System.getProperty("java.runtime.version") + ", " + System.getProperty("java.vendor"),
				"Memory: " + (runtime.totalMemory() - runtime.freeMemory()) / megabyte + " of "
						+ runtime.maxMemory() / megabyte + " MB, " + runtime.availableProcessors() + " processors",
				"Display: " + Arrays.stream(Display.getCurrent().getMonitors())
						.map(monitor -> monitor.getBounds().width + "x" + monitor.getBounds().height + " at "
								+ monitor.getZoom() + "%")
						.collect(Collectors.joining(", ")),
				"Language: " + Platform.getNL()), true);
	}

	private static void bundles(ProblemReport report) {
		report.put(ProblemReport.BUNDLES, "Installed bundles",
				// This bundle may not be started, and then has no context.
				Arrays.stream(FrameworkUtil.getBundle(Platform.class).getBundleContext().getBundles())
						.map(bundle -> bundle.getSymbolicName() + " " + bundle.getVersion()).sorted()
						.collect(Collectors.joining("\n")),
				true);
	}

	private static void errorLog(ProblemReport report) {
		java.io.File file = Platform.getLogFileLocation().toFile();
		if (!file.isFile()) {
			return;
		}
		try (RandomAccessFile in = new RandomAccessFile(file, "r")) {
			long from = Math.max(0, in.length() - LOG_BYTES);
			in.seek(from);
			byte[] end = new byte[(int) (in.length() - from)];
			in.readFully(end);
			String text = new String(end, StandardCharsets.UTF_8);
			// Not from the middle of a line.
			report.put(ProblemReport.LOG, "Error log", from == 0 ? text : "...\n" + text.substring(text.indexOf('\n') + 1),
					false);
		} catch (IOException e) {
			throw new java.io.UncheckedIOException(e);
		}
	}
}

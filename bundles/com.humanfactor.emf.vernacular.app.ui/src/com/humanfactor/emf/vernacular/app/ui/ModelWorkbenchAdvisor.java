/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.app.ui;

import java.util.List;

import org.eclipse.core.runtime.ILog;
import org.eclipse.core.runtime.Platform;
import org.eclipse.emf.common.util.URI;
import org.eclipse.jface.dialogs.IDialogSettings;
import org.eclipse.osgi.util.NLS;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.widgets.Display;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.application.ActionBarAdvisor;
import org.eclipse.ui.application.IActionBarConfigurer;
import org.eclipse.ui.application.IWorkbenchConfigurer;
import org.eclipse.ui.application.IWorkbenchWindowConfigurer;
import org.eclipse.ui.application.WorkbenchAdvisor;
import org.eclipse.ui.application.WorkbenchWindowAdvisor;
import org.osgi.framework.FrameworkUtil;
import com.humanfactor.emf.vernacular.app.DocumentListener;
import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.app.ui.messages.Messages;
import com.humanfactor.emf.vernacular.edit.file.FileReloader;
import com.humanfactor.emf.vernacular.report.ProblemReports;

/**
 * Runs a single-document model application: one window on one
 * {@link ModelDocument}, titled with its name, with the File actions, and
 * asking about unsaved changes before it exits.
 * <p>
 * {@link #openWindow(ModelDocument)} opens a second window on another
 * document, such as a shared model as a past commit left it: its navigator,
 * tables and views show that document, read-only, and closing the window
 * closes it.
 */
public class ModelWorkbenchAdvisor extends WorkbenchAdvisor {

	private static final int WAKE_MILLISECONDS = 500;

	/** The system property that says whether to load model files again as they are saved: see {@link #reloadsFiles()}. */
	public static final String RELOAD_PROPERTY = "com.humanfactor.emf.vernacular.reload";

	private FileReloader reloader;
	private DevelopmentIcons icons;
	private DayWatch dayWatch;
	private ProblemReports problemReports;
	private DocumentReports documentReports;
	private final ModelDocument document;
	private final String applicationName;
	private final String perspectiveId;
	private final DocumentActions documentActions;
	private final List<java.util.function.Function<ModelDocument, String>> titleNotes = new java.util.concurrent.CopyOnWriteArrayList<>();
	private final List<Runnable> titleUpdaters = new java.util.concurrent.CopyOnWriteArrayList<>();

	/** The advisor of the running workbench, or {@code null}. */
	private static volatile ModelWorkbenchAdvisor running;
	/** The windows {@link #openWindow} opened, and the document each shows. */
	private static final java.util.Map<IWorkbenchWindow, ModelDocument> windowDocuments = new java.util.concurrent.ConcurrentHashMap<>();
	/** The document of the window being opened by {@link #openWindow}, or {@code null}. */
	private ModelDocument opening;

	/**
	 * @param extensions the model's file extensions, without dots
	 */
	public ModelWorkbenchAdvisor(ModelDocument document, String applicationName, String perspectiveId,
			List<String> extensions) {
		this.document = document;
		this.applicationName = applicationName;
		this.perspectiveId = perspectiveId;
		this.documentActions = new DocumentActions(document, () -> {
			IWorkbenchWindow window = PlatformUI.isWorkbenchRunning()
					? PlatformUI.getWorkbench().getActiveWorkbenchWindow()
					: null;
			return window == null ? null : window.getShell();
		}, extensions, new RecentDocuments(getSettings(), 4));
	}

	private static IDialogSettings getSettings() {
		IDialogSettings all = PlatformUI.getDialogSettingsProvider(FrameworkUtil.getBundle(ModelWorkbenchAdvisor.class))
				.getDialogSettings();
		IDialogSettings section = all.getSection("application");
		return section == null ? all.addNewSection("application") : section;
	}

	public ModelDocument getDocument() {
		return document;
	}

	/**
	 * Adds a note the main window shows after the model's name in its title
	 * and in its status line while it applies, such as "out of date" for a
	 * local copy the server has a newer version of. The note is asked again
	 * whenever the title is; {@code null} or blank shows none. Call
	 * {@link #updateTitle()} when its answer changes without a document event.
	 */
	public ModelWorkbenchAdvisor addTitleNote(java.util.function.Function<ModelDocument, String> note) {
		titleNotes.add(java.util.Objects.requireNonNull(note, "note"));
		updateTitle();
		return this;
	}

	/** The notes that apply now, in the order they were added. */
	public List<String> getTitleNotes() {
		if (!document.isOpen()) {
			return List.of();
		}
		return titleNotes.stream().map(note -> note.apply(document))
				.filter(text -> text != null && !text.isBlank()).toList();
	}

	/** The main window's title as it is shown: {@link #title} with the notes that apply. */
	public String getTitle() {
		return title(applicationName, document, getTitleNotes());
	}

	/** Shows the main window's title and status line again. Call it on the display thread. */
	public void updateTitle() {
		titleUpdaters.forEach(Runnable::run);
	}

	public DocumentActions getDocumentActions() {
		return documentActions;
	}

	/** The advisor of the running workbench, or {@code null} if none is running. */
	public static ModelWorkbenchAdvisor getRunning() {
		return running;
	}

	/**
	 * The document a window was {@linkplain #openWindow opened on}, or
	 * {@code null} for the application's own windows, which show
	 * {@link #getDocument()}.
	 */
	public static ModelDocument getWindowDocument(IWorkbenchWindow window) {
		return window == null ? null : windowDocuments.get(window);
	}

	/**
	 * The document a window shows: the one it was {@linkplain #openWindow
	 * opened on}, else the running application's, or {@code null}.
	 */
	public static ModelDocument documentOf(IWorkbenchWindow window) {
		ModelDocument own = getWindowDocument(window);
		if (own != null) {
			return own;
		}
		ModelWorkbenchAdvisor advisor = running;
		return advisor == null ? null : advisor.document;
	}

	/**
	 * Opens another window on an open document, such as a shared model as a
	 * past commit left it ({@link ModelDocument#openPast}), with the
	 * application's perspective. The window has no File actions but Close; its
	 * navigator, tables and views show the document, and closing the window,
	 * or the application, closes the document. Call it on the display thread.
	 *
	 * @return the new window
	 * @throws org.eclipse.ui.WorkbenchException if the window can't be opened
	 */
	public IWorkbenchWindow openWindow(ModelDocument windowDocument) throws org.eclipse.ui.WorkbenchException {
		java.util.Objects.requireNonNull(windowDocument, "windowDocument");
		opening = windowDocument;
		try {
			return PlatformUI.getWorkbench().openWorkbenchWindow(perspectiveId, null);
		} finally {
			opening = null;
		}
	}

	@Override
	public String getInitialWindowPerspectiveId() {
		return perspectiveId;
	}

	@Override
	public void initialize(IWorkbenchConfigurer configurer) {
		running = this;
		configurer.setSaveAndRestore(true);
		PreferencePages.useWorkbenchStore(preferenceQualifier(applicationName));
		ThemeChoice.followSystem(configurer.getWorkbench().getDisplay());
		// Other users' commits to a shared model reach the views on the display thread.
		DocumentHost.deliverOn(document, configurer.getWorkbench().getDisplay());
		if (reportsProblems()) {
			problemReports = new ProblemReports(applicationName);
			problemReports.start(configurer.getWorkbench().getDisplay());
			documentReports = new DocumentReports(problemReports, document);
			documentReports.start();
		}
		dayWatch = DayWatch.start(configurer.getWorkbench().getDisplay(), () -> {
			document.recomputeDerivedFeatures();
			windowDocuments.values().forEach(ModelDocument::recomputeDerivedFeatures);
		});
		if (reloadsFiles()) {
			icons = DevelopmentIcons.ifAvailable();
			reloader = FileReloader.start(configurer.getWorkbench().getDisplay()::asyncExec,
					problem -> ILog.of(ModelWorkbenchAdvisor.class).warn("Model file: " + problem),
					icons == null ? null : icons::showIn);
		}
	}

	/**
	 * Whether the application loads its Vernacular model files again as they are
	 * saved: by default when it is started from the IDE. The system property
	 * {@value #RELOAD_PROPERTY}, {@code true} or {@code false}, says otherwise. It then also draws icons from their
	 * designs, if the bundle {@code com.humanfactor.emf.vernacular.icons} is there.
	 */
	protected boolean reloadsFiles() {
		String set = System.getProperty(RELOAD_PROPERTY);
		return set == null ? Platform.inDevelopmentMode() : Boolean.parseBoolean(set);
	}

	/**
	 * Whether the application notices its errors and has Help &gt; Report a
	 * Problem: by default, yes. Override it to have neither.
	 */
	protected boolean reportsProblems() {
		return true;
	}

	/** Makes the application's problem reports; {@code null} before the workbench starts, or if it has none. */
	public ProblemReports getProblemReports() {
		return problemReports;
	}

	/** Help &gt; Report a Problem for a window, or {@code null} if the running application has none. */
	static org.eclipse.jface.action.IAction createReportAction(IWorkbenchWindow window) {
		ModelWorkbenchAdvisor advisor = running;
		return advisor == null || advisor.problemReports == null ? null
				: advisor.problemReports.createAction(window);
	}

	/** The preference node an application's values are kept under. */
	static String preferenceQualifier(String applicationName) {
		return "com.humanfactor.emf.vernacular.preferences." + applicationName.replaceAll("[^A-Za-z0-9]+", "-");
	}

	/** Adds the preference pages built from the declared preferences, if any. */
	@Override
	public void preStartup() {
		PreferencePages.addTo(PlatformUI.getWorkbench().getPreferenceManager(), applicationName);
		if (problemReports != null) {
			problemReports.watchCommands();
		}
	}

	/**
	 * Eclipse opens the windows from another thread, and waits for it to wake the
	 * display. SWT can miss that on a busy computer, and then sleeps until the
	 * user moves the mouse, or forever in a test. So the display wakes by itself
	 * while the windows open.
	 */
	@Override
	public boolean openWindows() {
		Display display = PlatformUI.getWorkbench().getDisplay();
		Runnable wake = new Runnable() {
			@Override
			public void run() {
				display.timerExec(WAKE_MILLISECONDS, this);
			}
		};
		wake.run();
		try {
			return super.openWindows();
		} finally {
			if (!display.isDisposed()) {
				display.timerExec(-1, wake);
			}
		}
	}

	/**
	 * Asks about unsaved changes. Changes kept are saved; changes discarded are
	 * dropped by closing the model, so no part asks again.
	 */
	@Override
	public boolean preShutdown() {
		if (!documentActions.confirmDiscard()) {
			return false;
		}
		// Other documents' windows aren't restored: they close with their documents first.
		for (IWorkbenchWindow window : List.copyOf(windowDocuments.keySet())) {
			window.close();
		}
		document.close();
		return true;
	}

	@Override
	public void postShutdown() {
		documentActions.dispose();
		if (dayWatch != null) {
			dayWatch.stop();
		}
		if (problemReports != null) {
			documentReports.stop();
			problemReports.stop();
		}
		if (reloader != null) {
			reloader.close();
		}
		if (icons != null) {
			icons.close();
		}
		if (running == this) {
			running = null;
		}
	}

	/** The window's title: the model's name, starred if it has unsaved changes, then the application's. */
	public static String title(String applicationName, ModelDocument document) {
		URI uri = document.getURI();
		if (!document.isOpen() || uri == null) {
			return applicationName;
		}
		String branch = document.getBranch();
		if (branch != null) {
			return (document.isDirty() ? "*" : "") + uri.lastSegment() + " [" + branch + "] - " + applicationName;
		}
		if (document.getCommit() != null) {
			return NLS.bind(Messages.ModelWorkbenchAdvisor_titleAsOf, new Object[] { document.getDisplayName(),
					commitTime(document.getCommit()), applicationName });
		}
		return (document.isDirty() ? "*" : "") + uri.lastSegment() + " - " + applicationName;
	}

	/** {@link #title(String, ModelDocument)} with notes in parentheses after the model's name, such as "out of date". */
	public static String title(String applicationName, ModelDocument document, List<String> notes) {
		String plain = title(applicationName, document);
		String suffix = " - " + applicationName;
		if (notes.isEmpty() || !plain.endsWith(suffix)) {
			return plain;
		}
		return plain.substring(0, plain.length() - suffix.length()) + " (" + String.join(", ", notes) + ")" + suffix;
	}

	/** When a commit was made, in the user's time zone, to the minute. */
	public static String commitTime(com.humanfactor.emf.bindery.core.EDocumentCommit commit) {
		return java.time.format.DateTimeFormatter.ofLocalizedDateTime(java.time.format.FormatStyle.MEDIUM,
				java.time.format.FormatStyle.SHORT).format(commit.time().atZone(java.time.ZoneId.systemDefault()));
	}

	@Override
	public WorkbenchWindowAdvisor createWorkbenchWindowAdvisor(IWorkbenchWindowConfigurer configurer) {
		ModelDocument other = opening;
		if (other != null) {
			windowDocuments.put(configurer.getWindow(), other);
			return otherWindowAdvisor(configurer, other);
		}
		return new WorkbenchWindowAdvisor(configurer) {
			private final DocumentListener titleUpdater = new DocumentListener() {
				@Override
				public void opened(ModelDocument opened) {
					updateTitle();
				}

				@Override
				public void closed(ModelDocument closed) {
					updateTitle();
				}

				@Override
				public void saved(ModelDocument saved) {
					updateTitle();
				}

				@Override
				public void dirtyChanged(ModelDocument changed, boolean dirty) {
					updateTitle();
				}

				@Override
				public void branchChanged(ModelDocument changed, String branch) {
					updateTitle();
				}

				@Override
				public void changedByOthers(ModelDocument changed) {
					updateTitle();
				}

				@Override
				public void conflictsChanged(ModelDocument changed, boolean conflicts) {
					updateTitle();
				}

				@Override
				public void serverChanged(ModelDocument changed) {
					updateTitle();
				}
			};
			private final Runnable titleRefresher = this::updateTitle;
			private final Runnable noticeUpdater = this::showNotice;

			@Override
			public ActionBarAdvisor createActionBarAdvisor(IActionBarConfigurer actionBars) {
				return new ModelActionBarAdvisor(actionBars, documentActions);
			}

			@Override
			public void preWindowOpen() {
				IWorkbenchWindowConfigurer window = getWindowConfigurer();
				window.setInitialSize(new Point(1100, 750));
				window.setShowCoolBar(true);
				window.setShowStatusLine(true);
				window.setShowPerspectiveBar(false);
				window.setTitle(getTitle());
				document.addListener(titleUpdater);
				titleUpdaters.add(titleRefresher);
				if (problemReports != null) {
					problemReports.addNoticeListener(noticeUpdater);
				}
			}

			@Override
			public void postWindowOpen() {
				updateTitle();
				if (problemReports != null && problemReports.getNotice() != null) {
					showNotice();
				}
			}

			@Override
			public void postWindowClose() {
				document.removeListener(titleUpdater);
				titleUpdaters.remove(titleRefresher);
				if (problemReports != null) {
					problemReports.removeNoticeListener(noticeUpdater);
				}
			}

			/** Says in the status line that something went wrong, or stops saying it. */
			private void showNotice() {
				org.eclipse.jface.action.IStatusLineManager status = getWindowConfigurer().getActionBarConfigurer()
						.getStatusLineManager();
				if (status != null) {
					status.setErrorMessage(problemReports.getNotice());
				}
			}

			private void updateTitle() {
				List<String> notes = getTitleNotes();
				getWindowConfigurer().setTitle(title(applicationName, document, notes));
				org.eclipse.jface.action.IStatusLineManager status = getWindowConfigurer().getActionBarConfigurer()
						.getStatusLineManager();
				if (status != null) {
					status.setMessage(notes.isEmpty() ? null : String.join(", ", notes));
				}
			}
		};
	}

	/** The advisor of a window {@link #openWindow} opened on another document. */
	private WorkbenchWindowAdvisor otherWindowAdvisor(IWorkbenchWindowConfigurer configurer, ModelDocument other) {
		return new WorkbenchWindowAdvisor(configurer) {
			@Override
			public ActionBarAdvisor createActionBarAdvisor(IActionBarConfigurer actionBars) {
				return new OtherWindowActionBarAdvisor(actionBars);
			}

			@Override
			public void preWindowOpen() {
				IWorkbenchWindowConfigurer window = getWindowConfigurer();
				window.setInitialSize(new Point(1000, 700));
				window.setShowCoolBar(false);
				window.setShowStatusLine(true);
				window.setShowPerspectiveBar(false);
				window.setTitle(title(applicationName, other));
			}

			@Override
			public void postWindowClose() {
				windowDocuments.remove(getWindowConfigurer().getWindow());
				other.close();
			}
		};
	}
}

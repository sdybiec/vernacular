/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.vernacular.app.ui;

import java.util.List;

import org.eclipse.emf.common.util.URI;
import org.eclipse.jface.dialogs.IDialogSettings;
import org.eclipse.swt.graphics.Point;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.application.ActionBarAdvisor;
import org.eclipse.ui.application.IActionBarConfigurer;
import org.eclipse.ui.application.IWorkbenchConfigurer;
import org.eclipse.ui.application.IWorkbenchWindowConfigurer;
import org.eclipse.ui.application.WorkbenchAdvisor;
import org.eclipse.ui.application.WorkbenchWindowAdvisor;
import org.osgi.framework.FrameworkUtil;
import org.vernacular.app.DocumentListener;
import org.vernacular.app.ModelDocument;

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

	private final ModelDocument document;
	private final String applicationName;
	private final String perspectiveId;
	private final DocumentActions documentActions;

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
		// Other users' commits to a shared model reach the views on the display thread.
		org.eclipse.swt.widgets.Display display = configurer.getWorkbench().getDisplay();
		document.setSharedEventExecutor(runnable -> {
			if (!display.isDisposed()) {
				display.asyncExec(runnable);
			}
		});
	}

	/** The preference node an application's values are kept under. */
	static String preferenceQualifier(String applicationName) {
		return "org.vernacular.preferences." + applicationName.replaceAll("[^A-Za-z0-9]+", "-");
	}

	/** Adds the preference pages built from the declared preferences, if any. */
	@Override
	public void preStartup() {
		PreferencePages.addTo(PlatformUI.getWorkbench().getPreferenceManager(), applicationName);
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
			return document.getDisplayName() + " as of " + commitTime(document.getCommit()) + " - " + applicationName;
		}
		return (document.isDirty() ? "*" : "") + uri.lastSegment() + " - " + applicationName;
	}

	/** When a commit was made, in the user's time zone, to the minute. */
	public static String commitTime(com.humanfactor.bindery.core.EDocumentCommit commit) {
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
			};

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
				window.setTitle(title(applicationName, document));
				document.addListener(titleUpdater);
			}

			@Override
			public void postWindowClose() {
				document.removeListener(titleUpdater);
			}

			private void updateTitle() {
				getWindowConfigurer().setTitle(title(applicationName, document));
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

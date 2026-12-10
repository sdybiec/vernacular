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
 */
public class ModelWorkbenchAdvisor extends WorkbenchAdvisor {

	private final ModelDocument document;
	private final String applicationName;
	private final String perspectiveId;
	private final DocumentActions documentActions;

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

	@Override
	public String getInitialWindowPerspectiveId() {
		return perspectiveId;
	}

	@Override
	public void initialize(IWorkbenchConfigurer configurer) {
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
		document.close();
		return true;
	}

	@Override
	public void postShutdown() {
		documentActions.dispose();
	}

	/** The window's title: the model's name, starred if it has unsaved changes, then the application's. */
	public static String title(String applicationName, ModelDocument document) {
		URI uri = document.getURI();
		if (!document.isOpen() || uri == null) {
			return applicationName;
		}
		return (document.isDirty() ? "*" : "") + uri.lastSegment() + " - " + applicationName;
	}

	@Override
	public WorkbenchWindowAdvisor createWorkbenchWindowAdvisor(IWorkbenchWindowConfigurer configurer) {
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
}

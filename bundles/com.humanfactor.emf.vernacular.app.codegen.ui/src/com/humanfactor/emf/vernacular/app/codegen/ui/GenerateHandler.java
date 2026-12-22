/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.app.codegen.ui;

import java.lang.reflect.InvocationTargetException;
import java.util.concurrent.atomic.AtomicReference;

import org.eclipse.core.commands.AbstractHandler;
import org.eclipse.core.commands.ExecutionEvent;
import org.eclipse.core.commands.ExecutionException;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.ICoreRunnable;
import org.eclipse.emf.codegen.ecore.genmodel.GenModel;
import org.eclipse.emf.common.ui.dialogs.DiagnosticDialog;
import org.eclipse.emf.common.util.BasicMonitor;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.util.Monitor;
import org.eclipse.jface.dialogs.MessageDialog;
import org.eclipse.jface.dialogs.ProgressMonitorDialog;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.ui.handlers.HandlerUtil;
import com.humanfactor.emf.vernacular.validation.codegen.ui.GenModelSelection;

/**
 * Generates something for the selected GenModel, or the GenModel in the selected file, in a workspace operation, and
 * shows any problems found.
 */
abstract class GenerateHandler extends AbstractHandler {

	private final String title;
	private final String what;

	/**
	 * @param title the command's name, for its dialogs
	 * @param what what it generates, such as "application", for its messages
	 */
	GenerateHandler(String title, String what) {
		this.title = title;
		this.what = what;
	}

	/** Generates for a GenModel, returning the problems found. */
	abstract Diagnostic generate(GenModel genModel, Monitor monitor);

	@Override
	public Object execute(ExecutionEvent event) throws ExecutionException {
		Shell shell = HandlerUtil.getActiveShell(event);
		GenModel genModel = GenModelSelection.resolve(HandlerUtil.getCurrentSelection(event));
		if (genModel == null) {
			MessageDialog.openInformation(shell, title, "Select a GenModel or a .genmodel file.");
			return null;
		}
		AtomicReference<Diagnostic> result = new AtomicReference<>(Diagnostic.OK_INSTANCE);
		ICoreRunnable generate = monitor -> result.set(generate(genModel, BasicMonitor.toMonitor(monitor)));
		try {
			new ProgressMonitorDialog(shell).run(true, true, monitor -> {
				try {
					ResourcesPlugin.getWorkspace().run(generate, monitor);
				} catch (CoreException e) {
					throw new InvocationTargetException(e);
				}
			});
		} catch (InvocationTargetException e) {
			throw new ExecutionException(Character.toUpperCase(what.charAt(0)) + what.substring(1)
					+ " generation failed", e.getCause());
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			return null;
		}
		Diagnostic diagnostic = result.get();
		if (diagnostic.getSeverity() != Diagnostic.OK) {
			String message = diagnostic.getSeverity() == Diagnostic.ERROR ? "The " + what + " was not generated."
					: "The " + what + " was generated with problems.";
			DiagnosticDialog.open(shell, title, message, diagnostic);
		}
		return null;
	}
}

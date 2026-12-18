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
import org.eclipse.jface.dialogs.MessageDialog;
import org.eclipse.jface.dialogs.ProgressMonitorDialog;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.ui.handlers.HandlerUtil;
import com.humanfactor.emf.vernacular.app.codegen.ApplicationGenerator;
import com.humanfactor.emf.vernacular.validation.codegen.ui.GenModelSelection;

/**
 * Generates the application plug-in for the selected GenModel, or the GenModel
 * in the selected file, and shows any problems found in its settings.
 */
public class GenerateApplicationHandler extends AbstractHandler {

	@Override
	public Object execute(ExecutionEvent event) throws ExecutionException {
		Shell shell = HandlerUtil.getActiveShell(event);
		GenModel genModel = GenModelSelection.resolve(HandlerUtil.getCurrentSelection(event));
		if (genModel == null) {
			MessageDialog.openInformation(shell, "Generate Application", "Select a GenModel or a .genmodel file.");
			return null;
		}
		AtomicReference<Diagnostic> result = new AtomicReference<>(Diagnostic.OK_INSTANCE);
		ICoreRunnable generate = monitor -> result
				.set(ApplicationGenerator.generate(genModel, BasicMonitor.toMonitor(monitor)));
		try {
			new ProgressMonitorDialog(shell).run(true, true, monitor -> {
				try {
					ResourcesPlugin.getWorkspace().run(generate, monitor);
				} catch (CoreException e) {
					throw new InvocationTargetException(e);
				}
			});
		} catch (InvocationTargetException e) {
			throw new ExecutionException("Application generation failed", e.getCause());
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			return null;
		}
		Diagnostic diagnostic = result.get();
		if (diagnostic.getSeverity() != Diagnostic.OK) {
			String message = diagnostic.getSeverity() == Diagnostic.ERROR ? "The application was not generated."
					: "The application was generated with problems.";
			DiagnosticDialog.open(shell, "Generate Application", message, diagnostic);
		}
		return null;
	}
}

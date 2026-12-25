/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.workbench.ui;

import org.eclipse.core.commands.AbstractHandler;
import org.eclipse.core.commands.ExecutionEvent;
import org.eclipse.core.commands.ExecutionException;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.PartInitException;
import org.eclipse.ui.handlers.HandlerUtil;

/** Runs the rules of the editor that is active, and shows what they find. */
public class RunRulesHandler extends AbstractHandler {

	@Override
	public Object execute(ExecutionEvent event) throws ExecutionException {
		IWorkbenchPage page = HandlerUtil.getActiveWorkbenchWindowChecked(event).getActivePage();
		if (page.getActiveEditor() instanceof ModelRulesEditor editor) {
			try {
				((RuleResultsView) page.showView(RuleResultsView.ID, null, IWorkbenchPage.VIEW_VISIBLE)).run(editor);
			} catch (PartInitException e) {
				throw new ExecutionException("The rules can't be run: " + e.getMessage(), e);
			}
		}
		return null;
	}
}

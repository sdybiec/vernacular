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

import org.eclipse.jface.action.ActionContributionItem;
import org.eclipse.jface.action.GroupMarker;
import org.eclipse.jface.action.IAction;
import org.eclipse.jface.action.IContributionItem;
import org.eclipse.jface.action.ICoolBarManager;
import org.eclipse.jface.action.IMenuManager;
import org.eclipse.jface.action.MenuManager;
import org.eclipse.jface.action.Separator;
import org.eclipse.jface.action.ToolBarContributionItem;
import org.eclipse.jface.action.ToolBarManager;
import org.eclipse.swt.SWT;
import org.eclipse.ui.IWorkbenchActionConstants;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.actions.ActionFactory;
import org.eclipse.ui.actions.ContributionItemFactory;
import org.eclipse.ui.actions.ActionFactory.IWorkbenchAction;
import org.eclipse.ui.actions.RetargetAction;
import org.eclipse.ui.application.ActionBarAdvisor;
import org.eclipse.ui.application.IActionBarConfigurer;

import com.humanfactor.emf.vernacular.app.ui.messages.Messages;
import com.humanfactor.emf.vernacular.edit.ui.MoveToAction;

/**
 * The application's menus and tool bar: File with the document's actions,
 * Edit with the workbench's global actions (which the navigator and editors
 * handle), and Help.
 */
public class ModelActionBarAdvisor extends ActionBarAdvisor {

	private final DocumentActions documentActions;
	private IWorkbenchAction quit;
	private IWorkbenchAction undo;
	private IWorkbenchAction redo;
	private IWorkbenchAction cut;
	private IWorkbenchAction copy;
	private IWorkbenchAction paste;
	private RetargetAction moveTo;
	private IWorkbenchAction delete;
	private IWorkbenchAction selectAll;
	private IWorkbenchAction about;
	private IAction report;
	private IWorkbenchAction preferences;
	private IContributionItem views;

	public ModelActionBarAdvisor(IActionBarConfigurer configurer, DocumentActions documentActions) {
		super(configurer);
		this.documentActions = documentActions;
	}

	@Override
	protected void makeActions(IWorkbenchWindow window) {
		register(documentActions.getNewAction());
		register(documentActions.getOpenAction());
		register(documentActions.getSaveAction());
		register(documentActions.getSaveAsAction());
		register(documentActions.getCloseAction());
		register(documentActions.getFindAction());
		register(documentActions.getImportAction());
		register(documentActions.getExportAction());
		quit = register(ActionFactory.QUIT.create(window));
		undo = register(ActionFactory.UNDO.create(window));
		redo = register(ActionFactory.REDO.create(window));
		cut = register(ActionFactory.CUT.create(window));
		copy = register(ActionFactory.COPY.create(window));
		paste = register(ActionFactory.PASTE.create(window));
		moveTo = new RetargetAction(MoveToAction.ID, MoveToAction.TEXT);
		window.getPartService().addPartListener(moveTo);
		super.register(moveTo);
		delete = register(ActionFactory.DELETE.create(window));
		selectAll = register(ActionFactory.SELECT_ALL.create(window));
		about = register(ActionFactory.ABOUT.create(window));
		report = ModelWorkbenchAdvisor.createReportAction(window);
		preferences = register(ActionFactory.PREFERENCES.create(window));
		views = ContributionItemFactory.VIEWS_SHORTLIST.create(window);
	}

	private IWorkbenchAction register(IWorkbenchAction action) {
		super.register(action);
		return action;
	}

	@Override
	protected void fillMenuBar(IMenuManager menuBar) {
		MenuManager file = new MenuManager(Messages.ModelActionBarAdvisor_file, IWorkbenchActionConstants.M_FILE);
		documentActions.fillFileMenu(file);
		file.add(new Separator());
		file.add(quit);
		menuBar.add(file);

		MenuManager edit = new MenuManager(Messages.ModelActionBarAdvisor_edit, IWorkbenchActionConstants.M_EDIT);
		edit.add(undo);
		edit.add(redo);
		edit.add(new Separator());
		edit.add(cut);
		edit.add(copy);
		edit.add(paste);
		edit.add(moveTo);
		edit.add(new Separator());
		edit.add(delete);
		edit.add(selectAll);
		edit.add(new Separator());
		edit.add(documentActions.getFindAction());
		edit.add(new GroupMarker(IWorkbenchActionConstants.MB_ADDITIONS));
		menuBar.add(edit);

		menuBar.add(new GroupMarker(IWorkbenchActionConstants.MB_ADDITIONS));

		MenuManager window = new MenuManager(Messages.ModelActionBarAdvisor_window, IWorkbenchActionConstants.M_WINDOW);
		MenuManager showView = new MenuManager(Messages.ModelActionBarAdvisor_showView);
		showView.add(views);
		window.add(showView);
		window.add(new GroupMarker(IWorkbenchActionConstants.MB_ADDITIONS));
		ActionContributionItem preferencesItem = new ActionContributionItem(preferences);
		preferencesItem.setVisible(PreferencePages.areAny());
		window.add(new Separator());
		window.add(preferencesItem);
		menuBar.add(window);

		MenuManager help = new MenuManager(Messages.ModelActionBarAdvisor_help, IWorkbenchActionConstants.M_HELP);
		if (report != null) {
			help.add(report);
			help.add(new Separator());
		}
		help.add(about);
		menuBar.add(help);
	}

	@Override
	protected void fillCoolBar(ICoolBarManager coolBar) {
		ToolBarManager tools = new ToolBarManager(SWT.FLAT);
		tools.add(documentActions.getNewAction());
		tools.add(documentActions.getOpenAction());
		tools.add(documentActions.getSaveAction());
		documentActions.getSaveActions().forEach(tools::add);
		tools.add(new Separator());
		tools.add(undo);
		tools.add(redo);
		coolBar.add(new ToolBarContributionItem(tools, "main"));
	}
}

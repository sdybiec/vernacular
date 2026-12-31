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

import org.eclipse.jface.action.Action;
import org.eclipse.jface.action.GroupMarker;
import org.eclipse.jface.action.IAction;
import org.eclipse.jface.action.IContributionItem;
import org.eclipse.jface.action.IMenuManager;
import org.eclipse.jface.action.MenuManager;
import org.eclipse.jface.action.Separator;
import org.eclipse.ui.IWorkbenchActionConstants;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.actions.ActionFactory;
import org.eclipse.ui.actions.ActionFactory.IWorkbenchAction;
import org.eclipse.ui.actions.ContributionItemFactory;
import org.eclipse.ui.application.ActionBarAdvisor;
import org.eclipse.ui.application.IActionBarConfigurer;

import com.humanfactor.emf.vernacular.app.ui.messages.Messages;

/**
 * The menus of a window {@link ModelWorkbenchAdvisor#openWindow} opened on
 * another document, such as a shared model as a past commit left it: File
 * with Close, which closes the window and its document, Edit with Copy and
 * Select All, Window with Show View, and Help. It has no New, Open or Save:
 * those belong to the application's own window.
 */
public class OtherWindowActionBarAdvisor extends ActionBarAdvisor {

	private IAction close;
	private IWorkbenchAction copy;
	private IWorkbenchAction selectAll;
	private IWorkbenchAction about;
	private IAction report;
	private IContributionItem views;

	public OtherWindowActionBarAdvisor(IActionBarConfigurer configurer) {
		super(configurer);
	}

	@Override
	protected void makeActions(IWorkbenchWindow window) {
		close = new Action(Messages.OtherWindowActionBarAdvisor_closeWindow) {
			@Override
			public void run() {
				window.close();
			}
		};
		close.setId("com.humanfactor.emf.vernacular.app.ui.closeWindow");
		copy = register(ActionFactory.COPY.create(window));
		selectAll = register(ActionFactory.SELECT_ALL.create(window));
		about = register(ActionFactory.ABOUT.create(window));
		report = ModelWorkbenchAdvisor.createReportAction(window);
		views = ContributionItemFactory.VIEWS_SHORTLIST.create(window);
	}

	private IWorkbenchAction register(IWorkbenchAction action) {
		super.register(action);
		return action;
	}

	/** File &gt; Close Window. */
	public IAction getCloseAction() {
		return close;
	}

	@Override
	protected void fillMenuBar(IMenuManager menuBar) {
		MenuManager file = new MenuManager(Messages.OtherWindowActionBarAdvisor_file, IWorkbenchActionConstants.M_FILE);
		file.add(close);
		menuBar.add(file);

		MenuManager edit = new MenuManager(Messages.OtherWindowActionBarAdvisor_edit, IWorkbenchActionConstants.M_EDIT);
		edit.add(copy);
		edit.add(selectAll);
		edit.add(new GroupMarker(IWorkbenchActionConstants.MB_ADDITIONS));
		menuBar.add(edit);

		menuBar.add(new GroupMarker(IWorkbenchActionConstants.MB_ADDITIONS));

		MenuManager window = new MenuManager(Messages.OtherWindowActionBarAdvisor_window,
				IWorkbenchActionConstants.M_WINDOW);
		MenuManager showView = new MenuManager(Messages.OtherWindowActionBarAdvisor_showView);
		showView.add(views);
		window.add(showView);
		menuBar.add(window);

		MenuManager help = new MenuManager(Messages.OtherWindowActionBarAdvisor_help, IWorkbenchActionConstants.M_HELP);
		if (report != null) {
			help.add(report);
			help.add(new Separator());
		}
		help.add(about);
		menuBar.add(help);
	}
}

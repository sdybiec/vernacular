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

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.common.command.CommandStack;
import org.eclipse.emf.common.command.CommandStackListener;
import org.eclipse.emf.common.util.BasicDiagnostic;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.jface.action.Action;
import org.eclipse.jface.layout.GridDataFactory;
import org.eclipse.jface.layout.GridLayoutFactory;
import org.eclipse.jface.util.SafeRunnable;
import org.eclipse.jface.viewers.ISelection;
import org.eclipse.jface.viewers.ISelectionChangedListener;
import org.eclipse.jface.viewers.ISelectionProvider;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.viewers.SelectionChangedEvent;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Label;
import org.eclipse.ui.IActionBars;
import org.eclipse.ui.ISelectionListener;
import org.eclipse.ui.part.ViewPart;
import org.eclipse.ui.views.properties.IPropertySheetPage;

import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.app.ui.DocumentHost;
import com.humanfactor.emf.vernacular.app.ui.DocumentPropertySheetPage;
import com.humanfactor.emf.vernacular.app.ui.PartActions;
import com.humanfactor.emf.vernacular.icons.IconTarget;
import com.humanfactor.emf.vernacular.icons.LibraryEntry;
import com.humanfactor.emf.vernacular.workbench.ApplicationIcons;
import com.humanfactor.emf.vernacular.workbench.design.Application;

/**
 * A view of some of what the model file edited last says, as it is in the
 * editor, saved or not. What the user changes in it are commands there.
 */
abstract class ModelFileView extends ViewPart {

	private ModelFileDocument file;
	private CommandStack stack;
	private EditedModelFile edited;
	private boolean updatePending;

	private Label note;
	private Control content;
	private PartActions editActions;

	private final Selection selection = new Selection();
	private final CommandStackListener stackListener = event -> scheduleUpdate();
	private final Runnable follower = this::scheduleUpdate;
	private final ISelectionListener selectionListener = (part, selected) -> {
		if (part != this && getApplication() != null && part.getAdapter(ModelDocument.class) == file.getDocument()
				&& selected instanceof IStructuredSelection structured
				&& structured.getFirstElement() instanceof EObject object) {
			selectedElsewhere(object);
		}
	};

	// --- what a view is

	/** Creates the controls and the view's actions; {@link #show(Application)} follows. */
	abstract Control createContent(Composite parent, IActionBars bars);

	/** Shows an application, again after each change, or {@code null} when there is none. */
	abstract void show(Application application);

	/** What to say above the controls about what they show. */
	abstract String describe(Application application);

	/** What to say while no model file is open. */
	abstract String getNoFileNote();

	/** Something of the same file was selected in another part. */
	abstract void selectedElsewhere(EObject object);

	// --- for views

	/** Whether there is something to do in the view while no model file is open. */
	boolean showsWithoutFile() {
		return false;
	}

	/** The application shown, or {@code null}. */
	final Application getApplication() {
		return file == null ? null : file.getApplication();
	}

	final ModelFileDocument getFile() {
		return file;
	}

	/** Executes a command on the file, if it changes anything. */
	final void execute(Command command) {
		if (command != null && command.canExecute()) {
			file.getDocument().getEditingDomain().getCommandStack().execute(command);
		} else if (command != null) {
			command.dispose();
		}
	}

	/** Gives something an icon from a library. */
	final void use(LibraryEntry icon, IconTarget target) {
		try {
			execute(ApplicationIcons.use(getApplication(), target, icon));
		} catch (IOException e) {
			DocumentHost.getInteraction(file.getDocument()).showError(getSite().getShell(), "Cannot Use Icon",
					new BasicDiagnostic(Diagnostic.ERROR, "com.humanfactor.emf.vernacular.workbench.ui", 0,
							"The icon can't be copied: " + e.getMessage(), new Object[] { e }));
		}
	}

	/**
	 * Sets what is selected.
	 *
	 * @param tell whether the user did, so that other parts are to follow
	 */
	final void select(EObject object, boolean tell) {
		selection.set(object == null ? StructuredSelection.EMPTY : new StructuredSelection(object), tell);
	}

	/** Says again what is shown, after another part of it was selected. */
	final void updateNote() {
		note.setText(note());
		note.getParent().layout(true, true);
	}

	static Action action(String text, String tooltip, Runnable run) {
		Action action = new Action(text) {
			@Override
			public void run() {
				run.run();
			}
		};
		action.setToolTipText(tooltip);
		return action;
	}

	// --- the part

	@Override
	public void createPartControl(Composite parent) {
		Composite area = new Composite(parent, SWT.NONE);
		GridLayoutFactory.fillDefaults().applyTo(area);
		note = new Label(area, SWT.WRAP);
		GridDataFactory.fillDefaults().grab(true, false).indent(6, 4).hint(200, SWT.DEFAULT).applyTo(note);
		content = createContent(area, getViewSite().getActionBars());
		GridDataFactory.fillDefaults().grab(true, true).applyTo(content);
		editActions = new PartActions(getViewSite().getActionBars(), area);
		getSite().setSelectionProvider(selection);
		getSite().getPage().addSelectionListener(selectionListener);
		edited = new EditedModelFile(getSite().getPage(), this::show);
		edited.start();
		update();
	}

	private void show(ModelFileDocument newFile) {
		if (newFile == file) {
			return;
		}
		if (file != null) {
			file.removeFollower(follower);
		}
		file = newFile;
		if (file != null) {
			file.addFollower(follower);
		}
		listenTo(null);
		show((Application) null);
		scheduleUpdate();
	}

	private void listenTo(CommandStack newStack) {
		if (newStack == stack) {
			return;
		}
		if (stack != null) {
			stack.removeCommandStackListener(stackListener);
		}
		stack = newStack;
		if (stack != null) {
			stack.addCommandStackListener(stackListener);
		}
		editActions.setDocument(stack == null ? null : file.getDocument());
	}

	/** Shows the file as it is now, once for changes close together, after they are over. */
	private void scheduleUpdate() {
		if (updatePending || content.isDisposed()) {
			return;
		}
		updatePending = true;
		content.getDisplay().asyncExec(() -> {
			updatePending = false;
			if (!content.isDisposed()) {
				update();
			}
		});
	}

	private void update() {
		listenTo(file == null || file.getModel() == null ? null
				: file.getDocument().getEditingDomain().getCommandStack());
		editActions.update();
		show(getApplication());
		content.setVisible(getApplication() != null || showsWithoutFile());
		updateNote();
	}

	/** What to say above the controls. */
	String note() {
		if (file == null) {
			return getNoFileNote();
		}
		if (getApplication() == null) {
			return file.getFailure() != null ? file.getFile().getName() + " can't be read: " + file.getFailure()
					: file.getNotice() == null ? "" : file.getNotice();
		}
		return describe(getApplication());
	}

	/** What the view says about what it shows. */
	public String getNote() {
		return note.getText();
	}

	@Override
	public <T> T getAdapter(Class<T> type) {
		if (file != null && type == ModelDocument.class) {
			return type.cast(file.getDocument());
		}
		if (file != null && type == IPropertySheetPage.class) {
			return type.cast(new DocumentPropertySheetPage(file.getDocument()));
		}
		return super.getAdapter(type);
	}

	@Override
	public void setFocus() {
		if (!content.isVisible() || !content.setFocus()) {
			note.getParent().setFocus();
		}
	}

	@Override
	public void dispose() {
		getSite().getPage().removeSelectionListener(selectionListener);
		if (edited != null) {
			edited.stop();
			editActions.dispose();
		}
		if (stack != null) {
			stack.removeCommandStackListener(stackListener);
			stack = null;
		}
		if (file != null) {
			file.removeFollower(follower);
			file = null;
		}
		super.dispose();
	}

	/** The object selected, for the editor's form and the Properties view. */
	private static final class Selection implements ISelectionProvider {

		private final List<ISelectionChangedListener> listeners = new ArrayList<>();
		private ISelection now = StructuredSelection.EMPTY;

		void set(ISelection selection, boolean tell) {
			now = selection;
			if (tell) {
				SelectionChangedEvent event = new SelectionChangedEvent(this, now);
				List.copyOf(listeners).forEach(listener -> SafeRunnable.run(new SafeRunnable() {
					@Override
					public void run() {
						listener.selectionChanged(event);
					}
				}));
			}
		}

		@Override
		public ISelection getSelection() {
			return now;
		}

		@Override
		public void setSelection(ISelection selection) {
			// Only what the view shows can be selected, and it decides that.
		}

		@Override
		public void addSelectionChangedListener(ISelectionChangedListener listener) {
			listeners.add(listener);
		}

		@Override
		public void removeSelectionChangedListener(ISelectionChangedListener listener) {
			listeners.remove(listener);
		}
	}
}

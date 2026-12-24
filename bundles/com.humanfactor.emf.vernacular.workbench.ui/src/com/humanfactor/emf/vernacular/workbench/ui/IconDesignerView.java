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

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.common.command.CommandStack;
import org.eclipse.emf.common.command.CommandStackListener;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.jface.action.Action;
import org.eclipse.jface.action.IAction;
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
import org.eclipse.swt.custom.SashForm;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Label;
import org.eclipse.ui.ISelectionListener;
import org.eclipse.ui.part.ViewPart;
import org.eclipse.ui.views.properties.IPropertySheetPage;

import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.app.ui.DocumentPropertySheetPage;
import com.humanfactor.emf.vernacular.app.ui.ObjectFormPane;
import com.humanfactor.emf.vernacular.app.ui.PartActions;
import com.humanfactor.emf.vernacular.icons.IconHolder;
import com.humanfactor.emf.vernacular.icons.IconSet;
import com.humanfactor.emf.vernacular.model.IconDesign;
import com.humanfactor.emf.vernacular.workbench.ApplicationIcons;
import com.humanfactor.emf.vernacular.workbench.design.Application;
import com.humanfactor.emf.vernacular.workbench.design.DomainElement;

/**
 * The icons that the model file edited last has designs for, as a grid, with
 * the one selected as it looks at each size and what it is made of. It shows
 * the designs as they are in the editor, saved or not, and each change is one
 * command there. Saving the file writes the images.
 */
public class IconDesignerView extends ViewPart {

	public static final String ID = "com.humanfactor.emf.vernacular.workbench.ui.icons";

	/** Shown while no model file has been opened. */
	public static final String NO_FILE = "Open a Vernacular model file to design its application's icons.";

	private ModelFileDocument file;
	private CommandStack stack;
	private EditedModelFile edited;
	private boolean updatePending;

	private Label note;
	private SashForm content;
	private SvgImages images;
	private IconGallery gallery;
	private IconSizes sizes;
	private IconDesignPane pane;
	private PartActions editActions;
	private Action generate;
	private Action reset;
	private IconHolder shown;

	private final Selection selection = new Selection();
	private final CommandStackListener stackListener = event -> scheduleUpdate();
	private final Runnable follower = this::scheduleUpdate;
	private final ISelectionListener selectionListener = (part, selected) -> {
		if (part != this && file != null && part.getAdapter(ModelDocument.class) == file.getDocument()
				&& selected instanceof IStructuredSelection structured
				&& structured.getFirstElement() instanceof EObject object) {
			showIconOf(object);
		}
	};

	@Override
	public void createPartControl(Composite parent) {
		images = new SvgImages(parent.getDisplay());
		Composite area = new Composite(parent, SWT.NONE);
		GridLayoutFactory.fillDefaults().applyTo(area);
		note = new Label(area, SWT.WRAP);
		GridDataFactory.fillDefaults().grab(true, false).indent(6, 4).hint(200, SWT.DEFAULT).applyTo(note);
		content = new SashForm(area, SWT.HORIZONTAL);
		GridDataFactory.fillDefaults().grab(true, true).applyTo(content);
		gallery = new IconGallery(content, images);
		gallery.onSelect(() -> show((IconHolder) gallery.getSelection().key(), true));
		sizes = new IconSizes(content, images);
		pane = new IconDesignPane(content, this::execute);
		content.setWeights(4, 2, 4);
		createActions();
		editActions = new PartActions(getViewSite().getActionBars(), area);
		getSite().setSelectionProvider(selection);
		getSite().getPage().addSelectionListener(selectionListener);
		edited = new EditedModelFile(getSite().getPage(), this::show);
		edited.start();
		update();
	}

	private void createActions() {
		generate = new Action("Generate Icons") {
			@Override
			public void run() {
				generate();
			}
		};
		generate.setToolTipText("Design an icon for every class and group without one, and design the generated ones again");
		reset = new Action("Reset to Generated") {
			@Override
			public void run() {
				if (shown != null) {
					execute(ApplicationIcons.reset(domain(), file.getApplication(), shown.getDesign()));
				}
			}
		};
		reset.setToolTipText("Give up the changes to the selected design, and generate it again");
		for (IAction action : List.of(generate, reset)) {
			getViewSite().getActionBars().getToolBarManager().add(action);
			getViewSite().getActionBars().getMenuManager().add(action);
		}
	}

	/** Designs what has no icon, and writes the images if there is nothing else to save. */
	private void generate() {
		execute(ApplicationIcons.generate(domain(), file.getApplication()));
		if (!file.getDocument().isDirty()) {
			file.writeIcons();
		}
	}

	private EditingDomain domain() {
		return file.getDocument().getEditingDomain();
	}

	private void execute(Command command) {
		if (command != null && command.canExecute()) {
			domain().getCommandStack().execute(command);
		} else if (command != null) {
			command.dispose();
		}
	}

	// --- the file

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
		clear();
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

	/** Shows the designs as they are now, once for changes close together, after they are over. */
	private void scheduleUpdate() {
		if (updatePending || content == null || content.isDisposed()) {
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
		Application application = file == null ? null : file.getApplication();
		if (application == null) {
			clear();
		} else {
			IconSet icons = ApplicationIcons.of(application);
			List<IconHolder> designed = icons.designed();
			IconHolder still = find(designed, shown);
			gallery.setItems(designed.stream().map(holder -> new IconGallery.Item(holder, holder.name(), holder.what(),
					lazily(icons, holder))).toList());
			show(still != null || designed.isEmpty() ? still : designed.getFirst(), false);
		}
		generate.setEnabled(application != null);
		note.setText(describe());
		content.setVisible(application != null);
		note.getParent().layout(true, true);
	}

	/** Draws an icon once, when it first shows. */
	private static Supplier<String> lazily(IconSet icons, IconHolder holder) {
		String[] drawn = new String[1];
		boolean[] tried = new boolean[1];
		return () -> {
			if (!tried[0]) {
				tried[0] = true;
				drawn[0] = icons.draw(holder.getDesign(), false);
			}
			return drawn[0];
		};
	}

	/** The same icon in a list made since, by where it is, or else, as in a file read again, by what it is. */
	private static IconHolder find(List<IconHolder> holders, IconHolder wanted) {
		if (wanted == null) {
			return null;
		}
		return holders.stream()
				.filter(each -> each.settings() == wanted.settings() && each.design() == wanted.design()).findFirst()
				.orElseGet(() -> holders.stream().filter(each -> each.what().equals(wanted.what())).findFirst()
						.orElse(null));
	}

	private void clear() {
		if (gallery != null) {
			gallery.setItems(List.of());
			show(null, false);
		}
	}

	private String describe() {
		if (file == null) {
			return NO_FILE;
		}
		if (file.getApplication() == null) {
			return file.getFailure() != null ? file.getFile().getName() + " can't be read: " + file.getFailure()
					: file.getNotice() == null ? "" : file.getNotice();
		}
		if (shown == null) {
			return "No icon has a design yet. Generate Icons designs one for every class and group without an icon.";
		}
		List<String> parts = new ArrayList<>();
		parts.add(shown.what() + (shown.getImage() == null ? "" : ", " + shown.getImage())
				+ (shown.getDesign().isGenerated() ? ", generated." : "."));
		ApplicationIcons.of(file.getApplication()).problems(shown.getDesign())
				.forEach(problem -> parts.add("It " + problem + "."));
		return String.join(" ", parts);
	}

	// --- what is selected

	private void show(IconHolder holder, boolean tell) {
		shown = holder;
		gallery.select(holder);
		IconDesign design = holder == null ? null : holder.getDesign();
		IconSet icons = design == null ? null : ApplicationIcons.of(file.getApplication());
		sizes.show(design == null ? null : icons.draw(design, false), design == null ? null : icons.draw(design, true));
		pane.show(design == null ? null : file.getDocument(), design, design == null ? null : holder.name(),
				design == null ? List.of() : List.copyOf(icons.colors().keySet()));
		reset.setEnabled(design != null && ApplicationIcons.canReset(design));
		if (tell) {
			note.setText(describe());
			note.getParent().layout(true, true);
		}
		selection.set(design == null ? StructuredSelection.EMPTY : new StructuredSelection(design), tell);
	}

	/** Shows the icon that something selected elsewhere has, is part of or is shown with, if any. */
	private void showIconOf(EObject object) {
		List<EObject> candidates = new ArrayList<>();
		if (object instanceof DomainElement element) {
			candidates.addAll(element.getEntries());
		} else {
			for (EObject at = object; at != null && !(at instanceof IconDesign); at = at.eContainer()) {
				if (at.eContainer() instanceof IconDesign design) {
					candidates.add(design);
				}
			}
			candidates.add(object);
		}
		for (EObject candidate : candidates) {
			for (IconGallery.Item item : gallery.getItems()) {
				IconHolder holder = (IconHolder) item.key();
				if (holder.settings() == candidate || holder.getDesign() == candidate) {
					if (!Objects.equals(holder, shown)) {
						show(holder, false);
						note.setText(describe());
						note.getParent().layout(true, true);
					}
					return;
				}
			}
		}
	}

	/** The design selected, for the editor's form and the Properties view. */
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
			// Only what has an icon can be selected, and the view decides that.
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

	// --- for tests and other parts

	/** What the view says about what it shows. */
	public String getNote() {
		return note.getText();
	}

	/** The icon selected, or {@code null}. */
	public IconHolder getIcon() {
		return shown;
	}

	/** The names of the icons in the grid. */
	public List<String> getIcons() {
		return gallery.getItems().stream().map(IconGallery.Item::label).toList();
	}

	/** Selects the icon of a setting, such as a class's entry; for a reference, that of its group or partition. */
	public void select(EObject settings, EStructuralFeature design) {
		gallery.getItems().stream().map(item -> (IconHolder) item.key())
				.filter(each -> each.settings() == settings && each.design() == design).findFirst()
				.ifPresent(holder -> show(holder, true));
	}

	/** The form of a part of the selected icon: its Shape, Figure, Badge or Margin. */
	public ObjectFormPane getForm(String part) {
		return pane.getForm(part);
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
		if (gallery.getControl().isVisible()) {
			gallery.getControl().setFocus();
		} else {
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
		if (pane != null) {
			pane.dispose();
		}
		if (images != null) {
			images.dispose();
		}
		super.dispose();
	}
}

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

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.jface.action.Action;
import org.eclipse.jface.action.IAction;
import org.eclipse.jface.util.LocalSelectionTransfer;
import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.SashForm;
import org.eclipse.swt.dnd.DND;
import org.eclipse.swt.dnd.DropTarget;
import org.eclipse.swt.dnd.DropTargetAdapter;
import org.eclipse.swt.dnd.DropTargetEvent;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.ui.IActionBars;

import com.humanfactor.emf.vernacular.app.ui.ObjectFormPane;
import com.humanfactor.emf.vernacular.icons.IconHolder;
import com.humanfactor.emf.vernacular.icons.IconSet;
import com.humanfactor.emf.vernacular.icons.IconTarget;
import com.humanfactor.emf.vernacular.icons.LibraryEntry;
import com.humanfactor.emf.vernacular.model.IconDesign;
import com.humanfactor.emf.vernacular.model.LibraryIcon;
import com.humanfactor.emf.vernacular.model.VernacularModel;
import com.humanfactor.emf.vernacular.workbench.ApplicationIcons;
import com.humanfactor.emf.vernacular.workbench.design.Application;
import com.humanfactor.emf.vernacular.workbench.design.DomainElement;

/**
 * The icons that the model file edited last has designs for, as a grid, with
 * the one selected as it looks at each size and what it is made of. It shows
 * the designs as they are in the editor, saved or not, and each change is one
 * command there. Saving the file writes the images.
 */
public class IconDesignerView extends ModelFileView {

	public static final String ID = "com.humanfactor.emf.vernacular.workbench.ui.icons";

	/** Shown while no model file has been opened. */
	public static final String NO_FILE = "Open a Vernacular model file to design its application's icons.";

	private SvgImages images;
	private IconGallery gallery;
	private IconSizes sizes;
	private IconDesignPane pane;
	private Action generate;
	private Action reset;
	private IconHolder shown;

	@Override
	Control createContent(Composite parent, IActionBars bars) {
		images = new SvgImages(parent.getDisplay());
		SashForm content = new SashForm(parent, SWT.HORIZONTAL);
		gallery = new IconGallery(content, images);
		gallery.onSelect(() -> show((IconHolder) gallery.getSelection().key(), true));
		DropTarget drop = new DropTarget(gallery.getControl(), DND.DROP_COPY | DND.DROP_DEFAULT);
		drop.setTransfer(LocalSelectionTransfer.getTransfer());
		drop.addDropListener(new LibraryDrop());
		sizes = new IconSizes(content, images);
		pane = new IconDesignPane(content, this::execute);
		content.setWeights(4, 2, 4);
		generate = action("Generate Icons",
				"Design an icon for every class and group without one, and design the generated ones again", this::generate);
		reset = action("Reset to Generated", "Give up the changes to the selected design, and generate it again",
				() -> execute(ApplicationIcons.reset(getApplication(), shown.getDesign())));
		for (IAction action : List.of(generate, reset)) {
			bars.getToolBarManager().add(action);
			bars.getMenuManager().add(action);
		}
		return content;
	}

	/** Gives the design that a library's icon is dropped on that icon. */
	private final class LibraryDrop extends DropTargetAdapter {

		@Override
		public void dragEnter(DropTargetEvent event) {
			dragOver(event);
		}

		@Override
		public void dragOperationChanged(DropTargetEvent event) {
			dragOver(event);
		}

		@Override
		public void dragOver(DropTargetEvent event) {
			event.detail = LibraryDrag.getIcon() != null && at(event) != null ? DND.DROP_COPY : DND.DROP_NONE;
			event.feedback = DND.FEEDBACK_SCROLL;
		}

		@Override
		public void drop(DropTargetEvent event) {
			LibraryEntry icon = LibraryDrag.getIcon();
			IconHolder holder = at(event);
			if (icon != null && holder != null) {
				use(icon, holder);
			}
		}

		private IconHolder at(DropTargetEvent event) {
			IconGallery.Item item = gallery.getItem(gallery.getControl().toControl(event.x, event.y));
			return item == null ? null : (IconHolder) item.key();
		}
	}

	/** Gives something that has a design an icon from a library instead. */
	public void use(LibraryEntry icon, IconHolder holder) {
		shown = holder;
		use(icon, new IconTarget(holder.what(), (VernacularModel) EcoreUtil.getRootContainer(holder.settings()), holder, null));
	}

	/** Designs what has no icon, and writes the images if there is nothing else to save. */
	private void generate() {
		execute(ApplicationIcons.generate(getApplication()));
		if (!getFile().getDocument().isDirty()) {
			getFile().writeIcons();
		}
	}

	@Override
	void show(Application application) {
		generate.setEnabled(application != null);
		if (application == null) {
			gallery.setItems(List.of());
			show(null, false);
			return;
		}
		IconSet icons = ApplicationIcons.of(application);
		List<IconHolder> designed = icons.designed();
		IconHolder still = find(designed, shown);
		gallery.setItems(designed.stream().map(holder -> new IconGallery.Item(holder, holder.name(), holder.what(),
				lazily(icons, holder))).toList());
		show(still != null || designed.isEmpty() ? still : designed.getFirst(), false);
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

	@Override
	String getNoFileNote() {
		return NO_FILE;
	}

	@Override
	String describe(Application application) {
		if (shown == null) {
			return "No icon has a design yet. Generate Icons designs one for every class and group without an icon.";
		}
		List<String> parts = new ArrayList<>();
		parts.add(shown.what() + (shown.getImage() == null ? "" : ", " + shown.getImage())
				+ (shown.getDesign().isGenerated() ? ", generated." : "."));
		LibraryIcon library = shown.getDesign().getLibrary();
		if (library != null) {
			parts.add("From a library: " + library.getPath() + ".");
			parts.add(library.getLicense() == null ? "Nobody has said its license." : "License: " + library.getLicense() + ".");
		}
		IconSet icons = ApplicationIcons.of(application);
		icons.problems(shown.getDesign()).forEach(problem -> parts.add("It " + problem + "."));
		icons.findLookalikes().stream().filter(problem -> problem.object() == shown.getDesign())
				.forEach(problem -> parts.add(problem.message() + "."));
		return String.join(" ", parts);
	}

	// --- what is selected

	private void show(IconHolder holder, boolean tell) {
		shown = holder;
		gallery.select(holder);
		IconDesign design = holder == null ? null : holder.getDesign();
		IconSet icons = design == null ? null : ApplicationIcons.of(getApplication());
		sizes.show(design == null ? null : icons.draw(design, false), design == null ? null : icons.draw(design, true));
		pane.show(design == null ? null : getFile().getDocument(), design, design == null ? null : holder.name(),
				design == null ? List.of() : List.copyOf(icons.colors().keySet()));
		reset.setEnabled(design != null && ApplicationIcons.canReset(design));
		if (tell) {
			updateNote();
		}
		select(design, tell);
	}

	/** Shows the icon that the object has, is part of or is shown with, if any. */
	@Override
	void selectedElsewhere(EObject object) {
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
						updateNote();
					}
					return;
				}
			}
		}
	}

	// --- for tests and other parts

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
	public void dispose() {
		super.dispose();
		if (pane != null) {
			pane.dispose();
			images.dispose();
		}
	}
}

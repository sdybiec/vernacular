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
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Supplier;

import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.common.command.CompoundCommand;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.edit.command.AddCommand;
import org.eclipse.emf.edit.command.RemoveCommand;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.jface.layout.GridDataFactory;
import org.eclipse.jface.layout.GridLayoutFactory;
import org.eclipse.jface.window.Window;
import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.CTabFolder;
import org.eclipse.swt.custom.CTabItem;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Combo;
import org.eclipse.swt.widgets.Composite;

import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.app.ui.ObjectFormPane;
import com.humanfactor.emf.vernacular.edit.ui.ControlNames;
import com.humanfactor.emf.vernacular.icons.IconHolder;
import com.humanfactor.emf.vernacular.model.BadgeDesign;
import com.humanfactor.emf.vernacular.model.FigureDesign;
import com.humanfactor.emf.vernacular.model.IconDesign;
import com.humanfactor.emf.vernacular.model.ShapeDesign;
import com.humanfactor.emf.vernacular.model.VernacularFactory;
import com.humanfactor.emf.vernacular.model.VernacularPackage;

/** What an icon design is made of, on a tab each: its shape, its figure, its badges, and the space around them. */
final class IconDesignPane {

	private static final VernacularPackage P = VernacularPackage.eINSTANCE;
	private static final String LIBRARY = "Library";
	private static final String GRAY = "#808080";
	private static final String FIRST_BADGE = "fontawesome/star";

	private final CTabFolder folder;
	private final Consumer<Command> execute;
	private final List<Part> parts;
	private ModelDocument document;
	private IconDesign design;
	private boolean fromLibrary;
	private String name = "";
	private List<String> colors = List.of();

	/** @param execute runs a command on the document shown */
	IconDesignPane(Composite parent, Consumer<Command> execute) {
		this.execute = execute;
		folder = new CTabFolder(parent, SWT.BOTTOM | SWT.FLAT);
		Part shape = new Part("Shape", P.getIconDesign_Shape(), null, this::newShape);
		Part figure = new Part("Figure", P.getIconDesign_Figure(), P.getFigureDesign_Figure(), this::newFigure);
		Part badges = new Part("Badge", P.getIconDesign_Badges(), P.getBadgeDesign_Figure(), this::newBadge);
		parts = List.of(shape, figure, badges, new Part("Margin", null, null, null),
				new Part(LIBRARY, P.getIconDesign_Library(), null, null));
		folder.setSelection(0);
	}

	/**
	 * Shows a design, or nothing for {@code null}.
	 *
	 * @param name   the icon's name, whose first letter a new figure shows
	 * @param colors the palette's names, the first of which a new shape has
	 */
	void show(ModelDocument newDocument, IconDesign newDesign, String newName, List<String> newColors) {
		document = newDocument;
		design = newDesign;
		name = newName == null ? "" : newName;
		colors = newColors;
		parts.forEach(Part::update);
		boolean library = design != null && design.getLibrary() != null;
		if (library != fromLibrary) {
			fromLibrary = library;
			folder.setSelection(library ? parts.size() - 1 : 0);
		}
	}

	/** Has a drawing made here in place of a library's icon, with an image of its own. */
	private void drawInstead() {
		IconHolder holder = IconHolder.of(design);
		IconDesign drawn = VernacularFactory.eINSTANCE.createIconDesign();
		drawn.setShape(newShape());
		drawn.setFigure(newFigure());
		CompoundCommand command = new CompoundCommand("Draw Instead");
		command.append(SetCommand.create(document.getEditingDomain(), holder.settings(), holder.image(), SetCommand.UNSET_VALUE));
		command.append(SetCommand.create(document.getEditingDomain(), holder.settings(), holder.design(), drawn));
		execute.accept(command);
	}

	private ShapeDesign newShape() {
		ShapeDesign shape = VernacularFactory.eINSTANCE.createShapeDesign();
		shape.setFill(colors.isEmpty() ? GRAY : colors.getFirst());
		return shape;
	}

	private FigureDesign newFigure() {
		FigureDesign figure = VernacularFactory.eINSTANCE.createFigureDesign();
		String letter = name.replaceAll("[^A-Za-z0-9]", "");
		figure.setText(letter.isEmpty() ? "A" : letter.substring(0, 1).toUpperCase(Locale.ROOT));
		return figure;
	}

	private EObject newBadge() {
		BadgeDesign badge = VernacularFactory.eINSTANCE.createBadgeDesign();
		badge.setFigure(FIRST_BADGE);
		badge.setColor(colors.isEmpty() ? GRAY : colors.getLast());
		return badge;
	}

	/** The form of a part, such as {@code Shape}. */
	ObjectFormPane getForm(String title) {
		return parts.stream().filter(part -> part.title.equals(title)).findFirst().orElseThrow().form;
	}

	void dispose() {
		parts.forEach(part -> part.form.dispose());
	}

	/** A tab with the form of one part of the design, and buttons to add, remove and choose it. */
	final class Part {

		private final String title;
		private final EReference reference;
		private final EStructuralFeature picture;
		private final Combo several;
		private final Button add;
		private final Button remove;
		private final Button choose;
		private final ObjectFormPane form;
		private int index;

		/**
		 * @param reference the design's reference to the part, or {@code null} for the design itself
		 * @param picture   the part's feature that names a picture, or {@code null}
		 */
		Part(String title, EReference reference, EStructuralFeature picture, Supplier<EObject> create) {
			this.title = title;
			this.reference = reference;
			this.picture = picture;
			Composite area = new Composite(folder, SWT.NONE);
			GridLayoutFactory.fillDefaults().applyTo(area);
			CTabItem item = new CTabItem(folder, SWT.NONE);
			item.setText(reference != null && reference.isMany() ? title + "s" : title);
			item.setControl(area);
			if (reference == null) {
				several = null;
				add = remove = choose = null;
			} else {
				Composite buttons = new Composite(area, SWT.NONE);
				GridDataFactory.fillDefaults().grab(true, false).applyTo(buttons);
				several = reference.isMany() ? new Combo(buttons, SWT.READ_ONLY | SWT.DROP_DOWN) : null;
				if (several != null) {
					ControlNames.set(several, "Badge");
					several.setToolTipText("The badge shown below");
					several.addListener(SWT.Selection, e -> {
						index = several.getSelectionIndex();
						update();
					});
				}
				add = create == null ? null : button(buttons, "Add " + title, () -> {
					index = parts().size();
					EObject part = create.get();
					execute.accept(reference.isMany() ? AddCommand.create(domain(), design, reference, part)
							: SetCommand.create(domain(), design, reference, part));
				});
				remove = create == null ? button(buttons, "Draw Instead", IconDesignPane.this::drawInstead)
						: button(buttons, "Remove " + title, () -> execute
						.accept(reference.isMany() ? RemoveCommand.create(domain(), design, reference, shown())
								: SetCommand.create(domain(), design, reference, SetCommand.UNSET_VALUE)));
				choose = picture == null ? null : button(buttons, "Choose Picture...", this::choosePicture);
				GridLayoutFactory.swtDefaults().margins(5, 3).numColumns(buttons.getChildren().length).applyTo(buttons);
			}
			form = new ObjectFormPane(area) {
				@Override
				protected String getNothingShown() {
					return design == null ? ""
							: title.equals(LIBRARY) ? "The icon isn't from a library. The Icon Library view has icons to use instead."
							: design.getLibrary() != null ? "The icon is from a library." : "The design has no " + title.toLowerCase(Locale.ROOT) + ".";
				}
			};
			GridDataFactory.fillDefaults().grab(true, true).applyTo(form.getControl());
		}

		private Button button(Composite parent, String text, Runnable run) {
			Button button = new Button(parent, SWT.PUSH);
			button.setText(text);
			button.addListener(SWT.Selection, e -> run.run());
			return button;
		}

		private EditingDomain domain() {
			return document.getEditingDomain();
		}

		private List<EObject> parts() {
			List<EObject> found = new ArrayList<>();
			if (design != null && reference == null) {
				found.add(design);
			} else if (design != null && reference.isMany()) {
				((List<?>) design.eGet(reference)).forEach(each -> found.add((EObject) each));
			} else if (design != null && design.eGet(reference) != null) {
				found.add((EObject) design.eGet(reference));
			}
			return found;
		}

		private EObject shown() {
			List<EObject> all = parts();
			return all.isEmpty() ? null : all.get(Math.max(0, Math.min(index, all.size() - 1)));
		}

		private void update() {
			List<EObject> all = parts();
			index = Math.max(0, Math.min(index, all.size() - 1));
			if (several != null) {
				String[] names = new String[all.size()];
				for (int i = 0; i < names.length; i++) {
					names[i] = (i + 1) + ": " + ((BadgeDesign) all.get(i)).getFigure();
				}
				if (!Arrays.equals(names, several.getItems())) {
					several.setItems(names);
				}
				several.select(index);
				several.setEnabled(names.length > 1);
				several.getParent().layout(true, true);
			}
			if (add != null) {
				add.setEnabled(design != null && design.getLibrary() == null && (all.isEmpty() || reference.isMany()));
			}
			if (remove != null) {
				remove.setEnabled(!all.isEmpty());
			}
			if (choose != null) {
				choose.setEnabled(!all.isEmpty());
			}
			form.show(document, shown());
		}

		/** Shows a picture in place of the one, or the letters, that there are. */
		private void choosePicture() {
			EObject part = shown();
			PictureDialog dialog = new PictureDialog(folder.getShell(), (String) part.eGet(picture));
			String chosen = dialog.open() == Window.OK ? dialog.getPicture() : null;
			if (chosen == null || part != shown()) {
				return;
			}
			CompoundCommand command = new CompoundCommand("Choose Picture");
			command.append(SetCommand.create(domain(), part, picture, chosen));
			if (part instanceof FigureDesign figure && figure.getText() != null) {
				command.append(SetCommand.create(domain(), part, P.getFigureDesign_Text(), SetCommand.UNSET_VALUE));
			}
			execute.accept(command);
		}
	}
}

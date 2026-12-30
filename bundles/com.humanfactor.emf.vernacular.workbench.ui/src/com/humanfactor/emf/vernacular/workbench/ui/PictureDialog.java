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

import java.util.List;
import java.util.Locale;

import org.eclipse.jface.dialogs.Dialog;
import org.eclipse.jface.dialogs.IDialogConstants;
import org.eclipse.jface.layout.GridDataFactory;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Text;

import com.humanfactor.emf.vernacular.edit.ui.ControlNames;
import com.humanfactor.emf.vernacular.edit.ui.properties.ValueCellEditors;
import com.humanfactor.emf.vernacular.icons.IconSet;
import com.humanfactor.emf.vernacular.model.FigureDesign;
import com.humanfactor.emf.vernacular.model.IconDesign;
import com.humanfactor.emf.vernacular.model.VernacularFactory;
import com.humanfactor.emf.vernacular.workbench.ModelFileValueEditors;

/** Chooses one of the pictures that icon designs can show, by its looks or its name. */
final class PictureDialog extends Dialog {

	private static final IconSet NO_FILES = new IconSet(List.of(), List.of());

	private String picture;
	private Text filter;
	private IconGallery gallery;

	/** @param picture the picture chosen now, or {@code null} */
	PictureDialog(Shell shell, String picture) {
		super(shell);
		this.picture = picture;
	}

	/** The picture chosen, such as {@code fontawesome/book}, or {@code null}. */
	String getPicture() {
		return picture;
	}

	@Override
	protected void configureShell(Shell shell) {
		super.configureShell(shell);
		shell.setText("Choose Picture");
	}

	@Override
	protected boolean isResizable() {
		return true;
	}

	@Override
	protected Control createDialogArea(Composite parent) {
		Composite area = (Composite) super.createDialogArea(parent);
		filter = new Text(area, SWT.SEARCH | SWT.ICON_SEARCH | SWT.ICON_CANCEL | SWT.BORDER);
		ControlNames.set(filter, "Search");
		filter.setMessage("Type part of a name");
		GridDataFactory.fillDefaults().grab(true, false).applyTo(filter);
		SvgImages images = new SvgImages(parent.getDisplay());
		gallery = new IconGallery(area, images);
		GridDataFactory.fillDefaults().grab(true, true).hint(720, 380).applyTo(gallery.getControl());
		gallery.getControl().addListener(SWT.Dispose, e -> images.dispose());
		filter.addListener(SWT.Modify, e -> show());
		filter.addListener(SWT.KeyDown, e -> {
			if (e.keyCode == SWT.ARROW_DOWN) {
				gallery.getControl().setFocus();
				e.doit = false;
			}
		});
		gallery.onSelect(() -> {
			picture = (String) gallery.getSelection().key();
			updateOk();
		});
		gallery.onOpen(this::okPressed);
		return area;
	}

	@Override
	protected Control createContents(Composite parent) {
		Control contents = super.createContents(parent);
		show();
		filter.setFocus();
		return contents;
	}

	/** Shows the pictures with the text in their names; the one chosen stays chosen while it shows. */
	private void show() {
		String text = filter.getText().strip().toLowerCase(Locale.ROOT);
		gallery.setItems(ModelFileValueEditors.pictures().stream().filter(name -> name.contains(text))
				.map(name -> new IconGallery.Item(name, name.substring(name.indexOf('/') + 1), name,
						() -> drawing(name, ValueCellEditors.toHex(gallery.getControl().getForeground().getRGB()))))
				.toList());
		gallery.select(picture);
		updateOk();
	}

	private void updateOk() {
		Button ok = getButton(IDialogConstants.OK_ID);
		if (ok != null) {
			ok.setEnabled(gallery.getSelection() != null);
		}
	}

	private static String drawing(String name, String color) {
		IconDesign design = VernacularFactory.eINSTANCE.createIconDesign();
		FigureDesign figure = VernacularFactory.eINSTANCE.createFigureDesign();
		figure.setFigure(name);
		figure.setColor(color);
		figure.setScale(1.5);
		design.setMargin(0);
		design.setFigure(figure);
		return NO_FILES.draw(design, false);
	}
}

/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit.ui;

import java.util.Arrays;

import org.eclipse.emf.common.notify.AdapterFactory;
import org.eclipse.emf.edit.ui.provider.AdapterFactoryLabelProvider;
import org.eclipse.emf.edit.ui.provider.DelegatingStyledCellLabelProvider;
import org.eclipse.jface.viewers.ColumnViewer;
import org.eclipse.jface.viewers.ColumnViewerToolTipSupport;
import org.eclipse.jface.viewers.StyledString;
import org.eclipse.jface.viewers.ViewerCell;
import org.eclipse.swt.custom.StyleRange;
import org.eclipse.swt.graphics.Color;
import com.humanfactor.emf.vernacular.edit.IItemToolTipProvider;

/**
 * Labels for a viewer of model objects: styled text, images, fonts and
 * colors from the item providers, and tooltips from
 * {@link IItemToolTipProvider}. Use {@link #install} to set it on a viewer with
 * tooltips turned on.
 * <p>
 * It is also an {@link org.eclipse.jface.viewers.ILabelProvider}, so code that
 * wants plain text can call {@link #getText(Object)}.
 */
public class ModelLabelProvider extends DelegatingStyledCellLabelProvider {

	private final AdapterFactory adapterFactory;
	private final AdapterFactoryLabelProvider.StyledLabelProvider labels;

	public ModelLabelProvider(AdapterFactory adapterFactory, ColumnViewer viewer) {
		this(adapterFactory, new ModelStyledLabelProvider(adapterFactory, viewer));
		ModelColors.followIn(viewer);
	}

	private ModelLabelProvider(AdapterFactory adapterFactory, AdapterFactoryLabelProvider.StyledLabelProvider labels) {
		super(labels);
		this.adapterFactory = adapterFactory;
		this.labels = labels;
	}

	/**
	 * Sets a new model label provider on a viewer, with tooltips turned on.
	 *
	 * @return the label provider
	 */
	public static ModelLabelProvider install(ColumnViewer viewer, AdapterFactory adapterFactory) {
		ModelLabelProvider provider = new ModelLabelProvider(adapterFactory, viewer);
		ColumnViewerToolTipSupport.enableFor(viewer);
		viewer.setLabelProvider(provider);
		return provider;
	}

	/** The plain label provider underneath, for code that needs EMF's own type. */
	public AdapterFactoryLabelProvider getAdapterFactoryLabelProvider() {
		return labels;
	}

	/**
	 * Sets only the colors that changed. Where a tree has thousands of rows open
	 * below the one updated, GTK may measure all of them for each color set, even
	 * one that the row has already.
	 */
	@Override
	public void update(ViewerCell cell) {
		Object element = cell.getElement();
		StyledString label = getStyledText(element);
		StyleRange[] styles = isOwnerDrawEnabled() ? label.getStyleRanges() : null;
		if (!Arrays.equals(cell.getStyleRanges(), styles)) {
			cell.setStyleRanges(styles);
			if (cell.getText().equals(label.getString())) {
				cell.setText(""); // so that setting the text draws it with its new styles
			}
		}
		cell.setText(label.getString());
		cell.setImage(getImage(element));
		cell.setFont(getFont(element));
		Color foreground = getForeground(element);
		if (!isShown(foreground, cell.getForeground(), cell.getControl().getForeground())) {
			cell.setForeground(foreground);
		}
		Color background = getBackground(element);
		if (!isShown(background, cell.getBackground(), cell.getControl().getBackground())) {
			cell.setBackground(background);
		}
	}

	/** Whether a row has a color already, {@code null} meaning its viewer's own. */
	private static boolean isShown(Color color, Color shown, Color usual) {
		return (color != null ? color : usual).equals(shown);
	}

	@Override
	public String getToolTipText(Object element) {
		Object provider = adapterFactory.adapt(element, IItemToolTipProvider.class);
		return provider instanceof IItemToolTipProvider tooltips ? tooltips.getToolTipText(element) : null;
	}
}

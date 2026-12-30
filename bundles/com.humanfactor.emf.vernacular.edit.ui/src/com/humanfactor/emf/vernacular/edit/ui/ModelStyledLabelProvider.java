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

import org.eclipse.emf.common.notify.AdapterFactory;
import org.eclipse.emf.edit.provider.StyledString.Fragment;
import org.eclipse.emf.edit.provider.StyledString.Style;
import org.eclipse.emf.edit.ui.provider.AdapterFactoryLabelProvider;
import org.eclipse.jface.viewers.StyledString;
import org.eclipse.jface.viewers.StyledString.Styler;
import org.eclipse.jface.viewers.Viewer;
import org.eclipse.swt.graphics.Image;

/**
 * EMF's styled labels in {@link ModelColors}, which can be read in light and dark
 * themes, with {@link ModelImages}, which are sharp on every display.
 */
public class ModelStyledLabelProvider extends AdapterFactoryLabelProvider.StyledLabelProvider {

	public ModelStyledLabelProvider(AdapterFactory adapterFactory, Viewer viewer) {
		super(adapterFactory, viewer);
	}

	@Override
	protected Image getImageFromObject(Object object) {
		return ModelImages.image(object);
	}

	@Override
	protected StyledString toJFaceStyledString(org.eclipse.emf.edit.provider.StyledString styledString) {
		StyledString result = new StyledString();
		for (Fragment fragment : styledString) {
			Style style = fragment.getStyle();
			String string = fragment.getString();
			if (string != null) {
				result.append(string, style == Style.NO_STYLE ? null : stylerOf(style));
			}
		}
		return result;
	}

	private Styler stylerOf(Style style) {
		return style == Style.QUALIFIER_STYLER ? ModelColors.QUALIFIER_STYLER
				: style == Style.COUNTER_STYLER ? ModelColors.COUNTER_STYLER
						: style == Style.DECORATIONS_STYLER ? ModelColors.DECORATIONS_STYLER : createStyler(style);
	}
}

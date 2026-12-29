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

import org.eclipse.core.runtime.IConfigurationElement;
import org.eclipse.core.runtime.IExecutableExtension;
import org.eclipse.jface.resource.StringConverter;
import org.eclipse.swt.graphics.RGB;
import org.eclipse.swt.widgets.Display;
import org.eclipse.ui.themes.IColorFactory;

/**
 * A color's value where no theme sets it, as in an application without Eclipse's
 * themes: the first of two values, such as {@code 0,0,0;255,255,255}, or the
 * second when the system is dark.
 */
public final class ThemeColorFactory implements IColorFactory, IExecutableExtension {

	private String[] values;

	@Override
	public void setInitializationData(IConfigurationElement config, String propertyName, Object data) {
		values = String.valueOf(data).split(";");
	}

	@Override
	public RGB createColor() {
		return StringConverter.asRGB(values[Display.isSystemDarkTheme() ? 1 : 0]);
	}
}

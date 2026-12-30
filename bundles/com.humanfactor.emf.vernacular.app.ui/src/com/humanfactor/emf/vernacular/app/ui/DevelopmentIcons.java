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

import java.util.List;

import org.eclipse.emf.ecore.EPackage;

import com.humanfactor.emf.vernacular.icons.DrawnIcons;
import com.humanfactor.emf.vernacular.model.VernacularModel;

/**
 * Draws the icons of a running application from their designs while it is being
 * developed. Only this class uses the icon generator, which an installed
 * application doesn't have.
 */
final class DevelopmentIcons implements AutoCloseable {

	private final DrawnIcons drawn = new DrawnIcons();

	private DevelopmentIcons() {
	}

	/** The icons to draw, or {@code null} if the icon generator isn't there. */
	static DevelopmentIcons ifAvailable() {
		try {
			return new DevelopmentIcons();
		} catch (NoClassDefFoundError e) {
			return null;
		}
	}

	void showIn(EPackage ePackage, List<VernacularModel> files) {
		drawn.showIn(ePackage, files);
	}

	@Override
	public void close() {
		drawn.close();
	}
}

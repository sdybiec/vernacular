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

import java.util.function.Consumer;

import org.eclipse.emf.ecore.EPackage;
import org.eclipse.swt.widgets.Control;

import com.humanfactor.emf.vernacular.edit.file.VernacularFiles;

/**
 * Runs something in a view when Vernacular model files are loaded again or
 * removed while it is open, such as making its columns afresh: once for
 * changes close together, on the display thread, until the view's control is
 * disposed of. Labels, icons and trees shown through a
 * {@link com.humanfactor.emf.vernacular.edit.PresentationAdapterFactory} need no follower: they refresh
 * by themselves.
 */
public final class FilesFollower {

	private final Control control;
	private final Runnable change;
	private volatile boolean pending;

	private FilesFollower(Control control, Runnable change) {
		this.control = control;
		this.change = change;
	}

	/** Runs {@code change} after files change, while the control exists. */
	public static void follow(Control control, Runnable change) {
		FilesFollower follower = new FilesFollower(control, change);
		Consumer<EPackage> listener = ePackage -> follower.schedule();
		VernacularFiles.addListener(listener);
		control.addDisposeListener(e -> VernacularFiles.removeListener(listener));
	}

	private void schedule() {
		if (pending || control.isDisposed()) {
			return;
		}
		pending = true;
		control.getDisplay().asyncExec(() -> {
			pending = false;
			if (!control.isDisposed()) {
				change.run();
			}
		});
	}
}

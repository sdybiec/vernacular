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
import java.util.function.Predicate;
import java.util.function.Supplier;

import org.eclipse.emf.ecore.EPackage;
import org.eclipse.swt.widgets.Control;

import com.humanfactor.emf.vernacular.edit.file.VernacularFiles;
import com.humanfactor.emf.vernacular.expression.path.ModelPackages;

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

	/** Runs {@code change} after any package's files change, while the control exists. */
	public static void follow(Control control, Runnable change) {
		follow(control, ePackage -> true, change);
	}

	/**
	 * Runs {@code change} after the files of a model change, while the control
	 * exists. Other models' files, such as those of an application being designed
	 * in the IDE, leave the view alone.
	 *
	 * @param shown a package of the model the view shows now, or {@code null}
	 *              while it shows none
	 */
	public static void follow(Control control, Supplier<EPackage> shown, Runnable change) {
		follow(control, changed -> {
			EPackage now = shown.get();
			return now != null && ModelPackages.areRelated(now, changed);
		}, change);
	}

	private static void follow(Control control, Predicate<EPackage> concerns, Runnable change) {
		FilesFollower follower = new FilesFollower(control, change);
		Consumer<EPackage> listener = ePackage -> {
			if (concerns.test(ePackage)) {
				follower.schedule();
			}
		};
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

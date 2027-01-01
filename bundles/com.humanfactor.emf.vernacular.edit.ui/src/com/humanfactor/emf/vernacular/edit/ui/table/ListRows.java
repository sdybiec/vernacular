/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit.ui.table;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.eclipse.emf.common.notify.Notification;
import org.eclipse.emf.common.notify.impl.AdapterImpl;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;

import com.humanfactor.emf.vernacular.edit.DisplayNames;
import com.humanfactor.emf.vernacular.edit.ui.ControlNames;
import com.humanfactor.emf.vernacular.edit.ui.messages.Messages;
import com.humanfactor.emf.vernacular.expression.dependency.Dependencies;
import com.humanfactor.emf.vernacular.expression.path.ModelPath;

/**
 * What {@link ModelTable} and {@link ModelGrid} share: following one list of a
 * model, its objects, and what their columns' paths reach.
 */
final class ListRows {

	/** What a table does when the model changes. */
	interface Changes {
		/** Objects were added to the list, removed from it or moved in it. */
		void rowsChanged();

		/** Something a row shows changed. */
		void rowChanged(EObject row);
	}

	private final Changes changes;
	private List<ModelPath> columnPaths;
	private final Set<EObject> watched = new HashSet<>();
	private final Dependencies dependencies = new Dependencies();
	private final Map<EObject, Dependencies.Watch> pathWatches = new HashMap<>();
	private EObject owner;
	private EReference reference;

	private final AdapterImpl ownerListener = new AdapterImpl() {
		@Override
		public void notifyChanged(Notification notification) {
			if (notification.getFeature() == reference && !notification.isTouch()) {
				watchRows();
				changes.rowsChanged();
			}
		}
	};

	private final AdapterImpl rowListener = new AdapterImpl() {
		@Override
		public void notifyChanged(Notification notification) {
			if (!notification.isTouch() && notification.getNotifier() instanceof EObject row) {
				changes.rowChanged(row);
			}
		}
	};

	ListRows(List<Column> columns, Changes changes) {
		this.changes = changes;
		this.columnPaths = paths(columns);
	}

	/**
	 * Shows a change in a control: at once, or soon if the change comes on
	 * another thread than the display's, as another user's can.
	 */
	static void show(Control control, Runnable change) {
		if (control.isDisposed()) {
			return;
		}
		Display display = control.getDisplay();
		if (display.getThread() == Thread.currentThread()) {
			change.run();
			return;
		}
		display.asyncExec(() -> {
			if (!control.isDisposed()) {
				change.run();
			}
		});
	}

	private static List<ModelPath> paths(List<Column> columns) {
		return columns.stream().flatMap(c -> c.getPaths().stream()).distinct().toList();
	}

	/** Follows what other columns' paths reach from now on. */
	void setColumns(List<Column> columns) {
		columnPaths = paths(columns);
		setInput(owner, reference);
	}

	/**
	 * Follows an owner's list, or nothing if the owner is {@code null}.
	 *
	 * @throws IllegalArgumentException if the reference is not a list of the owner
	 */
	void setInput(EObject owner, EReference reference) {
		if (owner != null && (!reference.isMany() || !owner.eClass().getEAllReferences().contains(reference))) {
			throw new IllegalArgumentException(reference.getName() + " is not a list of " + owner.eClass().getName());
		}
		unwatch();
		this.owner = owner;
		this.reference = owner == null ? null : reference;
		if (owner != null) {
			owner.eAdapters().add(ownerListener);
		}
		watchRows();
	}

	EObject getOwner() {
		return owner;
	}

	EReference getReference() {
		return reference;
	}

	/** What screen readers call the table: the list's name. */
	String getName() {
		return reference == null ? Messages.ListRows_table : DisplayNames.name(reference);
	}

	/** What the viewer shows: the list, or nothing. */
	Object getViewerInput() {
		return owner == null ? List.of() : owner.eGet(reference);
	}

	/** Stops following the model. */
	void dispose() {
		unwatch();
	}

	private void watchRows() {
		Set<EObject> rows = new HashSet<>();
		if (owner != null) {
			for (Object row : (Collection<?>) owner.eGet(reference)) {
				rows.add((EObject) row);
			}
		}
		for (EObject gone : new ArrayList<>(watched)) {
			if (!rows.contains(gone)) {
				gone.eAdapters().remove(rowListener);
				watched.remove(gone);
				Dependencies.Watch watch = pathWatches.remove(gone);
				if (watch != null) {
					watch.stop();
				}
			}
		}
		for (EObject row : rows) {
			if (watched.add(row)) {
				row.eAdapters().add(rowListener);
				watchPaths(row);
			}
		}
	}

	/** Refreshes a row when anything its columns' paths reach changes. */
	private void watchPaths(EObject row) {
		List<ModelPath> paths = columnPaths.stream().filter(path -> startsFrom(path, row.eClass())).toList();
		if (!paths.isEmpty()) {
			pathWatches.put(row, dependencies.watch(row, paths, () -> changes.rowChanged(row)));
		}
	}

	/** Whether a path's first step applies to objects of a class. */
	private static boolean startsFrom(ModelPath path, EClass eClass) {
		return !(path.steps().get(0) instanceof ModelPath.FeatureStep first)
				|| eClass.getEAllStructuralFeatures().contains(first.feature());
	}

	private void unwatch() {
		if (owner != null) {
			owner.eAdapters().remove(ownerListener);
		}
		for (EObject row : watched) {
			row.eAdapters().remove(rowListener);
		}
		watched.clear();
		pathWatches.values().forEach(Dependencies.Watch::stop);
		pathWatches.clear();
	}
}

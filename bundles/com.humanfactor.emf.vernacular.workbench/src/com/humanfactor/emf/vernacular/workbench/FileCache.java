/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.workbench;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

import org.eclipse.emf.common.notify.Adapter;
import org.eclipse.emf.common.notify.Notification;
import org.eclipse.emf.common.notify.Notifier;
import org.eclipse.emf.ecore.util.EContentAdapter;

import com.humanfactor.emf.vernacular.model.VernacularModel;

/**
 * What has been computed from a whole file, kept until anything in the file
 * changes. A derived value is computed each time it is asked for, and every
 * design-time object asks for these.
 */
final class FileCache extends EContentAdapter {

	private final Map<Class<?>, Object> values = new HashMap<>();

	/** The value of a type computed from a file as it is now. */
	static <T> T get(VernacularModel file, Class<T> type, Function<VernacularModel, T> compute) {
		FileCache cache = null;
		for (Adapter adapter : file.eAdapters()) {
			if (adapter instanceof FileCache found) {
				cache = found;
			}
		}
		if (cache == null) {
			cache = new FileCache();
			cache.addAdapter(file);
		}
		Object value = cache.values.get(type);
		if (value == null) {
			value = compute.apply(file);
			cache.values.put(type, value);
		}
		return type.cast(value);
	}

	/** Goes before the adapters that ask for a value when they are told of a change. */
	@Override
	protected void addAdapter(Notifier notifier) {
		if (!notifier.eAdapters().contains(this)) {
			notifier.eAdapters().add(0, this);
		}
	}

	@Override
	public void notifyChanged(Notification notification) {
		super.notifyChanged(notification);
		if (!notification.isTouch()) {
			values.clear();
		}
	}
}

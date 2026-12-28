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

import java.time.LocalDate;
import java.util.function.Supplier;

import org.eclipse.swt.widgets.Display;

/**
 * Does something when the day changes, for values that depend on it, such as
 * whether a loan is overdue. It looks at the date every minute, as a timer set for midnight would
 * be late on a computer that slept meanwhile.
 */
public final class DayWatch implements Runnable {

	private static final int INTERVAL = 60_000;

	private final Display display;
	private final Runnable changed;
	private final Supplier<LocalDate> today;
	private final int interval;
	private LocalDate day;
	private boolean stopped;

	private DayWatch(Display display, Supplier<LocalDate> today, int interval, Runnable changed) {
		this.display = display;
		this.today = today;
		this.interval = interval;
		this.changed = changed;
		day = today.get();
	}

	/** Starts watching, on the display's thread. */
	public static DayWatch start(Display display, Runnable changed) {
		return start(display, LocalDate::now, INTERVAL, changed);
	}

	/** Starts watching a calendar, which it looks at every so many milliseconds. */
	public static DayWatch start(Display display, Supplier<LocalDate> today, int interval, Runnable changed) {
		DayWatch watch = new DayWatch(display, today, interval, changed);
		display.timerExec(interval, watch);
		return watch;
	}

	/** Stops watching. */
	public void stop() {
		stopped = true;
		if (!display.isDisposed()) {
			display.timerExec(-1, this);
		}
	}

	@Override
	public void run() {
		if (stopped) {
			return;
		}
		// First, so a failure doesn't end the watching.
		display.timerExec(interval, this);
		LocalDate now = today.get();
		if (!now.equals(day)) {
			day = now;
			changed.run();
		}
	}
}

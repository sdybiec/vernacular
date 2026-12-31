/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.report;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

/**
 * The last things done in the application, for a problem report. Safe to use
 * from any thread.
 */
public final class RecentActions {

	/** How many actions are kept. */
	public static final int MOST = 50;

	/** Something done, and when. */
	public record Action(Instant time, String what) {
	}

	private final Deque<Action> actions = new ArrayDeque<>();
	private final Clock clock;
	private volatile Runnable listener;

	public RecentActions() {
		this(Clock.systemDefaultZone());
	}

	/** For tests: with a clock of their own. */
	public RecentActions(Clock clock) {
		this.clock = clock;
	}

	/** Notes something that was done. Leave out names and values from the model. */
	public void add(String what) {
		synchronized (this) {
			if (actions.size() == MOST) {
				actions.removeFirst();
			}
			actions.addLast(new Action(clock.instant(), what));
		}
		Runnable told = listener;
		if (told != null) {
			told.run();
		}
	}

	/** Runs something quick after each new one, on its thread; {@code null} for nothing. */
	void setListener(Runnable listener) {
		this.listener = listener;
	}

	/** The last actions, oldest first. */
	public synchronized List<Action> getActions() {
		return List.copyOf(actions);
	}
}

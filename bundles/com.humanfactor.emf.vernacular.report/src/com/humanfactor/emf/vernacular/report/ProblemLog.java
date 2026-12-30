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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.UnaryOperator;

import org.eclipse.core.runtime.IStatus;

/**
 * The errors of this session, one {@link Problem} for each fingerprint. When
 * there are more than {@link #MOST}, the one that happened longest ago goes.
 * Safe to use from any thread.
 */
public final class ProblemLog {

	/** How many different errors are kept. */
	public static final int MOST = 20;

	/** By fingerprint; the one that happened last is last. */
	private final Map<String, Problem> problems = new LinkedHashMap<>();
	private final Clock clock;

	public ProblemLog() {
		this(Clock.systemDefaultZone());
	}

	/** For tests: with a clock of their own. */
	public ProblemLog(Clock clock) {
		this.clock = clock;
	}

	/**
	 * Notes a status if it is an error.
	 *
	 * @return the problem it is, or {@code null} if it isn't an error
	 */
	public Problem add(IStatus status) {
		if (status.getSeverity() != IStatus.ERROR) {
			return null;
		}
		Instant now = clock.instant();
		Problem problem = Problem.of(status, now);
		synchronized (this) {
			Problem before = problems.remove(problem.fingerprint());
			if (before != null) {
				problem = before.again(now);
			} else if (problems.size() == MOST) {
				problems.remove(problems.keySet().iterator().next());
			}
			problems.put(problem.fingerprint(), problem);
			return problem;
		}
	}

	/** Masks private values in the problems so far, such as when the model that has them closes. */
	public synchronized void mask(UnaryOperator<String> mask) {
		problems.replaceAll((fingerprint, problem) -> problem.masked(mask));
	}

	/** The problems; the one that happened last is last. */
	public synchronized List<Problem> getProblems() {
		return List.copyOf(problems.values());
	}
}

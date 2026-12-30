/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.app.ui.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.function.BooleanSupplier;

import org.eclipse.swt.widgets.Display;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import com.humanfactor.emf.vernacular.app.ui.DayWatch;
import com.humanfactor.emf.vernacular.ui.testing.NamedControls;

@ExtendWith(NamedControls.class)
class DayWatchTest {

	private LocalDate today = LocalDate.of(2026, 12, 31);
	private int looks;
	private int changes;

	private static void waitFor(BooleanSupplier done) {
		Display display = Display.getCurrent();
		long end = System.currentTimeMillis() + 10_000;
		while (!done.getAsBoolean()) {
			assertTrue(System.currentTimeMillis() < end, "timed out");
			if (!display.readAndDispatch()) {
				display.timerExec(20, () -> {
				});
				display.sleep();
			}
		}
	}

	private void look(int times) {
		int until = looks + times;
		waitFor(() -> looks >= until);
	}

	@Test
	void tellsOnceForEachDay() {
		DayWatch watch = DayWatch.start(Display.getCurrent(), () -> {
			looks++;
			return today;
		}, 5, () -> changes++);
		look(3);
		assertEquals(0, changes, "the same day");
		today = today.plusDays(1);
		look(3);
		assertEquals(1, changes);
		today = today.plusDays(3); // the computer slept over the weekend
		look(3);
		assertEquals(2, changes);
		watch.stop();
		int stopped = looks;
		today = today.plusDays(1);
		boolean[] later = new boolean[1];
		Display.getCurrent().timerExec(100, () -> later[0] = true);
		waitFor(() -> later[0]);
		assertEquals(stopped, looks);
		assertEquals(2, changes);
	}
}

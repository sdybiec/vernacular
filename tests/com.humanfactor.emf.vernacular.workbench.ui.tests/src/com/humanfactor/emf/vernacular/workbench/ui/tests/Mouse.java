/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.workbench.ui.tests;

import java.awt.Robot;
import java.awt.event.InputEvent;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import org.eclipse.swt.graphics.Point;

/**
 * Drags with the display's own mouse. SWT's posted events don't start a drag,
 * and AWT doesn't share a process with SWT, so this runs in one of its own, for
 * which it uses nothing but the JDK.
 */
public final class Mouse {

	private Mouse() {
	}

	/** Presses at the first point, moves to each other one, staying a moment, and releases at the last. */
	public static void main(String[] coordinates) throws Exception {
		Robot robot = new Robot();
		int x = Integer.parseInt(coordinates[0]);
		int y = Integer.parseInt(coordinates[1]);
		robot.mouseMove(x, y);
		robot.delay(200);
		robot.mousePress(InputEvent.BUTTON1_DOWN_MASK);
		robot.delay(200);
		for (int i = 2; i < coordinates.length; i += 2) {
			int toX = Integer.parseInt(coordinates[i]);
			int toY = Integer.parseInt(coordinates[i + 1]);
			for (int step = 1; step <= 10; step++) {
				robot.mouseMove(x + (toX - x) * step / 10, y + (toY - y) * step / 10);
				robot.delay(40);
			}
			robot.delay(800);
			x = toX;
			y = toY;
		}
		robot.mouseRelease(InputEvent.BUTTON1_DOWN_MASK);
		robot.delay(200);
	}

	/** Drags through points of the display, while this process handles its events. */
	static void drag(Path folder, Runnable handleEvents, Point... points) throws IOException, InterruptedException {
		String name = Mouse.class.getName().replace('.', '/') + ".class";
		Path file = folder.resolve(name);
		if (!Files.exists(file)) {
			Files.createDirectories(file.getParent());
			try (InputStream in = Mouse.class.getClassLoader().getResourceAsStream(name)) {
				Files.copy(in, file);
			}
		}
		List<String> command = new ArrayList<>(List.of(Path.of(System.getProperty("java.home"), "bin", "java").toString(),
				"-cp", folder.toString(), Mouse.class.getName()));
		for (Point point : points) {
			command.add(String.valueOf(point.x));
			command.add(String.valueOf(point.y));
		}
		Path output = folder.resolve("mouse.txt");
		Process process = new ProcessBuilder(command).redirectErrorStream(true).redirectOutput(output.toFile()).start();
		long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(30);
		while (process.isAlive() && System.nanoTime() < end) {
			handleEvents.run();
		}
		if (process.isAlive() || process.exitValue() != 0) {
			process.destroyForcibly();
			throw new IOException("The mouse didn't move: " + Files.readString(output));
		}
		handleEvents.run();
	}
}

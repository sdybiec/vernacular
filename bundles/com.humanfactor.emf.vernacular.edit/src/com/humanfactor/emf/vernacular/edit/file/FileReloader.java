/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit.file;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.Executor;
import java.util.function.Consumer;

import org.eclipse.emf.common.CommonPlugin;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EPackage;

/**
 * Loads a running application's Vernacular model files again as they are saved,
 * so a developer sees a change without starting the application again: open
 * views show it by themselves, and the open document, its unsaved changes and
 * what is selected stay as they are.
 * <p>
 * It watches every file {@link VernacularFiles#load} has read, and the
 * translations beside it. A mistake costs only the setting it is in, as in
 * {@link VernacularFiles#registerValid}, and a file that can't be read leaves
 * the settings as they were; both are reported. Files inside an archive can't
 * change, so they aren't watched. A Vernacular application does this by itself
 * when it is started from the IDE.
 */
public final class FileReloader implements AutoCloseable {

	/** How often files are looked at, in milliseconds. */
	private static final long INTERVAL = 500;

	private final Executor modelThread;
	private final Consumer<String> report;
	private final long interval;
	private final Map<EPackage, Seen> seen = new HashMap<>();
	private volatile boolean closed;

	/** A package's files as they were when last loaded, and as they were when last looked at. */
	private record Seen(List<URI> files, List<Stamp> loaded, List<Stamp> latest) {
	}

	private record Stamp(String name, long modified, long length) {
	}

	private FileReloader(Executor modelThread, Consumer<String> report, long interval) {
		this.modelThread = Objects.requireNonNull(modelThread, "modelThread");
		this.report = Objects.requireNonNull(report, "report");
		this.interval = interval;
	}

	/**
	 * Watches until it is closed.
	 *
	 * @param modelThread runs something on the thread the model is edited on, such
	 *                    as {@code display::asyncExec}
	 * @param report      hears what was wrong with a file, on that thread
	 */
	public static FileReloader start(Executor modelThread, Consumer<String> report) {
		return start(modelThread, report, INTERVAL);
	}

	static FileReloader start(Executor modelThread, Consumer<String> report, long interval) {
		FileReloader reloader = new FileReloader(modelThread, report, interval);
		// Before anything can change: what is loaded now is how the files are now.
		reloader.look();
		Thread thread = new Thread(reloader::watch, "Vernacular model file reloader");
		thread.setDaemon(true);
		thread.start();
		return reloader;
	}

	private void watch() {
		while (!closed) {
			try {
				Thread.sleep(interval);
				look();
			} catch (InterruptedException e) {
				return;
			}
		}
	}

	/** Loads the files that changed since they were loaded, once they stop changing. */
	private void look() {
		Map<EPackage, List<URI>> loaded = FileSettings.loaded();
		seen.keySet().retainAll(loaded.keySet());
		loaded.forEach((ePackage, files) -> {
			List<Stamp> now = stamps(files);
			Seen before = seen.get(ePackage);
			if (before == null || !before.files().equals(files)) {
				seen.put(ePackage, new Seen(files, now, now));
			} else if (now.equals(before.loaded()) || !now.equals(before.latest())) {
				seen.put(ePackage, new Seen(files, before.loaded(), now));
			} else {
				seen.put(ePackage, new Seen(files, now, now));
				modelThread.execute(() -> reload(ePackage, files));
			}
		});
	}

	private void reload(EPackage ePackage, List<URI> files) {
		if (closed || !files.equals(FileSettings.loaded().get(ePackage))) {
			return;
		}
		List<FileProblem> problems;
		try {
			problems = VernacularFiles.reload(ePackage, files).getProblems();
		} catch (VernacularFileException e) {
			problems = e.getProblems();
		}
		problems.forEach(problem -> report.accept(problem.toString()));
	}

	/** The model files and the translations beside them, as they are on disk. */
	private static List<Stamp> stamps(List<URI> files) {
		List<Stamp> stamps = new ArrayList<>();
		for (URI uri : files) {
			File file = fileOf(uri);
			if (file == null) {
				continue;
			}
			stamps.add(stamp(file));
			String name = file.getName();
			String base = name.contains(".") ? name.substring(0, name.lastIndexOf('.')) : name;
			File[] beside = file.getAbsoluteFile().getParentFile().listFiles((folder, other) -> other.endsWith(".properties")
					&& (other.startsWith(base + ".") || other.startsWith(base + "_")));
			if (beside != null) {
				java.util.Arrays.sort(beside);
				for (File translations : beside) {
					stamps.add(stamp(translations));
				}
			}
		}
		return stamps;
	}

	private static Stamp stamp(File file) {
		return new Stamp(file.getPath(), file.lastModified(), file.length());
	}

	/** The file on disk, or {@code null} if there is none to change. */
	private static File fileOf(URI uri) {
		try {
			URI local = uri.isFile() ? uri : CommonPlugin.asLocalURI(uri);
			return local.isFile() ? new File(local.toFileString()) : null;
		} catch (RuntimeException e) {
			return null;
		}
	}

	/** Stops watching. */
	@Override
	public void close() {
		closed = true;
	}
}

/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.file.ui;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IMarker;
import org.eclipse.core.resources.IResource;
import org.eclipse.core.resources.IWorkspaceRoot;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.ResourceSet;
import org.eclipse.emf.ecore.resource.impl.ResourceSetImpl;
import org.eclipse.emf.ecore.xmi.impl.EcoreResourceFactoryImpl;
import com.humanfactor.emf.vernacular.edit.file.FileProblem;
import com.humanfactor.emf.vernacular.edit.file.FileSettings;
import com.humanfactor.emf.vernacular.edit.file.VernacularFileException;
import com.humanfactor.emf.vernacular.edit.file.VernacularFiles;
import com.humanfactor.emf.vernacular.model.VernacularModel;

/**
 * Checks Vernacular model files in the workspace against the workspace's
 * Ecore models, as problem markers.
 * <p>
 * A file is checked against the {@code .ecore} in the workspace whose package
 * it names, at the newest model version there. Each problem the check finds
 * becomes a marker on the file, on the line that names the class or feature
 * it is about where that can be found, with the closest existing name as a
 * suggestion. A file whose model isn't in the workspace gets an information
 * marker, since its model may come from elsewhere.
 */
public final class FileChecks {

	/** The type of the markers this check creates: a problem marker. */
	public static final String MARKER = "com.humanfactor.emf.vernacular.file.ui.problem";

	private static final Pattern QUOTED = Pattern.compile("'([^']+)'");
	/** The start of a class's or enumeration's entry in a context, with its name. */
	private static final Pattern ENTRY = Pattern.compile(
			"<(?:language|enums|icons|navigation|forms|tables|diagrams|actions)\\s[^>]*?name=\"([^\"]*)\"");

	/**
	 * Packages read from the workspace's {@code .ecore} files, kept until one
	 * changes. They are read together, so that a package used by another file's
	 * classes is the same one there, and finds them.
	 */
	private static final Map<IFile, Cached> MODELS = new HashMap<>();

	private record Cached(long stamp, List<EPackage> packages) {
	}

	private FileChecks() {
	}

	/** Checks every Vernacular model file in the workspace. */
	public static void checkAll() throws CoreException {
		for (IFile file : files(VernacularFiles.FILE_EXTENSION)) {
			check(file);
		}
	}

	/**
	 * Checks one Vernacular model file, replacing the markers an earlier check
	 * left on it.
	 */
	public static void check(IFile file) throws CoreException {
		if (!file.exists()) {
			return;
		}
		file.deleteMarkers(MARKER, false, IResource.DEPTH_ZERO);
		String text = text(file);
		VernacularModel model;
		try {
			Resource resource = VernacularFiles.newResourceSet().getResource(uri(file), true);
			EObject root = resource.getContents().isEmpty() ? null : resource.getContents().get(0);
			if (!(root instanceof VernacularModel vernacular)) {
				mark(file, IMarker.SEVERITY_ERROR, "This is not a Vernacular model file", 1);
				return;
			}
			model = vernacular;
		} catch (RuntimeException e) {
			Throwable cause = e.getCause() != null ? e.getCause() : e;
			mark(file, IMarker.SEVERITY_ERROR, "This file cannot be read: " + cause.getMessage(), 1);
			return;
		}
		EPackage ePackage = model(model.getPackageURI());
		if (ePackage == null) {
			mark(file, IMarker.SEVERITY_INFO, "No model in the workspace has package "
					+ model.getPackageURI() + ", so this file isn't checked", line(text, model.getPackageURI(), 0));
			return;
		}
		List<FileProblem> problems;
		try {
			FileSettings settings = VernacularFiles.check(ePackage, List.of(model));
			problems = settings.getWarnings();
		} catch (VernacularFileException e) {
			problems = e.getProblems();
		}
		for (FileProblem problem : problems) {
			mark(file, problem.isError() ? IMarker.SEVERITY_ERROR : IMarker.SEVERITY_WARNING,
					sentence(problem.message()), location(text, problem.message(), ePackage));
		}
	}

	/** Forgets what was read from the {@code .ecore} files, so they are read again. */
	static void forget() {
		synchronized (MODELS) {
			MODELS.clear();
		}
	}

	/**
	 * The package in the workspace's {@code .ecore} files that a file naming
	 * {@code packageURI} describes, at the newest model version there, or
	 * {@code null} if there is none.
	 */
	public static EPackage model(String packageURI) throws CoreException {
		if (packageURI == null) {
			return null;
		}
		EPackage newest = null;
		for (Cached read : models(files("ecore"))) {
			for (EPackage ePackage : read.packages()) {
				if (packageURI.equals(VernacularFiles.packageURI(ePackage)) && (newest == null
						|| VernacularFiles.compareVersions(version(ePackage), version(newest)) > 0)) {
					newest = ePackage;
				}
			}
		}
		return newest;
	}

	private static String version(EPackage ePackage) {
		String version = VernacularFiles.modelVersion(ePackage);
		return version == null ? "0" : version;
	}

	private static List<Cached> models(List<IFile> ecores) {
		synchronized (MODELS) {
			boolean current = MODELS.keySet().equals(Set.copyOf(ecores)) && ecores.stream()
					.allMatch(ecore -> MODELS.get(ecore).stamp() == ecore.getModificationStamp());
			if (!current) {
				MODELS.clear();
				ResourceSet resourceSet = new ResourceSetImpl();
				resourceSet.getResourceFactoryRegistry().getExtensionToFactoryMap().put("ecore",
						new EcoreResourceFactoryImpl());
				for (IFile ecore : ecores) {
					MODELS.put(ecore, new Cached(ecore.getModificationStamp(), packages(resourceSet, ecore)));
				}
			}
			return ecores.stream().map(MODELS::get).toList();
		}
	}

	private static List<EPackage> packages(ResourceSet resourceSet, IFile ecore) {
		List<EPackage> packages = new ArrayList<>();
		try {
			resourceSet.getResource(uri(ecore), true).getAllContents().forEachRemaining(object -> {
				if (object instanceof EPackage ePackage) {
					packages.add(ePackage);
				}
			});
		} catch (RuntimeException e) {
			// A model that can't be read describes nothing; the Ecore editor reports why.
		}
		return packages;
	}

	private static List<IFile> files(String extension) throws CoreException {
		List<IFile> files = new ArrayList<>();
		IWorkspaceRoot root = ResourcesPlugin.getWorkspace().getRoot();
		root.accept(resource -> {
			if (resource.getType() == IResource.FILE && extension.equals(resource.getFileExtension())) {
				files.add((IFile) resource);
			}
			return resource.getType() == IResource.ROOT || resource.isAccessible()
					&& !resource.isDerived() && !resource.isTeamPrivateMember();
		});
		return files;
	}

	private static URI uri(IFile file) {
		return URI.createPlatformResourceURI(file.getFullPath().toString(), true);
	}

	private static void mark(IFile file, int severity, String message, int line) throws CoreException {
		IMarker marker = file.createMarker(MARKER);
		marker.setAttribute(IMarker.SEVERITY, severity);
		marker.setAttribute(IMarker.MESSAGE, message);
		marker.setAttribute(IMarker.LINE_NUMBER, line);
	}

	/**
	 * The line of a file that a problem is about: the entry of the class it
	 * starts with, then the first quoted name in it after that, or the first
	 * line if neither is found.
	 */
	static int location(String text, String message, EPackage ePackage) {
		Matcher matcher = QUOTED.matcher(message);
		String quoted = matcher.find() ? matcher.group(1) : null;
		int space = message.indexOf(' ');
		String first = (space < 0 ? message : message.substring(0, space)).split("[.']")[0];
		int entry = -1;
		if (!first.isEmpty() && ePackage.getEClassifier(first) != null) {
			// The class has an entry in each context: the mistake is in the one that holds the quoted name.
			String name = "name=\"" + first + "\"";
			String[] lines = text.split("\n", -1);
			for (int start = lineIndex(text, name, 0); start >= 0; start = lineIndex(text, name, start + 1)) {
				if (entry < 0) {
					entry = start;
				}
				int found = quoted == null ? -1 : lineIndex(text, quoted, start);
				if (found >= 0 && found < entryEnd(lines, start, ePackage)) {
					return found + 1;
				}
			}
		}
		int found = quoted == null ? -1 : lineIndex(text, quoted, Math.max(entry, 0));
		return (found >= 0 ? found : Math.max(entry, 0)) + 1;
	}

	/** The line of the next class's or enumeration's entry after one, or the number of lines. */
	private static int entryEnd(String[] lines, int start, EPackage ePackage) {
		for (int i = start + 1; i < lines.length; i++) {
			Matcher entry = ENTRY.matcher(lines[i]);
			if (entry.find() && ePackage.getEClassifier(entry.group(1)) != null) {
				return i;
			}
		}
		return lines.length;
	}

	private static int line(String text, String name, int from) {
		int found = name == null ? -1 : lineIndex(text, name, from);
		return found < 0 ? 1 : found + 1;
	}

	/** The index of the first line, from line {@code from} on, holding {@code name} as an attribute value or a word of one. */
	private static int lineIndex(String text, String name, int from) {
		Pattern pattern = name.startsWith("name=\"") ? Pattern.compile(Pattern.quote(name))
				: Pattern.compile("=\"([^\"]*\\s)?" + Pattern.quote(name) + "(\\s[^\"]*)?\"");
		String[] lines = text.split("\n", -1);
		for (int i = from; i < lines.length; i++) {
			if (pattern.matcher(lines[i]).find()) {
				return i;
			}
		}
		return -1;
	}

	private static String text(IFile file) throws CoreException {
		try (InputStream in = file.getContents(true)) {
			ByteArrayOutputStream out = new ByteArrayOutputStream();
			in.transferTo(out);
			return out.toString(StandardCharsets.UTF_8);
		} catch (IOException e) {
			return "";
		}
	}

	/** A checker's message as a sentence: its messages about the whole file start with a verb. */
	private static String sentence(String message) {
		if (message.startsWith("describes ") || message.startsWith("was ") || message.startsWith("is ")) {
			return "This file " + message;
		}
		return message.isEmpty() ? message : Character.toUpperCase(message.charAt(0)) + message.substring(1);
	}
}

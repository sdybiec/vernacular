/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.icons;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;
import java.util.function.Function;

/**
 * A folder of SVG icons, with those in its subfolders, and what people say
 * about each: a name, categories, tags, a source and a license. That is kept in
 * the folder's {@value #REGISTRY}, which {@link #save} writes.
 */
public final class IconLibrary {

	/** The file with what is known about the icons, in the library's folder. */
	public static final String REGISTRY = "icon-registry.json";

	private static final String EXTENSION = ".svg";

	private final Path folder;
	/** What the registry had when it was read, or {@code null} if there was none. */
	private String read;
	private final Map<String, Object> registry;
	private final List<LibraryEntry> icons = new ArrayList<>();
	private final List<String> gone = new ArrayList<>();
	private boolean changed;

	private IconLibrary(Path folder) throws IOException {
		this.folder = folder;
		read = registryText();
		registry = parse(read);
		Map<String, Map<String, Object>> registered = new LinkedHashMap<>();
		if (registry.get("icons") instanceof List<?> list) {
			for (Object each : list) {
				if (each instanceof Map<?, ?> icon && icon.get("filename") instanceof String name) {
					Map<String, Object> copy = new LinkedHashMap<>();
					icon.forEach((key, value) -> copy.put((String) key, value));
					String in = icon.get("subdirectory") instanceof String path ? path.replace('\\', '/') : "";
					registered.put(in.isEmpty() ? name : in + "/" + name, copy);
				}
			}
		}
		for (String path : files()) {
			Map<String, Object> known = registered.remove(path);
			icons.add(new LibraryEntry(this, path, known == null ? new LinkedHashMap<>() : known));
		}
		gone.addAll(registered.keySet());
	}

	/**
	 * Reads a library: the icons that are in the folder now, with what its
	 * registry says about them if it has one.
	 *
	 * @throws IOException if the folder or its registry can't be read
	 */
	public static IconLibrary open(Path folder) throws IOException {
		if (!Files.isDirectory(folder)) {
			throw new IOException(folder + " isn't a folder");
		}
		return new IconLibrary(folder);
	}

	private Path registryFile() {
		return folder.resolve(REGISTRY);
	}

	private String registryText() throws IOException {
		return Files.exists(registryFile()) ? Files.readString(registryFile(), StandardCharsets.UTF_8) : null;
	}

	private static Map<String, Object> parse(String text) throws IOException {
		Map<String, Object> registry = new LinkedHashMap<>();
		if (text == null) {
			registry.put("version", "1.0");
			return registry;
		}
		Object value;
		try {
			value = Json.read(text);
		} catch (IllegalArgumentException e) {
			throw new IOException(REGISTRY + " isn't JSON: " + e.getMessage(), e);
		}
		if (!(value instanceof Map<?, ?> found)) {
			throw new IOException(REGISTRY + " isn't an icon registry");
		}
		found.forEach((name, each) -> registry.put((String) name, each));
		return registry;
	}

	/** The paths of the icons, folder by folder. Leaves out hidden folders, such as {@code .git}. */
	private List<String> files() throws IOException {
		List<String> files = new ArrayList<>();
		Files.walkFileTree(folder, new SimpleFileVisitor<>() {
			@Override
			public FileVisitResult preVisitDirectory(Path path, BasicFileAttributes attributes) {
				return !path.equals(folder) && path.getFileName().toString().startsWith(".") ? FileVisitResult.SKIP_SUBTREE
						: FileVisitResult.CONTINUE;
			}

			@Override
			public FileVisitResult visitFile(Path path, BasicFileAttributes attributes) {
				if (path.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(EXTENSION)) {
					files.add(folder.relativize(path).toString().replace('\\', '/'));
				}
				return FileVisitResult.CONTINUE;
			}

			@Override
			public FileVisitResult visitFileFailed(Path path, IOException e) throws IOException {
				if (path.equals(folder)) {
					throw e;
				}
				return FileVisitResult.CONTINUE; // the others can still be used
			}
		});
		files.sort(Comparator.comparing((String path) -> path.substring(0, Math.max(0, path.lastIndexOf('/'))))
				.thenComparing(String.CASE_INSENSITIVE_ORDER).thenComparing(Comparator.naturalOrder()));
		return files;
	}

	public Path getFolder() {
		return folder;
	}

	/** The folder's name. */
	public String getName() {
		return folder.getFileName() == null ? folder.toString() : folder.getFileName().toString();
	}

	/** The icons, folder by folder. */
	public List<LibraryEntry> getIcons() {
		return List.copyOf(icons);
	}

	/** The paths of icons that the registry has but that are no longer there. Saving leaves them out. */
	public List<String> getGone() {
		return List.copyOf(gone);
	}

	/** The paths of the folders with icons, and of those they are in, without the library's own. */
	public List<String> getFolders() {
		TreeSet<String> folders = new TreeSet<>();
		for (LibraryEntry icon : icons) {
			for (String path = icon.getFolder(); !path.isEmpty(); path = path.substring(0,
					Math.max(0, path.lastIndexOf('/')))) {
				folders.add(path);
			}
		}
		return List.copyOf(folders);
	}

	/** All categories of its icons, in order. */
	public List<String> getCategories() {
		return all(LibraryEntry::getCategories);
	}

	/** All tags of its icons, in order. */
	public List<String> getTags() {
		return all(LibraryEntry::getTags);
	}

	private List<String> all(Function<LibraryEntry, List<String>> words) {
		TreeSet<String> all = new TreeSet<>(String.CASE_INSENSITIVE_ORDER.thenComparing(Comparator.naturalOrder()));
		icons.forEach(icon -> all.addAll(words.apply(icon)));
		return List.copyOf(all);
	}

	/** Whether something was said about an icon since the registry was read or saved. */
	public boolean isChanged() {
		return changed;
	}

	void setChanged() {
		changed = true;
	}

	/**
	 * Writes the registry, with all icons that are there now.
	 *
	 * @throws IOException if it can't be written, or has changed since it was
	 *                     read, which this doesn't replace
	 */
	public void save() throws IOException {
		String now = registryText();
		if (now == null ? read != null : !now.equals(read)) {
			throw new IOException(REGISTRY + " was changed by something else since it was read");
		}
		List<Object> list = new ArrayList<>();
		for (LibraryEntry icon : icons) {
			Map<String, Object> each = new LinkedHashMap<>();
			each.put("filename", icon.getFileName());
			each.put("subdirectory", icon.getFolder());
			each.put("name", icon.getName());
			each.put("categories", icon.getCategories());
			each.put("tags", icon.getTags());
			each.put("source", icon.getSource());
			each.put("license", icon.getLicense());
			each.put("svg", drawing(icon));
			icon.registered.forEach(each::putIfAbsent);
			list.add(each);
		}
		Map<String, Object> saved = new LinkedHashMap<>(registry);
		saved.put("icons", list);
		String text = Json.write(saved);
		Files.writeString(registryFile(), text, StandardCharsets.UTF_8);
		read = text;
		gone.clear();
		changed = false;
	}

	private static Map<String, Object> drawing(LibraryEntry icon) {
		Map<String, Object> ordered = new LinkedHashMap<>();
		String svg = icon.getSvg();
		for (String name : List.of("width", "height", "viewBox")) {
			ordered.put(name, svg == null ? null : SvgFile.attribute(svg, name));
		}
		return ordered;
	}
}

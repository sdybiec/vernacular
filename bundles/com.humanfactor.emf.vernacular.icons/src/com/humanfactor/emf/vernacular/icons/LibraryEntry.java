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
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import com.humanfactor.emf.vernacular.model.LibraryIcon;
import com.humanfactor.emf.vernacular.model.VernacularFactory;

/** An SVG file in an {@linkplain IconLibrary icon library}, with what the library's registry says about it. */
public final class LibraryEntry {

	private final IconLibrary library;
	private final String path;
	/** Its object in the registry, with whatever else other tools keep there. */
	final Map<String, Object> registered;
	private String svg;

	LibraryEntry(IconLibrary library, String path, Map<String, Object> registered) {
		this.library = library;
		this.path = path;
		this.registered = registered;
	}

	public IconLibrary getLibrary() {
		return library;
	}

	/** Its path in the library, with slashes, such as {@code actions/edit-find.svg}. */
	public String getPath() {
		return path;
	}

	/** The path of its folder in the library, empty for the library's own. */
	public String getFolder() {
		return path.substring(0, Math.max(0, path.lastIndexOf('/')));
	}

	String getFileName() {
		return path.substring(path.lastIndexOf('/') + 1);
	}

	/** The name its file gives it, without the extension. */
	String getBaseName() {
		return getFileName().substring(0, getFileName().length() - 4);
	}

	/** Its name: what somebody called it, or else its file's name without the extension. */
	public String getName() {
		String name = text("name");
		return name.isEmpty() ? getBaseName() : name;
	}

	public void setName(String name) {
		set("name", name.strip().equals(getBaseName()) ? "" : name.strip());
	}

	/** Who made it, or the project or address it was taken from; empty if nobody has said. */
	public String getSource() {
		return text("source");
	}

	public void setSource(String source) {
		set("source", source.strip());
	}

	/** The license it may be used under; empty if nobody has said. */
	public String getLicense() {
		return text("license");
	}

	public void setLicense(String license) {
		set("license", license.strip());
	}

	public List<String> getCategories() {
		return texts("categories");
	}

	public void setCategories(List<String> categories) {
		set("categories", words(categories));
	}

	public List<String> getTags() {
		return texts("tags");
	}

	public void setTags(List<String> tags) {
		set("tags", words(tags));
	}

	private static List<String> words(List<String> words) {
		return words.stream().map(String::strip).filter(word -> !word.isEmpty()).distinct().toList();
	}

	private String text(String name) {
		return registered.get(name) instanceof String text ? text.strip() : "";
	}

	private List<String> texts(String name) {
		return registered.get(name) instanceof List<?> list
				? list.stream().filter(String.class::isInstance).map(String.class::cast).toList()
				: List.of();
	}

	private void set(String name, Object value) {
		Object now = value instanceof String ? text(name) : texts(name);
		if (!value.equals(now)) {
			registered.put(name, value);
			library.setChanged();
		}
	}

	/** Where the file is. */
	public Path getFile() {
		return library.getFolder().resolve(path);
	}

	/** What is in the file, as it is. */
	public byte[] read() throws IOException {
		return Files.readAllBytes(getFile());
	}

	/** The drawing, or {@code null} if the file can't be read or isn't SVG. It is read once. */
	public String getSvg() {
		if (svg == null) {
			try {
				svg = SvgFile.text(read());
			} catch (IOException e) {
				svg = "";
			}
		}
		return SvgFile.isSvg(svg) ? svg : null;
	}

	/** What a model file is to say about a copy of it. */
	public LibraryIcon toLibraryIcon() {
		LibraryIcon icon = VernacularFactory.eINSTANCE.createLibraryIcon();
		icon.setPath(library.getName() + "/" + path);
		icon.setSource(getSource().isEmpty() ? null : getSource());
		icon.setLicense(getLicense().isEmpty() ? null : getLicense());
		return icon;
	}

	@Override
	public String toString() {
		return path;
	}
}

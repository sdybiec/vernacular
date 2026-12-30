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
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EPackage;

import com.humanfactor.emf.vernacular.model.VernacularModel;

/**
 * Draws the icons of model files that are being worked on, so they show as they
 * are designed now, whatever images have been generated. The drawings are
 * temporary files, which closing this deletes. An icon that looks different gets
 * another file, as images are cached by their names.
 */
public final class DrawnIcons implements AutoCloseable {

	/** The folder of the drawings, or {@code null} while there are none. */
	private Path folder;
	private boolean closed;

	/**
	 * Makes a package's files, which are changed, show their icons as their
	 * designs say. An image that has no design, comes from an icon library, or has
	 * a mistake in its design stays as it is.
	 */
	public void showIn(EPackage ePackage, List<VernacularModel> files) {
		IconSet icons = new IconSet(List.of(ePackage), files);
		Map<URI, String> images = icons.images();
		files.forEach(file -> showIn(file, file, icons, images));
	}

	/**
	 * Makes a copy of a file show its icons as the file's designs say.
	 *
	 * @param copy   the copy, which is changed; it may be the file itself
	 * @param icons  the set the file is in
	 * @param images the set's {@linkplain IconSet#images() images}
	 */
	public synchronized void showIn(VernacularModel copy, VernacularModel file, IconSet icons, Map<URI, String> images) {
		List<IconHolder> copied = IconHolder.of(copy);
		List<IconHolder> holders = IconHolder.of(file);
		for (int i = 0; i < holders.size() && !closed; i++) {
			URI image = holders.get(i).getDesign() == null ? null : icons.imageOf(holders.get(i));
			if (image != null && images.containsKey(image)) {
				URI drawn = write(images.get(image), images.get(IconSet.disabledOf(image)));
				if (drawn != null) {
					copied.get(i).setImage(drawn.toString());
				}
			}
		}
	}

	private URI write(String image, String disabled) {
		try {
			if (folder == null) {
				folder = Files.createTempDirectory("vernacular-icons");
			}
			String name = UUID.nameUUIDFromBytes(image.getBytes(StandardCharsets.UTF_8)).toString();
			Path file = folder.resolve(name + ".svg");
			if (!Files.exists(file)) {
				if (disabled != null) {
					Files.writeString(folder.resolve(name + "-disabled.svg"), disabled);
				}
				Files.writeString(file, image);
			}
			return URI.createFileURI(file.toString());
		} catch (IOException e) {
			// The generated image shows instead.
			return null;
		}
	}

	/** Deletes the drawings. */
	@Override
	public synchronized void close() {
		closed = true;
		if (folder == null) {
			return;
		}
		try (DirectoryStream<Path> files = Files.newDirectoryStream(folder)) {
			for (Path file : files) {
				Files.delete(file);
			}
			Files.delete(folder);
		} catch (IOException e) {
			// They are temporary files.
		}
		folder = null;
	}
}

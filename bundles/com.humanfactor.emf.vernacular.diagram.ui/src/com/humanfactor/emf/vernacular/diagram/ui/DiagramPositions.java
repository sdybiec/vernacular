/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.diagram.ui;

import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.io.Writer;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

import org.eclipse.draw2d.geometry.Point;
import org.eclipse.emf.common.CommonPlugin;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.util.EcoreUtil;
import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.edit.diagram.DiagramDefinition;

/**
 * Where a user moved a document's diagram nodes by hand, kept in a small
 * layout file of their own, outside the model: beside the document for a file,
 * and in the application's state folder, by the model's URI and branch, for a
 * shared model. Each line is a diagram's name, its root and a node's object,
 * and the node's top left corner.
 */
public final class DiagramPositions {

	/** The extension added to a document's file name for its layout file. */
	public static final String EXTENSION = ".layout";

	private final Path file;
	private final Map<String, Point> positions = new TreeMap<>();

	private DiagramPositions(Path file) {
		this.file = file;
	}

	/**
	 * The layout file for a document: beside it when it is a file, otherwise in
	 * {@code stateFolder}, named after its URI and branch.
	 */
	public static Path location(ModelDocument document, Path stateFolder) {
		return location(Objects.requireNonNull(document.getURI(), "the document isn't open"), document.getBranch(),
				stateFolder);
	}

	/**
	 * The layout file for a model at a URI, on a branch (null for none): beside
	 * it when it is a file, otherwise in {@code stateFolder}, named after both.
	 */
	public static Path location(URI uri, String branch, Path stateFolder) {
		URI resolved = CommonPlugin.resolve(uri);
		if (resolved.isFile()) {
			return Path.of(resolved.toFileString() + EXTENSION);
		}
		return stateFolder.resolve("diagrams").resolve(fileName(uri + (branch == null ? "" : "@" + branch)));
	}

	private static String fileName(String text) {
		String encoded = URLEncoder.encode(text, StandardCharsets.UTF_8).replace("*", "%2A");
		if (encoded.length() <= 120) {
			return encoded + EXTENSION;
		}
		try {
			byte[] hash = MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8));
			return encoded.substring(0, 80) + "-" + HexFormat.of().formatHex(hash, 0, 8) + EXTENSION;
		} catch (NoSuchAlgorithmException e) {
			throw new IllegalStateException(e);
		}
	}

	/** Reads a layout file; one that doesn't exist yet holds no positions. */
	public static DiagramPositions load(Path file) {
		DiagramPositions result = new DiagramPositions(file);
		if (Files.isRegularFile(file)) {
			java.util.Properties properties = new java.util.Properties();
			try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
				properties.load(reader);
			} catch (IOException e) {
				throw new UncheckedIOException(e);
			}
			properties.forEach((key, value) -> {
				String[] xy = value.toString().split(",");
				if (xy.length == 2) {
					try {
						result.positions.put(key.toString(),
								new Point(Integer.parseInt(xy[0].trim()), Integer.parseInt(xy[1].trim())));
					} catch (NumberFormatException e) {
						// a line edited by hand: ignored, as if the node hadn't been moved
					}
				}
			});
		}
		return result;
	}

	/** Positions kept only while they are used, in no file. */
	public static DiagramPositions unsaved() {
		return new DiagramPositions(null);
	}

	/** The layout file, or {@code null} if the positions aren't saved. */
	public Path getFile() {
		return file;
	}

	/** Where the node was moved to, or null if it wasn't. */
	public Point get(DiagramDefinition diagram, EObject root, EObject object) {
		String key = key(diagram, root, object);
		Point point = key == null ? null : positions.get(key);
		return point == null ? null : point.getCopy();
	}

	/** Records a node moved by hand; save to keep it. */
	public void put(DiagramDefinition diagram, EObject root, EObject object, Point location) {
		String key = key(diagram, root, object);
		if (key != null) {
			positions.put(key, location.getCopy());
		}
	}

	/** Forgets a node's position, so the layout places it again. */
	public void remove(DiagramDefinition diagram, EObject root, EObject object) {
		String key = key(diagram, root, object);
		if (key != null) {
			positions.remove(key);
		}
	}

	/** Forgets every position in one diagram of one root, for Arrange All. */
	public void clear(DiagramDefinition diagram, EObject root) {
		String prefix = prefix(diagram, root);
		if (prefix != null) {
			positions.keySet().removeIf(key -> key.startsWith(prefix));
		}
	}

	/** Whether any node of the diagram of the root was moved by hand. */
	public boolean isEmpty(DiagramDefinition diagram, EObject root) {
		String prefix = prefix(diagram, root);
		return prefix == null || positions.keySet().stream().noneMatch(key -> key.startsWith(prefix));
	}

	/** Writes the file, if there is one, or deletes it when it holds no positions. */
	public void save() {
		if (file == null) {
			return;
		}
		try {
			if (positions.isEmpty()) {
				Files.deleteIfExists(file);
				return;
			}
			if (file.getParent() != null) {
				Files.createDirectories(file.getParent());
			}
			try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
				writer.write("# Diagram nodes moved by hand: diagram|root|object=x,y\n");
				for (Map.Entry<String, Point> entry : positions.entrySet()) {
					java.util.Properties line = new java.util.Properties();
					line.setProperty(entry.getKey(), entry.getValue().x + "," + entry.getValue().y);
					java.io.StringWriter text = new java.io.StringWriter();
					line.store(text, null);
					text.toString().lines().filter(l -> !l.startsWith("#")).forEach(l -> {
						try {
							writer.write(l + "\n");
						} catch (IOException e) {
							throw new UncheckedIOException(e);
						}
					});
				}
			}
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private static String prefix(DiagramDefinition diagram, EObject root) {
		String rootId = id(root);
		return rootId == null ? null : diagram.name() + "|" + rootId + "|";
	}

	private static String key(DiagramDefinition diagram, EObject root, EObject object) {
		String prefix = prefix(diagram, root);
		String objectId = id(object);
		return prefix == null || objectId == null ? null : prefix + objectId;
	}

	// An object's place in its resource: a path of features for files, its id for shared models.
	private static String id(EObject object) {
		return object.eResource() == null ? null : EcoreUtil.getURI(object).fragment();
	}
}

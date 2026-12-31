/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.examples.library;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.common.command.CompoundCommand;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EDataType;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.resource.URIConverter;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.edit.command.AddCommand;
import com.humanfactor.emf.vernacular.edit.DisplayNames;
import com.humanfactor.emf.vernacular.app.Exporter;
import com.humanfactor.emf.vernacular.app.Importer;
import com.humanfactor.emf.vernacular.app.ModelDocument;

/**
 * Books as CSV, one book a line: title, ISBN, pages, category and author's
 * name, after a header line. Importing adds the books to the library, and a
 * writer for each author it doesn't know yet.
 */
public final class BooksCsv {

	static final List<String> HEADER = List.of("title", "isbn", "pages", "category", "author");

	private BooksCsv() {
	}

	/** File > Export's "Books as CSV". */
	public static final Exporter EXPORTER = new Exporter() {
		@Override
		public String getName() {
			return Library.text("csv.export");
		}

		@Override
		public List<String> getExtensions() {
			return List.of("csv");
		}

		@Override
		public void write(ModelDocument document, URI target) throws IOException {
			try (BufferedWriter out = new BufferedWriter(new OutputStreamWriter(
					URIConverter.INSTANCE.createOutputStream(target), StandardCharsets.UTF_8))) {
				out.write(line(HEADER));
				for (EObject book : list(document.getRoot(), Library.LIBRARY_BOOKS)) {
					List<String> fields = new ArrayList<>();
					for (String name : HEADER) {
						EStructuralFeature feature = feature(name);
						// A category always has a value: the first, Fiction, unless set.
						Object value = book.eIsSet(feature) || feature.getEType() instanceof EEnum
								? book.eGet(feature)
								: null;
						fields.add(value == null ? ""
								: value instanceof EObject writer && writer.eClass() == Library.WRITER
										? (String) writer.eGet(writerName())
										: String.valueOf(value));
					}
					out.write(line(fields));
				}
			}
		}
	};

	/** File > Import's "Books from CSV". */
	public static final Importer IMPORTER = new Importer() {
		@Override
		public String getName() {
			return Library.text("csv.import");
		}

		@Override
		public List<String> getExtensions() {
			return List.of("csv");
		}

		@Override
		public Command read(ModelDocument document, URI source) throws IOException {
			EObject library = document.getRoot();
			Map<String, EObject> writers = new HashMap<>();
			for (EObject writer : list(library, Library.LIBRARY_WRITERS)) {
				writers.putIfAbsent((String) writer.eGet(writerName()), writer);
			}
			List<EObject> newWriters = new ArrayList<>();
			List<EObject> books = new ArrayList<>();
			try (BufferedReader in = new BufferedReader(new InputStreamReader(
					URIConverter.INSTANCE.createInputStream(source), StandardCharsets.UTF_8))) {
				in.readLine();
				int number = 1;
				for (String text = in.readLine(); text != null; text = in.readLine()) {
					number++;
					if (text.isBlank()) {
						continue;
					}
					List<String> fields = fields(text);
					EObject book = EcoreUtil.create(Library.BOOK);
					for (int i = 0; i < HEADER.size() - 1 && i < fields.size(); i++) {
						if (!fields.get(i).isEmpty()) {
							set(book, feature(HEADER.get(i)), fields.get(i), number);
						}
					}
					String author = fields.size() >= HEADER.size() ? fields.get(HEADER.size() - 1) : "";
					if (!author.isEmpty()) {
						EObject writer = writers.computeIfAbsent(author, name -> {
							EObject created = EcoreUtil.create(Library.WRITER);
							created.eSet(writerName(), name);
							newWriters.add(created);
							return created;
						});
						book.eSet(feature("author"), writer);
					}
					books.add(book);
				}
			}
			if (books.isEmpty()) {
				return null;
			}
			CompoundCommand command = new CompoundCommand(Library.text("csv.importing"));
			if (!newWriters.isEmpty()) {
				command.append(AddCommand.create(document.getEditingDomain(), library, Library.LIBRARY_WRITERS,
						newWriters));
			}
			command.append(AddCommand.create(document.getEditingDomain(), library, Library.LIBRARY_BOOKS, books));
			return command;
		}
	};

	private static void set(EObject book, EStructuralFeature feature, String text, int line) throws IOException {
		try {
			book.eSet(feature, EcoreUtil.createFromString((EDataType) feature.getEType(), text));
		} catch (RuntimeException e) {
			throw new IOException(Library.text("csv.wrongValue", line, text, DisplayNames.name(feature)), e);
		}
	}

	private static EStructuralFeature feature(String name) {
		return Library.BOOK.getEStructuralFeature(name);
	}

	private static EStructuralFeature writerName() {
		return Library.WRITER.getEStructuralFeature("name");
	}

	@SuppressWarnings("unchecked")
	private static List<EObject> list(EObject owner, EStructuralFeature feature) {
		return (List<EObject>) owner.eGet(feature);
	}

	static String line(List<String> fields) {
		List<String> quoted = new ArrayList<>();
		for (String field : fields) {
			quoted.add(field.contains(",") || field.contains("\"")
					? "\"" + field.replace("\"", "\"\"") + "\""
					: field);
		}
		return String.join(",", quoted) + "\n";
	}

	static List<String> fields(String line) {
		List<String> fields = new ArrayList<>();
		StringBuilder field = new StringBuilder();
		boolean quoted = false;
		for (int i = 0; i < line.length(); i++) {
			char c = line.charAt(i);
			if (quoted) {
				if (c == '"' && i + 1 < line.length() && line.charAt(i + 1) == '"') {
					field.append('"');
					i++;
				} else if (c == '"') {
					quoted = false;
				} else {
					field.append(c);
				}
			} else if (c == '"') {
				quoted = true;
			} else if (c == ',') {
				fields.add(field.toString().strip());
				field.setLength(0);
			} else {
				field.append(c);
			}
		}
		fields.add(field.toString().strip());
		return fields;
	}
}

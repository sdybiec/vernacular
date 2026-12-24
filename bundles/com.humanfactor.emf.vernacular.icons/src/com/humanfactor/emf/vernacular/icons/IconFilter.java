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

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Stream;

/**
 * Which icons of a library to show: those in a folder or below it, with any of
 * the categories, any of the tags, and all words of the text somewhere in their
 * name, file name, categories or tags.
 *
 * @param folder     a path in the library, or {@code null} for all of it
 * @param categories empty for icons of any category or none
 * @param tags       empty for icons with any tag or none
 * @param text       in any case; empty for all icons
 */
public record IconFilter(String folder, Set<String> categories, Set<String> tags, String text)
		implements Predicate<LibraryEntry> {

	@Override
	public boolean test(LibraryEntry icon) {
		return (folder == null || folder.isEmpty() || (icon.getFolder() + "/").startsWith(folder + "/"))
				&& (categories.isEmpty() || !Collections.disjoint(categories, icon.getCategories()))
				&& (tags.isEmpty() || !Collections.disjoint(tags, icon.getTags())) && hasText(icon);
	}

	private boolean hasText(LibraryEntry icon) {
		if (text.isBlank()) {
			return true;
		}
		List<String> texts = Stream
				.of(List.of(icon.getName(), icon.getBaseName()), icon.getCategories(), icon.getTags())
				.flatMap(List::stream).map(each -> each.toLowerCase(Locale.ROOT)).toList();
		return Arrays.stream(text.strip().toLowerCase(Locale.ROOT).split("\\s+"))
				.allMatch(word -> texts.stream().anyMatch(each -> each.contains(word)));
	}
}

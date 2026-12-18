/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import com.humanfactor.emf.vernacular.edit.file.FileRenames;
import com.humanfactor.emf.vernacular.model.ActionSettings;
import com.humanfactor.emf.vernacular.model.ClassSettings;
import com.humanfactor.emf.vernacular.model.DecoratorSettings;
import com.humanfactor.emf.vernacular.model.DiagramSettings;
import com.humanfactor.emf.vernacular.model.EdgeSettings;
import com.humanfactor.emf.vernacular.model.FeatureColumn;
import com.humanfactor.emf.vernacular.model.FeatureSettings;
import com.humanfactor.emf.vernacular.model.NavigatorTab;
import com.humanfactor.emf.vernacular.model.NodeSettings;
import com.humanfactor.emf.vernacular.model.VernacularFactory;
import com.humanfactor.emf.vernacular.model.VernacularModel;

/**
 * Renaming the names a Vernacular model file uses, as a model's migrators map
 * them (Update to Current Model Version).
 */
class FileRenamesTest {

	private static final VernacularFactory FILES = VernacularFactory.eINSTANCE;

	private EPackage library;
	private EClass writer;
	private EClass book;

	/** Class renames and feature renames, by "Class/feature"; a null value maps to none. */
	private Map<String, String> renames;

	@BeforeEach
	void setUp() {
		library = EcoreFactory.eINSTANCE.createEPackage();
		library.setName("library");
		library.setNsURI("http://example.org/library/1.0.0");
		writer = eClass("Writer");
		book = eClass("Book");
		EClass shelf = eClass("Shelf");
		attribute(writer, "fullName");
		attribute(writer, "name");
		attribute(book, "pageCount");
		attribute(book, "name");
		attribute(book, "lost");
		reference(book, "author", writer, false);
		reference(writer, "books", book, false);
		reference(shelf, "books", book, true);
		renames = Map.of("Writer", "Author", "Writer/fullName", "name", "Writer/name", "nickname",
				"Book/pageCount", "pages");
	}

	private FileRenames.Mapping mapping() {
		return new FileRenames.Mapping() {

			@Override
			public String className(EClass sourceClass) {
				return renames.containsKey(sourceClass.getName()) ? renames.get(sourceClass.getName())
						: sourceClass.getName();
			}

			@Override
			public String featureName(EStructuralFeature sourceFeature) {
				String key = sourceFeature.getEContainingClass().getName() + "/" + sourceFeature.getName();
				return renames.containsKey(key) ? renames.get(key) : sourceFeature.getName();
			}
		};
	}

	@Test
	void namesStandingAloneAreMappedExactly() {
		VernacularModel file = file();
		ClassSettings writerSettings = classSettings(file, "Writer");
		FeatureSettings fullName = FILES.createFeatureSettings();
		fullName.setName("fullName");
		FeatureSettings name = FILES.createFeatureSettings();
		name.setName("name");
		writerSettings.getFeatures().addAll(List.of(fullName, name));

		FileRenames.Result result = FileRenames.apply(file, library, mapping());

		assertEquals("Author", writerSettings.getName());
		assertEquals("name", fullName.getName(), "Writer.fullName became name");
		assertEquals("nickname", name.getName(), "Writer.name became nickname: exact, though Book.name stays");
		assertEquals(List.of(), result.unmapped());
		assertTrue(result.renamed().contains("Writer.fullName: fullName -> name"), result.renamed().toString());
	}

	@Test
	void templatesRenameOnlyTheNamesInsideBraces() {
		VernacularModel file = file();
		ClassSettings settings = classSettings(file, "Book");
		settings.setLabel("pageCount: {pageCount}[ \\{pageCount\\} by {author.fullName}]");
		settings.setTooltip("<bold>{^(Writer).fullName}</bold>");

		FileRenames.apply(file, library, mapping());

		assertEquals("pageCount: {pages}[ \\{pageCount\\} by {author.name}]", settings.getLabel(),
				"text outside braces and escaped braces stay");
		assertEquals("<bold>{^(Author).name}</bold>", settings.getTooltip());
	}

	@Test
	void conditionsKeepPreferencesValuesAndKeywords() {
		VernacularModel file = file();
		ClassSettings settings = classSettings(file, "Book");
		DecoratorSettings decorator = FILES.createDecoratorSettings();
		decorator.setCondition("not lost and pageCount or $pageCount = pageCount");
		settings.getDecorators().add(decorator);
		ActionSettings action = FILES.createActionSettings();
		action.setValues("pageCount = 0, lost = true");
		action.setCondition("any author.books: pageCount");
		settings.getActions().add(action);

		FileRenames.apply(file, library, mapping());

		assertEquals("not lost and pages or $pageCount = pageCount", decorator.getCondition());
		assertEquals("pages = 0, lost = true", action.getValues());
		assertEquals("any author.books: pages", action.getCondition());
	}

	@Test
	void pathsInColumnsNavigatorAndDiagramsAreRenamed() {
		VernacularModel file = file();
		ClassSettings settings = classSettings(file, "Shelf");
		FeatureColumn column = FILES.createFeatureColumn();
		column.setFeature("books.author.fullName");
		settings.getColumns().add(column);
		NavigatorTab tab = FILES.createNavigatorTab();
		tab.getReferences().add("books");
		settings.getNavigator().add(tab);
		DiagramSettings diagram = FILES.createDiagramSettings();
		diagram.setName("Writers");
		NodeSettings node = FILES.createNodeSettings();
		node.setPath("books.author");
		node.setType("Writer");
		diagram.getNodes().add(node);
		EdgeSettings edge = FILES.createEdgeSettings();
		edge.setSource("Writer");
		edge.setReference("books");
		diagram.getEdges().add(edge);
		settings.getDiagrams().add(diagram);
		FeatureSettings books = FILES.createFeatureSettings();
		books.setName("books");
		books.setOrder("pageCount descending");
		settings.getFeatures().add(books);

		FileRenames.apply(file, library, mapping());

		assertEquals("books.author.name", column.getFeature());
		assertEquals(List.of("books"), tab.getReferences());
		assertEquals("Author", node.getType());
		assertEquals("Author", edge.getSource());
		assertEquals("pages descending", books.getOrder());
	}

	@Test
	void aNameThatMapsToDifferentNamesIsListedAndLeft() {
		VernacularModel file = file();
		ClassSettings settings = classSettings(file, "Book");
		settings.setLabel("{name}");

		FileRenames.Result result = FileRenames.apply(file, library, mapping());

		assertEquals("{name}", settings.getLabel(), "Writer.name became nickname, Book.name stayed");
		assertEquals(1, result.unmapped().size(), result.unmapped().toString());
		assertTrue(result.unmapped().get(0).startsWith("Book.label: features named name map to different names"),
				result.unmapped().get(0));
	}

	@Test
	void aNameThatMapsToNoneIsListedAndLeft() {
		renames = new HashMap<>();
		renames.put("Book/lost", null);
		VernacularModel file = file();
		ClassSettings settings = classSettings(file, "Book");
		FeatureSettings lost = FILES.createFeatureSettings();
		lost.setName("lost");
		settings.getFeatures().add(lost);
		settings.setLabel("{lost}");

		FileRenames.Result result = FileRenames.apply(file, library, mapping());

		assertEquals("lost", lost.getName());
		assertEquals("{lost}", settings.getLabel());
		assertEquals(List.of("Book.label: lost maps to no feature", "Book.lost: lost maps to no feature"),
				result.unmapped());
	}

	private VernacularModel file() {
		VernacularModel file = FILES.createVernacularModel();
		file.setPackageURI("http://example.org/library");
		file.setModelVersion("1.0.0");
		return file;
	}

	private static ClassSettings classSettings(VernacularModel file, String name) {
		ClassSettings settings = FILES.createClassSettings();
		settings.setName(name);
		file.getClasses().add(settings);
		return settings;
	}

	private EClass eClass(String name) {
		EClass eClass = EcoreFactory.eINSTANCE.createEClass();
		eClass.setName(name);
		library.getEClassifiers().add(eClass);
		return eClass;
	}

	private static void attribute(EClass owner, String name) {
		EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
		attribute.setName(name);
		attribute.setEType(name.equals("lost") ? EcorePackage.Literals.EBOOLEAN : EcorePackage.Literals.ESTRING);
		owner.getEStructuralFeatures().add(attribute);
	}

	private static void reference(EClass owner, String name, EClass type, boolean containment) {
		EReference reference = EcoreFactory.eINSTANCE.createEReference();
		reference.setName(name);
		reference.setEType(type);
		reference.setContainment(containment);
		reference.setUpperBound(name.equals("books") ? -1 : 1);
		owner.getEStructuralFeatures().add(reference);
	}
}

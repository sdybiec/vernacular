/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.app.tests;

import static com.humanfactor.emf.vernacular.app.tests.CambiumLibrary.file;
import static com.humanfactor.emf.vernacular.app.tests.CambiumLibrary.presentation;
import static com.humanfactor.emf.vernacular.app.tests.CambiumLibrary.values;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.List;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.edit.PresentationAdapterFactory;
import com.humanfactor.emf.vernacular.edit.behavior.Behavior;
import com.humanfactor.emf.vernacular.edit.diagram.Diagrams;
import com.humanfactor.emf.vernacular.edit.file.VernacularFiles;
import com.humanfactor.emf.vernacular.expression.path.ModelPackages;
import com.humanfactor.emf.vernacular.expression.path.ModelPath;

/** A model of more than one package, both ways: nested in one {@code .ecore}, and in files of their own. */
class SeveralPackagesTest {

	@TempDir
	Path folder;

	@ParameterizedTest
	@ValueSource(strings = { CambiumLibrary.NESTED, CambiumLibrary.SEPARATE })
	void listsAModelsPackages(String version) {
		CambiumLibrary m = new CambiumLibrary(version);
		assertEquals(List.of(m.library, m.people), ModelPackages.of(m.library));
		assertTrue(ModelPackages.descendants(m.libraryClass).contains(m.person));
	}

	@ParameterizedTest
	@ValueSource(strings = { CambiumLibrary.NESTED, CambiumLibrary.SEPARATE })
	void eachPackageHasItsOwnFile(String version) throws Exception {
		CambiumLibrary m = new CambiumLibrary(version);
		VernacularFiles.register(m.library, List.of(file(m.library, "<language name=\"Library\" displayName=\"Branch\"/>"
				+ "<navigation name=\"Book\"><filters name=\"No Pages\" condition=\"category = Mystery\"/></navigation>")));
		VernacularFiles.register(m.people, List.of(file(m.people,
				"<language name=\"Person\" label=\"{firstName} of {^(Library).name}\"/>"
						+ "<navigation name=\"Person\"><filters name=\"Members Only\" condition=\"gender = male\"/></navigation>")));
		PresentationAdapterFactory items = presentation(Presentation.fromAnnotations());
		ModelDocument document = m.open(folder, items);
		try {
			assertEquals("Ben of Project Gutenberg eBook Library",
					items.getText(values(document.getRoot(), m.patrons).get(1)));
			assertEquals(List.of("No Pages", "Members Only"),
					items.getPresentation().getFilters(m.library).stream().map(filter -> filter.name()).toList());
		} finally {
			document.close();
		}
	}

	@ParameterizedTest
	@ValueSource(strings = { CambiumLibrary.NESTED, CambiumLibrary.SEPARATE })
	void behaviorTakesEffectInEveryPackageItRegistersFor(String version) throws Exception {
		CambiumLibrary m = new CambiumLibrary(version);
		EAttribute library = EcoreFactory.eINSTANCE.createEAttribute();
		library.setName("library");
		library.setEType(EcorePackage.Literals.ESTRING);
		library.setDerived(true);
		library.setTransient(true);
		library.setVolatile(true);
		library.setChangeable(false);
		m.person.getEStructuralFeatures().add(library);
		EStructuralFeature name = m.libraryClass.getEStructuralFeature("name");
		PresentationAdapterFactory items = presentation(Presentation.fromAnnotations());
		ModelDocument document = m.open(folder, items);
		Behavior behavior = Behavior.create().derived(library, person -> person.eContainer().eGet(name),
				"^(Library).name");
		try {
			assertEquals(List.of(), document.setBehavior(behavior));
			EObject person = values(document.getRoot(), m.patrons).get(0);
			assertEquals("Project Gutenberg eBook Library", person.eGet(library));
			assertSame(behavior, Behavior.of(person));
		} finally {
			document.close();
		}
		Behavior.uninstall(m.library);
		assertEquals(null, Behavior.of(m.person));
	}

	@ParameterizedTest
	@ValueSource(strings = { CambiumLibrary.NESTED, CambiumLibrary.SEPARATE })
	void diagramsNameClassesOfOtherPackages(String version) {
		CambiumLibrary m = new CambiumLibrary(version);
		String diagram = "<diagrams name=\"Library\"><diagrams name=\"People\"><nodes path=\"patrons\" type=\"%s\"/>"
				+ "</diagrams></diagrams>";
		assertEquals(List.of(), VernacularFiles.problems(m.library, List.of(file(m.library, diagram.formatted("Person")))));
		assertEquals(List.of(), VernacularFiles.problems(m.library,
				List.of(file(m.library, diagram.formatted(m.people.getName() + ".Person")))));
		assertEquals("Library's diagram 'People': " + m.library.getName() + " has no class 'Persn'; did you mean 'Person'?",
				VernacularFiles.problems(m.library, List.of(file(m.library, diagram.formatted("Persn")))).get(0).message());
		assertSame(m.person, Diagrams.parse(m.libraryClass, "People: nodes patrons as Person").get(0).nodes().get(0)
				.objectClass());
	}

	@ParameterizedTest
	@ValueSource(strings = { CambiumLibrary.NESTED, CambiumLibrary.SEPARATE })
	void aNameSeveralPackagesHaveIsWrittenWithItsPackages(String version) {
		CambiumLibrary m = new CambiumLibrary(version);
		EPackage other = EcoreFactory.eINSTANCE.createEPackage();
		other.setName("staff");
		EClass employee = EcoreFactory.eINSTANCE.createEClass();
		employee.setName("Person");
		employee.getESuperTypes().add(m.person);
		other.getEClassifiers().add(employee);
		m.library.getESubpackages().add(other);
		assertSame(employee, ModelPackages.find(m.library, "staff.Person"));
		assertEquals("staff.Person", ModelPackages.nameOf(m.library, employee));
		IllegalArgumentException e = org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
				() -> ModelPackages.find(m.library, "Person"));
		assertTrue(e.getMessage().contains("several packages have a class 'Person'"), e.getMessage());
		assertSame(m.person, ModelPackages.find(m.people, "Person"));
		// A subclass in another package can be below a library too.
		assertTrue(ModelPackages.descendants(m.libraryClass).contains(employee));
	}

	/** Packages made apart, as code can, find each other once a document or a behavior has connected them. */
	@org.junit.jupiter.api.Test
	void connectsPackagesThatWereNotLoadedTogether() {
		CambiumLibrary m = new CambiumLibrary(CambiumLibrary.SEPARATE);
		m.library.eResource().getResourceSet().getResources().clear();
		assertEquals("Person is never contained, so '^' reaches nothing", org.junit.jupiter.api.Assertions
				.assertThrows(IllegalArgumentException.class, () -> ModelPath.parse(m.person, "^.name")).getMessage());
		ModelPackages.connect(m.library);
		assertEquals("^.name", ModelPath.parse(m.person, "^.name").toString());
	}
}

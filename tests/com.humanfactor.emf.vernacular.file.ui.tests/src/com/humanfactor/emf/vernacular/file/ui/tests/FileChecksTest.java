/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.file.ui.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IFolder;
import org.eclipse.core.resources.IMarker;
import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.IResource;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.IPath;
import org.eclipse.core.runtime.jobs.Job;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import com.humanfactor.emf.vernacular.file.ui.FileCheckJob;
import com.humanfactor.emf.vernacular.file.ui.FileChecks;

/** Checking Vernacular model files against the workspace's models, as problem markers. */
class FileChecksTest {

	private IProject project;

	@BeforeEach
	void createProject() throws CoreException {
		project = ResourcesPlugin.getWorkspace().getRoot().getProject("file.checks.test");
		project.create(null);
		project.open(null);
	}

	@AfterEach
	void deleteProject() throws CoreException {
		FileCheckJob.uninstall();
		project.delete(true, true, null);
	}

	@Test
	void aCorrectFileHasNoMarkers() throws Exception {
		model("2.0.0", "title");
		IFile file = vernacular("2.0.0", "Book", "title");
		FileChecks.check(file);
		assertEquals(List.of(), markers(file));
	}

	@Test
	void eachMistakeIsMarkedOnItsLineWithASuggestion() throws Exception {
		model("2.0.0", "title");
		IFile file = vernacular("2.0.0", "Bok", "title");
		FileChecks.check(file);
		List<String> markers = markers(file);
		assertEquals(1, markers.size(), markers::toString);
		assertTrue(markers.get(0).startsWith("error, line 5: There is no class 'Bok'"), markers::toString);
		assertTrue(markers.get(0).endsWith("did you mean 'Book'?"), markers::toString);
	}

	@Test
	void aFeatureMistakeIsMarkedOnTheFeaturesLine() throws Exception {
		model("2.0.0", "title");
		IFile file = vernacular("2.0.0", "Book", "titel");
		FileChecks.check(file);
		List<String> markers = markers(file);
		assertEquals(1, markers.size(), markers::toString);
		assertTrue(markers.get(0).startsWith("error, line 6: Book has no feature 'titel'"), markers::toString);
	}

	@Test
	void aMistakeIsMarkedInTheContextItIsIn() throws Exception {
		model("2.0.0", "title");
		String text = new String(vernacularText("2.0.0", "Book", "titel"), StandardCharsets.UTF_8).replace(
				"  <forms name=\"Book\">", "  <language name=\"Book\" label=\"{title}\"/>\n  <forms name=\"Book\">");
		IFile file = file("app/shelf.vernacular", text.getBytes(StandardCharsets.UTF_8));
		FileChecks.check(file);
		List<String> markers = markers(file);
		assertEquals(1, markers.size(), markers::toString);
		assertTrue(markers.get(0).startsWith("error, line 7: Book has no feature 'titel'"), markers::toString);
	}

	@Test
	void theNewestModelVersionInTheWorkspaceIsUsed() throws Exception {
		model("1.0.0", "name");
		model("10.0.0", "title");
		model("2.0.0", "title");
		IFile file = vernacular("2.0.0", "Book", "title");
		FileChecks.check(file);
		assertEquals(List.of("warning, line 1: This file was checked against model version 2.0.0, but the model is "
				+ "at 10.0.0; update it with ModelEvolution.updateFile, which renames what the model renamed"),
				markers(file));
	}

	/** A shop contains the shelf's books, so a path from a book can go up to a shop in another file. */
	@Test
	void aPathGoesUpToAModelInAnotherFile() throws Exception {
		file("model/shelf.ecore", ecoreText("1.0.0", "title"));
		file("shop/shop.ecore", """
				<?xml version="1.0" encoding="UTF-8"?>
				<ecore:EPackage xmi:version="2.0" xmlns:xmi="http://www.omg.org/XMI"
				    xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
				    xmlns:ecore="http://www.eclipse.org/emf/2002/Ecore" name="shop"
				    nsURI="http://www.example.org/shop/1.0.0" nsPrefix="shop">
				  <eClassifiers xsi:type="ecore:EClass" name="Shop">
				    <eStructuralFeatures xsi:type="ecore:EAttribute" name="city"
				        eType="ecore:EDataType http://www.eclipse.org/emf/2002/Ecore#//EString"/>
				    <eStructuralFeatures xsi:type="ecore:EReference" name="books" upperBound="-1" containment="true"
				        eType="ecore:EClass ../model/shelf.ecore#//Book"/>
				  </eClassifiers>
				</ecore:EPackage>
				""".getBytes(StandardCharsets.UTF_8));
		String text = new String(vernacularText("1.0.0", "Book", "title"), StandardCharsets.UTF_8);
		String label = "<language name=\"Book\" label=\"{title} in {^(Shop).%s}\"/>\n  <forms name";
		IFile right = file("model/shelf.vernacular",
				text.replace("<forms name", label.formatted("city")).getBytes(StandardCharsets.UTF_8));
		IFile wrong = file("model/wrong.vernacular",
				text.replace("<forms name", label.formatted("town")).getBytes(StandardCharsets.UTF_8));
		FileChecks.check(right);
		FileChecks.check(wrong);
		assertEquals(List.of(), markers(right));
		List<String> mistakes = markers(wrong);
		assertEquals(1, mistakes.size());
		assertTrue(mistakes.get(0).contains("Shop has no feature 'town'"), mistakes::toString);
	}

	@Test
	void aFileWhoseModelIsNotInTheWorkspaceIsNotChecked() throws Exception {
		IFile file = vernacular("2.0.0", "Bok", "titel");
		FileChecks.check(file);
		assertEquals(List.of("info, line 4: No model in the workspace has package http://www.example.org/shelf, "
				+ "so this file isn't checked"), markers(file));
	}

	@Test
	void filesAreCheckedAgainWhenTheyOrTheirModelChange() throws Exception {
		IFile file = vernacular("2.0.0", "Book", "title");
		FileCheckJob.install();
		join();
		assertEquals(1, markers(file).size(), "no model yet");

		IFile ecore = model("2.0.0", "name");
		join();
		List<String> wrongFeature = markers(file);
		assertTrue(wrongFeature.get(0).contains("Book has no feature 'title'"), wrongFeature::toString);

		ecore.setContents(new ByteArrayInputStream(ecoreText("2.0.0", "title")), true, false, null);
		join();
		assertEquals(List.of(), markers(file), "the model now has the feature");

		file.setContents(new ByteArrayInputStream(vernacularText("2.0.0", "Bok", "title")), true, false, null);
		join();
		List<String> wrongClass = markers(file);
		assertTrue(wrongClass.get(0).contains("'Bok'"), wrongClass::toString);
	}

	private static void join() throws InterruptedException {
		Thread.sleep(300);
		Job.getJobManager().join(FileCheckJob.FAMILY, null);
	}

	private List<String> markers(IFile file) throws CoreException {
		return Arrays.stream(file.findMarkers(FileChecks.MARKER, false, IResource.DEPTH_ZERO))
				.sorted(Comparator.comparing(marker -> marker.getAttribute(IMarker.MESSAGE, "")))
				.map(marker -> severity(marker.getAttribute(IMarker.SEVERITY, -1)) + ", line "
						+ marker.getAttribute(IMarker.LINE_NUMBER, -1) + ": " + marker.getAttribute(IMarker.MESSAGE, ""))
				.toList();
	}

	private static String severity(int severity) {
		return switch (severity) {
		case IMarker.SEVERITY_ERROR -> "error";
		case IMarker.SEVERITY_WARNING -> "warning";
		default -> "info";
		};
	}

	private IFile model(String version, String feature) throws CoreException {
		return file("model/versions/" + version + "/shelf.ecore", ecoreText(version, feature));
	}

	private IFile vernacular(String version, String className, String feature) throws CoreException {
		return file("app/shelf.vernacular", vernacularText(version, className, feature));
	}

	private static byte[] ecoreText(String version, String feature) {
		return ("""
				<?xml version="1.0" encoding="UTF-8"?>
				<ecore:EPackage xmi:version="2.0" xmlns:xmi="http://www.omg.org/XMI"
				    xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
				    xmlns:ecore="http://www.eclipse.org/emf/2002/Ecore" name="shelf"
				    nsURI="http://www.example.org/shelf/%s" nsPrefix="shelf">
				  <eClassifiers xsi:type="ecore:EClass" name="Book">
				    <eStructuralFeatures xsi:type="ecore:EAttribute" name="%s"
				        eType="ecore:EDataType http://www.eclipse.org/emf/2002/Ecore#//EString"/>
				  </eClassifiers>
				</ecore:EPackage>
				""".formatted(version, feature)).getBytes(StandardCharsets.UTF_8);
	}

	private static byte[] vernacularText(String version, String className, String feature) {
		return ("""
				<?xml version="1.0" encoding="UTF-8"?>
				<vernacular:VernacularModel xmi:version="2.0" xmlns:xmi="http://www.omg.org/XMI"
				    xmlns:vernacular="http://www.humanfactor.com/vernacular/file/1.0"
				    packageURI="http://www.example.org/shelf" modelVersion="%s">
				  <forms name="%s">
				    <features name="%s" editor="multiLine"/>
				  </forms>
				</vernacular:VernacularModel>
				""".formatted(version, className, feature)).getBytes(StandardCharsets.UTF_8);
	}

	private IFile file(String path, byte[] contents) throws CoreException {
		IPath full = IPath.fromOSString(path);
		for (int i = 1; i < full.segmentCount(); i++) {
			IFolder folder = project.getFolder(full.uptoSegment(i));
			if (!folder.exists()) {
				folder.create(true, true, null);
			}
		}
		IFile file = project.getFile(full);
		file.create(new ByteArrayInputStream(contents), true, null);
		return file;
	}
}

/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.emfstore.tests;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

import org.eclipse.core.runtime.NullProgressMonitor;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.emfstore.client.ESLocalProject;
import org.eclipse.emf.emfstore.client.ESWorkspaceProvider;
import org.eclipse.emf.emfstore.client.util.RunESCommand;
import org.eclipse.emf.emfstore.migration.cambium.CambiumMigrator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.humanfactor.emf.vernacular.app.ModelEvolution;

/**
 * The versions an application registers in code reach EMFStore's Cambium
 * migrator, which upgrades the local copies of its projects.
 */
class LocalCopyUpgradeTest {

	private static final String V1 = "http://www.humanfactor.com/vernacular/emfstore/shelf/1.0.0";
	private static final String V2 = "http://www.humanfactor.com/vernacular/emfstore/shelf/2.0.0";

	@TempDir
	Path folder;

	@Test
	void aModelEvolutionUpgradesLocalCopies() throws Exception {
		Path versions = folder.resolve("versions");
		writeVersion(versions, "1.0.0", V1, "caption");
		writeVersion(versions, "2.0.0", V2, "title");
		ModelEvolution.builder(URI.createFileURI(versions + "/"), "shelf").versions("1.0.0", "2.0.0")
				.migrator(ModelEvolution.renaming(V1, V2, "Shelf/caption:title")).build().register();

		// As an earlier version of the application left it.
		Path copy = Files.createDirectory(folder.resolve("ps-1")).resolve("project.ecp");
		Files.copy(localCopy(), copy);
		assertTrue(Files.readString(copy).contains("caption=\"History\""), Files.readString(copy));

		CambiumMigrator migrator = new CambiumMigrator();
		Set<URI> copies = Set.of(URI.createFileURI(copy.toString()));
		assertFalse(migrator.needsMigration(copies).isEmpty(), "EMFStore's migrator should know the versions");
		migrator.migrate(copies, new NullProgressMonitor());

		String upgraded = Files.readString(copy);
		assertTrue(upgraded.contains(V2) && upgraded.contains("title=\"History\""), upgraded);
	}

	/** The file of a project with a shelf of version 1.0.0 in it. */
	private static Path localCopy() throws Exception {
		EPackage old = EPackage.Registry.INSTANCE.getEPackage(V1);
		EClass shelf = (EClass) old.getEClassifier("Shelf");
		EObject history = EcoreUtil.create(shelf);
		history.eSet(shelf.getEStructuralFeature("caption"), "History");
		ESLocalProject project = ESWorkspaceProvider.INSTANCE.getWorkspace().createLocalProject("Shelves");
		RunESCommand.run(() -> {
			project.getModelElements().add(history);
			return null;
		});
		project.save();
		Resource resource = history.eResource();
		return Path.of(resource.getResourceSet().getURIConverter().normalize(resource.getURI()).toFileString());
	}

	private static void writeVersion(Path versions, String version, String nsURI, String attribute) throws IOException {
		Files.writeString(Files.createDirectories(versions.resolve(version)).resolve("shelf.ecore"), """
				<?xml version="1.0" encoding="UTF-8"?>
				<ecore:EPackage xmi:version="2.0" xmlns:xmi="http://www.omg.org/XMI" xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
				    xmlns:ecore="http://www.eclipse.org/emf/2002/Ecore" name="shelf" nsURI="%s" nsPrefix="shelf">
				  <eClassifiers xsi:type="ecore:EClass" name="Shelf">
				    <eStructuralFeatures xsi:type="ecore:EAttribute" name="%s" eType="ecore:EDataType http://www.eclipse.org/emf/2002/Ecore#//EString"/>
				  </eClassifiers>
				</ecore:EPackage>
				""".formatted(nsURI, attribute));
	}
}

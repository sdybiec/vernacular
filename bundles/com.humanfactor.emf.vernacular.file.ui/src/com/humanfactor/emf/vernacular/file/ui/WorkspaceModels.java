/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.file.ui;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IResource;
import org.eclipse.core.resources.IWorkspaceRoot;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.resource.ResourceSet;
import org.eclipse.emf.ecore.resource.impl.ResourceSetImpl;
import org.eclipse.emf.ecore.xmi.impl.EcoreResourceFactoryImpl;

import com.humanfactor.emf.vernacular.edit.file.VernacularFiles;

/**
 * The packages in the workspace's {@code .ecore} files, kept until one
 * changes. They are read together, so that a package used by another file's
 * classes is the same one there, and finds them.
 * <p>
 * EMF computes parts of a package when they are first asked for, so packages
 * must not be shared between threads: the checks, which run in a job, and the
 * workbench's editors each have their own.
 */
public final class WorkspaceModels {

	private final Map<IFile, Cached> models = new HashMap<>();

	private record Cached(long stamp, List<EPackage> packages) {
	}

	/** Forgets what was read, so it is read again. */
	public synchronized void forget() {
		models.clear();
	}

	/**
	 * The package that a model file naming {@code packageURI} describes, at the
	 * newest model version in the workspace, or {@code null} if there is none.
	 */
	public synchronized EPackage newest(String packageURI) throws CoreException {
		if (packageURI == null) {
			return null;
		}
		EPackage newest = null;
		for (Cached read : read(files("ecore"))) {
			for (EPackage ePackage : read.packages()) {
				if (packageURI.equals(VernacularFiles.packageURI(ePackage)) && (newest == null
						|| VernacularFiles.compareVersions(version(ePackage), version(newest)) > 0)) {
					newest = ePackage;
				}
			}
		}
		return newest;
	}

	private static String version(EPackage ePackage) {
		String version = VernacularFiles.modelVersion(ePackage);
		return version == null ? "0" : version;
	}

	private List<Cached> read(List<IFile> ecores) {
		boolean current = models.keySet().equals(Set.copyOf(ecores)) && ecores.stream()
				.allMatch(ecore -> models.get(ecore).stamp() == ecore.getModificationStamp());
		if (!current) {
			models.clear();
			ResourceSet resourceSet = new ResourceSetImpl();
			resourceSet.getResourceFactoryRegistry().getExtensionToFactoryMap().put("ecore",
					new EcoreResourceFactoryImpl());
			for (IFile ecore : ecores) {
				models.put(ecore, new Cached(ecore.getModificationStamp(), packages(resourceSet, ecore)));
			}
		}
		return ecores.stream().map(models::get).toList();
	}

	private static List<EPackage> packages(ResourceSet resourceSet, IFile ecore) {
		List<EPackage> packages = new ArrayList<>();
		try {
			resourceSet.getResource(uri(ecore), true).getAllContents().forEachRemaining(object -> {
				if (object instanceof EPackage ePackage) {
					packages.add(ePackage);
				}
			});
		} catch (RuntimeException e) {
			// A model that can't be read describes nothing; the Ecore editor reports why.
		}
		return packages;
	}

	/** The workspace's files with an extension, except those a build derives. */
	public static List<IFile> files(String extension) throws CoreException {
		List<IFile> files = new ArrayList<>();
		IWorkspaceRoot root = ResourcesPlugin.getWorkspace().getRoot();
		root.accept(resource -> {
			if (resource.getType() == IResource.FILE && extension.equals(resource.getFileExtension())) {
				files.add((IFile) resource);
			}
			return resource.getType() == IResource.ROOT || resource.isAccessible()
					&& !resource.isDerived() && !resource.isTeamPrivateMember();
		});
		return files;
	}

	/** The URI EMF reads and saves a workspace file by. */
	public static URI uri(IFile file) {
		return URI.createPlatformResourceURI(file.getFullPath().toString(), true);
	}
}

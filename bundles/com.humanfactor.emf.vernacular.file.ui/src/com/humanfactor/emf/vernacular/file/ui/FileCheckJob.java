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

import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;

import org.eclipse.core.resources.IContainer;
import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IResource;
import org.eclipse.core.resources.IResourceChangeEvent;
import org.eclipse.core.resources.IResourceChangeListener;
import org.eclipse.core.resources.IResourceDelta;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.resources.WorkspaceJob;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.Status;
import com.humanfactor.emf.vernacular.edit.file.VernacularFiles;

/**
 * Checks Vernacular model files again as the workspace changes: a file when
 * it, one beside it or an image below its folder changes, and every file when
 * an {@code .ecore} changes, in the background.
 */
public final class FileCheckJob extends WorkspaceJob implements IResourceChangeListener {

	/** The family of this job, to wait for its checks. */
	public static final Object FAMILY = FileCheckJob.class;

	/** What images can be, as model files name them. */
	private static final Set<String> IMAGES = Set.of("svg", "png", "gif", "jpg", "jpeg", "ico", "bmp");

	private static FileCheckJob instance;

	private final Set<IFile> pending = new LinkedHashSet<>();
	private boolean all;

	private FileCheckJob() {
		super("Checking Vernacular model files");
		setSystem(true);
		setRule(ResourcesPlugin.getWorkspace().getRuleFactory().markerRule(ResourcesPlugin.getWorkspace().getRoot()));
	}

	/**
	 * Starts checking as the workspace changes, and checks every file once,
	 * if this hasn't started yet.
	 */
	public static synchronized void install() {
		if (instance == null) {
			instance = new FileCheckJob();
			ResourcesPlugin.getWorkspace().addResourceChangeListener(instance, IResourceChangeEvent.POST_CHANGE);
			instance.checkAll();
		}
	}

	/** Stops checking as the workspace changes. */
	public static synchronized void uninstall() {
		if (instance != null) {
			ResourcesPlugin.getWorkspace().removeResourceChangeListener(instance);
			instance.cancel();
			instance = null;
		}
	}

	private synchronized void checkAll() {
		all = true;
		schedule(100);
	}

	@Override
	public void resourceChanged(IResourceChangeEvent event) {
		Set<IFile> changed = new LinkedHashSet<>();
		boolean[] models = { false };
		try {
			event.getDelta().accept(delta -> {
				boolean onlyMarkers = delta.getKind() == IResourceDelta.CHANGED
						&& (delta.getFlags() & ~IResourceDelta.MARKERS) == 0;
				if (delta.getResource() instanceof IFile file && !onlyMarkers) {
					String extension = file.getFileExtension() == null ? "" : file.getFileExtension().toLowerCase(Locale.ROOT);
					if (file.isDerived(IResource.CHECK_ANCESTORS)) {
						return true; // what a build copied isn't checked
					}
					if (VernacularFiles.FILE_EXTENSION.equals(extension)) {
						// The files beside it may use its palette.
						changed.addAll(FileChecks.filesBeside(file.getParent()));
					} else if (IMAGES.contains(extension)) {
						for (IContainer folder = file.getParent(); folder != null; folder = folder.getParent()) {
							changed.addAll(FileChecks.filesBeside(folder));
						}
					} else if ("ecore".equals(extension)) {
						FileChecks.forget();
						models[0] = true;
					}
				}
				return true;
			});
		} catch (CoreException e) {
			models[0] = true;
		}
		if (models[0]) {
			checkAll();
		} else if (!changed.isEmpty()) {
			synchronized (this) {
				pending.addAll(changed);
				schedule(100);
			}
		}
	}

	@Override
	public IStatus runInWorkspace(IProgressMonitor monitor) throws CoreException {
		Set<IFile> files;
		boolean everything;
		synchronized (this) {
			files = new LinkedHashSet<>(pending);
			everything = all;
			pending.clear();
			all = false;
		}
		if (everything) {
			FileChecks.checkAll();
		} else {
			for (IFile file : files) {
				if (monitor.isCanceled()) {
					return Status.CANCEL_STATUS;
				}
				FileChecks.check(file);
			}
		}
		return Status.OK_STATUS;
	}

	@Override
	public boolean belongsTo(Object family) {
		return family == FAMILY;
	}
}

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

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

import org.eclipse.core.commands.AbstractHandler;
import org.eclipse.core.commands.ExecutionEvent;
import org.eclipse.core.commands.ExecutionException;
import org.eclipse.core.resources.IContainer;
import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IResource;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.Adapters;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.IPath;
import org.eclipse.emf.common.util.URI;
import org.eclipse.jface.dialogs.InputDialog;
import org.eclipse.jface.dialogs.MessageDialog;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.window.Window;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.ui.handlers.HandlerUtil;
import com.humanfactor.emf.vernacular.edit.file.FileProblem;
import com.humanfactor.emf.vernacular.edit.file.PresentationMove;
import com.humanfactor.emf.vernacular.edit.file.VernacularFiles;

/**
 * Moves the presentation annotations of the selected {@code .ecore} into a
 * Vernacular model file the user names, new or existing, and its domain
 * annotations to the domain source. Only the model's current version is
 * changed: in a folder of model versions, an earlier version is refused.
 */
public class MovePresentationHandler extends AbstractHandler {

	private static final String TITLE = "Move Presentation to Vernacular Model File";
	private static final Pattern VERSION = Pattern.compile("\\d+(\\.\\d+)*");

	@Override
	public Object execute(ExecutionEvent event) throws ExecutionException {
		Shell shell = HandlerUtil.getActiveShell(event);
		IFile ecore = selectedEcore(event);
		if (ecore == null) {
			MessageDialog.openInformation(shell, TITLE, "Select an .ecore file.");
			return null;
		}
		String newer = newerVersion(ecore);
		if (newer != null) {
			MessageDialog.openError(shell, TITLE, ecore.getFullPath() + " is not the model's current version: "
					+ newer + " is newer. Earlier versions keep their annotations.");
			return null;
		}
		InputDialog ask = new InputDialog(shell, TITLE,
				"The Vernacular model file to move the presentation into, new or existing:",
				defaultTarget(ecore).toString(), MovePresentationHandler::validate);
		if (ask.open() != Window.OK) {
			return null;
		}
		IPath target = IPath.fromOSString(ask.getValue().strip());
		PresentationMove.Checked checked;
		try {
			checked = PresentationMove.moveFiles(URI.createPlatformResourceURI(ecore.getFullPath().toString(), true),
					URI.createPlatformResourceURI(target.toString(), true));
			ecore.getParent().refreshLocal(IResource.DEPTH_ONE, null);
			IFile file = ResourcesPlugin.getWorkspace().getRoot().getFile(target);
			file.getParent().refreshLocal(IResource.DEPTH_ONE, null);
		} catch (IOException | CoreException | RuntimeException e) {
			throw new ExecutionException("The presentation was not moved: " + e.getMessage(), e);
		}
		MessageDialog.openInformation(shell, TITLE, summary(checked, target));
		return null;
	}

	private static IFile selectedEcore(ExecutionEvent event) {
		if (HandlerUtil.getCurrentSelection(event) instanceof IStructuredSelection selection
				&& selection.size() == 1) {
			IFile file = Adapters.adapt(selection.getFirstElement(), IFile.class);
			if (file != null && "ecore".equals(file.getFileExtension())) {
				return file;
			}
		}
		return null;
	}

	/**
	 * Returns the newest version folder beside an {@code .ecore} in a version
	 * folder, such as {@code versions/2.0.0/library.ecore}, if it is newer
	 * than the file's own and holds a file of the same name.
	 */
	public static String newerVersion(IFile ecore) {
		IContainer folder = ecore.getParent();
		if (!VERSION.matcher(folder.getName()).matches() || folder.getParent() == null) {
			return null;
		}
		String newest = null;
		try {
			for (IResource sibling : folder.getParent().members()) {
				if (sibling instanceof IContainer other && VERSION.matcher(other.getName()).matches()
						&& other.getFile(IPath.fromOSString(ecore.getName())).exists()
						&& compare(other.getName(), newest == null ? folder.getName() : newest) > 0) {
					newest = other.getName();
				}
			}
		} catch (CoreException e) {
			return null;
		}
		return newest;
	}

	private static int compare(String a, String b) {
		String[] left = a.split("\\.");
		String[] right = b.split("\\.");
		for (int i = 0; i < Math.max(left.length, right.length); i++) {
			int l = i < left.length ? Integer.parseInt(left[i]) : 0;
			int r = i < right.length ? Integer.parseInt(right[i]) : 0;
			if (l != r) {
				return Integer.compare(l, r);
			}
		}
		return 0;
	}

	/** {@code model/<name>.vernacular} in the {@code .ecore}'s project. */
	public static IPath defaultTarget(IFile ecore) {
		String name = ecore.getName().substring(0, ecore.getName().length() - ".ecore".length());
		return ecore.getProject().getFullPath().append("model").append(name + "." + VernacularFiles.FILE_EXTENSION);
	}

	private static String validate(String text) {
		IPath path = IPath.fromOSString(text.strip());
		if (path.segmentCount() < 2 || !VernacularFiles.FILE_EXTENSION.equals(path.getFileExtension())) {
			return "Give a workspace path ending in ." + VernacularFiles.FILE_EXTENSION
					+ ", such as /my.app/model/library.vernacular";
		}
		if (!ResourcesPlugin.getWorkspace().getRoot().getProject(path.segment(0)).isOpen()) {
			return "There is no open project " + path.segment(0);
		}
		return null;
	}

	public static String summary(PresentationMove.Checked checked, IPath target) {
		PresentationMove.Result result = checked.result();
		List<String> lines = new ArrayList<>();
		if (result.isEmpty()) {
			lines.add("The model has no presentation annotations to move.");
		}
		section(lines, "Moved into " + target.lastSegment() + ":", result.moved());
		section(lines, "Moved to the domain source:", result.domain());
		section(lines, "Dropped or left in place:", result.dropped());
		section(lines, "Problems in " + target.lastSegment() + ":",
				checked.problems().stream().map(FileProblem::toString).toList());
		return String.join("\n", lines);
	}

	private static void section(List<String> lines, String heading, List<String> items) {
		if (!items.isEmpty()) {
			if (!lines.isEmpty()) {
				lines.add("");
			}
			lines.add(heading);
			items.forEach(item -> lines.add("  " + item));
		}
	}
}

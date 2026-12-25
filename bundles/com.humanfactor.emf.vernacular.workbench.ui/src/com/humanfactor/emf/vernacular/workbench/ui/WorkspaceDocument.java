/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.workbench.ui;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IResource;
import org.eclipse.core.resources.IResourceChangeEvent;
import org.eclipse.core.resources.IResourceChangeListener;
import org.eclipse.core.resources.IResourceDelta;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.ILog;
import org.eclipse.core.runtime.IPath;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.jface.window.IShellProvider;
import org.eclipse.swt.widgets.Display;
import org.eclipse.ui.IEditorReference;
import org.eclipse.ui.IPartListener2;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.IWorkbenchPart;
import org.eclipse.ui.IWorkbenchPartReference;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.PlatformUI;

import com.humanfactor.emf.bindery.core.EDocumentError;
import com.humanfactor.emf.bindery.core.EDocumentWarningHandler.Decision;
import com.humanfactor.emf.vernacular.app.DocumentListener;
import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.app.SaveCheck;
import com.humanfactor.emf.vernacular.app.SaveParticipant;
import com.humanfactor.emf.vernacular.app.ui.DocumentHost;
import com.humanfactor.emf.vernacular.edit.Interaction;
import com.humanfactor.emf.vernacular.edit.PresentationAdapterFactory;
import com.humanfactor.emf.vernacular.edit.file.VernacularFiles;
import com.humanfactor.emf.vernacular.file.ui.WorkspaceModels;

/**
 * A file open in one of the workbench's editors: its document, which every
 * editor of the file shares, and what becomes of that as the file changes in
 * the workspace. Everything here runs on the display thread.
 */
abstract class WorkspaceDocument {

	/** What an editor does as the file changes around it. */
	interface Listener {

		/** What there is to say about the file changed. */
		void statusChanged();

		/** The file has changed on disk, and there are unsaved changes: ask, now or when the user comes to it. */
		void outOfDate();

		/** The file has another name or place now, or for {@code null}, is gone. */
		void moved(IFile now);
	}

	/** The open documents, by the file or else the address they were opened with. */
	private static final Map<Object, WorkspaceDocument> OPEN = new HashMap<>();
	private static IResourceChangeListener workspaceListener;

	private final IShellProvider shell;
	private final Set<Listener> listeners = new LinkedHashSet<>();
	/** The files read, as they were when last read or saved here. */
	private final Map<IFile, Long> stamps = new HashMap<>();
	private final URI elsewhere;
	private PresentationAdapterFactory adapterFactory;
	private ModelDocument document;
	private IFile file;
	private String failure;
	private boolean missing;
	private boolean outOfDate;
	private boolean asking;
	/** The user chose to keep their changes over what is on disk, so saving needn't ask again. */
	private boolean overwrite;
	private boolean awaitingTables;

	/** The open one for a file or address, or a new one that has read it. */
	static <D extends WorkspaceDocument> D open(Object key, Class<D> type, Supplier<D> create) {
		WorkspaceDocument open = OPEN.get(key);
		if (open == null) {
			if (OPEN.isEmpty()) {
				listenToWorkspace();
			}
			open = create.get();
			OPEN.put(key, open);
			open.load();
		}
		return type.cast(open);
	}

	/**
	 * @param file      the file, or {@code null} for one outside the workspace
	 * @param elsewhere where that is, which is only read
	 */
	WorkspaceDocument(IFile file, URI elsewhere, IShellProvider shell) {
		this.file = file;
		this.elsewhere = elsewhere;
		this.shell = shell;
	}

	/** Sets the document up: how it is shown, what it checks and what it can do. */
	final void setDocument(ModelDocument document, PresentationAdapterFactory adapterFactory) {
		this.document = document;
		this.adapterFactory = adapterFactory;
		document.addSaveParticipant(new SaveParticipant() {
			@Override
			public SaveCheck check(ModelDocument saved) {
				return checkComments();
			}
		});
		document.addListener(new DocumentListener() {
			// The first listener, so views find what the file is about when they hear of it.
			@Override
			public void opened(ModelDocument opened) {
				read();
				track();
			}

			@Override
			public void saved(ModelDocument saved) {
				recordStamps();
				missing = false;
				outOfDate = false;
				overwrite = false;
				listeners.forEach(Listener::statusChanged);
				written();
			}
		});
		DocumentHost.connect(document, shell, com.humanfactor.emf.vernacular.app.ui.Interaction.dialogs());
		document.setWarningHandler(warning -> overwrite && warning.getError() == EDocumentError.CHANGED_ELSEWHERE
				? Decision.CONTINUE
				: DocumentHost.getInteraction(document).answerWarning(shell.getShell(), warning));
	}

	/** Called when the file has been read, before anything shows it. */
	abstract void read();

	/** Called when the file has been written. */
	abstract void written();

	/** What the user should know about the open file, or {@code null}. */
	String getNotice() {
		return missing ? file.getName() + " was moved or deleted. Saving writes it to " + file.getFullPath() + " again."
				: null;
	}

	/** Whether a file can take this one's place when it is moved there. */
	abstract boolean isSameKind(IFile moved);

	/** Called when an {@code .ecore} in the workspace, though not this file, changed. */
	void followModels() {
	}

	/** Whether a file that this document hasn't read, and that changed, makes it out of date. */
	boolean concerns(IFile changed) {
		return false;
	}

	final IShellProvider getShell() {
		return shell;
	}

	/** The file, or {@code null} for one outside the workspace. */
	final IFile getFile() {
		return file;
	}

	final URI getURI() {
		return file == null ? elsewhere : WorkspaceModels.uri(file);
	}

	final String getName() {
		return file == null ? URI.decode(elsewhere.lastSegment()) : file.getName();
	}

	private Object key() {
		return file == null ? elsewhere : file;
	}

	final ModelDocument getDocument() {
		return document;
	}

	/** Why the file couldn't be read, or {@code null}. */
	final String getFailure() {
		return failure;
	}

	/** Tells the editors that what there is to say about the file changed. */
	final void statusChanged() {
		List.copyOf(listeners).forEach(Listener::statusChanged);
	}

	void addListener(Listener listener) {
		listeners.add(listener);
	}

	void removeListener(Listener listener) {
		listeners.remove(listener);
	}

	/**
	 * Closes the file once no part shows it: neither an editor of the file, nor
	 * a table of one of its lists, which may outlive that and hold unsaved
	 * changes.
	 *
	 * @param closing a part that is closing, or {@code null}
	 */
	void closeUnlessShown(IWorkbenchPart closing) {
		if (OPEN.get(key()) != this || !listeners.isEmpty()) {
			return;
		}
		List<IWorkbenchPage> pages = new ArrayList<>();
		for (IWorkbenchWindow window : PlatformUI.getWorkbench().getWorkbenchWindows()) {
			pages.addAll(List.of(window.getPages()));
		}
		pages.removeIf(page -> !isShownIn(page, closing));
		if (pages.isEmpty()) {
			close();
		} else if (!awaitingTables) {
			awaitingTables = true;
			pages.forEach(this::awaitTables);
		}
	}

	private boolean isShownIn(IWorkbenchPage page, IWorkbenchPart closing) {
		for (IEditorReference reference : page.getEditorReferences()) {
			IWorkbenchPart part = reference.getPart(false);
			if (part != null && part != closing && part.getAdapter(ModelDocument.class) == document) {
				return true;
			}
		}
		return false;
	}

	private void awaitTables(IWorkbenchPage page) {
		page.addPartListener(new IPartListener2() {
			@Override
			public void partClosed(IWorkbenchPartReference reference) {
				if (!isShownIn(page, reference.getPart(false))) {
					page.removePartListener(this);
					awaitingTables = false;
					// Later: the part is still closing.
					page.getWorkbenchWindow().getShell().getDisplay().asyncExec(() -> closeUnlessShown(null));
				}
			}
		});
	}

	private void close() {
		document.close();
		OPEN.remove(key(), this);
		if (OPEN.isEmpty() && workspaceListener != null) {
			ResourcesPlugin.getWorkspace().removeResourceChangeListener(workspaceListener);
			workspaceListener = null;
		}
		adapterFactory.dispose();
	}

	// --- reading

	private void load() {
		if (file != null) {
			try {
				// The file may have changed on disk without the workspace having noticed.
				file.refreshLocal(IResource.DEPTH_ZERO, null);
			} catch (CoreException e) {
				ILog.of(WorkspaceDocument.class).log(e.getStatus());
			}
		}
		Diagnostic diagnostic = file == null ? document.openReadOnly(elsewhere) : document.open(getURI());
		failure = diagnostic.getSeverity() < Diagnostic.ERROR ? null : reason(diagnostic);
		missing = false;
		outOfDate = false;
		overwrite = false;
		recordStamps();
		listeners.forEach(Listener::statusChanged);
	}

	private static String reason(Diagnostic diagnostic) {
		Throwable cause = cause(diagnostic.getException());
		return cause == null || cause.getMessage() == null ? diagnostic.getMessage() : cause.getMessage();
	}

	static String reason(IOException e) {
		Throwable cause = cause(e);
		return cause.getMessage() == null ? cause.toString() : cause.getMessage();
	}

	private static Throwable cause(Throwable thrown) {
		Throwable cause = thrown;
		while (cause != null && cause.getCause() != null && cause.getCause() != cause) {
			cause = cause.getCause();
		}
		return cause;
	}

	/** Reads the file again, in place of what is open. */
	final void reload() {
		document.close();
		load();
	}

	// --- saving

	/** The files of this document that are read from the workspace. */
	private Map<IFile, Resource> resources() {
		Map<IFile, Resource> found = new HashMap<>();
		if (document.isOpen()) {
			for (Resource resource : document.getEditingDomain().getResourceSet().getResources()) {
				URI uri = resource.getURI();
				if (uri != null && uri.isPlatformResource()) {
					found.put(ResourcesPlugin.getWorkspace().getRoot()
							.getFile(IPath.fromPortableString(uri.toPlatformString(true))), resource);
				}
			}
		}
		return found;
	}

	/** From here on, saving writes only the files that change. */
	final void track() {
		resources().values().stream().filter(resource -> !resource.isTrackingModification())
				.forEach(resource -> resource.setTrackingModification(true));
	}

	final void recordStamps() {
		stamps.clear();
		if (file != null) {
			stamps.put(file, file.getModificationStamp());
		}
		resources().keySet().forEach(each -> stamps.put(each, each.getModificationStamp()));
	}

	/** Warns that comments will go: they aren't part of the model, so what is saved doesn't have them. */
	private SaveCheck checkComments() {
		String commented = resources().entrySet().stream()
				.filter(entry -> entry.getValue().isModified() && hasComments(entry.getKey()))
				.map(entry -> entry.getKey().getName()).sorted().collect(Collectors.joining(" and "));
		return commented.isEmpty() ? SaveCheck.OK
				: SaveCheck.warn("Saving removes the XML comments in " + commented
						+ ". To keep them, cancel and use Open With > Text Editor.");
	}

	private static boolean hasComments(IFile file) {
		if (!file.exists()) {
			return false;
		}
		try (InputStream in = file.getContents(true)) {
			// Every encoding a model file is likely to have writes the marker's characters as ASCII does.
			return new String(in.readAllBytes(), StandardCharsets.ISO_8859_1).contains("<!--");
		} catch (IOException | CoreException e) {
			return false;
		}
	}

	// --- following the workspace

	private static void listenToWorkspace() {
		Display display = Display.getCurrent();
		workspaceListener = event -> {
			Changes changes = Changes.of(event.getDelta());
			if (!changes.isEmpty() && !display.isDisposed()) {
				// Later: a save here is still going on, and has yet to note the file as its own.
				display.asyncExec(() -> List.copyOf(OPEN.values()).forEach(open -> open.follow(changes)));
			}
		};
		ResourcesPlugin.getWorkspace().addResourceChangeListener(workspaceListener, IResourceChangeEvent.POST_CHANGE);
	}

	/** What changed in the workspace that open files care about. */
	private record Changes(Set<IFile> files, Map<IFile, IFile> moved, boolean[] models) {

		static Changes of(IResourceDelta delta) {
			Changes changes = new Changes(new HashSet<>(), new HashMap<>(), new boolean[1]);
			try {
				delta.accept(each -> {
					boolean content = each.getKind() != IResourceDelta.CHANGED || (each.getFlags()
							& (IResourceDelta.CONTENT | IResourceDelta.REPLACED | IResourceDelta.ENCODING)) != 0;
					if (each.getResource() instanceof IFile file && content) {
						boolean model = "ecore".equals(file.getFileExtension());
						changes.models[0] |= model;
						if (model || VernacularFiles.FILE_EXTENSION.equals(file.getFileExtension())) {
							changes.files.add(file);
							if ((each.getFlags() & IResourceDelta.MOVED_TO) != 0) {
								changes.moved.put(file,
										ResourcesPlugin.getWorkspace().getRoot().getFile(each.getMovedToPath()));
							}
						}
					}
					return true;
				});
			} catch (CoreException e) {
				ILog.of(WorkspaceDocument.class).log(e.getStatus());
			}
			return changes;
		}

		boolean isEmpty() {
			return files.isEmpty();
		}
	}

	private void follow(Changes changes) {
		if (OPEN.get(key()) != this || file == null) {
			return;
		}
		if (!file.exists()) {
			gone(changes.moved.get(file));
			return;
		}
		if (changes.files.stream().anyMatch(this::isNews)) {
			missing = false;
			if (document.isDirty()) {
				outOfDate = true;
				overwrite = false;
				List.copyOf(listeners).forEach(Listener::outOfDate);
			} else {
				reload();
				return;
			}
		}
		if (changes.models[0] && document.isOpen()) {
			followModels();
		}
		listeners.forEach(Listener::statusChanged);
	}

	/** Whether a file that changed is one of this document's, and not as it was last read or saved here. */
	private boolean isNews(IFile changed) {
		Long known = stamps.get(changed);
		return known != null ? !changed.exists() || known != changed.getModificationStamp() : concerns(changed);
	}

	private void gone(IFile now) {
		if (document.isDirty()) {
			missing = true;
			listeners.forEach(Listener::statusChanged);
			return;
		}
		IFile next = now != null && now.exists() && isSameKind(now) && !OPEN.containsKey(now) ? now : null;
		if (next != null) {
			OPEN.remove(file, this);
			file = next;
			OPEN.put(file, this);
			reload();
		}
		List.copyOf(listeners).forEach(listener -> listener.moved(next));
	}

	/**
	 * Asks whether to replace unsaved changes with what the file now holds, if
	 * it changed on disk since it was read. If not, they stay, and saving
	 * overwrites the file.
	 */
	void resolveOutOfDate(IShellProvider shell) {
		if (!outOfDate || asking) {
			return;
		}
		asking = true;
		try {
			boolean replace = !document.isDirty()
					|| DocumentHost.getInteraction(document).confirmReload(shell.getShell(), file.getName());
			outOfDate = false;
			if (replace) {
				reload();
			} else {
				overwrite = true;
				recordStamps();
			}
		} finally {
			asking = false;
		}
	}
}

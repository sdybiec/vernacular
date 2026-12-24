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
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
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
import org.eclipse.emf.common.util.BasicDiagnostic;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.ResourceSet;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.edit.provider.ComposedAdapterFactory;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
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
import com.humanfactor.emf.vernacular.app.VernacularFileCheck;
import com.humanfactor.emf.vernacular.app.ui.DocumentHost;
import com.humanfactor.emf.vernacular.edit.Interaction;
import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.edit.PresentationAdapterFactory;
import com.humanfactor.emf.vernacular.edit.behavior.Behavior;
import com.humanfactor.emf.vernacular.edit.delete.DeletionRules;
import com.humanfactor.emf.vernacular.edit.file.FileReferences;
import com.humanfactor.emf.vernacular.edit.file.VernacularFiles;
import com.humanfactor.emf.vernacular.expression.path.ModelPackages;
import com.humanfactor.emf.vernacular.file.ui.WorkspaceModels;
import com.humanfactor.emf.vernacular.model.VernacularModel;
import com.humanfactor.emf.vernacular.model.VernacularPackage;
import com.humanfactor.emf.vernacular.model.provider.VernacularItemProviderAdapterFactory;
import com.humanfactor.emf.vernacular.validation.ModelRules;
import com.humanfactor.emf.vernacular.validation.VernacularValidator;
import com.humanfactor.emf.vernacular.workbench.ApplicationDesign;
import com.humanfactor.emf.vernacular.workbench.ApplicationIcons;
import com.humanfactor.emf.vernacular.workbench.DesignItemProviderAdapterFactory;
import com.humanfactor.emf.vernacular.workbench.ModelFileValueEditors;
import com.humanfactor.emf.vernacular.workbench.design.Application;

/**
 * A model file open in the IDE: its document, the model it describes, which
 * comes from the workspace's {@code .ecore} files, and what it does as those
 * and the file itself change. A file has one, however many editors show it.
 * <p>
 * The files beside it that describe the other packages of its model open with
 * it, and are edited, undone and saved with it. Everything here runs on the
 * display thread.
 */
final class ModelFileDocument {

	/** What an editor does as the file changes around it. */
	interface Listener {

		/** What there is to say about the file changed. */
		void statusChanged();

		/** The file has changed on disk, and there are unsaved changes: ask, now or when the user comes to it. */
		void outOfDate();

		/** The file has another name or place now, or for {@code null}, is gone. */
		void moved(IFile now);
	}

	private static final Map<IFile, ModelFileDocument> OPEN = new HashMap<>();
	private static final WorkspaceModels MODELS = new WorkspaceModels();
	private static Behavior behavior;
	private static IResourceChangeListener workspaceListener;

	private final PresentationAdapterFactory adapterFactory;
	private final ModelDocument document;
	private final IShellProvider shell;
	private final Set<Listener> listeners = new LinkedHashSet<>();
	/** Told when the file is read again or its model changes; unlike a listener, they don't keep the file open. */
	private final Set<Runnable> followers = new LinkedHashSet<>();
	/** The files read, as they were when last read or saved here. */
	private final Map<IFile, Long> stamps = new HashMap<>();
	private IFile file;
	private EPackage described;
	private String failure;
	private boolean missing;
	private boolean outOfDate;
	private boolean asking;
	/** The user chose to keep their changes over what is on disk, so saving needn't ask again. */
	private boolean overwrite;
	private boolean awaitingTables;

	/** The open file's, or a new one that has read it. */
	static ModelFileDocument open(IFile file, IShellProvider shell) {
		ModelFileDocument open = OPEN.get(file);
		if (open == null) {
			if (OPEN.isEmpty()) {
				listenToWorkspace();
			}
			open = new ModelFileDocument(file, shell);
			OPEN.put(file, open);
			open.load();
		}
		return open;
	}

	private ModelFileDocument(IFile file, IShellProvider shell) {
		this.file = file;
		this.shell = shell;
		VernacularPackage p = VernacularPackage.eINSTANCE;
		Behavior shared = behavior();
		adapterFactory = new PresentationAdapterFactory(
				new ComposedAdapterFactory(List.of(new DesignItemProviderAdapterFactory(),
						new VernacularItemProviderAdapterFactory(), new ReflectiveItemProviderAdapterFactory())),
				// Classes, features and values of the model described, by name where they are picked.
				Presentation.fromAnnotations().label(EcorePackage.Literals.ENAMED_ELEMENT, "{name}"));
		document = new ModelDocument(p.getVernacularModel(), adapterFactory, DeletionRules.fromAnnotations());
		document.enableValidation(new VernacularValidator(
				ModelRules.registry(p).registerModelCheck(
						ApplicationIcons.check(new VernacularFileCheck(ApplicationDesign::describedBy)))));
		document.setValueEditors(ExpressionDialog.addTo(ModelFileValueEditors.create()));
		document.setInteraction(Interaction.fromAnnotations());
		ApplicationDesign.addActions(document.getInteraction());
		document.setBehavior(shared);
		document.addSaveParticipant(new SaveParticipant() {
			@Override
			public SaveCheck check(ModelDocument saved) {
				return checkComments();
			}
		});
		document.addListener(new DocumentListener() {
			// The first listener, so views find the application when they hear of the file.
			@Override
			public void opened(ModelDocument opened) {
				showApplication();
				track();
			}

			@Override
			public void saved(ModelDocument saved) {
				recordStamps();
				missing = false;
				outOfDate = false;
				overwrite = false;
				listeners.forEach(Listener::statusChanged);
				writeIcons();
			}
		});
		DocumentHost.connect(document, shell, com.humanfactor.emf.vernacular.app.ui.Interaction.dialogs());
		document.setWarningHandler(warning -> overwrite && warning.getError() == EDocumentError.CHANGED_ELSEWHERE
				? Decision.CONTINUE
				: DocumentHost.getInteraction(document).answerWarning(shell.getShell(), warning));
	}

	/** What the settings compute and do, for every open file alike. */
	private static Behavior behavior() {
		if (behavior == null) {
			VernacularFiles.load(VernacularPackage.eINSTANCE, URI.createPlatformPluginURI(
					"/com.humanfactor.emf.vernacular.workbench/model/modelfile.vernacular", true));
			behavior = ApplicationDesign.addTo(FileReferences.addTo(Behavior.create(), ApplicationDesign::describedBy));
		}
		return behavior;
	}

	IFile getFile() {
		return file;
	}

	ModelDocument getDocument() {
		return document;
	}

	/** The file's root, or {@code null} if it couldn't be read. */
	VernacularModel getModel() {
		return document.isOpen() ? (VernacularModel) document.getRoot() : null;
	}

	/** The application the file is about, or {@code null} if its model isn't in the workspace. */
	Application getApplication() {
		VernacularModel model = getModel();
		return model == null ? null : ApplicationDesign.of(model);
	}

	/** Why the file couldn't be read, or {@code null}. */
	String getFailure() {
		return failure;
	}

	/** What the user should know about the open file, or {@code null}. */
	String getNotice() {
		if (missing) {
			return file.getName() + " was moved or deleted. Saving writes it to " + file.getFullPath() + " again.";
		}
		if (document.isOpen() && getApplication() == null) {
			String uri = getModel().getPackageURI();
			return (uri == null ? "The file doesn't say which package it describes"
					: "No model in the workspace has package " + uri) + ", so names can't be offered or checked.";
		}
		return null;
	}

	void addListener(Listener listener) {
		listeners.add(listener);
	}

	void removeListener(Listener listener) {
		listeners.remove(listener);
	}

	/** Runs something each time the file is read again or its model changes, as long as an editor shows it. */
	void addFollower(Runnable follower) {
		followers.add(follower);
	}

	void removeFollower(Runnable follower) {
		followers.remove(follower);
	}

	/**
	 * Closes the file once no part shows it: neither an editor of the file, nor
	 * a table of one of its lists, which may outlive that and hold unsaved
	 * changes.
	 *
	 * @param closing a part that is closing, or {@code null}
	 */
	void closeUnlessShown(IWorkbenchPart closing) {
		if (OPEN.get(file) != this || !listeners.isEmpty()) {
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
		OPEN.remove(file, this);
		if (OPEN.isEmpty() && workspaceListener != null) {
			ResourcesPlugin.getWorkspace().removeResourceChangeListener(workspaceListener);
			workspaceListener = null;
		}
		adapterFactory.dispose();
	}

	// --- reading

	private void load() {
		try {
			// The file may have changed on disk without the workspace having noticed.
			file.refreshLocal(IResource.DEPTH_ZERO, null);
		} catch (CoreException e) {
			ILog.of(ModelFileDocument.class).log(e.getStatus());
		}
		Diagnostic diagnostic = document.open(WorkspaceModels.uri(file));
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

	private static String reason(IOException e) {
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
	private void reload() {
		document.close();
		load();
	}

	/** Shows the file by the parts of its model, as the workspace has it now. */
	private void showApplication() {
		VernacularModel model = getModel();
		described = null;
		try {
			described = MODELS.newest(model.getPackageURI());
		} catch (CoreException e) {
			ILog.of(ModelFileDocument.class).log(e.getStatus());
		}
		if (described == null) {
			ApplicationDesign.close(model);
		} else {
			ApplicationDesign.open(model, described, otherFiles(model));
		}
		// The files beside it are checked too, each against its own package.
		document.getValidation().getTracker().revalidateAll();
		List.copyOf(followers).forEach(Runnable::run);
	}

	/** The files beside this one that describe the model's other packages, open in the same document. */
	private VernacularModel[] otherFiles(VernacularModel model) {
		List<EPackage> packages = new ArrayList<>(ModelPackages.of(described));
		packages.remove(described);
		List<VernacularModel> others = new ArrayList<>();
		ResourceSet resources = model.eResource().getResourceSet();
		for (IFile beside : packages.isEmpty() ? List.<IFile>of() : filesBeside()) {
			URI uri = WorkspaceModels.uri(beside);
			Resource open = resources.getResource(uri, false);
			// Read apart first: a file of another application isn't part of this document.
			VernacularModel other = open != null ? root(open) : read(VernacularFiles.newResourceSet(), uri);
			if (other != null && packages.stream().anyMatch(p -> ApplicationDesign.describes(other, p))) {
				others.add(open != null ? other : read(resources, uri));
			}
		}
		return others.stream().filter(Objects::nonNull).toArray(VernacularModel[]::new);
	}

	private List<IFile> filesBeside() {
		try {
			List<IFile> files = new ArrayList<>();
			for (IResource member : file.getParent().members()) {
				if (member instanceof IFile other && isModelFile(other) && !other.equals(file)) {
					files.add(other);
				}
			}
			files.sort(Comparator.comparing(IFile::getName));
			return files;
		} catch (CoreException e) {
			return List.of();
		}
	}

	private static boolean isModelFile(IFile file) {
		return VernacularFiles.FILE_EXTENSION.equals(file.getFileExtension());
	}

	private static VernacularModel read(ResourceSet resources, URI uri) {
		try {
			return root(resources.getResource(uri, true));
		} catch (RuntimeException e) {
			return null;
		}
	}

	private static VernacularModel root(Resource resource) {
		return !resource.getContents().isEmpty() && resource.getContents().get(0) instanceof VernacularModel model ? model
				: null;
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
	private void track() {
		resources().values().stream().filter(resource -> !resource.isTrackingModification())
				.forEach(resource -> resource.setTrackingModification(true));
	}

	private void recordStamps() {
		stamps.clear();
		stamps.put(file, file.getModificationStamp());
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

	/** Writes the images that are missing or don't look as their designs say, beside the files. */
	void writeIcons() {
		Application application = getApplication();
		if (application == null) {
			return;
		}
		try {
			ApplicationIcons.of(application).saveImages();
		} catch (IOException e) {
			DocumentHost.getInteraction(document).showError(shell.getShell(), "Cannot Write Icons",
					new BasicDiagnostic(Diagnostic.ERROR, "com.humanfactor.emf.vernacular.workbench.ui", 0,
							"The model file is saved, but not all of its icons: " + reason(e), new Object[] { e }));
		}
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
						if ("ecore".equals(file.getFileExtension())) {
							changes.models[0] = true;
						} else if (isModelFile(file)) {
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
				ILog.of(ModelFileDocument.class).log(e.getStatus());
			}
			return changes;
		}

		boolean isEmpty() {
			return files.isEmpty() && !models[0];
		}
	}

	private void follow(Changes changes) {
		if (OPEN.get(file) != this) {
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
			followModel();
		}
		listeners.forEach(Listener::statusChanged);
	}

	/** Whether a file that changed is one of this document's, and not as it was last read or saved here. */
	private boolean isNews(IFile changed) {
		Long known = stamps.get(changed);
		if (known != null) {
			return !changed.exists() || known != changed.getModificationStamp();
		}
		// A file beside this one that appeared may be for another of the model's packages.
		return described != null && changed.exists() && changed.getParent().equals(file.getParent())
				&& ModelPackages.of(described).size() > 1;
	}

	private void gone(IFile now) {
		if (document.isDirty()) {
			missing = true;
			listeners.forEach(Listener::statusChanged);
			return;
		}
		IFile next = now != null && now.exists() && isModelFile(now) && !OPEN.containsKey(now) ? now : null;
		if (next != null) {
			OPEN.remove(file, this);
			file = next;
			OPEN.put(file, this);
			reload();
		}
		List.copyOf(listeners).forEach(listener -> listener.moved(next));
	}

	/** Shows the model as its {@code .ecore} files have it now, if that changes anything here. */
	private void followModel() {
		EPackage now = null;
		try {
			now = MODELS.newest(getModel().getPackageURI());
		} catch (CoreException e) {
			ILog.of(ModelFileDocument.class).log(e.getStatus());
		}
		if (now == described || now != null && described != null
				&& same(ModelPackages.of(now), ModelPackages.of(described))) {
			return;
		}
		showApplication();
		track();
		recordStamps();
	}

	private static boolean same(Collection<EPackage> some, Collection<EPackage> others) {
		return new EcoreUtil.EqualityHelper().equals(List.<EObject>copyOf(some), List.<EObject>copyOf(others));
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

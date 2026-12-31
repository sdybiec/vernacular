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
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IResource;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.ILog;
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

import com.humanfactor.emf.vernacular.app.ModelDocument;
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
final class ModelFileDocument extends WorkspaceDocument {

	private static final WorkspaceModels MODELS = new WorkspaceModels();
	private static Behavior behavior;

	/** Told when the file is read again or its model changes; unlike a listener, they don't keep the file open. */
	private final Set<Runnable> followers = new LinkedHashSet<>();
	private EPackage described;

	/** The open file's, or a new one that has read it. */
	static ModelFileDocument open(IFile file, IShellProvider shell) {
		return open(file, ModelFileDocument.class, () -> new ModelFileDocument(file, shell));
	}

	private ModelFileDocument(IFile file, IShellProvider shell) {
		super(file, null, shell);
		VernacularPackage p = VernacularPackage.eINSTANCE;
		Behavior shared = behavior();
		PresentationAdapterFactory adapterFactory = new PresentationAdapterFactory(
				new ComposedAdapterFactory(List.of(new DesignItemProviderAdapterFactory(),
						new VernacularItemProviderAdapterFactory(), new ReflectiveItemProviderAdapterFactory())),
				// Classes, features and values of the model described, by name where they are picked.
				Presentation.fromAnnotations().label(EcorePackage.Literals.ENAMED_ELEMENT, "{name}"));
		ModelDocument document = new ModelDocument(p.getVernacularModel(), adapterFactory, DeletionRules.fromAnnotations());
		document.enableValidation(new VernacularValidator(
				ModelRules.registry(p).registerModelCheck(
						ApplicationIcons.check(new VernacularFileCheck(ApplicationDesign::describedBy)))));
		document.setValueEditors(ExpressionDialog.addTo(ModelFileValueEditors.create()));
		document.setInteraction(Interaction.fromAnnotations());
		ApplicationDesign.addActions(document.getInteraction());
		document.setBehavior(shared);
		setDocument(document, adapterFactory);
	}

	@Override
	void read() {
		showApplication();
	}

	@Override
	void written() {
		writeIcons();
	}

	@Override
	boolean isSameKind(IFile moved) {
		return isModelFile(moved);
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

	/** The file's root, or {@code null} if it couldn't be read. */
	VernacularModel getModel() {
		return getDocument().isOpen() ? (VernacularModel) getDocument().getRoot() : null;
	}

	/** The application the file is about, or {@code null} if its model isn't in the workspace. */
	Application getApplication() {
		VernacularModel model = getModel();
		return model == null ? null : ApplicationDesign.of(model);
	}

	/** What the user should know about the open file, or {@code null}. */
	@Override
	String getNotice() {
		String notice = super.getNotice();
		if (notice != null) {
			return notice;
		}
		if (getDocument().isOpen() && getApplication() == null) {
			String uri = getModel().getPackageURI();
			return (uri == null ? "The file doesn't say which package it describes"
					: "No model in the workspace has package " + uri) + ", so names can't be offered or checked.";
		}
		return null;
	}

	/** Runs something each time the file is read again or its model changes, as long as an editor shows it. */
	void addFollower(Runnable follower) {
		followers.add(follower);
	}

	void removeFollower(Runnable follower) {
		followers.remove(follower);
	}

	// --- reading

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
		getDocument().getValidation().getTracker().revalidateAll();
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
			for (IResource member : getFile().getParent().members()) {
				if (member instanceof IFile other && isModelFile(other) && !other.equals(getFile())) {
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

	/** The model files in the workspace that describe a package, open or not. */
	static List<URI> filesOf(EPackage ePackage) {
		List<URI> found = new ArrayList<>();
		try {
			for (IFile file : WorkspaceModels.files(VernacularFiles.FILE_EXTENSION)) {
				URI uri = WorkspaceModels.uri(file);
				try {
					if (VernacularFiles.newResourceSet().getResource(uri, true).getContents().stream().findFirst()
							.orElse(null) instanceof VernacularModel model
							&& VernacularFiles.packageURI(ePackage).equals(model.getPackageURI())) {
						found.add(uri);
					}
				} catch (RuntimeException e) {
					// It can't be read now, which its own marker says.
				}
			}
		} catch (CoreException e) {
			ILog.of(ModelFileDocument.class).log(e.getStatus());
		}
		return found;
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

	/** Writes the images that are missing or don't look as their designs say, beside the files. */
	void writeIcons() {
		Application application = getApplication();
		if (application == null) {
			return;
		}
		try {
			ApplicationIcons.of(application).saveImages();
		} catch (IOException e) {
			DocumentHost.getInteraction(getDocument()).showError(getShell().getShell(), "Cannot Write Icons",
					new BasicDiagnostic(Diagnostic.ERROR, "com.humanfactor.emf.vernacular.workbench.ui", 0,
							"The model file is saved, but not all of its icons: " + reason(e), new Object[] { e }));
		}
	}

	/** A file beside this one that appeared may be for another of the model's packages. */
	@Override
	boolean concerns(IFile changed) {
		return described != null && isModelFile(changed) && changed.exists()
				&& changed.getParent().equals(getFile().getParent()) && ModelPackages.of(described).size() > 1;
	}

	/** Shows the model as its {@code .ecore} files have it now, if that changes anything here. */
	@Override
	void followModels() {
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
}

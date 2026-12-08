/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.vernacular.app;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

import org.eclipse.emf.common.command.BasicCommandStack;
import org.eclipse.emf.common.notify.AdapterFactory;
import org.eclipse.emf.common.util.BasicDiagnostic;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.ResourceSet;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.ecore.xmi.XMLResource;
import org.eclipse.emf.ecore.xmi.impl.XMIResourceFactoryImpl;
import org.vernacular.edit.VernacularEditingDomain;
import org.vernacular.validation.VernacularValidator;
import org.vernacular.validation.edit.EditorValidation;
import org.vernacular.edit.delete.DeletionRules;

/**
 * The one model an application opens, shared by every editor and view.
 * <p>
 * There is one editing domain for the document's whole life, so editors and
 * views can hold on to it: opening another file changes the model in it, not
 * the domain. The domain's command stack holds the dirty state; editors keep
 * none of their own.
 * <p>
 * Operations return a {@link Diagnostic} instead of throwing: errors and
 * warnings from loading, a root of the wrong class, or a failure to write.
 * A failed open leaves the model that was open before as it was.
 */
public class ModelDocument {

	/** The source of this class's diagnostics. */
	public static final String DIAGNOSTIC_SOURCE = "org.vernacular.app";

	private final EClass rootClass;
	private final VernacularEditingDomain domain;
	private final List<DocumentListener> listeners = new CopyOnWriteArrayList<>();
	private final Map<Object, Object> loadOptions = new HashMap<>();
	private final Map<Object, Object> saveOptions = new HashMap<>();
	private Resource resource;
	private boolean neverSaved;
	private boolean lastDirty;
	private boolean replacing;
	private EditorValidation validation;

	/**
	 * @param rootClass      the class of the model's root object
	 * @param adapterFactory the item providers, such as a
	 *                       {@link org.vernacular.edit.PresentationAdapterFactory}
	 * @param deletionRules  the rules for deleting objects
	 */
	public ModelDocument(EClass rootClass, AdapterFactory adapterFactory, DeletionRules deletionRules) {
		this.rootClass = rootClass;
		this.domain = new VernacularEditingDomain(adapterFactory, new BasicCommandStack(), deletionRules);
		ResourceSet resourceSet = domain.getResourceSet();
		register(resourceSet, rootClass.getEPackage());
		Map<String, Object> factories = resourceSet.getResourceFactoryRegistry().getExtensionToFactoryMap();
		factories.putIfAbsent(Resource.Factory.Registry.DEFAULT_EXTENSION, new XMIResourceFactoryImpl());
		saveOptions.put(Resource.OPTION_SAVE_ONLY_IF_CHANGED, Resource.OPTION_SAVE_ONLY_IF_CHANGED_MEMORY_BUFFER);
		saveOptions.put(Resource.OPTION_LINE_DELIMITER, Resource.OPTION_LINE_DELIMITER_UNSPECIFIED);
		saveOptions.put(XMLResource.OPTION_ENCODING, "UTF-8");
		domain.getCommandStack().addCommandStackListener(event -> fireDirtyIfChanged());
	}

	/** Makes a model's package known to the resource set, so that models of dynamic packages load. */
	private static void register(ResourceSet resourceSet, EPackage ePackage) {
		if (ePackage == null || ePackage.getNsURI() == null) {
			return;
		}
		resourceSet.getPackageRegistry().putIfAbsent(ePackage.getNsURI(), ePackage);
		ePackage.getESubpackages().forEach(sub -> register(resourceSet, sub));
	}

	/**
	 * Validates every model this document opens from now on: problems are kept
	 * current as the user edits, and {@link #getLabelAdapterFactory()} adds
	 * overlays to icons. Call it once, before any part shows the document.
	 *
	 * @throws IllegalStateException if validation is already enabled
	 */
	public EditorValidation enableValidation(VernacularValidator validator) {
		if (validation != null) {
			throw new IllegalStateException("Validation is already enabled");
		}
		validation = new EditorValidation(domain, validator);
		return validation;
	}

	/** The document's validation, or {@code null} if it is not enabled. */
	public EditorValidation getValidation() {
		return validation;
	}

	/** The item providers to label objects with: with problem overlays when validation is enabled. */
	public AdapterFactory getLabelAdapterFactory() {
		return validation != null ? validation.getAdapterFactory() : domain.getAdapterFactory();
	}

	/** The editing domain, the same for the document's whole life. */
	public VernacularEditingDomain getEditingDomain() {
		return domain;
	}

	public EClass getRootClass() {
		return rootClass;
	}

	/** The model's root object, or {@code null} when no model is open. */
	public EObject getRoot() {
		return resource == null || resource.getContents().isEmpty() ? null : resource.getContents().get(0);
	}

	/** Where the model is stored, or {@code null} when no model is open. */
	public URI getURI() {
		return resource == null ? null : resource.getURI();
	}

	public boolean isOpen() {
		return resource != null;
	}

	/** Whether the model has changes, or was never saved. */
	public boolean isDirty() {
		return isOpen() && (neverSaved || ((BasicCommandStack) domain.getCommandStack()).isSaveNeeded());
	}

	/** Options for loading resources; change them before opening. */
	public Map<Object, Object> getLoadOptions() {
		return loadOptions;
	}

	/** Options for saving resources: by default UTF-8, and only files whose bytes changed are written. */
	public Map<Object, Object> getSaveOptions() {
		return saveOptions;
	}

	public void addListener(DocumentListener listener) {
		listeners.add(listener);
	}

	public void removeListener(DocumentListener listener) {
		listeners.remove(listener);
	}

	/** Starts a new model with a new root object, to be stored at a URI when saved. */
	public Diagnostic createNew(URI uri) {
		return createNew(uri, EcoreUtil.create(rootClass));
	}

	/**
	 * Starts a new model with a root object, to be stored at a URI when saved.
	 * The model is dirty until it is saved.
	 */
	public Diagnostic createNew(URI uri, EObject root) {
		if (!rootClass.isInstance(root)) {
			return error("The root of a new model must be a " + rootClass.getName() + ", not a "
					+ root.eClass().getName() + ".", null);
		}
		Resource created = domain.getResourceSet().createResource(uri);
		if (created == null) {
			return error("No resource factory for " + uri + ".", null);
		}
		replace(created);
		created.getContents().add(root);
		neverSaved = true;
		fire(listener -> listener.opened(this));
		fireDirtyIfChanged();
		return Diagnostic.OK_INSTANCE;
	}

	/**
	 * Opens the model stored at a URI, in place of the open one. If it cannot
	 * be loaded, or its root is not of the root class, the open model stays.
	 * Warnings while loading are returned with an OK model.
	 */
	public Diagnostic open(URI uri) {
		ResourceSet resourceSet = domain.getResourceSet();
		Resource loaded = resourceSet.createResource(uri);
		if (loaded == null) {
			return error("No resource factory for " + uri + ".", null);
		}
		BasicDiagnostic diagnostic = new BasicDiagnostic(DIAGNOSTIC_SOURCE, 0, "Opening " + uri, null);
		try {
			loaded.load(loadOptions);
		} catch (IOException | RuntimeException e) {
			diagnostic.add(error("Cannot open " + uri + ": " + message(e), e));
		}
		loaded.getErrors().forEach(error -> diagnostic.add(problem(Diagnostic.ERROR, error)));
		loaded.getWarnings().forEach(warning -> diagnostic.add(problem(Diagnostic.WARNING, warning)));
		if (diagnostic.getSeverity() < Diagnostic.ERROR) {
			if (loaded.getContents().isEmpty()) {
				diagnostic.add(error(uri + " holds no model.", null));
			} else if (!rootClass.isInstance(loaded.getContents().get(0))) {
				diagnostic.add(error(uri + " holds a " + loaded.getContents().get(0).eClass().getName()
						+ ", not a " + rootClass.getName() + ".", null));
			}
		}
		if (diagnostic.getSeverity() >= Diagnostic.ERROR) {
			loaded.unload();
			resourceSet.getResources().remove(loaded);
			return diagnostic;
		}
		replace(loaded);
		neverSaved = false;
		fire(listener -> listener.opened(this));
		fireDirtyIfChanged();
		return diagnostic;
	}

	/** Saves the model where it is stored. */
	public Diagnostic save() {
		if (!isOpen()) {
			return error("No model is open.", null);
		}
		List<Resource> written = new ArrayList<>();
		for (Resource candidate : List.copyOf(domain.getResourceSet().getResources())) {
			if (candidate.isLoaded() && !domain.isReadOnly(candidate) && !candidate.getURI().isPlatformPlugin()) {
				try {
					candidate.save(saveOptions);
					written.add(candidate);
				} catch (IOException | RuntimeException e) {
					return error("Cannot save " + candidate.getURI() + ": " + message(e), e);
				}
			}
		}
		((BasicCommandStack) domain.getCommandStack()).saveIsDone();
		neverSaved = false;
		fire(listener -> listener.saved(this));
		fireDirtyIfChanged();
		return Diagnostic.OK_INSTANCE;
	}

	/** Saves the model at another URI, where it is then stored. If saving fails, it stays where it was. */
	public Diagnostic saveAs(URI uri) {
		if (!isOpen()) {
			return error("No model is open.", null);
		}
		URI old = resource.getURI();
		resource.setURI(uri);
		boolean wasNeverSaved = neverSaved;
		neverSaved = true; // write even if the bytes match what was at the old URI
		Diagnostic diagnostic = save();
		if (diagnostic.getSeverity() >= Diagnostic.ERROR) {
			resource.setURI(old);
			neverSaved = wasNeverSaved;
		}
		return diagnostic;
	}

	/** Closes the model, discarding unsaved changes; undo history is cleared. */
	public void close() {
		if (!isOpen()) {
			return;
		}
		fire(listener -> listener.closing(this));
		replace(null);
		fire(listener -> listener.closed(this));
		fireDirtyIfChanged();
	}

	private void replace(Resource next) {
		for (Resource old : List.copyOf(domain.getResourceSet().getResources())) {
			if (old != next) {
				old.unload();
				domain.getResourceSet().getResources().remove(old);
			}
		}
		resource = next;
		neverSaved = false;
		// Flushing tells command stack listeners; the dirty state is told once the model is in place.
		replacing = true;
		try {
			domain.getCommandStack().flush();
		} finally {
			replacing = false;
		}
	}

	private void fireDirtyIfChanged() {
		if (replacing) {
			return;
		}
		boolean dirty = isDirty();
		if (dirty != lastDirty) {
			lastDirty = dirty;
			fire(listener -> listener.dirtyChanged(this, dirty));
		}
	}

	private void fire(Consumer<DocumentListener> event) {
		listeners.forEach(event);
	}

	private static Diagnostic problem(int severity, Resource.Diagnostic problem) {
		String where = problem.getLine() > 0 ? " (line " + problem.getLine() + ")" : "";
		return new BasicDiagnostic(severity, DIAGNOSTIC_SOURCE, 0, problem.getMessage() + where,
				new Object[] { problem });
	}

	private static Diagnostic error(String message, Throwable cause) {
		return new BasicDiagnostic(Diagnostic.ERROR, DIAGNOSTIC_SOURCE, 0, message,
				cause == null ? null : new Object[] { cause });
	}

	private static String message(Throwable e) {
		Throwable cause = e;
		while (cause.getCause() != null && cause.getCause() != cause) {
			cause = cause.getCause();
		}
		return cause.getMessage() != null ? cause.getMessage() : cause.getClass().getSimpleName();
	}
}

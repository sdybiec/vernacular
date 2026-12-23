/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.workbench;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.eclipse.emf.common.CommonPlugin;
import org.eclipse.emf.common.command.BasicCommandStack;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EDataType;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.InternalEObject;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.ResourceSet;
import org.eclipse.emf.ecore.resource.impl.ResourceImpl;
import org.eclipse.emf.ecore.resource.impl.ResourceSetImpl;
import org.eclipse.emf.ecore.util.BasicSettingDelegate;
import org.eclipse.emf.ecore.util.EcoreEList;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.ecore.util.ExtendedMetaData;
import org.eclipse.emf.ecore.xmi.XMLResource;
import org.eclipse.emf.ecore.xmi.impl.XMIResourceFactoryImpl;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.emf.edit.provider.ComposedAdapterFactory;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;

import com.humanfactor.emf.vernacular.edit.DisplayNames;
import com.humanfactor.emf.vernacular.edit.FeatureMaps;
import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.edit.PresentationAdapterFactory;
import com.humanfactor.emf.vernacular.edit.VernacularEditingDomain;
import com.humanfactor.emf.vernacular.edit.behavior.Behavior;
import com.humanfactor.emf.vernacular.edit.delete.DeletionRules;
import com.humanfactor.emf.vernacular.edit.file.FileProblem;
import com.humanfactor.emf.vernacular.edit.file.VernacularFiles;
import com.humanfactor.emf.vernacular.edit.path.ModelPackages;
import com.humanfactor.emf.vernacular.model.VernacularModel;

/**
 * An application being designed, as its users will see it: its packages with
 * its model files' settings applied, and a model to show with them, either made
 * up or a document of the developer's.
 * <p>
 * It works on its own copy of the packages, so the settings being designed never
 * mix with those of the tool that shows it, and it runs none of the
 * application's code: a value that code computes is a placeholder, and a type
 * whose values code converts is shown as the text stored. {@link #apply} is
 * quick enough to call after every change to a file, and views made with
 * {@link #getEditingDomain()} show it by themselves. Dispose of it when done.
 */
public final class ApplicationPreview {

	private static final Set<Class<?>> CONVERTED = Set.of(String.class, Boolean.class, Byte.class, Character.class,
			Double.class, Float.class, Integer.class, Long.class, Short.class, BigDecimal.class, BigInteger.class,
			Date.class, byte[].class);

	private final EPackage described;
	private final Map<EPackage, EPackage> copies = new HashMap<>();
	private final Set<EPackage> applied = new LinkedHashSet<>();
	private final List<EStructuralFeature> placeholders = new ArrayList<>();
	private final PresentationAdapterFactory adapterFactory;
	private EditingDomain domain;
	private EObject root;
	private URI document;

	/** @param described the package the application's model file describes, which isn't changed */
	public ApplicationPreview(EPackage described) {
		this.described = described;
		copyPackages();
		adapterFactory = new PresentationAdapterFactory(
				new ComposedAdapterFactory(List.of(new ReflectiveItemProviderAdapterFactory())),
				Presentation.fromAnnotations());
		domain = newDomain(newResourceSet());
	}

	private void copyPackages() {
		List<EPackage> outermost = new ArrayList<>();
		List<EPackage> packages = ModelPackages.of(described);
		for (EPackage each : packages) {
			if (each.getESuperPackage() == null) {
				outermost.add(each);
			}
		}
		EcoreUtil.Copier copier = new EcoreUtil.Copier();
		Collection<EPackage> copied = copier.copyAll(outermost);
		copier.copyReferences();
		ResourceSet models = new ResourceSetImpl();
		for (EPackage copy : copied) {
			Resource resource = new ResourceImpl(URI.createURI(String.valueOf(copy.getNsURI())));
			resource.getContents().add(copy);
			models.getResources().add(resource);
		}
		for (EPackage each : packages) {
			EPackage copy = (EPackage) copier.get(each);
			copies.put(each, copy);
			for (EClassifier classifier : copy.getEClassifiers()) {
				if (classifier instanceof EDataType type && !(type instanceof EEnum) && needsCode(type)) {
					type.setInstanceClassName(String.class.getName());
				}
			}
		}
		for (EPackage copy : copies.values()) {
			for (EClassifier classifier : copy.getEClassifiers()) {
				if (classifier instanceof EClass eClass) {
					eClass.getEStructuralFeatures().stream().filter(ApplicationPreview::isComputedByCode)
							.forEach(this::placehold);
				}
			}
		}
		copies.values().forEach(ModelPackages::connect);
	}

	/** Whether EMF can't convert a type's values to and from text without the application's code. */
	private static boolean needsCode(EDataType type) {
		Class<?> javaClass = type.getInstanceClass();
		if (javaClass == null) {
			ExtendedMetaData meta = ExtendedMetaData.INSTANCE;
			return meta.getBaseType(type) == null && meta.getItemType(type) == null && meta.getMemberTypes(type).isEmpty();
		}
		if (javaClass.isPrimitive() || CONVERTED.contains(javaClass)) {
			return false;
		}
		try {
			javaClass.getConstructor(String.class);
			return false;
		} catch (NoSuchMethodException e) {
			return true;
		}
	}

	/** Whether a feature's value comes from code, rather than from the model or from an expression in it. */
	private static boolean isComputedByCode(EStructuralFeature feature) {
		if (!feature.isDerived() || FeatureMaps.isInFeatureMap(feature) || FeatureMaps.isFeatureMap(feature)
				|| feature instanceof EReference reference && reference.isContainer()) {
			return false;
		}
		for (String uri : EcoreUtil.getSettingDelegates(feature.getEContainingClass().getEPackage())) {
			if (!Behavior.DELEGATE_URI.equals(uri) && feature.getEAnnotation(uri) != null
					&& EStructuralFeature.Internal.SettingDelegate.Factory.Registry.INSTANCE.containsKey(uri)) {
				return false;
			}
		}
		return true;
	}

	/** Gives a feature a placeholder for a value: text naming it, a made-up number, or no object. */
	private void placehold(EStructuralFeature feature) {
		Object value = null;
		if (feature instanceof EAttribute attribute) {
			value = attribute.getEAttributeType().getInstanceClass() == String.class ? "‹" + feature.getName() + "›"
					: SampleModel.value(attribute, feature.getEContainingClass(), 1);
		}
		((EStructuralFeature.Internal) feature).setSettingDelegate(new Placeholder(feature, value));
		feature.setChangeable(false);
		placeholders.add(feature);
	}

	private static final class Placeholder extends BasicSettingDelegate.Stateless {

		private final Object value;

		Placeholder(EStructuralFeature feature, Object value) {
			super(feature);
			this.value = value;
		}

		@Override
		protected Object get(InternalEObject owner, boolean resolve, boolean coreType) {
			if (!eStructuralFeature.isMany()) {
				return value;
			}
			Object[] values = value == null ? new Object[0] : new Object[] { value };
			return new EcoreEList.UnmodifiableEList<>(owner, eStructuralFeature, values.length, values);
		}

		@Override
		protected boolean isSet(InternalEObject owner) {
			return value != null;
		}
	}

	/** The package this was made from. */
	public EPackage getDescribed() {
		return described;
	}

	/** This preview's copy of a package of the model, or {@code null} if it isn't one. */
	public EPackage getCopy(EPackage original) {
		return copies.get(original);
	}

	/**
	 * Applies what is right in the application's model files, in place of what
	 * was applied before.
	 *
	 * @param files for each package of the model that has one, its file; the files
	 *              aren't changed
	 * @return what is wrong in them, which was left out
	 */
	public List<FileProblem> apply(Map<EPackage, VernacularModel> files) {
		List<FileProblem> problems = new ArrayList<>();
		copies.forEach((original, copy) -> {
			VernacularModel file = files.get(original);
			if (file != null) {
				applied.add(copy);
				problems.addAll(VernacularFiles.registerValid(copy, List.of(copyOf(file))).getProblems());
			} else if (applied.remove(copy)) {
				VernacularFiles.unregister(copy);
			}
		});
		return problems;
	}

	/**
	 * A copy of a file as it is now, read as though from disk: images and
	 * translations are found beside it there, outside the workspace's own URIs,
	 * which not every image loader reads.
	 */
	private static VernacularModel copyOf(VernacularModel file) {
		VernacularModel copy = EcoreUtil.copy(file);
		if (file.eResource() != null && file.eResource().getURI() != null) {
			URI uri = CommonPlugin.asLocalURI(file.eResource().getURI());
			VernacularFiles.newResourceSet().createResource(uri).getContents().add(copy);
		}
		return copy;
	}

	/**
	 * The classes a document of the application could hold one of, the likeliest
	 * first: those that nothing else contains and that contain something, and then
	 * the others that contain something.
	 */
	public List<EClass> getRootClasses() {
		List<EClass> classes = ModelPackages.classes(copies.get(described)).stream().filter(SampleModel::isConcrete)
				.toList();
		List<EClass> found = new ArrayList<>();
		for (EClass each : classes) {
			if (!each.getEAllContainments().isEmpty() && !isContainable(each, classes)) {
				found.add(each);
			}
		}
		for (EClass each : classes) {
			if (!each.getEAllContainments().isEmpty() && !found.contains(each)) {
				found.add(each);
			}
		}
		return found.isEmpty() ? classes : found;
	}

	private static boolean isContainable(EClass eClass, List<EClass> classes) {
		return classes.stream().flatMap(each -> each.getEAllContainments().stream())
				.anyMatch(reference -> reference.getEReferenceType().isSuperTypeOf(eClass));
	}

	/** Shows objects made up from the model, below one of a class. They can be changed, and are never saved. */
	public void showSample(EClass rootClass) {
		ResourceSet resources = newResourceSet();
		Resource resource = new ResourceImpl(URI.createURI("preview:/sample"));
		resources.getResources().add(resource);
		EObject sample = SampleModel.create(rootClass, placeholders::contains);
		resource.getContents().add(sample);
		show(resources, sample, null);
	}

	/**
	 * Shows a document of the application, read-only.
	 *
	 * @throws IOException if it can't be read as a document of this model, which
	 *                     leaves what was shown
	 */
	public void showDocument(URI uri) throws IOException {
		ResourceSet resources = newResourceSet();
		Resource resource;
		try {
			resource = resources.getResource(uri, true);
		} catch (RuntimeException e) {
			Throwable cause = e;
			while (cause.getCause() != null && cause.getCause() != cause) {
				cause = cause.getCause();
			}
			throw new IOException(cause.getMessage() == null ? cause.toString() : cause.getMessage(), e);
		}
		EObject first = resource.getContents().isEmpty() ? null : resource.getContents().get(0);
		if (first == null || !copies.containsValue(first.eClass().getEPackage())) {
			throw new IOException(first == null ? "It is empty."
					: "It holds a " + first.eClass().getName() + ", which isn't a class of this model.");
		}
		show(resources, first, uri);
	}

	private void show(ResourceSet resources, EObject newRoot, URI uri) {
		adapterFactory.forget(domain.getResourceSet());
		domain = newDomain(resources);
		root = newRoot;
		document = uri;
	}

	private ResourceSet newResourceSet() {
		ResourceSet resources = new ResourceSetImpl();
		copies.values().forEach(copy -> resources.getPackageRegistry().put(copy.getNsURI(), copy));
		// Applications register their own formats; what they store is XMI unless their code says otherwise.
		resources.getResourceFactoryRegistry().getExtensionToFactoryMap().put(Resource.Factory.Registry.DEFAULT_EXTENSION,
				new XMIResourceFactoryImpl());
		// A document can be older or newer than the model being designed.
		resources.getLoadOptions().put(XMLResource.OPTION_RECORD_UNKNOWN_FEATURE, Boolean.TRUE);
		return resources;
	}

	private EditingDomain newDomain(ResourceSet resources) {
		return new VernacularEditingDomain(adapterFactory, new BasicCommandStack(), resources,
				DeletionRules.fromAnnotations()) {
			@Override
			public boolean isReadOnly(Resource resource) {
				return document != null;
			}
		};
	}

	/** The object at the top of what is shown, or {@code null} before anything is. */
	public EObject getRoot() {
		return root;
	}

	/** The document shown, or {@code null} for made-up objects. */
	public URI getDocument() {
		return document;
	}

	/** What the views show the model with. It changes with what is shown. */
	public EditingDomain getEditingDomain() {
		return domain;
	}

	/** Gives the model's labels, icons and children, as the settings say. */
	public PresentationAdapterFactory getAdapterFactory() {
		return adapterFactory;
	}

	/** The names of the features whose values code computes, such as {@code Writer.bookCount}: they are placeholders here. */
	public List<String> getPlaceholders() {
		return placeholders.stream().map(each -> DisplayNames.name(each.getEContainingClass()) + "'s "
				+ DisplayNames.name(each).toLowerCase()).toList();
	}

	/** Takes the settings off the copied packages, and stops following the model. */
	public void dispose() {
		adapterFactory.dispose();
		applied.forEach(VernacularFiles::unregister);
		applied.clear();
	}
}

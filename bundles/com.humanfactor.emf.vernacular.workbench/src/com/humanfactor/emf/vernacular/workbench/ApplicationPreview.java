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
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import org.eclipse.emf.common.CommonPlugin;
import org.eclipse.emf.common.command.BasicCommandStack;
import org.eclipse.emf.common.notify.AdapterFactory;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EDataType;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.ENamedElement;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EOperation;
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
import com.humanfactor.emf.vernacular.edit.FeatureGroup;
import com.humanfactor.emf.vernacular.edit.FeatureMaps;
import com.humanfactor.emf.vernacular.edit.Interaction;
import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.edit.PresentationAdapterFactory;
import com.humanfactor.emf.vernacular.edit.VernacularEditingDomain;
import com.humanfactor.emf.vernacular.edit.action.ObjectAction;
import com.humanfactor.emf.vernacular.edit.behavior.Behavior;
import com.humanfactor.emf.vernacular.edit.delete.DeletionRules;
import com.humanfactor.emf.vernacular.edit.file.FileProblem;
import com.humanfactor.emf.vernacular.edit.file.VernacularFiles;
import com.humanfactor.emf.vernacular.edit.init.Initialization;
import com.humanfactor.emf.vernacular.edit.tree.TreeFilter;
import com.humanfactor.emf.vernacular.expression.path.ModelPackages;
import com.humanfactor.emf.vernacular.icons.IconHolder;
import com.humanfactor.emf.vernacular.icons.IconSet;
import com.humanfactor.emf.vernacular.model.VernacularModel;
import com.humanfactor.emf.vernacular.validation.ModelRules;
import com.humanfactor.emf.vernacular.validation.ValidatorRegistry;
import com.humanfactor.emf.vernacular.validation.edit.EditorValidation;
import com.humanfactor.emf.vernacular.workbench.design.Application;
import com.humanfactor.emf.vernacular.workbench.design.DomainPackage;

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

	/** The submenu of the actions that the preview shows but can't run. */
	public static final String NOT_RUN = "Not Run in the Preview";
	private static final String NEEDS_CODE = "It runs the application's code, which the preview doesn't";

	private final EPackage described;
	private final Map<EPackage, EPackage> copies = new HashMap<>();
	private final Set<EPackage> applied = new LinkedHashSet<>();
	private final List<EStructuralFeature> placeholders = new ArrayList<>();
	private final PresentationAdapterFactory adapterFactory;
	private final EditorValidation validation;
	private final List<String> ruleMistakes = new ArrayList<>();
	private final List<EOperation> operations = new ArrayList<>();
	private final List<String> codeRules = new ArrayList<>();
	/** What the settings applied last were copied from. */
	private final Map<EObject, EObject> originals = new HashMap<>();
	private VernacularEditingDomain domain;
	/** What the settings say, also while the views are shown what those hide; {@code null} if they aren't. */
	private final Presentation hiding;
	private EObject root;
	private URI document;
	/** The folder of the icons as designed, or {@code null} while there are none. */
	private Path drawings;

	/** @param described the package the application's model file describes, which isn't changed */
	public ApplicationPreview(EPackage described) {
		this(described, false);
	}

	/**
	 * @param described  the package the application's model file describes, which
	 *                   isn't changed
	 * @param showHidden whether to show what hidden classes, filters and empty
	 *                   groups leave out of the navigator, for a designer:
	 *                   {@link #whyHidden} says what that is
	 */
	public ApplicationPreview(EPackage described, boolean showHidden) {
		this.described = described;
		hiding = showHidden ? new PreviewPresentation(false) : null;
		copyPackages();
		adapterFactory = new PresentationAdapterFactory(
				new ComposedAdapterFactory(List.of(new ReflectiveItemProviderAdapterFactory())),
				new PreviewPresentation(showHidden));
		domain = newDomain(newResourceSet());
		validation = new EditorValidation(domain, rules());
		findCode();
	}

	/** Leaves out the partitions that only the application's code can make, and shows what is hidden if it is to. */
	private static final class PreviewPresentation extends Presentation {

		private final boolean showHidden;

		PreviewPresentation(boolean showHidden) {
			super(true);
			this.showHidden = showHidden;
		}

		@Override
		public Partitioning parsePartitioning(String text) {
			try {
				return super.parsePartitioning(text);
			} catch (IllegalArgumentException e) {
				return Partitioning.NONE;
			}
		}

		@Override
		public boolean isHidden(EClass eClass) {
			return !showHidden && super.isHidden(eClass);
		}

		@Override
		public boolean isHidingEmptyGroups(EClass eClass) {
			return !showHidden && super.isHidingEmptyGroups(eClass);
		}

		@Override
		public List<TreeFilter> getFilters(EClass eClass) {
			return showHidden ? List.of() : super.getFilters(eClass);
		}
	}

	/**
	 * Why the navigator leaves an object out as the application starts, or
	 * {@code null} if it shows it. Only for a preview that shows what is hidden.
	 */
	public String whyHidden(EObject object) {
		EClass eClass = object.eClass();
		if (hiding.isHidden(eClass)) {
			EClass by = eClass.getEAllSuperTypes().stream().filter(hiding::isHidden).findFirst().orElse(eClass);
			return by.getName() + " is hidden.";
		}
		return hiding.getFilters(eClass).stream().filter(filter -> filter.on() && filter.hides(object)).findFirst()
				.map(filter -> "The filter " + filter.name() + " is on.").orElse(null);
	}

	/** Why the navigator leaves the node of a list out, or {@code null}. Only for a preview that shows what is hidden. */
	public String whyHidden(FeatureGroup group) {
		EClass owner = group.getOwner().eClass();
		return group.isShown() && hiding.isHidingEmptyGroups(owner)
				&& group.getValues().stream().allMatch(value -> whyHidden(value) != null)
						? owner.getName() + " hides its groups while they are empty."
						: null;
	}

	/** The class or feature of the model that one shown here is a copy of. */
	@SuppressWarnings("unchecked")
	public <T extends ENamedElement> T getDescribed(T copied) {
		if (copied instanceof EStructuralFeature feature) {
			return (T) getDescribed(feature.getEContainingClass()).getEStructuralFeature(feature.getName());
		}
		EPackage of = ((EClassifier) copied).getEPackage();
		return copies.entrySet().stream().filter(each -> each.getValue() == of)
				.map(each -> (T) each.getKey().getEClassifier(copied.getName())).findFirst().orElse(copied);
	}

	/** The copy shown here of a class or feature of the model. */
	@SuppressWarnings("unchecked")
	public <T extends ENamedElement> T getCopy(T original) {
		if (original instanceof EStructuralFeature feature) {
			return (T) getCopy(feature.getEContainingClass()).getEStructuralFeature(feature.getName());
		}
		EPackage copy = copies.get(((EClassifier) original).getEPackage());
		return copy == null ? original : (T) copy.getEClassifier(original.getName());
	}

	/**
	 * The copy shown here of the class or feature that has the same place in the
	 * model as another, such as one read from the same file apart from this;
	 * {@code null} if there is none.
	 */
	@SuppressWarnings("unchecked")
	public <T extends ENamedElement> T find(T other) {
		if (other instanceof EStructuralFeature feature) {
			EClass owner = find(feature.getEContainingClass());
			return owner == null ? null : (T) owner.getEStructuralFeature(feature.getName());
		}
		EClassifier classifier = (EClassifier) other;
		return (T) copies.values().stream().filter(copy -> isSame(copy, classifier.getEPackage()))
				.map(copy -> copy.getEClassifier(classifier.getName())).filter(Objects::nonNull).findFirst().orElse(null);
	}

	/** Whether a package, perhaps read apart from this, is one of the model shown here. */
	public boolean shows(EPackage other) {
		return copies.keySet().stream().anyMatch(each -> isSame(each, other));
	}

	private static boolean isSame(EPackage some, EPackage other) {
		return Objects.equals(some.getNsURI(), other.getNsURI()) && Objects.equals(some.getName(), other.getName());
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

	/** The rules in the model's annotations, without those with mistakes and those about placeholders. */
	private ValidatorRegistry rules() {
		return ModelRules.registry(classes(), rule -> Collections.disjoint(rule.features(), placeholders),
				ruleMistakes::add);
	}

	private List<EClass> classes() {
		return ModelPackages.classes(copies.get(described));
	}

	/** Finds what only the application's code can run: operations, and constraints EMF generates methods for. */
	private void findCode() {
		for (EClass eClass : classes()) {
			for (EOperation operation : eClass.getEOperations()) {
				if (EcoreUtil.isInvariant(operation)) {
					codeRules.add(DisplayNames.name(eClass) + "'s " + operation.getName());
				} else {
					operations.add(operation);
				}
			}
			for (String constraint : EcoreUtil.getConstraints(eClass)) {
				codeRules.add(DisplayNames.name(eClass) + "'s " + constraint);
			}
		}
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

	/** Applies what is right in an application's model files, as {@link #apply(Map)} does. */
	public List<FileProblem> apply(Application application) {
		Map<EPackage, VernacularModel> files = new HashMap<>();
		for (DomainPackage each : ApplicationDesign.packagesOf(application)) {
			if (each.getFile() != null) {
				files.put(each.getDescribed(), each.getFile());
			}
		}
		return apply(files);
	}

	/**
	 * The setting in the application's model files that a setting applied here is
	 * a copy of, such as a page's {@link Initialization.Page#setting()}; {@code
	 * null} if there is none.
	 */
	public EObject getOriginal(EObject applied) {
		return originals.get(applied);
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
		originals.clear();
		// The file being designed comes first: its palette's names win.
		List<EPackage> packages = new ArrayList<>(ModelPackages.of(described));
		packages.remove(described);
		packages.addFirst(described);
		packages.removeIf(each -> files.get(each) == null || files.get(each).eResource() == null);
		IconSet icons = new IconSet(packages, packages.stream().map(files::get).toList());
		Map<URI, String> images = icons.images();
		copies.forEach((original, copy) -> {
			VernacularModel file = files.get(original);
			if (file != null) {
				applied.add(copy);
				problems.addAll(VernacularFiles.registerValid(copy, List.of(copyOf(file, icons, images))).getProblems());
			} else if (applied.remove(copy)) {
				VernacularFiles.unregister(copy);
			}
		});
		return problems;
	}

	/**
	 * A copy of a file as it is now, read as though from disk: images and
	 * translations are found beside it there, outside the workspace's own URIs,
	 * which not every image loader reads. Icons are as their designs are now,
	 * whatever has been saved.
	 */
	private VernacularModel copyOf(VernacularModel file, IconSet icons, Map<URI, String> images) {
		EcoreUtil.Copier copier = new EcoreUtil.Copier();
		VernacularModel copy = (VernacularModel) copier.copy(file);
		copier.copyReferences();
		copier.forEach((original, copied) -> originals.put(copied, original));
		if (file.eResource() != null && file.eResource().getURI() != null) {
			URI uri = CommonPlugin.asLocalURI(file.eResource().getURI());
			VernacularFiles.newResourceSet().createResource(uri).getContents().add(copy);
			List<IconHolder> copied = IconHolder.of(copy);
			List<IconHolder> holders = IconHolder.of(file);
			for (int i = 0; i < holders.size(); i++) {
				URI image = holders.get(i).getDesign() == null ? null : icons.imageOf(holders.get(i));
				if (images.containsKey(image)) {
					URI drawn = write(images.get(image), images.get(IconSet.disabledOf(image)));
					if (drawn != null) {
						copied.get(i).settings().eSet(copied.get(i).image(), drawn.toString());
					}
				}
			}
		}
		return copy;
	}

	/** Writes an icon to a file of this preview's own; one that looks different has another name, as images are cached. */
	private URI write(String image, String disabled) {
		try {
			if (drawings == null) {
				drawings = Files.createTempDirectory("vernacular-preview");
			}
			String name = UUID.nameUUIDFromBytes(image.getBytes(StandardCharsets.UTF_8)).toString();
			Path file = drawings.resolve(name + ".svg");
			if (!Files.exists(file)) {
				if (disabled != null) {
					Files.writeString(drawings.resolve(name + "-disabled.svg"), disabled);
				}
				Files.writeString(file, image);
			}
			return URI.createFileURI(file.toString());
		} catch (IOException e) {
			// What was saved last shows instead.
			return null;
		}
	}

	private void deleteDrawings() {
		if (drawings == null) {
			return;
		}
		try (DirectoryStream<Path> files = Files.newDirectoryStream(drawings)) {
			for (Path file : files) {
				Files.delete(file);
			}
			Files.delete(drawings);
		} catch (IOException e) {
			// They are temporary files.
		}
		drawings = null;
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
		document = uri;
		domain = newDomain(resources);
		root = newRoot;
		validation.setEditingDomain(domain);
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

	private VernacularEditingDomain newDomain(ResourceSet resources) {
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

	/**
	 * Gives what {@link #getAdapterFactory()} does, with the problems found in the
	 * objects over their icons.
	 */
	public AdapterFactory getLabelAdapterFactory() {
		return validation.getAdapterFactory();
	}

	/**
	 * Checks what is shown after each change, by EMF's own checks and the rules in
	 * the model's annotations. Rules about placeholders are left out, as are those
	 * with {@linkplain #getRuleMistakes() mistakes}, and rules in code aren't run.
	 */
	public EditorValidation getValidation() {
		return validation;
	}

	/** What is wrong in the rules in the model's annotations. */
	public List<String> getRuleMistakes() {
		return List.copyOf(ruleMistakes);
	}

	/** The names of the constraints that the application's code checks, such as {@code Book's validIsbn}: they aren't checked here. */
	public List<String> getCodeRules() {
		return List.copyOf(codeRules);
	}

	/**
	 * The object actions of the application: those that set values, and one for
	 * each operation, disabled because it takes the application's code, in a
	 * submenu that says so.
	 */
	public Interaction getInteraction() {
		Interaction interaction = Interaction.fromAnnotations();
		for (EOperation operation : operations) {
			interaction.action(ObjectAction.forOperation(operation).enabledWhen(objects -> NEEDS_CODE)
					.placed(null, NOT_RUN, Integer.MAX_VALUE));
		}
		return interaction;
	}

	/** The names of the features whose values code computes, such as {@code Writer.bookCount}: they are placeholders here. */
	public List<String> getPlaceholders() {
		return placeholders.stream().map(each -> DisplayNames.name(each.getEContainingClass()) + "'s "
				+ DisplayNames.name(each).toLowerCase()).toList();
	}

	/** Whether code computes a feature shown here, so that its value is a placeholder. */
	boolean isPlaceholder(EStructuralFeature copied) {
		return placeholders.contains(copied);
	}

	/** Takes the settings off the copied packages, and stops following the model. */
	public void dispose() {
		validation.dispose();
		adapterFactory.dispose();
		applied.forEach(VernacularFiles::unregister);
		applied.clear();
		deleteDrawings();
	}
}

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

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.StringJoiner;

import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.common.command.CommandWrapper;
import org.eclipse.emf.common.command.UnexecutableCommand;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EEnumLiteral;
import org.eclipse.emf.ecore.ENamedElement;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.ETypedElement;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.impl.ResourceImpl;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.edit.command.AddCommand;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.edit.domain.AdapterFactoryEditingDomain;
import org.eclipse.emf.edit.domain.EditingDomain;

import com.humanfactor.emf.vernacular.edit.DisplayNames;
import com.humanfactor.emf.vernacular.edit.Interaction;
import com.humanfactor.emf.vernacular.edit.action.ObjectAction;
import com.humanfactor.emf.vernacular.edit.behavior.Behavior;
import com.humanfactor.emf.vernacular.edit.file.VernacularFiles;
import com.humanfactor.emf.vernacular.expression.path.ModelPackages;
import com.humanfactor.emf.vernacular.model.IconDesign;
import com.humanfactor.emf.vernacular.model.VernacularModel;
import com.humanfactor.emf.vernacular.model.VernacularPackage;
import com.humanfactor.emf.vernacular.workbench.design.Application;
import com.humanfactor.emf.vernacular.workbench.design.DesignFactory;
import com.humanfactor.emf.vernacular.workbench.design.DesignPackage;
import com.humanfactor.emf.vernacular.workbench.design.DomainClass;
import com.humanfactor.emf.vernacular.workbench.design.DomainElement;
import com.humanfactor.emf.vernacular.workbench.design.DomainEnum;
import com.humanfactor.emf.vernacular.workbench.design.DomainFeature;
import com.humanfactor.emf.vernacular.workbench.design.DomainPackage;

/**
 * An application being designed, by the parts of its model: every class,
 * feature and enumeration, with what the application's Vernacular model file
 * says about each. The file itself is arranged by context; this is the other
 * way round, as the application's domain expert knows it. A model of several
 * packages has a file for each, and the application shows them all.
 *
 * <pre>
 * ApplicationDesign.addActions(document.getInteraction());
 * document.setBehavior(ApplicationDesign.addTo(behavior));
 * // each time a file is opened
 * Application application = ApplicationDesign.open(file, describedPackage, otherFiles);
 * </pre>
 *
 * The {@link Application} and what it holds have no state of their own. What
 * they say is computed from the file and followed as the file changes, by any
 * editor, Undo included. Customizing something adds its entry to the file, and
 * {@link DomainElement#resetToDefault() resetting} it removes its entries;
 * both undo.
 */
public final class ApplicationDesign {

	private static final DesignPackage D = DesignPackage.eINSTANCE;

	/** The design-time objects' resource: no file, so saving the document doesn't write them. */
	private static final URI RESOURCE = URI.createURI("vernacular-design:/application");

	private ApplicationDesign() {
	}

	/**
	 * Adds what the design-time objects compute and do to the behavior of the
	 * documents that will show them, and returns it. It also takes effect for
	 * them, and loads their labels, forms and filters from this bundle's own
	 * Vernacular model file.
	 */
	public static Behavior addTo(Behavior behavior) {
		register(behavior);
		behavior.install(D);
		VernacularFiles.load(D, URI.createPlatformPluginURI(
				"/com.humanfactor.emf.vernacular.workbench/model/workbench.vernacular", true));
		return behavior;
	}

	/** A generated icon design that somebody changes is theirs: generating the icons again leaves it as it is. */
	private static void keepChangedIcons(Behavior behavior) {
		VernacularPackage p = VernacularPackage.eINSTANCE;
		for (EClass part : List.of(p.getIconDesign(), p.getShapeDesign(), p.getFigureDesign(), p.getBadgeDesign())) {
			for (EStructuralFeature feature : part.getEStructuralFeatures()) {
				if (feature != p.getIconDesign_Generated()) {
					behavior.react(feature, (domain, object, change) -> {
						EObject design = object instanceof IconDesign ? object : object.eContainer();
						return design instanceof IconDesign icon && icon.isGenerated()
								? SetCommand.create(domain, icon, p.getIconDesign_Generated(), false)
								: null;
					});
				}
			}
		}
	}

	private static void register(Behavior behavior) {
		keepChangedIcons(behavior);
		ApplicationIcons.addTo(behavior);
		ApplicationPalette.addTo(behavior);
		behavior
				.derived(D.getDomainPackage_Name(), p -> nameOf(((DomainPackage) p).getDescribed()), "described")
				.derived(D.getDomainPackage_FileName(), p -> fileName(((DomainPackage) p).getFile()), "file")
				.derived(D.getDomainPackage_Index(), p -> SettingsIndex.of(((DomainPackage) p).getFile()),
						SettingsIndex.dependencies("file"))
				.derived(D.getDomainPackage_Inheritable(), p -> InheritedSettings.of(((DomainPackage) p).getFile()),
						InheritedSettings.dependencies("file"))
				.derived(D.getDomainPackage_Preferences(), p -> {
					VernacularModel file = ((DomainPackage) p).getFile();
					return file == null ? List.of() : List.copyOf(file.getPreferences());
				}, "file.preferences")
				.derived(D.getDomainPackage_Unresolved(), p -> unresolved((DomainPackage) p), "index")
				.derived(D.getDomainElement_Name(), e -> nameOf(((DomainElement) e).getElement()), "element")
				.derived(D.getDomainElement_Entries(), e -> entries((DomainElement) e),
						"^(DomainPackage).index, ^(DomainClass).^(DomainPackage).index")
				.derived(D.getDomainElement_Customized(), e -> !((DomainElement) e).getEntries().isEmpty(), "entries")
				.derived(D.getDomainElement_Contexts(), e -> contextNames((DomainElement) e), "entries")
				.derived(D.getDomainClass_SuperTypes(), c -> names(eClass(c).getESuperTypes()), "element")
				.derived(D.getDomainClass_Inherited(), c -> inherited((DomainClass) c),
						"^(Application).inheritable, ^(Application).packages.inheritable")
				.derived(D.getDomainFeature_Type(), f -> type((ETypedElement) ((DomainFeature) f).getElement()), "element")
				.derived(D.getDomainEnum_Values(), e -> names(((EEnum) ((DomainEnum) e).getElement()).getELiterals()),
						"element")
				.operation(D.getDomainElement__ResetToDefault(), (element, arguments) -> {
					reset((DomainElement) element);
					return null;
				});
	}

	/**
	 * Adds the actions of the design-time objects to an interaction: Customize,
	 * with each context the object has no entry in, and Reset to Default. Call
	 * it before the document gets its behavior, which adds the actions that an
	 * interaction doesn't have, without their conditions.
	 */
	public static Interaction addActions(Interaction interaction) {
		int order = 0;
		for (EReference context : SettingsIndex.CONTEXTS) {
			interaction.action(ObjectAction
					.on(D.getDomainElement(), "vernacular.customize." + context.getName(), DisplayNames.name(context))
					.placed("customize", "Customize", order++)
					.visibleWhen(objects -> objects.stream()
							.allMatch(object -> missingContexts((DomainElement) object).contains(context)))
					.command((domain, object) -> customize(domain, (DomainElement) object, context))
					.selectingAffected());
		}
		DisplayNames.setName(D.getDomainElement__ResetToDefault(), "Reset to Default");
		interaction.action(ObjectAction.forOperation(D.getDomainElement__ResetToDefault())
				.placed("customize", null, order)
				.enabledWhen(objects -> objects.stream().anyMatch(object -> ((DomainElement) object).isCustomized())
						? null : "the file says nothing about it"));
		return interaction;
	}

	/**
	 * Shows a file's settings by the parts of the model it describes. The
	 * application goes in the file's resource set, so commands and Undo cover
	 * both, but in no file. An application that already shows the file there is
	 * replaced, such as when the model it describes has changed.
	 *
	 * @param file      the open file's root
	 * @param described the package it describes
	 * @param others    the files of the model's other packages, matched by their
	 *                  {@code packageURI}: open them in the same resource set. A
	 *                  package without one is shown, and can't be customized
	 */
	public static Application open(VernacularModel file, EPackage described, VernacularModel... others) {
		close(file);
		Application application = create(file, described, others);
		Resource resource = new ResourceImpl(RESOURCE);
		resource.getContents().add(application);
		file.eResource().getResourceSet().getResources().add(resource);
		return application;
	}

	/** Stops showing a file by the parts of the model it describes. */
	public static void close(VernacularModel file) {
		Application shown = of(file);
		if (shown != null) {
			file.eResource().getResourceSet().getResources().remove(shown.eResource());
		}
	}

	/**
	 * An application with every class, feature and enumeration of a package and
	 * of the other packages of its {@linkplain ModelPackages#of model}, in their
	 * order.
	 */
	public static Application create(VernacularModel file, EPackage described, VernacularModel... others) {
		Application application = DesignFactory.eINSTANCE.createApplication();
		fill(application, Objects.requireNonNull(described, "described"), Objects.requireNonNull(file, "file"));
		for (EPackage ePackage : ModelPackages.of(described)) {
			if (ePackage != described) {
				DomainPackage other = DesignFactory.eINSTANCE.createDomainPackage();
				fill(other, ePackage, Arrays.stream(others).filter(each -> describes(each, ePackage)).findFirst()
						.orElse(null));
				application.getPackages().add(other);
			}
		}
		return application;
	}

	/** Whether a file describes a package, in any version. */
	public static boolean describes(VernacularModel file, EPackage ePackage) {
		return file.getPackageURI() != null && file.getPackageURI().equals(VernacularFiles.packageURI(ePackage));
	}

	private static void fill(DomainPackage domain, EPackage described, VernacularModel file) {
		domain.setFile(file);
		domain.setDescribed(described);
		for (EClassifier classifier : described.getEClassifiers()) {
			if (classifier instanceof EClass eClass) {
				DomainClass type = DesignFactory.eINSTANCE.createDomainClass();
				type.setElement(eClass);
				for (EStructuralFeature declared : eClass.getEStructuralFeatures()) {
					DomainFeature feature = DesignFactory.eINSTANCE.createDomainFeature();
					feature.setElement(declared);
					type.getFeatures().add(feature);
				}
				domain.getTypes().add(type);
			} else if (classifier instanceof EEnum) {
				DomainEnum type = DesignFactory.eINSTANCE.createDomainEnum();
				type.setElement(classifier);
				domain.getTypes().add(type);
			}
		}
	}

	/** The application that shows a file in its resource set, or {@code null}. */
	public static Application of(VernacularModel file) {
		if (file == null || file.eResource() == null || file.eResource().getResourceSet() == null) {
			return null;
		}
		return file.eResource().getResourceSet().getResources().stream()
				.filter(resource -> RESOURCE.equals(resource.getURI())).flatMap(resource -> resource.getContents().stream())
				.filter(Application.class::isInstance).map(Application.class::cast)
				.filter(application -> packageOf(application, file) != null).findFirst().orElse(null);
	}

	/** The application that shows the file a setting is in, or a new setting will be in; {@code null} if none does. */
	static Application shownWith(EObject setting) {
		EObject at = setting;
		for (EObject up = at; up != null; up = Behavior.parentOf(up)) {
			at = up;
		}
		return at instanceof VernacularModel file ? of(file) : null;
	}

	/** An application's packages, the one it was opened for first. */
	public static List<DomainPackage> packagesOf(Application application) {
		List<DomainPackage> packages = new ArrayList<>();
		packages.add(application);
		packages.addAll(application.getPackages());
		return packages;
	}

	/** The package whose file an entry or any other part of a file is in, or {@code null}. */
	public static DomainPackage packageOf(Application application, EObject part) {
		EObject root = EcoreUtil.getRootContainer(part);
		return packagesOf(application).stream().filter(each -> each.getFile() == root).findFirst().orElse(null);
	}

	/** The file of one of an application's packages, or {@code null}. */
	static VernacularModel fileOf(Application application, EPackage described) {
		return packagesOf(application).stream().filter(each -> each.getDescribed() == described)
				.map(DomainPackage::getFile).filter(Objects::nonNull).findFirst().orElse(null);
	}

	/** Whether there is a file, and it can be changed. */
	static boolean isEditable(VernacularModel file) {
		if (file == null) {
			return false;
		}
		EditingDomain domain = AdapterFactoryEditingDomain.getEditingDomainFor(file);
		return domain == null || file.eResource() == null || !domain.isReadOnly(file.eResource());
	}

	/**
	 * The package that a setting's file describes, or {@code null} while no
	 * application shows the file. It needs only the setting, so any number of
	 * files can be open: give it to the file's references and its check. A new
	 * setting that isn't in a file yet counts as in the one it will be created
	 * in.
	 */
	public static EPackage describedBy(EObject setting) {
		EObject at = setting;
		for (EObject up = at; up != null; up = Behavior.parentOf(up)) {
			at = up;
		}
		if (at instanceof DomainPackage domain) {
			return domain.getDescribed();
		}
		Application application = at instanceof VernacularModel file ? of(file) : null;
		return application == null ? null : packageOf(application, at).getDescribed();
	}

	/** Whether an object is an entry of a file, for a class, a feature or an enumeration. */
	public static boolean isEntry(EObject object) {
		return SettingsIndex.keyOf(object) != null;
	}

	/** The part of the model that an entry of the file is about, or {@code null} if the model doesn't have it. */
	public static DomainElement subjectOf(Application application, EObject entry) {
		String key = SettingsIndex.keyOf(entry);
		DomainPackage domain = key == null ? null : packageOf(application, entry);
		if (domain == null) {
			return null;
		}
		for (DomainElement type : domain.getTypes()) {
			if (key.equals(SettingsIndex.keyOf(type))) {
				return type;
			}
			if (type instanceof DomainClass owner) {
				for (DomainFeature feature : owner.getFeatures()) {
					if (key.equals(SettingsIndex.keyOf(feature))) {
						return feature;
					}
				}
			}
		}
		return null;
	}

	/** The context an entry is in, such as the file's forms: for a feature's entry, that of its class's. */
	public static EReference contextOf(EObject entry) {
		EObject at = entry;
		while (at != null && !(at.eContainer() instanceof VernacularModel)) {
			at = at.eContainer();
		}
		return at == null ? null : (EReference) at.eContainmentFeature();
	}

	/**
	 * The contexts that could customize a part of the model and don't yet, as the
	 * file's references: none if its package has no file.
	 */
	public static List<EReference> missingContexts(DomainElement element) {
		DomainPackage domain = packageOf(element);
		if (domain == null || domain.getFile() == null) {
			return List.of();
		}
		Set<EReference> present = new LinkedHashSet<>();
		element.getEntries().forEach(entry -> present.add(contextOf(entry)));
		return SettingsIndex.contextsFor(element).stream().filter(context -> !present.contains(context)).toList();
	}

	/**
	 * A command that adds an entry for a part of the model to a context. For a
	 * feature whose class has no entry there, it adds the class's too. The new
	 * entry is the command's result.
	 */
	public static Command customize(EditingDomain domain, DomainElement element, EReference context) {
		if (!missingContexts(element).contains(context)) {
			return UnexecutableCommand.INSTANCE;
		}
		VernacularModel file = packageOf(element).getFile();
		if (!(element instanceof DomainFeature)) {
			return AddCommand.create(domain, file, context, SettingsIndex.newEntry(context.getEReferenceType(), element));
		}
		EReference features = SettingsIndex.featuresOf(context);
		EObject entry = SettingsIndex.newEntry(features.getEReferenceType(), element);
		DomainElement owner = (DomainElement) element.eContainer();
		for (EObject ownerEntry : owner.getEntries()) {
			if (contextOf(ownerEntry) == context) {
				return AddCommand.create(domain, ownerEntry, features, entry);
			}
		}
		EObject ownerEntry = SettingsIndex.newEntry(context.getEReferenceType(), owner);
		SettingsIndex.list(ownerEntry, features).add(entry);
		return new CommandWrapper(AddCommand.create(domain, file, context, ownerEntry)) {
			/** The feature's entry, not that of its class, which only holds it. */
			@Override
			public Collection<?> getAffectedObjects() {
				return List.of(entry);
			}
		};
	}

	/** Removes an element's entries, and those of its class that then say nothing. */
	private static void reset(DomainElement element) {
		for (EObject entry : List.copyOf(element.getEntries())) {
			EObject owner = entry.eContainer();
			EcoreUtil.remove(entry);
			if (element instanceof DomainFeature && SettingsIndex.isEmpty(owner)) {
				EcoreUtil.remove(owner);
			}
		}
	}

	private static List<EObject> entries(DomainElement element) {
		DomainPackage domain = packageOf(element);
		return domain == null ? List.of() : ((SettingsIndex) domain.getIndex()).get(element);
	}

	private static List<EObject> unresolved(DomainPackage domain) {
		Set<String> known = new LinkedHashSet<>();
		domain.getTypes().forEach(type -> known.add(SettingsIndex.keyOf(type)));
		return ((SettingsIndex) domain.getIndex()).typesNotIn(known);
	}

	private static List<String> inherited(DomainClass type) {
		if (!(EcoreUtil.getRootContainer(type) instanceof Application application)) {
			return List.of();
		}
		Map<EPackage, InheritedSettings> settings = new HashMap<>();
		packagesOf(application).forEach(
				each -> settings.put(each.getDescribed(), (InheritedSettings) each.getInheritable()));
		return InheritedSettings.describe(eClass(type), settings);
	}

	private static String contextNames(DomainElement element) {
		Set<String> names = new LinkedHashSet<>();
		element.getEntries().forEach(entry -> names.add(DisplayNames.name(contextOf(entry))));
		return names.isEmpty() ? null : String.join(", ", names);
	}

	private static DomainPackage packageOf(DomainElement element) {
		for (EObject at = element; at != null; at = at.eContainer()) {
			if (at instanceof DomainPackage domain) {
				return domain;
			}
		}
		return null;
	}

	private static String fileName(VernacularModel file) {
		return file == null || file.eResource() == null || file.eResource().getURI() == null ? null
				: URI.decode(file.eResource().getURI().lastSegment());
	}

	private static EClass eClass(EObject type) {
		return (EClass) ((DomainClass) type).getElement();
	}

	private static String nameOf(ENamedElement element) {
		return element == null ? null : element.getName();
	}

	private static String names(Collection<? extends ENamedElement> elements) {
		StringJoiner names = new StringJoiner(", ");
		elements.forEach(element -> names.add(
				element instanceof EEnumLiteral literal ? literal.getLiteral() : String.valueOf(element.getName())));
		return elements.isEmpty() ? null : names.toString();
	}

	private static String type(ETypedElement feature) {
		String type = nameOf(feature.getEType());
		return feature.isMany() ? type + " [*]" : type;
	}
}

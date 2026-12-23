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

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.StringJoiner;

import org.eclipse.emf.common.command.Command;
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
import org.eclipse.emf.edit.domain.EditingDomain;

import com.humanfactor.emf.vernacular.edit.DisplayNames;
import com.humanfactor.emf.vernacular.edit.Interaction;
import com.humanfactor.emf.vernacular.edit.action.ObjectAction;
import com.humanfactor.emf.vernacular.edit.behavior.Behavior;
import com.humanfactor.emf.vernacular.edit.file.VernacularFiles;
import com.humanfactor.emf.vernacular.model.VernacularModel;
import com.humanfactor.emf.vernacular.workbench.design.Application;
import com.humanfactor.emf.vernacular.workbench.design.DesignFactory;
import com.humanfactor.emf.vernacular.workbench.design.DesignPackage;
import com.humanfactor.emf.vernacular.workbench.design.DomainClass;
import com.humanfactor.emf.vernacular.workbench.design.DomainElement;
import com.humanfactor.emf.vernacular.workbench.design.DomainEnum;
import com.humanfactor.emf.vernacular.workbench.design.DomainFeature;

/**
 * An application being designed, by the parts of its model: every class,
 * feature and enumeration, with what the application's Vernacular model file
 * says about each. The file itself is arranged by context; this is the other
 * way round, as the application's domain expert knows it.
 *
 * <pre>
 * ApplicationDesign.addActions(document.getInteraction());
 * document.setBehavior(ApplicationDesign.addTo(behavior));
 * // each time a file is opened
 * Application application = ApplicationDesign.open(file, describedPackage);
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

	private static void register(Behavior behavior) {
		behavior
				.derived(D.getApplication_Name(), a -> nameOf(((Application) a).getDescribed()), "described")
				.derived(D.getApplication_Index(), a -> SettingsIndex.of(((Application) a).getFile()),
						SettingsIndex.dependencies("file"))
				.derived(D.getApplication_Inheritable(), a -> InheritedSettings.of(((Application) a).getFile()),
						InheritedSettings.dependencies("file"))
				.derived(D.getApplication_Preferences(), a -> {
					VernacularModel file = ((Application) a).getFile();
					return file == null ? List.of() : List.copyOf(file.getPreferences());
				}, "file.preferences")
				.derived(D.getApplication_Unresolved(), a -> unresolved((Application) a), "index")
				.derived(D.getDomainElement_Name(), e -> nameOf(((DomainElement) e).getElement()), "element")
				.derived(D.getDomainElement_Entries(), e -> entries((DomainElement) e),
						"^(Application).index, ^(DomainClass).^(Application).index")
				.derived(D.getDomainElement_Customized(), e -> !((DomainElement) e).getEntries().isEmpty(), "entries")
				.derived(D.getDomainElement_Contexts(), e -> contextNames((DomainElement) e), "entries")
				.derived(D.getDomainClass_SuperTypes(), c -> names(eClass(c).getESuperTypes()), "element")
				.derived(D.getDomainClass_Inherited(), c -> inherited((DomainClass) c), "^(Application).inheritable")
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
					.command((domain, object) -> customize(domain, (DomainElement) object, context)));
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
	 * both, but in no file.
	 *
	 * @param file      the open file's root
	 * @param described the package it describes
	 */
	public static Application open(VernacularModel file, EPackage described) {
		Application application = create(file, described);
		Resource resource = new ResourceImpl(RESOURCE);
		resource.getContents().add(application);
		file.eResource().getResourceSet().getResources().add(resource);
		return application;
	}

	/** An application with every class, feature and enumeration of a package, in the package's order. */
	public static Application create(VernacularModel file, EPackage described) {
		Application application = DesignFactory.eINSTANCE.createApplication();
		application.setFile(Objects.requireNonNull(file, "file"));
		application.setDescribed(Objects.requireNonNull(described, "described"));
		for (EClassifier classifier : described.getEClassifiers()) {
			if (classifier instanceof EClass eClass) {
				DomainClass type = DesignFactory.eINSTANCE.createDomainClass();
				type.setElement(eClass);
				for (EStructuralFeature declared : eClass.getEStructuralFeatures()) {
					DomainFeature feature = DesignFactory.eINSTANCE.createDomainFeature();
					feature.setElement(declared);
					type.getFeatures().add(feature);
				}
				application.getTypes().add(type);
			} else if (classifier instanceof EEnum) {
				DomainEnum type = DesignFactory.eINSTANCE.createDomainEnum();
				type.setElement(classifier);
				application.getTypes().add(type);
			}
		}
		return application;
	}

	/** The application that shows a file in its resource set, or {@code null}. */
	public static Application of(VernacularModel file) {
		if (file == null || file.eResource() == null || file.eResource().getResourceSet() == null) {
			return null;
		}
		return file.eResource().getResourceSet().getResources().stream()
				.filter(resource -> RESOURCE.equals(resource.getURI())).flatMap(resource -> resource.getContents().stream())
				.filter(Application.class::isInstance).map(Application.class::cast)
				.filter(application -> application.getFile() == file).findFirst().orElse(null);
	}

	/** Whether an object is an entry of a file, for a class, a feature or an enumeration. */
	public static boolean isEntry(EObject object) {
		return SettingsIndex.keyOf(object) != null;
	}

	/** The part of the model that an entry of the file is about, or {@code null} if the model doesn't have it. */
	public static DomainElement subjectOf(Application application, EObject entry) {
		String key = SettingsIndex.keyOf(entry);
		if (key == null) {
			return null;
		}
		for (DomainElement type : application.getTypes()) {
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

	/** The contexts that could customize a part of the model and don't yet, as the file's references. */
	public static List<EReference> missingContexts(DomainElement element) {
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
		VernacularModel file = applicationOf(element).getFile();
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
		return AddCommand.create(domain, file, context, ownerEntry);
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
		Application application = applicationOf(element);
		return application == null ? List.of() : ((SettingsIndex) application.getIndex()).get(element);
	}

	private static List<EObject> unresolved(Application application) {
		Set<String> known = new LinkedHashSet<>();
		application.getTypes().forEach(type -> known.add(SettingsIndex.keyOf(type)));
		return ((SettingsIndex) application.getIndex()).typesNotIn(known);
	}

	private static List<String> inherited(DomainClass type) {
		return type.eContainer() instanceof Application application
				? ((InheritedSettings) application.getInheritable()).describe(eClass(type)) : List.of();
	}

	private static String contextNames(DomainElement element) {
		Set<String> names = new LinkedHashSet<>();
		element.getEntries().forEach(entry -> names.add(DisplayNames.name(contextOf(entry))));
		return names.isEmpty() ? null : String.join(", ", names);
	}

	private static Application applicationOf(EObject element) {
		for (EObject at = element; at != null; at = at.eContainer()) {
			if (at instanceof Application application) {
				return application;
			}
		}
		return null;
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

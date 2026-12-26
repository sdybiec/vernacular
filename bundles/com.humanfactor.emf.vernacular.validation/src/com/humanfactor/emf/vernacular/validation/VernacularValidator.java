/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.validation;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.eclipse.emf.common.notify.Notifier;
import org.eclipse.emf.common.util.BasicDiagnostic;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.util.DiagnosticChain;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EDataType;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EValidator;
import org.eclipse.emf.ecore.impl.EValidatorRegistryImpl;
import org.eclipse.emf.ecore.util.Diagnostician;
import org.eclipse.emf.ecore.util.EObjectValidator;

import com.humanfactor.emf.bindery.keys.EDocumentKeyPolicies;
import com.humanfactor.emf.vernacular.expression.path.ModelPath;

/**
 * An EMF {@link EValidator} that runs EMF's structural checks and then the
 * {@link Rule}s in a {@link ValidatorRegistry}.
 * <p>
 * Use {@link #validate(EObject)} to check one object (as the
 * {@link com.humanfactor.emf.vernacular.validation.tracking.ValidationTracker} does after each
 * change), or {@link #validateTree(EObject)} to check an object and everything
 * it contains, with the registry's {@link ModelCheck}s. To make the rules run in EMF's own tooling, such as the
 * generated editor's Validate action, {@link #register(EValidator.Registry, EPackage...)
 * register} this validator for the model's packages.
 * <p>
 * Two objects with the same key are a problem as the reference's
 * {@linkplain #setKeyPolicies key policy} says, in place of EMF's own check of
 * {@code eKeys}, which is always an error. A {@linkplain Rules#uniqueBy rule}
 * about the same key reports it instead.
 */
public class VernacularValidator implements EValidator {

	/** The {@link Diagnostic#getSource() source} of the problems reported by rules. */
	public static final String DIAGNOSTIC_SOURCE = "com.humanfactor.emf.vernacular.validation";

	private final ValidatorRegistry registry;
	private final Map<EPackage, EValidator> generatedValidators = new java.util.concurrent.ConcurrentHashMap<>();
	private volatile boolean structuralChecks = true;
	private volatile Labels labels = Labels.DEFAULT;
	private volatile KeyProblems keys = new KeyProblems(new EDocumentKeyPolicies());
	private volatile Notifier document;

	public VernacularValidator(ValidatorRegistry registry) {
		this.registry = Objects.requireNonNull(registry, "registry");
	}

	public ValidatorRegistry getRegistry() {
		return registry;
	}

	/**
	 * Sets which references have keys and what a duplicate means, such as those a
	 * document's settings change; by default what the metamodel's {@code eKeys}
	 * and annotations say. Set new ones when a metamodel changes, and before a
	 * tracker tracks anything.
	 */
	public void setKeyPolicies(EDocumentKeyPolicies policies) {
		keys = new KeyProblems(Objects.requireNonNull(policies, "policies"));
	}

	public EDocumentKeyPolicies getKeyPolicies() {
		return keys.getPolicies();
	}

	/**
	 * Sets what holds the document: a resource set, a resource or an object. Keys
	 * that are unique in a whole document are compared across it. By default, or
	 * with {@code null}, they are compared under the object that
	 * {@link #checkModel} or {@link #validateTree} is given.
	 */
	public void setDocument(Notifier document) {
		this.document = document;
	}

	/**
	 * Returns the paths that checking an object of a class reads beyond the
	 * object, for a tracker: those of its rules and of its key policies.
	 */
	public List<ModelPath> getPaths(EClass eClass) {
		List<ModelPath> paths = registry.getPaths(eClass);
		List<ModelPath> ofKeys = structuralChecks ? keys.getPaths(eClass) : List.of();
		if (ofKeys.isEmpty()) {
			return paths;
		}
		List<ModelPath> all = new ArrayList<>(paths);
		all.addAll(ofKeys);
		return all;
	}

	/**
	 * Returns whether objects of a class have lists whose keys are compared
	 * across the document, so that a change under one root can make or solve a
	 * problem under another.
	 */
	public boolean comparesAcrossDocument(EClass eClass) {
		return structuralChecks && keys.comparesAcross(eClass);
	}

	/**
	 * Returns whether EMF's own checks (multiplicity, unique lists, proxies, data
	 * type facets, generated invariants) and those of keys run before the rules. On by default.
	 */
	public boolean isStructuralChecks() {
		return structuralChecks;
	}

	public void setStructuralChecks(boolean structuralChecks) {
		this.structuralChecks = structuralChecks;
	}

	public Labels getLabels() {
		return labels;
	}

	/**
	 * Sets the labels used in messages, both by rules and by EMF's structural
	 * checks.
	 */
	public void setLabels(Labels labels) {
		this.labels = Objects.requireNonNull(labels, "labels");
	}

	/**
	 * Registers this validator for packages in an EMF validator registry, such
	 * as {@link EValidator.Registry#INSTANCE}. A validator already registered for
	 * a package (typically the one EMF generates for models with invariants or
	 * data type constraints) is kept and runs as part of the structural checks.
	 */
	public void register(EValidator.Registry validatorRegistry, EPackage... packages) {
		for (EPackage ePackage : packages) {
			EValidator existing = validatorRegistry.getEValidator(ePackage);
			if (existing != null && existing != this) {
				generatedValidators.put(ePackage, existing);
			}
			validatorRegistry.put(ePackage, this);
		}
	}

	/**
	 * Uses a validator EMF generated for a package for that package's structural
	 * checks, instead of EMF's default checks alone.
	 */
	public void setGeneratedValidator(EPackage ePackage, EValidator validator) {
		if (validator == null) {
			generatedValidators.remove(ePackage);
		} else if (validator != this) {
			generatedValidators.put(ePackage, validator);
		}
	}

	/**
	 * Checks one object, without its contents.
	 *
	 * @return {@link Diagnostic#OK_INSTANCE} if there are no problems, otherwise a
	 *         diagnostic whose children are the problems found
	 */
	public Diagnostic validate(EObject object) {
		BasicDiagnostic chain = new BasicDiagnostic(DIAGNOSTIC_SOURCE, 0,
				labels.objectLabel(object), new Object[] { object });
		validate(object.eClass(), object, chain, createContext());
		return chain.getChildren().isEmpty() ? Diagnostic.OK_INSTANCE : chain;
	}

	/**
	 * Checks an object and everything it contains, using EMF's
	 * {@link Diagnostician} with this validator for every package.
	 */
	public Diagnostic validateTree(EObject root) {
		EValidatorRegistryImpl everyPackage = new EValidatorRegistryImpl() {
			private static final long serialVersionUID = 1L;

			@Override
			public Object get(Object key) {
				return VernacularValidator.this;
			}

			@Override
			public EValidator getEValidator(EPackage ePackage) {
				return VernacularValidator.this;
			}
		};
		Diagnostician diagnostician = new Diagnostician(everyPackage) {
			@Override
			public String getObjectLabel(EObject eObject) {
				return labels.objectLabel(eObject);
			}

			@Override
			public String getFeatureLabel(EStructuralFeature eStructuralFeature) {
				return labels.featureLabel(null, eStructuralFeature);
			}
		};
		Diagnostic result = diagnostician.validate(root);
		List<RuleDiagnostic> problems = checkModel(root);
		if (problems.isEmpty()) {
			return result;
		}
		BasicDiagnostic all = new BasicDiagnostic(result.getSource(), result.getCode(), result.getMessage(),
				result.getData().toArray());
		result.getChildren().forEach(all::add);
		problems.forEach(all::add);
		return all;
	}

	/**
	 * Runs the registry's {@linkplain ValidatorRegistry#registerModelCheck checks
	 * of whole models} on a root object, without the rules about single objects,
	 * and compares the keys that are unique in the whole {@linkplain #setDocument document}.
	 */
	public List<RuleDiagnostic> checkModel(EObject root) {
		List<RuleDiagnostic> problems = new ArrayList<>();
		if (structuralChecks) {
			problems.addAll(keys.checkAcross(root, document, registry, labels));
		}
		for (ModelCheck check : registry.getModelChecks()) {
			problems.addAll(check.check(root));
		}
		return problems;
	}

	@Override
	public boolean validate(EObject eObject, DiagnosticChain diagnostics, Map<Object, Object> context) {
		return validate(eObject.eClass(), eObject, diagnostics, context);
	}

	@Override
	public boolean validate(EClass eClass, EObject eObject, DiagnosticChain diagnostics,
			Map<Object, Object> context) {
		Map<Object, Object> ctx = context != null ? context : createContext();
		ctx.putIfAbsent(SubstitutionLabelProvider.class, substitutionLabels());
		DiagnosticReporter reporter = new DiagnosticReporter(eObject, diagnostics, labels);
		boolean valid = true;
		if (structuralChecks) {
			KeyProblems current = keys;
			valid = current.replacesEmf(eClass) ? checkWithoutKeys(current, eClass, eObject, diagnostics, ctx)
					: checkStructure(eClass, eObject, diagnostics, ctx);
			current.checkLists(eObject, registry, reporter);
		}
		for (ClassValidator<?> validator : registry.getValidators(eObject.eClass())) {
			validator.check(eObject, reporter);
		}
		return valid && reporter.getWorstSeverity() < Diagnostic.ERROR;
	}

	private boolean checkStructure(EClass eClass, EObject eObject, DiagnosticChain diagnostics,
			Map<Object, Object> context) {
		EValidator generated = generatedValidators.get(eClass.getEPackage());
		return generated != null ? generated.validate(eClass, eObject, diagnostics, context)
				: EObjectValidator.INSTANCE.validate_EveryDefaultConstraint(eObject, diagnostics, context);
	}

	/** Runs EMF's checks, and leaves out the problems with keys that key policies answer for. */
	private boolean checkWithoutKeys(KeyProblems current, EClass eClass, EObject eObject, DiagnosticChain diagnostics,
			Map<Object, Object> context) {
		// Always with a chain: without one, EMF stops at the first problem, which may be one left out.
		BasicDiagnostic found = new BasicDiagnostic();
		boolean valid = checkStructure(eClass, eObject, found, context);
		List<Diagnostic> kept = found.getChildren().stream().filter(problem -> !current.replaces(problem)).toList();
		if (diagnostics != null) {
			kept.forEach(diagnostics::add);
		}
		return valid || kept.isEmpty() && !found.getChildren().isEmpty();
	}

	@Override
	public boolean validate(EDataType eDataType, Object value, DiagnosticChain diagnostics,
			Map<Object, Object> context) {
		if (!structuralChecks) {
			return true;
		}
		EValidator generated = generatedValidators.get(eDataType.getEPackage());
		return (generated != null ? generated : EObjectValidator.INSTANCE).validate(eDataType, value, diagnostics,
				context);
	}

	private Map<Object, Object> createContext() {
		Map<Object, Object> context = new HashMap<>();
		context.put(SubstitutionLabelProvider.class, substitutionLabels());
		return context;
	}

	private SubstitutionLabelProvider substitutionLabels() {
		Labels current = labels;
		return new SubstitutionLabelProvider() {
			@Override
			public String getObjectLabel(EObject eObject) {
				return current.objectLabel(eObject);
			}

			@Override
			public String getFeatureLabel(EStructuralFeature eStructuralFeature) {
				return current.featureLabel(null, eStructuralFeature);
			}

			@Override
			public String getValueLabel(EDataType eDataType, Object value) {
				return EcoreValueLabels.label(eDataType, value);
			}
		};
	}

	/** Formats data values the way EMF does. */
	private static final class EcoreValueLabels {
		static String label(EDataType eDataType, Object value) {
			return org.eclipse.emf.ecore.util.EcoreUtil.convertToString(eDataType, value);
		}
	}
}

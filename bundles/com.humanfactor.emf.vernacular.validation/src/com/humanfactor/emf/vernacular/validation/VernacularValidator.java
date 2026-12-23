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
 */
public class VernacularValidator implements EValidator {

	/** The {@link Diagnostic#getSource() source} of the problems reported by rules. */
	public static final String DIAGNOSTIC_SOURCE = "com.humanfactor.emf.vernacular.validation";

	private final ValidatorRegistry registry;
	private final Map<EPackage, EValidator> generatedValidators = new java.util.concurrent.ConcurrentHashMap<>();
	private volatile boolean structuralChecks = true;
	private volatile Labels labels = Labels.DEFAULT;

	public VernacularValidator(ValidatorRegistry registry) {
		this.registry = Objects.requireNonNull(registry, "registry");
	}

	public ValidatorRegistry getRegistry() {
		return registry;
	}

	/**
	 * Returns whether EMF's own checks (multiplicity, unique lists, proxies, data
	 * type facets, generated invariants) run before the rules. On by default.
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
	 * of whole models} on a root object, without the rules about single objects.
	 */
	public List<RuleDiagnostic> checkModel(EObject root) {
		List<RuleDiagnostic> problems = new ArrayList<>();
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
		boolean valid = true;
		if (structuralChecks) {
			EValidator generated = generatedValidators.get(eClass.getEPackage());
			valid = generated != null
					? generated.validate(eClass, eObject, diagnostics, ctx)
					: EObjectValidator.INSTANCE.validate_EveryDefaultConstraint(eObject, diagnostics, ctx);
		}
		DiagnosticReporter reporter = new DiagnosticReporter(eObject, diagnostics, labels);
		for (ClassValidator<?> validator : registry.getValidators(eObject.eClass())) {
			validator.check(eObject, reporter);
		}
		return valid && reporter.getWorstSeverity() < Diagnostic.ERROR;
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

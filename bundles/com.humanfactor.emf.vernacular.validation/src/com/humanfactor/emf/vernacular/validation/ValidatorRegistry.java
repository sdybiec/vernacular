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
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

import org.eclipse.emf.ecore.EClass;

/**
 * Holds the {@link ClassValidator}s for a model. Looking up the validators for
 * a class also returns those registered for its supertypes, most general
 * first, so a subclass inherits every rule of the classes it extends.
 * <p>
 * The registry is safe to read from several threads; registration is expected
 * to happen once, at start-up.
 */
public final class ValidatorRegistry {

	private final Map<EClass, List<ClassValidator<?>>> byClass = new LinkedHashMap<>();
	private final List<ModelCheck> modelChecks = new java.util.concurrent.CopyOnWriteArrayList<>();
	private final Map<EClass, List<ClassValidator<?>>> resolved = new ConcurrentHashMap<>();

	/**
	 * Adds a validator. Several validators may be registered for one class; they
	 * run in registration order.
	 *
	 * @return this registry
	 */
	public synchronized ValidatorRegistry register(ClassValidator<?> validator) {
		Objects.requireNonNull(validator, "validator");
		byClass.computeIfAbsent(validator.getEClass(), k -> new ArrayList<>()).add(validator);
		resolved.clear();
		return this;
	}

	/**
	 * Adds a check of whole models, which runs after the validators.
	 *
	 * @return this registry
	 */
	public ValidatorRegistry registerModelCheck(ModelCheck check) {
		modelChecks.add(Objects.requireNonNull(check, "check"));
		return this;
	}

	/** Returns the checks of whole models, in the order they were added. */
	public List<ModelCheck> getModelChecks() {
		return List.copyOf(modelChecks);
	}

	/**
	 * Returns the validators that apply to instances of a class: those of its
	 * supertypes, most general first, then its own.
	 */
	public List<ClassValidator<?>> getValidators(EClass eClass) {
		List<ClassValidator<?>> validators = resolved.get(eClass);
		if (validators == null) {
			validators = resolve(eClass);
			resolved.put(eClass, validators);
		}
		return validators;
	}

	/**
	 * Returns whether any validator applies to a class.
	 */
	public boolean hasValidators(EClass eClass) {
		return !getValidators(eClass).isEmpty();
	}

	private synchronized List<ClassValidator<?>> resolve(EClass eClass) {
		List<ClassValidator<?>> result = new ArrayList<>();
		for (EClass superType : eClass.getEAllSuperTypes()) {
			result.addAll(byClass.getOrDefault(superType, List.of()));
		}
		result.addAll(byClass.getOrDefault(eClass, List.of()));
		return Collections.unmodifiableList(result);
	}
}

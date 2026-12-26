/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.validation.edit;

import java.util.Objects;

import org.eclipse.emf.common.notify.AdapterFactory;
import org.eclipse.emf.common.notify.Notifier;
import org.eclipse.emf.edit.domain.AdapterFactoryEditingDomain;

import com.humanfactor.emf.vernacular.validation.ValidatorRegistry;
import com.humanfactor.emf.vernacular.validation.VernacularValidator;
import com.humanfactor.emf.vernacular.validation.tracking.ValidationTracker;

/**
 * Live validation for an editor's model, set up in one place: a validator
 * whose messages use the item providers' names, a tracker that follows every
 * resource in the editing domain, and an adapter factory that adds problem
 * overlays to the editor's icons.
 * <p>
 * In an EMF-generated editor:
 *
 * <pre>
 * validation = new EditorValidation(editingDomain, LibraryValidators.createRegistry());
 * selectionViewer.setLabelProvider(new AdapterFactoryLabelProvider(validation.getAdapterFactory()));
 *
 * public &lt;T&gt; T getAdapter(Class&lt;T&gt; key) {
 *     T adapter = validation.getAdapter(key);
 *     return adapter != null ? adapter : super.getAdapter(key);
 * }
 *
 * public void dispose() {
 *     validation.dispose();
 *     ...
 * }
 * </pre>
 *
 * The Model Problems view then shows the editor's problems.
 */
public class EditorValidation {

	private AdapterFactoryEditingDomain domain;
	private Notifier scope;
	private final VernacularValidator validator;
	private final ValidationTracker tracker;
	private final ValidationDecoratorAdapterFactory adapterFactory;
	private boolean disposed;

	/** Starts validating everything in the domain's resource set. */
	public EditorValidation(AdapterFactoryEditingDomain domain, ValidatorRegistry registry) {
		this(domain, new VernacularValidator(registry));
	}

	/**
	 * Starts validating everything in the domain's resource set with a
	 * configured validator. The validator's labels are replaced by the domain's
	 * item-provider labels.
	 */
	public EditorValidation(AdapterFactoryEditingDomain domain, VernacularValidator validator) {
		this.domain = domain;
		this.validator = validator;
		validator.setLabels(new ItemProviderLabels(domain.getAdapterFactory()));
		tracker = new ValidationTracker(validator::validate);
		tracker.setModelCheck(validator::checkModel);
		tracker.setPaths(validator::getPaths);
		tracker.setComparedAcross(validator::comparesAcrossDocument);
		adapterFactory = new ValidationDecoratorAdapterFactory(domain.getAdapterFactory(), tracker);
		scope = domain.getResourceSet();
		validator.setDocument(scope);
		tracker.track(scope);
	}

	public AdapterFactoryEditingDomain getEditingDomain() {
		return domain;
	}

	/**
	 * Validates another domain's resource set in place of this one's, such as
	 * when an application opens another model with a domain of its own. The
	 * problems of the old resource set are dropped. The domain must use the same
	 * adapter factory, which the labels and overlays are built on.
	 *
	 * @throws IllegalArgumentException if the domain has another adapter factory
	 */
	public void setEditingDomain(AdapterFactoryEditingDomain newDomain) {
		setEditingDomain(newDomain, newDomain.getResourceSet());
	}

	/**
	 * Validates another domain's model in place of this one's, as
	 * {@link #setEditingDomain(AdapterFactoryEditingDomain)} does, but only
	 * {@code newScope} and everything it contains: a resource set, a resource or
	 * an object. Use it when the domain's resource set holds more than the model,
	 * such as an EMFStore project's, which is EMFStore's whole client workspace.
	 *
	 * @throws IllegalArgumentException if the domain has another adapter factory
	 */
	public void setEditingDomain(AdapterFactoryEditingDomain newDomain, Notifier newScope) {
		Objects.requireNonNull(newScope, "newScope");
		if (newDomain == domain && newScope == scope) {
			return;
		}
		if (newDomain.getAdapterFactory() != domain.getAdapterFactory()) {
			throw new IllegalArgumentException("The new domain must use the same adapter factory");
		}
		if (!disposed) {
			tracker.untrack(scope);
		}
		domain = newDomain;
		scope = newScope;
		validator.setDocument(scope);
		if (!disposed) {
			tracker.track(scope);
		}
	}

	/** What is validated: the domain's resource set, unless another scope was given. */
	public Notifier getScope() {
		return scope;
	}

	public VernacularValidator getValidator() {
		return validator;
	}

	public ValidationTracker getTracker() {
		return tracker;
	}

	/** The domain's adapter factory with problem overlays; use it for labels. */
	public AdapterFactory getAdapterFactory() {
		return adapterFactory;
	}

	/**
	 * Answers an editor's {@code getAdapter} for {@link ValidationTracker},
	 * {@link VernacularValidator} and {@link EditorValidation}; {@code null} for
	 * anything else.
	 */
	public <T> T getAdapter(Class<T> type) {
		if (type == ValidationTracker.class) {
			return type.cast(tracker);
		}
		if (type == VernacularValidator.class) {
			return type.cast(validator);
		}
		if (type == EditorValidation.class) {
			return type.cast(this);
		}
		return null;
	}

	/** Stops validating. The domain's own adapter factory is left alone. */
	public void dispose() {
		if (!disposed) {
			disposed = true;
			tracker.untrack(scope);
			adapterFactory.dispose();
		}
	}
}

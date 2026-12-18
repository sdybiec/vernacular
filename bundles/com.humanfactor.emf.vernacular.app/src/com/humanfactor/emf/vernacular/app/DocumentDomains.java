/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.app;

import java.util.function.Predicate;

import org.eclipse.emf.common.notify.AdapterFactory;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.ResourceSet;
import org.eclipse.emf.edit.domain.AdapterFactoryEditingDomain;
import com.humanfactor.emf.vernacular.edit.VernacularDomain;
import com.humanfactor.emf.vernacular.edit.VernacularEditingDomain;
import com.humanfactor.emf.vernacular.edit.access.ModelAccess;
import com.humanfactor.emf.vernacular.edit.behavior.Behavior;
import com.humanfactor.emf.vernacular.edit.delete.DeletionRules;

import com.humanfactor.emf.bindery.core.EDocumentCommandStack;
import com.humanfactor.emf.bindery.core.EDocumentStackOperation;

/**
 * Makes a {@link ModelDocument}'s editing domains and command stacks. The
 * default, {@link #STANDARD}, makes Vernacular's own
 * {@link VernacularEditingDomain} on Bindery's command stack. An optional
 * bundle supplies others, such as {@code com.humanfactor.emf.vernacular.transaction}'s
 * transactional domains; set them with
 * {@link ModelDocument#setDomains(DocumentDomains)} while no model is open.
 */
public interface DocumentDomains {

	/** Vernacular's own editing domain on Bindery's command stack. */
	DocumentDomains STANDARD = new DocumentDomains() {
		@Override
		public EDocumentCommandStack createCommandStack(EDocumentStackOperation operation) {
			return new SharedModelCommandStack(operation);
		}

		@Override
		public AdapterFactoryEditingDomain createDomain(AdapterFactory adapterFactory, EDocumentCommandStack stack,
				ResourceSet resourceSet, DeletionRules deletionRules, Predicate<Resource> readOnly) {
			return resourceSet == null
					? new VernacularEditingDomain(adapterFactory, stack, deletionRules) {
						@Override
						public boolean isReadOnly(Resource resource) {
							return readOnly.test(resource) || super.isReadOnly(resource);
						}
					}
					: new VernacularEditingDomain(adapterFactory, stack, resourceSet, deletionRules) {
						@Override
						public boolean isReadOnly(Resource resource) {
							return readOnly.test(resource) || super.isReadOnly(resource);
						}
					};
		}
	};

	/**
	 * A command stack for a document, which runs each execute, undo and redo
	 * inside {@code operation}: for a partitioned model, Bindery's partition
	 * operation (SPI-06).
	 */
	EDocumentCommandStack createCommandStack(EDocumentStackOperation operation);

	/**
	 * An editing domain on {@code stack}, one this object's
	 * {@link #createCommandStack} made, that implements {@link VernacularDomain}
	 * and keeps Bindery's read-only rule. If {@code resourceSet} is
	 * {@code null} the domain creates its own.
	 */
	AdapterFactoryEditingDomain createDomain(AdapterFactory adapterFactory, EDocumentCommandStack stack,
			ResourceSet resourceSet, DeletionRules deletionRules, Predicate<Resource> readOnly);

	/**
	 * Whether these domains work with a model shared through a server, whose
	 * engine changes the objects outside commands when other users commit. The
	 * standard domains do; a model document refuses to open a shared model with
	 * domains that don't.
	 */
	default boolean supportsSharedModels() {
		return true;
	}

	/**
	 * How Vernacular reads and changes the model in {@code domain}; by
	 * default {@link ModelAccess#of(org.eclipse.emf.edit.domain.EditingDomain)}'s
	 * command stack access. The document installs it on the domain.
	 */
	default ModelAccess createAccess(AdapterFactoryEditingDomain domain) {
		return null;
	}

	/**
	 * Lets Bindery change the model in {@code domain} outside commands, as it
	 * does when it creates, opens, saves and closes a model, until the
	 * returned action runs; by default no permission is needed. A
	 * transactional domain opens a write transaction without undo, triggers or
	 * validation, and commits it when the action runs.
	 */
	default Runnable allowChanges(AdapterFactoryEditingDomain domain) {
		return () -> {
		};
	}

	/**
	 * Runs {@code behavior}'s reactions to changes in {@code domain} in this
	 * object's own way, and returns what stops them; or {@code null}, the
	 * default, for Vernacular's own reactions, which run after the command
	 * that caused them and undo with it.
	 */
	default Runnable attachReactions(AdapterFactoryEditingDomain domain, Behavior behavior) {
		return null;
	}
}

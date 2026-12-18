/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.app.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.junit.jupiter.api.Test;
import com.humanfactor.emf.vernacular.app.DocumentDomains;
import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.edit.delete.DeletionRules;
import com.humanfactor.emf.vernacular.transaction.TransactionalDomains;
import com.humanfactor.emf.vernacular.transaction.TransactionalVernacularDomain;
import com.humanfactor.emf.vernacular.validation.tests.LibraryModel;

/**
 * The domains this run gives documents: standard ones, or transactional ones
 * with workbench undo in the transactional run, so that run can't pass on
 * standard domains by mistake.
 */
class DefaultDomainsTest {

	@Test
	void documentsUseTheRunsDomains() {
		ReflectiveItemProviderAdapterFactory itemProviders = new ReflectiveItemProviderAdapterFactory();
		ModelDocument document = new ModelDocument(LibraryModel.INSTANCE.library, itemProviders,
				DeletionRules.clearAll());
		try {
			String run = System.getProperty(TransactionalDomains.PROPERTY);
			if (TransactionalDomains.fromProperty(run) == null) {
				assertSame(DocumentDomains.STANDARD, document.getDomains());
			} else {
				TransactionalDomains domains = assertInstanceOf(TransactionalDomains.class, document.getDomains());
				assertEquals("workbench".equals(run), domains.isWorkbenchUndo());
				assertInstanceOf(TransactionalVernacularDomain.class, document.getEditingDomain());
				assertTrue(document.getModelAccess().isThreadSafe());
			}
		} finally {
			document.close();
			itemProviders.dispose();
		}
	}
}

/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.transaction;

import org.osgi.framework.BundleActivator;
import org.osgi.framework.BundleContext;
import com.humanfactor.emf.vernacular.app.ModelDocument;

/**
 * Sets the documents' default domains from the system property
 * {@value TransactionalDomains#PROPERTY} when the bundle starts, so an
 * application, or a test run, can use transactions without code:
 * {@code -Dvernacular.domains=transactional}, or {@code workbench} for
 * workbench undo too. Without the property it changes nothing.
 */
public class Activator implements BundleActivator {

	private com.humanfactor.emf.vernacular.app.DocumentDomains previous;

	@Override
	public void start(BundleContext context) {
		TransactionalDomains domains = TransactionalDomains.fromProperty(System.getProperty(TransactionalDomains.PROPERTY));
		if (domains != null) {
			previous = ModelDocument.getDefaultDomains();
			ModelDocument.setDefaultDomains(domains);
		}
	}

	@Override
	public void stop(BundleContext context) {
		if (previous != null) {
			ModelDocument.setDefaultDomains(previous);
			previous = null;
		}
	}
}

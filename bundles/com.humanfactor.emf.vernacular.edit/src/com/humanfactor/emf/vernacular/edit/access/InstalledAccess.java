/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit.access;

import org.eclipse.emf.common.notify.impl.AdapterImpl;
import org.eclipse.emf.edit.domain.EditingDomain;

/** Holds the access installed for a domain, on its resource set. */
final class InstalledAccess extends AdapterImpl {

	private final EditingDomain domain;
	private final ModelAccess access;

	InstalledAccess(EditingDomain domain, ModelAccess access) {
		this.domain = domain;
		this.access = access;
	}

	EditingDomain domain() {
		return domain;
	}

	ModelAccess access() {
		return access;
	}

	@Override
	public boolean isAdapterForType(Object type) {
		return type == ModelAccess.class;
	}
}

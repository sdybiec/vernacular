/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.cdo.ui;

import java.util.Map;

import org.eclipse.emf.common.util.Monitor;
import org.eclipse.osgi.util.NLS;

import com.humanfactor.emf.vernacular.app.OfflineEngine;
import com.humanfactor.emf.vernacular.app.ServerFeature;
import com.humanfactor.emf.vernacular.cdo.ui.messages.Messages;

import com.humanfactor.emf.bindery.core.EDocument;
import com.humanfactor.emf.bindery.core.EDocumentException;
import com.humanfactor.emf.bindery.engine.cdo.CdoDocument;
import com.humanfactor.emf.bindery.engine.cdo.CdoDocumentEngine;

/**
 * Vernacular's offline actions ({@link com.humanfactor.emf.vernacular.app.OfflineModels}) for
 * the offline mode of Bindery's CDO engine: a model in a CDO repository
 * ({@code cdo://<server>/<repository>/<path>}) worked on in a local copy of
 * the repository, which needs Bindery's fragment
 * {@code com.humanfactor.emf.bindery.engine.cdo.offline}. File &gt; Open from
 * Server... opens a model this way; Open Shared... ({@link SharedModels})
 * opens it online. Every model in a CDO repository is on the server, so there
 * is no Share. Contributed to {@code com.humanfactor.emf.vernacular.app.offlineEngines}.
 */
public final class CdoOffline implements OfflineEngine {

	@Override
	public String getEngineId() {
		return CdoDocumentEngine.ID;
	}

	@Override
	public boolean isOffline(EDocument document) {
		return document instanceof CdoDocument cdo && cdo.isOffline();
	}

	@Override
	public boolean isCommitNeeded(EDocument document) {
		return ((CdoDocument) document).isCommitNeeded();
	}

	@Override
	public boolean isOutOfDate(EDocument document) {
		return ((CdoDocument) document).isOutOfDate();
	}

	@Override
	public void commit(EDocument document, Map<String, Object> options) throws EDocumentException {
		((CdoDocument) document).commit(options, null);
	}

	@Override
	public void update(EDocument document, Map<String, Object> options) throws EDocumentException {
		((CdoDocument) document).update(options, null);
	}

	@Override
	public void sync(EDocument document, Map<String, Object> options, Monitor monitor) throws EDocumentException {
		((CdoDocument) document).sync(options, monitor);
	}

	/** The local copy has neither, whatever the repository keeps. */
	@Override
	public String whyMissing(EDocument document, ServerFeature feature) {
		return NLS.bind(feature == ServerFeature.HISTORY ? Messages.CdoOffline_noHistory : Messages.CdoOffline_noBranches,
				document.getDisplayName());
	}

	/** Opens in offline mode, checking the repository out into a local copy if there is none yet. */
	@Override
	public Map<String, Object> getCheckoutOptions() {
		return Map.of(CdoDocumentEngine.OPTION_OFFLINE, Boolean.TRUE, CdoDocumentEngine.OPTION_CHECKOUT_ON_OPEN,
				Boolean.TRUE);
	}
}

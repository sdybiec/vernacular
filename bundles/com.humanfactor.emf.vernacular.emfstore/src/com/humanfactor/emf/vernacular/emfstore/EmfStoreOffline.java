/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.emfstore;

import java.util.Map;

import org.eclipse.emf.common.util.Monitor;
import org.eclipse.emf.emfstore.migration.cambium.CambiumUpgraders;

import com.humanfactor.emf.vernacular.app.OfflineEngine;

import com.humanfactor.emf.bindery.core.EDocument;
import com.humanfactor.emf.bindery.core.EDocumentException;
import com.humanfactor.emf.bindery.engine.emfstore.EmfStoreDocument;
import com.humanfactor.emf.bindery.engine.emfstore.EmfStoreDocumentEngine;
import com.humanfactor.emf.upgrade.IModelUpgrader;

/**
 * Vernacular's offline actions ({@link com.humanfactor.emf.vernacular.app.OfflineModels}) for
 * Bindery's EMFStore engine: local copies of projects on an EMFStore
 * server ({@code emfstore://<host>[:<port>]/<projectId>/<name>}). New makes a project
 * from {@code emfstore://<host>[:<port>]/new/<name>}; with the engine's sharing
 * on New turned off, the project stays local until Share. Bindery has no
 * EMFStore icon for Share, so it draws none of its own. Contributed to
 * {@code com.humanfactor.emf.vernacular.app.offlineEngines}.
 */
public final class EmfStoreOffline implements OfflineEngine {

	@Override
	public String getEngineId() {
		return EmfStoreDocumentEngine.ID;
	}

	@Override
	public boolean isOffline(EDocument document) {
		return document instanceof EmfStoreDocument;
	}

	@Override
	public boolean isShared(EDocument document) {
		return ((EmfStoreDocument) document).isShared();
	}

	@Override
	public boolean isCommitNeeded(EDocument document) {
		return ((EmfStoreDocument) document).isCommitNeeded();
	}

	@Override
	public boolean isOutOfDate(EDocument document) {
		return ((EmfStoreDocument) document).isOutOfDate();
	}

	@Override
	public void commit(EDocument document, Map<String, Object> options) throws EDocumentException {
		((EmfStoreDocument) document).commit(options, null);
	}

	@Override
	public void update(EDocument document, Map<String, Object> options) throws EDocumentException {
		((EmfStoreDocument) document).update(options, null);
	}

	@Override
	public void sync(EDocument document, Map<String, Object> options, Monitor monitor) throws EDocumentException {
		((EmfStoreDocument) document).sync(options, monitor);
	}

	@Override
	public boolean canShare() {
		return true;
	}

	@Override
	public void share(EDocument document, Map<String, Object> options) throws EDocumentException {
		((EmfStoreDocument) document).share(options, null);
	}

	/** EMFStore's client upgrades the local copies as its workspace starts, with upgraders of its own. */
	@Override
	public void registerUpgrader(IModelUpgrader upgrader) {
		CambiumUpgraders.getDefault().register(upgrader);
	}

	@Override
	public String getAccessNote() {
		return "Members of a group and the server's administrators may have access too. Only a server administrator can "
				+ "take the role of administrator away again.";
	}

	/** Checks out on Open even when the engine's checking out on Open is off. */
	@Override
	public Map<String, Object> getCheckoutOptions() {
		return Map.of(EmfStoreDocumentEngine.OPTION_CHECKOUT_ON_OPEN, Boolean.TRUE);
	}
}

/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.vellum;

import java.util.Map;

import org.eclipse.emf.common.util.Monitor;

import com.humanfactor.emf.vernacular.app.OfflineEngine;

import com.humanfactor.emf.bindery.core.EDocument;
import com.humanfactor.emf.bindery.core.EDocumentException;
import com.humanfactor.emf.bindery.engine.vellum.VellumDocument;
import com.humanfactor.emf.bindery.engine.vellum.VellumDocumentEngine;
import com.humanfactor.emf.vernacular.vellum.messages.Messages;

/**
 * Vernacular's offline actions ({@link com.humanfactor.emf.vernacular.app.OfflineModels}) for
 * Bindery's Vellum engine: local copies of models on a Vellum server
 * ({@code vellum://<server>/<project>/<model>}). Vellum can make models that
 * aren't on the server yet, when its sharing on New is off, and publishes
 * them with Share. Contributed to {@code com.humanfactor.emf.vernacular.app.offlineEngines}.
 */
public final class VellumOffline implements OfflineEngine {

	private static final String ICONS = "com.humanfactor.emf.bindery.engine.vellum.ui";

	@Override
	public String getEngineId() {
		return VellumDocumentEngine.ID;
	}

	@Override
	public boolean isOffline(EDocument document) {
		return document instanceof VellumDocument;
	}

	@Override
	public boolean isShared(EDocument document) {
		return ((VellumDocument) document).isShared();
	}

	@Override
	public boolean isCommitNeeded(EDocument document) {
		return ((VellumDocument) document).isCommitNeeded();
	}

	@Override
	public boolean isOutOfDate(EDocument document) {
		return ((VellumDocument) document).isOutOfDate();
	}

	@Override
	public void commit(EDocument document, Map<String, Object> options) throws EDocumentException {
		((VellumDocument) document).commit(options, null);
	}

	@Override
	public void update(EDocument document, Map<String, Object> options) throws EDocumentException {
		((VellumDocument) document).update(options, null);
	}

	@Override
	public void sync(EDocument document, Map<String, Object> options, Monitor monitor) throws EDocumentException {
		((VellumDocument) document).sync(options, monitor);
	}

	@Override
	public boolean canShare() {
		return true;
	}

	@Override
	public void share(EDocument document, Map<String, Object> options) throws EDocumentException {
		((VellumDocument) document).share(options, null);
	}

	@Override
	public boolean hasBranches() {
		return true;
	}

	@Override
	public String getAccessNote() {
		return Messages.VellumOffline_theServerDoesntCheckUserNames;
	}

	/** Checks out on Open even when the engine's checking out on Open is off. */
	@Override
	public Map<String, Object> getCheckoutOptions() {
		return Map.of(VellumDocumentEngine.OPTION_CHECKOUT_ON_OPEN, Boolean.TRUE);
	}

	@Override
	public String getIconBundle() {
		return ICONS;
	}
}

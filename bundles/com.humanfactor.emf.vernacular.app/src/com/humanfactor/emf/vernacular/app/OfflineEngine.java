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

import java.util.Map;

import org.eclipse.emf.common.util.Monitor;

import com.humanfactor.emf.bindery.core.EDocument;
import com.humanfactor.emf.bindery.core.EDocumentException;
import com.humanfactor.emf.upgrade.IModelUpgrader;

/**
 * What {@link OfflineModels} needs from one Bindery engine whose documents
 * are local copies of models on a server: Commit, Update, Sync and Share, and
 * what the local copy's state is. One binding for each engine, such as
 * Vellum's and the CDO engine's offline mode, contributed to the extension
 * point {@code com.humanfactor.emf.vernacular.app.offlineEngines} or
 * {@linkplain OfflineModels#register registered} in code, so that the same
 * File menu actions, overlays and conflict dialog serve every offline engine.
 * <p>
 * Each method that takes a document is only called with one this binding
 * {@linkplain #isOffline claims}.
 */
public interface OfflineEngine {

	/** The Bindery engine's id, whose locations File &gt; Open from Server... offers. */
	String getEngineId();

	/** Whether the open document is one of this engine's local copies. */
	boolean isOffline(EDocument document);

	/** Whether the local copy is on the server; a model made without sharing isn't until {@link #share}. */
	default boolean isShared(EDocument document) {
		return true;
	}

	/** Whether the local copy has saved changes that the server hasn't received. */
	boolean isCommitNeeded(EDocument document);

	/** Whether the server holds a newer version than the local copy is based on. */
	boolean isOutOfDate(EDocument document);

	/** Commit: sends the local copy's saved changes to the server. */
	void commit(EDocument document, Map<String, Object> options) throws EDocumentException;

	/** Update: brings the server's newer versions into the local copy. */
	void update(EDocument document, Map<String, Object> options) throws EDocumentException;

	/**
	 * Sync: Update, then Commit.
	 *
	 * @param monitor asked whether to give up while Sync waits for another user, or {@code null} to wait as long as
	 *            Bindery's {@code EDocument.OPTION_SYNC_TIMEOUT} says
	 */
	void sync(EDocument document, Map<String, Object> options, Monitor monitor) throws EDocumentException;

	/** Whether the engine can make models that aren't on the server yet, which {@link #share} then publishes. */
	default boolean canShare() {
		return false;
	}

	/** Share: publishes a model made without sharing. Only called when {@link #canShare}. */
	default void share(EDocument document, Map<String, Object> options) throws EDocumentException {
		throw new UnsupportedOperationException("share");
	}

	/**
	 * Whether the engine's models have branches ({@link ModelDocument#getBranches}), so that an application's File menu
	 * offers Switch Branch..., New Branch... and Merge Branch....
	 */
	default boolean hasBranches() {
		return false;
	}

	/**
	 * Why a local copy has no history or no branches, in a sentence for its
	 * user, or {@code null} to say only that it hasn't. Only asked when it
	 * hasn't, and is on the server.
	 */
	default String whyMissing(EDocument document, ServerFeature feature) {
		return null;
	}

	/**
	 * The options that open one of the engine's models as a local copy,
	 * checking it out first if there is none: added to the document's options
	 * for {@link OfflineModels#checkout}.
	 */
	Map<String, Object> getCheckoutOptions();

	/**
	 * What users should know when they change who may use a document, in the
	 * engine's own terms, or {@code null} for nothing. Only asked of an
	 * engine whose documents have users with roles.
	 */
	default String getAccessNote() {
		return null;
	}

	/**
	 * Tells the engine of an upgrader registered in code, as by {@link ModelEvolution#register}. Bindery upgrades models
	 * as they open; this is for an engine whose server or client also upgrades what it stores, and has a registry of its own.
	 */
	default void registerUpgrader(IModelUpgrader upgrader) {
	}

	/**
	 * The bundle whose {@code icons/<name>.png} draw the engine's own
	 * actions (checkout, share), or {@code null} for none. Commit, Update and
	 * Sync show Bindery's own icons.
	 */
	default String getIconBundle() {
		return null;
	}
}

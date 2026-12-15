/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.vernacular.vellum;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

import org.eclipse.emf.common.util.BasicDiagnostic;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.vernacular.app.ModelDocument;

import com.humanfactor.bindery.core.EDocument;
import com.humanfactor.bindery.core.EDocumentConflict;
import com.humanfactor.bindery.core.EDocumentConflicts;
import com.humanfactor.bindery.core.EDocumentException;
import com.humanfactor.bindery.engine.vellum.VellumDocument;
import com.humanfactor.bindery.engine.vellum.VellumDocumentEngine;

/**
 * Models worked on offline through Bindery's Vellum engine: a local copy of a
 * model on a Vellum server ({@code vellum://<server>/<project>/<model>}),
 * opened in a {@link ModelDocument}. Save keeps changes in the local copy;
 * Commit, Update and Sync reach the server.
 * <p>
 * Update, Sync and Resolve bring other users' versions in as one change
 * batch ({@link ModelDocument#bringIn}): one refresh of what depends on the
 * changes, no reactions, no undo entries, and
 * {@link org.vernacular.app.DocumentListener#changedByOthers changedByOthers}
 * afterward. When the server holds a newer version, the document's listeners
 * hear {@link org.vernacular.app.DocumentListener#serverChanged serverChanged}
 * and {@link #isOutOfDate} is true; nothing changes until the user updates.
 * <p>
 * Each action returns a diagnostic: OK, or Bindery's error, such as EDOC-702
 * when an Update or Sync conflicts with changes not yet committed (the
 * document's {@linkplain ModelDocument#hasConflicts() conflicts} then list
 * them), EDOC-703 when a Commit is behind the server, EDOC-706 before the
 * model is shared, or EDOC-601 when the server can't be reached.
 */
public final class OfflineModels {

	private OfflineModels() {
	}

	/** The open model's Vellum document, or {@code null} if it isn't one. */
	public static VellumDocument vellum(ModelDocument document) {
		EDocument open = document == null || !document.isOpen() ? null : document.getEDocument();
		return open instanceof VellumDocument vellum ? vellum : null;
	}

	/** Whether the document's open model is a local copy of a model on a Vellum server. */
	public static boolean isOffline(ModelDocument document) {
		return vellum(document) != null;
	}

	/** Whether the open model is on the server: one made with sharing on New off isn't until {@link #share}. */
	public static boolean isShared(ModelDocument document) {
		VellumDocument vellum = vellum(document);
		return vellum != null && vellum.isShared();
	}

	/** Whether the local copy has changes, saved or not, that the server hasn't received. */
	public static boolean isCommitNeeded(ModelDocument document) {
		VellumDocument vellum = vellum(document);
		return vellum != null && (vellum.isCommitNeeded() || document.isDirty());
	}

	/** Whether the server holds a newer version than the local copy is based on. */
	public static boolean isOutOfDate(ModelDocument document) {
		VellumDocument vellum = vellum(document);
		return vellum != null && vellum.isOutOfDate();
	}

	/**
	 * Commit: saves the local copy, once the document's save participants
	 * agree, then sends its changes to the server.
	 */
	public static Diagnostic commit(ModelDocument document) {
		VellumDocument vellum = vellum(document);
		if (vellum == null) {
			return notOffline();
		}
		Diagnostic saved = saveFirst(document);
		if (saved.getSeverity() >= Diagnostic.ERROR) {
			return saved;
		}
		try {
			vellum.commit(options(document), null);
		} catch (EDocumentException e) {
			return e.getDiagnostic();
		}
		return saved;
	}

	/** Update: brings the server's newer versions in, as one change batch. */
	public static Diagnostic update(ModelDocument document) {
		VellumDocument vellum = vellum(document);
		if (vellum == null) {
			return notOffline();
		}
		return document.bringIn(open -> ((VellumDocument) open).update(options(document), null));
	}

	/**
	 * Sync: saves the local copy, once the document's save participants
	 * agree, brings the server's newer versions in as one change batch, then
	 * commits.
	 */
	public static Diagnostic sync(ModelDocument document) {
		VellumDocument vellum = vellum(document);
		if (vellum == null) {
			return notOffline();
		}
		Diagnostic saved = saveFirst(document);
		if (saved.getSeverity() >= Diagnostic.ERROR) {
			return saved;
		}
		Diagnostic synced = document.bringIn(open -> ((VellumDocument) open).sync(options(document), null));
		return synced.getSeverity() >= Diagnostic.ERROR ? synced : saved;
	}

	/**
	 * Resolve: merges the server's newer versions in, keeping theirs or mine
	 * for each element in conflict, as one change batch. My kept changes stay
	 * to be committed.
	 */
	public static Diagnostic resolve(ModelDocument document,
			Map<? extends EObject, EDocumentConflict.Resolution> choices) {
		Objects.requireNonNull(choices, "choices");
		VellumDocument vellum = vellum(document);
		if (vellum == null) {
			return notOffline();
		}
		return document.bringIn(open -> {
			EDocumentConflicts conflicts = open.getConflicts();
			conflicts.resolve(choices, null);
		});
	}

	/**
	 * Share: publishes a model made with sharing on New off as a project on
	 * its server, so it can be committed, updated and synced.
	 */
	public static Diagnostic share(ModelDocument document) {
		VellumDocument vellum = vellum(document);
		if (vellum == null) {
			return notOffline();
		}
		Diagnostic saved = saveFirst(document);
		if (saved.getSeverity() >= Diagnostic.ERROR) {
			return saved;
		}
		try {
			vellum.share(options(document), null);
		} catch (EDocumentException e) {
			return e.getDiagnostic();
		}
		return saved;
	}

	/**
	 * Checkout: opens a model on a Vellum server, checking it out into the
	 * local workspace even when the engine's checking out on Open is off.
	 */
	public static Diagnostic checkout(ModelDocument document, URI uri) {
		Objects.requireNonNull(document, "document");
		Map<String, Object> options = document.getOptions();
		boolean had = options.containsKey(VellumDocumentEngine.OPTION_CHECKOUT_ON_OPEN);
		Object before = options.put(VellumDocumentEngine.OPTION_CHECKOUT_ON_OPEN, Boolean.TRUE);
		try {
			return document.open(uri);
		} finally {
			if (had) {
				options.put(VellumDocumentEngine.OPTION_CHECKOUT_ON_OPEN, before);
			} else {
				options.remove(VellumDocumentEngine.OPTION_CHECKOUT_ON_OPEN);
			}
		}
	}

	private static Diagnostic saveFirst(ModelDocument document) {
		return document.isDirty() ? document.save() : Diagnostic.OK_INSTANCE;
	}

	private static Map<String, Object> options(ModelDocument document) {
		return new HashMap<>(document.getOptions());
	}

	private static Diagnostic notOffline() {
		return new BasicDiagnostic(Diagnostic.ERROR, ModelDocument.DIAGNOSTIC_SOURCE, 0,
				"The open model isn't a local copy of a model on a Vellum server.", null);
	}
}

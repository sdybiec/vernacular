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

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;

import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.IConfigurationElement;
import org.eclipse.core.runtime.IExtensionRegistry;
import org.eclipse.core.runtime.RegistryFactory;
import org.eclipse.emf.common.util.BasicDiagnostic;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.util.Monitor;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.osgi.util.NLS;

import com.humanfactor.emf.bindery.core.EDocument;
import com.humanfactor.emf.bindery.core.EDocumentAdministration;
import com.humanfactor.emf.bindery.core.EDocumentConflict;
import com.humanfactor.emf.bindery.core.EDocumentConflicts;
import com.humanfactor.emf.bindery.core.EDocumentException;
import com.humanfactor.emf.upgrade.IModelUpgrader;
import com.humanfactor.emf.vernacular.app.messages.Messages;

/**
 * Models worked on offline: local copies of models on a server, opened in a
 * {@link ModelDocument} through a Bindery engine that works offline, such as
 * Vellum ({@code vellum://<server>/<project>/<model>}) or the CDO engine's
 * offline mode ({@code cdo://<server>/<repository>/<path>}). Save keeps
 * changes in the local copy; Commit, Update and Sync reach the server. Each
 * engine takes part through an {@link OfflineEngine} binding, so every
 * offline engine has the same actions.
 * <p>
 * Update, Sync and Resolve bring other users' changes in as one change
 * batch ({@link ModelDocument#bringIn}): one refresh of what depends on the
 * changes, no reactions, no undo entries, and
 * {@link DocumentListener#changedByOthers changedByOthers} afterward. When the
 * server holds a newer version, the document's listeners hear
 * {@link DocumentListener#serverChanged serverChanged} and {@link #isOutOfDate}
 * is true; nothing changes until the user updates.
 * <p>
 * Each action returns a diagnostic: OK, or Bindery's error, such as EDOC-702
 * when an Update or Sync conflicts with changes not yet committed (the
 * document's {@linkplain ModelDocument#hasConflicts() conflicts} then list
 * them) or leaves objects that share a key, EDOC-708 when a Commit would send
 * such objects ({@link ModelDocument#getKeyConflicts()} lists them), EDOC-703 when a Commit is behind the server, EDOC-706 before the
 * model is shared, or EDOC-601 when the server can't be reached.
 */
public final class OfflineModels {

	/** The extension point that offline engine bindings are contributed to, with an {@code engine} element. */
	public static final String EXTENSION_POINT = "com.humanfactor.emf.vernacular.app.offlineEngines";

	private static final String NO_ACCESS = Messages.OfflineModels_theOpenModelIsntOnA;

	private static final List<OfflineEngine> registered = new CopyOnWriteArrayList<>();
	private static volatile List<OfflineEngine> contributed;
	private static final List<IModelUpgrader> upgraders = new ArrayList<>();

	private OfflineModels() {
	}

	/** Adds a binding in code, such as outside OSGi or in tests. A binding already there isn't added again. */
	public static void register(OfflineEngine engine) {
		Objects.requireNonNull(engine, "engine");
		synchronized (upgraders) {
			if (!registered.contains(engine)) {
				registered.add(engine);
				upgraders.forEach(engine::registerUpgrader);
			}
		}
	}

	/** Tells every binding of an upgrader, and those registered later. */
	static void registerUpgrader(IModelUpgrader upgrader) {
		synchronized (upgraders) {
			upgraders.add(upgrader);
			getEngines().forEach(engine -> engine.registerUpgrader(upgrader));
		}
	}

	/** Removes a binding added with {@link #register}. */
	public static void unregister(OfflineEngine engine) {
		registered.remove(engine);
	}

	/** The bindings: those contributed to {@link #EXTENSION_POINT}, then those registered in code. */
	public static List<OfflineEngine> getEngines() {
		List<OfflineEngine> engines = new ArrayList<>(contributed());
		registered.stream().filter(engine -> !engines.contains(engine)).forEach(engines::add);
		return engines;
	}

	/** The binding of the document's open model, or {@code null} if it isn't a local copy. */
	public static OfflineEngine engine(ModelDocument document) {
		EDocument open = open(document);
		if (open == null) {
			return null;
		}
		for (OfflineEngine engine : getEngines()) {
			if (engine.isOffline(open)) {
				return engine;
			}
		}
		return null;
	}

	/** The open model's Bindery document if it is a local copy, else {@code null}. */
	public static EDocument offline(ModelDocument document) {
		return engine(document) == null ? null : open(document);
	}

	/** Whether the document's open model is a local copy of a model on a server. */
	public static boolean isOffline(ModelDocument document) {
		return engine(document) != null;
	}

	/** Whether the open model is on the server: one made with sharing on New off isn't until {@link #share}. */
	public static boolean isShared(ModelDocument document) {
		OfflineEngine engine = engine(document);
		return engine != null && engine.isShared(open(document));
	}

	/** Whether the open model's engine can share a model made without sharing ({@link #share}). */
	public static boolean canShare(ModelDocument document) {
		OfflineEngine engine = engine(document);
		return engine != null && engine.canShare();
	}

	/** Whether the local copy has changes, saved or not, that the server hasn't received. */
	public static boolean isCommitNeeded(ModelDocument document) {
		OfflineEngine engine = engine(document);
		return engine != null && (engine.isCommitNeeded(open(document)) || document.isDirty());
	}

	/** Whether the server holds a newer version than the local copy is based on. */
	public static boolean isOutOfDate(ModelDocument document) {
		OfflineEngine engine = engine(document);
		return engine != null && engine.isOutOfDate(open(document));
	}

	/**
	 * Commit: saves the local copy, once the document's save participants
	 * agree, then sends its changes to the server.
	 */
	public static Diagnostic commit(ModelDocument document) {
		return commit(document, null);
	}

	/**
	 * Commit, as {@link #commit(ModelDocument)}, recording a comment that the
	 * {@linkplain ModelDocument#getHistory() history} shows (ON-06).
	 *
	 * @param comment the commit's comment, or {@code null} or blank for none
	 */
	public static Diagnostic commit(ModelDocument document, String comment) {
		OfflineEngine engine = engine(document);
		if (engine == null) {
			return notOffline();
		}
		Diagnostic saved = saveFirst(document);
		if (saved.getSeverity() >= Diagnostic.ERROR) {
			return saved;
		}
		try {
			engine.commit(open(document), options(document, comment));
		} catch (EDocumentException e) {
			return e.getDiagnostic();
		}
		return saved;
	}

	/** Update: brings the server's newer versions in, as one change batch. */
	public static Diagnostic update(ModelDocument document) {
		OfflineEngine engine = engine(document);
		if (engine == null) {
			return notOffline();
		}
		return document.bringIn(open -> engine.update(open, options(document)));
	}

	/**
	 * Sync: saves the local copy, once the document's save participants
	 * agree, brings the server's newer versions in as one change batch, then
	 * commits.
	 */
	public static Diagnostic sync(ModelDocument document) {
		return sync(document, null);
	}

	/**
	 * Sync, as {@link #sync(ModelDocument)}, asking {@code monitor} whether to
	 * give up while another user is syncing. Given up, it fails with the
	 * error it was waiting on, such as EDOC-707, and this user's changes stay
	 * to be committed.
	 */
	public static Diagnostic sync(ModelDocument document, Monitor monitor) {
		return sync(document, null, monitor);
	}

	/**
	 * Sync, as {@link #sync(ModelDocument, Monitor)}, recording a comment with
	 * what it commits (ON-06).
	 *
	 * @param comment the commit's comment, or {@code null} or blank for none
	 */
	public static Diagnostic sync(ModelDocument document, String comment, Monitor monitor) {
		OfflineEngine engine = engine(document);
		if (engine == null) {
			return notOffline();
		}
		Diagnostic saved = saveFirst(document);
		if (saved.getSeverity() >= Diagnostic.ERROR) {
			return saved;
		}
		Diagnostic synced = document.bringIn(open -> engine.sync(open, options(document, comment), monitor));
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
		if (engine(document) == null) {
			return notOffline();
		}
		return document.bringIn(open -> {
			EDocumentConflicts conflicts = open.getConflicts();
			conflicts.resolve(choices, null);
		});
	}

	/**
	 * Share: publishes a model made with sharing on New off on its server, so
	 * it can be committed, updated and synced.
	 */
	public static Diagnostic share(ModelDocument document) {
		OfflineEngine engine = engine(document);
		if (engine == null) {
			return notOffline();
		}
		if (!engine.canShare()) {
			return error(Messages.OfflineModels_theOpenModelsEngineAlwaysKeeps);
		}
		Diagnostic saved = saveFirst(document);
		if (saved.getSeverity() >= Diagnostic.ERROR) {
			return saved;
		}
		try {
			engine.share(open(document), options(document));
		} catch (EDocumentException e) {
			return e.getDiagnostic();
		}
		return saved;
	}

	/**
	 * Whether the open model is on a server that keeps users' roles on it,
	 * which {@link #getAccess}, {@link #grant} and {@link #revoke} need.
	 * Vellum and EMFStore do; CDO doesn't.
	 */
	public static boolean hasAccess(ModelDocument document) {
		return isShared(document) && administration(document) != null;
	}

	/**
	 * The role of each user who was given one on the open model, by user
	 * name. Others may have access too, as {@link OfflineEngine#getAccessNote}
	 * says.
	 *
	 * @throws EDocumentException    EDOC-502 if this user isn't one of the
	 *                               model's administrators, or another of
	 *                               Bindery's errors, such as EDOC-601
	 *                               without the server
	 * @throws IllegalStateException if the model has no roles
	 *                               ({@link #hasAccess})
	 */
	public static Map<String, EDocumentAdministration.Role> getAccess(ModelDocument document) throws EDocumentException {
		if (!hasAccess(document)) {
			throw new IllegalStateException(NO_ACCESS);
		}
		return administration(document).getAccess(open(document).getURI(), options(document), null);
	}

	/** Gives a user a role on the open model, in place of any they had. */
	public static Diagnostic grant(ModelDocument document, String user, EDocumentAdministration.Role role) {
		Objects.requireNonNull(role, "role");
		return changeAccess(document, user,
				(administration, uri, options) -> administration.grant(uri, user, role, options, null));
	}

	/** Takes a user's role on the open model away. */
	public static Diagnostic revoke(ModelDocument document, String user) {
		return changeAccess(document, user,
				(administration, uri, options) -> administration.revoke(uri, user, options, null));
	}

	private static Diagnostic changeAccess(ModelDocument document, String user, AccessChange change) {
		if (!hasAccess(document)) {
			return error(NO_ACCESS);
		}
		if (user == null || user.isBlank()) {
			return error(Messages.OfflineModels_enterAUserName);
		}
		try {
			change.make(administration(document), open(document).getURI(), options(document));
		} catch (EDocumentException e) {
			return e.getDiagnostic();
		}
		return Diagnostic.OK_INSTANCE;
	}

	private interface AccessChange {
		void make(EDocumentAdministration administration, URI uri, Map<String, Object> options) throws EDocumentException;
	}

	/** The administration of the open model's engine if its models have roles, else {@code null}. */
	private static EDocumentAdministration administration(ModelDocument document) {
		EDocument open = open(document);
		EDocumentAdministration administration = open == null ? null : open.getEngine().getAdministration();
		return administration != null && administration.hasAccess() ? administration : null;
	}

	/**
	 * Checkout: opens a model on a server as a local copy, checking it out
	 * into the local workspace if there is none yet, through the binding of
	 * the engine whose id the URI's scheme names, or the only one if none
	 * does.
	 */
	public static Diagnostic checkout(ModelDocument document, URI uri) {
		Objects.requireNonNull(document, "document");
		Objects.requireNonNull(uri, "uri");
		OfflineEngine engine = forScheme(uri.scheme());
		if (engine == null) {
			return error(NLS.bind(Messages.OfflineModels_noEngine, uri));
		}
		Map<String, Object> options = document.getOptions();
		Map<String, Object> before = new HashMap<>();
		List<String> absent = new ArrayList<>();
		engine.getCheckoutOptions().forEach((key, value) -> {
			if (options.containsKey(key)) {
				before.put(key, options.get(key));
			} else {
				absent.add(key);
			}
			options.put(key, value);
		});
		try {
			return document.open(uri);
		} finally {
			options.putAll(before);
			absent.forEach(options::remove);
		}
	}

	/**
	 * The binding of the engine for a URI scheme: the one whose engine id is
	 * the scheme, or else the only binding there is, or {@code null}.
	 */
	public static OfflineEngine forScheme(String scheme) {
		List<OfflineEngine> engines = getEngines();
		for (OfflineEngine engine : engines) {
			if (engine.getEngineId().equals(scheme)) {
				return engine;
			}
		}
		return engines.size() == 1 ? engines.get(0) : null;
	}

	private static EDocument open(ModelDocument document) {
		return document == null || !document.isOpen() ? null : document.getEDocument();
	}

	private static Diagnostic saveFirst(ModelDocument document) {
		return document.isDirty() ? document.save() : Diagnostic.OK_INSTANCE;
	}

	private static Map<String, Object> options(ModelDocument document) {
		return new HashMap<>(document.getOptions());
	}

	private static Map<String, Object> options(ModelDocument document, String comment) {
		Map<String, Object> options = options(document);
		if (comment != null && !comment.isBlank()) {
			options.put(EDocument.OPTION_COMMIT_COMMENT, comment.strip());
		}
		return options;
	}

	private static Diagnostic notOffline() {
		return error(Messages.OfflineModels_theOpenModelIsntALocal);
	}

	private static Diagnostic error(String message) {
		return new BasicDiagnostic(Diagnostic.ERROR, ModelDocument.DIAGNOSTIC_SOURCE, 0, message, null);
	}

	private static List<OfflineEngine> contributed() {
		List<OfflineEngine> engines = contributed;
		if (engines == null) {
			engines = read();
			contributed = engines;
		}
		return engines;
	}

	private static List<OfflineEngine> read() {
		IExtensionRegistry registry = RegistryFactory.getRegistry();
		if (registry == null) {
			return List.of();
		}
		List<OfflineEngine> engines = new ArrayList<>();
		for (IConfigurationElement element : registry.getConfigurationElementsFor(EXTENSION_POINT)) {
			try {
				if (element.createExecutableExtension("class") instanceof OfflineEngine engine) {
					engines.add(engine);
				}
			} catch (CoreException e) {
				System.getLogger(OfflineModels.class.getName()).log(System.Logger.Level.ERROR,
						"The offline engine binding " + element.getAttribute("class") + " can't be made.", e);
			}
		}
		return List.copyOf(engines);
	}
}

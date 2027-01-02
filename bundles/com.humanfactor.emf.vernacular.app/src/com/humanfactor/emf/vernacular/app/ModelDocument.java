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

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Predicate;

import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.common.command.CommandWrapper;
import org.eclipse.emf.common.command.CompoundCommand;
import org.eclipse.emf.common.notify.AdapterFactory;
import org.eclipse.emf.common.util.BasicDiagnostic;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.plugin.EcorePlugin;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.ResourceSet;
import org.eclipse.emf.ecore.util.Diagnostician;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.edit.domain.AdapterFactoryEditingDomain;
import org.eclipse.emf.edit.domain.IEditingDomainProvider;
import org.eclipse.osgi.util.NLS;
import com.humanfactor.emf.vernacular.edit.DisplayNames;
import com.humanfactor.emf.vernacular.edit.PresentationAdapterFactory;
import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.edit.VernacularCommands;
import com.humanfactor.emf.vernacular.edit.VernacularEditingDomain;
import com.humanfactor.emf.vernacular.edit.access.ModelAccess;
import com.humanfactor.emf.vernacular.edit.action.ObjectAction;
import com.humanfactor.emf.vernacular.edit.behavior.Behavior;
import com.humanfactor.emf.vernacular.edit.behavior.Reactions;
import com.humanfactor.emf.vernacular.edit.delete.DeletionRules;
import com.humanfactor.emf.vernacular.edit.derived.DerivedFeatureNotifier;
import com.humanfactor.emf.vernacular.edit.derived.DerivedFeatures;
import com.humanfactor.emf.vernacular.edit.find.Finder;
import com.humanfactor.emf.vernacular.edit.value.ValueEditors;
import com.humanfactor.emf.vernacular.expression.dependency.ChangeBatches;
import com.humanfactor.emf.vernacular.validation.VernacularValidator;
import com.humanfactor.emf.vernacular.validation.edit.EditorValidation;
import com.humanfactor.emf.vernacular.validation.tracking.ValidationTracker;

import com.humanfactor.emf.bindery.core.AdapterFactoryProvider;
import com.humanfactor.emf.bindery.core.EDocument;
import com.humanfactor.emf.bindery.core.EDocument.UnsavedChanges;
import com.humanfactor.emf.bindery.core.EDocumentBranches;
import com.humanfactor.emf.bindery.core.EDocumentChangeThread;
import com.humanfactor.emf.bindery.core.EDocumentCommandStack;
import com.humanfactor.emf.bindery.core.EDocumentCommit;
import com.humanfactor.emf.bindery.core.EDocumentDiagnostic;
import com.humanfactor.emf.bindery.core.EDocumentEditingDomainFactory;
import com.humanfactor.emf.bindery.core.EDocumentEngine;
import com.humanfactor.emf.bindery.core.EDocumentEngines;
import com.humanfactor.emf.bindery.core.EDocumentEnginesListener;
import com.humanfactor.emf.bindery.core.EDocumentError;
import com.humanfactor.emf.bindery.core.EDocumentException;
import com.humanfactor.emf.bindery.core.EDocumentHistory;
import com.humanfactor.emf.bindery.core.EDocumentListener;
import com.humanfactor.emf.bindery.core.EDocumentKeyConflict;
import com.humanfactor.emf.bindery.core.EDocumentLocks;
import com.humanfactor.emf.bindery.core.EDocumentStackOperation;
import com.humanfactor.emf.bindery.core.EDocumentWarningHandler;
import com.humanfactor.emf.bindery.keys.EDocumentKeyPolicies;
import com.humanfactor.emf.vernacular.app.messages.Messages;
import com.humanfactor.emf.vernacular.expression.path.ModelPackages;

/**
 * The one model an application opens, shared by every editor and view, stored
 * through <a href="https://github.com/sdybiec/Bindery">Bindery</a>.
 * <p>
 * Bindery does the persistence: New, Open, Save, Save As and Close run on the
 * engine that owns the model's URI (XMI files by default), and a model saved
 * with an older version of its metamodel is upgraded with Cambium as it opens,
 * once the {@linkplain #setWarningHandler warning handler} agrees.
 * <p>
 * Each open model has its own editing domain, built on the Bindery
 * document's command stack and resource set; the command stack holds the
 * dirty state. By default it is a {@link VernacularEditingDomain};
 * {@link #setDomains(DocumentDomains)} makes other kinds, such as
 * transactional ones. {@link #getEditingDomain()} is the open model's domain, so
 * parts ask for it again when a model {@linkplain DocumentListener#opened opens}
 * or {@linkplain DocumentListener#closed closes}; while no model is open it is
 * an empty domain. The item providers and the validation stay the same for the
 * document's whole life.
 * <p>
 * Operations return a {@link Diagnostic} instead of throwing. Failures from
 * Bindery are its {@code EDOC-nnn} diagnostics, whose messages name the model
 * by its display name; an action a warning's answer cancelled returns a
 * {@link Diagnostic#CANCEL} diagnostic holding the warning. A failed open
 * leaves the model that was open before as it was.
 */
public class ModelDocument {

	/** The source of this class's own diagnostics; Bindery's have Bindery's source. */
	public static final String DIAGNOSTIC_SOURCE = "com.humanfactor.emf.vernacular.app";

	/**
	 * The code of the {@link Diagnostic#CANCEL} that {@link #save()} and
	 * {@link #saveAs(URI)} return when the save confirmer declines the
	 * participants' warnings: the user chose not to save, so nothing failed.
	 */
	public static final int SAVE_DECLINED = 1;

	private final EClass rootClass;
	private final AdapterFactory adapterFactory;

	private final List<LabelLayer> labelLayers = new java.util.concurrent.CopyOnWriteArrayList<>();
	private final DeletionRules deletionRules;
	private final List<DocumentListener> listeners = new CopyOnWriteArrayList<>();
	private final Map<String, Object> options = new HashMap<>();
	private final List<BiFunction<EDocument, ServerFeature, String>> missingReasons = new CopyOnWriteArrayList<>();
	private final EDocumentCommandStack.SaveNeededListener saveNeededListener = (stack,
			saveNeeded) -> fireDirtyIfChanged();
	/** Makes each command executed, undone or redone one batch of changes. */
	private final EDocumentCommandStack.ExecutionListener batching = new EDocumentCommandStack.ExecutionListener() {
		/** The batches each running command began, so each ends the one it began. */
		private final java.util.Deque<ChangeBatches> begun = new java.util.ArrayDeque<>();
		/** Likewise, the validation each began, which then checks what a command changed once. */
		private final java.util.Deque<Optional<ValidationTracker>> validating = new java.util.ArrayDeque<>();

		@Override
		public void started(EDocumentCommandStack stack, EDocumentCommandStack.Execution execution, Command command) {
			ChangeBatches current = batches;
			if (current != null) {
				current.begin();
			}
			begun.push(current == null ? NO_BATCHES : current);
			Optional<ValidationTracker> tracker = Optional.ofNullable(validation).map(EditorValidation::getTracker);
			tracker.ifPresent(ValidationTracker::beginChanges);
			validating.push(tracker);
		}

		@Override
		public void ended(EDocumentCommandStack stack, EDocumentCommandStack.Execution execution, Command command) {
			ChangeBatches started = begun.isEmpty() ? NO_BATCHES : begun.pop();
			Optional<ValidationTracker> tracker = validating.isEmpty() ? Optional.empty() : validating.pop();
			try {
				if (started != NO_BATCHES) {
					started.end();
				}
			} finally {
				// After the batch, which finds what rules read along their paths.
				tracker.ifPresent(ValidationTracker::endChanges);
			}
		}
	};
	private static final ChangeBatches NO_BATCHES = new ChangeBatches();
	private Reactions reactions;
	/** Stops reactions that the domains run in their own way, or {@code null}. */
	private Runnable ownReactions;
	private static volatile DocumentDomains defaultDomains = DocumentDomains.STANDARD;
	private DocumentDomains domains = defaultDomains;
	/** For each Bindery action running, what ends the changes allowed in the domains it made. */
	private final java.util.Deque<List<Runnable>> binderyActions = new java.util.ArrayDeque<>();
	/**
	 * Tells the reactions when the command stack starts executing, undoing or
	 * redoing a command; added after the batching, so the reactions it undoes
	 * are in the batch.
	 */
	private final EDocumentCommandStack.ExecutionListener reactionsStarting = new EDocumentCommandStack.ExecutionListener() {
		@Override
		public void started(EDocumentCommandStack stack, EDocumentCommandStack.Execution execution, Command command) {
			Reactions current = reactions;
			if (current != null) {
				current.started(kind(execution), command);
			}
		}
	};
	/**
	 * Tells the reactions when the command stack has ended executing, undoing
	 * or redoing a command; added before the batching, so the reactions it
	 * runs are in the batch.
	 */
	private final EDocumentCommandStack.ExecutionListener reactionsEnding = new EDocumentCommandStack.ExecutionListener() {
		@Override
		public void ended(EDocumentCommandStack stack, EDocumentCommandStack.Execution execution, Command command) {
			Reactions current = reactions;
			if (current != null) {
				boolean done = command != null && (execution == EDocumentCommandStack.Execution.UNDO
						? stack.getRedoCommand() == command
						: stack.getUndoCommand() == command);
				current.ended(kind(execution), command, done);
			}
		}
	};

	private static Reactions.Kind kind(EDocumentCommandStack.Execution execution) {
		return switch (execution) {
		case EXECUTE -> Reactions.Kind.EXECUTE;
		case UNDO -> Reactions.Kind.UNDO;
		case REDO -> Reactions.Kind.REDO;
		};
	}

	private ChangeBatches batches;
	/** Runs the events of a shared model's incoming commits: by default at once, in a workbench on the display thread. */
	private java.util.concurrent.Executor sharedEvents = Runnable::run;
	/** Whether objects of the shared model are in conflict with other users' commits. */
	private volatile boolean conflicts;
	/** Objects whose locks the user lost with the connection, until told. */
	private volatile List<EObject> lostLocks = List.of();

	/**
	 * Treats each commit another user makes to a shared model as one change
	 * batch, in which reactions don't run: that user's application ran them
	 * (SPI-11: {@code updating} comes before the commit's notifications and
	 * {@code updated} after them, both on the engine's thread).
	 */
	private final EDocumentListener incoming = new EDocumentListener() {
		@Override
		public void updating(EDocument document) {
			if (document != edocument) {
				return;
			}
			Reactions current = reactions;
			if (current != null) {
				current.setPaused(true);
			}
			ChangeBatches current2 = batches;
			if (current2 != null) {
				current2.begin();
			}
		}

		@Override
		public void updated(EDocument document) {
			if (document != edocument) {
				return;
			}
			try {
				endIncoming();
			} finally {
				Reactions current = reactions;
				if (current != null) {
					current.setPaused(false);
				}
			}
			sharedEvents.execute(() -> {
				if (document == edocument) {
					updateConflicts();
					fire(listener -> listener.changedByOthers(ModelDocument.this));
				}
			});
		}

		@Override
		public void committed(EDocument document) {
			if (document != edocument) {
				return;
			}
			sharedEvents.execute(() -> {
				if (document == edocument) {
					fire(listener -> listener.committed(ModelDocument.this));
				}
			});
		}

		@Override
		public void serverChanged(EDocument document) {
			if (document != edocument) {
				return;
			}
			sharedEvents.execute(() -> {
				if (document == edocument) {
					fire(listener -> listener.serverChanged(ModelDocument.this));
				}
			});
		}

		@Override
		public void connectionChanged(EDocument document) {
			sharedEvents.execute(() -> {
				if (document == edocument) {
					fire(listener -> listener.connectionChanged(ModelDocument.this));
				}
			});
		}

		@Override
		public void locksLost(EDocument document, Collection<? extends EObject> elements) {
			sharedEvents.execute(() -> {
				if (document == edocument) {
					Set<EObject> lost = new LinkedHashSet<>(lostLocks);
					lost.addAll(elements);
					setLostLocks(List.copyOf(lost));
				}
			});
		}
	};

	/** Notices conflicts resolved by Rollback, which empties the command stack. */
	private final org.eclipse.emf.common.command.CommandStackListener conflictWatch = event -> {
		if (conflicts) {
			sharedEvents.execute(this::updateConflicts);
		}
	};

	private EDocumentEngines engines;
	private EDocument edocument;
	private AdapterFactoryEditingDomain domain;
	private boolean lastDirty;
	private EditorValidation validation;
	private final Finder finder = new Finder()
			.setServerSearch(new QuerySearch(() -> edocument == null ? null : edocument.getQueries()));
	private final List<Importer> importers = new CopyOnWriteArrayList<>();
	private final List<Exporter> exporters = new CopyOnWriteArrayList<>();
	private DerivedFeatures derivedFeatures = DerivedFeatures.fromAnnotations();
	private Behavior behavior;
	private DerivedFeatureNotifier derivedFeatureNotifier;
	private com.humanfactor.emf.vernacular.edit.Interaction interaction = com.humanfactor.emf.vernacular.edit.Interaction.fromAnnotations();
	private ValueEditors valueEditors = ValueEditors.fromAnnotations();
	private com.humanfactor.emf.vernacular.edit.diagram.Diagrams diagrams = com.humanfactor.emf.vernacular.edit.diagram.Diagrams.fromAnnotations();
	private final List<SaveParticipant> saveParticipants = new CopyOnWriteArrayList<>();
	private boolean refuseSaveWithErrors;
	/** For a document showing a past commit, the document of the model as it is now. */
	private ModelDocument present;
	/** For a document showing a past commit, that commit. */
	private EDocumentCommit commit;
	private Predicate<List<String>> saveConfirmer = warnings -> true;

	/**
	 * @param rootClass      the class of the model's root object
	 * @param adapterFactory the item providers, such as a
	 *                       {@link com.humanfactor.emf.vernacular.edit.PresentationAdapterFactory}
	 * @param deletionRules  the rules for deleting objects
	 */
	public ModelDocument(EClass rootClass, AdapterFactory adapterFactory, DeletionRules deletionRules) {
		this.rootClass = rootClass;
		if (rootClass.getEPackage() != null) {
			ModelPackages.connect(rootClass.getEPackage());
		}
		this.adapterFactory = adapterFactory;
		this.deletionRules = deletionRules;
		this.domain = newDomain(domains.createCommandStack(EDocumentStackOperation.NONE), null, resource -> false);
	}

	/**
	 * Makes this document's editing domains and command stacks with
	 * {@code domains}, such as {@code com.humanfactor.emf.vernacular.transaction}'s
	 * transactional ones; by default {@link DocumentDomains#STANDARD}. Set it
	 * while no model is open.
	 *
	 * @throws IllegalStateException if a model is open
	 */
	public void setDomains(DocumentDomains domains) {
		if (edocument != null) {
			throw new IllegalStateException("Set the domains while no model is open");
		}
		this.domains = Objects.requireNonNull(domains, "domains");
		this.domain = newDomain(domains.createCommandStack(EDocumentStackOperation.NONE), null, resource -> false);
		if (validation != null) {
			validation.setEditingDomain(domain);
		}
	}

	/**
	 * What validation covers: the domain's resource set, or, when the model's
	 * root resource is not one of its resources, only the root element and what
	 * it contains. An EMFStore project's resource set is EMFStore's whole client
	 * workspace, with its other projects and users, and its root resource is a
	 * view outside it.
	 */
	private org.eclipse.emf.common.notify.Notifier validationScope() {
		ResourceSet resources = domain.getResourceSet();
		if (edocument != null) {
			Resource rootResource = edocument.getRootResource();
			EObject root = edocument.getRoot();
			if (root != null && rootResource != null && rootResource.getResourceSet() != resources) {
				return root;
			}
		}
		return resources;
	}

	/** What makes this document's editing domains and command stacks. */
	public DocumentDomains getDomains() {
		return domains;
	}

	/**
	 * What makes the editing domains and command stacks of the documents created
	 * after this, until one sets its own with {@link #setDomains}; at first
	 * {@link DocumentDomains#STANDARD}. Lets a whole application, or a test run,
	 * use other domains without changing the code that creates its documents.
	 */
	public static void setDefaultDomains(DocumentDomains domains) {
		defaultDomains = Objects.requireNonNull(domains, "domains");
	}

	/** What makes the editing domains of documents created from now on. */
	public static DocumentDomains getDefaultDomains() {
		return defaultDomains;
	}

	/** Makes a model's packages known to a resource set, so that models of dynamic packages load. */
	private static void register(ResourceSet resourceSet, EPackage ePackage) {
		if (ePackage == null) {
			return;
		}
		for (EPackage each : ModelPackages.of(ePackage)) {
			if (each.getNsURI() != null) {
				resourceSet.getPackageRegistry().putIfAbsent(each.getNsURI(), each);
			}
		}
	}

	/**
	 * The Bindery engines that store models: by default
	 * {@link EDocumentEngines#getDefault()}, which in Eclipse holds every
	 * registered engine.
	 */
	public EDocumentEngines getEngines() {
		return engines != null ? engines : EDocumentEngines.getDefault();
	}

	/**
	 * Runs the events of a shared model's incoming commits, the listeners'
	 * {@link DocumentListener#changedByOthers changedByOthers} and
	 * {@link DocumentListener#conflictsChanged conflictsChanged}, with an
	 * executor: a workbench application gives the display's {@code asyncExec}.
	 * By default they run at once, on the engine's thread.
	 * <p>
	 * With an {@link EDocumentChangeThread}, as a workbench application gives
	 * for its display, the commits themselves come into models opened from
	 * then on there too, so that no view reads a list while it changes.
	 */
	public void setSharedEventExecutor(java.util.concurrent.Executor executor) {
		this.sharedEvents = Objects.requireNonNull(executor, "executor");
	}

	/**
	 * Why an object of a shared model can't be changed: another user holds
	 * its lock. Such objects' features are read-only, and commands that would
	 * change them can't be executed.
	 */
	private static String lockedByOthers(EDocument document, EObject object) {
		if (!document.isOpen() || object.eResource() == null) {
			return null;
		}
		EDocumentLocks locks = document.getLocks();
		if (locks == null || locks.getLockState(object) != EDocumentLocks.LockState.OTHERS) {
			return null;
		}
		String holder = locks.getLockHolder(object);
		return holder == null || holder.isBlank() ? Messages.ModelDocument_lockedByAnother
				: NLS.bind(Messages.ModelDocument_lockedBy, holder);
	}

	/** Whether the open model is shared through a server, so other users' commits change it. */
	public boolean isShared() {
		return edocument != null && edocument.getConflicts() != null;
	}

	/**
	 * Whether objects of the shared model are in conflict with other users'
	 * commits. While they are, Undo and Redo are off.
	 */
	public boolean hasConflicts() {
		return conflicts;
	}

	/**
	 * The keys that several objects of the shared model have and that the user
	 * has to decide before the next Commit (SH-10): what a Commit refused with
	 * EDOC-708, an Update or Sync that failed with EDOC-702, or resolving
	 * conflicts found. Unlike {@linkplain #hasConflicts() conflicts} they
	 * leave Undo and Redo on, and changing a key settles its duplicate.
	 *
	 * @return the duplicates as the model is now; empty when there are none,
	 *         and on engines that don't check keys
	 */
	public List<EDocumentKeyConflict> getKeyConflicts() {
		return isOpen() && isShared() ? edocument.getConflicts().getKeyConflicts() : List.of();
	}

	/**
	 * What the objects of a duplicate differ in when they are combined: the
	 * values the user has to choose, and those that would be lost because they
	 * can't be changed. What only one of them has, and what their lists gain,
	 * isn't asked about and isn't listed.
	 *
	 * @param conflict one of {@link #getKeyConflicts()}
	 * @return the differences, in the order of the features; empty if there
	 *         are none or the duplicate is settled by now
	 */
	public List<EDocumentKeyConflict.Difference> getKeyDifferences(EDocumentKeyConflict conflict) {
		return isOpen() && isShared() ? edocument.getConflicts().getKeyDifferences(conflict) : List.of();
	}

	/**
	 * Decides duplicates as {@link #resolveKeys(Map, Map)} does. Those whose
	 * objects differ in a value to choose can't be combined this way.
	 */
	public Diagnostic resolveKeys(Map<EDocumentKeyConflict, EDocumentKeyConflict.Resolution> choices) {
		return resolveKeys(choices, Map.of());
	}

	/**
	 * Decides duplicates of {@link #getKeyConflicts()}: keeps all of the
	 * objects, or mine or theirs, or combines mine into theirs, with references
	 * to the others then pointing to the one kept. One command that Undo takes
	 * back; the change stays to be committed. A duplicate that {@code choices}
	 * doesn't name stays. Combining can bring together objects inside those
	 * combined that share a key: {@link #getKeyConflicts()} lists them next.
	 *
	 * @param values for each duplicate to combine, the object whose value to
	 *               take for each of its {@linkplain #getKeyDifferences
	 *               differences} that isn't read-only
	 * @return OK, or an error if a choice isn't possible; nothing is changed then
	 */
	public Diagnostic resolveKeys(Map<EDocumentKeyConflict, EDocumentKeyConflict.Resolution> choices,
			Map<EDocumentKeyConflict, Map<EDocumentKeyConflict.Difference, EObject>> values) {
		Objects.requireNonNull(choices, "choices");
		Objects.requireNonNull(values, "values");
		if (!isOpen() || !isShared()) {
			return error(Messages.ModelDocument_noSharedModelIsOpen);
		}
		if (!choices.isEmpty()) {
			try {
				edocument.getConflicts().resolveKeys(choices, values);
			} catch (IllegalArgumentException e) {
				return error(Messages.ModelDocument_anotherChangeMadeThatChoiceImpossible);
			}
		}
		return Diagnostic.OK_INSTANCE;
	}

	/** Checks the shared model's conflicts again and tells the listeners if that changed. */
	private void updateConflicts() {
		EDocument current = edocument;
		boolean now = current != null && current.getConflicts() != null
				&& !current.getConflicts().getConflicts().isEmpty();
		if (now != conflicts) {
			conflicts = now;
			if (current != null && current.getCommandStack() instanceof UndoBlocking blocking) {
				blocking.setUndoBlocked(now);
			}
			fire(listener -> listener.conflictsChanged(this, now));
		}
	}

	/**
	 * An action of the open model's engine that brings other users' changes
	 * in, such as an offline engine's Update, Sync or Resolve.
	 */
	@FunctionalInterface
	public interface IncomingAction {
		/** @param document the open model's Bindery document */
		void run(EDocument document) throws EDocumentException;
	}

	/**
	 * Runs an action that brings other users' changes in as one change batch,
	 * in which reactions don't run, as for another user's commit to a model
	 * shared online. For engines that tell listeners only {@code updated},
	 * after the changes, such as Bindery's offline engines: an online engine
	 * starts the batch itself with {@code updating}. Afterward the listeners
	 * hear {@link DocumentListener#changedByOthers changedByOthers}, if the
	 * engine said the model was updated, and
	 * {@link DocumentListener#conflictsChanged conflictsChanged}, if the action
	 * found or resolved conflicts, through the shared event executor.
	 *
	 * @return OK, or the action's error, such as EDOC-702 when an offline
	 *         Update conflicts
	 */
	public Diagnostic bringIn(IncomingAction action) {
		Objects.requireNonNull(action, "action");
		if (!isOpen()) {
			return error(Messages.ModelDocument_noModelIsOpen);
		}
		EDocument current = edocument;
		incoming.updating(current);
		try {
			bindery(domain, () -> {
				action.run(current);
				return null;
			});
		} catch (EDocumentException e) {
			return failure(e);
		} finally {
			// The engine ends the batch when it tells listeners updated; an action that changed nothing doesn't.
			endIncoming();
			Reactions paused = reactions;
			if (paused != null) {
				paused.setPaused(false);
			}
			sharedEvents.execute(() -> {
				if (current == edocument) {
					updateConflicts();
				}
			});
			fireDirtyIfChanged();
		}
		return Diagnostic.OK_INSTANCE;
	}

	/**
	 * Ends the change batch of other users' changes. Ending it sends only the
	 * derived values' notifications, which change nothing stored, but EMF
	 * marks a resource modified on any notification: a resource the engine
	 * has just saved, as an offline engine's Update does before it tells
	 * listeners {@code updated}, stays unmodified.
	 */
	private void endIncoming() {
		ChangeBatches current = batches;
		if (current == null || !current.isOpen()) {
			return;
		}
		List<org.eclipse.emf.ecore.resource.Resource> unmodified = new ArrayList<>();
		AdapterFactoryEditingDomain open = domain;
		if (open != null) {
			for (org.eclipse.emf.ecore.resource.Resource resource : open.getResourceSet().getResources()) {
				if (resource.isTrackingModification() && !resource.isModified()) {
					unmodified.add(resource);
				}
			}
		}
		try {
			current.end();
		} finally {
			unmodified.forEach(resource -> resource.setModified(false));
		}
	}

	/** Stores models with other engines, such as in tests. Change it while no model is open. */
	public void setEngines(EDocumentEngines engines) {
		this.engines = engines;
	}

	/**
	 * Answers Bindery's warnings partway through an action: whether to replace a
	 * model already stored at a URI (EDOC-103), whether to upgrade a model saved
	 * with an older metamodel version (EDOC-202), and the like. Without one,
	 * every warning cancels its action.
	 */
	public void setWarningHandler(EDocumentWarningHandler handler) {
		if (handler == null) {
			options.remove(EDocument.OPTION_WARNING_HANDLER);
		} else {
			options.put(EDocument.OPTION_WARNING_HANDLER, handler);
		}
	}

	/**
	 * Bindery options for every action, such as the warning handler, or
	 * {@link EDocumentKeyPolicies#OPTION_KEY_SETTINGS} for keys, which
	 * validation, forms and wizards then follow too in each model opened. The
	 * document adds the adapter factory and editing domain options itself.
	 */
	public Map<String, Object> getOptions() {
		return options;
	}

	/**
	 * Validates every model this document opens from now on: problems are kept
	 * current as the user edits, and {@link #getLabelAdapterFactory()} adds
	 * overlays to icons. Call it once, before any part shows the document.
	 *
	 * @throws IllegalStateException if validation is already enabled
	 */
	public EditorValidation enableValidation(VernacularValidator validator) {
		if (validation != null) {
			throw new IllegalStateException("Validation is already enabled");
		}
		validator.setKeyPolicies(VernacularCommands.keyPoliciesOf(domain));
		validation = new EditorValidation(domain, validator);
		validation.setEditingDomain(domain, validationScope());
		return validation;
	}

	/**
	 * Sets what the model's derived features are computed from; by default
	 * from the model's {@code dependsOn} annotations. Each model opened from
	 * then on notifies changes to its derived features, if the root's package
	 * declares any.
	 */
	public void setDerivedFeatures(DerivedFeatures derivedFeatures) {
		this.derivedFeatures = Objects.requireNonNull(derivedFeatures);
	}

	public DerivedFeatures getDerivedFeatures() {
		return derivedFeatures;
	}

	/**
	 * Gets the values of the model's derived features again, and notifies those
	 * that differ. Changes to the model do that by themselves; this is for what
	 * the values read elsewhere, such as today's date. An application's windows
	 * do it when the day changes.
	 */
	public void recomputeDerivedFeatures() {
		if (derivedFeatureNotifier != null) {
			// Not an edit, but a transactional domain accepts no notification without a transaction.
			Runnable allowed = domains.allowChanges(domain);
			try {
				derivedFeatureNotifier.recompute();
			} finally {
				allowed.run();
			}
		}
	}

	/**
	 * Sets the behavior written in code, such as derived values and
	 * operations, and installs it for the root's package. Each model opened
	 * from then on also notifies changes to the derived values it registered
	 * with paths, each operation it implements is added to the
	 * {@linkplain #getInteraction() interaction} as an object action, and its
	 * reactions follow the changes to the open model. Returns what
	 * couldn't take effect, which is also logged: registrations on generated
	 * features whose Ecore doesn't declare {@link Behavior#DELEGATE_URI}.
	 */
	public List<String> setBehavior(Behavior behavior) {
		this.behavior = Objects.requireNonNull(behavior);
		List<String> problems = behavior.install(rootClass.getEPackage());
		addOperationActions();
		attachReactions();
		for (String problem : problems) {
			EcorePlugin.INSTANCE.log(problem);
		}
		return problems;
	}

	/** Runs the behavior's reactions for the open model, if it has any. */
	private void attachReactions() {
		if (reactions != null) {
			reactions.detach();
			reactions = null;
		}
		if (ownReactions != null) {
			ownReactions.run();
			ownReactions = null;
		}
		if (edocument != null && behavior != null && behavior.hasReactions()) {
			ownReactions = domains.attachReactions(domain, behavior);
			if (ownReactions == null) {
				reactions = Reactions.attach(domain, behavior);
			}
		}
	}

	/** Adds the behavior's operation actions to the interaction, unless it already has them. */
	private void addOperationActions() {
		if (behavior == null) {
			return;
		}
		for (ObjectAction action : behavior.getActions()) {
			if (interaction.getActions().stream().noneMatch(a -> a.getId().equals(action.getId()))) {
				interaction.action(action);
			}
		}
	}

	/** The behavior written in code, or {@code null} if none was set. */
	public Behavior getBehavior() {
		return behavior;
	}

	/**
	 * Sets the object actions and the drop, copy and paste policies; by
	 * default {@link com.humanfactor.emf.vernacular.edit.Interaction#fromAnnotations()}. The
	 * editing domain follows the policies, and the navigator and editors offer
	 * the actions unless they override {@code getInteraction()}.
	 */
	public void setInteraction(com.humanfactor.emf.vernacular.edit.Interaction interaction) {
		this.interaction = Objects.requireNonNull(interaction);
		addOperationActions();
		VernacularCommands.of(domain).setInteraction(interaction);
	}

	public com.humanfactor.emf.vernacular.edit.Interaction getInteraction() {
		return interaction;
	}

	/**
	 * Sets how values are edited, and shown as text, everywhere the document is:
	 * its forms, tables, property sheet, wizards, operation dialogs, conflicts
	 * and history; by default {@link ValueEditors#fromAnnotations()}. Set it
	 * before any part shows the document, or add editors to the one it has. A
	 * view can still be given editors of its own.
	 */
	public void setValueEditors(ValueEditors valueEditors) {
		this.valueEditors = Objects.requireNonNull(valueEditors);
		VernacularCommands.of(domain).setValueEditors(valueEditors);
	}

	public ValueEditors getValueEditors() {
		return valueEditors;
	}

	/**
	 * Sets the diagrams the document's objects can be opened as, by default
	 * {@link com.humanfactor.emf.vernacular.edit.diagram.Diagrams#fromAnnotations()}: those
	 * declared in Vernacular model files and annotations. Add diagrams declared
	 * in code to that registry.
	 */
	public void setDiagrams(com.humanfactor.emf.vernacular.edit.diagram.Diagrams diagrams) {
		this.diagrams = Objects.requireNonNull(diagrams);
	}

	public com.humanfactor.emf.vernacular.edit.diagram.Diagrams getDiagrams() {
		return diagrams;
	}

	/**
	 * The document's search, which Edit &gt; Find uses; add
	 * {@linkplain Finder#addProvider search providers} to it.
	 */
	public Finder getFinder() {
		return finder;
	}

	/** Adds an importer, which File &gt; Import lists. */
	public void addImporter(Importer importer) {
		importers.add(Objects.requireNonNull(importer, "importer"));
	}

	public void removeImporter(Importer importer) {
		importers.remove(importer);
	}

	/** The importers, in the order they were added. */
	public List<Importer> getImporters() {
		return List.copyOf(importers);
	}

	/** Adds an exporter, which File &gt; Export lists. */
	public void addExporter(Exporter exporter) {
		exporters.add(Objects.requireNonNull(exporter, "exporter"));
	}

	public void removeExporter(Exporter exporter) {
		exporters.remove(exporter);
	}

	/** The exporters, in the order they were added. */
	public List<Exporter> getExporters() {
		return List.copyOf(exporters);
	}

	/**
	 * Imports {@code source} into the open model with an importer, as one
	 * command labeled "Import from" the file, so one Undo reverses it.
	 */
	public Diagnostic importFrom(Importer importer, URI source) {
		if (!isOpen()) {
			return error(Messages.ModelDocument_noModelIsOpen);
		}
		Command command;
		try {
			command = importer.read(this, source);
		} catch (IOException | RuntimeException e) {
			return error(NLS.bind(Messages.ModelDocument_notImported, source.lastSegment(), e.getMessage()));
		}
		if (command == null) {
			return error(NLS.bind(Messages.ModelDocument_nothingToImport, source.lastSegment()));
		}
		Command labeled = new CommandWrapper(NLS.bind(Messages.ModelDocument_import, source.lastSegment()),
				importer.getName(), command);
		if (!getModelAccess().execute(labeled)) {
			return error(NLS.bind(Messages.ModelDocument_importRefused, source.lastSegment()));
		}
		return Diagnostic.OK_INSTANCE;
	}

	/** Exports the open model to {@code target} with an exporter. */
	public Diagnostic exportTo(Exporter exporter, URI target) {
		if (!isOpen()) {
			return error(Messages.ModelDocument_noModelIsOpen);
		}
		try {
			exporter.write(this, target);
		} catch (IOException | RuntimeException e) {
			return error(NLS.bind(Messages.ModelDocument_notWritten, target.lastSegment(), e.getMessage()));
		}
		return Diagnostic.OK_INSTANCE;
	}

	/** The document's validation, or {@code null} if it is not enabled. */
	public EditorValidation getValidation() {
		return validation;
	}

	/**
	 * The item providers to label objects with: with problem overlays when
	 * validation is enabled, and each {@linkplain #addLabelLayer layer} on top.
	 */
	public AdapterFactory getLabelAdapterFactory() {
		AdapterFactory labels = validation != null ? validation.getAdapterFactory() : adapterFactory;
		for (LabelLayer layer : labelLayers) {
			labels = layer.over(labels);
		}
		return labels;
	}

	/**
	 * Adds a layer to the item providers objects are labeled with, such as
	 * overlays showing each object's state on a server. Layers apply in the
	 * order added, over validation's overlays. Add them before any part shows
	 * the document.
	 *
	 * @param layer makes the layer over the item providers below it, once for
	 *              each set of item providers below
	 */
	public void addLabelLayer(java.util.function.UnaryOperator<AdapterFactory> layer) {
		labelLayers.add(new LabelLayer(Objects.requireNonNull(layer, "layer")));
	}

	/** A label layer, made once over each adapter factory below it. */
	private static final class LabelLayer {
		private final java.util.function.UnaryOperator<AdapterFactory> make;
		private AdapterFactory below;
		private AdapterFactory made;

		LabelLayer(java.util.function.UnaryOperator<AdapterFactory> make) {
			this.make = make;
		}

		synchronized AdapterFactory over(AdapterFactory factory) {
			if (factory != below) {
				below = factory;
				made = Objects.requireNonNull(make.apply(factory), "layer");
			}
			return made;
		}
	}

	/**
	 * How to change and read the open model: commands executed through it can be
	 * undone, and are one batch of changes each.
	 */
	public ModelAccess getModelAccess() {
		return ModelAccess.of(domain);
	}

	/** The open model's editing domain; an empty domain while no model is open. */
	public AdapterFactoryEditingDomain getEditingDomain() {
		return domain;
	}

	/** The open model's Bindery document, or {@code null} when no model is open. */
	/** How the application presents its model: its adapter factory's presentation, or what the model's files and annotations say. */
	public Presentation getPresentation() {
		return adapterFactory instanceof PresentationAdapterFactory factory ? factory.getPresentation()
				: Presentation.fromAnnotations();
	}

	public EDocument getEDocument() {
		return edocument;
	}

	public EClass getRootClass() {
		return rootClass;
	}

	/** The model's root object, or {@code null} when no model is open. */
	public EObject getRoot() {
		return edocument == null ? null : edocument.getRoot();
	}

	/** Where the model is stored, or {@code null} when no model is open. */
	public URI getURI() {
		return edocument == null ? null : edocument.getURI();
	}

	/** The model's name for messages and titles, such as {@code Orders}; {@code null} when no model is open. */
	public String getDisplayName() {
		return edocument == null ? null : edocument.getDisplayName();
	}

	public boolean isOpen() {
		return edocument != null;
	}

	/** Whether the open model was opened read-only: it can be saved only with Save As. */
	public boolean isReadOnly() {
		return edocument != null && edocument.isReadOnly();
	}

	/** Whether the model has changes not yet saved, including an upgrade it was opened with. */
	public boolean isDirty() {
		return edocument != null && edocument.isSaveNeeded();
	}

	public void addListener(DocumentListener listener) {
		listeners.add(listener);
	}

	public void removeListener(DocumentListener listener) {
		listeners.remove(listener);
	}

	/** Stores a new model with a new root object at a URI, and opens it in place of the open one. */
	public Diagnostic createNew(URI uri) {
		return createNew(uri, EcoreUtil.create(rootClass));
	}

	/**
	 * Stores a new model with a root object at a URI, and opens it in place of
	 * the open one. If a model is already stored there, the warning handler is
	 * asked whether to replace it (EDOC-103).
	 */
	public Diagnostic createNew(URI uri, EObject root) {
		if (!rootClass.isInstance(root)) {
			return error(NLS.bind(Messages.ModelDocument_wrongNewRoot, DisplayNames.name(rootClass),
					DisplayNames.name(root.eClass())));
		}
		EDocument created;
		try {
			created = bindery(null, () -> getEngines().create(uri, root, actionOptions(), null));
		} catch (EDocumentException e) {
			return failure(e);
		}
		if (created.getConflicts() != null && !domains.supportsSharedModels()) {
			closeQuietly(created);
			return unshareable(created);
		}
		replace(created);
		return Diagnostic.OK_INSTANCE;
	}

	/**
	 * Opens the model stored at a URI, in place of the open one. If it cannot be
	 * opened, or its root is not of the root class, the open model stays. A
	 * model saved with an older metamodel version opens upgraded, and dirty,
	 * once the warning handler agrees (EDOC-202).
	 */
	public Diagnostic open(URI uri) {
		return open(uri, false);
	}

	/**
	 * Opens the model stored at a URI read-only: it can be saved only with Save
	 * As. A model saved with an older metamodel version opens upgraded without
	 * asking, and its file stays as it was.
	 */
	public Diagnostic openReadOnly(URI uri) {
		return open(uri, true);
	}

	private Diagnostic open(URI uri, boolean readOnly) {
		if (edocument != null && edocument.getURI().equals(uri)) {
			return Diagnostic.OK_INSTANCE;
		}
		Map<String, Object> openOptions = actionOptions();
		if (readOnly) {
			openOptions.put(EDocument.OPTION_READ_ONLY, Boolean.TRUE);
		}
		EDocument opened;
		try {
			opened = bindery(null, () -> getEngines().open(uri, openOptions, null));
		} catch (EDocumentException e) {
			return failure(e);
		}
		if (opened.getConflicts() != null && !domains.supportsSharedModels()) {
			closeQuietly(opened);
			return unshareable(opened);
		}
		EObject root = opened.getRoot();
		if (root == null || !rootClass.isInstance(root)) {
			
			closeQuietly(opened);
			return error(root == null ? NLS.bind(Messages.ModelDocument_noRoot, opened.getDisplayName(),
					rootClass.getName()) : NLS.bind(Messages.ModelDocument_wrongRoot,
					new Object[] { opened.getDisplayName(), DisplayNames.name(root.eClass()), DisplayNames.name(rootClass) }));
		}
		replace(opened);
		return Diagnostic.OK_INSTANCE;
	}

	/**
	 * Adds a participant in every save of this document, after those already
	 * added.
	 */
	public void addSaveParticipant(SaveParticipant participant) {
		saveParticipants.add(Objects.requireNonNull(participant));
	}

	public void removeSaveParticipant(SaveParticipant participant) {
		saveParticipants.remove(participant);
	}

	/**
	 * Whether a save is refused while validation finds errors in the model:
	 * with the validator {@linkplain #enableValidation enabled}, else EMF's
	 * own checks. Off by default.
	 */
	public void setRefuseSaveWithErrors(boolean refuse) {
		this.refuseSaveWithErrors = refuse;
	}

	public boolean isRefuseSaveWithErrors() {
		return refuseSaveWithErrors;
	}

	/**
	 * Decides whether to save despite the save participants' warnings, given
	 * their messages; by default the save goes ahead, and its result is a
	 * warning listing them. A user interface asks the user.
	 */
	public void setSaveConfirmer(Predicate<List<String>> confirmer) {
		this.saveConfirmer = Objects.requireNonNull(confirmer);
	}

	/**
	 * Checks a save with its participants and, if it may go ahead, makes
	 * their changes. Returns {@code null} if the save may go ahead without
	 * warnings, a warning listing the warnings the confirmer accepted, or an
	 * error or cancellation that stops the save.
	 */
	private Diagnostic beforeSave() {
		List<String> refusals = new ArrayList<>();
		List<String> warnings = new ArrayList<>();
		for (SaveParticipant participant : saveParticipants) {
			SaveCheck check = participant.check(this);
			if (check == null || check.kind() == SaveCheck.Kind.OK) {
				continue;
			}
			(check.kind() == SaveCheck.Kind.REFUSE ? refusals : warnings).add(check.message());
		}
		if (refuseSaveWithErrors) {
			Diagnostic validated = validation != null ? validation.getValidator().validateTree(getRoot())
					: Diagnostician.INSTANCE.validate(getRoot());
			if (validated.getSeverity() >= Diagnostic.ERROR) {
				long errors = validated.getChildren().stream().filter(d -> d.getSeverity() >= Diagnostic.ERROR)
						.count();
				refusals.add(errors == 1 ? Messages.ModelDocument_oneError
						: NLS.bind(Messages.ModelDocument_severalErrors, errors));
			}
		}
		if (!refusals.isEmpty()) {
			return list(Diagnostic.ERROR, 0, Messages.ModelDocument_theModelWasNotSaved, refusals);
		}
		if (!warnings.isEmpty() && !saveConfirmer.test(List.copyOf(warnings))) {
			return list(Diagnostic.CANCEL, SAVE_DECLINED, Messages.ModelDocument_theModelWasNotSaved, warnings);
		}
		List<Command> changes = new ArrayList<>();
		for (SaveParticipant participant : saveParticipants) {
			Command change = participant.beforeSave(this);
			if (change != null) {
				changes.add(change);
			}
		}
		if (!changes.isEmpty()) {
			Command change = changes.size() == 1 ? changes.get(0)
					: new CompoundCommand(Messages.ModelDocument_beforeSaving, changes);
			if (!getModelAccess().execute(change)) {
				return error(Messages.ModelDocument_theChangesToMakeBeforeSaving);
			}
		}
		return warnings.isEmpty() ? null : list(Diagnostic.WARNING, 0, Messages.ModelDocument_savedDespiteWarnings,
				warnings);
	}

	private static Diagnostic list(int severity, int code, String message, List<String> reasons) {
		BasicDiagnostic diagnostic = new BasicDiagnostic(severity, DIAGNOSTIC_SOURCE, code, message, null);
		for (String reason : reasons) {
			diagnostic.add(new BasicDiagnostic(severity, DIAGNOSTIC_SOURCE, 0, reason, null));
		}
		return diagnostic;
	}

	/**
	 * Saves the model where it is stored, once its
	 * {@linkplain #addSaveParticipant save participants} agree.
	 */
	public Diagnostic save() {
		return save(null);
	}

	/**
	 * Saves the model as {@link #save()} does, recording a comment with the
	 * commit when the model is shared (ON-06); the {@linkplain #getHistory()
	 * history} shows it. Other engines ignore the comment.
	 *
	 * @param comment the commit's comment, or {@code null} or blank for none
	 */
	public Diagnostic save(String comment) {
		if (!isOpen()) {
			return error(Messages.ModelDocument_noModelIsOpen);
		}
		Diagnostic before = beforeSave();
		if (before != null && before.getSeverity() >= Diagnostic.ERROR) {
			return before;
		}
		Map<String, Object> saveOptions = actionOptions();
		if (comment != null && !comment.isBlank()) {
			saveOptions.put(EDocument.OPTION_COMMIT_COMMENT, comment.strip());
		}
		try {
			bindery(domain, () -> {
				edocument.save(saveOptions, null);
				return null;
			});
		} catch (EDocumentException e) {
			return failure(e);
		}
		fire(listener -> listener.saved(this));
		fireDirtyIfChanged();
		return before != null ? before : Diagnostic.OK_INSTANCE;
	}

	/**
	 * Saves the model at another URI, where it is then stored, once its save
	 * participants agree. If saving fails, it stays where it was.
	 * <p>
	 * The URI can be another engine's, as when a file is put on a server or a
	 * server's model in a file. This document then shows the copy stored there,
	 * with an undo history of its own, and what was stored before stays as it
	 * was last saved.
	 */
	public Diagnostic saveAs(URI uri) {
		if (!isOpen()) {
			return error(Messages.ModelDocument_noModelIsOpen);
		}
		Diagnostic before = beforeSave();
		if (before != null && before.getSeverity() >= Diagnostic.ERROR) {
			return before;
		}
		EObject shown = getRoot();
		try {
			EDocumentEngine engine = getEngines().getEngine(uri);
			if (engine != edocument.getEngine()) {
				if (!domains.supportsSharedModels() && !uri.isFile() && !uri.isPlatform()) {
					// Before anything is stored there.
					return error(NLS.bind(Messages.ModelDocument_wrongDomains, engine.getDisplayName(uri)));
				}
				saveOn(uri);
				fire(listener -> listener.saved(this));
				return before != null ? before : Diagnostic.OK_INSTANCE;
			}
			bindery(domain, () -> {
				edocument.saveAs(uri, actionOptions(), null);
				return null;
			});
		} catch (EDocumentException e) {
			return failure(e);
		}
		rootReplaced(shown);
		fire(listener -> listener.saved(this));
		fireDirtyIfChanged();
		return before != null ? before : Diagnostic.OK_INSTANCE;
	}

	/** Stores a copy of the open model with another engine, and shows the copy in its place. */
	private void saveOn(URI uri) throws EDocumentException {
		EDocumentEngines all = getEngines();
		EDocument source = edocument;
		// Once the copy is stored, but before Bindery closes the original, whose objects can't be read then.
		EDocumentEnginesListener swap = new EDocumentEnginesListener() {
			@Override
			public void created(EDocument copy) {
				if (edocument == source) {
					replace(copy);
				}
			}
		};
		all.addListener(swap);
		try {
			bindery(domain, () -> all.saveOn(source, uri, actionOptions(), null));
		} finally {
			all.removeListener(swap);
		}
	}

	/** Closes the model, discarding unsaved changes; undo history is cleared. */
	public void close() {
		if (!isOpen()) {
			return;
		}
		fire(listener -> listener.closing(this));
		replace(null);
	}

	/**
	 * The open shared model's commits, and the model as each left it (ON-06):
	 * {@code null} if no model is open or its engine keeps no history, such as
	 * a repository without audits, or a file.
	 */
	public EDocumentHistory getHistory() {
		return edocument == null ? null : edocument.getHistory();
	}

	/**
	 * The branches of the open shared model's repository (ON-06): {@code null}
	 * if no model is open or its engine has none, such as a repository without
	 * branches, a past commit's model, or a file.
	 */
	public EDocumentBranches getBranches() {
		return edocument == null ? null : edocument.getBranches();
	}

	/** The path of the branch the open shared model is on, such as {@code MAIN}, or {@code null}. */
	public String getBranch() {
		EDocumentBranches branches = getBranches();
		return branches == null ? null : branches.getBranch();
	}

	/**
	 * Whether {@link #switchBranch} would move the open shared model: it has
	 * branches, and either no uncommitted changes or a local copy of each
	 * branch to keep them in, as Vellum's models have.
	 */
	public boolean canSwitchBranch() {
		EDocumentBranches branches = getBranches();
		return branches != null && (branches.isKeptPerBranch() || !isDirty());
	}

	/** Why {@link #switchBranch} wouldn't move the open model, in a sentence for the user, or {@code null} if it would. */
	public String whyCantSwitchBranch() {
		String missing = whyUnavailable(ServerFeature.BRANCHES);
		return missing != null || canSwitchBranch() ? missing
				: NLS.bind(Messages.ModelDocument_commitFirst, getDisplayName());
	}

	/** Why {@link #mergeBranch} would refuse the open model, in a sentence for the user, or {@code null} if it wouldn't. */
	public String whyCantMergeBranch() {
		String missing = whyUnavailable(ServerFeature.BRANCHES);
		return missing != null || !isReadOnly() ? missing
				: NLS.bind(Messages.ModelDocument_readOnly, getDisplayName());
	}

	/**
	 * Whether the open model has its connection to the server. One that needs
	 * none, such as a file or a local copy, always has, and so has no model.
	 * Listeners hear {@link DocumentListener#connectionChanged}.
	 */
	public boolean isConnected() {
		EDocument open = edocument;
		return open == null || open.isConnected();
	}

	/** That the connection to the open model's server is lost, in a sentence for the user, or {@code null} if it isn't. */
	public String whyDisconnected() {
		return isConnected() ? null : NLS.bind(Messages.ModelDocument_disconnected, getDisplayName());
	}

	/**
	 * Why the open model's history or branches can't be used now: it
	 * {@linkplain #whyMissing has none}, or the connection to its server is lost.
	 *
	 * @return the reason, in a sentence for the user, or {@code null} if they can
	 */
	public String whyUnavailable(ServerFeature feature) {
		String missing = whyMissing(feature);
		return missing != null ? missing : whyDisconnected();
	}

	/**
	 * Tries now to connect to the open model's server again, rather than when
	 * the engine next does by itself, and asks for the password if the server
	 * refuses the one it remembers. It waits for the server, so call it on a
	 * thread other than the display's; that thread mustn't wait for it.
	 *
	 * @return an error if the server can't be reached or refuses the user
	 */
	public Diagnostic connect() {
		EDocument open = edocument;
		if (open == null || open.isConnected()) {
			return Diagnostic.OK_INSTANCE;
		}
		try {
			// Any question to the server connects again first.
			open.getEngine().getNamespace().exists(open.getURI());
			return Diagnostic.OK_INSTANCE;
		} catch (EDocumentException e) {
			return failure(e);
		} catch (RuntimeException e) {
			return error(NLS.bind(Messages.ModelDocument_disconnected, open.getDisplayName()));
		}
	}

	/**
	 * The objects whose locks the user lost with the connection, until
	 * {@link #dismissLostLocks()}, or until another model or branch is shown.
	 * Some may have been deleted.
	 */
	public List<EObject> getLostLocks() {
		return lostLocks;
	}

	/** The user knows of the lost locks: forgets them. Listeners hear {@link DocumentListener#locksLost}, with none. */
	public void dismissLostLocks() {
		if (!lostLocks.isEmpty()) {
			setLostLocks(List.of());
		}
	}

	private void setLostLocks(List<EObject> lost) {
		lostLocks = lost;
		fire(listener -> listener.locksLost(this, lost));
	}

	/**
	 * Why the open model has no history or no branches, in a sentence for the
	 * user: no model is open, it is a file, it isn't shared yet, or what
	 * {@link #addMissingReason} or its {@link OfflineEngine#whyMissing offline
	 * engine} says of its server.
	 *
	 * @return the reason, or {@code null} if the model has it
	 */
	public String whyMissing(ServerFeature feature) {
		boolean history = feature == ServerFeature.HISTORY;
		if (!isOpen()) {
			return Messages.ModelDocument_noModelIsOpen;
		}
		if ((history ? getHistory() : getBranches()) != null) {
			return null;
		}
		URI uri = edocument.getURI();
		if (uri != null && (uri.isFile() || uri.isPlatform())) {
			return NLS.bind(history ? Messages.ModelDocument_fileHistory : Messages.ModelDocument_fileBranches,
					getDisplayName());
		}
		OfflineEngine offline = OfflineModels.engine(this);
		if (offline != null && !offline.isShared(edocument)) {
			return NLS.bind(history ? Messages.ModelDocument_notSharedHistory : Messages.ModelDocument_notSharedBranches,
					getDisplayName());
		}
		for (BiFunction<EDocument, ServerFeature, String> reason : missingReasons) {
			String said = reason.apply(edocument, feature);
			if (said != null) {
				return said;
			}
		}
		String said = offline == null ? null : offline.whyMissing(edocument, feature);
		return said != null ? said
				: NLS.bind(history ? Messages.ModelDocument_noHistory : Messages.ModelDocument_noBranches,
						getDisplayName());
	}

	/**
	 * Adds what knows why a server's models have no history or no branches,
	 * such as from the server's settings. It is asked of an open model that
	 * lacks one, and returns {@code null} for models it doesn't know.
	 */
	public void addMissingReason(BiFunction<EDocument, ServerFeature, String> reason) {
		missingReasons.add(Objects.requireNonNull(reason, "reason"));
	}

	/** Removes what {@link #addMissingReason} added. */
	public void removeMissingReason(BiFunction<EDocument, ServerFeature, String> reason) {
		missingReasons.remove(reason);
	}

	/**
	 * Moves the open shared model to another branch: its objects show that
	 * branch's model, and Undo starts afresh. Listeners hear
	 * {@link DocumentListener#branchChanged}.
	 * <p>
	 * An engine that keeps a local copy of each branch, as Vellum's does, saves
	 * the model, once its save participants agree, and leaves its uncommitted
	 * changes on the branch they were made on. Other objects then show the
	 * model, so listeners hear {@link DocumentListener#opened} first. On other
	 * engines, such as CDO's, it is refused while there are uncommitted
	 * changes: commit or roll back first.
	 *
	 * @param branch a path from {@code getBranches().getBranches(...)}
	 * @return an error with code 202 if the branch still has an older version of
	 *         the application's model, which has to be upgraded on the server
	 */
	public Diagnostic switchBranch(String branch) {
		EDocumentBranches branches = getBranches();
		if (branches == null) {
			return error(whyMissing(ServerFeature.BRANCHES));
		}
		if (!canSwitchBranch()) {
			return error(whyCantSwitchBranch());
		}
		if (branch.equals(branches.getBranch())) {
			return Diagnostic.OK_INSTANCE;
		}
		Diagnostic saved = isDirty() ? save() : Diagnostic.OK_INSTANCE;
		if (saved.getSeverity() >= Diagnostic.ERROR) {
			return saved;
		}
		EObject shown = getRoot();
		try {
			bindery(domain, () -> {
				branches.switchTo(branch, null);
				return null;
			});
		} catch (EDocumentException e) {
			if (e.getError() == EDocumentError.UPGRADE_NEEDED || e.getError() == EDocumentError.CHANGES_NOT_CARRIED) {
				// A warning elsewhere, which the user agrees to; here nobody was asked, so it isn't a cancellation.
				return new BasicDiagnostic(Diagnostic.ERROR, e.getDiagnostic().getSource(), e.getDiagnostic().getCode(),
						NLS.bind(Messages.ModelDocument_branchNotShown, new Object[] { getDisplayName(), branch,
								e.getDiagnostic().getMessage() }),
						new Object[] { e.getDiagnostic() });
			}
			return failure(e);
		}
		if (shown != null && shown == getRoot()) {
			contentsReplaced(shown);
		} else {
			rootReplaced(shown);
		}
		updateConflicts();
		dismissLostLocks();
		fire(listener -> listener.branchChanged(this, branch));
		fireDirtyIfChanged();
		return saved;
	}

	/**
	 * After the model's objects took on other values, and may contain others,
	 * without saying so, as CDO's do on another branch: what follows the model
	 * by its changes starts afresh, and is ready when listeners look again.
	 */
	private void contentsReplaced(EObject root) {
		if (adapterFactory instanceof com.humanfactor.emf.vernacular.edit.PresentationAdapterFactory presentation) {
			presentation.forget(root);
		}
		if (derivedFeatureNotifier != null) {
			derivedFeatureNotifier.detach();
			derivedFeatureNotifier = followedDerivedFeatures().attach(domain.getResourceSet());
		}
		if (validation != null) {
			ValidationTracker tracker = validation.getTracker();
			tracker.untrack(validation.getScope());
			tracker.track(validation.getScope());
		}
	}

	/** The derived features that change notifications follow: those declared, and those the behavior computes. */
	private DerivedFeatures followedDerivedFeatures() {
		return behavior == null ? derivedFeatures : derivedFeatures.including(behavior);
	}

	/**
	 * After an action that may show the model with other objects: if it did,
	 * stops following those shown before, and has listeners show the new ones.
	 * What follows the model through its resource set has them already.
	 */
	private void rootReplaced(EObject before) {
		if (before == null || before == getRoot()) {
			return;
		}
		if (adapterFactory instanceof com.humanfactor.emf.vernacular.edit.PresentationAdapterFactory presentation) {
			presentation.forget(before);
		}
		if (validation != null) {
			validation.setEditingDomain(domain, validationScope());
		}
		fire(listener -> listener.opened(this));
	}

	/**
	 * Creates a branch under the open shared model's branch, or under the
	 * branch a past commit was made on, without moving the model to it.
	 * Uncommitted changes aren't in it.
	 *
	 * @param name the branch's name, without its parent's path
	 * @param from a commit of the {@linkplain #getHistory() history} to branch
	 *             from, or {@code null} for the branch as it is now
	 * @return {@link Diagnostic#OK} with the new branch's path as its only
	 *         data, or why it failed, such as EDOC-107 for a name already
	 *         taken
	 */
	public Diagnostic createBranch(String name, EDocumentCommit from) {
		EDocumentBranches branches = getBranches();
		if (branches == null) {
			return error(whyMissing(ServerFeature.BRANCHES));
		}
		if (name == null || name.isBlank() || name.contains("/")) {
			return error(Messages.ModelDocument_aBranchNameCantBeEmpty);
		}
		String path;
		try {
			path = branches.createBranch(name.strip(), from, null);
		} catch (EDocumentException e) {
			return failure(e);
		}
		return new BasicDiagnostic(Diagnostic.OK, DIAGNOSTIC_SOURCE, 0, NLS.bind(Messages.ModelDocument_createdBranch, path),
				new Object[] { path });
	}

	/**
	 * Merges another branch, as it is now, into the open shared model's
	 * uncommitted changes, to commit or roll back. Objects both branches
	 * changed keep this branch's values and are in conflict
	 * ({@link #hasConflicts()}) until resolved, committed or rolled back.
	 * <p>
	 * An engine that keeps a local copy of each branch merges as its Update
	 * does: it saves the model, once its save participants agree, and on
	 * conflicts merges nothing and fails with EDOC-702; resolving them merges.
	 * Such a merge can't be rolled back, and has to be committed even if it
	 * changed nothing, so that the next one brings only what is newer.
	 */
	public Diagnostic mergeBranch(String branch) {
		EDocumentBranches branches = getBranches();
		if (branches == null) {
			return error(whyMissing(ServerFeature.BRANCHES));
		}
		if (isReadOnly()) {
			return error(whyCantMergeBranch());
		}
		if (branch.equals(branches.getBranch())) {
			return error(Messages.ModelDocument_aBranchCantBeMergedInto);
		}
		if (branches.isKeptPerBranch()) {
			Diagnostic saved = isDirty() ? save() : Diagnostic.OK_INSTANCE;
			if (saved.getSeverity() >= Diagnostic.ERROR) {
				return saved;
			}
			Diagnostic merged = bringIn(open -> open.getBranches().merge(branch, null));
			return merged.getSeverity() >= Diagnostic.ERROR ? merged : saved;
		}
		try {
			bindery(domain, () -> {
				branches.merge(branch, null);
				return null;
			});
		} catch (EDocumentException e) {
			return failure(e);
		}
		updateConflicts();
		fireDirtyIfChanged();
		return Diagnostic.OK_INSTANCE;
	}

	/**
	 * A new document set up as this one, with no model open: the same root
	 * class, item providers, deletion rules, domains, engines, options,
	 * derived features, behavior, interaction, value editors and shared event executor. Its
	 * validation and label layers are its own: enable or add them again if it
	 * should have them.
	 */
	public ModelDocument newDocument() {
		ModelDocument copy = new ModelDocument(rootClass, adapterFactory, deletionRules);
		copy.setDomains(domains);
		copy.engines = engines;
		copy.options.putAll(options);
		copy.derivedFeatures = derivedFeatures;
		copy.behavior = behavior;
		copy.interaction = interaction;
		copy.valueEditors = valueEditors;
		copy.sharedEvents = sharedEvents;
		VernacularCommands commands = VernacularCommands.of(copy.domain);
		if (commands != null) {
			commands.setInteraction(interaction);
			commands.setValueEditors(valueEditors);
		}
		return copy;
	}

	/**
	 * Opens, in this document, the model of {@code present} as {@code commit}
	 * left it, read-only (ON-06). Its objects are other objects than the
	 * present model's: {@link #getCounterpart} finds one's counterpart. The
	 * model that was open in this document is closed; close this one when it
	 * is no longer shown.
	 *
	 * @param present a document with a shared model open, such as the one
	 *                this document is {@linkplain #newDocument() set up} as
	 * @param commit  one of {@code present.getHistory().getCommits(...)}
	 */
	public Diagnostic openPast(ModelDocument present, EDocumentCommit commit) {
		Objects.requireNonNull(present, "present");
		Objects.requireNonNull(commit, "commit");
		EDocumentHistory history = present.getHistory();
		if (history == null) {
			return error(present.whyMissing(ServerFeature.HISTORY));
		}
		EDocument opened;
		try {
			opened = bindery(null, () -> history.open(commit, actionOptions(), null));
		} catch (EDocumentException e) {
			return failure(e);
		}
		EObject root = opened.getRoot();
		if (root == null || !rootClass.isInstance(root)) {
			
			closeQuietly(opened);
			return error(root == null ? NLS.bind(Messages.ModelDocument_noPastRoot, opened.getDisplayName(),
					rootClass.getName()) : NLS.bind(Messages.ModelDocument_wrongPastRoot,
					new Object[] { opened.getDisplayName(), DisplayNames.name(root.eClass()), DisplayNames.name(rootClass) }));
		}
		replace(opened, present, commit);
		return Diagnostic.OK_INSTANCE;
	}

	/** The commit whose model this document shows, or {@code null} if it shows a model as it is now. */
	public EDocumentCommit getCommit() {
		return commit;
	}

	/** The document whose model this one shows as a past commit left it, or {@code null}. */
	public ModelDocument getPresent() {
		return present;
	}

	/**
	 * The object of {@code other}'s model with the same identity as
	 * {@code object} of this document's: the same object as a past commit
	 * left it, or as it is now. {@code null} if it has none there, such as an
	 * object added since, or deleted.
	 *
	 * @param other this document, or one showing the same shared model at
	 *              another commit
	 */
	public EObject getCounterpart(EObject object, ModelDocument other) {
		EDocumentHistory history = getHistory();
		if (history == null || other == null || other.edocument == null || object == null) {
			return null;
		}
		return history.getCounterpart(object, other.edocument);
	}

	/** The options for one Bindery action: the caller's, and this document's item providers and domains. */
	private Map<String, Object> actionOptions() {
		Map<String, Object> result = new HashMap<>(options);
		if (sharedEvents instanceof EDocumentChangeThread) {
			result.putIfAbsent(EDocument.OPTION_CHANGE_THREAD, sharedEvents);
		}
		result.put(EDocument.OPTION_ADAPTER_FACTORY_PROVIDER, (AdapterFactoryProvider) () -> adapterFactory);
		result.put(EDocument.OPTION_EDITING_DOMAIN_FACTORY, new EDocumentEditingDomainFactory() {
			@Override
			public EDocumentCommandStack createCommandStack(EDocumentStackOperation operation) {
				return domains.createCommandStack(operation);
			}

			@Override
			public AdapterFactoryEditingDomain createEditingDomain(Parts parts) {
				AdapterFactoryEditingDomain created = newDomain(parts.commandStack(), parts.resourceSet(),
						parts.readOnly());
				List<Runnable> allowed = binderyActions.peek();
				if (allowed != null) {
					allowed.add(domains.allowChanges(created));
				}
				return created;
			}
		});
		return result;
	}

	/**
	 * A domain on a command stack and resource set, which the domain creates if
	 * {@code null}, that keeps Bindery's read-only rule (SPI-06).
	 */
	private AdapterFactoryEditingDomain newDomain(EDocumentCommandStack commandStack, ResourceSet resourceSet,
			Predicate<Resource> readOnly) {
		AdapterFactoryEditingDomain created = domains.createDomain(adapterFactory, commandStack, resourceSet,
				deletionRules, readOnly);
		register(created.getResourceSet(), rootClass.getEPackage());
		ModelAccess access = domains.createAccess(created);
		if (access != null) {
			ModelAccess.install(created, access);
		}
		VernacularCommands commands = VernacularCommands.of(created);
		if (interaction != null && commands != null) {
			commands.setInteraction(interaction);
		}
		if (valueEditors != null && commands != null) {
			commands.setValueEditors(valueEditors);
		}
		if (commands != null && options != null) {
			commands.setKeyPolicies(new EDocumentKeyPolicies(null, EDocumentKeyPolicies.codeFrom(options)),
					this::validationScope);
		}
		return created;
	}

	/** Puts a Bindery document, or none, in place of the open one, which is closed without saving. */
	private void replace(EDocument next) {
		replace(next, null, null);
	}

	/**
	 * Puts a Bindery document, or none, in place of the open one; for a past
	 * commit's model, with the document of the model now and the commit.
	 */
	private void replace(EDocument next, ModelDocument nextPresent, EDocumentCommit nextCommit) {
		present = next == null ? null : nextPresent;
		commit = next == null ? null : nextCommit;
		EDocument previous = edocument;
		if (previous != null) {
			if (adapterFactory instanceof com.humanfactor.emf.vernacular.edit.PresentationAdapterFactory presentation) {
				// While the previous model's objects can still be read.
				presentation.forget(previous.getEditingDomain().getResourceSet());
			}
			previous.getCommandStack().removeSaveNeededListener(saveNeededListener);
			previous.getCommandStack().removeExecutionListener(reactionsEnding);
			previous.getCommandStack().removeExecutionListener(batching);
			previous.getCommandStack().removeExecutionListener(reactionsStarting);
			previous.removeListener(incoming);
			previous.getCommandStack().removeCommandStackListener(conflictWatch);
		}
		conflicts = false;
		lostLocks = List.of();
		if (derivedFeatureNotifier != null) {
			derivedFeatureNotifier.detach();
			derivedFeatureNotifier = null;
		}
		edocument = next;
		domain = next == null ? newDomain(domains.createCommandStack(EDocumentStackOperation.NONE), null, resource -> false)
				: next.getEditingDomain();
		batches = next == null ? null : ChangeBatches.install(domain.getResourceSet());
		DerivedFeatures watched = followedDerivedFeatures();
		if (next != null && ModelPackages.of(rootClass.getEPackage()).stream().anyMatch(watched::declaresAny)) {
			derivedFeatureNotifier = watched.attach(domain.getResourceSet());
		}
		if (validation != null) {
			validation.getValidator().setKeyPolicies(VernacularCommands.keyPoliciesOf(domain));
			validation.setEditingDomain(domain, validationScope());
		}
		attachReactions();
		try {
			if (next != null) {
				next.getCommandStack().addSaveNeededListener(saveNeededListener);
				// Around the batching, so the changes reactions make and undo are in the command's batch.
				next.getCommandStack().addExecutionListener(reactionsEnding);
				next.getCommandStack().addExecutionListener(batching);
				next.getCommandStack().addExecutionListener(reactionsStarting);
				if (next.getConflicts() != null) {
					next.addListener(incoming);
					next.getCommandStack().addCommandStackListener(conflictWatch);
				}
				VernacularCommands commands = VernacularCommands.of(domain);
				if (next.getLocks() != null && commands != null) {
					commands.addGuard(object -> lockedByOthers(next, object));
				}
				// So views, forms and the guard find the domain from an object, whatever made its resource set.
				ResourceSet resources = domain.getResourceSet();
				if (!(resources instanceof IEditingDomainProvider) && EcoreUtil.getExistingAdapter(resources,
						IEditingDomainProvider.class) == null) {
					resources.eAdapters().add(new AdapterFactoryEditingDomain.EditingDomainProvider(domain));
				}
				fire(listener -> listener.opened(this));
			} else {
				fire(listener -> listener.closed(this));
			}
		} finally {
			// After views let go of its objects, since those of a closed CDO model can't be read.
			if (previous != null) {
				closeQuietly(previous);
			}
		}
		fireDirtyIfChanged();
	}

	/** A Bindery action, which may change the model outside commands. */
	@FunctionalInterface
	private interface BinderyAction<T> {
		T run() throws EDocumentException;
	}

	/**
	 * Runs a Bindery action with changes allowed in {@code existing}, if not
	 * {@code null}, and in each domain it makes.
	 */
	private <T> T bindery(AdapterFactoryEditingDomain existing, BinderyAction<T> action) throws EDocumentException {
		Runnable existingAllowed = existing == null ? null : domains.allowChanges(existing);
		List<Runnable> allowed = new ArrayList<>();
		binderyActions.push(allowed);
		try {
			return action.run();
		} finally {
			binderyActions.pop();
			for (int i = allowed.size() - 1; i >= 0; i--) {
				allowed.get(i).run();
			}
			if (existingAllowed != null) {
				existingAllowed.run();
			}
		}
	}

	private void closeQuietly(EDocument document) {
		try {
			bindery(document.getEditingDomain(), () -> {
				document.close(UnsavedChanges.DISCARD, actionOptions(), null);
				return null;
			});
		} catch (EDocumentException | RuntimeException e) {
			// Discarding writes nothing; the model is unloaded either way.
		}
	}

	private void fireDirtyIfChanged() {
		boolean dirty = isDirty();
		if (dirty != lastDirty) {
			lastDirty = dirty;
			fire(listener -> listener.dirtyChanged(this, dirty));
		}
	}

	private void fire(Consumer<DocumentListener> event) {
		listeners.forEach(event);
	}

	/**
	 * A failed Bindery action as a diagnostic: its error, or, when a warning's
	 * answer cancelled the action, a {@link Diagnostic#CANCEL} diagnostic with
	 * the warning as its data and only child.
	 */
	private static Diagnostic failure(EDocumentException e) {
		EDocumentDiagnostic diagnostic = e.getDiagnostic();
		if (diagnostic.getSeverity() >= Diagnostic.ERROR) {
			return diagnostic;
		}
		BasicDiagnostic cancelled = new BasicDiagnostic(Diagnostic.CANCEL, diagnostic.getSource(),
				diagnostic.getCode(), diagnostic.getMessage(), new Object[] { diagnostic });
		cancelled.add(diagnostic);
		return cancelled;
	}

	/** Why a shared model can't be opened with this document's domains. */
	private static Diagnostic unshareable(EDocument shared) {
		return error(NLS.bind(Messages.ModelDocument_wrongDomains, shared.getDisplayName()));
	}

	private static Diagnostic error(String message) {
		return new BasicDiagnostic(Diagnostic.ERROR, DIAGNOSTIC_SOURCE, 0, message, null);
	}
}

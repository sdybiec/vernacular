/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */

/**
 * A Vernacular document: a Bindery document with the application's customizations, as the desktop's
 * ModelDocument is. Every change goes through the document's command stack, so it can be undone, and
 * the model is validated again after each one.
 */

import { type EAttribute, EClass, type EObject, type EReference, type EStructuralFeature } from "@emf-sapwood/core";
import { AddCommand, CompoundCommand, DeleteCommand, RemoveCommand, SetCommand, UNSET_VALUE, type Command } from "@emf-sapwood/edit";
import type {
  EDocument, EDocumentBranches, EDocumentCommit, EDocumentEngine, EDocumentEngines, EDocumentHistory, EDocumentKeyDifference, EDocumentKeySettingsProvider,
  EDocumentListener, EDocumentObjectState, EDocumentOptions, UnsavedChanges,
} from "@humanfactor/bindery-web";
import { EDocumentKeyPolicies } from "@humanfactor/bindery-web";

import { arrangeAgain } from "./arrangement.ts";
import { Interaction, type ObjectAction } from "./actions.ts";
import { Behavior, isAssignable, setValue, storedIn } from "./behavior.ts";
import { cellTarget, TableColumns, type Column } from "./columns.ts";
import type { Fix } from "./fixes.ts";
import { Finder, FindQuery, type FindResult } from "./find.ts";
import { compareWithPast, type ChangedObject } from "./history.ts";
import { Initialization, NewObjectForm } from "./initialization.ts";
import { Diagrams } from "./diagrams.ts";
import { FieldLayout, Layouts, ObjectForm, Page, Section, type Field } from "./layouts.ts";
import { Navigator, type TreeNode } from "./navigator.ts";
import { OperationArguments } from "./operations.ts";
import { ChangeCommand, changeRefusal, Clipboard, type EditingContext, type PastePlan } from "./clipboard.ts";
import { DeletionPlan, DeletionRules, deletionLabel, safeDeleteCommand, selectionLabel } from "./deletion.ts";
import { dropChoices, planDrop, type DropChoice, type DropOptions, type DropPlan } from "./drag-and-drop.ts";
import { isEObject } from "./path.ts";
import type { EditGuard } from "./policies.ts";
import { onVernacularFilesChange } from "./file.ts";
import { Preferences } from "./preferences.ts";
import { Presentation } from "./presentation.ts";
import { Reactions } from "./reactions.ts";
import type { Exporter, Importer, ImportSource } from "./transfer.ts";
import { ProblemTracker, Validator, type Problem } from "./validation.ts";
import { isComputed, resolveFeatureMaps } from "./feature-maps.ts";
import { packagesAround, withSubclasses } from "./packages.ts";
import { msg } from "./texts.ts";

/** What an application customizes. Each defaults to what annotations and the model file give. */
export interface Customizations {
  readonly presentation?: Presentation;
  readonly columns?: TableColumns;
  readonly layouts?: Layouts;
  readonly interaction?: Interaction;
  readonly validator?: Validator;
  /**
   * Derived values, operations, reactions and conversions, installed before the document opens, so its objects
   * compute them. Its operations are added to the interaction's actions.
   */
  readonly behavior?: Behavior;
  /** Initializers that prepare, check and relate new objects. */
  readonly initialization?: Initialization;
  /** Searches the document, with the application's search providers. */
  readonly finder?: Finder;
  /** Importers File > Import lists; more can be added to the document. */
  readonly importers?: readonly Importer[];
  /** Exporters File > Export lists; more can be added to the document. */
  readonly exporters?: readonly Exporter[];
  /** The diagrams objects can be opened as. */
  readonly diagrams?: Diagrams;
  /** What happens to objects that refer to deleted ones; as the model's `onDelete` annotations say, if not given. */
  readonly deletionRules?: DeletionRules;
  /**
   * Makes business keys stricter than the model says, for validation, forms, wizards and the engine: a reference's
   * settings, or null to leave it as it is.
   */
  readonly keySettings?: EDocumentKeySettingsProvider;
}

/** A kind of object that can be made in an object: of a concrete class, held by one of its containment references. */
export interface NewChild {
  readonly reference: EReference;
  readonly eClass: EClass;
  /** The class's name, and the reference's when the class can be held by more than one. */
  readonly label: string;
}

/**
 * What changed: the model, through a command, undo or redo, or its computed values when the day changed; the problems; the document's saved state; a
 * preference, which labels, decorators and conditions may read; or `settings`, when Vernacular model files were
 * loaded again or removed, so anything may look different. For a document kept on a server: `incoming`, when
 * Update, Sync or resolving conflicts brought other users' changes in (with one `model` after it); `server`, when
 * the server announced a version the document isn't based on, or it caught up; and `states`, when objects' states
 * (new, changed, conflict) changed other than by an edit; and `root`, when the document shows other objects, with a new
 * root, because it moved to another branch or was saved as another project: objects of the old model mean nothing to it.
 */
export type DocumentChange = "model" | "problems" | "dirty" | "saved" | "closed" | "preferences" | "incoming" | "server"
  | "states" | "settings" | "root";

/** How to settle a conflict: keep this user's change, or the other user's. */
export type Resolution = "KEEP_MINE" | "KEEP_THEIRS";

/**
 * A feature both users changed: the value this user's copy has (`mine`) and the one the server's versions give it
 * (`theirs`). A many-valued feature's values are arrays; an object this copy doesn't have is `undefined`.
 */
export interface ConflictFeature {
  readonly feature: EStructuralFeature;
  readonly mine: unknown;
  readonly theirs: unknown;
}

/**
 * An object the last Update or Sync conflicted over: whether another user deleted it, so only theirs can be kept, the
 * objects decided together with it, and the features both users changed, with mine and theirs.
 */
export interface Conflict {
  readonly element: EObject;
  readonly deleted: boolean;
  readonly linked: readonly EObject[];
  readonly features: readonly ConflictFeature[];
}

/**
 * What to do with objects that share a business key: keep all of them, mine or theirs, or combine them: theirs, or the
 * first if all are mine, gets what only the others have, and the others are deleted.
 */
export type KeyResolution = "KEEP_ALL" | "KEEP_MINE" | "KEEP_THEIRS" | "COMBINE";

/**
 * A value in which objects to combine differ: its feature, the key for an entry of a map, the objects to choose from, the
 * one kept first, and whether the kept one's can't be changed, so there is nothing to choose.
 */
export type KeyDifference = EDocumentKeyDifference;

/** For each value in which objects to combine differ, the object whose value to take. */
export type KeyValues = ReadonlyMap<KeyDifference, EObject>;

/**
 * Objects that have the same business key because of this user's changes, which the user has to decide before the next
 * Commit.
 */
export interface KeyConflict {
  /** The reference whose objects are compared. */
  readonly reference: EReference;
  /** The object whose list they are in, or null when the whole document is compared. */
  readonly owner: EObject | null;
  readonly keys: readonly EAttribute[];
  /** The first object's value of each key, null for one that is unset. */
  readonly values: readonly unknown[];
  /** The objects this user's changes added, or gave this key; at least one. */
  readonly mine: readonly EObject[];
  /** The objects committed with this key; empty when all of them are mine. */
  readonly theirs: readonly EObject[];
  /** Whether the key policy never lets them be committed, so keeping all settles nothing. */
  readonly rejected: boolean;
}

/**
 * What a document kept on a server offers, as Bindery's browser Vellum engine gives it (05-browser.md, Vellum
 * engine): a local copy that Save keeps, with Commit, Update and Sync reaching the server.
 */
export interface OfflineEDocument {
  /** Whether the project is on the server, and not only in the local workspace. */
  readonly isShared: boolean;
  /** Whether the server has a version the document isn't based on. */
  readonly isOutOfDate: boolean;
  /** How many objects the last Update or Sync conflicted over, until they're resolved. */
  readonly conflictCount: number;
  /** Whether there are saved changes, or a merge, that the server hasn't received. */
  hasPending?(): Promise<boolean>;
  commit(message: string): Promise<void>;
  update(): Promise<void>;
  sync(message: string): Promise<void>;
  share(options?: EDocumentOptions): Promise<void>;
  conflicts(): Promise<readonly Conflict[]>;
  resolve(choices: Resolution | ReadonlyMap<EObject, Resolution>): Promise<void>;
  /** The objects that share a business key, once Commit, Update or Sync found some; an engine may not look for them. */
  keyConflicts?(): readonly KeyConflict[];
  /** What the objects of a duplicate differ in when they are combined. */
  keyDifferences?(conflict: KeyConflict): readonly KeyDifference[];
  resolveKeys?(choices: ReadonlyMap<KeyConflict, KeyResolution>, values?: ReadonlyMap<KeyConflict, KeyValues>): void;
}

/** An engine that checks a model out of a server into a local copy, replacing any copy already there. */
export interface CheckoutEngine extends EDocumentEngine {
  checkout(uri: string, options?: EDocumentOptions): Promise<EDocument>;
}

/** Whether a Bindery document is kept on a server, with Commit, Update and Sync. */
export function isOfflineDocument(document: EDocument): document is EDocument & OfflineEDocument {
  const offline = document as Partial<OfflineEDocument>;
  return typeof offline.commit === "function" && typeof offline.update === "function"
    && typeof offline.sync === "function" && typeof offline.resolve === "function";
}

export class VernacularDocument {
  readonly document: EDocument;
  readonly presentation: Presentation;
  readonly columns: TableColumns;
  readonly layouts: Layouts;
  readonly initialization: Initialization;
  readonly interaction: Interaction;
  readonly problems: ProblemTracker;
  /** Searches the document; add search providers to it. */
  readonly finder: Finder;
  /** The diagrams objects can be opened as. */
  readonly diagrams: Diagrams;
  /** What happens to objects that refer to deleted ones. */
  readonly deletionRules: DeletionRules;
  /** The business keys that validation, forms and wizards check. */
  readonly keyPolicies: EDocumentKeyPolicies;
  readonly #importers: Importer[];
  readonly #exporters: Exporter[];
  readonly navigator: Navigator;
  /** The behavior the document was given, or null. */
  readonly behavior: Behavior | null;
  /** What installing the behavior said has no effect, such as a derived value of a class with generated code. */
  readonly behaviorProblems: readonly string[];
  /** The copies Copy and Cut keep for Paste, and their text for other documents. */
  readonly clipboard = new Clipboard();
  /** For a past version, the commit whose model it shows; null for the document as it is now. */
  readonly asOf: EDocumentCommit | null;
  /** The document of the model now: this one, or for a past version the one it was opened from. */
  readonly present: VernacularDocument;
  readonly #customizations: Customizations;
  readonly #guards: EditGuard[] = [];
  readonly #listeners = new Set<(change: DocumentChange) => void>();
  readonly #bindery: EDocumentListener;
  readonly #stackListener: () => void;
  readonly #stopPreferences: () => void;
  readonly #stopFiles: () => void;
  #reactions: Reactions | null;
  /** The command stack listened to, which changes with the root. */
  #stack: EDocument["commandStack"];
  /** The branch whose merge began last, for as long as its conflicts are what is to be resolved. */
  #merging: string | null = null;
  /** The validation under way, or null. */
  #validation: Promise<unknown> | null = null;
  /** Whether the model has changed since that began, so it must begin again. */
  #outdated = false;
  #closed = false;
  #incoming = false;

  private constructor(document: EDocument, customizations: Customizations, behaviorProblems: readonly string[],
    past: { readonly present: VernacularDocument; readonly commit: EDocumentCommit } | null = null) {
    this.document = document;
    resolveFeatureMaps(document.editingDomain.resourceSet, document.root);
    this.asOf = past?.commit ?? null;
    this.present = past?.present ?? this;
    this.#customizations = customizations;
    this.behavior = customizations.behavior ?? null;
    this.behaviorProblems = behaviorProblems;
    this.presentation = customizations.presentation ?? Presentation.fromAnnotations();
    this.columns = customizations.columns ?? TableColumns.fromAnnotations();
    this.layouts = customizations.layouts ?? Layouts.fromAnnotations(this.presentation);
    this.initialization = customizations.initialization ?? Initialization.create();
    this.interaction = customizations.interaction ?? Interaction.fromAnnotations();
    this.finder = customizations.finder ?? new Finder();
    this.diagrams = customizations.diagrams ?? Diagrams.fromAnnotations();
    this.deletionRules = customizations.deletionRules ?? DeletionRules.fromAnnotations();
    this.#importers = [...customizations.importers ?? []];
    this.#exporters = [...customizations.exporters ?? []];
    const behavior = this.behavior;
    if (behavior !== null) {
      const ids = new Set(this.interaction.codeActions.map((action) => action.id));
      for (const action of behavior.getActions()) {
        if (!ids.has(action.id)) {
          this.interaction.action(action);
        }
      }
    }
    this.#reactions = behavior !== null && behavior.hasReactions()
      ? Reactions.attach(document.editingDomain, behavior)
      : null;
    const validator = customizations.validator ?? new Validator({ presentation: this.presentation });
    this.keyPolicies = customizations.keySettings === undefined ? validator.keyPolicies
      : new EDocumentKeyPolicies({ code: customizations.keySettings });
    this.problems = new ProblemTracker(validator, this.keyPolicies);
    this.navigator = new Navigator(this.presentation);
    this.#bindery = {
      dirtyChanged: () => this.#fire("dirty"),
      saved: () => {
        this.#follow();
        this.#fire("saved");
      },
      closed: () => this.#fire("closed"),
      serverChanged: () => this.#fire("server"),
      statesChanged: () => this.#fire("states"),
    };
    document.addListener(this.#bindery);
    this.#stackListener = () => {
      if (this.#incoming) {
        return; // the changes come in as one batch, told once they're all in
      }
      this.#fire("model");
      void this.validate();
    };
    this.#stack = document.commandStack;
    this.#stack.addCommandStackListener(this.#stackListener);
    this.#stopFiles = onVernacularFilesChange(() => {
      this.#fire("settings");
      void this.validate();
    });
    this.#stopPreferences = Preferences.default.listen(() => {
      this.#fire("preferences");
      void this.validate();
    });
  }

  /** If the document shows another model since it was last saved, follows that one, and says so. */
  #follow(): void {
    const { commandStack, editingDomain } = this.document;
    if (commandStack === this.#stack) {
      return;
    }
    this.#stack.removeCommandStackListener(this.#stackListener);
    this.#stack = commandStack;
    commandStack.addCommandStackListener(this.#stackListener);
    resolveFeatureMaps(editingDomain.resourceSet, this.root);
    if (this.#reactions !== null) {
      this.#reactions.detach();
      this.#reactions = Reactions.attach(editingDomain, this.behavior!);
    }
    this.problems.clear();
    this.clipboard.leaveModel(() => packagesAround([this.root.eClass()]));
    this.#merging = null;
    this.#fire("root");
    void this.validate();
  }

  /** Opens the document at `uri` through the engine that serves it, and validates it. */
  static async open(engines: EDocumentEngines, uri: string, customizations: Customizations = {},
    options?: EDocumentOptions): Promise<VernacularDocument> {
    const problems = installBehavior(customizations);
    return VernacularDocument.#ready(new VernacularDocument(await engines.open(uri, engineOptions(customizations, options)), customizations, problems));
  }

  /**
   * Stores `root` as a new document at `uri` and opens it. With a behavior, install it before making the root, so
   * its objects compute derived values.
   * @throws Error if the root or an object in it was made before the behavior that computes its derived values
   */
  static async create(engines: EDocumentEngines, uri: string, root: EObject, customizations: Customizations = {},
    options?: EDocumentOptions): Promise<VernacularDocument> {
    const problems = installBehavior(customizations);
    if (customizations.behavior !== undefined) {
      checkComputes(customizations.behavior, root);
    }
    return VernacularDocument.#ready(
      new VernacularDocument(await engines.create(uri, root, engineOptions(customizations, options)), customizations, problems));
  }

  /**
   * Checks the model at `uri` out of its server into a local copy, replacing any copy already there with its saved
   * changes, and opens it.
   * @throws EDocumentException EDOC-104 if no engine serves `uri`
   * @throws Error if its engine doesn't check models out
   */
  static async checkout(engines: EDocumentEngines, uri: string, customizations: Customizations = {},
    options?: EDocumentOptions): Promise<VernacularDocument> {
    const engine = engines.engineFor(uri) as Partial<CheckoutEngine>;
    if (typeof engine.checkout !== "function") {
      throw new Error(msg("document.cantBeCheckedOut", uri));
    }
    const problems = installBehavior(customizations);
    return VernacularDocument.#ready(
      new VernacularDocument(await engine.checkout(uri, engineOptions(customizations, options)), customizations, problems));
  }

  /**
   * Save On...: a copy of `from` stored at `uri`, through the engine for `uri`, such as a Vellum server's, which shares
   * it as a new project. `from` stays open as it was.
   */
  static async saveOn(engines: EDocumentEngines, from: VernacularDocument, uri: string, customizations: Customizations = {},
    options?: EDocumentOptions): Promise<VernacularDocument> {
    const problems = installBehavior(customizations);
    return VernacularDocument.#ready(
      new VernacularDocument(await engines.saveOn(from.document, uri, engineOptions(customizations, options)),
        customizations, problems));
  }

  static async #ready(document: VernacularDocument): Promise<VernacularDocument> {
    await document.validate();
    return document;
  }

  get uri(): string {
    return this.document.uri;
  }

  get displayName(): string {
    return this.document.displayName;
  }

  get root(): EObject {
    return this.document.root;
  }

  get isReadOnly(): boolean {
    return this.document.isReadOnly;
  }

  get isSaveNeeded(): boolean {
    return this.document.isSaveNeeded;
  }

  /** Listens for changes; returns a function that stops listening. */
  onChange(listener: (change: DocumentChange) => void): () => void {
    this.#listeners.add(listener);
    return () => this.#listeners.delete(listener);
  }

  /**
   * Runs a command on the document's command stack, with the reactions it sets off in the same undo step.
   * @throws Error if the document is read-only or the command can't run
   */
  execute(command: Command): void {
    if (this.isReadOnly) {
      command.dispose();
      throw new Error(msg("document.isReadOnly", this.displayName));
    }
    if (!command.canExecute()) {
      command.dispose();
      throw new Error(msg("document.cantBeMade", command.label || msg("document.theChange")));
    }
    this.document.editingDomain.execute(this.#reactions === null ? command : this.#reactions.wrap(command));
  }

  /**
   * What deleting objects would do, without changing anything: what goes, what is cleared, and what forbids it. Group
   * and partition nodes stand for their values.
   * @throws Error if a deletion rule is malformed
   */
  planDeletion(selection: Iterable<EObject | TreeNode>): DeletionPlan {
    const guard = (object: EObject) => this.isReadOnly ? "read-only" : this.refusal(object);
    return DeletionPlan.create(selection, this.deletionRules, this.document.editingDomain.resourceSet, guard);
  }

  /**
   * Carries out an allowed deletion plan as one undoable command, labelled "Delete".
   * @throws Error if the plan isn't allowed, or the document is read-only
   */
  delete(plan: DeletionPlan): void {
    this.execute(safeDeleteCommand(this.document.editingDomain, plan, deletionLabel(plan, this.presentation)));
  }

  /**
   * Adds a guard: objects it refuses can't be changed through the document's forms, tables, drops, pastes and
   * deletions, as the desktop's `VernacularCommands.addGuard` does.
   */
  addGuard(guard: EditGuard): void {
    this.#guards.push(guard);
    this.#fire("model");
  }

  removeGuard(guard: EditGuard): void {
    const index = this.#guards.indexOf(guard);
    if (index >= 0) {
      this.#guards.splice(index, 1);
      this.#fire("model");
    }
  }

  /** Why an object can't be changed now, from the first guard that refuses it, such as "locked by Bo"; or null. */
  refusal(object: EObject | null): string | null {
    if (object === null) {
      return null;
    }
    for (const guard of this.#guards) {
      const reason = guard(object);
      if (reason !== null) {
        return reason;
      }
    }
    return null;
  }

  get #editing(): EditingContext {
    return {
      domain: this.document.editingDomain,
      interaction: this.interaction,
      names: this.presentation,
      isReadOnly: this.isReadOnly,
      guardRefusal: (object) => this.refusal(object),
    };
  }

  /**
   * What dropping objects on an object, or a group or partition node, would do, without changing anything: the drop
   * policy's decision for the target's class, or else Vernacular's own.
   */
  planDrop(target: EObject | TreeNode, objects: readonly EObject[], options: DropOptions = {}): DropPlan {
    return planDrop(this.#editing, target, objects, options);
  }

  /** What can be done with objects at a target without dragging them, for a menu: each choice's plan goes to {@link drop}. */
  dropChoices(target: EObject | TreeNode, objects: readonly EObject[]): DropChoice[] {
    return dropChoices(this.#editing, target, objects);
  }

  /**
   * Carries out an allowed drop as one undoable command.
   * @returns the objects the drop moved, copied or linked: for a copy, the copies
   * @throws Error if the drop is refused
   */
  drop(plan: DropPlan): EObject[] {
    if (plan.command === null) {
      throw new Error(msg("document.cantDropHere", plan.reason ?? msg("document.theDropIsRefused")));
    }
    this.execute(plan.command);
    return plan.command.result.filter(isEObject);
  }

  /** Puts copies of objects on the clipboard, made by the copy policies, for Paste. */
  copy(objects: Iterable<EObject | TreeNode>): void {
    this.clipboard.copy(DeletionPlan.expand(objects), this.interaction, (feature) => this.presentation.isPassword(feature));
  }

  /**
   * Takes the system clipboard's text for Paste, such as another document's `clipboard.text`: objects of this
   * document's model replace the copies kept here. Text that isn't objects changes nothing.
   * @returns why its objects can't be pasted, as a phrase that completes "Can't paste: ", or null
   */
  receive(text: string): string | null {
    return this.clipboard.receive(text, () => packagesAround([this.root.eClass()]));
  }

  /**
   * Cuts what an allowed deletion plan deletes: copies of the selected objects go on the clipboard, and they are
   * deleted as one undoable command, labelled "Cut".
   * @throws Error if the plan isn't allowed, or the document is read-only
   */
  cut(plan: DeletionPlan): void {
    const command = safeDeleteCommand(this.document.editingDomain, plan, selectionLabel("Cut", plan.selected, this.presentation));
    // Copied first, since deleting clears references to what is deleted.
    const cut = new Clipboard();
    cut.copy(plan.selected, this.interaction, (feature) => this.presentation.isPassword(feature));
    this.execute(command);
    this.clipboard.take(cut);
  }

  /** Why nothing at all can be pasted into an object, or a group or partition node, now: it can't change; or null. */
  pasteTargetRefusal(target: EObject | TreeNode): string | null {
    return changeRefusal(this.#editing, isEObject(target) ? target : target.kind === "object" ? target.object : target.owner);
  }

  /** What pasting into an object, or a group or partition node, would do, without changing anything. */
  planPaste(target: EObject | TreeNode): PastePlan {
    return this.clipboard.plan(this.#editing, target);
  }

  /**
   * Pastes fresh copies of the clipboard's objects as one undoable command, followed by the paste policy's changes.
   * @returns the pasted copies
   * @throws Error if the paste isn't allowed
   */
  paste(target: EObject | TreeNode): EObject[] {
    const command = this.clipboard.command(this.#editing, this.planPaste(target));
    this.execute(command);
    return command.result.filter(isEObject);
  }

  /** Sets a feature's value, or unsets it for null, as an undoable command. */
  set(object: EObject, feature: EStructuralFeature, value: unknown): void {
    const unset = value === null || value === undefined;
    if (unset ? !storedIn(object, feature).some((each) => object.eIsSet(each)) : object.eIsSet(feature) && object.eGet(feature) === value) {
      return;
    }
    this.#requireChangeable(object);
    const command = this.#setCommand(object, feature, value);
    if (!command.canExecute()) {
      command.dispose();
      throw new Error(msg("document.cantBeChanged", this.presentation.nameOf(feature)));
    }
    this.execute(command);
  }

  /** @throws Error if a guard refuses changes to an object */
  #requireChangeable(object: EObject): void {
    const refusal = this.refusal(object);
    if (refusal !== null) {
      throw new Error(msg("document.is", this.presentation.labelText(object), refusal));
    }
  }

  /** The command that sets a feature's value, or unsets it for null. */
  #setCommand(object: EObject, feature: EStructuralFeature, value: unknown): Command {
    return isAssignable(object, feature)
      ? new ChangeCommand(this.document.editingDomain, msg("document.set"), () => true, () => {
        setValue(object, feature, value);
        return [object];
      })
      : new SetCommand(this.document.editingDomain, object, feature, value === null || value === undefined ? UNSET_VALUE : value);
  }

  /**
   * Applies one of a problem's quick fixes as one undoable command, labelled as the fix is.
   * @throws Error if the document is read-only, a guard refuses an object, or the model has changed so it can't be applied
   */
  fix(problem: Problem, fix: Fix): void {
    if (this.isReadOnly) {
      throw new Error(msg("document.isReadOnly", this.displayName));
    }
    const domain = this.document.editingDomain;
    const commands: Command[] = [];
    const command = () => new CompoundCommand(commands, fix.label, fix.label);
    const add = (object: EObject, make: () => Command) => {
      this.#requireChangeable(object);
      commands.push(make());
    };
    try {
      // The object is out of the model if it was deleted since the problem was found.
      if (problem.object.eResource() !== null) {
        fix.apply({
          set: (object, feature, value) => add(object, () => this.#setCommand(object, feature, value)),
          unset: (object, feature) => add(object, () => this.#setCommand(object, feature, null)),
          add: (owner, feature, value) => add(owner, () => new AddCommand(domain, owner, feature, [value])),
          remove: (owner, feature, value) => add(owner, () => new RemoveCommand(domain, owner, feature, [value])),
          delete: (object) => {
            const container = object.eContainer();
            if (container !== null) {
              this.#requireChangeable(container);
            }
            add(object, () => new DeleteCommand(domain, [object]));
          },
        });
      }
    } catch (e) {
      command().dispose();
      throw e;
    }
    const whole = command();
    if (commands.length === 0 || !whole.canExecute()) {
      whole.dispose();
      throw new Error(msg("document.cantBeApplied", fix.label));
    }
    this.execute(whole);
  }

  /** The actions offered for a selection. */
  actionsFor(objects: readonly EObject[]): ObjectAction[] {
    return this.interaction.actionsFor(objects);
  }

  /**
   * Runs an action on objects: its command, undoable under the action's undo label, or what it performs. An
   * operation's action with parameters takes their values, in parameter order (see {@link OperationArguments}).
   * @throws Error saying why it can't run, or if it needs arguments and none are given
   */
  run(action: ObjectAction, objects: readonly EObject[], args?: readonly unknown[]): void {
    const reason = action.whyDisabled(objects);
    if (reason !== null) {
      throw new Error(reason);
    }
    if (!action.changesModel) {
      action.perform(this.document.editingDomain, objects);
      return;
    }
    const command = action.createCommand(this.document.editingDomain, objects, this.presentation, args);
    if (command === null) {
      throw new Error(msg("document.nothingToDo"));
    }
    this.execute(command);
  }

  /**
   * The kinds of object that can be made in an object, as the desktop's New Child menu lists them: for each
   * containment reference that can take another value, its type and its subclasses, leaving out abstract classes and
   * interfaces. None in a read-only document.
   */
  newChildren(parent: EObject): NewChild[] {
    if (this.isReadOnly) {
      return [];
    }
    const found: { reference: EReference; eClass: EClass }[] = [];
    for (const reference of parent.eClass().eAllContainments) {
      const type = reference.eReferenceType;
      if (type === null || isComputed(reference) || !reference.changeable
        || (!reference.many && parent.eGet(reference) !== null)
        || (reference.many && reference.upperBound > 0
          && (parent.eGet(reference) as { size: number }).size >= reference.upperBound)) {
        continue;
      }
      const classes = withSubclasses(type).filter((each) => !each.abstract && !each.interface);
      for (const eClass of classes) {
        found.push({ reference, eClass });
      }
    }
    return found.map(({ reference, eClass }) => ({
      reference,
      eClass,
      label: found.filter((each) => each.eClass === eClass).length > 1
        ? `${this.presentation.nameOf(eClass)} (${this.presentation.groupName(parent.eClass(), reference) ?? this.presentation.nameOf(reference)})`
        : this.presentation.nameOf(eClass),
    }));
  }

  /**
   * A new object of a kind {@link newChildren} offers, with its initial values and its initializer's preparation,
   * for a wizard to fill in before {@link finish} adds it. Its pages are the class's wizard pages, else pages by
   * category; none means it needs no wizard.
   */
  newObject(parent: EObject, child: NewChild): NewObjectForm {
    return new NewObjectForm(parent, child.reference, child.eClass, this.document.editingDomain, {
      layouts: this.layouts,
      presentation: this.presentation,
      initialization: this.initialization,
      keyPolicies: this.keyPolicies,
    });
  }

  /**
   * Adds a new object filled in on its form, with its initializer's related changes, as one undoable command.
   * @throws Error naming the form's first problem, or why the command can't run
   */
  finish(form: NewObjectForm): EObject {
    this.execute(form.command());
    return form.object;
  }

  /**
   * Makes and adds a new object without a wizard: its initial values and its initializer, in one undoable command.
   * @throws Error when its initializer finds a problem, or a required value is missing from a page it would show
   */
  addNew(parent: EObject, child: NewChild): EObject {
    return this.finish(this.newObject(parent, child));
  }


  /** The arguments to ask for before running an operation's action on an object. */
  argumentsFor(action: ObjectAction, object: EObject): OperationArguments {
    if (action.operation === null) {
      throw new Error(`${action.id} runs no operation`);
    }
    return new OperationArguments(object, action.operation, this.presentation);
  }

  /** Finds objects in the document, or only in `scope` and what it holds. */
  find(query: FindQuery | string, scope: EObject = this.root): FindResult {
    return this.finder.find(scope, typeof query === "string" ? FindQuery.text(query) : query, this.presentation);
  }

  /** Adds an importer, which File > Import lists. */
  addImporter(importer: Importer): void {
    this.#importers.push(importer);
  }

  removeImporter(importer: Importer): void {
    remove(this.#importers, importer);
  }

  /** The importers, in the order they were added. */
  get importers(): readonly Importer[] {
    return [...this.#importers];
  }

  /** Adds an exporter, which File > Export lists. */
  addExporter(exporter: Exporter): void {
    this.#exporters.push(exporter);
  }

  removeExporter(exporter: Exporter): void {
    remove(this.#exporters, exporter);
  }

  /** The exporters, in the order they were added. */
  get exporters(): readonly Exporter[] {
    return [...this.#exporters];
  }

  /**
   * Imports a file into the model with an importer, as one command labeled "Import from" the file,
   * so one Undo reverses it.
   * @throws Error saying why the file couldn't be imported
   */
  async importFrom(importer: Importer, source: ImportSource): Promise<void> {
    if (this.isReadOnly) {
      throw new Error(msg("document.isReadOnly", this.displayName));
    }
    let command: Command | null;
    try {
      command = await importer.read(this, source);
    } catch (e) {
      throw new Error(msg("document.couldNotBeImported", source.name, e instanceof Error ? e.message : String(e)));
    }
    if (command === null) {
      throw new Error(msg("document.hasNothingToImport", source.name));
    }
    this.execute(new CompoundCommand([command], msg("document.importFrom", source.name), importer.name));
  }

  /**
   * What an exporter writes for the model, as a file's contents.
   * @throws Error saying why it couldn't be written
   */
  async exportWith(exporter: Exporter): Promise<Blob> {
    let written: string | Blob;
    try {
      written = await exporter.write(this);
    } catch (e) {
      throw new Error(msg("document.couldNotBeWritten", exporter.name, e instanceof Error ? e.message : String(e)));
    }
    return typeof written === "string"
      ? new Blob([written], { type: exporter.mediaType ?? "text/plain;charset=utf-8" })
      : written;
  }

  /** A form for an object, whose changes are commands on this document. */
  form(object: EObject): ObjectForm {
    return ObjectForm.of(object, this.layouts, {
      presentation: this.presentation,
      set: (owner, feature, value) => this.set(owner, feature, value),
      changeable: () => !this.isReadOnly,
      guard: (object) => this.refusal(object),
      keyPolicies: this.keyPolicies,
    });
  }

  /**
   * The field a table cell edits: its column's feature on the object the row reaches, laid out as that object's form
   * lays the feature out (widget and when it can be edited), or plainly if its form doesn't show it. Null for the
   * label column, computed columns, and paths that reach no single object.
   */
  cell(column: Column, row: EObject): Field | null {
    if (column.computed !== null) {
      return null;
    }
    const target = cellTarget(column, row);
    if (target === null) {
      return null;
    }
    const shown = this.form(target.object).field(target.feature);
    const layout = shown?.layout ?? FieldLayout.of(target.feature);
    return new ObjectForm(target.object, [Page.of("", [Section.of([{ ...layout, condition: null }])])], {
      presentation: this.presentation,
      set: (owner, feature, value) => this.set(owner, feature, value),
      changeable: () => !this.isReadOnly,
      guard: (object) => this.refusal(object),
    }).fields[0];
  }

  get canUndo(): boolean {
    return this.document.commandStack.canUndo();
  }

  get canRedo(): boolean {
    return this.document.commandStack.canRedo();
  }

  /** "Undo" and the label of what it undoes, as the Edit menu shows it. */
  get undoLabel(): string {
    const label = this.document.commandStack.undoCommand?.label ?? "";
    return label === "" ? msg("document.undo") : msg("document.undoOne", label);
  }

  get redoLabel(): string {
    const label = this.document.commandStack.redoCommand?.label ?? "";
    return label === "" ? msg("document.redo") : msg("document.redoOne", label);
  }

  undo(): void {
    if (this.canUndo) {
      this.document.commandStack.undo();
    }
  }

  redo(): void {
    if (this.canRedo) {
      this.document.commandStack.redo();
    }
  }

  /**
   * Works out the computed values again, wherever they are shown, ordered or filtered by, and validates the model: for
   * when they read something that isn't in the model, such as the date. It is no change to the document. `<vn-app>` does it
   * when the day changes.
   */
  recomputeDerivedFeatures(): void {
    arrangeAgain(this.document.editingDomain.resourceSet);
    this.#fire("model");
    void this.validate();
  }

  /**
   * Validates the model again; the result is in `problems` once the promise is fulfilled. Validating while a validation
   * is under way begins that again, since the model may have changed.
   */
  validate(): Promise<unknown> {
    this.#outdated = true;
    return this.#validation ??= this.#validate();
  }

  async #validate(): Promise<void> {
    await null; // so that several changes in a row are validated once
    try {
      while (this.#outdated && !this.#closed) {
        this.#outdated = false;
        await this.problems.validateUnless(() => this.#outdated || this.#closed, this.root);
        if (!this.#outdated && !this.#closed) {
          this.#fire("problems");
        }
      }
    } finally {
      this.#validation = null;
    }
  }

  save(options?: EDocumentOptions): Promise<void> {
    return this.document.save(options);
  }

  saveAs(uri: string, options?: EDocumentOptions): Promise<void> {
    return this.document.saveAs(uri, options);
  }

  /** Whether the document is kept on a server, with Commit, Update and Sync; a file isn't. */
  get isOffline(): boolean {
    return isOfflineDocument(this.document);
  }

  /** Whether the project is on the server, and not only in the local workspace. False for a file. */
  get isShared(): boolean {
    return isOfflineDocument(this.document) && this.document.isShared;
  }

  /** Whether the server has a version the document isn't based on, until Update or Sync brings it in. */
  get isOutOfDate(): boolean {
    return isOfflineDocument(this.document) && this.document.isOutOfDate;
  }

  /** How many objects the last Update or Sync conflicted over, until they're resolved. */
  get conflictCount(): number {
    return isOfflineDocument(this.document) ? this.document.conflictCount : 0;
  }

  /**
   * An object's state in a document kept on a server: `NEW` or `CHANGED` by changes the server hasn't received,
   * `CONFLICT` until the last Update's conflict over it is resolved, else `CLEAN`; null for a file's objects.
   */
  elementState(object: EObject): EDocumentObjectState | null {
    return this.isOffline ? this.document.objectState(object) : null;
  }

  /**
   * Commit: saves, then sends the changes the server hasn't received as a new version, with a message.
   * @throws EDocumentException EDOC-703 if the server has newer versions: Update or Sync first; EDOC-708, with nothing
   *     sent, if objects share a business key: {@link keyConflicts} lists them
   */
  commit(message: string): Promise<void> {
    return this.#offline("Commit").commit(message);
  }

  /**
   * Update: saves, then brings in the server's newer versions, as one batch of changes that sets off no reactions,
   * leaves nothing unsaved, and empties the undo history.
   * @throws EDocumentException EDOC-702 if changes conflict: the model stays as it was until they're resolved. Also if
   *     objects now share a business key, with the changes brought in: {@link keyConflicts} lists them
   */
  update(): Promise<void> {
    const document = this.#offline("Update");
    this.#merging = null;
    return this.#bringingIn(() => document.update());
  }

  /** Sync: Update, then Commit if the update didn't conflict. */
  sync(message: string): Promise<void> {
    const document = this.#offline("Sync");
    this.#merging = null;
    return this.#bringingIn(() => document.sync(message));
  }

  /** Share: publishes a document only the local workspace has as its project's first version. */
  share(options?: EDocumentOptions): Promise<void> {
    return this.#offline("Share").share(options);
  }

  /** The objects the last Update or Sync conflicted over, until they're resolved; none for a file. */
  async conflicts(): Promise<readonly Conflict[]> {
    return isOfflineDocument(this.document) ? this.document.conflicts() : [];
  }

  /**
   * Settles the last Update's conflicts, keeping mine or theirs for all of them, or for each object as `choices`
   * says (an object another user deleted keeps theirs), and brings the server's versions in as Update does.
   */
  resolve(choices: Resolution | ReadonlyMap<EObject, Resolution>): Promise<void> {
    const document = this.#offline("Resolve");
    return this.#bringingIn(() => document.resolve(choices));
  }

  /**
   * The objects that share a business key because of changes the server hasn't received, once a Commit, Update or Sync
   * found some, and as the model is now: giving one another key settles it. None for a file.
   */
  keyConflicts(): readonly KeyConflict[] {
    return isOfflineDocument(this.document) ? this.document.keyConflicts?.() ?? [] : [];
  }

  /**
   * What the objects of a duplicate differ in when they are combined, for the user to choose. What only one of them has,
   * and what their lists gain, isn't asked about and isn't listed. Empty once the duplicate is settled.
   */
  keyDifferences(conflict: KeyConflict): readonly KeyDifference[] {
    return isOfflineDocument(this.document) ? this.document.keyDifferences?.(conflict) ?? [] : [];
  }

  /**
   * Decides objects that share a business key as `choices` says; the others stay to be decided. Keeping mine or theirs, or
   * combining them, takes the others away and points the references to them at the one kept, as one undoable command.
   * Objects all kept aren't asked about again until they are committed. Combining can bring together objects inside those
   * combined that share a key: {@link keyConflicts} lists them next.
   * @param values for each duplicate to combine, whose value to take for each of its {@link keyDifferences} that isn't
   *     read-only
   * @throws RangeError if a choice would leave no object with the key, or delete the one to keep, or a value to choose is
   *     missing; nothing changes
   */
  resolveKeys(choices: ReadonlyMap<KeyConflict, KeyResolution>,
    values: ReadonlyMap<KeyConflict, KeyValues> = new Map()): void {
    this.#offline("Resolve").resolveKeys?.(choices, values);
  }

  /** Whether an Update, Sync or Commit left something for the user to decide: conflicts, or shared business keys. */
  get needsResolving(): boolean {
    return this.conflictCount > 0 || this.keyConflicts().length > 0;
  }

  /** Whether there are changes the server hasn't received, saved or not, or a merge that waits to be committed. */
  async isCommitNeeded(): Promise<boolean> {
    return isOfflineDocument(this.document) && this.isShared
      && (this.isSaveNeeded || (await this.document.hasPending?.() ?? false));
  }

  /**
   * The branches of the document's project (ON-06), as Bindery gives them: null for a document never shared, closed, or
   * whose model has to be upgraded, and for a past version; undefined for one whose engine has none, such as a file.
   */
  get branches(): EDocumentBranches | null | undefined {
    return this.document.branches;
  }

  /** The branch the document is on, or null if it has none. */
  get branch(): string | null {
    return this.branches?.branch ?? null;
  }

  /** The branch whose merge left the conflicts to be resolved, or null when they are with other users' changes. */
  get mergingBranch(): string | null {
    return this.conflictCount > 0 ? this.#merging : null;
  }

  /**
   * Saves, then shows the model as it is on another branch, in its own local copy. Changes the server hasn't received
   * stay on the branch the document leaves. The document then has another root: listeners hear `root`.
   * @throws EDocumentException EDOC-106 if there is no such branch; EDOC-601 if the server is needed and can't be reached
   */
  async switchBranch(branch: string): Promise<void> {
    await this.#branches("Switch Branch").switchTo(branch);
  }

  /**
   * Makes a branch from the version the local copy is based on, or from a past commit, and returns its name. The
   * document stays on its branch.
   * @throws EDocumentException EDOC-107 if there is a branch of that name
   */
  createBranch(name: string, from?: EDocumentCommit): Promise<string> {
    return this.#branches("New Branch").createBranch(name, from);
  }

  /**
   * Merge: saves, then brings in what another branch did since the two last met, as changes to commit, in one batch as
   * Update does. Commit it even if it changed nothing, so that the next merge brings only what is newer.
   * @throws EDocumentException EDOC-702 as for Update, with this branch's side as mine; EDOC-709 if a merge of another
   *     branch waits to be committed
   */
  mergeBranch(branch: string): Promise<void> {
    const branches = this.#branches("Merge Branch");
    this.#merging = branch;
    return this.#bringingIn(() => branches.merge(branch));
  }

  #branches(action: string): EDocumentBranches {
    const { branches } = this;
    if (branches === null || branches === undefined) {
      throw new Error(`${action} needs a document with branches; ${this.displayName} has none.`);
    }
    return branches;
  }

  /**
   * The document's version history (ON-06), as Bindery gives it: null for a document never shared or closed, and
   * undefined for one whose engine keeps none, such as a file.
   */
  get history(): EDocumentHistory | null | undefined {
    return this.document.history;
  }

  /** Whether the document's engine keeps versions, so the user interface offers their history. */
  get keepsHistory(): boolean {
    return this.history !== undefined;
  }

  /**
   * The document's commits, newest first, or only those that added or changed an object (not what it contains). None
   * without a history. For a past version, the commits up to its own.
   * @throws EDocumentException EDOC-601 if the server can't be reached
   */
  async commits(object?: EObject): Promise<readonly EDocumentCommit[]> {
    return await this.history?.getCommits(object) ?? [];
  }

  /**
   * Opens the model as a commit left it: a second document, read-only, with this one's customizations, whose `present`
   * is the document of the model now. The caller closes it.
   * @throws Error if the document has no history
   */
  async openPast(commit: EDocumentCommit): Promise<VernacularDocument> {
    return VernacularDocument.#ready(await this.#past(commit));
  }

  /**
   * What changed between a commit and the model now, each object with its features' values then and now as text
   * ({@link compareWithPast}). From a past version too, the comparison is with now.
   * @throws Error if the document has no history
   */
  async compareWithNow(commit: EDocumentCommit): Promise<ChangedObject[]> {
    const past = await this.#past(commit);
    try {
      return compareWithPast(past, this.present);
    } finally {
      await past.close("discard");
    }
  }

  /** The object of another version of this document that is the same as `object` in this one, or null if it has none. */
  counterpart(object: EObject, other: VernacularDocument): EObject | null {
    return this.history?.getCounterpart(object, other.document) ?? null;
  }

  async #past(commit: EDocumentCommit): Promise<VernacularDocument> {
    const present = this.present;
    const history = present.history;
    if (history === null || history === undefined) {
      throw new Error(`${this.displayName} has no history.`);
    }
    const customizations = {
      ...present.#customizations,
      presentation: present.presentation,
      columns: present.columns,
      layouts: present.layouts,
      interaction: present.interaction,
      initialization: present.initialization,
      finder: present.finder,
      diagrams: present.diagrams,
      deletionRules: present.deletionRules,
      importers: [],
      exporters: present.exporters,
    };
    return new VernacularDocument(await history.open(commit), customizations, [], { present, commit });
  }

  #offline(action: string): EDocument & OfflineEDocument {
    if (!isOfflineDocument(this.document)) {
      throw new Error(`${action} needs a document kept on a server; ${this.displayName} isn't.`);
    }
    return this.document;
  }

  /**
   * Runs what brings other users' changes in as one batch: listeners hear nothing while they arrive, then `incoming`
   * and `model` once, and the model is validated once, whether it worked or not.
   */
  async #bringingIn(run: () => Promise<void>): Promise<void> {
    this.#incoming = true;
    try {
      await run();
    } finally {
      this.#incoming = false;
      if (!this.#closed) {
        this.#fire("incoming");
        this.#fire("model");
        void this.validate();
      }
    }
  }

  async close(unsavedChanges?: UnsavedChanges, options?: EDocumentOptions): Promise<void> {
    await this.#validation;
    this.#closed = true;
    try {
      await this.document.close(unsavedChanges, options);
    } catch (e) {
      this.#closed = false;
      throw e;
    }
    this.#reactions?.detach();
    this.problems.clear();
    this.#stack.removeCommandStackListener(this.#stackListener);
    this.document.removeListener(this.#bindery);
    this.#stopPreferences();
    this.#stopFiles();
    this.#listeners.clear();
  }

  #fire(change: DocumentChange): void {
    // One that listens again when it hears this, as an element does for "root", doesn't hear it twice.
    for (const listener of [...this.#listeners]) {
      if (this.#listeners.has(listener)) {
        listener(change);
      }
    }
  }
}

/** The options for the engine, with the application's key settings, which an engine that commits checks too. */
function engineOptions(customizations: Customizations, options?: EDocumentOptions): EDocumentOptions | undefined {
  return customizations.keySettings === undefined ? options
    : { ...options, keySettings: customizations.keySettings } as EDocumentOptions;
}

/** Installs a document's behavior for its packages, and warns of what has no effect. */
function installBehavior(customizations: Customizations): string[] {
  const problems = customizations.behavior?.install() ?? [];
  problems.forEach((problem) => console.warn(problem));
  return problems;
}

/** Fails if an object in the tree was made before the behavior that computes its derived values was installed. */
function checkComputes(behavior: Behavior, root: EObject): void {
  const computed = behavior.getDerivedFeatures();
  for (const object of [root, ...root.eAllContents()]) {
    const feature = object.eClass().eAllStructuralFeatures.find((each) => computed.has(each));
    if (feature !== undefined && !behavior.isComputedBy(object)) {
      throw new Error(`The ${object.eClass().name} was made before the behavior that computes ${feature.name} was`
        + " installed: install it first, with behavior.install()");
    }
  }
}

function remove<T>(list: T[], item: T): void {
  const index = list.indexOf(item);
  if (index >= 0) {
    list.splice(index, 1);
  }
}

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
 * Object actions, as the desktop's ObjectAction, SetValues and Interaction give them: actions in
 * code, and set-values actions from the model file and the `actions` annotation, each with its
 * selection, enablement and undo label, run as one command.
 */

import type { EClass, EObject, EOperation } from "@emf-sapwood/core";
import { CompoundCommand, SetCommand, type Command, type EditingDomain } from "@emf-sapwood/edit";

import { presentationAnnotation } from "./annotations.ts";
import { FileSettings } from "./file.ts";
import { LabelTemplate } from "./label.ts";
import { OperationCommand } from "./operations.ts";
import { Presentation } from "./presentation.ts";
import { parseSetValuesList, type SetValuesAction } from "./set-values.ts";
import { nearest, type CopyPolicy, type DropPolicy, type PastePolicy } from "./policies.ts";
import { msg } from "./texts.ts";

/** How many objects an action takes: exactly one, more than one, or any number but none. */
export type Selection = "one" | "several" | "any";

function accepts(selection: Selection, count: number): boolean {
  return selection === "one" ? count === 1 : selection === "several" ? count > 1 : count > 0;
}

type ForOne = (domain: EditingDomain, object: EObject) => Command | null;
type ForSeveral = (domain: EditingDomain, objects: readonly EObject[]) => Command | null;
type Perform = (domain: EditingDomain, objects: readonly EObject[]) => void;

interface Parts {
  readonly id: string;
  readonly label: string;
  readonly eClass: EClass | null;
  readonly matches: ((object: EObject) => boolean) | null;
  readonly selection: Selection;
  readonly visible: ((objects: readonly EObject[]) => boolean) | null;
  readonly disabledReason: ((objects: readonly EObject[]) => string | null) | null;
  readonly forOne: ForOne | null;
  readonly forSeveral: ForSeveral | null;
  readonly perform: Perform | null;
  readonly undoLabel: string | null;
  readonly operation: EOperation | null;
  readonly group: string | null;
  readonly submenu: string | null;
  readonly order: number;
  readonly image: string | null;
}

/** Something a user can do to the objects they selected. Each `with…` method returns a changed copy. */
export class ObjectAction {
  readonly #parts: Parts;

  private constructor(parts: Parts) {
    if (parts.id.trim() === "") {
      throw new Error("An action needs an id");
    }
    this.#parts = parts;
  }

  /** An action on objects of a class and its subclasses. */
  static on(eClass: EClass, id: string, label: string): ObjectAction {
    return new ObjectAction({ ...EMPTY, id, label, eClass });
  }

  /** An action on any objects a test accepts. */
  static matching(matches: (object: EObject) => boolean, id: string, label: string): ObjectAction {
    return new ObjectAction({ ...EMPTY, id, label, matches });
  }

  /**
   * The action that runs an operation, labelled with the operation's name. One with parameters takes one object and
   * needs its arguments (see {@link needsArguments}); one without takes any number.
   */
  static forOperation(operation: EOperation, presentation: Presentation = Presentation.fromAnnotations()): ObjectAction {
    const owner = operation.eContainingClass;
    if (owner === null) {
      throw new Error(`${operation.name} belongs to no class`);
    }
    const label = presentation.nameOf(operation);
    return new ObjectAction({
      ...EMPTY,
      id: `operation:${owner.name}.${operation.name}`,
      label,
      eClass: owner,
      selection: operation.eParameters.size === 0 ? "any" : "one",
      forOne: (_domain, object) => new OperationCommand(object, operation, [], label),
      operation,
    });
  }

  /** The action a set-values declaration describes: it sets each value, when its condition holds for every object. */
  static setValues(declared: SetValuesAction): ObjectAction {
    let action = ObjectAction.on(declared.eClass, declared.id, declared.label).command((domain, object) =>
      new CompoundCommand(
        [...declared.assignments].map(([attribute, value]) => new SetCommand(domain, object, attribute, value)),
      )
    );
    const condition = declared.condition;
    if (condition !== null) {
      action = action.enabledWhen((objects) =>
        objects.every((object) => condition.test(object)) ? null : msg("actions.onlyWhen", condition.source));
    }
    return declared.image ? action.withImage(declared.image) : action;
  }

  #with(changes: Partial<Parts>): ObjectAction {
    return new ObjectAction({ ...this.#parts, ...changes });
  }

  withSelection(selection: Selection): ObjectAction {
    return this.#with({ selection });
  }

  /** Shows the action only when the test holds for the selection. */
  visibleWhen(visible: (objects: readonly EObject[]) => boolean): ObjectAction {
    return this.#with({ visible });
  }

  /** Disables the action when the function gives a reason, shown to the user. */
  enabledWhen(disabledReason: (objects: readonly EObject[]) => string | null): ObjectAction {
    return this.#with({ disabledReason });
  }

  /** The command for one object; for several, the commands for each run together. */
  command(forOne: ForOne): ObjectAction {
    return this.#with({ forOne });
  }

  /** One command for several objects at once. */
  commandForSeveral(forSeveral: ForSeveral): ObjectAction {
    return this.#with({ forSeveral });
  }

  /** Does something that doesn't change the model, such as opening a view. */
  performing(perform: Perform): ObjectAction {
    return this.#with({ perform });
  }

  /** The undo label for one object: a label template such as `File {title}`. */
  withUndoLabel(template: string): ObjectAction {
    if (this.#parts.eClass !== null) {
      LabelTemplate.compile(template, this.#parts.eClass); // fail early
    }
    return this.#with({ undoLabel: template });
  }

  /** Shows an icon beside the action in menus: a URL, or null for none. */
  withImage(image: string | null): ObjectAction {
    return this.#with({ image });
  }

  placed(group: string | null, submenu: string | null, order: number): ObjectAction {
    return this.#with({ group, submenu, order });
  }

  get id(): string {
    return this.#parts.id;
  }

  get label(): string {
    return this.#parts.label;
  }

  get eClass(): EClass | null {
    return this.#parts.eClass;
  }

  get selection(): Selection {
    return this.#parts.selection;
  }

  get group(): string | null {
    return this.#parts.group;
  }

  get submenu(): string | null {
    return this.#parts.submenu;
  }

  get order(): number {
    return this.#parts.order;
  }

  /** The URL of the action's icon, or null if it has none. */
  get image(): string | null {
    return this.#parts.image;
  }

  /** The operation the action runs, or null. */
  get operation(): EOperation | null {
    return this.#parts.operation;
  }

  /** Whether the action runs an operation with parameters, whose values are asked for first. */
  get needsArguments(): boolean {
    return this.#parts.operation !== null && this.#parts.operation.eParameters.size > 0;
  }

  get undoLabelTemplate(): string | null {
    return this.#parts.undoLabel;
  }

  /** Whether the action is offered for these objects. */
  appliesTo(objects: readonly EObject[]): boolean {
    const { selection, eClass, matches, visible } = this.#parts;
    if (!accepts(selection, objects.length)) {
      return false;
    }
    for (const object of objects) {
      if (eClass !== null ? !eClass.isSuperTypeOf(object.eClass()) : !matches!(object)) {
        return false;
      }
    }
    return visible === null || visible(objects);
  }

  /** Why the action can't run on these objects, or null if it can. */
  whyDisabled(objects: readonly EObject[]): string | null {
    const { perform, forOne, forSeveral, disabledReason } = this.#parts;
    if (perform === null && forOne === null && (forSeveral === null || objects.length === 1)) {
      return msg("actions.nothingToDo");
    }
    return disabledReason === null ? null : disabledReason(objects);
  }

  /** Whether running the action changes the model, through a command, rather than performing something else. */
  get changesModel(): boolean {
    return this.#parts.perform === null;
  }

  perform(domain: EditingDomain, objects: readonly EObject[]): void {
    if (this.#parts.perform === null) {
      throw new Error(`${this.id} changes the model: run its command`);
    }
    this.#parts.perform(domain, [...objects]);
  }

  /** The label the command is undone by: the template for one object, else the label and how many. */
  undoLabel(objects: readonly EObject[], presentation: Presentation = Presentation.fromAnnotations()): string {
    const template = this.#parts.undoLabel;
    if (template === null || objects.length === 0) {
      return this.label;
    }
    if (objects.length > 1) {
      const eClass = objects[0].eClass();
      const same = objects.every((object) => object.eClass() === eClass);
      return same ? msg("actions.several", this.label, objects.length, presentation.pluralOf(eClass))
        : msg("actions.objects", this.label, objects.length);
    }
    const object = objects[0];
    return LabelTemplate.compile(template, object.eClass()).render(object, (value) => presentation.text(value));
  }

  /**
   * The command that does the action, labelled for undo, or null if there's nothing to run. An operation's action
   * that needs arguments takes them in parameter order, and runs on one object.
   * @throws Error if the action needs arguments and none are given
   */
  createCommand(domain: EditingDomain, objects: readonly EObject[],
    presentation: Presentation = Presentation.fromAnnotations(), args?: readonly unknown[]): Command | null {
    const { forOne, forSeveral, operation } = this.#parts;
    let command: Command | null;
    if (this.needsArguments) {
      if (args === undefined) {
        throw new Error(`${this.id} needs arguments`);
      }
      if (objects.length !== 1) {
        return null;
      }
      command = new OperationCommand(objects[0], operation!, args, this.label);
    } else if (objects.length > 1 && forSeveral !== null) {
      command = forSeveral(domain, [...objects]);
    } else if (objects.length === 1 && forOne !== null) {
      command = forOne(domain, objects[0]);
    } else if (forOne !== null) {
      const commands = objects.map((object) => forOne(domain, object));
      command = commands.some((each) => each === null) ? null : new CompoundCommand(commands as Command[], this.label);
    } else {
      command = null;
    }
    if (command === null) {
      return null;
    }
    const name = this.undoLabel(objects, presentation);
    return name === command.label ? command : new CompoundCommand([command], name);
  }

  toString(): string {
    return `ObjectAction[${this.id}]`;
  }
}

const EMPTY: Omit<Parts, "id" | "label"> = {
  eClass: null,
  matches: null,
  selection: "any",
  visible: null,
  disabledReason: null,
  forOne: null,
  forSeveral: null,
  perform: null,
  undoLabel: null,
  operation: null,
  group: null,
  submenu: null,
  order: 0,
  image: null,
};

export const ACTIONS = "actions";

/**
 * The actions offered for a selection: code's first, then those the model file and the `actions`
 * annotation declare for the first object's class and its supertypes, one per id, sorted by group,
 * order and label.
 */
export class Interaction {
  readonly #useAnnotations: boolean;
  readonly #actions: ObjectAction[] = [];
  readonly #dropPolicies = new Map<EClass, DropPolicy>();
  readonly #copyPolicies = new Map<EClass, CopyPolicy>();
  readonly #pastePolicies = new Map<EClass, PastePolicy>();

  private constructor(useAnnotations: boolean) {
    this.#useAnnotations = useAnnotations;
  }

  static fromAnnotations(): Interaction {
    return new Interaction(true);
  }

  static empty(): Interaction {
    return new Interaction(false);
  }

  action(action: ObjectAction): this {
    this.#actions.push(action);
    return this;
  }

  /** Adds set-values actions written as an annotation would be: `Label: feature = value, ... [when condition]; ...`. */
  actions(eClass: EClass, spec: string): this {
    this.#actions.push(...parseSetValuesList(eClass, spec).map(ObjectAction.setValues));
    return this;
  }

  /**
   * Sets what dropping objects on an object of a class (or a subclass), or on one of its group nodes, does. The policy
   * is asked before Vernacular's own drop.
   */
  drop(eClass: EClass, policy: DropPolicy): this {
    this.#dropPolicies.set(eClass, policy);
    return this;
  }

  /** Sets what a copy of an object of a class (or a subclass) contains and how it is set up. */
  copy(eClass: EClass, policy: CopyPolicy): this {
    this.#copyPolicies.set(eClass, policy);
    return this;
  }

  /** Sets what may be pasted into an object of a class (or a subclass), and what changes on the way in. */
  paste(eClass: EClass, policy: PastePolicy): this {
    this.#pastePolicies.set(eClass, policy);
    return this;
  }

  /** The drop policy for a class: its own, or its nearest superclass's; or null. */
  getDropPolicy(eClass: EClass): DropPolicy | null {
    return nearest(this.#dropPolicies, eClass);
  }

  /** The copy policy for a class: its own, or its nearest superclass's; or null. */
  getCopyPolicy(eClass: EClass): CopyPolicy | null {
    return nearest(this.#copyPolicies, eClass);
  }

  /** The paste policy for a class: its own, or its nearest superclass's; or null. */
  getPastePolicy(eClass: EClass): PastePolicy | null {
    return nearest(this.#pastePolicies, eClass);
  }

  /** The actions added in code. */
  get codeActions(): readonly ObjectAction[] {
    return [...this.#actions];
  }

  actionsFor(selection: readonly EObject[]): ObjectAction[] {
    if (selection.length === 0) {
      return [];
    }
    const byId = new Map<string, ObjectAction>();
    for (const action of [...this.#actions, ...this.#declared(selection[0].eClass())]) {
      if (!byId.has(action.id) && action.appliesTo(selection)) {
        byId.set(action.id, action);
      }
    }
    return [...byId.values()].sort((a, b) =>
      (a.group ?? "").localeCompare(b.group ?? "") || a.order - b.order || a.label.localeCompare(b.label)
    );
  }

  find(id: string, selection: readonly EObject[]): ObjectAction | null {
    return this.actionsFor(selection).find((action) => action.id === id) ?? null;
  }

  #declared(eClass: EClass): ObjectAction[] {
    if (!this.#useAnnotations) {
      return [];
    }
    return [eClass, ...eClass.eAllSuperTypes].flatMap((each) => ownDeclared(each));
  }
}

function ownDeclared(eClass: EClass): ObjectAction[] {
  const own: ObjectAction[] = [];
  const settings = FileSettings.of(eClass);
  if (settings !== null) {
    own.push(...settings.actionsOf(eClass).map(ObjectAction.setValues));
  }
  const annotation = presentationAnnotation(eClass, ACTIONS);
  if (annotation !== null) {
    own.push(...parseSetValuesList(eClass, annotation).map(ObjectAction.setValues));
  }
  return own;
}

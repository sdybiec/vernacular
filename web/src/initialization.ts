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
 * Making new objects, as the desktop's `Initialization`, `Initializer`, `InitializationForm` and
 * `CreationCommand` do: initializers per class that prepare a new object, check its values together
 * and relate it to other objects, and the form a wizard shows while the object is filled in.
 */

import { create, type EClass, type EObject, type EReference, type EStructuralFeature } from "@emf-sapwood/core";
import { AddCommand, CompoundCommand, SetCommand, type Command, type EditingDomain } from "@emf-sapwood/edit";
import type { EDocumentKeyPolicies } from "@humanfactor/bindery-web";

import { Behavior } from "./behavior.ts";
import { type Field, type FormPage, type Layouts, ObjectForm } from "./layouts.ts";
import { Presentation } from "./presentation.ts";
import { msg } from "./texts.ts";

/** A new object while it is made: the object, where it goes, and the domain it is added through. */
export interface Creation {
  readonly object: EObject;
  /** The object it is added to. */
  readonly parent: EObject;
  /** The containment reference it is added to. */
  readonly reference: EReference;
  readonly domain: EditingDomain;
}

/** A problem with a new object's values together: beside a field, or for the form when `feature` is null. */
export interface InitializerProblem {
  readonly feature: EStructuralFeature | null;
  readonly message: string;
}

/**
 * How a class's new objects are made, beyond a field per feature. Every part is optional.
 */
export interface Initializer {
  /**
   * Prepares the new object before the user fills it in, after its behavior's initial values are set. Changes here
   * are not commands: the object is not in the model yet.
   */
  prepare?(creation: Creation): void;
  /**
   * Checks the values together, for what no single field can say. Called as the user types; Finish waits until it
   * returns no problems.
   */
  check?(creation: Creation): readonly InitializerProblem[];
  /**
   * The command that creates or changes related objects, run once the new object is in the model, in the same
   * undoable command; null for none. A command that can't run is left out.
   */
  relate?(creation: Creation): Command | null;
}

/** Initializers by class, inherited by subclasses, as the desktop's `Initialization.initializer`. */
export class Initialization {
  readonly #initializers = new Map<EClass, Initializer>();

  static create(): Initialization {
    return new Initialization();
  }

  /** Sets a class's initializer, used for its subclasses too unless they have their own. */
  initializer(eClass: EClass, initializer: Initializer): this {
    this.#initializers.set(eClass, initializer);
    return this;
  }

  /** A class's initializer, its own or its nearest supertype's, or null. */
  initializerFor(eClass: EClass): Initializer | null {
    const own = this.#initializers.get(eClass);
    if (own !== undefined) {
      return own;
    }
    for (const supertype of [...eClass.eAllSuperTypes].reverse()) {
      const inherited = this.#initializers.get(supertype);
      if (inherited !== undefined) {
        return inherited;
      }
    }
    return null;
  }
}

export interface NewObjectFormOptions {
  readonly layouts: Layouts;
  readonly presentation?: Presentation;
  readonly initialization?: Initialization;
  /** The business keys checked as the object is filled in; none if absent. */
  readonly keyPolicies?: EDocumentKeyPolicies;
}

/**
 * A new object while a wizard fills it in, as the desktop's `InitializationForm`: made of its class, with its initial
 * values and its initializer's preparation, laid out on its wizard pages (else pages by category). It isn't in the
 * model until {@link command} adds it, so Cancel needs no undo.
 */
export class NewObjectForm {
  readonly creation: Creation;
  readonly form: ObjectForm;
  readonly initializer: Initializer | null;

  constructor(parent: EObject, reference: EReference, eClass: EClass, domain: EditingDomain, options: NewObjectFormOptions) {
    const object = create(eClass);
    this.creation = { object, parent, reference, domain };
    Behavior.of(object)?.initialize(object, parent);
    this.initializer = options.initialization?.initializerFor(eClass) ?? null;
    this.initializer?.prepare?.(this.creation);
    this.form = new ObjectForm(object, options.layouts.newObjectPages(object), {
      presentation: options.presentation ?? Presentation.fromAnnotations(),
      scope: parent,
      keyPolicies: options.keyPolicies,
      keyTarget: { owner: parent, reference, document: rootOf(parent) },
    });
  }

  get object(): EObject {
    return this.creation.object;
  }

  get parent(): EObject {
    return this.creation.parent;
  }

  /** The pages shown now, as conditions on the values filled in so far allow. */
  get shownPages(): FormPage[] {
    return this.form.shownPages;
  }

  /** The initializer's problems with the values together. */
  check(): readonly InitializerProblem[] {
    return this.initializer?.check?.(this.creation) ?? [];
  }

  /** The initializer's problem beside a field, or null. */
  checkProblem(field: Field): string | null {
    return this.check().find((problem) => problem.feature !== null && problem.feature === field.feature)?.message
      ?? null;
  }

  /**
   * A page's first problem: a field's error, then a required field left empty, then a business key that another object
   * has and that can't be shared (one that can is only shown beside its fields), then the initializer's problem beside
   * one of its fields, or, on the last page, one for the form or for a feature no page shows. Null if none, or if the
   * page isn't shown.
   */
  problemOn(page: FormPage): string | null {
    if (!this.form.isShown(page)) {
      return null;
    }
    const fields = page.sections.filter((section) => this.form.isShown(section))
      .flatMap((section) => section.fields).filter((field) => field.shown);
    const error = fields.find((field) => field.error !== null);
    if (error !== undefined) {
      return error.error;
    }
    const missing = fields.find((field) => field.missing && field.editable);
    if (missing !== undefined) {
      return msg("initialization.isRequired", missing.label);
    }
    const rejected = fields.map((field) => this.form.keyProblem(field)).find((key) => key?.rejected);
    if (rejected) {
      return rejected.message;
    }
    const problems = this.check();
    const beside = problems.find((problem) => fields.some((field) => field.feature === problem.feature));
    if (beside !== undefined) {
      return beside.message;
    }
    const shown = this.shownPages;
    if (shown.length > 0 && page === shown[shown.length - 1]) {
      const shownFields = this.#shownFields();
      return problems.find((problem) => !shownFields.some((field) => field.feature === problem.feature))?.message
        ?? null;
    }
    return null;
  }

  /** The first problem on any page, or, without pages, the initializer's first problem; null when complete. */
  get problem(): string | null {
    const pages = this.shownPages;
    if (pages.length === 0) {
      return this.check()[0]?.message ?? null;
    }
    for (const page of pages) {
      const problem = this.problemOn(page);
      if (problem !== null) {
        return problem;
      }
    }
    return null;
  }

  get complete(): boolean {
    return this.problem === null;
  }

  /**
   * The command that adds the object to its parent, then runs the initializer's command for related objects, as one
   * undoable step labeled `New <class>`.
   * @throws Error naming the problem when the form isn't complete
   */
  command(): CreationCommand {
    const problem = this.problem;
    if (problem !== null) {
      throw new Error(problem);
    }
    const { object, parent, reference, domain } = this.creation;
    const add: Command = reference.many
      ? new AddCommand(domain, parent, reference, [object])
      : new SetCommand(domain, parent, reference, object);
    return new CreationCommand(add, this.initializer, this.creation, msg("initialization.new", this.form.presentation.nameOf(object.eClass())));
  }

  #shownFields(): Field[] {
    return this.shownPages.flatMap((page) => page.sections.filter((section) => this.form.isShown(section)))
      .flatMap((section) => section.fields).filter((field) => field.shown);
  }
}

function rootOf(object: EObject): EObject {
  let root = object;
  for (let up = root.eContainer(); up !== null; up = up.eContainer()) {
    root = up;
  }
  return root;
}

/**
 * Adds a new object, then runs its initializer's command for related objects, built once the object is in the
 * model so it can use the object's container and siblings. Undo reverses both.
 */
export class CreationCommand extends CompoundCommand {
  readonly #initializer: Initializer | null;
  readonly #creation: Creation;

  constructor(add: Command, initializer: Initializer | null, creation: Creation, label: string) {
    super([add], label);
    this.#initializer = initializer;
    this.#creation = creation;
  }

  override execute(): void {
    super.execute();
    const related = this.#initializer?.relate?.(this.#creation) ?? null;
    if (related !== null && related.canExecute()) {
      related.execute();
      this.append(related);
    }
  }

  override get result(): readonly unknown[] {
    return [this.#creation.object];
  }

  override get affectedObjects(): readonly unknown[] {
    return [this.#creation.object];
  }
}

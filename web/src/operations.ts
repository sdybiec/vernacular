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
 * Running an operation as a command, and asking for its arguments, as the desktop's OperationCommand and
 * OperationArguments do.
 */
import { EClass, EDataType, EEnum, EEnumLiteral, type EObject, type EOperation, type EParameter } from "@emf-sapwood/core";
import { RecordingCommand } from "@emf-sapwood/edit";
import { parseText } from "./layouts.ts";
import { isDay, storedDay } from "./days.ts";
import { Presentation } from "./presentation.ts";
import { msg } from "./texts.ts";

/** An operation's name as messages give it: `Class.operation()`. */
export function operationName(operation: EOperation): string {
  return `${operation.eContainingClass?.name ?? "?"}.${operation.name}()`;
}

/**
 * Whether every parameter of an operation can be asked for: single-valued, typed, and an enumeration, a class or a
 * data type with a known instance class.
 */
export function canAskFor(operation: EOperation): boolean {
  return operation.eParameters.toArray().every((parameter) => {
    const type = parameter.eType;
    return !parameter.many && type !== null
      && (type instanceof EEnum || type instanceof EClass || (type instanceof EDataType && type.instanceClassName !== null));
  });
}

/** Runs an operation on an object with its arguments. Undo takes back whatever it changed. */
export class OperationCommand extends RecordingCommand {
  readonly target: EObject;
  readonly operation: EOperation;
  readonly arguments: readonly unknown[];
  #result: unknown = undefined;

  constructor(target: EObject, operation: EOperation, args: readonly unknown[] = [], label: string = operation.name ?? "") {
    const resourceSet = target.eResource()?.resourceSet ?? null;
    super(resourceSet === null ? null : { resourceSet }, label);
    this.target = target;
    this.operation = operation;
    this.arguments = [...args];
  }

  /** What the operation returned, once the command has run. */
  get operationResult(): unknown {
    return this.#result;
  }

  protected prepare(): boolean {
    return true;
  }

  protected doExecute(): void {
    this.#result = this.target.eInvoke(this.operation, this.arguments);
  }

  protected override objectsToRecord(): Iterable<EObject> {
    let root = this.target;
    for (let up = root.eContainer(); up !== null; up = up.eContainer()) {
      root = up;
    }
    return root.eResource() === null ? [root] : [];
  }

  override get result(): readonly unknown[] {
    return this.#result === undefined || this.#result === null ? [] : [this.#result];
  }

  override get affectedObjects(): readonly unknown[] {
    return [this.target];
  }
}

/** The values asked for an operation's parameters before it runs. */
export class OperationArguments {
  readonly target: EObject;
  readonly operation: EOperation;
  readonly presentation: Presentation;
  readonly arguments: readonly Argument[];

  /** @throws Error if a parameter can't be asked for */
  constructor(target: EObject, operation: EOperation, presentation: Presentation = Presentation.fromAnnotations()) {
    if (!canAskFor(operation)) {
      throw new Error(`${operationName(operation)} takes a parameter that can't be asked for`);
    }
    this.target = target;
    this.operation = operation;
    this.presentation = presentation;
    this.arguments = operation.eParameters.toArray().map((parameter) => new Argument(this, parameter));
  }

  /** The values, in parameter order. */
  get values(): unknown[] {
    return this.arguments.map((argument) => argument.value);
  }

  /** Why the arguments can't be used yet: a value that couldn't be read, else a required one missing; or null. */
  get problem(): string | null {
    const unread = this.arguments.find((argument) => argument.error !== null);
    if (unread !== undefined) {
      return unread.error;
    }
    const missing = this.arguments.find((argument) => argument.missing);
    return missing === undefined ? null : msg("operations.isRequired", missing.label);
  }

  get complete(): boolean {
    return this.problem === null;
  }
}

const PRIMITIVES = new Set(["int", "long", "short", "byte", "double", "float", "boolean", "char"]);

/** One parameter's value. */
export class Argument {
  readonly owner: OperationArguments;
  readonly parameter: EParameter;
  #value: unknown = null;
  #error: string | null = null;

  /** @internal */
  constructor(owner: OperationArguments, parameter: EParameter) {
    this.owner = owner;
    this.parameter = parameter;
    const type = parameter.eType;
    if (this.#primitive) {
      this.#value = type!.defaultValue;
    } else if (type instanceof EEnum && this.required && type.eLiterals.size > 0) {
      this.#value = type.eLiterals.get(0);
    }
  }

  get #primitive(): boolean {
    return PRIMITIVES.has(this.parameter.eType?.instanceClassName ?? "");
  }

  get label(): string {
    return this.owner.presentation.nameOf(this.parameter);
  }

  get description(): string | null {
    return this.owner.presentation.descriptionOf(this.parameter);
  }

  /** Whether the parameter needs a value: a lower bound of one, or a primitive type. */
  get required(): boolean {
    return this.parameter.lowerBound >= 1 || this.#primitive;
  }

  /** Whether the value is typed as text, rather than chosen from {@link choices}. */
  get isText(): boolean {
    const type = this.parameter.eType;
    return type instanceof EDataType && !(type instanceof EEnum);
  }

  get value(): unknown {
    return this.#value;
  }

  setValue(value: unknown): void {
    this.#error = null;
    this.#value = value;
  }

  /** The value as shown: objects by label, enumeration values by name. */
  get text(): string {
    return this.textOf(this.#value);
  }

  /** Whether the value is a day, which a date field edits. */
  get isDay(): boolean {
    return isDay(this.parameter.eType);
  }

  /** The value as {@link setText} reads it: a day as in 2026-03-14. */
  get typedText(): string {
    return this.isDay && this.#value instanceof Date ? storedDay(this.#value) : this.text;
  }

  /** Reads the value from text; empty text clears it. Returns the error, or null. */
  setText(text: string | null): string | null {
    if (!this.isText) {
      throw new Error(`${this.label} is not typed as text`);
    }
    if (text === null || text === "") {
      this.setValue(this.#primitive ? this.parameter.eType!.defaultValue : null);
      return null;
    }
    try {
      this.setValue(parseText(this.parameter.eType, text, this.label, this.owner.presentation));
    } catch (e) {
      this.#error = e instanceof Error ? e.message : String(e);
    }
    return this.#error;
  }

  get error(): string | null {
    return this.#error;
  }

  /** Whether a required value is missing, or blank text. */
  get missing(): boolean {
    const value = this.#value;
    return this.required && (value === null || value === undefined || (typeof value === "string" && value.trim() === ""));
  }

  /**
   * What can be chosen, with null first when the value isn't required: an enumeration's literals, or the objects of
   * the parameter's class in the target's resource.
   */
  get choices(): unknown[] {
    const choices: unknown[] = this.required ? [] : [null];
    const type = this.parameter.eType;
    if (type instanceof EEnum) {
      choices.push(...type.eLiterals.toArray());
    } else if (type instanceof EClass) {
      let root = this.owner.target;
      for (let up = root.eContainer(); up !== null; up = up.eContainer()) {
        root = up;
      }
      const resource = root.eResource();
      for (const top of resource === null ? [root] : resource.contents.toArray()) {
        for (const object of [top, ...top.eAllContents()]) {
          if (type.isSuperTypeOf(object.eClass())) {
            choices.push(object);
          }
        }
      }
    }
    return choices;
  }

  /** How a choice is shown. */
  textOf(choice: unknown): string {
    if (choice === null || choice === undefined) {
      return "";
    }
    if (choice instanceof EEnumLiteral) {
      return this.owner.presentation.nameOf(choice);
    }
    return this.owner.presentation.text(choice, this.parameter.eType) ?? "";
  }
}

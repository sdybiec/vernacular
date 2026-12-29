// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

/**
 * Editing a diagram, as the desktop's `DiagramPalette` and `DiagramCommands`: the palette's tools, and the commands
 * that connect two nodes with a reference, move either end of a line, remove lines, and rename a node. Each is one
 * command for the document's stack, so Undo and Redo are the document's. A command that can't be made is null.
 */
import { EAttribute, type EObject, type EReference } from "@emf-sapwood/core";
import {
  AddCommand,
  CompoundCommand,
  RemoveCommand,
  ReplaceCommand,
  SetCommand,
  UNSET_VALUE,
  type Command,
  type EditingDomain,
} from "@emf-sapwood/edit";
import { knownValue } from "./known.ts";
import { Behavior } from "./behavior.ts";
import type { DiagramDefinition, DiagramEdge, EdgeDefinition, NodeDefinition } from "./diagrams.ts";
import { LabelTemplate } from "./label.ts";
import { parseText } from "./layouts.ts";
import type { Presentation } from "./presentation.ts";

/** A palette tool that creates objects of a node. */
export interface CreationTool {
  readonly label: string;
  readonly description: string;
  /** The URL of its icon, or null for none. */
  readonly image: string | null;
  readonly node: NodeDefinition;
}

/** A palette tool that connects two nodes with an edge's reference. */
export interface ConnectionTool {
  readonly label: string;
  readonly description: string;
  /** The URL of its icon, or null for none. */
  readonly image: string | null;
  readonly edge: EdgeDefinition;
}

/** A diagram's palette: its Objects tools, then its Lines tools, named as the desktop's palette names them. */
export interface Palette {
  readonly objects: readonly CreationTool[];
  readonly lines: readonly ConnectionTool[];
}

/** The tools a diagram's palette offers, with the classes' and references' display names. */
export function paletteOf(diagram: DiagramDefinition, presentation: Presentation): Palette {
  const nodes = diagram.creationTools();
  const objects = nodes.map((node) => {
    const eClass = node.objectClass;
    const reference = node.creationReference()!;
    const name = presentation.nameOf(eClass);
    const owner = presentation.nameOf(reference.eContainingClass!);
    const repeated = nodes.filter((other) => other.objectClass === eClass).length > 1;
    return {
      label: node.toolLabel ?? (repeated ? `${name} in ${owner}` : name),
      description: `Creates ${article(name)} in ${article(owner)}'s ${presentation.nameOf(reference).toLowerCase()}`,
      image: node.toolImage ?? presentation.classImage(eClass),
      node,
    };
  });
  const edges = diagram.connectionTools();
  const lines = edges.map((edge) => {
    const source = presentation.nameOf(edge.source);
    const reference = presentation.nameOf(edge.reference);
    const repeated = edges.filter((other) => presentation.nameOf(other.reference) === reference).length > 1;
    return {
      label: edge.toolLabel ?? (repeated ? `${source} ${reference}` : reference),
      description: `Connects ${article(source)} to its ${reference.toLowerCase()}`,
      image: edge.toolImage,
      edge,
    };
  });
  return { objects, lines };
}

/** Whether a node's objects can be created in an owner: its creation reference belongs to the owner's class. */
export function canCreateIn(node: NodeDefinition, owner: EObject): boolean {
  const reference = node.creationReference();
  return reference !== null && reference.eContainingClass!.isInstance(owner);
}

/**
 * Connects a source to a target with an edge's reference: sets a reference that holds one object, or adds to one that
 * holds many. Null when the objects aren't of the edge's classes, or the line is already there.
 */
export function connect(domain: EditingDomain, edge: EdgeDefinition, source: EObject, target: EObject): Command | null {
  const reference = edge.reference;
  if (!edge.canConnect() || !edge.source.isInstance(source) || !edge.target.isInstance(target)) {
    return null;
  }
  if (reference.many) {
    return valuesOf(source, reference).includes(target) ? null : new AddCommand(domain, source, reference, [target]);
  }
  return source.eGet(reference) === target ? null : new SetCommand(domain, source, reference, target);
}

/** Removes a line: unsets a reference that holds one object, or removes the target from one that holds many. */
export function disconnect(domain: EditingDomain, edge: DiagramEdge): Command | null {
  const reference = edge.definition.reference;
  if (!edge.definition.canConnect()) {
    return null;
  }
  return reference.many
    ? new RemoveCommand(domain, edge.source, reference, [edge.target])
    : new SetCommand(domain, edge.source, reference, UNSET_VALUE);
}

/** Moves a line's start to another object: disconnects the old source and connects the new one, as "Reconnect". */
export function reconnectSource(domain: EditingDomain, edge: DiagramEdge, newSource: EObject): Command | null {
  if (newSource === edge.source) {
    return null;
  }
  const connecting = connect(domain, edge.definition, newSource, edge.target);
  const disconnecting = connecting === null ? null : disconnect(domain, edge);
  if (connecting === null || disconnecting === null) {
    connecting?.dispose();
    return null;
  }
  return new CompoundCommand([disconnecting, connecting], "Reconnect");
}

/** Moves a line's end to another object, keeping its place among the source's values. */
export function reconnectTarget(domain: EditingDomain, edge: DiagramEdge, newTarget: EObject): Command | null {
  const definition = edge.definition;
  const reference = definition.reference;
  if (newTarget === edge.target || !definition.canConnect() || !definition.target.isInstance(newTarget)) {
    return null;
  }
  if (reference.many) {
    return valuesOf(edge.source, reference).includes(newTarget)
      ? null
      : new ReplaceCommand(domain, edge.source, reference, edge.target, [newTarget]);
  }
  return new SetCommand(domain, edge.source, reference, newTarget);
}

/** Removes lines as one command, "Remove Line" or "Remove Lines"; null when none can be removed. */
export function removeLines(domain: EditingDomain, edges: readonly DiagramEdge[]): Command | null {
  const commands = edges.map((edge) => disconnect(domain, edge));
  if (edges.length === 0 || commands.some((command) => command === null)) {
    commands.forEach((command) => command?.dispose());
    return null;
  }
  return new CompoundCommand(commands as Command[], edges.length === 1 ? "Remove Line" : "Remove Lines");
}

/**
 * The attribute a node's name is edited in: the first feature of its class's label template that is a single,
 * changeable attribute its form would let the user edit. Null when there is none.
 */
export function nameAttribute(presentation: Presentation, object: EObject): EAttribute | null {
  const template = presentation.labelOf(object.eClass());
  if (!(template instanceof LabelTemplate)) {
    return null;
  }
  for (const feature of template.features) {
    if (feature instanceof EAttribute && !feature.many && feature.changeable && !feature.derived
      && object.eClass().eAllStructuralFeatures.includes(feature)
      && !presentation.isReadOnly(object, feature) && !presentation.isPassword(feature)
      && (Behavior.of(object)?.canEdit(object, feature) ?? true)) {
      return feature;
    }
  }
  return null;
}

/** The text a node's name attribute is edited as; empty when it has none. */
export function nameText(presentation: Presentation, object: EObject): string {
  const attribute = nameAttribute(presentation, object);
  const value = attribute === null ? null : knownValue(object, attribute);
  return presentation.text(value, attribute?.eType) ?? "";
}

/**
 * Renames a node: sets its {@link nameAttribute | name attribute} from text, or unsets it for empty text. Null when it
 * has no name to edit or the text is its name already.
 * @throws Error saying why when the text isn't a value of the attribute's type
 */
export function rename(domain: EditingDomain, presentation: Presentation, object: EObject, text: string): Command | null {
  const attribute = nameAttribute(presentation, object);
  if (attribute === null) {
    return null;
  }
  const value = text === "" ? null : parseText(attribute.eAttributeType, text, presentation.nameOf(attribute), presentation);
  if (value === null ? !object.eIsSet(attribute) : knownValue(object, attribute) === value) {
    return null;
  }
  return new SetCommand(domain, object, attribute, value === null ? UNSET_VALUE : value);
}

function valuesOf(source: EObject, reference: EReference): unknown[] {
  return [...(source.eGet(reference) as Iterable<unknown>)];
}

function article(name: string): string {
  return (name !== "" && "AEIOUaeiou".includes(name[0]) ? "an " : "a ") + name;
}

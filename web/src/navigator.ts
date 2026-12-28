// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// The navigator's tree, as the desktop's PresentationAdapterFactory, FeatureGroup and Partition arrange it: an
// object's contents in feature order, with hidden classes and filtered objects left out, ordered references sorted,
// and grouped or partitioned references shown under group and partition nodes. Nodes are plain data, so any UI can
// draw them; tabs show only some of an object's containment references.
import { EClass, EReference, type EObject } from "@emf-sapwood/core";
import { items } from "./annotations.ts";
import { FileSettings } from "./file.ts";
import { type Grouping, NO_PARTITIONS, Presentation } from "./presentation.ts";
import type { TreeFilter } from "./tree.ts";
import { type Arranged, ArrangedLists } from "./arrangement.ts";

/** A node of the tree. */
export type TreeNode = ObjectNode | GroupNode | PartitionNode;

/** A model object. */
export interface ObjectNode {
  readonly kind: "object";
  readonly object: EObject;
}

/** The node holding one containment reference's values for one owner, such as "Books" under a library. */
export interface GroupNode {
  readonly kind: "group";
  readonly owner: EObject;
  readonly reference: EReference;
  /** Its label as plain text, with what a template shows of the owner. */
  readonly label: string;
}

/** Some of a reference's values, such as the books whose titles start with A. */
export interface PartitionNode {
  readonly kind: "partition";
  readonly owner: EObject;
  readonly reference: EReference;
  /** What the partition is keyed by: its letter, its classifier's key, or `1–50` for fixed sizes. */
  readonly key: unknown;
  readonly label: string;
  readonly values: readonly EObject[];
}

/** A tab of the navigator under an object: a title and the references it shows. */
export interface NavigatorTab {
  readonly title: string;
  readonly references: readonly EReference[];
  /** Whether the object itself is at the top, with the references' values below it. */
  readonly showsRoot?: boolean;
}

/** An object's contents arranged for a tree, with the filters a user has switched. */
export class Navigator {
  readonly presentation: Presentation;
  readonly #switched = new Map<string, boolean>();
  readonly #lists = new ArrangedLists();
  /** The nodes of long lists, with the version of the list they were made from. */
  readonly #kept = new WeakMap<Arranged, { readonly version: number; readonly nodes: TreeNode[] }>();

  constructor(presentation: Presentation = Presentation.fromAnnotations()) {
    this.presentation = presentation;
  }

  /** Whether a filter is on: as the user switched it, else as declared. */
  isFilterOn(filter: TreeFilter): boolean {
    return this.#switched.get(filter.name) ?? filter.on;
  }

  /** Switches the filters of a name on or off. */
  setFilterOn(name: string, on: boolean): void {
    this.#switched.set(name, on);
    this.#lists.clear();
  }

  /** Whether an object is shown: its class isn't hidden, and no filter that is on hides it. */
  isShown(object: EObject): boolean {
    const eClass = object.eClass();
    return !this.presentation.isHidden(eClass) &&
      !this.presentation.filtersOf(eClass).some((filter) => this.isFilterOn(filter) && filter.hides(object));
  }

  /** The tabs of the navigator under an object of a class, or one tab of all its contents if none are declared. */
  tabs(eClass: EClass): NavigatorTab[] {
    const settings = FileSettings.of(eClass);
    const types = [eClass, ...[...eClass.eAllSuperTypes].reverse()];
    const showsRoot = types.map((type) => settings?.showsRoot(type) ?? null).find((each) => each !== null) ?? false;
    for (const type of types) {
      const declared = settings?.navigator(type) ?? [];
      if (declared.length > 0) {
        return declared.map((tab) => ({
          title: tab.title ?? tab.references.map((each) => this.presentation.groupLabel(each)).join(", "),
          references: tab.references,
          ...(showsRoot ? { showsRoot } : {}),
        }));
      }
    }
    return [{ title: this.presentation.nameOf(eClass), references: [...eClass.eAllContainments] }];
  }

  /** The nodes shown for documents' roots. */
  roots(objects: Iterable<EObject>): TreeNode[] {
    return [...objects].filter((each) => this.isShown(each)).map(objectNode);
  }

  /** A node's children: an object's contents (only `references`, if given), a group's or a partition's values. */
  children(node: TreeNode, references?: readonly EReference[]): TreeNode[] {
    switch (node.kind) {
      case "object":
        return this.#arrange(node.object, references ?? node.object.eClass().eAllContainments);
      case "group":
        return this.#nodes(node.owner, node.reference, this.#grouping(node.owner, node.reference));
      case "partition":
        return node.values.map(objectNode);
    }
  }

  /**
   * What a tab shows at the top, under a root: the root's children in the tab's references. A tab that
   * shows a single grouped reference shows the group's contents directly, without the group node, as
   * the desktop's tabs do.
   */
  tabChildren(root: EObject, tab: NavigatorTab): TreeNode[] {
    const shown = this.children(objectNode(root), tab.references);
    if (shown.length === 1 && tab.references.length === 1 && shown[0].kind === "group") {
      return this.children(shown[0]);
    }
    return shown;
  }

  /** Whether a node has children, without arranging them all. */
  hasChildren(node: TreeNode, references?: readonly EReference[]): boolean {
    if (node.kind !== "object") {
      return this.children(node).length > 0;
    }
    const owner = node.object;
    for (const reference of references ?? owner.eClass().eAllContainments) {
      if (this.#grouping(owner, reference)?.label != null && !this.#isLeftOut(owner, reference)) {
        return true;
      }
      if (items(owner.eGet(reference)).some((value) => this.isShown(value as EObject))) {
        return true;
      }
    }
    return false;
  }

  /** The values of a reference that are shown, in the order the presentation gives them. */
  shownValues(owner: EObject, reference: EReference): EObject[] {
    const arranged = this.#arranged(owner, reference);
    if (arranged !== null) {
      return [...arranged.values];
    }
    const values = (items(owner.eGet(reference)) as EObject[]).filter((each) => this.isShown(each));
    const order = this.presentation.orderOf(reference);
    return order === null ? values : order.sort(values, (object) => this.presentation.labelText(object));
  }

  /** A long list as it is kept arranged, or null for a short one. */
  #arranged(owner: EObject, reference: EReference): Arranged | null {
    return this.#lists.get(owner, reference, () => ({
      presentation: this.presentation,
      isShown: (object) => this.isShown(object),
      order: this.presentation.orderOf(reference),
      partitioning: this.#grouping(owner, reference)?.partitioning ?? NO_PARTITIONS,
    }));
  }

  /** The node above a value in the tree: its partition, its group or its container; null for a root. */
  parent(object: EObject): TreeNode | null {
    const owner = object.eContainer();
    const reference = object.eContainmentFeature();
    if (owner === null || !(reference instanceof EReference)) {
      return null;
    }
    const grouping = this.#grouping(owner, reference);
    if (grouping !== null) {
      const partition = this.#nodes(owner, reference, grouping).find(
        (node): node is PartitionNode => node.kind === "partition" && node.values.includes(object),
      );
      if (partition !== undefined) {
        return partition;
      }
      if (grouping.label !== null) {
        return this.#group(owner, reference);
      }
    }
    return objectNode(owner);
  }

  #grouping(owner: EObject, reference: EReference): Grouping | null {
    return this.presentation.grouping(owner.eClass(), reference);
  }

  /** Whether a reference's group isn't in the tree now, since it is empty and its owner's class hides those. */
  #isLeftOut(owner: EObject, reference: EReference): boolean {
    return this.presentation.isHidingEmptyGroups(owner.eClass()) && this.shownValues(owner, reference).length === 0;
  }

  #group(owner: EObject, reference: EReference): GroupNode {
    const label = this.presentation.groupSegments(owner, reference).map((segment) => segment.text).join("");
    return { kind: "group", owner, reference, label };
  }

  #arrange(owner: EObject, references: readonly EReference[]): TreeNode[] {
    const arranged: TreeNode[] = [];
    for (const reference of references) {
      if (!reference.containment) {
        continue;
      }
      const grouping = this.#grouping(owner, reference);
      if (grouping?.label != null) {
        if (!this.#isLeftOut(owner, reference)) {
          arranged.push(this.#group(owner, reference));
        }
      } else {
        arranged.push(...this.#nodes(owner, reference, grouping));
      }
    }
    return arranged;
  }

  /** A reference's values, in partitions when they are partitioned. */
  #nodes(owner: EObject, reference: EReference, grouping: Grouping | null): TreeNode[] {
    const arranged = this.#arranged(owner, reference);
    if (arranged === null) {
      return this.#split(owner, reference, grouping, this.shownValues(owner, reference), (object) => this.presentation.labelText(object));
    }
    const kept = this.#kept.get(arranged);
    if (kept?.version === arranged.version) {
      return kept.nodes;
    }
    const nodes = this.#split(owner, reference, grouping, arranged.values, arranged.label);
    const partitioning = grouping?.partitioning;
    if (partitioning?.kind !== "classified" || partitioning.classifier.paths !== undefined) {
      this.#kept.set(arranged, { version: arranged.version, nodes });
    }
    return nodes;
  }

  #split(owner: EObject, reference: EReference, grouping: Grouping | null, values: readonly EObject[],
    label: (object: EObject) => string): TreeNode[] {
    const partitioning = grouping?.partitioning ?? { kind: "none" };
    const partitions: PartitionNode[] = [];
    const outside: EObject[] = [];
    const make = (key: unknown, label: string, members: EObject[]): PartitionNode => ({
      kind: "partition",
      owner,
      reference,
      key,
      label,
      values: members,
    });
    if (partitioning.kind === "fixed" && values.length > partitioning.size) {
      for (let start = 0; start < values.length; start += partitioning.size) {
        const end = Math.min(start + partitioning.size, values.length);
        const key = `${start + 1}\u2013${end}`;
        partitions.push(make(key, key, values.slice(start, end)));
      }
    } else if (partitioning.kind === "classified") {
      const { classifier } = partitioning;
      const keys = classifier.partitions(values, label);
      if (keys.length > 0) {
        const members = new Map<unknown, EObject[]>(keys.map((key) => [key, []]));
        for (const value of values) {
          const key = classifier.classify(value, label);
          const list = key === null || key === undefined ? undefined : members.get(key);
          if (list === undefined) {
            outside.push(value);
          } else {
            list.push(value);
          }
        }
        for (const key of keys) {
          partitions.push(make(key, classifier.text?.(key) ?? String(key), members.get(key)!));
        }
      }
    }
    return partitions.length === 0 ? values.map(objectNode) : [...partitions, ...outside.map(objectNode)];
  }
}

function objectNode(object: EObject): ObjectNode {
  return { kind: "object", object };
}

/** A node's text: an object's label, a group's or a partition's. */
export function nodeLabel(node: TreeNode, presentation: Presentation): string {
  return node.kind === "object" ? presentation.labelText(node.object) : node.label;
}

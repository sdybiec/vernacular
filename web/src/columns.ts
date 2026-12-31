// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// Table columns, as the desktop's TableColumns, Column and Cells: set in code, else the model file's, else a
// `columns` presentation annotation, else the label and every single-valued attribute and non-containment reference
// a user can change. Tree tables, rooted at an object, take `treeColumns` naming features of any class below.
import {
  EAttribute,
  EClass,
  EcorePackage,
  EEnum,
  EReference,
  type EObject,
  type EStructuralFeature,
} from "@emf-sapwood/core";
import { isYesOrNo, knownValue } from "./known.ts";
import { items, presentationAnnotation } from "./annotations.ts";
import { type ColumnAlignment, FileSettings, type ColumnSettings } from "./file.ts";
import { isEObject, isPath, ModelPath, reachedBy } from "./path.ts";
import { Presentation } from "./presentation.ts";
import { descendants } from "./packages.ts";
import { msg } from "./texts.ts";

/** The ID of the label column. */
export const LABEL = "label";

/** The tree table's label column's header. */
export const LABEL_HEADER = msg("columns.element");

/** A column computed in code: its header, its value and the paths that value depends on. */
export interface ComputedColumn {
  readonly header: string;
  readonly value: (row: EObject) => unknown;
  readonly text?: (value: unknown) => string;
  readonly paths: readonly ModelPath[];
}

/** A table column: the row's label, a feature, a path ending in a feature, or computed. */
export interface Column {
  readonly id: string;
  readonly feature: EStructuralFeature | null;
  readonly path: ModelPath | null;
  readonly computed: ComputedColumn | null;
  /** Its width in pixels, or none for what its cells need. */
  readonly width?: number;
  /** How its header and cells are aligned; by default left, but right for numbers. */
  readonly alignment?: ColumnAlignment;
}

export const Column = {
  label(): Column {
    return { id: LABEL, feature: null, path: null, computed: null };
  },

  of(feature: EStructuralFeature): Column {
    return { id: String(feature.name), feature, path: null, computed: null };
  },

  /** A column for a path from the row, such as `author.name`; one step is a feature column. */
  path(rowType: EClass, text: string): Column {
    const path = ModelPath.parse(rowType, text);
    const last = path.last;
    if (last.kind !== "feature" || last.repeated) {
      throw new Error(`A column's path must end with a feature, not '${path.toString().split(".").pop()}'`);
    }
    return path.steps.length === 1
      ? Column.of(last.feature)
      : { id: path.toString(), feature: last.feature, path, computed: null };
  },

  computed(rowType: EClass, id: string, header: string, value: (row: EObject) => unknown, ...paths: string[]): Column {
    const parsed = paths.length === 0 ? [] : ModelPath.parseList(rowType, paths.join(","));
    return { id, feature: null, path: null, computed: { header, value, paths: parsed } };
  },

  isLabel(column: Column): boolean {
    return column.feature === null && column.computed === null;
  },

  /** The paths a column's cells depend on, for watching. */
  paths(column: Column): readonly ModelPath[] {
    return column.path !== null ? [column.path] : (column.computed?.paths ?? []);
  },
};

/** Which columns a table of a class shows. */
export class TableColumns {
  readonly #annotations: boolean;
  readonly #configured = new Map<EClass, Column[]>();
  readonly #configuredTrees = new Map<EClass, Column[]>();

  static fromAnnotations(): TableColumns {
    return new TableColumns(true);
  }

  static empty(): TableColumns {
    return new TableColumns(false);
  }

  private constructor(annotations: boolean) {
    this.#annotations = annotations;
  }

  /** Sets a class's columns: a list of features, paths and `label` separated by commas, or columns. */
  columns(eClass: EClass, columns: string | readonly Column[]): this {
    this.#configured.set(eClass, typeof columns === "string" ? parseColumns(eClass, columns) : [...columns]);
    return this;
  }

  /** Sets the columns of a tree table rooted at an object of a class. */
  treeColumns(rootType: EClass, columns: string | readonly Column[]): this {
    this.#configuredTrees.set(
      rootType,
      typeof columns === "string" ? parseTreeColumns(rootType, columns) : [...columns],
    );
    return this;
  }

  /** A class's columns, its own or its nearest supertype's, else the defaults. */
  columnsOf(eClass: EClass): Column[] {
    const classes = [eClass, ...[...eClass.eAllSuperTypes].reverse()];
    for (const candidate of classes) {
      const own = this.#configured.get(candidate);
      if (own !== undefined) {
        return own;
      }
    }
    if (this.#annotations) {
      for (const candidate of classes) {
        const file = FileSettings.of(candidate)?.columnsOf(candidate) ?? [];
        if (file.length > 0) {
          return fromFile(file, [eClass]);
        }
      }
      for (const candidate of classes) {
        const spec = presentationAnnotation(candidate, "columns");
        if (spec !== null) {
          return parseColumns(eClass, spec);
        }
      }
    }
    return defaultColumns(eClass);
  }

  /** The columns of a tree table rooted at an object of a class, else the label and every feature below. */
  treeColumnsOf(rootType: EClass): Column[] {
    const classes = [rootType, ...[...rootType.eAllSuperTypes].reverse()];
    for (const candidate of classes) {
      const own = this.#configuredTrees.get(candidate);
      if (own !== undefined) {
        return own;
      }
    }
    if (this.#annotations) {
      for (const candidate of classes) {
        const file = FileSettings.of(candidate)?.treeColumnsOf(candidate) ?? [];
        if (file.length > 0) {
          return fromFile(file, descendants(rootType));
        }
      }
      for (const candidate of classes) {
        const spec = presentationAnnotation(candidate, "treeColumns");
        if (spec !== null) {
          return parseTreeColumns(rootType, spec);
        }
      }
    }
    const columns = [Column.label()];
    const seen = new Set<string>();
    for (const type of descendants(rootType)) {
      for (const column of defaultColumns(type).slice(1)) {
        if (!seen.has(column.id)) {
          seen.add(column.id);
          columns.push(column);
        }
      }
    }
    return columns;
  }
}

/** The label, then each single-valued attribute and non-containment reference a user can change. */
export function defaultColumns(eClass: EClass): Column[] {
  const eObject = EcorePackage.getEClassifier("EObject");
  const columns = [Column.label()];
  for (const feature of eClass.eAllStructuralFeatures) {
    if (feature.derived || feature.transient || !feature.changeable || feature.eContainingClass === eObject) {
      continue;
    }
    if (
      (feature instanceof EAttribute && !feature.many) ||
      (feature instanceof EReference && !feature.many && !feature.containment && !feature.container)
    ) {
      columns.push(Column.of(feature));
    }
  }
  return columns;
}

/** Reads columns separated by commas: `label`, feature names and paths. */
export function parseColumns(eClass: EClass, spec: string): Column[] {
  const columns: Column[] = [];
  for (const raw of spec.split(",")) {
    const name = raw.trim();
    if (name === "") {
      continue;
    }
    if (name === LABEL) {
      columns.push(Column.label());
    } else if (isPath(name)) {
      try {
        columns.push(Column.path(eClass, name));
      } catch (e) {
        throw new Error(`In column '${name}' of ${eClass.name}, ${(e as Error).message}`);
      }
    } else {
      const feature = eClass.getEStructuralFeature(name);
      if (feature === null) {
        throw new Error(`${eClass.name} has no feature '${name}' for a column`);
      }
      columns.push(Column.of(feature));
    }
  }
  if (columns.length === 0) {
    throw new Error(`No columns for ${eClass.name}`);
  }
  return columns;
}

/** Reads a tree table's columns: features and paths of any class below the root. */
export function parseTreeColumns(rootType: EClass, spec: string): Column[] {
  const classes = descendants(rootType);
  const columns: Column[] = [];
  for (const raw of spec.split(",")) {
    const name = raw.trim();
    if (name === "") {
      continue;
    }
    if (name === LABEL) {
      columns.push(Column.label());
      continue;
    }
    if (isPath(name)) {
      columns.push(pathAmong(classes, name));
      continue;
    }
    const feature = classes.map((each) => each.getEStructuralFeature(name)).find((each) => each !== null);
    if (feature === undefined) {
      throw new Error(`Nothing below ${rootType.name} has a feature '${name}' for a column`);
    }
    columns.push(Column.of(feature));
  }
  if (columns.length === 0) {
    throw new Error(`No columns for ${rootType.name}`);
  }
  return columns;
}

function fromFile(columns: readonly ColumnSettings[], rowClasses: readonly EClass[]): Column[] {
  const result: Column[] = [];
  for (const column of columns) {
    let found: Column | undefined;
    if (column.kind === "label") {
      found = Column.label();
    } else if (isPath(column.feature)) {
      found = pathAmong(rowClasses, column.feature);
    } else {
      const feature = rowClasses.map((each) => each.getEStructuralFeature(column.feature)).find((each) => each !== null);
      found = feature === undefined ? undefined : Column.of(feature);
    }
    if (found !== undefined) {
      result.push({
        ...found,
        ...(column.width > 0 ? { width: column.width } : {}),
        ...(column.alignment !== "auto" ? { alignment: column.alignment } : {}),
      });
    }
  }
  return result;
}

function pathAmong(classes: readonly EClass[], name: string): Column {
  let first: Error | null = null;
  for (const candidate of classes) {
    try {
      return Column.path(candidate, name);
    } catch (e) {
      first ??= e as Error;
    }
  }
  throw new Error(`In column '${name}', ${first === null ? "there is no class to start from" : first.message}`);
}

/** A column's header: a computed column's, a path's names, else the feature's name; `rowType` null in tree tables. */
export function columnHeader(column: Column, rowType: EClass | null, presentation: Presentation): string {
  if (column.computed !== null) {
    return column.computed.header;
  }
  if (column.path !== null) {
    return column.path.steps
      .map((step) =>
        step.kind === "feature"
          ? presentation.nameOf(step.feature)
          : reachedBy(step) === null
          ? null
          : presentation.nameOf(reachedBy(step)!)
      )
      .filter((each) => each !== null)
      .join(" ");
  }
  if (column.feature === null) {
    return rowType === null ? msg("columns.element") : presentation.nameOf(rowType);
  }
  return presentation.nameOf(column.feature);
}

/** The object and feature a cell shows and edits, or null if the row has none. */
export function cellTarget(column: Column, row: EObject): { object: EObject; feature: EStructuralFeature } | null {
  const feature = column.feature;
  if (feature === null) {
    return null;
  }
  if (column.path !== null) {
    const path = column.path;
    if (!path.isSingleBeforeLast) {
      return null;
    }
    let owner = row;
    if (path.steps.length > 1) {
      const reached = new ModelPath(path.steps.slice(0, -1)).reach(row);
      if (reached.length !== 1 || !isEObject(reached[0])) {
        return null;
      }
      owner = reached[0];
    }
    return owner.eClass().eAllStructuralFeatures.includes(feature) ? { object: owner, feature } : null;
  }
  // In a tree table, a row of another class may have a feature of the same name.
  const own = row.eClass().eAllStructuralFeatures.includes(feature)
    ? feature
    : row.eClass().getEStructuralFeature(String(feature.name));
  return own === null ? null : { object: row, feature: own };
}

/** A cell's value: a computed column's, the target feature's, or every value a path reaches past a many step. */
export function cellValue(column: Column, row: EObject): unknown {
  if (column.computed !== null) {
    return column.computed.value(row);
  }
  if (column.feature === null) {
    return row;
  }
  const target = cellTarget(column, row);
  if (target !== null) {
    return knownValue(target.object, target.feature);
  }
  return column.path === null ? null : column.path.reach(row);
}

/** What a table shows for a yes; a no is empty. */
export const YES = "\u2713";

/** What a table shows where nobody knows whether it is yes or no. */
export const UNKNOWN = "\u2013";

/** A cell's text: a check mark or nothing for yes or no, and a dash where that is unknown. */
export function cellText(column: Column, row: EObject, presentation: Presentation): string {
  if (column.feature === null && column.computed === null) {
    return presentation.labelText(row);
  }
  const value = cellValue(column, row);
  if (column.computed?.text !== undefined) {
    return column.computed.text(value);
  }
  const target = column.computed === null ? cellTarget(column, row) : null;
  if (typeof value === "boolean") {
    return value ? YES : "";
  }
  if (target !== null && isYesOrNo(target.feature)) {
    return UNKNOWN;
  }
  if (target !== null && presentation.isPassword(target.feature)) {
    return value === null || value === undefined || value === "" ? "" : "\u2022".repeat(8);
  }
  if (target !== null && target.feature.eType instanceof EEnum && !target.feature.many) {
    return presentation.enumerator(target.feature.eType, value) ?? "";
  }
  return presentation.text(value, column.computed === null ? column.feature?.eType : null) ?? "";
}

// Library's customizations in code, as the desktop application's LibraryCustomization class has them. Presentation
// that needs no code (labels, columns, layouts, actions, rules) goes in the Vernacular model files instead.
//
// Generated once by Vernacular; this file is the application's own, and generating again leaves it as it is.
import type { EPackage } from "@emf-sapwood/core";
import {
  Behavior,
  Initialization,
  type Customizations,
  type Exporter,
  type Importer,
} from "@humanfactor/vernacular-web";

/**
 * The application's customizations in code, given the model's packages as main.ts reads them. Find a class with
 * `packages[0].getEClassifier("Name") as EClass`, and its features with `getEStructuralFeature("name")`.
 */
export function customizations(packages: readonly EPackage[]): Customizations {
  return {
    behavior: createBehavior(packages),
    initialization: createInitialization(packages),
    importers: createImporters(packages),
    exporters: createExporters(packages),
  };
}

/**
 * Model logic: derived values, operations, reactions, initial values, conditional editing, value choices and
 * conversions, such as `.derived(feature, (object) => ...)` or `.react(feature, (domain, object, change) => ...)`.
 * Objects are dynamic: read and change them with `eGet` and `eSet`.
 */
export function createBehavior(packages: readonly EPackage[]): Behavior {
  return Behavior.create();
}

/** How New fills in new objects: initializers that prepare, check and relate them. */
export function createInitialization(packages: readonly EPackage[]): Initialization {
  return Initialization.create();
}

/** What File > Import offers: importers that read other formats, such as CSV, into the document. */
export function createImporters(packages: readonly EPackage[]): Importer[] {
  return [];
}

/** What File > Export offers: exporters that write the document in other formats, such as CSV or HTML. */
export function createExporters(packages: readonly EPackage[]): Exporter[] {
  return [];
}

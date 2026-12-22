// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// What the browser generator needs to know of a model, read from a .genmodel, as the Java generator reads it through
// EMF, or from .ecore files alone, with the values EMF gives a GenModel it makes from them.
import { readFileSync } from "node:fs";
import { resolve } from "node:path";
import { fileURLToPath, pathToFileURL } from "node:url";
import {
  EClass,
  EPackage,
  EReference,
  ResourceSet,
  type EObject,
  type EStructuralFeature,
  type Resource,
} from "@emf-sapwood/core";
import { loadXmi } from "@emf-sapwood/xmi";
import { items } from "../annotations.ts";
import { loadEcore } from "../metamodels.ts";
import { isEObject } from "../path.ts";
import { GENMODEL_ECORE } from "./genmodel-ecore.ts";

/** The source of the GenModel annotation that holds the application's settings. */
export const APPLICATION_SOURCE = "http://www.humanfactor.com/vernacular/application";

/** How a feature shows in property sheets, as a GenFeature's `property` says. */
export type PropertyKind = "Editable" | "Readonly" | "None";

/** A feature's GenFeature: how it shows, and its property category. */
export interface FeatureInfo {
  readonly property: PropertyKind;
  readonly category: string | null;
}

/** A class's GenClass. */
export interface ClassInfo {
  readonly eClass: EClass;
  /** The GenClass's label feature, or the one EMF picks when it names none. */
  readonly labelFeature: EStructuralFeature | null;
  /** The class's name for people, as EMF formats it: `BookCopy` is `Book Copy`. */
  readonly formattedName: string;
  /** The GenFeatures of the class's features and its supertypes', where the model has them. */
  readonly features: ReadonlyMap<EStructuralFeature, FeatureInfo>;
}

/** A package's GenPackage. */
export interface PackageInfo {
  readonly ePackage: EPackage;
  readonly prefix: string;
  /** The package's file extensions, comma separated, as EMF gives them. */
  readonly fileExtensions: string;
  /** The `.ecore` file the package is read from. */
  readonly ecoreFile: string;
  /** The GenClasses, in the GenModel's order. */
  readonly classes: readonly ClassInfo[];
}

/** A model, as the browser generator needs it. */
export interface ApplicationModel {
  readonly modelName: string;
  /** The workspace path of the model's project, such as `/org.example.library`; null without a GenModel. */
  readonly modelProjectDirectory: string | null;
  /** The settings of the GenModel's application annotation, in its order, with blank values left out. */
  readonly settings: ReadonlyMap<string, string>;
  /** The packages with classifiers, nested ones after their parents. */
  readonly packages: readonly PackageInfo[];
}

/** Where to read a `.genmodel` from, and the workspace folder its `platform:/resource/` references are in. */
export interface ReadOptions {
  /** The folder `platform:/resource/` and `platform:/plugin/` URIs name projects in. */
  readonly workspace?: string;
}

let genModelPackage: Promise<EPackage> | null = null;

/** GenModel's metamodel, registered once. */
function genModelMetamodel(): Promise<EPackage> {
  genModelPackage ??= loadEcore([{ uri: "http://www.eclipse.org/emf/2002/GenModel", contents: GENMODEL_ECORE }])
    .then(([ePackage]) => ePackage);
  return genModelPackage;
}

/**
 * Reads a `.genmodel` and the `.ecore` files it names.
 * @throws Error naming the file that can't be read
 */
export async function readGenModel(file: string, options: ReadOptions = {}): Promise<ApplicationModel> {
  await genModelMetamodel();
  const set = new ResourceSet();
  const resource = set.createResource(pathToFileURL(resolve(file)).href);
  read(resource, readFileSync(file), file);
  const genModel = resource.contents.get(0) as EObject | undefined;
  if (genModel === undefined || genModel.eClass().name !== "GenModel") {
    throw new Error(`${file} is not a GenModel`);
  }
  const ecores = await loadReferencedEcores(genModel, options);
  resolveProxies(resource, ecores);

  const packages: PackageInfo[] = [];
  const visit = (genPackage: EObject): void => {
    const ePackage = genPackage.eGet("ecorePackage") as EPackage | null;
    if (ePackage === null || !(ePackage instanceof EPackage)) {
      throw new Error(`${file} names a package that can't be read`);
    }
    if (ePackage.eClassifiers.size > 0) {
      packages.push(packageInfo(genPackage, ePackage, ecoreFile(ePackage)));
    }
    items(genPackage.eGet("nestedGenPackages")).forEach((nested) => visit(nested as EObject));
  };
  items(genModel.eGet("genPackages")).forEach((genPackage) => visit(genPackage as EObject));
  const modelDirectory = text(genModel.eGet("modelDirectory"));
  return {
    modelName: text(genModel.eGet("modelName")) ?? "",
    modelProjectDirectory: modelDirectory === null ? null : projectOf(modelDirectory),
    settings: settings(genModel),
    packages,
  };
}

/**
 * Reads `.ecore` files as a model with no GenModel, with what EMF gives a GenModel it makes from them: the model is
 * named after the first package, each package's prefix is its name capitalized, and each feature shows as EMF sets it up.
 */
export async function readEcores(files: readonly string[], settingsByKey: ReadonlyMap<string, string> = new Map()):
  Promise<ApplicationModel> {
  const roots = await loadEcore(files.map((each) => ({ uri: pathToFileURL(resolve(each)).href, contents: readFileSync(each) })));
  const packages: PackageInfo[] = [];
  const visit = (ePackage: EPackage, file: string): void => {
    if (ePackage.eClassifiers.size > 0) {
      packages.push(packageInfo(null, ePackage, file));
    }
    items(ePackage.eSubpackages).forEach((nested) => visit(nested as EPackage, file));
  };
  roots.forEach((root, i) => visit(root, resolve(files[i])));
  return {
    modelName: capName(roots[0]?.name ?? "Model"),
    modelProjectDirectory: null,
    settings: new Map([...settingsByKey].filter(([, value]) => value.trim() !== "").map(([key, value]) => [key, value.trim()])),
    packages,
  };
}

function read(resource: Resource, contents: Uint8Array, file: string): void {
  try {
    loadXmi(resource, contents);
  } catch (e) {
    throw new Error(`${file} cannot be read: ${(e as Error).message}`, { cause: e });
  }
  if (resource.errors.length > 0) {
    throw new Error(`${file} cannot be read: ${resource.errors.map((each) => each.message).join("; ")}`);
  }
}

/** Reads every `.ecore` file the GenModel refers to, through loadEcore, so they refer to each other and to Ecore. */
async function loadReferencedEcores(genModel: EObject, options: ReadOptions): Promise<Map<string, EPackage>> {
  const files = new Map<string, string>();
  for (const object of [genModel, ...allContents(genModel)]) {
    for (const reference of object.eClass().eAllReferences) {
      if (reference.containment || reference.container || reference.derived || reference.transient) {
        continue;
      }
      for (const value of reference.many ? items(object.eGet(reference)) : [object.eGet(reference)]) {
        const uri = isEObject(value) && value.eIsProxy() ? value.eProxyURI()?.toString() : undefined;
        if (uri !== undefined) {
          const base = uri.split("#")[0];
          files.set(base, path(base, options));
        }
      }
    }
  }
  const bases = [...files.keys()];
  const roots = await loadEcore(bases.map((base) => ({ uri: base, contents: readFileSync(files.get(base)!) })));
  return new Map(bases.map((base, i) => [base, roots[i]]));
}

/** The file a URI names. */
function path(uri: string, options: ReadOptions): string {
  for (const scheme of ["platform:/resource/", "platform:/plugin/"]) {
    if (uri.startsWith(scheme)) {
      if (options.workspace === undefined) {
        throw new Error(`${uri} needs a workspace folder to be found in (--workspace)`);
      }
      return resolve(options.workspace, decodeURIComponent(uri.slice(scheme.length)));
    }
  }
  if (uri.startsWith("file:")) {
    return fileURLToPath(uri);
  }
  throw new Error(`${uri} can't be read: only files and platform URIs can`);
}

/** Puts each `.ecore` object in place of the GenModel's proxy to it. */
function resolveProxies(resource: Resource, ecores: ReadonlyMap<string, EPackage>): void {
  const target = (value: unknown): EObject | null => {
    if (!isEObject(value) || !value.eIsProxy()) {
      return null;
    }
    const [base, fragment] = (value.eProxyURI()?.toString() ?? "").split("#");
    const root = ecores.get(base);
    return root === undefined ? null : (root.eResource()?.getEObject(fragment ?? "/") ?? null);
  };
  for (const root of items(resource.contents)) {
    for (const object of [root as EObject, ...allContents(root as EObject)]) {
      for (const reference of object.eClass().eAllReferences) {
        if (reference.containment || reference.container || reference.derived || reference.transient || !reference.changeable) {
          continue;
        }
        const value = object.eGet(reference);
        if (reference.many) {
          const list = value as { set(index: number, value: unknown): void };
          items(value).forEach((each, i) => {
            const found = target(each);
            if (found !== null) {
              list.set(i, found);
            }
          });
        } else {
          const found = target(value);
          if (found !== null) {
            object.eSet(reference, found);
          }
        }
      }
    }
  }
}

function allContents(object: EObject): EObject[] {
  const all: EObject[] = [];
  const visit = (each: EObject): void => {
    for (const reference of each.eClass().eAllContainments) {
      for (const child of reference.many ? items(each.eGet(reference)) : [each.eGet(reference)]) {
        if (isEObject(child)) {
          all.push(child);
          visit(child);
        }
      }
    }
  };
  visit(object);
  return all;
}

function ecoreFile(ePackage: EPackage): string {
  const uri = ePackage.eResource()?.uri?.toString() ?? "";
  return uri.startsWith("file:") ? fileURLToPath(uri) : uri;
}

function packageInfo(genPackage: EObject | null, ePackage: EPackage, file: string): PackageInfo {
  const prefix = text(genPackage?.eGet("prefix")) ?? capName(ePackage.name ?? "");
  const extensions = text(genPackage?.eGet("fileExtensions"));
  const genClasses = new Map<EClass, EObject>();
  const genFeatures = new Map<EStructuralFeature, EObject>();
  for (const genClass of genPackage === null ? [] : items(genPackage.eGet("genClasses"))) {
    const eClass = (genClass as EObject).eGet("ecoreClass");
    if (eClass instanceof EClass) {
      genClasses.set(eClass, genClass as EObject);
    }
    for (const genFeature of items((genClass as EObject).eGet("genFeatures"))) {
      const feature = (genFeature as EObject).eGet("ecoreFeature") as EStructuralFeature | null;
      if (feature !== null) {
        genFeatures.set(feature, genFeature as EObject);
      }
    }
  }
  const classes: EClass[] = genPackage === null
    ? items(ePackage.eClassifiers).filter((each): each is EClass => each instanceof EClass)
    : [...genClasses.keys()];
  return {
    ePackage,
    prefix,
    fileExtensions: extensions === null ? prefix.toLowerCase() : extensions.replace(/\s*,\s*/g, ","),
    ecoreFile: file,
    classes: classes.map((eClass) => classInfo(eClass, genClasses.get(eClass) ?? null, genFeatures, prefix)),
  };
}

function classInfo(eClass: EClass, genClass: EObject | null, genFeatures: ReadonlyMap<EStructuralFeature, EObject>,
  prefix: string): ClassInfo {
  const features = new Map<EStructuralFeature, FeatureInfo>();
  for (const feature of eClass.eAllStructuralFeatures) {
    const genFeature = genFeatures.get(feature);
    features.set(feature, genFeature === undefined ? initialFeature(feature) : {
      property: literal(genFeature.eGet("property")) as PropertyKind,
      category: text(genFeature.eGet("propertyCategory")),
    });
  }
  const explicit = genClass?.eGet("labelFeature");
  const labelFeature = isEObject(explicit) ? ((explicit as EObject).eGet("ecoreFeature") as EStructuralFeature) : defaultLabelFeature(eClass);
  return { eClass, labelFeature, formattedName: format(eClass.name ?? "", " ", prefix), features };
}

/** How EMF sets a feature up in a GenModel it makes (GenFeatureImpl.initialize). */
function initialFeature(feature: EStructuralFeature): FeatureInfo {
  if (feature instanceof EReference && (feature.container || feature.containment)) {
    return { property: "None", category: null };
  }
  return { property: feature.changeable ? "Editable" : "Readonly", category: null };
}

/**
 * The label feature EMF picks when a GenClass names none (GenClassImpl.getLabelFeature): among the single-valued
 * attributes, `name`, else `id`, else one ending in `name`, else one with `name` in it, else the first.
 */
export function defaultLabelFeature(eClass: EClass): EStructuralFeature | null {
  let label: EStructuralFeature | null = null;
  const lower = (feature: EStructuralFeature): string => (feature.name ?? "").toLowerCase();
  for (const feature of eClass.eAllStructuralFeatures) {
    if (feature.isReference || feature.many || feature.name === null) {
      continue;
    }
    const name = lower(feature);
    if (name === "name") {
      label = feature;
    } else if (name === "id") {
      if (label === null || !lower(label).endsWith("name")) {
        label = feature;
      }
    } else if (name.endsWith("name")) {
      if (label === null || (!lower(label).endsWith("name") && lower(label) !== "id")) {
        label = feature;
      }
    } else if (name.includes("name")) {
      if (label === null || (!lower(label).includes("name") && lower(label) !== "id")) {
        label = feature;
      }
    } else if (label === null) {
      label = feature;
    }
  }
  return label;
}

/** A name for people, as EMF's CodeGenUtil.format writes it, without the prefix. */
export function format(name: string, separator: string, prefix: string | null): string {
  let rest = name;
  if (prefix !== null && rest.startsWith(prefix) && rest.length > prefix.length && isUpper(rest[prefix.length])) {
    rest = rest.slice(prefix.length);
  }
  const words = rest.length === 0 ? [] : parseName(rest, "_");
  let result = "";
  words.forEach((word, i) => {
    result += word;
    if (i < words.length - 1 && word.length > 1) {
      result += separator;
    }
  });
  return result.length === 0 && prefix !== null ? prefix : result;
}

/** EMF's CodeGenUtil.parseName: words split at case changes and at the separator. */
export function parseName(sourceName: string, separator: string): string[] {
  const result: string[] = [];
  let word = "";
  let lastIsLower = false;
  for (const c of sourceName) {
    if (isUpper(c) || (!lastIsLower && /\p{Nd}/u.test(c)) || c === separator) {
      if ((lastIsLower && word.length > 1) || (c === separator && word.length > 0)) {
        result.push(word);
        word = "";
      }
      lastIsLower = false;
    } else {
      if (!lastIsLower && word.length > 1) {
        const last = word[word.length - 1];
        result.push(word.slice(0, -1));
        word = last;
      }
      lastIsLower = true;
    }
    if (c !== separator) {
      word += c;
    }
  }
  result.push(word);
  return result;
}

function isUpper(c: string): boolean {
  return /\p{Lu}/u.test(c);
}

/** A name with its first letter in upper case, as EMF's capName gives it. */
export function capName(name: string): string {
  return name.length === 0 ? name : name[0].toUpperCase() + name.slice(1);
}

function settings(genModel: EObject): Map<string, string> {
  const found = new Map<string, string>();
  for (const annotation of items(genModel.eGet("genAnnotations"))) {
    if ((annotation as EObject).eGet("source") !== APPLICATION_SOURCE) {
      continue;
    }
    for (const detail of items((annotation as EObject).eGet("details"))) {
      const entry = detail as EObject;
      const key = text(entry.eGet("key"));
      const value = text(entry.eGet("value"));
      if (key !== null && value !== null && value.trim() !== "") {
        found.set(key, value.trim());
      }
    }
  }
  return found;
}

/** The project a workspace path is in: `/org.example/src` is in `/org.example`. */
function projectOf(path: string): string {
  const segments = path.split("/").filter((each) => each !== "");
  return segments.length === 0 ? path : "/" + segments[0];
}

function text(value: unknown): string | null {
  return typeof value === "string" ? value : null;
}

function literal(value: unknown): string {
  if (typeof value === "object" && value !== null) {
    const each = value as { literal?: unknown; name?: unknown };
    return String(each.literal ?? each.name);
  }
  return String(value);
}

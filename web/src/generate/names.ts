// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// The browser application's names and settings, as the Java generator's ApplicationNames and BrowserNames give them,
// so both fill the templates with the same values.
import { EClass } from "@emf-sapwood/core";
import type { ApplicationModel, ClassInfo, PackageInfo } from "./model.ts";
import type { TemplateValues } from "./template.ts";

/** The settings the GenModel's application annotation can hold. */
export const SETTINGS = ["cdo", "extension", "itemProviders", "name", "offline", "packageName", "pluginId",
  "projectDirectory", "rootClass", "validation", "webCheckouts", "webProjectDirectory", "webVellum"] as const;

/** A setting, or undefined for none. */
export function setting(model: ApplicationModel, key: string): string | undefined {
  return model.settings.get(key);
}

/** What's wrong with the settings, and whether the model has a root class, in the Java generator's words. */
export function problems(model: ApplicationModel): string[] {
  const found: string[] = [];
  for (const key of model.settings.keys()) {
    if (!(SETTINGS as readonly string[]).includes(key)) {
      found.push(`Unknown application setting '${key}'. The settings are ${SETTINGS.join(", ")}.`);
    }
  }
  check(found, model, "itemProviders", "generated", "reflective");
  check(found, model, "validation", "annotations", "generated", "none");
  check(found, model, "cdo", "true", "false");
  check(found, model, "offline", "true", "false");
  if (setting(model, "offline") === "true" && setting(model, "cdo") !== "true") {
    found.push("The application setting offline is for models on a CDO server; set cdo to 'true' too.");
  }
  check(found, model, "webVellum", "true", "false");
  if (rootClass(model) === null) {
    const configured = setting(model, "rootClass");
    found.push(configured !== undefined ? `The root class ${configured} is not a class of this GenModel.`
      : "This GenModel has no class that can be the root of a document. Set rootClass.");
  }
  return found;
}

function check(found: string[], model: ApplicationModel, key: string, ...allowed: string[]): void {
  const value = setting(model, key);
  if (value !== undefined && !allowed.includes(value)) {
    found.push(`The application setting ${key} is '${value}'; it must be one of ${allowed.join(", ")}.`);
  }
}

/** The application's name, shown in its title. */
export function applicationName(model: ApplicationModel): string {
  return setting(model, "name") ?? model.modelName;
}

/** The packages whose classes the application shows. */
export function packages(model: ApplicationModel): PackageInfo[] {
  return model.packages.filter((each) => each.classes.length > 0);
}

/**
 * The class a document holds one of: the rootClass setting, or else the first concrete class no containment reference
 * can hold, preferring one with containment references of its own; null if there is none.
 */
export function rootClass(model: ApplicationModel): { readonly info: ClassInfo; readonly pkg: PackageInfo } | null {
  const classes = model.packages.flatMap((pkg) => pkg.classes.map((info) => ({ info, pkg })));
  const configured = setting(model, "rootClass");
  if (configured !== undefined) {
    return classes.find(({ info }) => info.eClass.name === configured) ?? null;
  }
  let fallback: { info: ClassInfo; pkg: PackageInfo } | null = null;
  for (const each of classes) {
    const eClass = each.info.eClass;
    if (eClass.abstract || eClass.interface || eClass.instanceClassName === "java.util.Map$Entry"
      || containable(eClass, classes.map(({ info }) => info.eClass))) {
      continue;
    }
    if (eClass.eAllContainments.length > 0) {
      return each;
    }
    fallback ??= each;
  }
  return fallback;
}

function containable(eClass: EClass, classes: readonly EClass[]): boolean {
  return classes.some((owner) => owner.eReferences.some((reference) =>
    reference.containment && reference.eReferenceType !== null && reference.eReferenceType.isSuperTypeOf(eClass)));
}

/** The root class's package, or else the first with classes. */
export function rootPackage(model: ApplicationModel): PackageInfo | null {
  return rootClass(model)?.pkg ?? packages(model)[0] ?? null;
}

/** The prefix of the application's names, such as `Library`. */
export function prefix(model: ApplicationModel): string {
  return rootPackage(model)?.prefix ?? model.modelName.replace(/\W/g, "");
}

/** The file extension of the application's documents, without a dot. */
export function extension(model: ApplicationModel): string {
  const configured = setting(model, "extension");
  if (configured !== undefined) {
    return configured.startsWith(".") ? configured.slice(1) : configured;
  }
  const extensions = rootPackage(model)?.fileExtensions;
  return extensions === undefined || extensions.trim() === "" ? model.modelName.toLowerCase()
    : extensions.split(",")[0].trim();
}

/** Whether the application validates its model. */
export function validates(model: ApplicationModel): boolean {
  return setting(model, "validation") !== "none";
}

/** The workspace path of the desktop application's project, such as `/org.example.library.app`; null without one. */
export function desktopProjectDirectory(model: ApplicationModel): string | null {
  const configured = setting(model, "projectDirectory");
  if (configured !== undefined) {
    return configured.startsWith("/") ? configured : "/" + configured;
  }
  return model.modelProjectDirectory === null ? null : model.modelProjectDirectory + ".app";
}

/** The workspace path of the browser application's folder, such as `/org.example.library.web`; null without one. */
export function webProjectDirectory(model: ApplicationModel): string | null {
  const configured = setting(model, "webProjectDirectory");
  if (configured !== undefined) {
    return configured.startsWith("/") ? configured : "/" + configured;
  }
  return model.modelProjectDirectory === null ? null : model.modelProjectDirectory + ".web";
}

/** Whether the browser application works offline on a Vellum server. */
export function vellum(model: ApplicationModel): boolean {
  return setting(model, "webVellum") === "true";
}

/** The folder of Vernacular's and Bindery's checkouts, without a trailing slash; null to use npm. */
export function checkouts(model: ApplicationModel): string | null {
  const configured = setting(model, "webCheckouts");
  return configured === undefined ? null : configured.replace(/\/+$/, "");
}

/** The npm package name of an application in a folder of this name. */
export function npmName(folder: string): string {
  const name = folder.toLowerCase().replace(/[^a-z0-9._-]/g, "-").replace(/^[._]+/, "");
  return name === "" ? "application" : name;
}

/** The name of the application's script, such as `library` for `library.js`. */
export function scriptName(model: ApplicationModel): string {
  const name = prefix(model).toLowerCase().replace(/[^a-z0-9_-]/g, "");
  return name === "" ? "application" : name;
}

/** The name of the Vernacular model file of a package, such as `library.vernacular`. */
export function presentationFile(pkg: PackageInfo): string {
  return `${pkg.ePackage.name}.vernacular`;
}

/**
 * The values the templates are filled in with.
 * @param folder the name of the application's folder
 * @param ecoreSources where each package's Ecore file is, relative to the application's folder, in packages' order
 * @param modelFiles the folder of the Vernacular model files, relative to the application's folder
 */
export function values(model: ApplicationModel, versions: Readonly<Record<string, string>>, folder: string,
  ecoreSources: readonly string[], modelFiles: string): TemplateValues {
  const name = applicationName(model);
  const root = rootClass(model);
  if (root === null) {
    throw new Error(`${model.modelName} has no root class`);
  }
  const folders = checkouts(model);
  const npm = npmName(folder);
  return {
    ...versions,
    name,
    nameJs: js(name),
    nameHtml: html(name),
    genModel: model.modelName,
    genModelJs: js(model.modelName),
    prefix: prefix(model),
    npmName: npm,
    preferencesKey: npm,
    script: scriptName(model),
    documentName: `${prefix(model)}.${extension(model)}`,
    rootClass: root.info.eClass.name ?? "",
    rootNsURI: js(root.pkg.ePackage.nsURI ?? ""),
    validation: validates(model),
    vellum: vellum(model),
    checkouts: folders !== null,
    vernacularWeb: folders === null ? `^${versions.vernacularWebVersion}` : js(`file:${folders}/vernacular/web`),
    binderyWeb: folders === null ? `^${versions.binderyWebVersion}` : js(`file:${folders}/bindery/web`),
    binderyWebVellum: folders === null ? `^${versions.binderyWebVersion}` : js(`file:${folders}/bindery/web-vellum`),
    packages: packages(model).map((pkg, i) => ({
      ecore: js(ecoreSources[i].slice(ecoreSources[i].lastIndexOf("/") + 1)),
      ecoreSource: js(ecoreSources[i]),
      vernacular: js(presentationFile(pkg)),
    })),
    modelFiles: js(modelFiles),
  };
}

/** Text for a JavaScript or JSON string in double quotes. */
export function js(text: string): string {
  let out = "";
  for (const c of text) {
    switch (c) {
      case "\\": out += "\\\\"; break;
      case "\"": out += "\\\""; break;
      case "\n": out += "\\n"; break;
      case "\r": out += "\\r"; break;
      case "\t": out += "\\t"; break;
      default:
        out += c.charCodeAt(0) < 0x20 ? `\\u${c.charCodeAt(0).toString(16).padStart(4, "0")}` : c;
    }
  }
  return out;
}

/** Text for HTML. */
export function html(text: string): string {
  return text.replaceAll("&", "&amp;").replaceAll("<", "&lt;").replaceAll(">", "&gt;").replaceAll("\"", "&quot;");
}

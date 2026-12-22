// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// The starter Vernacular model file of a package, written as the Java generator's vernacular.jet writes it.
import { EAttribute, EReference, type EStructuralFeature } from "@emf-sapwood/core";
import type { ClassInfo, PackageInfo } from "./model.ts";

/** What the starter says of a class: its label, its table's columns and its wizard's pages. */
export interface StarterEntry {
  readonly name: string;
  readonly label: string | null;
  readonly columns: readonly string[];
  readonly pages: readonly { readonly title: string; readonly features: readonly string[] }[];
}

/** The classes the starter names, in the GenModel's order: concrete classes with a label, columns or pages. */
export function entries(pkg: PackageInfo): StarterEntry[] {
  return pkg.classes
    .filter((info) => !info.eClass.interface && !info.eClass.abstract)
    .map(entry)
    .filter((each) => each.label !== null || each.columns.length > 0 || each.pages.length > 0);
}

function entry(info: ClassInfo): StarterEntry {
  const label = info.labelFeature === null ? null : `{${info.labelFeature.name}}`;
  const columns: string[] = [];
  const uncategorized: string[] = [];
  const byCategory = new Map<string, string[]>();
  for (const [feature, { property, category }] of info.features) {
    if (property === "None" || !stored(feature)) {
      continue;
    }
    columns.push(feature.name ?? "");
    if (category === null || category.trim() === "") {
      uncategorized.push(feature.name ?? "");
    } else {
      const key = category.trim();
      byCategory.set(key, [...(byCategory.get(key) ?? []), feature.name ?? ""]);
    }
  }
  const pages: { title: string; features: string[] }[] = [];
  if (byCategory.size > 0) {
    if (uncategorized.length > 0) {
      pages.push({ title: info.formattedName, features: uncategorized });
    }
    byCategory.forEach((features, title) => pages.push({ title, features }));
  }
  return { name: info.eClass.name ?? "", label, columns, pages };
}

/** Whether a feature is stored with the object and can be shown in a column and filled in. */
function stored(feature: EStructuralFeature): boolean {
  return feature.changeable && !feature.derived && !feature.transient && !feature.volatile && !feature.many
    && (feature instanceof EAttribute || (feature instanceof EReference && !feature.containment && !feature.container));
}

/** A package's model version, the last segment of its nsURI if it is a version, or null. */
export function modelVersion(pkg: PackageInfo): string | null {
  const nsURI = pkg.ePackage.nsURI ?? "";
  const slash = nsURI.lastIndexOf("/");
  return slash > 0 && /^\d+(\.\d+)*$/.test(nsURI.slice(slash + 1)) ? nsURI.slice(slash + 1) : null;
}

/** The package URI a Vernacular model file names: the package's nsURI without its model version. */
export function presentationPackageURI(pkg: PackageInfo): string {
  const nsURI = pkg.ePackage.nsURI ?? "";
  return modelVersion(pkg) === null ? nsURI : nsURI.slice(0, nsURI.lastIndexOf("/"));
}

/** Text for an XML attribute value. */
function xml(text: string): string {
  return text.replaceAll("&", "&amp;").replaceAll("<", "&lt;").replaceAll("\"", "&quot;");
}

/** The starter model file of a package. */
export function starterFile(pkg: PackageInfo): string {
  const version = modelVersion(pkg);
  const out: string[] = [
    `<?xml version="1.0" encoding="UTF-8"?>`,
    `<!--`,
    `  The presentation of ${pkg.ePackage.name}, written out from the GenModel once and never`,
    `  overwritten: change it here. Each class's label shows its label feature, its table lists the`,
    `  features that have properties, and features with a property category go on wizard pages by`,
    `  category. See the README's "Where each customization goes" for what else a class can declare.`,
    `-->`,
    `<vernacular:VernacularModel xmi:version="2.0" xmlns:xmi="http://www.omg.org/XMI"`,
    `    xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"`,
    `    xmlns:vernacular="http://www.humanfactor.com/vernacular/file/1.0"`,
    `    packageURI="${xml(presentationPackageURI(pkg))}"${version !== null ? ` modelVersion="${version}"` : ""}>`,
  ];
  const classes = entries(pkg);
  for (const each of classes.filter(({ label }) => label !== null)) {
    out.push(`  <language name="${xml(each.name)}" label="${xml(each.label!)}"/>`);
  }
  for (const each of classes.filter(({ pages }) => pages.length > 0)) {
    out.push(`  <forms name="${xml(each.name)}">`);
    for (const page of each.pages) {
      out.push(`    <wizard title="${xml(page.title)}">`);
      page.features.forEach((feature) => out.push(`      <features>${xml(feature)}</features>`));
      out.push(`    </wizard>`);
    }
    out.push(`  </forms>`);
  }
  for (const each of classes.filter(({ columns }) => columns.length > 0)) {
    out.push(`  <tables name="${xml(each.name)}">`, `    <columns xsi:type="vernacular:LabelColumn"/>`);
    each.columns.forEach((column) => out.push(`    <columns xsi:type="vernacular:FeatureColumn" feature="${xml(column)}"/>`));
    out.push(`  </tables>`);
  }
  out.push(
    `  <!-- An example preference, used by nothing yet, to show the form: it appears under`,
    `       Window > Preferences, and a condition or label template reads it as $example.`,
    `       Rename it and use it, or delete it. -->`,
    `  <preferences name="example" type="boolean" defaultValue="false" label="Example setting"/>`,
    `</vernacular:VernacularModel>`,
  );
  return out.join("\n") + "\n";
}

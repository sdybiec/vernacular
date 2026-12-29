// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// The packages a model is made of, as the desktop's ModelPackages: nested in one Ecore file, or in files of their own.
import { type EFactory, EClass, EcorePackage, EPackage, type EObject } from "@emf-sapwood/core";
import { items } from "./annotations.ts";

/** For each package, those known to use it, which it can't tell itself. */
const users = new WeakMap<EPackage, Set<WeakRef<EPackage>>>();

/** A package's outermost package's tree, then every other package its classes use; without Ecore. */
class Scope {
  readonly packages = new Set<EPackage>();
  readonly #pending: EPackage[] = [];

  add(ePackage: EPackage | null): void {
    if (ePackage === null || ePackage === EcorePackage) {
      return;
    }
    let root = ePackage;
    for (let up = superPackage(root); up !== null; up = superPackage(up)) {
      root = up;
    }
    const tree = [root];
    while (tree.length > 0) {
      const next = tree.shift()!;
      if (!this.packages.has(next)) {
        this.packages.add(next);
        this.#pending.push(next);
        tree.push(...(items(next.eSubpackages) as EPackage[]));
      }
    }
  }

  follow(): void {
    while (this.#pending.length > 0) {
      for (const eClass of classesIn(this.#pending.shift()!)) {
        eClass.eAllSuperTypes.forEach((superType) => this.add(superType.ePackage));
        eClass.eAllReferences.forEach((reference) => this.add(reference.eReferenceType?.ePackage ?? null));
      }
    }
  }

  /** Adds the packages that use any of these: of several versions of one, the newest. */
  addUsers(): void {
    const newest = new Map<string, EPackage>();
    for (const used of [...this.packages]) {
      for (const each of users.get(used) ?? []) {
        const user = each.deref();
        if (user !== undefined && !this.packages.has(user)) {
          const [base, version] = versioned(user);
          const other = newest.get(base);
          if (other === undefined || isNewer(version, versioned(other)[1])) {
            newest.set(base, user);
          }
        }
      }
    }
    newest.forEach((each) => this.add(each));
    this.follow();
  }
}

/**
 * Every package of a model, given any of its packages that uses the others: those nested in the same outermost
 * package, and those that their classes refer to or extend, in other Ecore files too. Ecore itself is left out.
 */
export function modelPackages(ePackage: EPackage): EPackage[] {
  const scope = new Scope();
  scope.add(ePackage);
  scope.follow();
  return [...scope.packages];
}

/**
 * Records that a package uses the others of its model, so that they find it: a path such as `^(Library).name` can
 * then be read from a person in a package of its own. `loadEcore`, documents and behaviors do it for the packages
 * they are given; do it for the outermost package of a model made in code or generated.
 */
export function connectPackages(ePackage: EPackage): void {
  for (const used of modelPackages(ePackage)) {
    if (used === ePackage) {
      continue;
    }
    let known = users.get(used);
    if (known === undefined) {
      users.set(used, known = new Set());
    }
    if (![...known].some((each) => each.deref() === ePackage)) {
      known.add(new WeakRef(ePackage));
    }
  }
}

/** The packages of some classes' model, those that use the classes' packages included. @internal */
export function packagesAround(classes: Iterable<EClass>): Set<EPackage> {
  const scope = new Scope();
  for (const eClass of classes) {
    scope.add(eClass.ePackage);
  }
  scope.follow();
  scope.addUsers();
  return scope.packages;
}

/** The classes of a package's model, its own first. */
export function modelClasses(ePackage: EPackage): EClass[] {
  return [...new Set([ePackage, ...modelPackages(ePackage)])].flatMap(classesIn);
}

/**
 * Finds a class by name from a package: its own, or else the only one of that name in the rest of its model. A name
 * that several other packages have is written with its package's name, as `person.Person`; any class can be.
 * @throws Error if several packages have a class of the name
 */
export function findClass(from: EPackage, name: string): EClass | null {
  const own = from.getEClassifier(name);
  if (own instanceof EClass) {
    return own;
  }
  const dot = name.lastIndexOf(".");
  const qualifier = dot < 0 ? null : name.slice(0, dot);
  const found = modelClasses(from).filter((each) => each.name === name.slice(dot + 1)
    && (qualifier === null || each.ePackage?.name === qualifier));
  if (found.length > 1) {
    throw new Error(`several packages have a class '${name}': write ${found.map(qualifiedName).join(" or ")}`);
  }
  return found[0] ?? null;
}

/** A class and its subclasses in any package of the model, those of its own package first. */
export function withSubclasses(type: EClass, scope: Iterable<EPackage> = packagesAround([type])): EClass[] {
  // Any class is an EObject, so its subclasses would say nothing.
  if (type.ePackage === null || type.ePackage === EcorePackage) {
    return [type];
  }
  const all = [...new Set([type.ePackage, ...scope])].flatMap(classesIn).filter((each) => type.isSuperTypeOf(each));
  return all.includes(type) ? all : [type, ...all];
}

/** The classes whose objects can be below an object of a class: its containments' types and their subclasses. */
export function descendants(rootType: EClass): EClass[] {
  const scope = packagesAround([rootType]);
  const found = new Set<EClass>();
  const queue = [rootType];
  while (queue.length > 0) {
    for (const containment of queue.shift()!.eAllContainments) {
      const type = containment.eReferenceType;
      for (const candidate of type === null ? [] : [type, ...withSubclasses(type, scope)]) {
        if (!found.has(candidate)) {
          found.add(candidate);
          queue.push(candidate);
        }
      }
    }
  }
  return [...found];
}

/** A package's own classes. @internal */
export function classesIn(ePackage: EPackage): EClass[] {
  return items(ePackage.eClassifiers).filter((each): each is EClass => each instanceof EClass);
}

/** The package a package is nested in, or null. @internal */
export function superPackage(ePackage: EPackage): EPackage | null {
  const container: EObject | null = ePackage.eContainer();
  return container instanceof EPackage ? container : null;
}

function qualifiedName(eClass: EClass): string {
  return `${eClass.ePackage?.name}.${eClass.name}`;
}

/** A package's nsURI without its version, and its version. */
function versioned(ePackage: EPackage): [string, number[]] {
  const nsURI = ePackage.nsURI ?? "";
  const match = /^(.+)\/(\d+(?:\.\d+)*)$/.exec(nsURI);
  return match === null ? [nsURI, []] : [match[1], match[2].split(".").map(Number)];
}

function isNewer(version: readonly number[], than: readonly number[]): boolean {
  for (let i = 0; i < Math.max(version.length, than.length); i++) {
    const difference = (version[i] ?? 0) - (than[i] ?? 0);
    if (difference !== 0) {
      return difference > 0;
    }
  }
  return false;
}

export function factoryOf(ePackage: EPackage): EFactory | null {
  return (ePackage.eGet("eFactoryInstance") as EFactory | null) ?? null;
}

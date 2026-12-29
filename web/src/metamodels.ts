// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// Reading `.ecore` files into packages Sapwood can make objects of.
import { EPackage, globalRegistry, PackageRegistry, ResourceSet, type EObject } from "@emf-sapwood/core";
import { loadXmi } from "@emf-sapwood/xmi";
import { items } from "./annotations.ts";
import { isEObject } from "./path.ts";
import { installConversions } from "./days.ts";
import { connectPackages } from "./packages.ts";

/** The text or bytes of an `.ecore` file, and the URI it is read from. */
export interface EcoreSource {
  readonly uri: string;
  readonly contents: string | Uint8Array;
}

/**
 * Reads `.ecore` files, resolves their references to one another and to Ecore's own types, and registers their packages
 * in `registry` (Sapwood's global registry unless another is given). Returns the root package of each file, in order. Days,
 * data types whose Java class is `java.time.LocalDate`, are read and written without a conversion of the application's.
 * @throws Error naming the file and what Sapwood reported, if one can't be read
 */
export async function loadEcore(sources: readonly EcoreSource[], registry: PackageRegistry = globalRegistry): Promise<EPackage[]> {
  const set = new ResourceSet();
  const resources = sources.map((source) => {
    const resource = set.createResource(source.uri);
    try {
      loadXmi(resource, source.contents);
    } catch (e) {
      throw new Error(`${source.uri} cannot be read: ${(e as Error).message}`, { cause: e });
    }
    if (resource.errors.length > 0) {
      throw new Error(`${source.uri} cannot be read: ${resource.errors.map((each) => each.message).join("; ")}`);
    }
    return resource;
  });
  await set.resolveAll();
  // References to Ecore's own types, and to packages registered earlier, stay proxies after resolveAll: Sapwood's
  // resource set doesn't look up registered packages when it resolves (Bindery's web package does the same).
  for (const resource of resources) {
    for (const root of items(resource.contents)) {
      resolveRegistered(root as EObject, registry);
    }
  }
  const packages = resources.map((resource, i) => {
    const root = resource.contents.get(0);
    if (!(root instanceof EPackage)) {
      throw new Error(`${sources[i].uri} is not an Ecore package`);
    }
    return root;
  });
  packages.forEach((ePackage) => {
    registry.register(ePackage);
    connectPackages(ePackage);
    installConversions(ePackage);
  });
  return packages;
}

function resolveRegistered(object: EObject, registry: PackageRegistry): void {
  const target = (value: unknown): EObject | null => {
    if (!isEObject(value) || !value.eIsProxy()) {
      return null;
    }
    const uri = value.eProxyURI()?.toString();
    return uri === undefined ? null : (registry.getEObject(uri) ?? globalRegistry.getEObject(uri));
  };
  for (const reference of object.eClass().eAllReferences) {
    if (reference.containment || reference.derived || reference.transient || !reference.changeable) {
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
  object.eContents().forEach((child) => resolveRegistered(child, registry));
}

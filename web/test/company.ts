// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// A model with keys, made afresh for each test so each can have settings of its own, as the desktop's CompanyModel.
import { create, type EAttribute, type EClass, type EList, type EObject, type EReference } from "@emf-sapwood/core";
import { loadEcore } from "../src/metamodels.ts";

let models = 0;

const STRING = 'eType="ecore:EDataType http://www.eclipse.org/emf/2002/Ecore#//EString"';

/** Key settings on a reference, as `emf/conflict` annotations. */
function annotation(details: Record<string, string>): string {
  return `<eAnnotations source="http://humanfactor.com/emf/conflict">${Object.entries(details)
    .map(([key, value]) => `<details key="${key}" value="${value}"/>`).join("")}</eAnnotations>`;
}

/**
 * Company (departments, team with eKeys badge) > Department (name, employees with eKeys first and last) > Employee, with
 * the settings given for `departments`, `team` and `employees`.
 */
export async function company(settings: Partial<Record<"departments" | "team" | "employees", Record<string, string>>> = {}) {
  const uri = `mem:/company-${++models}.ecore`;
  const of = (name: keyof typeof settings) => settings[name] === undefined ? "" : annotation(settings[name]);
  const [ePackage] = await loadEcore([{ uri, contents: `<?xml version="1.0" encoding="UTF-8"?>
<ecore:EPackage xmi:version="2.0" xmlns:xmi="http://www.omg.org/XMI" xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
    xmlns:ecore="http://www.eclipse.org/emf/2002/Ecore" name="company" nsURI="http://test/${models}/company" nsPrefix="company">
  <eClassifiers xsi:type="ecore:EClass" name="Company">
    <eStructuralFeatures xsi:type="ecore:EReference" name="departments" upperBound="-1" eType="#//Department" containment="true">${of("departments")}</eStructuralFeatures>
    <eStructuralFeatures xsi:type="ecore:EReference" name="team" upperBound="-1" eType="#//Employee" eKeys="#//Employee/badge">${of("team")}</eStructuralFeatures>
  </eClassifiers>
  <eClassifiers xsi:type="ecore:EClass" name="Department">
    <eStructuralFeatures xsi:type="ecore:EAttribute" name="name" ${STRING}/>
    <eStructuralFeatures xsi:type="ecore:EReference" name="employees" upperBound="-1" eType="#//Employee" containment="true" eKeys="#//Employee/first #//Employee/last">${of("employees")}</eStructuralFeatures>
  </eClassifiers>
  <eClassifiers xsi:type="ecore:EClass" name="Employee">
    <eStructuralFeatures xsi:type="ecore:EAttribute" name="first" ${STRING}/>
    <eStructuralFeatures xsi:type="ecore:EAttribute" name="last" ${STRING}/>
    <eStructuralFeatures xsi:type="ecore:EAttribute" name="badge" ${STRING}/>
  </eClassifiers>
</ecore:EPackage>` }]);
  const type = (name: string) => ePackage.getEClassifier(name) as EClass;
  const list = (owner: EObject, feature: string) => owner.eGet(feature) as EList<EObject>;
  const make = (name: string, values: Record<string, unknown>, feature?: string, children: EObject[] = []) => {
    const object = create(type(name));
    Object.entries(values).forEach(([key, value]) => object.eSet(key, value));
    children.forEach((child) => list(object, feature!).add(child));
    return object;
  };
  /** What Vellum's server derives from a registered metamodel, in its codec's form: here, the list with two keys. */
  const schema = () => {
    const field = (n: string, k: "ATTRIBUTE" | "REFERENCE", up: number, t: string, extra = {}) => ({
      n, k, lo: 0, up, m: up !== 1, t, vk: "UNCHECKED", el: [], hd: false, un: false, rt: k === "ATTRIBUTE" ? null : t, ...extra,
    });
    const text = (...names: string[]) => names.map((name) => field(name, "ATTRIBUTE", 1, "EString"));
    const described = (n: string, f: ReturnType<typeof field>[]) => ({ n, ab: false, ct: [n], df: f.map((each) => each.n), f });
    return {
      mm: ePackage.nsURI,
      c: [
        described("Company", [field("departments", "REFERENCE", -1, "Department", { cn: true, uq: true }),
          field("team", "REFERENCE", -1, "Employee", { uq: true })]),
        described("Department", [...text("name"),
          field("employees", "REFERENCE", -1, "Employee", { cn: true, uq: true, ek: ["first", "last"] })]),
        described("Employee", text("first", "last", "badge")),
      ],
      a: [],
    };
  };
  return {
    ePackage,
    schema,
    type,
    list,
    reference: (owner: string, name: string) => type(owner).getEStructuralFeature(name) as EReference,
    key: (owner: string, name: string) => type(owner).getEStructuralFeature(name) as EAttribute,
    employee: (first: string | null, last: string | null, badge: string | null = null) =>
      make("Employee", { ...first === null ? {} : { first }, ...last === null ? {} : { last }, ...badge === null ? {} : { badge } }),
    department: (name: string | null, ...staff: EObject[]) => make("Department", name === null ? {} : { name }, "employees", staff),
    company: (...departments: EObject[]) => make("Company", {}, "departments", departments),
  };
}

export type Company = Awaited<ReturnType<typeof company>>;

// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// A small shop model for behavior tests, loaded afresh for each test so each installs its behavior on its own copy.
import { create, type EClass, type EObject } from "@emf-sapwood/core";
import { loadEcore } from "../src/metamodels.ts";

export const ECORE = (nsURI: string) => `<?xml version="1.0" encoding="UTF-8"?>
<ecore:EPackage xmi:version="2.0" xmlns:xmi="http://www.omg.org/XMI" xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
    xmlns:ecore="http://www.eclipse.org/emf/2002/Ecore" name="shop" nsURI="${nsURI}" nsPrefix="shop">
  <eClassifiers xsi:type="ecore:EClass" name="Store">
    <eOperations name="addItem" eType="#//Item">
      <eParameters name="name" lowerBound="1" eType="ecore:EDataType http://www.eclipse.org/emf/2002/Ecore#//EString"/>
      <eParameters name="price" eType="ecore:EDataType http://www.eclipse.org/emf/2002/Ecore#//EInt"/>
    </eOperations>
    <eOperations name="clear"/>
    <eOperations name="label" eType="ecore:EDataType http://www.eclipse.org/emf/2002/Ecore#//EString">
      <eParameters name="size" eType="#//Size"/>
      <eParameters name="favorite" eType="#//Item"/>
    </eOperations>
    <eOperations name="addAll">
      <eParameters name="names" upperBound="-1" eType="ecore:EDataType http://www.eclipse.org/emf/2002/Ecore#//EString"/>
    </eOperations>
    <eStructuralFeatures xsi:type="ecore:EAttribute" name="name" eType="ecore:EDataType http://www.eclipse.org/emf/2002/Ecore#//EString"/>
    <eStructuralFeatures xsi:type="ecore:EReference" name="items" upperBound="-1" eType="#//Item" containment="true"/>
    <eStructuralFeatures xsi:type="ecore:EAttribute" name="itemCount" eType="ecore:EDataType http://www.eclipse.org/emf/2002/Ecore#//EInt"
        changeable="false" volatile="true" transient="true" derived="true"/>
    <eStructuralFeatures xsi:type="ecore:EReference" name="expensive" upperBound="-1" eType="#//Item"
        changeable="false" volatile="true" transient="true" derived="true"/>
    <eStructuralFeatures xsi:type="ecore:EAttribute" name="total" eType="ecore:EDataType http://www.eclipse.org/emf/2002/Ecore#//EInt"
        changeable="false" volatile="true" transient="true" derived="true">
      <eAnnotations source="http://www.humanfactor.com/vernacular/model">
        <details key="dependsOn" value="items.price"/>
      </eAnnotations>
    </eStructuralFeatures>
  </eClassifiers>
  <eClassifiers xsi:type="ecore:EClass" name="Item">
    <eStructuralFeatures xsi:type="ecore:EAttribute" name="name" eType="ecore:EDataType http://www.eclipse.org/emf/2002/Ecore#//EString"/>
    <eStructuralFeatures xsi:type="ecore:EAttribute" name="price" eType="ecore:EDataType http://www.eclipse.org/emf/2002/Ecore#//EInt"/>
    <eStructuralFeatures xsi:type="ecore:EAttribute" name="code" eType="#//Code"/>
    <eStructuralFeatures xsi:type="ecore:EReference" name="related" eType="#//Item"/>
    <eStructuralFeatures xsi:type="ecore:EAttribute" name="tags" upperBound="-1" eType="ecore:EDataType http://www.eclipse.org/emf/2002/Ecore#//EString"/>
    <eStructuralFeatures xsi:type="ecore:EAttribute" name="label" eType="ecore:EDataType http://www.eclipse.org/emf/2002/Ecore#//EString"
        changeable="false" volatile="true" transient="true" derived="true"/>
  </eClassifiers>
  <eClassifiers xsi:type="ecore:EClass" name="Gift" eSuperTypes="#//Item"/>
  <eClassifiers xsi:type="ecore:EDataType" name="Code" instanceClassName="org.example.Code"/>
  <eClassifiers xsi:type="ecore:EEnum" name="Size">
    <eLiterals name="SMALL"/>
    <eLiterals name="LARGE" value="1"/>
  </eClassifiers>
</ecore:EPackage>
`;

let models = 0;

/** A fresh copy of the shop model, so each test installs its behavior on packages of its own. */
export async function shop() {
  const nsURI = `http://example.org/shop/${++models}`;
  const [ePackage] = await loadEcore([{ uri: `mem:/shop${models}.ecore`, contents: ECORE(nsURI) }]);
  const eClass = (name: string) => ePackage.getEClassifier(name) as EClass;
  const feature = (owner: string, name: string) => eClass(owner).getEStructuralFeature(name)!;
  const store = eClass("Store");
  const item = eClass("Item");
  const f = {
    items: feature("Store", "items"),
    itemCount: feature("Store", "itemCount"),
    expensive: feature("Store", "expensive"),
    total: feature("Store", "total"),
    name: feature("Item", "name"),
    price: feature("Item", "price"),
    code: feature("Item", "code"),
    label: feature("Item", "label"),
  };
  const makeItem = (name: string, price: number, eClassOf: EClass = item) => {
    const made = create(eClassOf);
    made.eSet("name", name);
    made.eSet("price", price);
    return made;
  };
  return { ePackage, nsURI, eClass, store, item, gift: eClass("Gift"), f, makeItem };
}

export type Shop = Awaited<ReturnType<typeof shop>>;

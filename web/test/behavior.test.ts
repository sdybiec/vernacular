// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// Behavior written in code, as the desktop's: derived values computed on read and followed by the dependency
// engine, conversions for data types Sapwood doesn't know, and a document that installs its behavior first.
import assert from "node:assert/strict";
import { test } from "node:test";
import {
  BasicEObject,
  create,
  EClass,
  EDataType,
  EEnum,
  MemoryURIHandler,
  ResourceSet,
  setInstanceConstructor,
  type EFactory,
  type EList,
  type EObject,
  type EPackage,
  type EStructuralFeature,
} from "@emf-sapwood/core";
import { loadXmi, saveXmi } from "@emf-sapwood/xmi";
import { EDocumentEngines, XmiDocumentEngine } from "@humanfactor/bindery-web";
import { Behavior, derivedDependencies } from "../src/behavior.ts";
import { ChangeBatches, Dependencies } from "../src/dependencies.ts";
import { VernacularDocument } from "../src/document.ts";
import { loadEcore } from "../src/metamodels.ts";
import { ModelPath } from "../src/path.ts";

const ECORE = (nsURI: string) => `<?xml version="1.0" encoding="UTF-8"?>
<ecore:EPackage xmi:version="2.0" xmlns:xmi="http://www.omg.org/XMI" xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
    xmlns:ecore="http://www.eclipse.org/emf/2002/Ecore" name="shop" nsURI="${nsURI}" nsPrefix="shop">
  <eClassifiers xsi:type="ecore:EClass" name="Store">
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
    <eStructuralFeatures xsi:type="ecore:EAttribute" name="label" eType="ecore:EDataType http://www.eclipse.org/emf/2002/Ecore#//EString"
        changeable="false" volatile="true" transient="true" derived="true"/>
  </eClassifiers>
  <eClassifiers xsi:type="ecore:EClass" name="Gift" eSuperTypes="#//Item"/>
  <eClassifiers xsi:type="ecore:EDataType" name="Code" instanceClassName="org.example.Code"/>
  <eClassifiers xsi:type="ecore:EEnum" name="Size">
    <eLiterals name="SMALL"/>
  </eClassifiers>
</ecore:EPackage>
`;

let models = 0;

/** A fresh copy of the shop model, so each test installs its behavior on packages of its own. */
async function shop() {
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

type Shop = Awaited<ReturnType<typeof shop>>;

function countAndExpensive({ f }: Shop): Behavior {
  return Behavior.create()
    .derived(f.itemCount, (store) => (store.eGet(f.items) as EList<EObject>).size, "items")
    .derived(f.expensive, (store) =>
      (store.eGet(f.items) as EList<EObject>).toArray().filter((each) => (each.eGet(f.price) as number) >= 100))
    .derived(f.total, (store) =>
      (store.eGet(f.items) as EList<EObject>).toArray().reduce((sum, each) => sum + (each.eGet(f.price) as number), 0))
    .derived(f.label, (item) => `${item.eGet(f.name)} (${item.eGet(f.price)})`);
}

function factoryOf(ePackage: EPackage): EFactory {
  return ePackage.eGet("eFactoryInstance") as EFactory;
}

test("derived values are computed on read, once the behavior is installed", async () => {
  const model = await shop();
  const { f, store, makeItem } = model;
  const behavior = countAndExpensive(model);
  assert.deepEqual(behavior.install(), []);
  assert.equal(Behavior.of(store), behavior);
  const shopObject = create(store);
  const items = shopObject.eGet(f.items) as EList<EObject>;
  items.add(makeItem("Pen", 2));
  items.add(makeItem("Desk", 300));
  assert.equal(shopObject.eGet(f.itemCount), 2);
  assert.equal(shopObject.eGet(f.total), 302);
  const expensive = shopObject.eGet(f.expensive) as EList<EObject>;
  assert.deepEqual(expensive.toArray().map((each) => each.eGet(f.name)), ["Desk"]);
  assert.throws(() => expensive.add(makeItem("Lamp", 150)), /can't be changed/);
  assert.equal(items.get(0).eGet(f.label), "Pen (2)");
  assert.ok(shopObject.eIsSet(f.itemCount));
  assert.throws(() => shopObject.eSet(f.itemCount, 5), /not changeable|computed/);
});

test("a subclass inherits its superclass's derived values", async () => {
  const model = await shop();
  countAndExpensive(model).install();
  const gift = model.makeItem("Card", 5, model.gift);
  assert.equal(gift.eGet(model.f.label), "Card (5)");
});

test("objects made before the behavior is installed keep their stored values", async () => {
  const model = await shop();
  const before = create(model.store);
  const behavior = countAndExpensive(model);
  behavior.install();
  assert.equal(before.eGet(model.f.itemCount), 0, "a plain object reads its stored value");
  assert.equal(behavior.isComputedBy(before), false);
  assert.equal(behavior.isComputedBy(create(model.store)), true);
});

test("derived() refuses a feature that isn't derived, and conversion() an enumeration", async () => {
  const model = await shop();
  assert.throws(() => Behavior.create().derived(model.f.name, () => "x"), /Item.name is not derived/);
  const size = model.ePackage.getEClassifier("Size") as EEnum;
  assert.throws(() => Behavior.create().conversion(size, (text) => text, String), /enumeration/);
  assert.throws(() => Behavior.create().derived(model.f.itemCount, () => 0, "nothing"), /nothing/);
});

test("a class with generated code keeps it, and installing says the function has no effect", async () => {
  const model = await shop();
  class GeneratedStore extends BasicEObject {}
  setInstanceConstructor(model.store, GeneratedStore);
  try {
    const problems = countAndExpensive(model).install();
    assert.deepEqual(problems, [
      "Store.itemCount is computed by Store's generated code, so its function has no effect",
      "Store.expensive is computed by Store's generated code, so its function has no effect",
      "Store.total is computed by Store's generated code, so its function has no effect",
    ]);
    assert.ok(create(model.store) instanceof GeneratedStore);
    assert.equal(create(model.item).eGet(model.f.label), "null (0)", "Item has no generated code, so it computes");
  } finally {
    setInstanceConstructor(model.store, null);
  }
});

test("conversions store a data type's values as text, and save and load through XMI", async () => {
  const model = await shop();
  const code = model.ePackage.getEClassifier("Code") as EDataType;
  class Code {
    readonly prefix: string;
    readonly number: number;
    constructor(prefix: string, number: number) {
      this.prefix = prefix;
      this.number = number;
    }
  }
  const behavior = Behavior.create().conversion(code,
    (text) => new Code(text.split("-")[0], Number(text.split("-")[1])),
    (value) => `${value.prefix}-${value.number}`);
  behavior.install();
  assert.deepEqual([...behavior.getConvertedTypes()], [code]);
  const factory = factoryOf(model.ePackage);
  assert.equal(factory.convertToString(code, new Code("A", 7)), "A-7");
  const parsed = factory.createFromString(code, "B-12") as Code;
  assert.ok(parsed instanceof Code);
  assert.equal(parsed.number, 12);

  const item = model.makeItem("Pen", 2);
  item.eSet(model.f.code, new Code("P", 1));
  const set = new ResourceSet();
  const resource = set.createResource("mem:/items.xmi");
  resource.contents.add(item);
  const text = saveXmi(resource);
  assert.match(text, /code="P-1"/);
  const again = new ResourceSet().createResource("mem:/again.xmi");
  loadXmi(again, text);
  const read = again.contents.get(0).eGet(model.f.code) as Code;
  assert.equal(read.prefix, "P");

  Behavior.uninstall(model.ePackage);
  assert.equal(Behavior.of(model.store), null);
  assert.throws(() => factory.createFromString(code, "A-7"), /no conversion/);
  assert.equal(Object.getPrototypeOf(create(model.store)), BasicEObject.prototype);
});

test("installing another behavior replaces the first, and drops the conversions it gave", async () => {
  const model = await shop();
  const code = model.ePackage.getEClassifier("Code") as EDataType;
  Behavior.create().conversion(code, (text) => text, String).install();
  const second = Behavior.create().derived(model.f.itemCount, () => 42);
  second.install(model.ePackage);
  assert.equal(Behavior.of(model.store), second);
  assert.equal(create(model.store).eGet(model.f.itemCount), 42);
  assert.throws(() => factoryOf(model.ePackage).createFromString(code, "x"), /no conversion/);
  assert.equal(second.declaresAny(model.ePackage), true);
});

test("watches on a derived value fire when what it is computed from changes", async () => {
  const model = await shop();
  const { f, store, makeItem } = model;
  countAndExpensive(model).install();
  const set = new ResourceSet();
  const resource = set.createResource("mem:/shop.xmi");
  ChangeBatches.install(set);
  const shopObject = create(store);
  resource.contents.add(shopObject);
  const items = shopObject.eGet(f.items) as EList<EObject>;
  const pen = makeItem("Pen", 2);
  items.add(pen);

  const dependencies = new Dependencies();
  let counted = 0;
  let totalled = 0;
  dependencies.watch(shopObject, [ModelPath.parse(store, "itemCount")], () => counted++);
  dependencies.watch(shopObject, [ModelPath.parse(store, "total")], () => totalled++);
  items.add(makeItem("Desk", 300));
  assert.equal(counted, 1, "the code's dependsOn: items");
  assert.equal(totalled, 1, "the annotation's dependsOn: items.price");
  pen.eSet("price", 3);
  assert.equal(counted, 1, "a price isn't among what itemCount reads");
  assert.equal(totalled, 2);
  dependencies.dispose();

  assert.deepEqual(derivedDependencies(f.itemCount).map(String), ["items"]);
  assert.deepEqual(derivedDependencies(f.total).map(String), ["items.price"]);
  assert.deepEqual(derivedDependencies(f.expensive), [], "no paths in code and no annotation");
  assert.deepEqual(derivedDependencies(f.name), []);
});

test("a document installs its behavior before it opens, so the objects it reads compute", async () => {
  const model = await shop();
  const { f, store, makeItem } = model;
  const memory = new MemoryURIHandler("mem");
  const engines = new EDocumentEngines();
  engines.register(new XmiDocumentEngine({ memory }));

  const plain = create(store);
  (plain.eGet(f.items) as EList<EObject>).add(makeItem("Pen", 2));
  const plainSet = new ResourceSet();
  const plainResource = plainSet.createResource("mem:/stored.xmi");
  plainResource.contents.add(plain);
  memory.write("mem:/stored.xmi", new TextEncoder().encode(saveXmi(plainResource)));

  const behavior = countAndExpensive(model);
  const document = await VernacularDocument.open(engines, "mem:/stored.xmi", { behavior });
  assert.equal(document.behavior, behavior);
  assert.deepEqual(document.behaviorProblems, []);
  assert.equal(document.root.eGet(f.itemCount), 1);
  assert.equal(document.root.eGet(f.total), 2);
  document.set((document.root.eGet(f.items) as EList<EObject>).get(0), f.price as EStructuralFeature, 5);
  assert.equal(document.root.eGet(f.total), 5);
  await document.close("discard");
});

test("creating a document fails for a root made before its behavior was installed", async () => {
  const model = await shop();
  const engines = new EDocumentEngines();
  engines.register(new XmiDocumentEngine({ memory: new MemoryURIHandler("mem") }));
  const early = create(model.store);
  const behavior = countAndExpensive(model);
  await assert.rejects(VernacularDocument.create(engines, "mem:/early.xmi", early, { behavior }),
    /The Store was made before the behavior that computes itemCount was installed/);
  const root = create(model.store);
  const document = await VernacularDocument.create(engines, "mem:/new.xmi", root, { behavior });
  assert.equal(document.root.eGet(model.f.itemCount), 0);
  await document.close("discard");
});

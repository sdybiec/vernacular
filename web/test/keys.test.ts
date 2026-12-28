// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// Business keys (docs/developers/validation.md), as the desktop's KeyValidationTest and KeyFormTest check them: problems in
// place of Sapwood's own check of eKeys, and a taken key shown beside the fields of a form or wizard.
import assert from "node:assert/strict";
import { test } from "node:test";
import { type EObject, MemoryURIHandler } from "@emf-sapwood/core";
import {
  EDocumentEngines, EDocumentKeyPolicies, type EDocumentKeySettings, type EDocumentOnDuplicate, XmiDocumentEngine,
} from "@humanfactor/bindery-web";
import { type Customizations, VernacularDocument } from "../src/document.ts";
import { Layouts } from "../src/layouts.ts";
import { RuleRegistry, Rules, Validator } from "../src/validation.ts";
import { type Company, company } from "./company.ts";

let documents = 0;

const twoAnns = (m: Company) => m.department("Sales", m.employee("Ann", "Lee"), m.employee("Bo", "Lee"), m.employee("Ann", "Lee"));

async function messages(root: EObject, validator = new Validator()): Promise<string[]> {
  return (await validator.validate(root)).map((each) => each.message);
}

async function open(m: Company, root: EObject, customizations: Customizations = {}): Promise<VernacularDocument> {
  const engines = new EDocumentEngines();
  engines.register(new XmiDocumentEngine({ memory: new MemoryURIHandler("mem") }));
  return VernacularDocument.create(engines, `mem:/company-${++documents}.xmi`, root,
    { layouts: Layouts.empty().wizard(m.type("Employee"), "Employee: first, last, badge"), ...customizations });
}

test("a duplicate is one warning, in place of Sapwood's error", async () => {
  const m = await company();
  const sales = twoAnns(m);
  const problems = await new Validator().validate(sales);
  assert.deepEqual(problems, [{
    severity: "warning",
    message: "Employees: 'Ann, Lee' is used 2 times; it should be unique.",
    object: sales,
    feature: m.reference("Department", "employees"),
    rule: "company.Department.employees.key",
  }]);
});

test("empty keys are no duplicates, and the policy says how severe one is", async () => {
  const empty = await company();
  assert.deepEqual(await messages(empty.department("Sales", empty.employee(null, null), empty.employee(null, null))), []);
  for (const [onDuplicate, severity] of [["allow", null], ["warn", "warning"], ["conflict", "error"], ["reject", "error"]]) {
    const m = await company({ employees: { "key.onDuplicate": onDuplicate! } });
    const problems = await new Validator().validate(twoAnns(m));
    assert.deepEqual(problems.map((each) => each.severity), severity === null ? [] : [severity], onDuplicate!);
  }
});

test("an annotation is enough to have a key; keys are off with the structural checks", async () => {
  const m = await company({ departments: { key: "name", "key.compare": "ignoreCase", "key.onDuplicate": "reject" } });
  const root = m.company(m.department("Sales"), m.department("SALES"));
  assert.deepEqual(await messages(root), ["Departments: 'Sales' is used 2 times; it must be unique."]);
  assert.deepEqual(await messages(root, new Validator({ structural: false })), []);
});

test("uniqueBy takes the place of the policy's problem, unless the policy finds more", async () => {
  const m = await company({ departments: { key: "name", "key.compare": "ignoreCase" } });
  const rules = new RuleRegistry().add(m.type("Company"), Rules.uniqueBy("names", m.reference("Company", "departments"),
    m.key("Department", "name"), "error", "Two are called {1}."));
  const validator = new Validator({ rules });
  const root = m.company(m.department("Sales"), m.department("Sales"));
  assert.deepEqual(await messages(root, validator), ["Two are called Sales."]);
  m.list(root, "departments").get(1).eSet("name", "SALES");
  assert.deepEqual(await messages(root, validator), ["Departments: 'Sales' is used 2 times; it should be unique."]);

  const other = new Validator({ rules: new RuleRegistry().add(m.type("Department"),
    Rules.uniqueBy("last", m.reference("Department", "employees"), m.key("Employee", "last"))) });
  assert.equal((await messages(twoAnns(m), other)).length, 2, "a rule about another key is beside the policy's");
});

test("a key of the whole document is a problem of each object", async () => {
  const m = await company({ employees: { key: "badge", "key.scope": "document", "key.onDuplicate": "conflict" } });
  const [ann, bo, cy] = [m.employee("Ann", "Lee", "7"), m.employee("Bo", "Ray", "7"), m.employee("Cy", "Ray", "7")];
  const root = m.company(m.department("Sales", ann), m.department("Lab", bo));
  const problems = await new Validator().validate(root);
  assert.deepEqual(problems.map((each) => [each.object, each.feature?.name, each.severity, each.message]), [
    [ann, "badge", "error", "Badge '7' is also used by Employee Bo."],
    [bo, "badge", "error", "Badge '7' is also used by Employee Ann."],
  ]);
  m.list(m.list(root, "departments").get(0), "employees").add(cy);
  assert.equal((await messages(root))[0], "Badge '7' is also used by Employee Cy and 1 more.");
});

test("a document's key settings tighten its validation and forms, and follow edits", async () => {
  const m = await company();
  const [ann, bo] = [m.employee("Ann", "Lee"), m.employee("Bo", "Lee")];
  const sales = m.department("Sales", ann, bo);
  const employees = m.reference("Department", "employees");
  const settings: EDocumentKeySettings = { onDuplicate: "reject" };
  const document = await open(m, sales, { keySettings: (reference) => reference === employees ? settings : null });
  document.set(bo, m.key("Employee", "first"), "Ann");
  await document.validate();
  assert.deepEqual(document.problems.problems.map((each) => each.severity), ["error"]);
  const form = document.form(bo);
  assert.equal(form.keyProblem(form.field("last")!)?.rejected, true);
  document.undo();
  await document.validate();
  assert.deepEqual(document.problems.problems, []);
  assert.equal(form.keyProblem(form.field("last")!), null);
  await document.close("discard");
});

test("a change made while a document is checked is in what the check finds", async () => {
  const m = await company();
  const employees = Array.from({ length: 1000 }, (_, i) => m.employee(`First ${i}`, "Lee"));
  const document = await open(m, m.department("Sales", ...employees));
  let told = 0;
  document.onChange((change) => { told += change === "problems" ? 1 : 0; });
  const checked = document.validate();
  document.set(employees[999], m.key("Employee", "first"), "First 0");
  await Promise.all([checked, document.validate()]);
  assert.deepEqual(document.problems.problems.map((each) => each.message),
    ["Employees: 'First 0, Lee' is used 2 times; it should be unique."]);
  assert.equal(told, 1, "once, not for what was outdated");
  await document.close("discard");
});

test("a new object's key is checked as it is filled in, and only a rejected one keeps it from being added", async () => {
  const taken = "First 'Ann' and Last 'Lee' are already used together by another Employee.";
  for (const onDuplicate of ["allow", "warn", "conflict", "reject"] as EDocumentOnDuplicate[]) {
    const m = await company({ employees: { "key.onDuplicate": onDuplicate } });
    const ann = m.employee("Ann", "Lee");
    const root = m.company(m.department("Sales", ann), m.department("Lab"));
    const document = await open(m, root);
    const [sales, lab] = m.list(root, "departments").toArray();
    const { form } = document.newObject(sales, document.newChildren(sales)[0]);
    const problem = (name: string) => form.keyProblem(form.field(name)!)?.message ?? null;
    form.field("first")!.setText("Ann");
    assert.equal(problem("first"), null, "only half of the key");
    form.field("last")!.setText("Lee");
    assert.equal(problem("first"), onDuplicate === "allow" ? null : taken, onDuplicate);
    assert.equal(problem("last"), problem("first"), "beside each field of the key");
    assert.equal(problem("badge"), null);

    const wizard = document.newObject(sales, document.newChildren(sales)[0]);
    wizard.form.field("first")!.setText("Ann");
    wizard.form.field("last")!.setText("Lee");
    assert.equal(wizard.problem, onDuplicate === "reject" ? taken : null, onDuplicate);
    if (onDuplicate === "reject") {
      assert.throws(() => document.finish(wizard), new RegExp("already used together"));
      assert.equal(wizard.form.keyProblem(wizard.form.field("first")!)!.other, ann);
    }
    const elsewhere = document.newObject(lab, document.newChildren(lab)[0]);
    elsewhere.form.field("first")!.setText("Ann");
    elsewhere.form.field("last")!.setText("Lee");
    assert.equal(elsewhere.form.keyProblem(elsewhere.form.field("first")!), null, "another list");
    await document.close("discard");
  }
});

test("a new object's key of the whole document is compared with every list's", async () => {
  const m = await company({ employees: { key: "badge", "key.scope": "document" } });
  const root = m.company(m.department("Sales"), m.department("Lab", m.employee("Bo", "Ray", "7")));
  const document = await open(m, root);
  const sales = m.list(root, "departments").get(0);
  const { form } = document.newObject(sales, document.newChildren(sales)[0]);
  form.field("badge")!.setText("7");
  assert.equal(form.keyProblem(form.field("badge")!)?.message, "Badge '7' is already used by another Employee.");
  form.field("badge")!.setText("8");
  assert.equal(form.keyProblem(form.field("badge")!), null);
  await document.close("discard");
});

test("a validator's policies serve a document without settings of its own", async () => {
  const m = await company();
  const keyPolicies = new EDocumentKeyPolicies({ code: () => ({ onDuplicate: "conflict" }) });
  const document = await open(m, m.company(), { validator: new Validator({ keyPolicies }) });
  assert.equal(document.keyPolicies, keyPolicies);
  await document.close("discard");
});

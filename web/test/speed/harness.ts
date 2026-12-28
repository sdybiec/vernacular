// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// The page speed.test.ts measures: a large Athenaeum in <vn-app>, on Bindery's XMI engine in memory.
import { MemoryURIHandler, type EObject } from "@emf-sapwood/core";
import { EDocumentEngines, XmiDocumentEngine } from "@humanfactor/bindery-web";
import { loadVernacularFiles } from "../../src/file.ts";
import { Validator } from "../../src/validation.ts";
import type { TreeNode } from "../../src/navigator.ts";
import { AppElement } from "../../src/ui/index.ts";
import { loadAthenaeum, PACKAGES, values } from "../athenaeum.ts";

/** The largest partition: the books whose titles start with T, "The" among them. */
const LARGEST = "T";
const DOCUMENT = "mem:/large.athenaeum";

let app: AppElement;

/** Runs `step`, and gives the milliseconds until the page has been drawn with everything it led to. */
async function time(step: () => unknown): Promise<number> {
  const start = performance.now();
  await step();
  // The second frame starts after the first was drawn; a check of the model under way holds both back.
  await new Promise((drawn) => requestAnimationFrame(() => requestAnimationFrame(drawn)));
  return Math.round(performance.now() - start);
}

/** Loads the model, its settings and the large library's text, and shows an empty <vn-app>. */
async function start(ecores: readonly string[], settings: readonly string[], library: string): Promise<void> {
  const { packages, behavior } = await loadAthenaeum(ecores);
  for (const [i, ePackage] of packages.entries()) {
    await loadVernacularFiles(ePackage, { uri: `mem:/model/${PACKAGES[i]}.vernacular`, contents: settings[i] });
  }
  behavior.install();
  const memory = new MemoryURIHandler("mem");
  await memory.write(DOCUMENT, new TextEncoder().encode(library));
  const engines = new EDocumentEngines();
  engines.register(new XmiDocumentEngine({ memory }));
  app = document.createElement("vn-app") as AppElement;
  app.style.height = "100vh";
  app.engines = engines;
  app.customizations = { validator: Validator.fromAnnotations(packages), behavior };
  document.body.style.margin = "0";
  document.body.append(app);
}

const open = () => time(() => app.open(DOCUMENT));

const node = (label: string): TreeNode => app.navigator.visibleNodes.find((each) => each.kind !== "object" && each.label === label)!;
const expand = (label: string) => time(() => app.navigator.expand(node(label)));
const expandLargest = () => expand(LARGEST);
const rows = () => app.navigator.visibleNodes.length;

/** Selects a node of the tree as a click does, which shows its objects in the table. */
function click(label: string): Promise<number> {
  const items = app.navigator.shadowRoot!.querySelectorAll<HTMLElement>("[role=treeitem]");
  return time(() => items[app.navigator.visibleNodes.indexOf(node(label))].click());
}

const book = (): EObject => values(app.model!.root, "books").find((each) => String(each.eGet("title")).startsWith("The "))!;
let typed: EObject;

/** Shows a book whose title starts with "The" in the form, and its list in the table. */
function select(): Promise<number> {
  typed = book();
  return time(() => app.select([typed]));
}

/** Types a title in the form and leaves the field. */
function type(title: string): Promise<number> {
  const field = [...app.formView.shadowRoot!.querySelectorAll("label")].find((each) => each.textContent!.startsWith("Title"))!;
  const input = app.formView.shadowRoot!.getElementById(field.htmlFor) as HTMLInputElement;
  return time(() => {
    input.value = title;
    input.dispatchEvent(new Event("change"));
  });
}

const title = () => typed.eGet("title");
const clearTable = () => { app.table.rows = []; };

let found = 0;
/** Finds text through the whole document. */
function find(text: string): Promise<number> {
  app.showTab("find");
  return time(() => { found = app.findView.find(text)!.matches.length; });
}
const matches = () => found;
const cardNumber = () => values(app.model!.root, "borrowers")[0].eGet("cardNumber");

const check = () => time(() => app.model!.validate());
const breakKey = () => values(app.model!.root, "borrowers")[1].eSet("cardNumber", cardNumber());
const problems = () => app.model!.problems.problems.length;

Object.assign(window, { speed: {
  start, open, expand, expandLargest, rows, click, select, type, title, clearTable, find, matches, cardNumber, breakKey, check, problems,
} });

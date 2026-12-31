// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// Copies as text, pasted into another document of the same model: what they keep, what is left out, and what is refused.
import assert from "node:assert/strict";
import { test } from "node:test";
import { MemoryURIHandler, create, type EObject } from "@emf-sapwood/core";
import { SetCommand } from "@emf-sapwood/edit";
import { EDocumentEngines, XmiDocumentEngine } from "@humanfactor/bindery-web";
import { Interaction } from "../src/actions.ts";
import { VernacularDocument, type Customizations } from "../src/document.ts";
import { CopyPolicy, PastePolicy } from "../src/policies.ts";
import { shelves } from "./shelves.ts";

type Shelves = Awaited<ReturnType<typeof shelves>>;

/** Another document of the same model, on a library with one empty shelf. */
async function another(s: Shelves, customizations: Customizations = {}) {
  const library = create(s.eClass("Library"));
  const shelf = create(s.eClass("Shelf"));
  shelf.eSet("name", "Z");
  (library.eGet("shelves") as { add(o: EObject): void }).add(shelf);
  const engines = new EDocumentEngines();
  engines.register(new XmiDocumentEngine({ memory: new MemoryURIHandler("mem") }));
  return { shelf, document: await VernacularDocument.create(engines, "mem:/another.xmi", library, customizations) };
}

test("copies go to another document as XMI, with references among them, and those left out are counted", async () => {
  const s = await shelves();
  const to = await another(s);
  s.document.copy([s.dune, s.messiah]);
  assert.match(s.document.clipboard.text!, /^<\?xml/);
  assert.equal(to.document.planPaste(to.shelf).reason, "nothing has been copied");
  assert.equal(to.document.receive(s.document.clipboard.text!.replaceAll("\n", "\r\n")), null, "as Windows' clipboard gives it");
  assert.equal(to.document.clipboard.leftOut, 2, "both books' author");
  const [dune, messiah] = to.document.paste(to.shelf);
  assert.deepEqual(s.titles(to.shelf), ["Dune", "Dune Messiah"]);
  assert.equal(dune.eGet("sequel"), messiah);
  assert.equal(dune.eGet("author"), null);
  assert.equal(dune.eGet("isbn"), "isbn-Dune");
  to.document.undo();
  assert.deepEqual(s.titles(to.shelf), []);
});

test("a reference without an opposite is kept within the document, and left out of another", async () => {
  const s = await shelves();
  const to = await another(s);
  s.document.copy([s.dune]);
  assert.equal(s.document.receive(s.document.clipboard.text!), null);
  assert.equal(s.document.clipboard.leftOut, 0, "its own copies, not the text's");
  assert.equal(s.document.paste(s.b)[0].eGet("sequel"), s.messiah);
  assert.equal(to.document.receive(s.document.clipboard.text!), null);
  assert.equal(to.document.clipboard.leftOut, 2, "its author and its sequel");
  assert.equal(to.document.paste(to.shelf)[0].eGet("sequel"), null);
});

test("copies kept while the document moves to another model refer to nothing in the one it leaves", async () => {
  const s = await shelves();
  s.document.copy([s.dune]);
  const { clipboard } = s.document;
  assert.equal(clipboard.objects[0].eGet("sequel"), s.messiah);
  clipboard.leaveModel(() => [s.dune.eClass().ePackage!]);
  assert.equal(clipboard.objects[0].eGet("title"), "Dune");
  assert.equal(clipboard.objects[0].eGet("sequel"), null);
  assert.equal(clipboard.leftOut, 2);
});

test("cut objects go to another document, with the references they had", async () => {
  const s = await shelves();
  const to = await another(s);
  s.document.cut(s.document.planDeletion([s.a]));
  assert.equal(to.document.receive(s.document.clipboard.text!), null);
  const [shelf] = to.document.paste(to.document.root);
  assert.deepEqual(s.titles(shelf), ["Dune", "Dune Messiah"]);
  assert.equal(to.document.clipboard.leftOut, 2, "the authors, counted as they were before the deletion");
});

test("the other document's paste policy decides, and features a copy policy clears aren't counted", async () => {
  const s = await shelves((eClass) => ({
    interaction: Interaction.empty().copy(eClass("Book"), CopyPolicy.clearing(eClass("Book").getEStructuralFeature("author")!)),
  }));
  const isbn = s.eClass("Book").getEStructuralFeature("isbn")!;
  const to = await another(s, {
    interaction: Interaction.empty().paste(s.eClass("Shelf"), PastePolicy
      .allowWhen((request) => request.objects.length > 1 ? "one at a time" : null)
      .then((domain, _owner, pasted) => new SetCommand(domain, pasted[0], isbn, "new"))),
  });
  s.document.copy([s.dune, s.messiah]);
  assert.equal(to.document.receive(s.document.clipboard.text!), null);
  assert.equal(to.document.clipboard.leftOut, 0);
  assert.equal(to.document.planPaste(to.shelf).reason, "one at a time");
  s.document.copy([s.messiah]);
  to.document.receive(s.document.clipboard.text!);
  assert.equal(to.document.paste(to.shelf)[0].eGet("isbn"), "new");
});

test("text that isn't objects of the model is refused or ignored, and the copies stay", async () => {
  const s = await shelves();
  const other = await shelves();
  s.document.copy([s.a]);
  const own = s.document.clipboard.objects;
  assert.equal(s.document.receive("Dune"), null, "a word copied since");
  assert.equal(s.document.receive("<b>Dune</b>"), null);
  other.document.copy([other.dune]);
  assert.equal(s.document.receive(other.document.clipboard.text!), "what was copied isn't of this model");
  assert.equal(s.document.receive('<svg xmlns="http://www.w3.org/2000/svg"/>'), "what was copied isn't of this model");
  const text = s.document.clipboard.text!;
  assert.match(s.document.receive(text.replace("title=", "titel="))!, /^what was copied can't be read: /);
  assert.match(s.document.receive(text.slice(0, text.lastIndexOf("/>")))!, /^what was copied can't be read: /);
  const entity = text.replace(/\?>/, '?><!DOCTYPE x [<!ENTITY a "a">]>');
  s.document.receive(entity);
  assert.equal(s.document.clipboard.objects, own, "a document type is never read");
});

test("references into other documents in what is read are left out, never loaded", async () => {
  const s = await shelves();
  const to = await another(s);
  s.document.copy([s.emma]);
  const text = s.document.clipboard.text!.replace(/<shelves:Book ([^>]*)\/>/, '<shelves:Book $1><sequel href="http://evil.example/x.xmi#/"/></shelves:Book>');
  assert.match(text, /evil/);
  assert.equal(to.document.receive(text), null);
  assert.equal(to.document.clipboard.leftOut, 2, "the author and the outside reference");
  assert.equal(to.document.paste(to.shelf)[0].eGet("sequel"), null);
});

test("a password's value isn't put in the text", async () => {
  const s = await shelves();
  s.document.presentation.isPassword = (feature) => feature.name === "isbn";
  s.document.copy([s.a]);
  assert.doesNotMatch(s.document.clipboard.text!, /isbn-Dune/);
  assert.equal(s.document.paste(s.document.root)[0].eContents()[0].eGet("isbn"), "isbn-Dune", "kept within the document");
});

test("a value XML can't hold keeps the copies within the document", async () => {
  const s = await shelves();
  s.dune.eSet("title", "Du\u0001ne");
  s.document.copy([s.dune]);
  assert.equal(s.document.clipboard.text, null);
  assert.equal(s.document.paste(s.b).length, 1);
});

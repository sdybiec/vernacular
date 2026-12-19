// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// Importers and exporters, as on the desktop: an import is one undoable command, and an export is a file's contents.
import assert from "node:assert/strict";
import { test } from "node:test";
import { create, MemoryURIHandler, type EList, type EObject } from "@emf-sapwood/core";
import { AddCommand } from "@emf-sapwood/edit";
import { EDocumentEngines, XmiDocumentEngine } from "@humanfactor/bindery-web";
import { VernacularDocument, type Customizations } from "../src/document.ts";
import { acceptedFiles, exportFileName, type Exporter, type Importer } from "../src/transfer.ts";
import { shop, type Shop } from "./shop.ts";

async function openShop(model: Shop, customizations: Customizations = {}): Promise<VernacularDocument> {
  const engines = new EDocumentEngines();
  engines.register(new XmiDocumentEngine({ memory: new MemoryURIHandler("mem") }));
  const root = create(model.store);
  (root.eGet("items") as EList<EObject>).add(model.makeItem("Pen", 2));
  return VernacularDocument.create(engines, `mem:/Corner Shop.xmi`, root, customizations);
}

function names(document: VernacularDocument): string[] {
  return (document.root.eGet("items") as EList<EObject>).toArray().map((item) => String(item.eGet("name")));
}

function csvImporter(model: Shop): Importer {
  return {
    name: "Items from CSV",
    extensions: ["csv"],
    async read(document, source) {
      const rows = (await source.text()).split("\n").filter((line) => line.trim() !== "");
      if (rows.length === 0) {
        return null;
      }
      const items = rows.map((row) => {
        const [name, price] = row.split(",");
        if (price === undefined || Number.isNaN(Number(price))) {
          throw new Error(`'${row}' has no price`);
        }
        return model.makeItem(name.trim(), Number(price));
      });
      return new AddCommand(document.document.editingDomain, document.root, model.f.items, items);
    },
  };
}

test("an import is one command, labeled with the file, so one Undo reverses it", async () => {
  const model = await shop();
  const document = await openShop(model);
  const importer = csvImporter(model);
  document.addImporter(importer);
  assert.deepEqual(document.importers, [importer]);
  await document.importFrom(importer, new File(["Desk, 300\nLamp, 25\n"], "items.csv"));
  assert.deepEqual(names(document), ["Pen", "Desk", "Lamp"]);
  assert.equal(document.undoLabel, "Undo Import from items.csv");
  assert.equal(document.isSaveNeeded, true);
  document.undo();
  assert.deepEqual(names(document), ["Pen"]);
  document.removeImporter(importer);
  assert.deepEqual(document.importers, []);
});

test("an import that fails, or has nothing to import, changes nothing and says why", async () => {
  const model = await shop();
  const document = await openShop(model);
  const importer = csvImporter(model);
  await assert.rejects(document.importFrom(importer, new File(["Desk\n"], "bad.csv")),
    { message: "bad.csv could not be imported: 'Desk' has no price" });
  await assert.rejects(document.importFrom(importer, new File([""], "empty.csv")),
    { message: "empty.csv has nothing to import." });
  assert.deepEqual(names(document), ["Pen"]);
  assert.equal(document.canUndo, false);
});

test("an export is the exporter's text or bytes, named after the document", async () => {
  const model = await shop();
  const csv: Exporter = {
    name: "Items as CSV",
    extensions: ["csv", "txt"],
    mediaType: "text/csv",
    write: (document) => names(document).join("\n"),
  };
  const bytes: Exporter = { name: "Raw", write: () => new Blob([new Uint8Array([1, 2, 3])]) };
  const broken: Exporter = { name: "Broken", write: () => { throw new Error("no room"); } };
  const document = await openShop(model, { exporters: [csv] });
  document.addExporter(bytes);
  assert.deepEqual(document.exporters, [csv, bytes]);
  const written = await document.exportWith(csv);
  assert.equal(await written.text(), "Pen");
  assert.equal(written.type, "text/csv");
  assert.deepEqual([...new Uint8Array(await (await document.exportWith(bytes)).arrayBuffer())], [1, 2, 3]);
  const plain = await document.exportWith({ name: "Plain", write: async () => "hello" });
  assert.equal(plain.type, "text/plain;charset=utf-8");
  await assert.rejects(document.exportWith(broken), { message: "Broken could not be written: no room" });
  assert.equal(exportFileName(document, csv), "Corner Shop.csv");
  assert.equal(exportFileName(document, bytes), "Corner Shop");
  document.removeExporter(csv);
  assert.deepEqual(document.exporters, [bytes]);
  assert.equal(acceptedFiles(["csv", "tsv"]), ".csv,.tsv");
  assert.equal(acceptedFiles(undefined), "");
});

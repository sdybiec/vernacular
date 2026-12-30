// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// Preference values in a store, as the desktop's: only changed values are kept, local storage keeps them between
// visits, and a change reaches the documents that read them.
import assert from "node:assert/strict";
import { test } from "node:test";
import { create, MemoryURIHandler } from "@emf-sapwood/core";
import { EDocumentEngines, XmiDocumentEngine } from "@humanfactor/bindery-web";
import { VernacularDocument, type DocumentChange } from "../src/document.ts";
import { LocalPreferenceStore, memoryStore, preference, Preferences } from "../src/preferences.ts";
import { shop } from "./shop.ts";

/** A Storage in memory, as the browser's local storage. */
class MemoryStorage implements Storage {
  readonly #items = new Map<string, string>();
  get length(): number {
    return this.#items.size;
  }
  clear(): void {
    this.#items.clear();
  }
  getItem(key: string): string | null {
    return this.#items.get(key) ?? null;
  }
  key(index: number): string | null {
    return [...this.#items.keys()][index] ?? null;
  }
  removeItem(key: string): void {
    this.#items.delete(key);
  }
  setItem(key: string, value: string): void {
    this.#items.set(key, value);
  }
}

function declared(): Preferences {
  const preferences = new Preferences();
  preferences.declare(preference("showPrices", "boolean", "true", "Show prices", null));
  preferences.declare(preference("pageSize", "integer", "20", null, "Lists"));
  preferences.declare(preference("sortBy", "choice", null, null, "Lists", ["name", "price"]));
  preferences.declare(preference("currency", "string", "EUR"));
  return preferences;
}

/** Runs `body` with console warnings collected rather than shown. */
function warnings(body: () => void): string[] {
  const heard: string[] = [];
  const warn = console.warn;
  console.warn = (message: unknown) => heard.push(String(message));
  try {
    body();
  } finally {
    console.warn = warn;
  }
  return heard;
}

test("values are kept only where they differ from the default, and setting one checks its kind", () => {
  const preferences = declared();
  const heard: string[] = [];
  preferences.listen((name) => heard.push(name));
  assert.equal(preferences.get("pageSize"), 20);
  assert.equal(preferences.get("sortBy"), "name");
  assert.equal(preferences.get("nothing"), null);
  preferences.set("pageSize", "50");
  preferences.set("showPrices", false);
  assert.equal(preferences.get("pageSize"), 50);
  assert.equal(preferences.store.get("pageSize"), "50");
  assert.equal(preferences.isDefault("pageSize"), false);
  preferences.set("pageSize", 20);
  assert.equal(preferences.store.get("pageSize"), null, "the default is kept as no value");
  assert.equal(preferences.isDefault("pageSize"), true);
  preferences.set("showPrices", false);
  assert.deepEqual(heard, ["pageSize", "showPrices", "pageSize"], "setting the same value again is no change");
  preferences.reset("showPrices");
  assert.equal(preferences.get("showPrices"), true);
  assert.throws(() => preferences.set("pageSize", "many"), /whole number/);
  assert.throws(() => preferences.set("sortBy", "colour"), /one of name, price/);
  assert.throws(() => preferences.set("nothing", true), /There is no preference 'nothing'/);
  assert.deepEqual(preferences.allDeclared().map((each) => each.name), ["showPrices", "pageSize", "sortBy", "currency"]);
});

test("local storage keeps changed values under one key per app, and removes it when all are defaults", () => {
  const storage = new MemoryStorage();
  const first = declared();
  const store = first.useLocalStorage({ key: "shop", storage });
  assert.ok(store instanceof LocalPreferenceStore);
  first.set("pageSize", 50);
  first.set("currency", "USD");
  assert.deepEqual(JSON.parse(storage.getItem("shop")!), { pageSize: "50", currency: "USD" });

  const later = declared();
  later.useLocalStorage({ key: "shop", storage });
  assert.equal(later.get("pageSize"), 50, "a later visit reads what was kept");
  assert.equal(later.get("currency"), "USD");
  assert.equal(declared().get("pageSize"), 20, "values in memory aren't shared");

  later.reset("pageSize");
  later.reset("currency");
  assert.equal(storage.getItem("shop"), null);
});

test("a stored value that no longer parses is ignored with one warning, as is a damaged entry", () => {
  const storage = new MemoryStorage();
  storage.setItem("shop", JSON.stringify({ pageSize: "lots", sortBy: "price" }));
  storage.setItem("damaged", "{not json");
  const preferences = declared();
  const heard = warnings(() => {
    preferences.useLocalStorage({ key: "shop", storage });
    assert.equal(preferences.get("pageSize"), 20);
    assert.equal(preferences.get("pageSize"), 20);
    assert.equal(preferences.get("sortBy"), "price");
  });
  assert.equal(heard.length, 1);
  assert.match(heard[0], /Ignoring the value stored for a preference.*'lots'/);

  const damaged = declared();
  const said = warnings(() => damaged.useLocalStorage({ key: "damaged", storage }));
  assert.match(said[0], /Ignoring the preferences stored under 'damaged'/);
  assert.equal(damaged.get("sortBy"), "name");
});

test("changing the store tells listeners of each value it changes", () => {
  const storage = new MemoryStorage();
  storage.setItem("shop", JSON.stringify({ sortBy: "price", currency: "EUR" }));
  const preferences = declared();
  const heard: string[] = [];
  preferences.listen((name) => heard.push(name));
  preferences.useLocalStorage({ key: "shop", storage });
  assert.deepEqual(heard, ["sortBy"]);
});

test("a document tells its views when a preference changes", async () => {
  const model = await shop();
  const engines = new EDocumentEngines();
  engines.register(new XmiDocumentEngine({ memory: new MemoryURIHandler("mem") }));
  const saved = Preferences.default;
  Preferences.setDefault(declared());
  try {
    const document = await VernacularDocument.create(engines, "mem:/Corner Shop.xmi", create(model.store));
    const changes: DocumentChange[] = [];
    document.onChange((change) => changes.push(change));
    Preferences.default.set("currency", "GBP");
    assert.ok(changes.includes("preferences"));
    await document.close("discard");
    changes.length = 0;
    Preferences.default.set("currency", "USD");
    assert.deepEqual(changes, [], "a closed document stops listening");
  } finally {
    Preferences.setDefault(saved);
  }
});

test("the theme chosen is kept beside the values, and anything else kept there is the system's", () => {
  const preferences = new Preferences();
  const store = memoryStore();
  let heard = 0;
  const stop = preferences.listenTheme(() => heard++);
  assert.equal(preferences.theme, null);
  preferences.theme = "dark";
  preferences.theme = "dark";
  assert.equal(heard, 1);
  preferences.setStore(store);
  assert.equal(preferences.theme, null);
  assert.equal(heard, 2, "another store has another theme");
  stop();
  preferences.theme = "light";
  assert.equal(heard, 2);
  assert.equal(store.get("vn-theme"), "light");
  store.put("vn-theme", "purple");
  assert.equal(preferences.theme, null);
});

// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

import assert from "node:assert/strict";
import { readdirSync, readFileSync } from "node:fs";
import { afterEach, test } from "node:test";
import { language, languages, locale, msg, onLanguageChange, registerTexts, type TextKey, type Texts, useLanguage } from "../src/texts.ts";
import { parseProperties } from "../src/file.ts";
import { ENGLISH } from "../src/texts/en.ts";

const source = new URL("../src/", import.meta.url);

afterEach(() => useLanguage("en"));

/** A text's places, such as {0}, each once. */
function places(text: string): string[] {
  return [...new Set(text.match(/\{\d+\}/g) ?? [])].sort();
}

test("every English text is used, and none has a place skipped", () => {
  const code = [...readdirSync(source).filter((name) => name.endsWith(".ts")).map((name) => name),
    ...readdirSync(new URL("ui/", source)).map((name) => `ui/${name}`)].map((name) => readFileSync(new URL(name, source), "utf8")).join("\n");
  for (const [key, text] of Object.entries(ENGLISH)) {
    assert.ok(code.includes(`"${key}"`), `${key} isn't used`);
    // A rule's text is given the value, the least and the greatest, and says those it needs.
    if (!key.startsWith("rules.") && key !== "commands.severalWithoutPlural") {
      assert.deepEqual(places(text), places(text).map((_, i) => `{${i}}`), key);
    }
  }
});

test("each language has the English texts' keys, and places", async () => {
  for (const name of readdirSync(new URL("texts/", source)).filter((each) => each !== "en.ts")) {
    const texts = (await import(new URL(`texts/${name}`, source).href) as { default: Texts }).default;
    assert.deepEqual(Object.keys(texts).sort(), Object.keys(ENGLISH).sort(), name);
    for (const key of Object.keys(ENGLISH) as TextKey[]) {
      // A language without English plurals says a class's name instead.
      const expected = key === "commands.severalWithoutPlural" ? places(texts[key]!) : places(ENGLISH[key]);
      assert.deepEqual(places(texts[key]!), expected, `${name}: ${key}`);
    }
  }
});

test("German comes with the package, for every country, and is loaded when it is used", async () => {
  assert.equal(await useLanguage("de-CH"), "de");
  assert.equal(msg("app.save"), "Speichern");
  assert.equal(msg("commands.delete", msg("commands.severalWithoutPlural", 2, "Pictures", "Bild")), "2 × Bild löschen");
  assert.equal(locale(), "de-CH");
});

/** A bundle's texts on the desktop by key, in English or another language. */
function desktop(language: string): Map<string, string> {
  const texts = new Map<string, string>();
  const bundles = new URL("../../bundles/", import.meta.url);
  for (const path of readdirSync(bundles, { recursive: true, encoding: "utf8" })) {
    if (!path.includes("/target/") && !path.includes("/bin/") && path.endsWith(`/messages/messages${language}.properties`)) {
      for (const [key, value] of parseProperties(readFileSync(new URL(path, bundles), "utf8"))) {
        texts.set(key, value.replaceAll("''", "'").replaceAll("&", "").replaceAll("...", "…"));
      }
    }
  }
  return texts;
}

test("what both platforms say in English, they say in the same German", async () => {
  const german = (await import("../src/texts/de.ts")).default;
  const [english, translated] = [desktop(""), desktop("_de")];
  const said = new Map<string, Set<string>>();
  for (const [key, text] of english) {
    said.set(text, (said.get(text) ?? new Set()).add(translated.get(key)!));
  }
  let shared = 0;
  for (const key of Object.keys(ENGLISH) as TextKey[]) {
    const desktops = said.get(ENGLISH[key]);
    // The key on the keyboard, which the desktop leaves to Eclipse, isn't called what it does.
    if (desktops !== undefined && key !== "app.deleteKey") {
      shared++;
      assert.ok(desktops.has(german[key]!), `${key}: ${german[key]}, but on the desktop ${[...desktops].join(" or ")}`);
    }
  }
  assert.ok(shared > 200, `texts that both have: ${shared}`);
});

test("a language's texts, its country's before them, and English for the rest", async () => {
  let loaded = 0;
  registerTexts("xx", async () => {
    loaded++;
    return { default: { "app.save": "Zpv", "app.closeMenu": "Zbv", "app.opened": "{0} vxr" } as Texts };
  });
  registerTexts("xx-YY", { "app.save": "Zpvy" });
  assert.equal(loaded, 0);
  assert.equal(msg("app.save"), "Save");
  let heard = 0;
  const stop = onLanguageChange(() => heard++);
  assert.equal(await useLanguage("xx"), "xx");
  assert.equal(heard, 1);
  assert.equal(msg("app.save"), "Zpv");
  assert.equal(msg("app.opened", "Emma"), "Emma vxr");
  assert.equal(msg("app.cancel"), "Cancel");
  assert.equal(await useLanguage("xx-YY"), "xx-yy");
  assert.equal(msg("app.save"), "Zpvy");
  assert.equal(locale(), "xx-YY");
  assert.equal(await useLanguage("zz"), "en");
  assert.equal(msg("app.save"), "Save");
  assert.equal(language(), "en");
  assert.deepEqual(languages(), ["en", "de", "xx", "xx-yy"]);
  stop();
});

test("a slow language overtaken by another isn't shown", async () => {
  let load = (_: Texts) => {};
  registerTexts("slow", () => new Promise<Texts>((resolve) => {
    load = resolve;
  }));
  const slow = useLanguage("slow");
  await useLanguage("en");
  load({ "app.save": "Late" });
  await slow;
  assert.equal(msg("app.save"), "Save");
});

test("a value isn't taken for a place", () => {
  assert.equal(msg("app.savedOnTheServerAs", "{1}", "$&"), "Saved {1} on the server as $&");
});

test("an application's own text goes before Vernacular's", async () => {
  registerTexts("en", { "app.commit": "Publish" });
  await useLanguage("en");
  assert.equal(msg("app.commit"), "Publish");
  registerTexts("en", { "app.commit": "Commit" });
});

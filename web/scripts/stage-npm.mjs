// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// Builds @humanfactor/vernacular-web into the form npm publishes, in web/target/npm: JavaScript and type declarations
// compiled from src/ into dist/, vernacular-generate's templates, the README and the license, and a package.json whose
// exports name dist/. In the repository the package keeps running from its TypeScript sources, for its tests and for
// Librarian.
//
// It compiles against Bindery's browser packages as npm publishes them, which Bindery's releng/npm/stage.mjs builds
// into the Bindery checkout's target/npm, so run that first.
//
//   node scripts/stage-npm.mjs           build the package and list what its tarball holds
//   node scripts/stage-npm.mjs --smoke   also install it, with Bindery's two tarballs, into an empty project, import
//                                        it in Node, type-check an app against it and run vernacular-generate

import { execFileSync } from "node:child_process";
import { cpSync, existsSync, mkdirSync, mkdtempSync, readFileSync, rmSync, writeFileSync } from "node:fs";
import { tmpdir } from "node:os";
import { dirname, join, relative } from "node:path";
import { fileURLToPath } from "node:url";

const web = join(dirname(fileURLToPath(import.meta.url)), "..");
const target = join(web, "target/npm");
const tsc = join(web, "node_modules/typescript/bin/tsc");
const REPOSITORY = "https://github.com/sdybiec/vernacular";

const read = (path) => JSON.parse(readFileSync(path, "utf8"));

/** Bindery's browser packages as npm publishes them, from the checkout web/package.json links. */
function bindery(manifest) {
  const staged = {};
  for (const name of ["@humanfactor/bindery-web", "@humanfactor/bindery-web-vellum"]) {
    const link = manifest.dependencies[name];
    if (!link?.startsWith("file:")) {
      throw new Error(`${name} must be linked from a Bindery checkout (file:), not ${link}`);
    }
    const folder = join(web, link.slice("file:".length), "../target/npm", link.slice("file:".length).split("/").pop());
    if (!existsSync(join(folder, "package.json"))) {
      throw new Error(`${name} isn't built for npm in ${folder}: run Bindery's releng/npm/stage.mjs first`);
    }
    staged[name] = { folder, version: read(join(folder, "package.json")).version };
  }
  return staged;
}

/** A dependency as published: a compatible version, so an app's own copy of Sapwood and Vellum is the one used. */
function compatible(name, range, staged) {
  if (staged[name]) {
    return `^${staged[name].version}`;
  }
  if (/^\d+\.\d+\.\d+$/.test(range)) {
    return `^${range}`;
  }
  if (/^\^\d+\.\d+\.\d+$/.test(range)) {
    return range;
  }
  throw new Error(`${name} must name one version, or a ^ range, not ${range}`);
}

/** What only ./vellum and ./vellum-worker use: optional peers, so an app that keeps files installs nothing of Vellum. */
const VELLUM = ["@humanfactor/bindery-web-vellum", "@emf-vellum/client", "@emf-vellum/sapwood"];

function stage() {
  const manifest = read(join(web, "package.json"));
  const staged = bindery(manifest);
  rmSync(target, { recursive: true, force: true });
  mkdirSync(target, { recursive: true });

  const config = {
    compilerOptions: {
      target: "ES2023",
      lib: ["ES2023", "DOM", "DOM.Iterable"],
      module: "ESNext",
      moduleResolution: "Bundler",
      rewriteRelativeImportExtensions: true,
      verbatimModuleSyntax: true,
      declaration: true,
      sourceMap: true,
      inlineSources: true,
      strict: true,
      skipLibCheck: true,
      // Node's types for vernacular-generate, which reads and writes files; the rest uses none of them.
      types: ["node"],
      rootDir: join(web, "src"),
      outDir: join(target, "dist"),
      paths: Object.fromEntries(Object.entries(staged).map(([name, { folder }]) => [name, [join(folder, "dist/index.d.ts")]])),
    },
    include: [join(web, "src")],
  };
  const tsconfig = join(target, "tsconfig.json");
  writeFileSync(tsconfig, JSON.stringify(config, null, 2));
  execFileSync(process.execPath, [tsc, "-p", tsconfig], { stdio: "inherit" });
  rmSync(tsconfig);

  const dependencies = {};
  const peerDependencies = {};
  for (const [name, range] of Object.entries(manifest.dependencies)) {
    (VELLUM.includes(name) ? peerDependencies : dependencies)[name] = compatible(name, range, staged);
  }
  const entry = (path) => {
    const file = path.replace(/^\.\/src\//, "./dist/").replace(/\.ts$/, "");
    return { types: `${file}.d.ts`, import: `${file}.js` };
  };
  writeFileSync(join(target, "package.json"), JSON.stringify({
    name: manifest.name,
    version: manifest.version,
    description: manifest.description,
    license: manifest.license,
    type: "module",
    engines: manifest.engines,
    exports: Object.fromEntries(Object.entries(manifest.exports).map(([key, path]) => [key, entry(path)])),
    bin: Object.fromEntries(Object.entries(manifest.bin).map(([key, path]) => [key, entry(path).import])),
    types: "./dist/index.d.ts",
    files: ["dist", "templates"],
    dependencies,
    peerDependencies,
    peerDependenciesMeta: Object.fromEntries(Object.keys(peerDependencies).map((name) => [name, { optional: true }])),
    repository: { type: "git", url: `git+${REPOSITORY}.git`, directory: "web" },
    homepage: "https://sdybiec.github.io/vernacular/",
    bugs: { url: `${REPOSITORY}/issues` },
    keywords: ["emf", "ecore", "sapwood", "naked-objects", "model-driven", "web-components", "typescript"],
    publishConfig: { access: "public", provenance: true },
  }, null, 2) + "\n");
  // vernacular-generate's templates, the ones the Java generator reads from the codegen bundle.
  cpSync(join(web, "../bundles/com.humanfactor.emf.vernacular.app.codegen/src/com/humanfactor/emf/vernacular/app/codegen/browser"),
    join(target, "templates/browser"), { recursive: true });
  cpSync(join(web, "README.md"), join(target, "README.md"));
  cpSync(join(web, "../LICENSE"), join(target, "LICENSE"));
  return staged;
}

function pack(folder, destination) {
  const [result] = JSON.parse(execFileSync("npm", ["pack", "--json", "--ignore-scripts", ...(destination ? ["--pack-destination", destination] : ["--dry-run"])],
    { cwd: folder, encoding: "utf8" }));
  return result;
}

/** Installs the tarball with Bindery's two into an empty project, everything else from npm, and uses it in Node. */
function smoke(staged) {
  const work = mkdtempSync(join(tmpdir(), "vernacular-npm-"));
  try {
    const tarballs = [...Object.values(staged).map(({ folder }) => folder), target]
      .map((folder) => join(work, pack(folder, work).filename));
    writeFileSync(join(work, "package.json"), JSON.stringify({ name: "smoke", private: true, type: "module" }));
    // The optional peers too, as an app that works on a Vellum server installs them.
    execFileSync("npm", ["install", "--no-audit", "--no-fund", "--loglevel=error", ...tarballs,
      "@emf-vellum/client@" + read(join(web, "package.json")).dependencies["@emf-vellum/client"],
      "@emf-vellum/sapwood@" + read(join(web, "package.json")).dependencies["@emf-vellum/sapwood"]], { cwd: work, stdio: "inherit" });
    writeFileSync(join(work, "smoke.mjs"), `
      const vernacular = await import("@humanfactor/vernacular-web");
      const vellum = await import("@humanfactor/vernacular-web/vellum");
      for (const name of ["VernacularDocument", "Behavior", "Finder", "Preferences"]) {
        if (typeof vernacular[name] !== "function") throw new Error(name + " is missing");
      }
      if (typeof vellum.VellumServers !== "function") throw new Error("VellumServers is missing");
      console.log("vernacular-web installs from its tarball and imports in Node.");
    `);
    execFileSync(process.execPath, ["smoke.mjs"], { cwd: work, stdio: "inherit" });
    writeFileSync(join(work, "app.ts"), `
      import { EDocumentEngines, XmiDocumentEngine } from "@humanfactor/bindery-web";
      import { Behavior, VernacularDocument } from "@humanfactor/vernacular-web";
      import type { AppElement } from "@humanfactor/vernacular-web/ui";
      import { VellumServers } from "@humanfactor/vernacular-web/vellum";
      const engines = new EDocumentEngines();
      engines.register(new XmiDocumentEngine());
      export const open = (uri: string): Promise<VernacularDocument> => VernacularDocument.open(engines, uri, { behavior: Behavior.create() });
      export const show = (app: AppElement, document: VernacularDocument): void => { app.model = document; };
      export const servers = (app: AppElement) => new VellumServers({ signIn: (server) => app.signIn(server), engineScripts: [], worker: "w.js" });
    `);
    writeFileSync(join(work, "tsconfig.json"), JSON.stringify({
      compilerOptions: { target: "ES2023", lib: ["ES2023", "DOM", "DOM.Iterable"], module: "ESNext", moduleResolution: "Bundler", strict: true, noEmit: true, types: [],
        // elkjs's own declarations don't type-check (elk-api.d.ts indexes a generic by number); apps skip them too.
        skipLibCheck: true },
      files: ["app.ts"],
    }));
    execFileSync(process.execPath, [tsc, "-p", join(work, "tsconfig.json")], { cwd: work, stdio: "inherit" });
    console.log("An app type-checks against its declarations.");
    cpSync(join(web, "../examples/com.humanfactor.emf.vernacular.examples.library/model/versions/2.0.0/library.ecore"),
      join(work, "model/library.ecore"), { recursive: true });
    execFileSync("npx", ["--no-install", "vernacular-generate", "model/library.ecore", "--out", "library.web"], { cwd: work, stdio: "inherit" });
    for (const file of ["package.json", "build.mjs", "src/main.ts", "model/library.vernacular"]) {
      if (!existsSync(join(work, "library.web", file))) throw new Error(`vernacular-generate didn't write ${file}`);
    }
    console.log("vernacular-generate writes an application from the published templates.");
  } finally {
    rmSync(work, { recursive: true, force: true });
  }
}

const staged = stage();
const name = read(join(target, "package.json")).name;
console.log(`${name}@${read(join(target, "package.json")).version} in ${relative(web, target)}:`);
for (const file of pack(target).files.map((file) => file.path).sort()) {
  console.log(`  ${file}`);
}
if (process.argv.includes("--smoke")) {
  smoke(staged);
}

// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// What the TypeScript core shows of agreement/City.library: the same report the Java core writes in
// LibrarianAgreementTest, compared with the same snapshot, librarian.txt, so the two cores can't drift apart.
import { readFileSync } from "node:fs";
import {
  create, type EAnnotation, EClass, EReference, MemoryURIHandler, type EModelElement, type EObject, type EPackage,
} from "@emf-sapwood/core";
import { type EditingDomain, RecordingCommand } from "@emf-sapwood/edit";
import { EDocumentEngines, EDocumentKeyCheck, XmiDocumentEngine } from "@humanfactor/bindery-web";
import { Behavior } from "../../src/behavior.ts";
import { cellText, columnHeader } from "../../src/columns.ts";
import { DeletionPlan, DeletionRules } from "../../src/deletion.ts";
import { Style } from "../../src/diagrams.ts";
import { VernacularDocument } from "../../src/document.ts";
import { FindQuery } from "../../src/find.ts";
import { loadVernacularFiles } from "../../src/file.ts";
import { Navigator, nodeLabel, type TreeNode } from "../../src/navigator.ts";
import { KeyConflictChoices } from "../../src/offline.ts";
import { isEObject } from "../../src/path.ts";
import { nodeCell, objectCell, SortOrder } from "../../src/sorting.ts";
import { Presentation } from "../../src/presentation.ts";
import { ModelRules, RuleRegistry, VALIDATION_SOURCE, Validator, type Problem } from "../../src/validation.ts";
import { librarianBehavior, librarianInteraction } from "../../examples/librarian/behavior.ts";
import type { DropOperation } from "../../src/policies.ts";
import { booksCsv } from "../../examples/librarian/books-csv.ts";
import { librarianPresentation } from "../../examples/librarian/texts.ts";
import { useLanguage } from "../../src/texts.ts";
import { LIBRARIAN_FILE, librarianText, libraryPackage } from "../fixtures.ts";

export const FIXTURE = new URL("City.library", import.meta.url);
/** The snapshots both cores share, by language. */
export const SNAPSHOTS = { en: new URL("librarian.txt", import.meta.url), de: new URL("librarian_de.txt", import.meta.url) };

/** Combines two books, as one command that can be undone. */
class Combining extends RecordingCommand {
  readonly #change: () => void;

  constructor(domain: EditingDomain, change: () => void) {
    super(domain, "Combine");
    this.#change = change;
  }

  protected override prepare(): boolean {
    return true;
  }

  protected override doExecute(): void {
    this.#change();
  }
}

/** The searches both cores run: text in labels and values, and conditions, one of which applies to nothing. */
export const QUERIES = [
  FindQuery.text("austen"),
  FindQuery.text("nature"),
  FindQuery.condition("no author"),
  FindQuery.condition("category = Fiction and no isbn"),
  FindQuery.condition("overdue"),
];

const SEVERITIES = { error: "Error", warning: "Warning", info: "Info" } as const;

/** The last segment of an image's address: the desktop resolves images to bundle URIs, the browser to its own. */
function imageName(image: unknown): string {
  const text = String(image);
  return text.slice(text.lastIndexOf("/") + 1);
}

function libraryClass(ePackage: { getEClassifier(name: string): unknown }): EClass {
  return ePackage.getEClassifier("Library") as EClass;
}

/** A style's values in a fixed order, with - for what is unset. */
function styleText(style: Style): string {
  return [style.shape, style.width, style.height, style.foreground, style.background, style.darkForeground,
    style.darkBackground, style.lineStyle, style.lineWidth, style.arrow].map((value) => value ?? "-").join(" ");
}

/** What the rules in rules.txt find, and the mistakes in them. */
function declaredRules(ePackage: EPackage, objects: EObject[], presentation: Presentation): string[] {
  const metaclass = (name: string) => ePackage.eClass().ePackage!.getEClassifier(name) as EClass;
  const annotations = new Map<EModelElement, EAnnotation>();
  const classes = new Set<EClass>();
  for (const line of readFileSync(new URL("rules.txt", import.meta.url), "utf8").split("\n")) {
    if (line === "" || line.startsWith("#")) {
      continue;
    }
    const [, on, key, value] = /^(\S+) (\S+) (.*)$/.exec(line)!;
    const [className, featureName] = on!.split(".");
    const eClass = ePackage.getEClassifier(className!) as EClass;
    classes.add(eClass);
    const element = featureName === undefined ? eClass : eClass.getEStructuralFeature(featureName)!;
    if (!annotations.has(element)) {
      const annotation = create(metaclass("EAnnotation")) as EAnnotation;
      annotation.eSet("source", VALIDATION_SOURCE);
      annotations.set(element, annotation);
    }
    const detail = create(metaclass("EStringToStringMapEntry"));
    detail.eSet("key", key);
    detail.eSet("value", value);
    (annotations.get(element)!.eGet("details") as { add(entry: EObject): void }).add(detail);
  }
  // The package is registered, so it can't be changed: its elements answer with these instead.
  for (const [element, annotation] of annotations) {
    element.getEAnnotation = (source) => source === VALIDATION_SOURCE ? annotation : null;
  }
  try {
    const lines: string[] = [];
    for (const eClass of classes) {
      const { rules, problems } = ModelRules.read(eClass);
      for (const rule of rules) {
        lines.push(rule.id);
        const validator = new Validator({ rules: new RuleRegistry().add(eClass, rule), presentation });
        for (const problem of objects.flatMap((object) => validator.check(object))) {
          lines.push(`- ${[SEVERITIES[problem.severity], presentation.labelText(problem.object), problem.feature?.name ?? "-",
            problem.message].join(" | ")}`);
        }
      }
      lines.push(...problems.map((problem) => `! ${problem}`));
    }
    return lines;
  } finally {
    for (const element of annotations.keys()) {
      delete (element as Partial<EModelElement>).getEAnnotation;
    }
  }
}

/** The report in English, or in another language that Vernacular and Librarian have. */
export async function typeScriptReport(language = "en"): Promise<string> {
  await useLanguage(language);
  try {
    return await reportIn(language);
  } finally {
    await useLanguage("en");
  }
}

async function reportIn(language: string): Promise<string> {
  const ePackage = await libraryPackage();
  await loadVernacularFiles(ePackage, {
    uri: LIBRARIAN_FILE,
    contents: librarianText("model/library.vernacular"),
    translations: [...language === "en" ? [] : [`_${language}`], ""].map((suffix) => librarianText(`model/library${suffix}.properties`)),
  });
  const memory = new MemoryURIHandler("mem");
  await memory.write("mem:/City.library", readFileSync(FIXTURE));
  const engines = new EDocumentEngines();
  engines.register(new XmiDocumentEngine({ memory }));
  const model = await VernacularDocument.open(engines, "mem:/City.library", {
    validator: Validator.fromAnnotations([ePackage]),
    behavior: Behavior.of(libraryClass(ePackage)) ?? librarianBehavior(ePackage),
    interaction: librarianInteraction(ePackage),
    presentation: librarianPresentation(ePackage),
  });
  await model.validate();
  try {
    const presentation = model.presentation;
    const objects = [model.root, ...model.root.eAllContents()];
    const lines: string[] = [];

    lines.push("# Labels");
    for (const object of objects) {
      const decorations = [...presentation.decorationsOf(object)]
        .map(([corner, decoration]) => `${corner} ${imageName(decoration.image)}`)
        .sort();
      lines.push([object.eClass().name, presentation.labelText(object), presentation.tooltipText(object) ?? "-",
        decorations.join(", ") || "-"].join(" | "));
    }

    const navigator = model.navigator;
    for (const tab of navigator.tabs(model.root.eClass())) {
      lines.push(`# Navigator: ${tab.title}`);
      const visit = (node: TreeNode, depth: number) => {
        lines.push(`${"  ".repeat(depth)}- ${nodeLabel(node, presentation)}`);
        for (const child of navigator.children(node)) {
          visit(child, depth + 1);
        }
      };
      for (const child of navigator.tabChildren(model.root, tab)) {
        visit(child, 0);
      }
    }

    const books = model.root.eClass().getEStructuralFeature("books") as EReference;
    const writers = model.root.eClass().getEStructuralFeature("writers") as EReference;

    // Librarian's tabs show each list without its group, so the groups' labels and decorators are made up here.
    lines.push("# Groups");
    const grouped = Presentation.fromAnnotations()
      .group(writers, "Writers of {name}[, with {books#} books]")
      .group(books, "Books[ <counter>({books#})</counter>]")
      .decorateGroup(writers, "no writers", "none.svg", "topLeft")
      .decorateGroup(books, "any books: no author", "no-author.svg", "bottomRight");
    for (const node of new Navigator(grouped).children({ kind: "object", object: model.root })) {
      if (node.kind === "group") {
        const decorations = [...grouped.groupDecorationsOf(model.root, node.reference)]
          .map(([corner, decoration]) => `${corner} ${imageName(decoration.image)}`).sort();
        lines.push([node.reference.name, nodeLabel(node, grouped), grouped.groupName(model.root.eClass(), node.reference),
          decorations.join(", ") || "-"].join(" | "));
      }
    }

    const book = books.eReferenceType as EClass;
    const columns = model.columns.columnsOf(book);
    lines.push(`# Table: ${presentation.nameOf(book)}`);
    lines.push(columns.map((column) => columnHeader(column, book, presentation)).join(" | "));
    for (const row of model.root.eGet("books") as Iterable<EObject>) {
      lines.push(columns.map((column) => cellText(column, row, presentation)).join(" | "));
    }

    // The rows as sorted by each column, as their places in the list; ties keep the order of the sort before.
    lines.push(`# Table sorted: ${presentation.nameOf(book)}`);
    const rows = [...model.root.eGet("books") as Iterable<EObject>];
    const tableOrder = new SortOrder();
    for (const column of columns) {
      for (const direction of ["up", "down"]) {
        tableOrder.sortBy(column.id);
        const sorted = tableOrder.sort(rows, columns, (each, row) => objectCell(each, row, presentation));
        lines.push(`${columnHeader(column, book, presentation)} ${direction} | ${sorted.map((row) => rows.indexOf(row)).join(" ")}`);
      }
    }

    // Each column shows a row's own feature of its name, whatever the row's class.
    const treeColumns = model.columns.treeColumnsOf(model.root.eClass());
    lines.push(`# Tree-table: ${presentation.nameOf(model.root.eClass())}`);
    lines.push(treeColumns.map((column) => columnHeader(column, null, presentation)).join(" | "));
    for (const object of objects) {
      lines.push(treeColumns.map((column) => cellText(column, object, presentation)).join(" | "));
    }

    // The children of each node, from the top, as sorted by each column.
    lines.push(`# Tree-table sorted: ${presentation.nameOf(model.root.eClass())}`);
    const treeOrder = new SortOrder();
    const labelsBelow = (node: TreeNode): string[] =>
      treeOrder.sort(model.navigator.children(node), treeColumns, (each, child) => nodeCell(each, child, presentation))
        .flatMap((child) => [nodeLabel(child, presentation), ...labelsBelow(child)]);
    for (const column of treeColumns) {
      for (const direction of ["up", "down"]) {
        treeOrder.sortBy(column.id);
        lines.push(`${columnHeader(column, null, presentation)} ${direction} | ${
          labelsBelow({ kind: "object", object: model.root }).join("; ")}`);
      }
    }

    lines.push("# Derived values");
    for (const object of objects) {
      for (const feature of object.eClass().eAllStructuralFeatures) {
        if (feature.derived) {
          lines.push([object.eClass().name, presentation.labelText(object), feature.name,
            String(object.eGet(feature))].join(" | "));
        }
      }
    }

    lines.push("# Initial values");
    for (const reference of model.root.eClass().eAllContainments) {
      const made = create(reference.eReferenceType as EClass);
      const set = Behavior.of(made)?.initialize(made, model.root) ?? [];
      lines.push([`${reference.name} ${made.eClass().name}`,
        set.map((feature) => `${feature.name} = ${String(made.eGet(feature))}`).join(", ") || "-"].join(" | "));
    }

    lines.push("# Choices");
    for (const object of objects) {
      for (const field of model.form(object).fields) {
        if (field.feature instanceof EReference) {
          const choices = field.choices.map((choice) => isEObject(choice) ? presentation.labelText(choice) : "(none)");
          lines.push([object.eClass().name, presentation.labelText(object), field.feature.name, choices.join(", ")]
            .join(" | "));
        }
      }
    }

    // Each class's form, as both cores lay it out: its pages and the features or paths each shows.
    lines.push("# Forms");
    const shownClasses = new Set<string>();
    for (const object of objects) {
      const className = object.eClass().name ?? "";
      if (shownClasses.has(className)) {
        continue;
      }
      shownClasses.add(className);
      const pages = model.form(object).pages.map((page) => `${page.title}: ${page.sections
        .flatMap((section) => section.fields)
        .map((field) => field.feature?.name ?? field.path!.toString()).join(", ")}`);
      lines.push([className, ...pages].join(" | "));
    }

    // The business keys that forms show as taken: of each book, and of a new one given each ISBN in turn.
    lines.push("# Keys");
    const allBooks = [...(model.root.eGet("books") as Iterable<EObject>)];
    for (const each of allBooks) {
      const form = model.form(each);
      for (const field of form.fields) {
        const key = form.keyProblem(field);
        if (key !== null) {
          lines.push([presentation.labelText(each), field.feature!.name, key.message].join(" | "));
        }
      }
    }
    for (const isbn of new Set(allBooks.map((each) => each.eGet("isbn")))) {
      const wizard = model.newObject(model.root, model.newChildren(model.root).find((child) => child.reference === books)!);
      const field = wizard.form.field("isbn")!;
      field.setValue(isbn);
      lines.push([`new Book with ISBN '${String(isbn ?? "")}'`, wizard.form.keyProblem(field)?.message ?? "-",
        wizard.complete ? "can be added" : wizard.problem].join(" | "));
    }

    lines.push("# Problems");
    const order = (problem: Problem) => objects.indexOf(problem.object);
    const problems = [...model.problems.problems].sort((a, b) =>
      order(a) - order(b) || (a.feature?.name ?? "").localeCompare(b.feature?.name ?? "") || a.message.localeCompare(b.message));
    for (const problem of problems) {
      lines.push([SEVERITIES[problem.severity], presentation.labelText(problem.object), problem.feature?.name ?? "-",
        problem.message].join(" | "));
      // Each fix it offers, and what the feature is after it: made, and undone.
      for (const fix of problem.fixes ?? []) {
        const before = problem.object.eGet(problem.feature!);
        model.fix(problem, fix);
        lines.push(`- ${fix.label} | ${problem.feature!.name} = ${String(problem.object.eGet(problem.feature!))} | ${model.undoLabel}`);
        model.undo();
        lines.push(`- undone | ${problem.feature!.name} = ${String(problem.object.eGet(problem.feature!))}`);
        if (problem.object.eGet(problem.feature!) !== before) {
          throw new Error(`Undoing "${fix.label}" didn't restore what was there.`);
        }
      }
    }
    lines.push("# Declared rules", ...declaredRules(ePackage, objects, presentation));
    lines.push("# Find");
    for (const query of QUERIES) {
      const result = model.find(query);
      lines.push(result.describe());
      for (const match of result.matches) {
        lines.push(`- ${presentation.labelText(match.object)} | ${match.where}`);
      }
      if (result.problem !== null) {
        lines.push(`! ${result.problem}`);
      }
    }

    lines.push("# Deletion");
    const rules = DeletionRules.fromAnnotations();
    const writerList = [...(model.root.eGet("writers") as Iterable<EObject>)];
    const bookList = [...(model.root.eGet("books") as Iterable<EObject>)];
    const resourceSet = model.document.editingDomain.resourceSet;
    const selections: EObject[][] = [...writerList.map((each) => [each]), ...bookList.map((each) => [each]), writerList];
    for (const selection of selections) {
      const plan = DeletionPlan.create(selection, rules, resourceSet);
      lines.push(`- ${plan.isAllowed ? "allowed" : "refused"} | `
        + plan.describe((object) => presentation.labelText(object), (reference) => presentation.nameOf(reference)).join(" "));
    }

    // What a drop or a paste does, through each core's own commands: whether it is allowed, how, and the objects it
    // leaves changed or added, each done and undone in turn.
    lines.push("# Drops and pastes");
    const [austen, darwin] = writerList;
    const [emma, persuasion] = bookList;
    const label = (object: EObject) => presentation.labelText(object);
    const changed = (objects: readonly EObject[]) => objects.map((object) => object.eClass().name === "Book"
      ? `${label(object)} (isbn ${String(object.eGet("isbn") ?? "") || "-"})` : label(object)).join(", ");
    const drops: [EObject, EObject, DropOperation][] = [[emma, darwin, "move"], [emma, model.root, "move"],
      [emma, model.root, "copy"], [austen, darwin, "move"]];
    for (const [dragged, target, operation] of drops) {
      const plan = model.planDrop(target, [dragged], { operation });
      const description = `- drop ${label(dragged)} on ${label(target)}, ${operation}`;
      if (plan.operation === null) {
        lines.push(`${description} | refused`);
        continue;
      }
      lines.push(`${description} | ${plan.operation} | ${changed(model.drop(plan))}`);
      model.undo();
    }
    model.copy([persuasion]);
    for (const target of [model.root, emma]) {
      const description = `- paste ${label(persuasion)} into ${label(target)}`;
      if (model.planPaste(target).reason !== null) {
        lines.push(`${description} | refused`);
        continue;
      }
      lines.push(`${description} | pasted | ${changed(model.paste(target))}`);
      model.undo();
    }

    // What the dialog for a duplicate key shows, and what combining the books that share one gives: the last is the one
    // kept, as if it alone were committed, and takes what only the others have.
    lines.push("# Combining");
    for (const duplicate of new EDocumentKeyCheck(model.keyPolicies).check([model.root])) {
      const kept = duplicate.elements.at(-1)!;
      const mine = duplicate.elements.slice(0, -1);
      const { reference, keys, onDuplicate } = duplicate.policy;
      const conflict = { reference, owner: duplicate.owner, keys, values: duplicate.values, mine, theirs: [kept],
        rejected: onDuplicate === "reject" };
      const choices = new KeyConflictChoices(model, [conflict], () => duplicate.getDifferences(kept, mine));
      const [row] = choices.rows;
      lines.push([row.key, row.in, row.mine, row.theirs].join(" | "));
      row.features.forEach((each) => lines.push(`- differs | ${each.name} | ${each.mine} | ${each.theirs}`));
      choices.values(row).forEach((each) =>
        lines.push(`- ${each.readOnly ? "lost" : "choose"} | ${each.name} | ${each.mine} | ${each.theirs}`));
      for (const source of choices.sources(row)) {
        const { commandStack, editingDomain } = model.document;
        commandStack.execute(new Combining(editingDomain, () =>
          duplicate.combine(kept, mine, () => source, [model.root])));
        const count = [...model.root.eGet("books") as Iterable<EObject>].length;
        lines.push(`- take ${choices.whose(row, source)} | ${changed([kept])} | ${kept.eGet("pages")} pages | ${count} books`);
        model.undo();
      }
    }

    lines.push("# Export: Books as CSV");
    lines.push(...(await (await model.exportWith(booksCsv(ePackage).exporter)).text()).split("\n").slice(0, -1));

    for (const diagram of model.diagrams.diagramsOf(model.root.eClass())) {
      lines.push(`# Diagram: ${diagram.name} (${diagram.layout})`);
      const content = diagram.content(model.root);
      for (const node of content.nodes) {
        const inside = node.parent === null ? "" : ` in ${presentation.labelText(node.parent)}`;
        lines.push(`- ${presentation.labelText(node.object)}${inside} | ${styleText(node.style())}`);
      }
      for (const edge of content.edges) {
        lines.push(`- ${presentation.labelText(edge.source)} -${edge.definition.reference.name}-> `
          + `${presentation.labelText(edge.target)} | ${styleText(edge.style())}`);
      }
    }
    return lines.join("\n") + "\n";
  } finally {
    await model.close();
  }
}

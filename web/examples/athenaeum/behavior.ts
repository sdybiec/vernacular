// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// What Athenaeum's model files can't say, as the Java example's class Athenaeum: what day a loan starts and ends, what may
// be chosen for one, Return and Renew, and what dropping and copying do. The derived values, which the desktop has in
// generated code, are here too, since the browser reads the model without any.
import type { EClass, EObject, EPackage, EStructuralFeature } from "@emf-sapwood/core";
import { AddCommand, CompoundCommand, SetCommand, type Command, type EditingDomain } from "@emf-sapwood/edit";
import { Interaction, ObjectAction } from "../../src/actions.ts";
import { Behavior } from "../../src/behavior.ts";
import { today } from "../../src/days.ts";
import { Fix } from "../../src/fixes.ts";
import { loadEcore } from "../../src/metamodels.ts";
import { modelText } from "../../src/model-texts.ts";
import { CopyPolicy, Drop } from "../../src/policies.ts";
import { formatMessage, ModelRules, Rule, type RuleRegistry } from "../../src/validation.ts";

/** The model's packages, the library's first: each has files of its own. */
export const PACKAGES = ["athenaeum", "catalog", "people", "circulation"] as const;

/** How long a loan is, in days. */
export const LOAN_DAYS = 21;

/** What an object's many-valued feature holds. */
export const values = (object: EObject, name: string) => [...object.eGet(name) as Iterable<EObject>];

/** Loads the packages from the texts of their .ecore files, in PACKAGES' order. */
export function loadPackages(uris: readonly string[], texts: readonly string[]): Promise<EPackage[]> {
  return loadEcore(uris.map((uri, i) => ({ uri, contents: texts[i] })));
}

const eClass = ([, ...packages]: readonly EPackage[], name: string) =>
  packages.map((each) => each.getEClassifier(name)).find((each) => each !== null && each !== undefined) as EClass;

/** Finds a feature by its class's name and its own. */
const features = (packages: readonly EPackage[]) => (owner: string, name: string): EStructuralFeature =>
  eClass(packages, owner).getEStructuralFeature(name)!;

/**
 * The model's derived values. A new loan starts today, for a copy of its branch that can be lent, to somebody
 * who may borrow. New borrowers and employees join today.
 */
export function athenaeumBehavior(packages: readonly EPackage[]): Behavior {
  const feature = features(packages);
  return Behavior.create()
    .derived(feature("Writer", "workCount"), (writer) => values(writer, "works").length, "works")
    .derived(feature("Copy", "onLoan"), (copy) => values(copy, "loans").some(isOut), "loans.returned")
    .derived(feature("Loan", "overdue"), (loan) => isOut(loan) && loan.eGet("due") != null && (loan.eGet("due") as Date) < today(),
      "due, returned")
    .initial(feature("Borrower", "joined"), () => today())
    .initial(feature("Employee", "hired"), () => today())
    .initial(feature("Loan", "borrowed"), () => today())
    .initial(feature("Loan", "due"), () => today(LOAN_DAYS))
    .choices(feature("Employee", "manager"), (employee, offered) => offered.filter((each) => each !== employee))
    .choices(feature("Loan", "borrower"), (loan, offered) => offered.filter((each) =>
      each === null || (each as EObject).eGet("blocked") !== true || each === loan.eGet("borrower")))
    .choices(feature("Loan", "copy"), (loan, offered) => offered.filter((each) => each === null || canLend(each as EObject, loan)));
}

const isOut = (loan: EObject) => loan.eGet("returned") == null;

function canLend(copy: EObject, loan: EObject): boolean {
  const work = copy.eGet("work") as EObject | null;
  return copy === loan.eGet("copy") || (copy.eGet("onLoan") !== true && work !== null && work.eGet("referenceOnly") !== true
    && Behavior.parentOf(loan) === copy.eContainer());
}

/**
 * The rules the packages declare, and one that needs to count days: a loan isn't due before it was borrowed. Its fix gives
 * it the usual time.
 */
export function athenaeumRules(packages: readonly EPackage[]): RuleRegistry {
  const due = features(packages)("Loan", "due");
  // From circulation.properties, in the page's language.
  const text = (key: string, ...values: readonly unknown[]) => {
    const found = modelText(due.eContainingClass!.ePackage!, `%${key}`);
    return found === null ? key : formatMessage(found, ...values);
  };
  return ModelRules.registry(...packages).add(eClass(packages, "Loan"),
    Rule.of("circulation.Loan.dueAfterBorrowed", "General", "A loan isn't due before it was borrowed.", (loan, reporter) => {
      const [borrowed, ends] = [loan.eGet("borrowed") as Date | null, loan.eGet("due") as Date | null];
      if (borrowed && ends && ends < borrowed) {
        const usual = new Date(borrowed.getFullYear(), borrowed.getMonth(), borrowed.getDate() + LOAN_DAYS);
        reporter.report("error", text("dueAfterBorrowed"), due,
          [Fix.set(text("makeItDue", LOAN_DAYS), loan, due, usual)]);
      }
    }));
}

/**
 * Return and Renew for loans; the other actions are in the model files. A work dropped on a reading list is added to it,
 * and one dropped on a writer becomes theirs. A copied card or book has no number, since that names one.
 */
export function athenaeumInteraction(packages: readonly EPackage[]): Interaction {
  const feature = features(packages);
  const loan = eClass(packages, "Loan");
  const book = eClass(packages, "Book");
  const work = eClass(packages, "Work");
  const whyNotOut = (loans: readonly EObject[]) => (loans.every(isOut) ? null : "Already returned");
  const works = (objects: readonly EObject[]) => objects.every((each) => work.isSuperTypeOf(each.eClass()));
  const setting = (name: string, value: () => Date) => (domain: EditingDomain, object: EObject) =>
    new SetCommand(domain, object, feature("Loan", name), value());
  return Interaction.fromAnnotations()
    .action(ObjectAction.on(loan, "return", "Return").enabledWhen(whyNotOut).command(setting("returned", () => today())))
    .action(ObjectAction.on(loan, "renew", "Renew").enabledWhen(whyNotOut).command(setting("due", () => today(LOAN_DAYS))))
    .drop(eClass(packages, "ReadingList"), ({ domain, target, objects }) => (works(objects)
      ? Drop.link(each(objects, "Add %d Works to List", (added) =>
        new AddCommand(domain, target, feature("ReadingList", book.isSuperTypeOf(added.eClass()) ? "books" : "recordings"), [added])))
      : null))
    .drop(eClass(packages, "Writer"), ({ domain, target, objects }) => (works(objects)
      ? Drop.link(each(objects, "Change Writer of %d Works", (theirs) => new SetCommand(domain, theirs, feature("Work", "writer"), target)))
      : null))
    .copy(eClass(packages, "Borrower"), CopyPolicy.clearing(feature("Borrower", "cardNumber")))
    .copy(eClass(packages, "Copy"), CopyPolicy.clearing(feature("Copy", "barcode")));
}

/** One command, which the editing domain labels, or one for each object with a label of its own. */
function each(objects: readonly EObject[], label: string, command: (object: EObject) => Command): Command {
  return objects.length === 1 ? command(objects[0]) : new CompoundCommand(objects.map(command), label.replace("%d", `${objects.length}`));
}

// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// Librarian's behavior in code, as the Java example's Library.createBehavior(): a writer's bookCount counts their
// books, addBook(title) adds a book by them to the library, which the navigator offers as "Add book", a book's title
// loses the spaces around it whenever it changes, a new book starts out "Untitled", and a book's author is chosen
// from the writers of its own library.
import { create, type EClass, type EList, type EObject, type EPackage } from "@emf-sapwood/core";
import { SetCommand } from "@emf-sapwood/edit";
import { Behavior } from "../../src/behavior.ts";

export function librarianBehavior(ePackage: EPackage): Behavior {
  const writer = ePackage.getEClassifier("Writer") as EClass;
  const book = ePackage.getEClassifier("Book") as EClass;
  const title = book.getEStructuralFeature("title")!;
  const books = writer.getEStructuralFeature("books")!;
  return Behavior.create()
    .derived(writer.getEStructuralFeature("bookCount")!, (author) => (author.eGet(books) as EList<EObject>).size, "books")
    .operation(writer.eOperations.get(0), (author, [text]) => {
      // Added before its title is set, so the title's reaction sees the change: reactions watch the model's objects.
      const added = create(book);
      ((author.eContainer() as EObject).eGet("books") as EList<EObject>).add(added);
      added.eSet(title, text);
      added.eSet("author", author);
      return null;
    })
    .initial(title, () => "Untitled")
    .choices(book.getEStructuralFeature("author")!, (changed, offered) => {
      const library = changed.eContainer();
      return library === null
        ? offered
        : offered.filter((each) => each === null || (each as EObject).eContainer() === library);
    })
    .react(title, (domain, changed, change) =>
      typeof change.newValue === "string" && change.newValue !== change.newValue.trim()
        ? new SetCommand(domain, changed, title, change.newValue.trim())
        : null);
}

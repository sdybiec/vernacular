// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// A book's author set from one writer to another undoes and redoes, though a writer's books, its opposite, can't be
// changed: Sapwood 0.5.1 puts the list back through the author, as Java EMF does.
import assert from "node:assert/strict";
import { test } from "node:test";
import { create, ResourceSet, type EList, type EObject } from "@emf-sapwood/core";
import { EditingDomain, SetCommand, UNSET_VALUE } from "@emf-sapwood/edit";
import { eClass, libraryPackage } from "./fixtures.ts";

async function library() {
  const ePackage = await libraryPackage();
  const writer = eClass(ePackage, "Writer");
  const book = eClass(ePackage, "Book");
  const root = create(eClass(ePackage, "Library"));
  const ann = create(writer);
  const ben = create(writer);
  const emma = create(book);
  (root.eGet(eClass(ePackage, "Library").getEStructuralFeature("writers")!) as EList<EObject>).addAll([ann, ben]);
  (root.eGet(eClass(ePackage, "Library").getEStructuralFeature("books")!) as EList<EObject>).add(emma);
  const resources = new ResourceSet();
  resources.createResource("mem:/library.xmi").contents.add(root);
  const author = book.getEStructuralFeature("author")!;
  const books = writer.getEStructuralFeature("books")!;
  assert.equal(books.changeable, false);
  const booksOf = (w: EObject) => [...(w.eGet(books) as EList<EObject>)];
  return { domain: new EditingDomain(resources), ann, ben, emma, author, booksOf };
}

test("moving a book to another author undoes and redoes", async () => {
  const { domain, ann, ben, emma, author, booksOf } = await library();
  domain.execute(new SetCommand(domain, emma, author, ann));
  domain.execute(new SetCommand(domain, emma, author, ben));
  assert.equal(emma.eGet(author), ben);
  assert.deepEqual([booksOf(ann), booksOf(ben)], [[], [emma]]);

  domain.commandStack.undo();
  assert.equal(emma.eGet(author), ann);
  assert.deepEqual([booksOf(ann), booksOf(ben)], [[emma], []]);

  domain.commandStack.redo();
  assert.equal(emma.eGet(author), ben);
  assert.deepEqual([booksOf(ann), booksOf(ben)], [[], [emma]]);
});

test("clearing a book's author undoes", async () => {
  const { domain, ann, emma, author, booksOf } = await library();
  domain.execute(new SetCommand(domain, emma, author, ann));
  domain.execute(new SetCommand(domain, emma, author, author.unsettable ? UNSET_VALUE : null));
  assert.equal(emma.eGet(author), null);
  assert.deepEqual(booksOf(ann), []);

  domain.commandStack.undo();
  assert.equal(emma.eGet(author), ann);
  assert.deepEqual(booksOf(ann), [emma]);
});

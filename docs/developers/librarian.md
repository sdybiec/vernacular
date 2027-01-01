# Example: Librarian

`examples/com.humanfactor.emf.vernacular.examples.library` is a complete application with no generated code. It
consists of `library.ecore`, a Vernacular model file `model/library.vernacular`, EMF's
reflective item providers, and four small classes. Its file and annotations set up:
- styled labels (`<bold>{title}</bold>[ <qualifier>by {author}</qualifier>]`) and book tooltips;
- a decorator marking books without an author, books sorted by title, and a navigator filter
  that hides books without an author;
- a File Under Science action in the books' context menu, for fiction;
- the navigator's People and Holdings tabs;
- books partitioned by first letter;
- [icons drawn from designs](presentation/icons.md#an-example-librarians-icons), in a palette of its own;
- the table's columns and the New Book wizard;
- its names, labels, titles and messages in [English and German](application/translation.md), in `model/library.properties` and
  `model/library_de.properties`; start it with `-nl de`, or use a browser set to German;
- the rule that a writer can't be deleted while a book names them;
- validation rules: titles and names are required, ISBNs should be 13 digits, no two books share a title, and
  fiction should have an author, which is a [condition on the book](validation.md#rules-in-the-model). A Problems
  view lists the problems.
- a [business key](validation.md#business-keys): a library's books are told apart by ISBN, whatever its case and extra spaces. If two
  librarians add the same book to a library on a Vellum or CDO server, the second is asked which to keep
- a preference, "Mark books without an author", that turns the decorator off
  (`no author and $flagUnattributed`), under Window > Preferences.
- a "Writers and books" diagram, under Window > Open Diagram: writers as ellipses, books with
  their authors as lines, and books without an author in red. Its palette creates writers and
  books, and its Author tool draws a line from a book to its writer.
- working offline: File > Open from Server... checks a library out from a Vellum, CDO or EMFStore server, and
  Commit, Update and Sync exchange changes with it (`OfflineActions.install(advisor)` in
  `LibraryApplication`). The window title says "out of date" while the server has a newer version.

![Librarian, with books by first letter, a mark on those without an author, and the problems found](../guide/images/librarian.png)

Its code (`Library.createBehavior()`, `Library.createInteraction()` and `Library.getDocument()`) adds:
- a writer's derived `bookCount`, and the `addBook(title)` operation offered as "Add book";
- new books starting out "Untitled", titles losing surrounding spaces, and a book's author
  chosen from its own library's writers;
- drop and copy policies: books dropped on a writer in the navigator become theirs, and a copied or
  pasted book has no ISBN, since an ISBN names one book;
- a warning before saving books without an author;
- File > Import and Export of books as CSV (`BooksCsv`), where an import is one undoable
  command that adds any writers it doesn't know.

The model has two versions under `model/versions`. In 2.0.0 a writer's `fullName` became `name`
and a book's `pageCount` became `pages`, so libraries saved with 1.0.0 open upgraded.

[Designing in Eclipse](presentation/workbench.md#a-first-change) changes its model file step by step.

To run it from Eclipse, import the projects ([Working in Eclipse](../contributing/eclipse.md)) and launch `Librarian.launch`.
`Librarian 2.launch` starts a second one beside it, to edit one library on a CDO server from both, as
[Two librarians, one library](../guide/together.md) does.

`tests/com.humanfactor.emf.vernacular.examples.library.tests` runs inside Librarian itself. Its own advisor
opens the window, and the tests drive the navigator, a table editor, saving and upgrading,
the preference, importing and exporting, and the diagram. `LibrarianOfflineTest` starts a
Vellum server in process: it checks a library out, changes it while the server is down, then
updates and syncs once it is back. It also has two librarians add the same book. `LibrarianCdoOfflineTest` and `LibrarianEmfStoreOfflineTest` do
the same against a CDO and an EMFStore server, with another librarian's changes coming in by
Update and Sam's going out by Sync. `LibrarianLiveTest` has both edit one library on a CDO server at once: a change
arriving, a lock, a conflict and a merge.

## Try it in your browser

The browser version of Librarian runs below: the same model file, built from `web/examples/librarian`
on [browser Vernacular](application/browser.md). It opens a sample library, kept in your browser's
private file system, so changes stay on your computer and are still there when you come back.
<a href="../../demo/librarian/" target="_blank">Open it in its own tab</a>.

Some things to try:

- **View > Open Tree-Table** shows the whole library as a tree with columns. Double-click a cell to edit it.
- **Copy a book**, open Librarian in a second tab, and paste it there. The copy has no ISBN, because an ISBN names one book.
- **Give a book another's ISBN.** The form says it is taken, and Problems lists the two books.
- **Diagram > Open Diagram** draws writers and books. Its Author tool gives a book its writer.

<iframe src="../../demo/librarian/" title="Librarian in the browser" loading="lazy"
        style="width: 100%; height: 640px; border: 1px solid var(--md-default-fg-color--lightest); border-radius: 4px;"></iframe>

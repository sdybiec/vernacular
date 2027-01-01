# A tour of Librarian

Librarian, Vernacular's example application, keeps a library's writers and books. It is deliberately
dynamic: it uses `library.ecore` with EMF's reflective item providers rather than generated domain
classes. Its model has a `Library` that contains `writers` and `books`, a `Book` whose `author` refers
to a `Writer` (with the opposite `Writer.books`), and a `Category` enumeration.
[Example: Librarian](../developers/librarian.md) lists everything it sets up and where.

![From Ecore to a working application](images/02_model_to_application.svg)

*Figure 1. Library's two containment lists become navigator tabs; the model file gives a book's
label, columns and form; behavior adds a writer's book count, actions and rules. The screen is a
simplified sketch.*

## Start Librarian

- **In the browser:** [try it on this site](../developers/librarian.md#try-it-in-your-browser), or
  build it yourself as [In the browser](../developers/application/browser.md) explains.
- **On the desktop:** set up Eclipse as [Working in Eclipse](../contributing/eclipse.md) explains,
  then run the checked-in `Librarian.launch` (Run > Run Configurations, Eclipse Application,
  `Librarian`). It runs the application
  `com.humanfactor.emf.vernacular.examples.library.application`. Use File > New to create a
  `.library` document; Librarian keeps one library open at a time, and a new one starts unchanged.

![Anatomy of a Vernacular workbench](images/03_librarian_desktop_anatomy.svg)

*Figure 2. The parts of a Vernacular workbench, in an illustrative arrangement of Librarian's views
(a mockup, not a screenshot): the navigator's tabs, partitions, a table, a form, Problems and
Properties.*

## Explore it in five minutes

1. **People.** Select the People tab and use New Child to create a writer, such as Jane Austen.
   Enter a name and finish.
2. **Holdings.** Create a book under Holdings. The wizard's Book page asks for the title and ISBN;
   its Details page for the pages, category and author. Choose your writer.
3. **Other views.** Open a list in a table, and select the book to see it in the Form and
   Properties views. Change its title and watch the navigator follow. Undo reverses the change, and
   Save keeps it.

A new book starts with the title "Untitled". Librarian trims spaces around titles, groups books by
their first letter, offers Add book on a writer, and marks books without an author.

## Everyday navigation and editing

The navigator, tables, forms, Problems view and document actions aren't separate copies: they all
work on the same open model and the same command stack.

| Where | What to do |
|---|---|
| Navigator | Switch between tabs; expand groups and partitions; create or select objects from context menus. The view menu turns the model file's filters on and off. |
| Table | Open a list in a table. Enter or F2 edits a cell, and Tab moves between cells. Click a column's header to sort, and again to reverse. |
| Properties and Form | Select an object and change its values, each with an editor for its type. A form can follow the class's layout and show fields only when they apply. A value that doesn't parse isn't set. |
| Contents and References | Window > Show View shows an object's contents, or the objects that refer to it. Pin a view to keep its object while the selection moves on. |
| Problems | See the model's current problems, select the object a problem is about, or apply its quick fix. |
| Find | Edit > Find (Ctrl+F) searches for text or a condition, in the whole document or the selected object; open a result to show its object. |

- **Undo and Redo** cover every view of the document. Each change, quick fix, import or new object
  is one command, and the menu names it.
- **Save and Save As** save the document, not each editor. An asterisk in the title means unsaved
  changes, and New, Open, Close and Exit ask about them.
- **Cut, Copy, Paste and Delete** act on the selected objects. Delete says what else it will change,
  and can refuse. Selecting a group or partition acts on its objects, since groups aren't stored. In the
  browser, what you copy in one tab can be pasted in another.
- **Actions** in an object's context menu depend on its class and state.

![One model, multiple synchronized views](images/04_synchronized_views.svg)

*Figure 3. A title changed in the form is one command on the document; the navigator, table and
diagram show the new title from the same model, and Undo puts it back.*

In the browser, View > Open Tree-Table shows everything in the library as one tree with columns, in a
tab of its own.

**Try it:** right-click a fiction book and choose File Under Science, then Undo to put its category
back. Select a writer: the References view shows the books that name them. Find part of a title.

## Find, import and export, preferences

**Search a library.** Choose Edit > Find, then text or a condition, in the whole document or the
selected object. Text matches labels and values; the condition `no author` finds books without an
author, and classes it doesn't apply to are skipped. Opening a result shows its object in the
navigator, and the Find view stays open as you work. On a shared CDO model, Find runs on the server
where it can; see [Finding](../developers/application/finding.md).

**Import and export a CSV catalog.** Librarian reads and writes UTF-8 CSV, one book per line, with
a header line:

```text
title,isbn,pages,category,author
Emma,9780141439587,474,Fiction,Jane Austen
A Brief History of Time,,256,Science,Stephen Hawking
```

1. File > Import > Books from CSV reads a file. Writers are matched by name, and unknown names
   become new writers. Import adds books; it doesn't look for duplicates.
2. Check the Problems view: two books with the same title break the unique-title rule. One Undo
   takes back the whole import, new writers included. Save when you are happy with it.
3. File > Export > Books as CSV writes the catalog's fields, not the whole library or its history;
   Save keeps the library itself.

**Preferences.** In Window > Preferences (Edit > Preferences in the browser), turn off Mark books
without an author. The decorator changes at once and the setting is kept between sessions; it
changes no books and doesn't turn off the warning before saving books without an author. **Theme**
chooses between light, dark and the system's setting.

## Next

- [Two librarians, one library](together.md): edit a library with someone else at the same time.
- [Validation](../developers/validation.md): the rules Librarian checks and how to declare your own.
- [Where each customization goes](../developers/customizations.md): the model file, annotations,
  behavior and code.
- [Desktop and browser](platforms.md): what each platform offers.

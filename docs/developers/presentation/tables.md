# Tables

`ModelTable` shows one list of a model, such as a library's books, with a row per object.
Choose its columns with a `columns` annotation on the row class. Write `label` for the rows'
labels and icons:

```
columns = "label, pages, author"
```

Without the annotation, a table shows the label and then every stored, changeable attribute and
single reference. A subclass uses its superclass's columns.

In Eclipse, the workbench's [table designer](workbench.md#the-table-designer) arranges the columns on the table. In the Vernacular
model file, a column can also have a `width` in pixels and an `alignment`, for the desktop and the browser:

```xml
<tables name="Book">
  <columns xsi:type="vernacular:LabelColumn" width="260"/>
  <columns xsi:type="vernacular:FeatureColumn" feature="pages" width="80" alignment="right"/>
</tables>
```

A width that a user gives a column comes before the file's. `Column.withWidth` is the same in code.

```java
ModelTable table = new ModelTable(parent, editingDomain, adapterFactory,
        TableColumns.fromAnnotations().getColumns(LibraryPackage.Literals.BOOK));
table.setInput(library, LibraryPackage.Literals.LIBRARY__BOOKS);
table.hookContextMenu(new EditorContextMenu(editingDomain, Initialization.fromAnnotations()));
```

- Cells use the property sheet's editors, and each edit is one undoable command.
- Enter or F2 edits a cell, Tab moves to the next one, and the arrow keys move around.
- Clicking a header sorts by that column, and clicking it again reverses the order. Ties are
  broken by the columns sorted before. Empty cells come first, and numbers, dates and enumeration
  values sort by value. Anything else sorts by its text in the order of the user's language, which
  Java and the browser can each see a little differently, such as for a space between two words.
- On the desktop, **Column** in the context menu sorts by the focused cell's column, moves it and changes its width, without a pointer.
- `saveState` and `restoreState` keep the column widths, column order and sort order.
- The table follows the model. With nothing selected, New Child adds to the list.

## Path and computed columns

A column can show what a **path** reaches from each row. In a `columns` or `treeColumns` spec, in
the Vernacular model file's `feature`, or in code:

```
columns = "label, title, author.name, ^.name"
```

```java
Column.path(LibraryPackage.Literals.BOOK, "author.name")
```

Its header is the path's display names, such as "Author Name". Where every step but the last
reaches one object, the cell shows and edits that object's feature, so editing a book's author
name renames the writer; past a many-valued step it lists every value reached and can't be
edited. Mistakes in a path are reported with the column, when the spec is read or the file is
loaded.

A **computed** column finds its cells in code. It names the paths its function reads, so cells
refresh when anything on them changes:

```java
Column.computed(BOOK, "due", "Due", book -> nextDue(book), "loans.due")
        .withText(due -> due == null ? "" : due.format(DATE))
        .withImage(book -> overdue(book) ? lateIcon : null)
        .withEdit((book, text) -> renewCommand(book, LocalDate.parse(text, DATE)))
```

- Sorting compares enumeration values by their number, other values of the same comparable type by value,
  and anything else by text.
- Objects show their labels and icons, lists their items separated by commas, anything else
  its `toString`, unless `withText` says otherwise.
- `withImage` returns anything EMF's image registry accepts.
- `withEdit` edits the cell as text and returns the one command that applies it, run as one
  undoable change; `null` changes nothing. Without it the column can't be edited.
- The column's id is what `saveState` saves, so keep it stable.

Any column can also have **tooltips** of its own: `Column.of(PAGES).withToolTip(book -> …)`.
The label column shows the rows' tooltips unless given its own.

A column's cells and header can be centered or right-aligned:
`Column.of(PAGES).withAlignment(SWT.CENTER)`. In a tree table the first column, which holds the
tree, stays left-aligned.

A column of a yes or no, such as `referenceOnly`, shows a check mark for yes and nothing for no, and is centered unless its
alignment says otherwise. Where [nobody knows](properties.md#values-nobody-knows), it shows a dash.

## Tree tables

`ModelTreeTable` shows everything below one object as a tree, the way the navigator does (with its
group nodes), and adds columns beside it. Rows can be of different classes, so a column is matched
by feature name: a `name` column shows each row's own `name`, and it is blank for rows that have
no such feature. Group nodes show only their labels.

Choose the columns with a `treeColumns` annotation on the root's class. The names refer to
features of the classes below it:

```
treeColumns = "label, name, title, pages"
```

Without the annotation, the tree shows the label and then the default table columns of every
class below the root, one column per name.

```java
ModelTreeTable tree = new ModelTreeTable(parent, editingDomain, adapterFactory,
        TableColumns.fromAnnotations().getTreeColumns(LibraryPackage.Literals.LIBRARY));
tree.setInput(library);
```

Editing, keyboard navigation, sorting (which sorts the children of each node) and `saveState` work
as they do in `ModelTable`. Any change in the model refreshes the tree, and expanded nodes stay
expanded.

In the browser, [`<vn-tree-table>`](../application/browser.md) shows the same columns, and `<vn-app>` opens one from its View
menu. Both platforms sort in the same way.

## Grids

`ModelGrid` is a `ModelTable` drawn by [Nebula's Grid](https://eclipse.dev/nebula/widgets/grid/grid.php),
for tables that need what a grid adds:

```java
Column elapsed = Column.computed(CREW, "elapsed", "Elapsed", crew -> elapsed(crew), "results")
        .withAlignment(SWT.CENTER);
Column net = Column.computed(CREW, "net", "Net", crew -> net(crew), "results")
        .withAlignment(SWT.CENTER);
ModelGrid grid = new ModelGrid(parent, editingDomain, adapterFactory,
        List.of(Column.label(), elapsed, net),
        List.of(ModelGrid.ColumnGroup.of("Results", elapsed, net).withSummary(net)));
grid.setInput(race, RacePackage.Literals.RACE__CREWS);
```

- A `ColumnGroup` puts consecutive columns under one header, whose toggle collapses the group to
  its summary columns (by default its last). `withExpanded(false)` starts it collapsed, and
  `setExpanded` changes it.
- Columns fit their headers and cells, and keep fitting them as the model changes, until the user
  resizes one. `packColumns()` fits them all again. A collapsed group's summary column widens to
  fit the group's header.
- Cells and headers are aligned as their columns say.
- Otherwise it works as `ModelTable` does: editing, Enter or F2 and Tab, sorting by header
  clicks, following the model, `hookContextMenu`. A click selects a cell, the way the grid's
  focus cell moves with the arrow keys; the selection is still the rows' objects.
- `saveState` keeps the widths the user chose, the column order, the sort order and which groups
  are expanded.

The grid is in the `org.eclipse.nebula.widgets.grid` bundle, from Nebula's p2 repository
(`https://download.eclipse.org/nebula/updates/release/3.4.0`). The edit UI bundle requires it
optionally, so only applications that use `ModelGrid` need to include it.

# In the browser

`web/` is Vernacular's headless core in TypeScript, for browser applications on Sapwood and Bindery's web
package. It reads the same model annotations and `.vernacular` file as the desktop, so one model file serves
both applications; customizations in code are written once per platform.

```ts
import { EDocumentEngines, XmiDocumentEngine } from "@humanfactor/bindery-web";
import { loadVernacularFiles, VernacularDocument } from "@humanfactor/vernacular-web";

await loadVernacularFiles(libraryPackage, { uri: "library.vernacular", contents: modelFileText });
const engines = new EDocumentEngines();
engines.register(new XmiDocumentEngine());
const document = await VernacularDocument.open(engines, "opfs:/City.library");

const tree = document.navigator.roots([document.root]); // nodes for the navigator
const book = document.root.eGet("books").get(0);
const form = document.form(book);              // pages, sections and fields from the layouts
form.field("pages")!.setText("320");           // an undoable command
document.run(document.actionsFor([book])[0], [book]);
document.undo();
document.problems.severityOf(document.root);   // rolled up from what it contains
```

Librarian runs in the browser too, from the same model folder as the desktop example, and a check in both
builds compares what the Java and TypeScript cores show for one library, so they don't drift.

Offline work on a Vellum server is in the browser too: Checkout, Commit, Update, Sync, out of date and
conflicts, through Bindery's browser Vellum engine and `VellumServers`. So is a shared document's history:
a History tab lists its commits, a past version opens in a read-only tab, and Compare with Now lists
what has changed since. File > Switch Branch…, New Branch… and Merge Branch… work on its branches as
[on the desktop](offline.md#branches).

Table cells are edited in place: Enter, F2 or a double click edits a cell with the form's value
editor, Enter or Tab commits it as one undoable change, and Escape cancels. A cell that can't be
edited says why in its tooltip and the status line.

Clicking a table's or tree-table's header sorts by it, and again reverses the order, as on the desktop.
From the keyboard, Up from the first row reaches the headers, and Enter or Space sorts. Sorting changes
only the view: `table.sortOrder` gives or sets it from code, and `[]` is the list's own order.

`<vn-tree-table>` shows everything below an object as the navigator's tree, with the columns that
[`treeColumns`](../presentation/tables.md#tree-tables) gives and cells edited in the same way. In
`<vn-app>`, View > Open Tree-Table opens one in a tab of its own: of what is below the selected object,
or of the whole document. `app.openTreeTable(object)` does the same from code.

A form shows many-valued features as their values with an **Edit** button, which opens the values
dialog: choices or a typed value on one side, the values in order on the other, with Add, Remove,
Up and Down. OK sets them as one undoable change. A form that names a [feature map](../presentation/grouping.md#feature-maps) shows
all its lists' values in their one order, and the dialog asks which list takes a value that fits several.

A day, a data type whose Java class is `java.time.LocalDate`, is shown as the user's language writes it and edited with the browser's date field, in forms,
wizards, table cells and the dialogs that ask for an operation's arguments. Code gets a `Date` at midnight, and `today()`, `parseDay` and `storedDay` help with those.

Business keys are checked as on the desktop: a [taken key](../validation.md#business-keys) shows beside its
field in forms and the wizard and in Problems, and after an Update, or when Commit is refused, the user
chooses which of the objects to keep.

Not in the browser yet: transactions, and the CDO and EMFStore engines, which Bindery's web package doesn't have.

The rest of this page is the web package's own guide, from `web/README.md`.

--8<-- "web/README.md:8:"

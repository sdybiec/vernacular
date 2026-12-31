# @humanfactor/vernacular-web

Vernacular in the browser: the headless core, in TypeScript on [Sapwood](https://www.npmjs.com/org/emf-sapwood)
0.5.2 and Bindery's web package. It reads the same `.ecore` annotations and `.vernacular` model file as the
desktop, and gives the same labels, columns, forms, problems and actions. Ready to publish on npm, with Bindery's
web packages ([npm](../docs/contributing/npm.md)).
See [Vernacular in the browser](../docs/customization.md#vernacular-in-the-browser).

| Module | What it does |
| --- | --- |
| `file.ts` | Reads and checks the Vernacular model file, with translations |
| `path.ts`, `condition.ts`, `dependencies.ts` | Paths with `^`, conditions, and watching what they read |
| `presentation.ts`, `label.ts`, `decorators.ts`, `tree.ts` | Names, labels, tooltips, icons, decorators, order, filters, groups and partitions |
| `navigator.ts`, `columns.ts`, `sorting.ts` | The navigator's tree and tabs; table and tree-table columns and cells, and the order of the rows |
| `layouts.ts` | Wizard and form pages, and a headless form over one object |
| `initialization.ts` | Initializers that prepare, check and relate new objects, and the form a wizard fills in |
| `validation.ts` | Rules from the validation annotation, conditions included, and code, Sapwood's structural checks, and a problem tracker |
| `fixes.ts` | Quick fixes that a rule reports with a problem, which `document.fix` applies as one undoable command |
| `keys.ts` | Business keys, by Bindery's key policy: a document's duplicates, and whether a field's key is taken |
| `actions.ts` | Object actions from code, the model file and the `actions` annotation |
| `transfer.ts` | Importers and exporters, registered on the document: an import is one undoable command, an export a file's contents |
| `preferences.ts` | Declared preferences and their values, in a store: in memory, or in local storage between visits |
| `find.ts` | Finding objects by text in labels and values as shown, or by a condition, in a document or a subtree, with search providers from code |
| `behavior.ts` | Behavior in code, as the desktop's: derived values, operations, reactions, initial values, conditional editing, value choices and conversions |
| `operations.ts`, `reactions.ts` | Running an operation as a command with its arguments asked for; reactions in a command's undo step |
| `document.ts` | A Bindery document with the application's customizations: changes by commands, undo, validation |
| `texts.ts`, `texts/` | What the user interface says, a catalog for each language, and which language is in use |
| `ui/` | The user interface as standard web components (below) |
| `generate/` | `vernacular-generate`: a browser application's files from a GenModel or `.ecore` files, from the Java generator's templates (Generating, "Without Java") |

Bindery's web package is linked from a Bindery checkout beside this repository's (`../../bindery/web`), at the
commit `.github/workflows/build.yml` pins:

```bash
npm ci
npm run check
npm test
npx playwright install chromium   # once, for the browser tests
npm run test:browser
npm run test:speed    # how long a large library takes, on its own
npm run test:server             # Java 21 and Maven: against a real Vellum server
```

`src/generate/genmodel-ecore.ts` holds EMF's `GenModel.ecore`, so `vernacular-generate` can read GenModels without
Java. `npm run embed:genmodel -- <org.eclipse.emf.codegen.ecore jar or GenModel.ecore>` writes it again from a newer
EMF.

Bindery's web package has its own copy of Sapwood, and Sapwood checks classes by identity, so the tests load
`test/dedupe.ts`, which sends every Sapwood import to this package's copy. A bundler does the same with its dedupe
option.

## Behavior in code

As on the desktop, an application gives code for what declarations can't say through a `Behavior`, with the
desktop's names, and registers it on the document:

```ts
const behavior = Behavior.create()
  .derived(bookCount, (writer) => (writer.eGet(books) as EList<EObject>).size, "books")
  .operation(addBook, (writer, [title]) => addBookBy(writer, title as string))
  .react(title, (domain, book, change) => typeof change.newValue === "string" && change.newValue !== change.newValue.trim()
    ? new SetCommand(domain, book, title, change.newValue.trim())
    : null)
  .conversion(isbnType, (text) => Isbn.parse(text), (isbn) => isbn.toString());
const document = await VernacularDocument.open(engines, uri, { file, behavior });
```

- `derived(feature, compute, dependsOn?, assign?)` computes a derived feature on read. The paths say what the function
  reads, in the `dependsOn` syntax; without them, the feature's `dependsOn` annotation does. Whatever watches the
  derived value through the dependency engine (labels, decorators, columns, conditions) is told when they change.
  A many-valued result is a read-only list. With `assign`, the feature can also be set: the function changes what it
  is computed from, so a form edits it, as one undoable command.
- `operation(operation, invocation)` implements an operation: `eInvoke` runs the function with the object and its
  arguments. Each operation is also an object action in the navigator's context menu, named after the operation.
  One with parameters takes one object and asks for their values in a dialog first, as the desktop's does
  (`OperationArguments` is the dialog's headless side); it can't have a many-valued parameter. Running it is one
  undoable command, under its name.
- `react(feature, reaction)` runs a reaction after a command the document runs changes the feature: the command it
  returns runs as part of that command, so one undo takes back both. Reactions to the reaction's changes follow,
  each once per object, for at most 16 rounds. Changes that don't go through the document's commands, such as
  Update on a Vellum document, set off nothing, and neither do changes to an object before it is in the model.
- `initial(feature, (object, parent) => value)` gives a new object a value it doesn't have yet, from it and the
  object it is made in. New in the navigator's menu uses it, and `behavior.initialize(object, parent)` applies it
  to an object an application makes.
- `Behavior.parentOf(object)` gives the object that contains another or, for a new one still being filled in, that it will be created
  in, so that its choices can depend on where it goes.
- `editable(feature, (object) => boolean)` lets a field in the form be changed only while every condition for its
  feature holds.
- `choices(feature, (object, offered) => values)` narrows what a field in the form offers, such as only the
  writers of the book's own library. Several apply in the order they were added.
- `conversion(dataType, parse, format)` stores a data type's values as text, for data types Sapwood can't read on
  its own. Enumerations keep their literals.
- `Behavior.of(object or class)` finds the behavior that applies, and `Behavior.uninstall(package)` removes it.

## New objects

New in the navigator makes an object of a kind `newChildren(parent)` offers. When its class has wizard pages (in
the model file, the `wizard` annotation or `Layouts.wizard`), or its features have categories, it opens the
`<vn-new-object>` wizard first; otherwise the object is added at once.

- `document.newObject(parent, child)` makes the object with its behavior's initial values, then its initializer's
  `prepare`, and returns a `NewObjectForm`: its pages, each page's problem, and whether it is complete. The object
  isn't in the model yet, so nothing needs undoing if the wizard is cancelled. A reference's choices come from the
  parent's resource.
- `document.finish(form)` adds it, then runs the initializer's `relate` command, in one undoable command named
  `New <class>`. `document.addNew(parent, child)` does both without a wizard.
- An `Initialization`, given as the `initialization` customization, holds initializers by class, as the desktop's:
  `Initialization.create().initializer(eClass, { prepare, check, relate })`, each part optional and used for
  subclasses too. `check` returns problems beside a field, or for the form with a null feature, and Finish waits
  until there are none.

The document installs its behavior before it reads any object, since only objects made after that compute.
`VernacularDocument.create` refuses a root made earlier, and an application that makes objects itself calls
`behavior.install()` first. A class with generated code keeps computing as its code says; installing reports that
the function has no effect, and the document logs it, as the desktop does. A behavior
takes effect in every package of the model that it registers something for; a subclass in another package computes once
a behavior is installed for that package too. Operations follow the same rules.

## Drag and drop, Cut, Copy and Paste

Objects dragged in `vn-navigator` move to the row they are dropped on; with Ctrl held they are copied, and with Ctrl
and Shift a reference to them is added. Dropped in the top or bottom fifth of a row, they go before or after it in its
container's list. As on the desktop, where EMF's drag and drop command decides, a drop that can't go on a row goes
beside it, one near its edge that can't go beside it goes on it, and a move that can't be done is a copy. A row a drop
can't go on says why in the status line. A table row's label can be dragged onto the
navigator too. Cut, Copy and Paste are in the Edit menu, the navigator's context menu and on Ctrl+X, C and V: Copy keeps
copies, Cut also deletes the originals through safe deletion, and Paste adds fresh copies into the selected row. Each is
one undoable change, and the same works without the user interface:

```ts
const plan = document.planDrop(shelf, [book], { operation: "copy" });
if (plan.reason === null) document.drop(plan);      // else plan.reason says why not
document.copy([book]);
document.paste(otherShelf);                         // document.planPaste(target).reason says why not
```

Copy and Cut also put the copies on the system clipboard as XMI, and Paste reads them in another document or browser tab
whose model has the same package and version. In code, `clipboard.text` and `receive` do that:

```ts
const refusal = other.receive(document.clipboard.text!);  // why it can't be pasted, or null
if (refusal === null) other.paste(shelf);                 // other.clipboard.leftOut references were left out
```

A reference to an object that wasn't copied is kept within the document but left out of another, and the status line says
how many were. Password values are never put in the text. What is read is parsed as a document, and refused unless every
object in it is of the model; its references into other files are dropped, not followed.

Ctrl+V needs no permission: the browser gives the page what is on the clipboard. Edit > Paste, and Paste in a context menu,
read it themselves, which works over HTTPS or on `localhost`, and the browser may ask the user first. In an `iframe`, the
page around it has to allow that with `allow="clipboard-read; clipboard-write"`. Where it is refused, Paste uses the
page's own latest copy.

Without a policy, a drop or paste goes into the containment reference of the target that can hold the objects, as
EMF's commands do, and a copy keeps references between the copied objects and to others that have no opposite. Policies
per class change that, on `Interaction` as on the desktop, nearest class first:

```ts
const interaction = Interaction.empty()
  .drop(writer, (request) => Drop.link(new SetCommand(request.domain, request.objects[0], author, request.target)))
  .copy(book, CopyPolicy.clearing(isbn).thenSettingUp((original, copy) => copy.eSet(title, `${original.eGet(title)} (copy)`)))
  .paste(shelf, PastePolicy.allowWhen((request) => request.objects.length > 3 ? "a shelf holds three books" : null));
```

An edit guard, `document.addGuard((object) => lockedBy(object) ?? null)`, makes the objects it names read-only: their
fields say why, and drops, pastes, deletions and `set` on them are refused.

## Diagrams

The diagrams the model file declares for the desktop are read in the browser too, from `<diagrams>` in a class's
entry, the class's `diagram` presentation annotation, or code, with the desktop's names:

```ts
const writersAndBooks = DiagramDefinition.on(library, "Writers and books").layout("spring")
  .node("writers", (node) => node.style(Style.of({ shape: "ellipse" })))
  .node("books", (node) => node.when("no author", Style.of({ foreground: "#b42318" })))
  .edge(book, "author")
  .build();
const document = await VernacularDocument.open(engines, uri, { diagrams: Diagrams.fromAnnotations().add(writersAndBooks) });
const content = document.diagrams.diagramsOf(library)[0].content(document.root);
```

`content.nodes` are the objects shown, each with the node it is inside and its style; `content.edges` the lines
between them.

`<vn-diagram>` draws one diagram of one object as SVG, and `vn-app` opens diagrams as tabs beside the table and
form: Diagram > Open Diagram… for the selected object, or the document's root when the selected object's class has
none, or Open Diagram in an object's context menu in the navigator. Nodes show the document's labels, icons,
decorators and tooltips in their declared shapes and colors; nested nodes are stacked inside theirs; edges are
straight lines with the declared line style and arrowhead. The nodes are a listbox: clicking one, or moving to it
with the arrow keys, selects its object everywhere, and each node tells screen readers where its edges lead.

Top-level nodes are laid out by [elkjs](https://github.com/kieler/elkjs), the Eclipse Layout Kernel in JavaScript
(EPL-2.0), with ELK's counterparts of the desktop's Zest layouts: `tree` as mrtree, `spring` as force, `radial` as
radial, `grid` and `manual` as box. elkjs is loaded only when the first diagram is laid out, so apps without diagrams
never load it. By default it runs in the page; to run it in a web worker, serve `elkjs/lib/elk-worker.min.js` and
say where:

```ts
setDefaultLayoutEngine(elkEngine({ workerUrl: "/elk-worker.js" }));
```

A top-level node dragged to a new place stays there: places are kept per user in local storage, under
`vernacular.diagram:` and the document's URI, by diagram, the object it is of, and the node's object, never in the
model. Arrange All forgets them and lays the diagram out again. The toolbar also zooms. Closing a diagram's tab
(its × button, Diagram > Close Diagram, or Delete on the tab) keeps its places; a diagram whose object is deleted
closes.

Unless the document is read-only, a diagram is edited as on the desktop, each change one command for Undo and Redo:

- **Palette.** Select, then an Objects tool for each class the diagram can make and a Lines tool for each reference
  it can connect (an edge's `tool` turns one off). A creation tool makes the object through the new-object wizard,
  with `vn-app`'s `wizards` replacements: click the canvas to put a top-level object there, or the node to make a
  nested one in. A line tool connects the node clicked first to the node clicked next. The status line says what to
  click; Escape drops it.
- **Lines** are options of the diagram's listbox too, named for their reference and ends. A selected line has a
  handle at each end to drag to another node, and Delete removes it (Ctrl-click selects several).
- **Names.** F2, a double-click or Rename edits a node's name in place: the first attribute of its label template that
  its form would let the user edit. Enter keeps it; Escape leaves it.
- **Delete** on a node deletes the selected objects as the navigator does, following the `onDelete` rules.
- **Context menus** on nodes, lines and the canvas: New for what can be made there, the objects' actions (those that
  ask for arguments run from the navigator), Rename, Delete, Move Start…, Move End…, Remove Line, Arrange All and
  zoom.

`diagram-editing.ts` gives the same tools and commands to apps with their own UI: `paletteOf`, `connect`,
`disconnect`, `reconnectSource`, `reconnectTarget`, `removeLines` and `rename`.

## Working offline on a Vellum server

`@humanfactor/vernacular-web/vellum` is its own entry point, so an app that only opens files never loads Vellum. It
gives Bindery's browser Vellum engine, which keeps `vellum://<server>/<project>/<model>` documents in a local
workspace and reaches the server for Commit, Update and Sync. Register it beside the XMI engine, with the functions
it asks for, built with `@emf-vellum/client`: `workspace(server, project)`, `metamodel(server, project)` and,
optionally, `watch` for the server's version events, `history` for its versions and `content` for attachment content.

```ts
import { VellumDocumentEngine } from "@humanfactor/vernacular-web/vellum";

engines.register(new XmiDocumentEngine());
engines.register(new VellumDocumentEngine({ workspace, metamodel, watch }));
const document = await VernacularDocument.open(engines, "vellum://models.example.com/city/city", customizations);
```

A `VernacularDocument` opened through it has the desktop's offline actions; a file's has none (`isOffline` says
which):

- `commit(message)` saves, then sends what the server hasn't received; `update()` brings the server's newer versions
  in; `sync(message)` does both; `share()` publishes a project only the local workspace has.
  `VernacularDocument.checkout(engines, uri, customizations, { confirm })` replaces the local copy with the server's,
  once `confirm` agrees.
- **One batch.** Update, Sync and `resolve` bring other users' changes in as one batch, as on the desktop: listeners
  hear `incoming`, then `model` once, the model is validated once, no reactions run, nothing is left unsaved, and the
  undo history is emptied.
- **Out of date.** With `watch`, the document hears of other users' versions: `isOutOfDate` turns true and listeners
  hear `server`. Nothing changes until Update or Sync.
- **Element state.** `elementState(object)` is `NEW` or `CHANGED` for changes the server hasn't received, `CONFLICT`
  until a conflict over it is resolved, and `CLEAN` otherwise; listeners hear `states` when states change other than
  by an edit.
- **Conflicts.** An Update or Sync that conflicts fails with EDOC-702 and leaves the model as it was.
  `conflicts()` lists each conflicting object, whether another user deleted it, the objects decided with it, and
  its `features`: each changed feature's value, mine and theirs (`undefined` for an object the local copy doesn't
  have). `resolve("KEEP_MINE")`, `resolve("KEEP_THEIRS")` or `resolve(map)`, one choice per object, settles them.
  `ConflictChoices` keeps a dialog's choices as the desktop's does: mine unless another user deleted the object,
  then only theirs; `conflictText` shows a value as the desktop's dialog does.
- **Business keys.** An Update or Sync after which several objects share a key fails with EDOC-702 too, but with the
  newer versions in the model; a Commit that would send such objects fails with EDOC-708 and sends nothing. Which lists have
  keys, and what a duplicate means, comes from the model (`eKeys` and the `http://humanfactor.com/emf/conflict` annotation),
  and `keySettings` in the customizations can make it stricter. `keyConflicts()` lists each duplicate: its list, its
  key, and the objects, mine and theirs. `resolveKeys(map)` settles them in one undoable change, `"KEEP_ALL"`,
  `"KEEP_MINE"`, `"KEEP_THEIRS"` or `"COMBINE"` each; giving an object another key does too. Combining leaves one object:
  theirs, or the first if all are mine, with what only the others have. `keyDifferences(duplicate)` lists the values that
  differ, and `resolveKeys(map, values)` takes whose value to use for each. `KeyConflictChoices` keeps a dialog's
  choices, none to begin with. `decideKeys(model, ask)` asks and applies them, then asks about duplicates that combining
  brought together.

- **History.** With the engine's `history`, a shared document has one (`keepsHistory`): `commits()` lists its commits,
  newest first, each with its `time`, `user` and `comment`, and `commits(object)` those that added or changed an
  object. `openPast(commit)` opens the model as a commit left it: a second document, read-only, with the same
  customizations, whose `asOf` is the commit and `present` the document it was opened from; close it when done.
  `compareWithNow(commit)` lists each object added, deleted or changed since, with each changed feature's value then
  and now as text; `counterpart(object, other)` finds an object in another version. `commitTime(commit)` is its time
  as text, or `""` when none was recorded: Vellum's browser client sends no time with its commits, and servers up to
  1.3.0 don't record their own, so on those only commits made from the desktop show one.

- **Branches.** With the engine's `branchCopies`, which `VellumServers` gives, a shared document has branches, beginning
  with `trunk`, which it opens on. `branch` is the one it is on, and `branches.getBranches()` lists them. Each has a
  local copy of its own. `switchBranch(name)` saves and shows another's: uncommitted changes stay on the branch that is
  left (`isCommitNeeded()` says whether there are any), and one the document has been on needs no server. The document
  then has another root, so listeners hear `root` (also after Save As to another project) and objects of the old one mean
  nothing to it; Vernacular's elements show the new one by themselves. `createBranch(name, commit)` makes a branch from the version the
  local copy has, or from a past commit, and stays where it is. `mergeBranch(name)` brings in what the other branch did, as changes to commit;
  conflicts and duplicate keys are resolved as after an Update, and `mergingBranch` says whose conflicts they are. Commit
  a merge even if it changed nothing, so that the next one brings only what is newer.

In `<vn-app>`, set `offline` to offer File > Checkout… and Save On Server… (a copy of a file's document, shared as a
new project, through `VernacularDocument.saveOn`), and `serverAddress` to start their addresses with the app's
server; `signIn(server)` asks for a user and password, for `VellumServers`' `signIn`; Share, Commit…, Update, Sync… and Resolve Conflicts… show for
any document kept on a server. Commit and Sync ask for a message, an Update that conflicts, or objects that share a business key, open `<vn-conflicts>`,
and a newer version on the server shows as "(out of date)" in the title. A document that keeps a history has a History
tab beside Problems and Find (File > History) with the commits of the selected object, or of the whole model. Open (or a
double click) shows the model as the commit left it in a read-only tab of its own, with its own navigator, table, form,
diagrams and bottom tabs; while it is shown, the Edit and Diagram menus act on it, and the File menu still on the
document. Compare with Now lists what has changed since, and choosing an object there selects it. A document with branches has its
branch in the title and in the History tab's, which also says which commits merged another; File > Switch Branch…, New Branch… and Merge Branch…
work on them, and New Branch from This Commit… starts one at the commit chosen. Switching closes the tabs that show
objects of the branch that is left. Bindery's icons and overlays show once the
app says where it serves them:

```ts
import { setOfflineIcons } from "@humanfactor/vernacular-web";

setOfflineIcons("/icons/"); // a copy of @humanfactor/bindery-web/icons/
app.offline = true;
```

Labels then carry Bindery's overlays: new and changed objects at the top left, conflicts at the top right, and out of
date on the root (`stateDecorations`, `decorationsOf`).

`VellumServers` builds those functions on real servers with `@emf-vellum/client`: it signs in once per server, runs
Vellum's merge engine in a Web Worker per branch in use, keeping the local copy in IndexedDB, and listens for the server's
version events. The page serves the worker (a bundle of `@humanfactor/vernacular-web/vellum-worker`) and the three
engine bundles `@emf-vellum/engine` carries (`bundles/`), in load order:

```ts
import { VellumServers } from "@humanfactor/vernacular-web/vellum";

const servers = new VellumServers({
  signIn: async (server) => askForUserAndPassword(server), // null if the user cancels
  engineScripts: ["engine/bootstrap.js", "engine/jre.js", "engine/app.js"],
  worker: "vellum-worker.js",
});
engines.register(servers.engine());
```

The server must allow the page's origin (`VELLUM_ALLOWED_ORIGINS`), and send version events for out of date to show
(`VELLUM_EVENTS_ENABLED`).

The tests (`test/vellum.test.ts`) run two users' browsers in Node on Vellum's real engine and the in-memory server
from `@emf-vellum/testkit`. `npm run test:server` (Java 21 and Maven) fetches Vellum's server from Maven Central,
starts it, and runs two users' Librarian in Chromium against it (`test/server/`).

## The user interface

Importing `@humanfactor/vernacular-web/ui` defines these custom elements. `<vn-app>` is a whole application; the
others can be placed on any page, each given a `VernacularDocument` as its `model`.

| Element | What it shows |
| --- | --- |
| `<vn-app>` | File and Edit menus (New, Open, Save, Save As, Import and Export where the document has importers or exporters, Close, Undo, Redo, Delete, Find, and Preferences where any are declared), the title with `*` while unsaved, and the views below, with Problems, Find and a shared document's History as tabs, kept in step by the selection |
| `<vn-navigator>` | The navigator's tabs and tree, with labels, icons and decorators, and a context menu: New for each kind of object that can be made in the row (in a group or partition, for its reference), through the wizard where its class has one, then the selected objects' actions, with a dialog for an operation's arguments, and Delete (also on the Delete key) |
| `<vn-new-object>` | The wizard for a new object: its pages with Back and Next, sections and fields shown and enabled as their conditions say, Finish once every shown page is complete, and Cancel (or Escape), which changes nothing. `create(parent, child)` opens it; the navigator has one as `wizard` |
| `<vn-table>` | The table columns of its `rows`' class; Enter, F2 or a double click edits a cell in place (`edit(row, column)`). Choosing a header sorts by it, and again reverses (`sortOrder`); `shownRows` has the rows as sorted |
| `<vn-tree-table>` | Everything below its `object` (the document's root unless set) as the navigator's tree, with its menu, dragging, and Cut, Copy and Paste, and the tree columns of the object's class as cells, edited and sorted as `<vn-table>`'s are (`edit(object, column)`, `sortOrder`), each node's children among themselves. In the tree's column, Right and Left expand and collapse rows; elsewhere they move between cells. `expandToLevel(2)` opens it two levels deep. `app.openTreeTable(object)`, or View > Open Tree-Table for the selected object or the whole document, shows one in a tab of `<vn-app>`, which closes when the object is deleted |
| `<vn-form>` | The form layout of the selected object: pages as tabs, sections, and an editor for each field, with its problem or a taken business key beside it |
| `<vn-problems>` | The document's problems, errors first; choosing one selects its object, and its context menu (right click, Shift+F10 or the menu key) offers its quick fixes, each one undoable change |
| `<vn-find>` | Finds objects by text in their labels and values, or by a condition, in the document or only in the selected object, and lists the matches, which follow changes to the model; choosing one selects its object |
| `<vn-preferences>` | The declared preferences on pages: one titled `pageTitle` ("General") for those without a category, then one per category, with Restore Defaults. A value is kept as soon as it is changed and valid; one of the wrong kind stays in its field, marked invalid, with the reason read out. It needs no document |
| `<vn-conflicts>` | The conflicts an Update or Sync found: each object with its values, mine and theirs, and a Keep choice (Mine or Theirs, only Theirs for an object another user deleted); Keep All Mine, Keep All Theirs, Resolve, and Cancel (or Escape), which leaves them for later. `open(model)` shows it. `openKeys(model)` shows the objects that share a business key instead, with All, Mine or Theirs to keep, or Combine, and nothing chosen. Combine lists the values that differ, each with whose to take, and Resolve waits until all are chosen. `<vn-app>` has one as `conflictsView` |
| `<vn-history>` | A shared document's commits, newest first, with each one's time, user and comment: those of the selected object, or of the whole model when none is selected or Whole model is checked. Open and Compare with Now send `vn-open-commit` and `vn-compare-commit`, which `<vn-app>` answers. Turn `active` off while it is hidden, so it doesn't ask the server |
| `<vn-comparison>` | The dialog Compare with Now shows: each object added, deleted or changed since a commit, with its values then and now. `open(changes, what)` shows it and gives the object the user chose; `<vn-app>` has one as `comparisonView` |

An application can replace a class's whole wizard, or one page by its title, as on the desktop:
`app.wizards.wizard(eClass, factory)` or `app.wizards.page(eClass, title, factory)` (`navigator.wizard.replacements`
outside `<vn-app>`). The factory gets the `NewObjectForm` and returns `{ element, complete? }`: what the page
shows, and whether the user has given what it needs. Input and change events from the element update the wizard's
buttons. Replacements apply to subclasses too, a replaced page is skipped while its page's condition doesn't hold,
and a replaced wizard opens even for a class without pages. The class's initializer still checks the object and
Finish still adds it.

```ts
import { EDocumentEngines, XmiDocumentEngine } from "@humanfactor/bindery-web";
import "@humanfactor/vernacular-web/ui";

const app = document.createElement("vn-app");
app.engines = new EDocumentEngines();
app.engines.register(new XmiDocumentEngine());
app.newRoot = () => createLibrary();          // what File > New makes
document.body.append(app);
await app.open("opfs:/City.library");
```

- **Selection.** Each view sends a bubbling `vn-select` event with the chosen `objects`; `<vn-app>` passes it to
  the other views. Choosing a group or partition fills the table with its objects.
- **Commands.** Every menu command first sends a cancelable `vn-command` event with its `command` name (`new`,
  `open`, `save`, `save-as`, `import`, `export`, `close`, `undo`, `redo`, `move-to`, `delete`, `find`, `preferences`), so a page can replace Open with its own file chooser.
  Open, New and Save As use the File System Access pickers where the browser has them.
- **Keyboard and screen readers.** The views follow the WAI-ARIA tree, grid, tabs and menu patterns: arrow keys,
  Home and End, Enter or Space to choose, Shift+F10 for the context menu, Move To… and Move Node… in place of dragging, Delete in the navigator, and Ctrl+S, Ctrl+Z, Ctrl+Y, Ctrl+O and
  Ctrl+F in `<vn-app>`. A refused value stays in its field, marked invalid, with the reason read out.
- **Styling.** Colors and fonts come from `--vn-*` custom properties (`--vn-font`, `--vn-text`,
  `--vn-background`, `--vn-border`, `--vn-selection`, `--vn-accent`, `--vn-error`, `--vn-warning` and others),
  set on the elements or any ancestor. `COLORS` in `src/ui/theme.ts` lists the colors with their light and dark values.
- **Light and dark.** `<vn-app>` follows the system's setting, or the **Theme** the user chooses in Preferences; `theme="light"` or `theme="dark"` fixes it, and then there is no choice. Elements on a page
  of their own follow the page's `color-scheme`. A property the page sets holds in both themes, and `light-dark(…, …)` gives
  one for each. A diagram is dark too if each color it declares has a value for the dark theme (`darkForeground`, `darkBackground`); otherwise it stays light. The themes use CSS's
  `light-dark()`, which needs Chrome 123, Firefox 120 or Safari 17.5.
- **Text only.** Labels, values and messages are put in as text, never as HTML, so a model can't inject markup.

The browser tests (`test/browser/`) bundle a page with esbuild and drive Librarian in Chromium through
Playwright, by role and name.

`VernacularDocument.find(query, scope?)` searches in code, as the desktop's `Finder` does: a string finds text,
`FindQuery.condition("not lost")` a condition and `FindQuery.matching(test)` a test in code. Text matches an
object's label, or a value as its form shows it (an enumeration value by its display name), but never a password.
Add search providers with `document.finder.addProvider((scope, query) => matches)`, or give the document a
`Finder` of your own in its customizations.

Delete is safe, as on the desktop: `model.planDeletion(selection)` works out what deleting objects (or a group's
or partition's values) would do under the `onDelete` rules (`clear`, the default, `cascade` or `restrict`, from the
annotation or `DeletionRules` in code, given as `deletionRules` in the customizations), and `model.delete(plan)`
carries out an allowed plan as one undoable command. `deleteSelection(host, model, selection)` from the UI module
adds the desktop's dialogs: Cannot Delete with the reasons, or a question when other objects change too.

```ts
const plan = model.planDeletion([writer]);
if (plan.isAllowed) {
  model.delete(plan);                         // "Undo Delete Jane Austen"
} else {
  const { presentation } = model;
  console.log(plan.describe((o) => presentation.labelText(o), (r) => presentation.nameOf(r)));
  // "Cannot delete Jane Austen: the author of Emma refers to it."
}
```

Importers and exporters are registered on the document, as on the desktop, with `addImporter` and `addExporter`,
or given to every document as `importers` and `exporters` in its customizations. File > Import and Export list
them once there are any, and ask which to use when there are several. An importer gets the file the user picks
(`source.name`, `source.text()`, `source.arrayBuffer()`) and returns one command, which the document runs labeled
"Import from" the file, so one Undo reverses it; null means there is nothing to import. An exporter returns text
or a `Blob`, saved through the save picker where the browser has one and downloaded where it doesn't, under the
document's name with the exporter's first extension. A report is an exporter.

```ts
model.addExporter({
  name: "Catalog as HTML",
  extensions: ["html"],
  mediaType: "text/html",
  write: (document) => catalogPage(document.root),
});
```

Preferences are declared in the Vernacular model file or with `Preferences.default.declare(preference(...))`, and
read as `$name` in conditions and `{$name}` in label templates. Values are kept in a store, as on the desktop: in
memory unless `Preferences.default.useLocalStorage({ key })` is called, which `<vn-app>` does when it is added to a
page, under its `preferences-key` attribute or a key for the page's path. Only values that differ from their
defaults are kept, as text in one JSON entry per app, so Restore Defaults leaves nothing behind; a stored value that
no longer fits its preference is ignored, with a console warning, and a change made in another tab is heard. A
change refreshes every view: each document sends a `preferences` change and validates again. `Preferences.set`
checks the value's kind and refuses a name nobody declared, as the desktop's does.

```ts
Preferences.default.declare(preference("pageSize", "integer", "20", "Books a page", "Lists"));
Preferences.default.useLocalStorage({ key: "librarian" });
Preferences.default.set("pageSize", 50);       // kept as {"pageSize":"50"} under "librarian"
```

A form field for a many-valued feature (`Field.many`) shows its values, joined by commas, and an Edit button
that opens the values dialog, `editValues(host, field)`: the feature's choices with a filter, or a field to type a
value in, beside its values in order, with Add, Remove, Up and Down. A unique feature's chosen values aren't offered
again, a typed value is checked as it is typed, Add stops at the upper bound and OK waits for the lower one. OK calls
`Field.setValues`, which sets them as one undoable change and does nothing if they haven't changed. Forms show such
features by default (`inForms`), and a form layout may name them; a wizard still fills in single values only
(`fillsIn`). A layout may name a feature map whose lists refer to objects without containing them, too: `Field.mixed` is
then true, its values are the map's entries in their one order, and `Field.listChoices` has the choices of each list. A form layout may also name a feature that can't be changed, such as a computed one, which is only shown.

### Other languages

What the user interface says is in a catalog, `src/texts/en.ts`. German comes with the package, in `src/texts/de.ts`, and is loaded only for those who use it; a native speaker should read it before anyone relies on it. The model's names, labels and titles, and the messages of its rules, that are
keys such as `%isbn.pattern`, come from the model file's properties files instead. An application adds a language before it starts, as a catalog or a function that loads one, which runs
only if a user needs that language:

```ts
import { registerTexts, useLanguage } from "@humanfactor/vernacular-web";

registerTexts("fr", () => import("./texts-fr.ts"));       // export default { "app.save": "Enregistrer", … }
registerTexts("en", { "app.commit": "Publish" });         // or replaces some texts of a language
await useLanguage();                                      // before anything shows, so nothing shows in English first
```

- **Which language**: `lang` on `<vn-app>`, or else on `<html>`, or else the browser's setting. For `fr-CA`, texts for
  `fr-CA` go before those for `fr`, and English fills in what is missing. A page that should follow the browser's setting
  leaves `lang` out of `<html>`; it is set to the language in use, for screen readers.
- **While the application runs**, setting `lang` on `<vn-app>` shows Vernacular's text in the new language, open dialogs aside. The model's names stay
  as they were loaded, so load its files again with the translations for the new language.
- **Dates, numbers and sorting** follow the language too, with the user's own country if their setting has one.
- **A text** is a whole sentence with places, `{0}`, that can be in any order. One that counts something has a form for
  one and a form for several.
- **Still in English**: messages of mistakes in a program or a model file, and Bindery's messages, which have codes.

`npm run test:browser` opens every view, menu and dialog of Librarian in a made-up language with accents on its letters
(`test/browser/translation.test.ts`), and fails on a text without them that isn't the model's. With `PICTURES` set to a
folder, it keeps a picture of each. `npm test` compares each language's keys and places with the English ones, and the German with the desktop's.

## Librarian in the browser

`examples/librarian/` is the desktop's Librarian example as a browser app: `npm run librarian` builds it into
`examples/librarian/dist/`, a page, one script and the desktop example's `model/` folder, which the page reads at
run time, so both applications use one `library.ecore`, one `library.vernacular` and the same translations and
icons. Serve the folder from any web server. It opens `City.library` in the browser's private file system, made
from a small sample the first time, and File > Open and Save As can use files you pick.

Its behavior is the Java example's, in `examples/librarian/behavior.ts`: a writer's `bookCount` counts their books,
Add book on a writer adds one by them, a new book starts out "Untitled", a book's author is chosen from its own
library's writers, and a title loses the spaces around it. New Book opens the wizard the model file lays out, on
the Book and Details pages. Its drop and copy policies are the Java example's too, from `librarianInteraction`: books
dropped on a writer become theirs, and a copied book has no ISBN. The browser tests and the agreement report use the
same behavior and policies.

Books export to and import from CSV through File > Export and Import, as on the desktop
(`examples/librarian/books-csv.ts`, the Java example's `BooksCsv`): title, ISBN, pages, category and author, after a
header line, with a writer added for each author the library doesn't know yet, as one undoable import. Edit > Find
searches the library, and Edit > Preferences turns off marking books without an author, kept in local storage under
the key `librarian` between visits.

View > Open Tree-Table shows the whole library as a tree with columns, and a book copied in one tab or window pastes
into another, without its ISBN, as the copy policy says. A library's books are told apart by ISBN: one that is taken
is said beside its field and in Problems, and on a Vellum server Update and Commit ask which of the books to keep.

Diagram > Open Diagram… shows the model file's "Writers and books" diagram, laid out in elkjs's worker: the build
copies the worker beside the page as `elk-worker.js`, and `main.ts` points the default layout engine at it with
`setDefaultLayoutEngine(elkEngine({ workerUrl }))`. Serve it with the page.

Given a Vellum server, Librarian works offline on it. Open it once with `?vellum=https://host:port` and it keeps
the address as its "Vellum server" preference; File then offers Checkout…, Save On Server… (a copy of the library in
the browser, shared as a new project), Commit…, Update, Sync… and Resolve Conflicts…, and asks the user to sign in
the first time it needs the server. Its Vellum code is a chunk of its own, loaded only with a server. The build puts
the worker (`vellum-worker.js`), Vellum's engine (`engine/`) and Bindery's icons (`icons/`) beside the page. Without
a server, nothing changes, so the documentation site's demo needs none. `test/server/` runs the built Librarian
against a real server.

## Athenaeum in the browser

`examples/athenaeum/` is the desktop's [Athenaeum example](https://sdybiec.github.io/vernacular/developers/athenaeum/) as a browser app: `npm run athenaeum`
builds it into `examples/athenaeum/dist/`. The page loads the model's four packages and their model files, and starts with the small library beside it.
`examples/athenaeum/behavior.ts` has what the Java example's class `Athenaeum` has, and the derived values that the desktop has in generated code.
`test/browser/athenaeum.test.ts` runs the built app in Chromium, past midnight too.

## One model, two platforms

`test/agreement/` holds a library, `City.library`, and a text snapshot of what Librarian shows for it: each
object's label, tooltip and decorators, each navigator tab, the label and decorators of a group for each list, the books table and the tree-table, also as sorted by each column, each derived value, the initial
values of each kind of object the library can hold, the choices each reference field offers, the problems with what each quick fix does, the
results of a few searches by text and by condition, the books exported as CSV, and the nodes and edges of each of
the library's diagrams, with their styles. The TypeScript core
(`test/agreement.test.ts`) and the Java core (`LibrarianAgreementTest`, in Librarian's test bundle) each write that
report and compare it with the snapshot, so a change to one core that the other doesn't make fails a build. For a
change both make, rewrite the snapshot from either side: `UPDATE_SNAPSHOT=1 npm test`, or the Java test with
`-Dvernacular.updateSnapshot=true`.

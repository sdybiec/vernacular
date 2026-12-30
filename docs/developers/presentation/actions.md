# Context menus

`EditorContextMenu` builds a model viewer's context menu each time it opens:
- New Child and New Sibling, which open the initialization wizard;
- Undo, Redo, Cut, Copy, Paste and Safe Delete;
- the [object actions](#object-actions) offered for the selection;
- items for the selected objects' classes.

A `MenuContribution` registered for a class applies to its subclasses too. It is used for one
selected object or several, as long as every selected object is an instance:

```java
EditorContextMenu menu = new EditorContextMenu(editingDomain, Initialization.fromAnnotations())
        .contribute(LibraryPackage.Literals.BOOK, (books, domain) -> List.of(new CheckOutAction(books)));
getSite().registerContextMenu(menu.hook(viewer), viewer);
menu.setGlobalActionHandlers(getEditorSite().getActionBars());
```

A navigator can limit New Child with a filter, and hide New Sibling.

## Object actions

An object action is something a user does with selected objects, declared once and offered
wherever they are selected. It has:
- an id and a label;
- what it applies to: a class and its subclasses (`ObjectAction.on`), or a predicate for similar
  objects that share no class (`ObjectAction.matching`);
- whether it runs on one object, several, or either (`withSelection`);
- when it is shown (`visibleWhen`) and when it is enabled (`enabledWhen`), which returns the
  reason it isn't, shown as the menu item's tooltip;
- its command for one object and, where different, for several (`command`,
  `commandForSeveral`); several objects otherwise get one command each, run together;
- its place: a menu group, an optional submenu, and an order (`placed`).

It runs as one undoable command, labeled with the action's label. An action that doesn't change
the model, such as taking locks, runs `performing` instead: nothing is added to Undo.

```java
Interaction interaction = Interaction.fromAnnotations()
        .action(ObjectAction.on(BOOK, "check-out", "Check Out")
                .enabledWhen(books -> books.stream().allMatch(Books::onShelf) ? null : "A book is out")
                .command((domain, book) -> checkOut(domain, book))
                .placed(EditorContextMenu.GROUP_ADDITIONS, "Circulation", 0));
menu.setInteraction(interaction);
```

`EditorContextMenu` uses `Interaction.fromAnnotations()` unless given another. In an
application, give the document one with `ModelDocument.setInteraction`; the navigator and
editors use the document's unless they override `getInteraction()`, and they adapt to it. Actions are headless, in `com.humanfactor.emf.vernacular.edit`, so they can be tested
without a workbench.

Actions that set attributes to fixed values are declared without code. In the Vernacular model
file:

```xml
<actions name="Book">
  <actions label="File Under Science" values="category = Science" condition="category = Fiction"/>
</actions>
```

As an annotation, `actions` lists them separated by `;`:
`Mark as Lost: lost = true, shelf = null when not lost; Found: lost = false when lost`.
- Values are what the attribute's type reads from text: an enumeration's name or literal, `true`
  or `false`, a number, or text; `null` clears it. Values can't contain `,` or `;`.
- The condition is a [decorator condition](../../developers/presentation/icons.md#icons-and-decorators) every selected object must
  meet; without one the action is always enabled.
- The id is made from the label (`mark-as-lost`), or given with `id` in the file.
- An `image` in the file is the [icon](icons.md#icons-and-decorators) beside it in menus; in code, `withImage` gives any action one.
- Code wins over files, and files over annotations, for actions with the same id.

An action becomes an Eclipse command, with a key binding and a place in the main menu or
toolbar, by declaring the command in the application's `plugin.xml` with
`ObjectActionHandler` as its handler, naming the action's id after a colon:

```xml
<extension point="org.eclipse.ui.commands">
   <command id="org.example.library.fileUnderScience" name="File Under Science"/>
</extension>
<extension point="org.eclipse.ui.handlers">
   <handler commandId="org.example.library.fileUnderScience"
         class="com.humanfactor.emf.vernacular.edit.ui.ObjectActionHandler:file-under-science"/>
</extension>
<extension point="org.eclipse.ui.bindings">
   <key commandId="org.example.library.fileUnderScience" sequence="M1+M3+F"
         contextId="org.eclipse.ui.contexts.window"
         schemeId="org.eclipse.ui.defaultAcceleratorConfiguration"/>
</extension>
```

- The command runs the action on the active part's selection, through the part's editing domain
  and its `Interaction` (or `Interaction.fromAnnotations()`), as one undoable command.
- It is enabled when the action is offered for the selection, enabled, and the model isn't
  read-only.
- One handler can serve several actions instead: leave out the colon and the id, and give the
  command an `com.humanfactor.emf.vernacular.edit.ui.objectAction` parameter. The command is then enabled
  whenever model objects are selected, and the action is checked when it runs.

## Drag and drop, copy and paste

Editing policies, per class, decide what drag and drop, copy and paste do. They are set in
code on the `Interaction`, and `VernacularEditingDomain` consults them before the item
providers' own commands, so a generated item provider's overrides still apply where no policy
does. A policy for a class also covers its subclasses; the nearest class's wins.

```java
Interaction interaction = Interaction.fromAnnotations()
        // Dropping books on a writer makes the writer their author.
        .drop(WRITER, request -> request.objects().stream().allMatch(BOOK::isInstance)
                ? Drop.link(setAuthor(request.domain(), request.objects(), request.target()))
                : Drop.refuse())
        // A copied book has no ISBN and says it is a copy.
        .copy(BOOK, CopyPolicy.clearing(BOOK__ISBN)
                .thenSettingUp((original, copy) -> copy.eSet(BOOK__TITLE, "Copy of " + original.eGet(BOOK__TITLE))))
        // Only books are pasted into a library, and pasted books are back on the shelf.
        .paste(LIBRARY, PastePolicy
                .allowWhen(request -> request.feature() == LIBRARY__WRITERS ? "Writers aren't pasted" : null)
                .then((domain, library, pasted) -> shelve(domain, pasted)));
document.setInteraction(interaction);
```

- **Drop** gets the target (or the owner of the group node dropped on, with its reference), the
  dropped objects, where in the row, and the operations allowed. It returns a move, copy or
  link with its command, `Drop.refuse()`, or `null` to leave the drop to the item providers.
  It is asked again as the pointer moves, and the operation it chooses is shown while
  dragging.
  **Move To...**, for moving without dragging, asks it for a drop on, before and after the row the user
  goes to, and offers what it doesn't refuse.
- **Copy** clears features on the copy (a containment reference leaves out its copied
  children) and sets the copy up in code. It applies wherever EMF copies: Copy, Paste and
  copying drops.
- **Paste** refuses a paste with a reason, which leaves Paste disabled, and changes what came in
  with one command, undone with the paste. In the browser, objects may also come from another
  document or tab ([in the browser](../application/browser.md#drag-and-drop-cut-copy-and-paste));
  the policies of the document pasted into decide in the same way.

`ModelDocument.setInteraction` gives every model's editing domain the policies; the navigator
and editors use the same `Interaction` for object actions unless they override
`getInteraction()`.

## Undo labels

Undo and Redo say what a change did. `VernacularEditingDomain` names EMF's own commands from
display names and labels as it creates them:

| Command | Undo says |
|---|---|
| Set | Undo Change Pages of Dune |
| Add | Undo Add Book to City, Undo Add 3 Books to City |
| Remove | Undo Remove Dune from City |
| Move | Undo Move Dune |
| Delete | Undo Delete Frank Herbert, Undo Delete 2 Writers |

- An object without a label is named by its class: "Change Pages of Book".
- Several objects are counted with their class's plural, or a regular English plural when it
  has none: "3 Books", "2 Libraries"; objects of different classes are "Objects".
- The commands keep their classes; the domain renames them rather than wrapping them.

An object action is named with its label, or with an undo label template on one object:

```java
ObjectAction.on(BOOK, "check-out", "Check Out")
        .command((domain, book) -> checkOut(domain, book))
        .withUndoLabel("Check Out {title}");   // "Undo Check Out Dune", "Undo Check Out 3 Books"
```

An editing policy's command keeps the label its code gives it, such as
`new CompoundCommand("Attribute")`.

# The navigator

`ModelNavigator` is a view with one tab per bounded context. Each tab is a tree of some of the
root object's containment references. Declare them on the root class:

```
navigator = "People: writers | Holdings: books, shelves"
```

Without the annotation, there is one tab per containment reference. A tab with one reference
shows its objects at the top level; a tab with several shows their groups.

By default a tab shows only what is in the root object, not the root itself. Turn on `showRoot` where
the root has something of its own to offer, such as properties or a context menu with actions for the
whole model:

```xml
<navigation name="Library" showRoot="true">
  <tabs title="People"><references>writers</references></tabs>
</navigation>
```

Every tab then has the root at the top, expanded, with the tab's lists below it. A tab of one list
still shows its objects without their group, and New Child on the root adds to that list. As an
annotation on the root class it's `showRoot = "true"`; in code,
`NavigatorTabs.fromAnnotations().showRoot(LIBRARY, true)`. The browser's navigator reads it from the
model file too.

Each tab has its own context menu. With nothing selected, New Child adds to the tab's list, and
New Child offers only the tab's references. The view is the workbench's saveable part for the
document; closing it leaves the model open. Double-clicking an object opens it with the opener
registered for its class:

```java
public class LibraryNavigator extends ModelNavigator {
    @Override
    protected ModelDocument getDocument() {
        return LibraryApplication.getDocument();
    }
}
navigator.setOpener(LibraryPackage.Literals.BOOK, book -> openBookEditor(book));
```

In Eclipse, the workbench's [navigator designer](../presentation/workbench.md#the-navigator-designer) arranges the tabs in the model
file as the navigator will look, and sets orders, filters and hidden classes.

## Several documents in one window

Vernacular's views also work without `ModelWorkbenchAdvisor`, such as in the Eclipse IDE, where
many models can be open at once, each in an editor with its own document. Give the navigator no
document, and it shows that of the editor used last:

```java
public class LibraryNavigator extends ModelNavigator {
    // no getDocument(): follows the editors
}
```

It keeps each document's tab, selection and expanded elements while the user works in another, and
is empty while no model is open. Save, Undo and Find in it act on the document it shows. The
Contents, References, Form, Properties and Model Problems views follow in the same way, and opening
a match in the Find view, or an element in another view, first shows its document.

An editor takes part if it adapts to `ModelDocument`, as every `DocumentEditor` does.
`ShownDocument` gives views of your own the same answer, and tells them when it changes. Whatever
opens a document also connects and closes it:

```java
DocumentHost.connect(document, getSite(), Interaction.dialogs());   // on the display thread
```

`connect` says who answers the document's questions, such as whether to upgrade an old model, and
reports other users' changes on the display thread. Close the document only when the last editor
showing it has closed: table editors opened from the navigator show it too, and the workbench asks
about unsaved changes when the last of them closes.

## Order, filters and hidden classes

A many-valued reference's objects can be **ordered** in the tree by the label, by a feature or
path, or by a comparator in code; add ` descending` to reverse. Text compares without regard to
case or accents, empty values come last, and enumerations follow their declared order:

```java
presentation.order(LIBRARY__BOOKS, "title");
presentation.order(LIBRARY__WRITERS, "label descending");
presentation.order(LIBRARY__LOANS, Comparator.comparing(Loan::getDue), "due");
```

The tree re-sorts when anything on the order's path changes, or the label when ordering by label.
The order applies inside groups and partitions too. An ordered list can't be reordered by
dragging, since the order would undo it at once.

## Moving without dragging

**Move To...**, in the navigator's context menu and in **Edit**, does what dragging does, for people who can't
drag: the user goes to the row where the selected objects should go, in any tab, presses Enter or clicks it, and
chooses from a menu of what can be done there. The choices are the drops that
[editing policies](../presentation/actions.md#drag-and-drop-copy-and-paste) and item providers accept.

For a tree of your own, add a `MoveToAction` to it and to its context menu:

```java
MoveToAction moveTo = new MoveToAction(document::getEditingDomain, statusLine::setMessage,
        moved -> viewer.setSelection(new StructuredSelection(moved), true));
moveTo.addTo(viewer);
contextMenu.setMoveToAction(moveTo); // an EditorContextMenu
```

If Enter or a double-click opens something in your tree, don't open it while `moveTo.isWaiting()`.
`DropChoices` gives the same choices without a user interface.

A **filter** hides the objects of a class while its condition holds. It has a name and a
[decorator condition](../../developers/presentation/icons.md#icons-and-decorators) or a predicate in code, and is on or off at first.
The navigator's view menu has a check box for each, so the user can switch it:

```java
presentation.filter(BOOK, "Hide Books Without an Author", "no author", false);
presentation.filter(LOAN, "Hide Returned Loans", loan -> loan.getReturned() != null, true, "returned");
```

A **hidden** class (`presentation.hide(NOTE, true)`) never appears in the tree, nor do its
subclasses.

Order, filters and hidden classes only change what the tree shows: counts such as `{books#}`,
tables, and deletion still see every object. In the Vernacular model file:

```xml
<navigation name="Library">
  <features name="books" order="title"/>
</navigation>
<navigation name="Book">
  <filters name="Hide Books Without an Author" condition="no author"/>
</navigation>
<navigation name="Note" hidden="true"/>
```

As annotations: `order = "title"` on the reference, and on the class `hidden = "true"` and
`filters = "Hide Books Without an Author when no author; Hide Drafts when draft on"`.

## Table editors

`ModelTableEditor` shows one list of the document in a `ModelTable`. It edits the same model
as the navigator, so a change in one shows at once in the other, and Undo works across both.

```java
ModelTableEditor.open(page, document, library, LibraryPackage.Literals.LIBRARY__BOOKS);
navigator.setListsOpenInTables(true);   // double-clicking "Books" opens it
```

The navigator and every table editor return the same `DocumentSaveable`. The workbench saves the
document once, and asks about unsaved changes only when the last part showing it closes. An
editor closes when the document closes, when another model opens, or when its list's owner is
deleted. It keeps its column layout between sessions.

`ModelTreeTableEditor` shows a `ModelTreeTable` of the whole document, or of everything below
one object, with two levels expanded. It closes when that object is deleted.

```java
ModelTreeTableEditor.open(page, document);              // the whole document
navigator.setOpener(LibraryPackage.Literals.WRITER,     // double-clicking a writer
        ModelTreeTableEditor.opener(page, document));
```

Both editors extend `DocumentEditor`. Subclass it for other editors on part of the document. It
handles saving, closing, the context menu, the Properties view and the Model Problems view.

## Views that follow the selection

`ModelSelectionView` is a view that shows something about the object selected in the
navigator, a table editor or another such view, and keeps up as the selection changes. Two
come with the application:
- **Contents** (`ContentsView`): the selected object's children, grouped and partitioned as in
  the navigator.
- **References** (`ReferencesView`): the objects that refer to the selected one, grouped by
  reference, such as the books whose author is the selected writer.
- **Form** (`FormView`): the selected object laid out as its layout says, as described under
  [Forms for existing objects](../../developers/presentation/properties.md#forms-for-existing-objects).

Open them from **Window > Show View**. A selection view recomputes what it shows after every
change to the model, so content that depends on other objects stays current, and it clears when
its object is deleted. Pin it to keep showing one object. Opening an element selects it in the
part the selection came from, and the Properties view follows the view's own selection.

For a view of your own, subclass `ModelSelectionView` and return a content provider whose input
is the selected object:

```java
public class LoansView extends ModelSelectionView {
    @Override
    protected ITreeContentProvider createContentProvider(AdapterFactory adapterFactory) {
        return new LoansContentProvider();   // the loans of the selected member
    }

    @Override
    protected boolean accepts(EObject object) {
        return object instanceof Member;
    }
}
```

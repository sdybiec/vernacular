# Changing and deleting

## Changing the model

Vernacular's own code changes the model through a `ModelAccess`, in
`com.humanfactor.emf.vernacular.edit.access`, rather than through the command stack: safe delete, table cell
edits and validation fixes all do. `execute(command)` runs a command as one change that can be
undone, `change(runnable)` makes a change that isn't undone, such as loading, as one batch, and
`read(supplier)` reads the model.

`ModelAccess.of(domain)` gives a domain's access: by default a `CommandStackAccess`, which
executes commands on the domain's command stack as an EMF editor does. `ModelAccess.install`
gives a domain another one, so how changes are made is decided in one place; the optional
`com.humanfactor.emf.vernacular.transaction` bundle gives a transactional one ([Transactions](../../developers/application/transactions.md#transactions)).
A `ModelDocument` gives its own with `getModelAccess()`.

## Deleting safely

![Safe deletion: choose the domain policy](../../guide/images/08_safe_deletion_policies.svg)

*What deleting a writer does to a book that names them, under each `onDelete` rule on
`Book.author`. Librarian uses `restrict`.*

Use `VernacularEditingDomain` in place of `AdapterFactoryEditingDomain`, and EMF's Delete
action follows the model's deletion rules. Its commands come from `VernacularCommands`, so
another kind of domain, such as a transactional one, gets the same by implementing
`VernacularDomain` and passing `createCommand` to `getCommands().createCommand(...)`;
`VernacularCommands.of(domain)` finds them. `ModelDocument.getEditingDomain()` returns an
`AdapterFactoryEditingDomain` of either kind. A reference's `onDelete` annotation, with the domain
source `http://www.humanfactor.com/vernacular/model`, says what happens to an object when the object it
refers to is deleted:

| Value | Behavior |
|---|---|
| `clear` | The reference is cleared and the object stays (the default) |
| `cascade` | The object is deleted too, with its contents |
| `restrict` | The deletion is refused while the object stays |

For example, `onDelete = cascade` on a book's `author` deletes a writer's books with the
writer, and `restrict` stops the writer from being deleted while any book names them. Every
change is part of one undoable command. Before deleting, `DeletionPlan` tells the user what
will happen:

```java
DeletionPlan plan = DeletionPlan.create(selection, DeletionRules.fromAnnotations(), resourceSet);
plan.describe(labels);
// [Delete Frank Herbert., Also delete Dune, whose author is Frank Herbert.]
```

Selecting a group or partition node stands for its values, in delete, cut and copy.

An object in a containment reference that the Ecore model declares not changeable is a fixed part of
the model. It can't be deleted, cut or moved, and nothing can be added beside it, although the
object itself can still be edited.

In the editor's action bar contributor, `SafeDeleteAction` (in `com.humanfactor.emf.vernacular.edit.ui`)
replaces EMF's Delete action. It shows the plan and asks before deleting when other objects
would change. A refused deletion stays enabled, so it can explain which references stand in
the way:

```java
protected DeleteAction createDeleteAction() {
    return new SafeDeleteAction();
}
```

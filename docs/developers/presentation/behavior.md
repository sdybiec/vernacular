# Behavior

## Derived features

EMF sends no notification when a derived feature's value changes. The getter computes the
value each time it is called, so labels, tables and the property sheet that show it go stale.
To fix that, declare what the feature is computed from with a `dependsOn` annotation on the
feature, with the domain source `http://www.humanfactor.com/vernacular/model`:

```
fullName:   dependsOn = "firstName, lastName"
totalPages: dependsOn = "books.pages"        // every book's pages
path:       dependsOn = "parent*.name"       // own name, parent's, grandparent's, ...
shelfName:  dependsOn = "^(Shelf).name"      // the container's name, when it is a Shelf
```

Each path is a chain of steps, read by `ModelPath`:
- A feature. Every feature step but the last is a reference.
- `^`, a step to the object's container. It's checked against every class that can contain
  the object, worked out from the model's containment references. If those classes don't all
  have the next feature, the path names the class it means, as in `^(Shelf).name`, and that
  step is then followed only when the container is a `Shelf`.
- `*` after a step follows it any number of times, including none: `^*.name` reaches the
  object's own name and the names of everything that contains it.
- `~item`, a step to the objects that refer to the object with their `item`. See
  [What refers to an object](#what-refers-to-an-object).

The paths are checked against the model, so a typo fails with a message naming the feature or
class.

A `DerivedFeatureNotifier` watches every object on those paths, and follows the paths again
when they change. When a watched value changes, the notifier gets the feature's value once the
change is over, and if it differs, the object sends a `SET` notification of the feature from the
old value to the new one. Anything that shows the feature then updates as it would for a stored
feature, including a label template such as `{fullName}`. A feature derived from another derived
feature is notified after it.

A `ModelDocument` attaches the notifier to every model it opens whose package declares any
`dependsOn`. In an EMF-generated editor, attach it yourself:

```java
DerivedFeatures.fromAnnotations().attach(editingDomain.getResourceSet());
```

`DerivedFeatures.empty().dependsOn(feature, "...")` declares the dependencies in code instead.

### Values that aren't in the model

Some values depend on something outside the model as well, such as today's date: a loan is overdue once its day has passed. Declare what
such a value reads from the model with `dependsOn` as usual. A desktop application's windows compute every value that has a `dependsOn`
again when the day changes, and show those that differ. In the browser, `<vn-app>` does the same; a page without it calls
`onDayChange(() => document.recomputeDerivedFeatures())`. For anything else, call `document.recomputeDerivedFeatures()` when it changes, on either platform.
This isn't an edit: the document isn't marked as changed, and there is nothing to undo.

### What refers to an object

A loan may know its book when the book doesn't know its loans: `Loan.item` has no opposite.
`~` follows such a reference back:

```
onLoan:  dependsOn = "~item.returned"        // of every loan whose item is this book
```

- It works in labels (`{title}[ ({~item#} loans)]`), conditions (`any ~item: overdue`, `no ~item`),
  columns, diagrams and code, on the desktop and in the browser. It always reaches many objects,
  in no particular order.
- If more than one class has such a reference, name the one you mean, as in `~item(Loan)`.
- It is only for references with no other way back. If the reference has an opposite, use that, and
  if it contains the object, use `^`; the message for the path says which.
- `~sequelTo*` follows it any number of times, as `*` does after any step.

The first path that uses a reference this way makes an index of it, which then follows the model,
so that a new loan updates its own book and no other. Without it, a value that each book
computes from all the library's loans, `^(Library).loans.item`, is computed again for every book
whenever any loan changes.

The index covers what is loaded. A loan in a file that isn't loaded doesn't count until it is. On a
shared CDO model, making the index fetches the whole model, so there prefer an opposite in
the model, or a derived value that asks the server.

### Computing derived values in code

A `Behavior`, in `com.humanfactor.emf.vernacular.edit.behavior`, computes a derived feature with a function, and
declares the paths it reads in the same syntax as `dependsOn`:

```java
Behavior behavior = Behavior.create()
        .derived(WRITER_BOOK_COUNT, writer -> ((List<?>) writer.eGet(WRITER_BOOKS)).size(), "books");
document.setBehavior(behavior);
```

`setBehavior` installs the functions as EMF setting delegates in every package of the model, so `eGet`
computes the value, and each model the document opens notifies changes to it as if `dependsOn`
were declared. A multi-valued feature's function returns a collection, which `eGet` gives as an
unmodifiable `EList`. The feature must be derived; registering a function for a feature that
isn't, or a path that doesn't exist, fails at once.

A fourth argument, a function that sets the value, makes the feature editable. It changes the
features the value is computed from:

```java
.derived(ENTRY_TARGET, entry -> classNamed(entry.eGet(ENTRY_NAME)), "name",
        (entry, target) -> entry.eSet(ENTRY_NAME, target == null ? null : ((EClass) target).getName()))
```

The feature must be changeable. Forms, tables and the property sheet then edit it like a stored
one, each time as one undoable command, and undo restores exactly what was stored. A form can name
it, shows it as required if a feature it is stored in is, and shows the problems found on that
feature. A list is set as a whole. `choices` says which values to offer. `Behavior.parentOf(object)`
gives an object's container, or for a new object that isn't in the model yet, the object it will be
created in, so a wizard can offer what fits there.

- **Dynamic models** use every registration.
- **Generated models** call a delegate only if the Ecore declared it before generation: the
  package lists `http://www.humanfactor.com/vernacular/behavior` in its `settingDelegates` annotation, and
  the feature has an annotation with that source. Everywhere else the generated getter runs, as
  edited by hand. `setBehavior` returns a message for each registration that has no effect, and
  logs it.

The application generator writes an empty `createBehavior()` in the generated
`<Model>Customization` class, which the model class's `getDocument()` passes to `setBehavior`.
Register functions there and mark it `@generated NOT`. (Applications generated before stage 16
had `createBehavior()` in the model class itself; move its body to the customization class.) Librarian computes a writer's `bookCount` this way. Outside a document,
`behavior.install(ePackage)` installs the functions, and
`DerivedFeatures.fromAnnotations().including(behavior)` watches the paths they declare.

### Operations in code

A `Behavior` also implements an `EOperation` with a function of the object and its arguments,
in the order of its parameters:

```java
Behavior.create().operation(WRITER_ADD_BOOK, (writer, arguments) -> {
    EObject book = EcoreUtil.create(BOOK);
    book.eSet(BOOK_TITLE, arguments.get(0));
    ...
    return null;
});
```

Installed, it is EMF's invocation delegate, so `eInvoke` runs it. As for derived values, a
generated model uses it only where its Ecore declares `http://www.humanfactor.com/vernacular/behavior`, in
the package's `invocationDelegates` annotation and on the operation; otherwise the generated
method runs and `install` reports it. An exception from the function reaches `eInvoke`'s caller
as the cause of an `InvocationTargetException`.

Each operation is also an object action, which `setBehavior` adds to the document's
interaction, so the context menus offer it, named after the operation (`addBook` is "Add
book"):
- It runs as an `OperationCommand`, which records what the operation changes so that Undo
  reverts it and Redo replays it.
- An operation without parameters runs on any number of selected objects, once on each.
- An operation with parameters runs on one object. Before it runs, a dialog asks for the
  arguments with the same kinds of field as the new-object wizard: text converted to the
  parameter's type, a check box for a boolean, and a drop-down, or a field that
  [searches](properties.md#many-choices) if there are many, for an enumeration or for the objects of a class in the model. A parameter with a lower bound of one, or of a primitive
  type, is required. In code, `ObjectAction.createCommand(domain, objects, arguments)` passes
  the arguments directly.
- An operation with a many-valued parameter, or one of a data type without a Java class, can't
  be asked for, so it isn't offered as an action; it can still be called in code.

`ObjectAction.forOperation(operation)` makes the action for any operation, generated ones
included, and `OperationArguments` holds the arguments of one call without a user interface.
Librarian adds a book by a writer this way.

### Reactions

A reaction is a change that follows a change to a feature, such as a date set when a status
changes. A `Behavior` registers it as a function that returns the command to run, or `null`
for nothing:

```java
Behavior.create().react(TASK_STATUS, (domain, task, change) -> "done".equals(change.getNewValue())
        ? SetCommand.create(domain, task, TASK_DONE_ON, LocalDate.now())
        : null);
```

A `ModelDocument` runs its behavior's reactions for the model it has open:
- While a command executes, the changes it makes are recorded. When it has run, each change's
  reactions run, each as a command of its own, in the same batch as the command, so labels and
  derived values update once.
- The changes a reaction makes are reacted to in turn, for at most 16 rounds. A reaction runs at
  most once per object in one cascade, so a reaction that changes the feature it reacts to stops
  after one run.
- The command stack holds only the command that caused them. Undo first undoes its reactions,
  last first, then the command; Redo redoes the command, then its reactions. One Undo reverts
  the lot.
- Undo and redo cause no reactions, and neither does a loaded model until it changes.
- A change made outside any command is reacted to at once, and each reaction is executed on the
  command stack as its own undo entry.
- A reaction whose command can't run is left out.

`Reactions.attach(domain, behavior)` runs them for any editing domain whose command stack tells
it when it executes, undoes and redoes a command. A `ReactiveCommandStack`, EMF's basic command
stack, does that for an EMF-generated editor. Librarian trims the spaces around a book's title
this way.

### Initial values, conditional editing and value choices

A `Behavior` also shapes editing, per object:

```java
Behavior.create()
        .initial(BOOK_TITLE, (book, parent) -> "Untitled")
        .initial(LOAN_DATE, (loan, parent) -> LocalDate.now())
        .editable(BOOK_TITLE, book -> !(Boolean) book.eGet(BOOK_CHECKED_OUT))
        .choices(BOOK_AUTHOR, (book, offered) -> offered.stream()
                .filter(writer -> writer == null || ((EObject) writer).eContainer() == book.eContainer())
                .toList());
```

- An **initial value** is computed for a new object from the object and the one it is created
  in. The new children the navigator's **New** menu and group nodes offer get them before they
  are shown, so an initialization wizard starts from them. A value the new object already has
  is kept, and `null` sets nothing. `behavior.initialize(object, parent)` applies them in code.
- **Conditional editing**: a feature can be changed only while each condition registered for it
  holds of the object. The property sheet, table cells, the multi-valued feature dialog and
  initialization wizards follow it; a wizard shows the field disabled.
- **Value choices** narrow the values offered for a feature: the property sheet's drop-downs,
  `FeatureValuesDialog` and initialization wizards offer only what remains.

Once a behavior is installed, as `ModelDocument.setBehavior` does, `Behavior.of(object)` finds
it for an object of the package, and `PresentationAdapterFactory` applies it to the property
descriptors and new children it hands out. Librarian starts a new book "Untitled" and offers a
book's authors from its own library.

A feature can also be **read-only while a condition holds**, without code, with the conditions
decorators use: `presentation.readOnlyWhen(BOOK_TITLE, "checkedOut")`; in the Vernacular model
file `<features name="title" readOnlyWhen="checkedOut"/>` in the class's `forms` entry; or as the annotation
`readOnlyWhen = "checkedOut"` on the feature.

### Private features

A feature whose values are about someone, such as a name or a birth date, can be marked private. The application shows and edits it as any other,
but its values stay out of what leaves the application for another purpose, now [problem reports](../application/workbench.md#reporting-a-problem).
In the Vernacular model file, name it in the class's `privacy` entry:

```xml
<privacy name="Person">
  <features name="lastName"/>
  <features name="address"/>
</privacy>
```

Everything in the objects a private containment reference holds is private too. A later file, such as another application's, can take a mark
back with `private="false"`. The annotation is `private = "true"` on the feature; code calls `presentation.markPrivate(PERSON_LAST_NAME, true)`
and asks `presentation.isPrivate(feature)`. The mark doesn't protect the model itself: whoever can open the model sees the values.

### Storing custom data types

EMF stores a data type's value as text in the model file. In a dynamic model it uses the
instance class's `String` constructor or `valueOf(String)` to read it and `toString()` to write
it. Where those don't exist or don't round-trip, a `Behavior` gives the functions:

```java
Behavior.create().conversion(ID, UUID::fromString, UUID::toString);
```

Once installed, EMF's factory uses them for `createFromString` and `convertToString`, so
saving, loading, the property sheet and wizards all do. `null` stays `null`, and a value of the
wrong type is refused. The browser reads and writes a `java.time.LocalDate` without a conversion, as a JavaScript `Date` at midnight
where the user is; its other types that aren't Ecore's need one. A generated model's factory calls them too, unless its
`createXFromString` or `convertXToString` was edited by hand; enumerations keep their literals.

The stored text goes into the model file, so it must not depend on the locale: a format for
people to read belongs to the value's display (see
[Value editors and data types](../../customization.md#value-editors-and-data-types)).

## Once per command

Labels and derived features are kept up to date by one dependency engine, in
`com.humanfactor.emf.vernacular.expression.dependency`. `Dependencies` watches what a set of paths reaches, and
`ChangeBatches` holds the updates that depend on a change until the change is over, then runs
each one once.

A `ModelDocument` makes each command it executes, undoes or redoes one batch. A command that
changes a person's first and last names sends one notification of `fullName`, from the name
before the command to the name after, and refreshes each label that shows it once. Changes made
outside a command, or to a model with no batches installed, update at once, as before. To batch
the changes of an EMF-generated editor, install batches on its resource set and open one around
each command, undo and redo:

```java
ChangeBatches batches = ChangeBatches.install(editingDomain.getResourceSet());
batches.run(() -> commandStack.execute(command));
```

A deleted object has no ancestors, and most models don't tell an object when it gets a
container. The batches do: when a command, or its undo, puts an object back, whatever depends
on its ancestors updates at the end of that batch. Without batches, labels, icons and decorators
catch up when a viewer next asks for them; for watches of your own, call `Watch.update()`.

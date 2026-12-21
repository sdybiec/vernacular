# Vernacular

**Model-driven applications that speak the user's language.**

Vernacular builds desktop applications from an [EMF](https://eclipse.dev/modeling/emf/) domain
model, following the [naked objects](https://en.wikipedia.org/wiki/Naked_objects) pattern.
The model is split into bounded contexts, each shown as a tree in the words its users already
use. Data stays close to the user: they see and edit the model itself, not screens layered on
top of it. Developers spend their time on the model and its rules, not on controller and view
code.

Vernacular grows out of three frameworks that have been used to build Eclipse RCP
applications for years. They're being rebuilt here in stages, with tests and a headless build
(see the [roadmap](docs/roadmap.md)).

> **Status:** early. Stages 1 to 23 of the [roadmap](docs/roadmap.md) are done, from validation
> and the application framework to shared models, diagrams, working offline and Vernacular in the
> browser; stages 24 to 26 bring the browser's behavior, wizards, Find, import and export,
> preferences and diagrams up to the desktop's.
> APIs may change before 1.0.

## Validation

Write rules in the domain's own terms. Vernacular keeps every object's problems current as the
user edits, and shows them as icon overlays in the navigator.

```java
ValidatorRegistry rules = new ValidatorRegistry()
    .register(ClassValidator.<Book>of(LibraryPackage.Literals.BOOK,
        Rules.notBlank("book.title", LibraryPackage.Literals.BOOK__TITLE),
        Rules.matches("book.isbn", LibraryPackage.Literals.BOOK__ISBN,
            Pattern.compile("\\d{13}"), Diagnostic.WARNING, null),
        Rule.<Book>of("book.author", (book, problems) -> {
            if (book.getAuthor() == null && !book.isAnthology()) {
                problems.error("Choose who wrote this book.", LibraryPackage.Literals.BOOK__AUTHOR);
            }
        })))
    .register(ClassValidator.of(LibraryPackage.Literals.LIBRARY,
        Rules.uniqueBy("library.uniqueTitles", LibraryPackage.Literals.LIBRARY__BOOKS,
            LibraryPackage.Literals.BOOK__TITLE, Diagnostic.ERROR, null)));

VernacularValidator validator = new VernacularValidator(rules);
validator.setLabels(new ItemProviderLabels(adapterFactory)); // messages use the UI's words

ValidationTracker tracker = new ValidationTracker(validator::validate);
tracker.track(editingDomain.getResourceSet());

// Tree icons show the worst problem in each subtree, including grouping nodes.
AdapterFactory decorated = new ValidationDecoratorAdapterFactory(adapterFactory, tracker);
viewer.setLabelProvider(new AdapterFactoryLabelProvider(decorated));
```

- **`VernacularValidator`** is a standard EMF `EValidator`. It runs EMF's own checks
  (multiplicity, data type facets, generated invariants) and then your rules. Subclasses
  inherit their supertypes' rules. Register it for your packages and EMF's own tools use it too.
- **`ValidationTracker`** revalidates only what a change can affect, rolls severities up the
  containment tree, and stops as soon as nothing changes. Wrap compound changes in
  `runDeferred(...)` to validate each object once. Undo and redo work through ordinary
  notifications.
- **`ValidationDecoratorAdapterFactory`** adds overlay icons to any item providers without
  changing them, and tells viewers when to refresh.
- **Model Problems view** (`com.humanfactor.emf.vernacular.validation.ui`) lists the problems of the active
  part (an editor, or a view such as the navigator) that adapts to `ValidationTracker`,
  worst first, in the user's words. Toolbar toggles hide severities, and the view can follow
  the part's selection. Group By in the view menu groups the problems by rule or by element,
  with a count on each group. Opening a problem selects its element. `ProblemsTable` is the same
  table without the workbench, for dialogs and forms.

#### In an EMF-generated editor

`EditorValidation` sets all of this up for an editing domain: validator, tracker over the whole
resource set, and overlay icons.

```java
// createModel(), after the editing domain exists
validation = new EditorValidation(editingDomain, LibraryValidators.createRegistry());
selectionViewer.setLabelProvider(new AdapterFactoryLabelProvider(validation.getAdapterFactory()));

// getAdapter(Class<T> key): this is how the Model Problems view finds the editor's problems
T adapter = validation.getAdapter(key);
if (adapter != null) return adapter;

// dispose()
validation.dispose();
```

### Quick fixes

A rule can offer fixes with the problem it reports. A fix describes its change through
`ModelChanges`, so the same fix runs as one undoable command in an editor
(`FixCommands.execute(editingDomain, fix)`) or directly in headless code
(`fix.apply(ModelChanges.direct())`).

```java
Rule.<Book>of("book.author", (book, problems) -> {
    if (book.getAuthor() == null) {
        problems.error("Choose who wrote this book.", LibraryPackage.Literals.BOOK__AUTHOR,
            Fix.set("Mark as anonymous", book, LibraryPackage.Literals.BOOK__AUTHOR, Writers.anonymous(book)));
    }
});
```

`Rules.inRange` offers to set the value to the bound it crossed. In the Model Problems view,
the fixes for a problem are in its context menu, and run on the editor's command stack.

### Rules in the model

Simple rules can be declared on the Ecore model and generated. Add an annotation with source
`http://www.humanfactor.com/vernacular/validation` to a feature:

| Key | Applies to | Meaning |
|---|---|---|
| `notBlank` | single-valued attributes | `true`: must have a value that is not just spaces |
| `pattern` | attributes | must match this regular expression |
| `min`, `max` | numeric attributes | inclusive bounds; either may be left out |
| `uniqueBy` | many-valued references | no two referenced objects may share this attribute |
| `severity` | any of the above | `error` (default), `warning` or `info` |
| `message` | any of the above | `MessageFormat` pattern: `{0}` is the field's name, `{1}` the value |

`ModelRules` reads these annotations at run time, so a model validates without generated code:

```java
VernacularValidator validator = new VernacularValidator(ModelRules.registry(LibraryPackage.eINSTANCE));
```

A mistake in an annotation makes `registry` throw, listing every mistake.

To generate the rules instead, choose **Generate Validation Code** on the GenModel (or its `.genmodel` file). The
generator writes a `<model>.validation` plug-in next to the model plug-in, with a
`ClassValidator` for each class and a `<Prefix>Validators` class that registers them:

```java
VernacularValidator validator = new VernacularValidator(LibraryValidators.createRegistry());
```

Add hand-written rules to a generated validator's `createRules` and mark it `@generated NOT`;
regeneration keeps it, and leaves an edited `MANIFEST.MF` alone. Mistakes in annotations are
reported as warnings, and the rest is still generated. The generator uses EMF's JET templates
and JMerge, and also runs from code: `ValidationGenerator.generate(genModel, monitor)`.

## Presentation

`com.humanfactor.emf.vernacular.edit` shows a model in the user's terms without changing its item providers.
`PresentationAdapterFactory` decorates any item providers, generated or reflective. It reads
its settings from Vernacular model files (below), from Ecore annotations with source
`http://www.humanfactor.com/vernacular/presentation`, or from code. Code wins over files, and files win over
annotations. Facts about the model itself, which any application would want, use the domain
source `http://www.humanfactor.com/vernacular/model` instead: `dependsOn`, `onDelete` and `category`, below.

```java
Presentation presentation = Presentation.fromAnnotations()
        .label(LibraryPackage.Literals.BOOK, "{title}[ by {author}]")
        .partition(LibraryPackage.Literals.LIBRARY__BOOKS, 50);
AdapterFactory adapterFactory = new PresentationAdapterFactory(itemProviders, presentation);
```

### Vernacular model files

A Vernacular model file (`.vernacular`) keeps an application's presentation apart from the
domain model's `.ecore`, so several applications can present one model differently, and a model
you don't own needs no changes. It is an EMF model itself, defined in `com.humanfactor.emf.vernacular.model`,
and holds the same settings as the presentation annotations, each as its own structure: labels,
tooltips, icons and decorators, hidden classes and tree filters, set-value actions, `groupReferences`, navigator tabs, columns and tree columns,
wizard pages, diagrams, and per feature its grouping, partitioning, tree order and property editor. It also holds what annotations can't, such as
[names](#names) for classes, features and enumeration values.

```xml
<vernacular:VernacularModel xmi:version="2.0" xmlns:xmi="http://www.omg.org/XMI"
    xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
    xmlns:vernacular="http://www.humanfactor.com/vernacular/file/1.0"
    packageURI="http://www.example.org/library" modelVersion="2.0.0">
  <classes name="Book" label="{title}[ by {author}]">
    <columns xsi:type="vernacular:LabelColumn"/>
    <columns xsi:type="vernacular:FeatureColumn" feature="pages"/>
  </classes>
  <classes name="Library">
    <features name="books">
      <grouping label="Holdings"/>
      <partitioning xsi:type="vernacular:FixedSizePartitions" size="50"/>
    </features>
  </classes>
</vernacular:VernacularModel>
```

A file names classes and features within its package. Its `packageURI` is the package's nsURI
without the version segment that model versions add, and `modelVersion` records the version it
was last checked against, so a new model version breaks nothing unless names change. A feature's
settings go in the entry for the class that declares it.

An application loads its files once, at startup, from its own bundle:

```java
VernacularFiles.load(LibraryPackage.eINSTANCE,
        URI.createPlatformPluginURI("/my.app/model/library.vernacular", true));
```

Loading checks every name against the package and lists every mistake at once, each with the
closest existing name as a suggestion. Nothing is used until all are fixed. A file older than the
model loads with a warning (`FileSettings.getWarnings()`); one written for a newer model doesn't
load. Several files combine in the order given: a later file's setting replaces an earlier
file's setting for the same thing and leaves its other settings alone. Two entries for the same
class, or the same feature, in one file are a mistake. The combined settings are registered on
the package, where every reader made with `fromAnnotations()` finds them (`Presentation`,
`TableColumns`, `NavigatorTabs`, `Initialization`, `ValueEditors`); readers made with
`empty()` ignore them. `VernacularFiles.unregister` goes back to annotations alone.

#### Checking files in the IDE

With the tools feature installed, the IDE checks every `.vernacular` file in the workspace
against the `.ecore` whose package it names, at the newest model version in the workspace. It
checks a file again when it changes, and every file when an `.ecore` changes. Each mistake that
loading would report is a problem marker on the line of the class or feature it is about, with
the closest existing name as a suggestion. A file older than the model gets a warning. A file
whose model isn't in the workspace gets an information marker and isn't checked.

#### Updating a file to a new model version

When a new model version renames classes or features, a file checked against an older version
still names the old ones. `ModelEvolution.updateFile` renames them through the same migrators the
data goes through, step by step from the version the file records, and records the current
version:

```java
VernacularModel file = (VernacularModel) VernacularFiles.newResourceSet()
        .getResource(URI.createFileURI("model/library.vernacular"), true).getContents().get(0);
ModelEvolution.FileUpdate update = Library.EVOLUTION.updateFile(file);
update.renamed().forEach(System.out::println);  // Writer.fullName: fullName -> name, ...
update.unmapped().forEach(System.err::println); // names to fix by hand
file.eResource().save(null);
```

Run it from a test or a small `main` in the application, where the model's migrators are: the
IDE can't run them, so there's no IDE command. A step whose copier is a
`NameMatchingVersionCopier`, as `ModelEvolution.renaming` makes, maps each name through its
renames and its code hooks (`mapToDifferentEClass`, `mapToDifferentFeature`). A step with
another kind of migrator keeps the names the next version also has, and is listed, since its
renames can't be seen.

A class's or a feature's own entry is renamed exactly. Inside label templates, conditions,
action values and paths, a feature name is renamed when every feature of that name in the
package maps to the same new name; otherwise it's left as it was and listed. Preferences
(`$name`), values after `=` and keywords are never renamed. The result is an ordinary change to
the file, for review: nothing is renamed when a file loads.

#### Moving annotations into a file

**Move Presentation to Vernacular Model File**, on an `.ecore` file's context menu in the IDE
(from `com.humanfactor.emf.vernacular.file.ui`, in the tools feature), moves a model's presentation annotations
into a new or existing `.vernacular` file in a project you choose:
- `label`, `tooltip`, `image`, `decorators`, `hidden`, `filters`, `actions`, `groupReferences`,
  `navigator`, `columns`, `treeColumns`, `wizard`, `form`, `diagram`, `group`, `partition`, `order`,
  `readOnlyWhen` and `editor` go into the file, as their typed
  settings, with image paths rewritten to point at the same files from the new file;
- `onDelete` and `dependsOn` move to the domain source, `http://www.humanfactor.com/vernacular/model`;
- where the file already sets the same thing, the file's setting stays, and the annotation is
  removed and listed as dropped; a malformed annotation is left in place and listed.

It changes only the `.ecore` it's run on, and refuses an earlier version folder when a newer
version of the model exists. Afterwards it checks the file and lists what it moved, dropped and
found wrong. Your application still needs the load call above. The same move is available in
code as `PresentationMove.move(ePackage, file)`, or `PresentationMove.moveFiles(ecore, file)` to
load, move, check and save in one step.

### Names

Users see a name for every class, feature and enumeration value: in wizards, group nodes,
navigator tabs, New Child menus, the property sheet, table headers and problem messages. A name
comes from the first of:
1. code: `DisplayNames.setName(element, name)`, `setPlural` and `setDescription`, or the same
   as `presentation.name(...)`, `.plural(...)` and `.description(...)`. Names set in code apply
   to the whole package, in every view;
2. the Vernacular model files registered on the package;
3. a generated model's item provider strings, from its `plugin.properties`;
4. the identifier itself, humanized: `unitPrice` becomes "Unit price". An enumeration value
   keeps its literal.

A file names classes, with a singular and a plural, and features, each with a description shown
as help in the property sheet and as a tooltip in wizards. It names enumeration values in an
entry of their own:

```xml
<classes name="Book" displayName="Title" pluralName="Titles">
  <features name="isbn" displayName="%isbn" description="%isbn.description"/>
</classes>
<enums name="Category">
  <literals name="Science" displayName="Science and nature"/>
</enums>
```

A name or description that starts with `%` is a key, translated from the properties files beside
the Vernacular model file, with the same name: `library.properties`, `library_de.properties`
and so on, read as UTF-8. The most specific file for the default locale wins, key by key, when
the files are loaded. A key with no translation, or a `%` name with no properties file beside
it, is a mistake that loading reports.

Group nodes show the reference's name from code or a file, else its type's plural, else the
reference's name. Wizards and New Child menus use the singular. `DisplayNames.name(element)`,
`plural(eClass)`, `description(element)` and `groupLabel(reference)` give the name any view
should show.

### Labels

An EClass's `label` annotation is a template such as `{title}[ by {author}]`. `{author}` is
shown as the author's own label, `{books#}` counts a list, and `[...]` is left out when a value
in it is empty. `{^.name}` shows the container's name, with the same paths as `dependsOn`
below. Subclasses inherit templates. Labels refresh when anything they show changes,
including another object's label, once per command however much it changed.

Templates can style their text: `<bold>{title}</bold>[ <qualifier>by {author}</qualifier>]`.
The styles are `bold`, `italic`, `qualifier`, `counter` and `decorations`, the last three
being the platform's colors for qualifiers, counts and decorations. Bold and italic nest; a
color can't be combined with another style. The navigator, the selection views and the
tables' label column show the styles; anything that wants plain text gets the text without
the tags. Write `\<` for a `<` that is followed by a letter.

A label a template can't express is computed in code, with the paths it reads, so that it
still refreshes when they change:

```java
presentation.label(BOOK, book -> book.getPages() > 500 ? book.getTitle() + " (long)" : book.getTitle(),
        "title", "pages");
```

The function returns a `String`, or EMF's `StyledString` for a styled label. Code wins over the
Vernacular model file, and the file over annotations.

### Tooltips

A class's `tooltip`, in the Vernacular model file, as an annotation or in code, is the text
shown when the pointer rests on one of its objects in the navigator, the selection views or
a table's label column. It is a template like a label, or a function:

```java
presentation.tooltip(BOOK, "{title}[, ISBN {isbn}]");
presentation.tooltip(LOAN, loan -> "Due " + format(loan.getDue()), "due");
```

Tooltips are computed when they are shown, so they never need refreshing. Subclasses inherit
them, and a function that returns `null` shows none.

### Icons and decorators

A class's `image` replaces the item provider's icon for the class and its subclasses. In the
Vernacular model file and in annotations it is a path relative to the file, or a URI; in code
it is anything EMF's image registry accepts, or a function:

```java
presentation.image(BOOK, Library.class.getResource("icons/book.png"));
presentation.image(LOAN, loan -> loan.isRenewal() ? renewalIcon : null, "renewal");
```

A function that returns `null` leaves the item provider's icon.

**Decorators** draw a small image in a corner of an icon while a condition holds. Each has a
condition, an image, a corner (`topLeft`, `topRight`, `bottomLeft` or `bottomRight`; top right
unless given) and a priority (0 unless given). In each corner, the decorator with the highest
priority whose condition holds is drawn. A class's decorators add to those of its supertypes,
and those from code, the file and annotations all apply.

Conditions without logic are declared:

- `overdue`: a boolean is true; any other feature has a value: not null, not blank, not zero,
  not an empty list.
- `no author`, or `not lost`: the opposite.
- `category = Science`: an enumeration has a value, by name or literal; or a boolean is `true`
  or `false`.
- `any loans: overdue`: some object a path reaches meets one of the conditions above, so a
  library can show that one of its books has a problem.

Paths are model paths, so `author.name`, `^.open` and `books*` work too, and icons refresh
when anything on them changes. In the Vernacular model file:

```xml
<classes name="Book">
  <decorators condition="no author" image="icons/no-author.png" corner="bottomRight"/>
</classes>
```

As an annotation, `decorators` lists them separated by `;`:
`icons/late.png when any loans: overdue at bottomRight priority 10; icons/new.png when new`.

Anything else is code:

```java
presentation.decorate(MEMBER, "any loans: overdue", lateIcon, Corner.BOTTOM_RIGHT, 10);
presentation.decorate(LOAN, loan -> due(loan).isBefore(today()), lateIcon, Corner.TOP_RIGHT, 0, "due");
```

Mistakes are reported when the file is loaded or the condition is declared, naming the class
and the condition. The file also reports an image that is not there.

### Grouping and partitioning

These tree nodes are not part of the model. A user can still use them as normal: New Child,
paste, drag and drop, and delete on a group or partition all act on the owner's reference, as
one undoable command.

**Group references** (`true` / `false`) puts all of a reference's elements under an
intermediary tree node. A Library might contain two separate containment lists, writers and
books. Shown directly under the library, the two kinds are mixed together. Intermediary
"Writers" and "Books" nodes act as virtual folders in the tree, without UI-only classes in the
domain model.

- `group` on a many-valued containment EReference: `true`, `false`, or the node's name.
- When a reference doesn't say, its class decides (`groupReferences` on the EClass). Without
  that setting, references are grouped when the class has more than one containment reference
  and at least one of them is many-valued.

**List partitioning** (none, fixed size, classifier) splits a many-valued list into
sub-groups, each under its own intermediary tree node. Use the `partition` annotation on the
EReference:

| Value | Behavior |
|---|---|
| `none` | EMF's default: no intermediary nodes (the default) |
| `size:50` or `50` | Fixed size: buckets of at most 50 elements ("1–50", "51–100", …), once there are more than 50 |
| `classifier:ID` | A Java `PartitionClassifier` decides the possible partitions and which elements belong in each |

```java
presentation.classifier("decade", new PartitionClassifier() {
    public List<?> getPartitions(Context context, List<? extends EObject> books) {
        return decadesOf(books);     // the partitions, in order; an empty list means none
    }
    public Object classify(Context context, EObject book) {
        return decadeOf(book);       // null, or an unlisted key: shown after the partitions
    }
});
```

`PartitionClassifier.byFirstLetter(n)` is built in. It is registered as
`classifier:firstLetter`, and its partitions use the labels the tree shows.

### Derived features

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

#### Computing derived values in code

A `Behavior`, in `com.humanfactor.emf.vernacular.edit.behavior`, computes a derived feature with a function, and
declares the paths it reads in the same syntax as `dependsOn`:

```java
Behavior behavior = Behavior.create()
        .derived(WRITER_BOOK_COUNT, writer -> ((List<?>) writer.eGet(WRITER_BOOKS)).size(), "books");
document.setBehavior(behavior);
```

`setBehavior` installs the functions as EMF setting delegates for the root's package, so `eGet`
computes the value, and each model the document opens notifies changes to it as if `dependsOn`
were declared. A multi-valued feature's function returns a collection, which `eGet` gives as an
unmodifiable `EList`. The feature must be derived; registering a function for a feature that
isn't, or a path that doesn't exist, fails at once.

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

#### Operations in code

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
  parameter's type, a check box for a boolean, and a drop-down for an enumeration or for the
  objects of a class in the model. A parameter with a lower bound of one, or of a primitive
  type, is required. In code, `ObjectAction.createCommand(domain, objects, arguments)` passes
  the arguments directly.
- An operation with a many-valued parameter, or one of a data type without a Java class, can't
  be asked for, so it isn't offered as an action; it can still be called in code.

`ObjectAction.forOperation(operation)` makes the action for any operation, generated ones
included, and `OperationArguments` holds the arguments of one call without a user interface.
Librarian adds a book by a writer this way.

#### Reactions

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

#### Initial values, conditional editing and value choices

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
file `<features name="title" readOnlyWhen="checkedOut"/>`; or as the annotation
`readOnlyWhen = "checkedOut"` on the feature.

#### Storing custom data types

EMF stores a data type's value as text in the model file. In a dynamic model it uses the
instance class's `String` constructor or `valueOf(String)` to read it and `toString()` to write
it. Where those don't exist or don't round-trip, a `Behavior` gives the functions:

```java
Behavior.create().conversion(ID, UUID::fromString, UUID::toString);
```

Once installed, EMF's factory uses them for `createFromString` and `convertToString`, so
saving, loading, the property sheet and wizards all do. `null` stays `null`, and a value of the
wrong type is refused. A generated model's factory calls them too, unless its
`createXFromString` or `convertXToString` was edited by hand; enumerations keep their literals.

The stored text goes into the model file, so it must not depend on the locale: a format for
people to read belongs to the value's display (see
[Value editors and data types](docs/customization.md#value-editors-and-data-types)).

### Once per command

Labels and derived features are kept up to date by one dependency engine, in
`com.humanfactor.emf.vernacular.edit.dependency`. `Dependencies` watches what a set of paths reaches, and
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

### Changing the model

Vernacular's own code changes the model through a `ModelAccess`, in
`com.humanfactor.emf.vernacular.edit.access`, rather than through the command stack: safe delete, table cell
edits and validation fixes all do. `execute(command)` runs a command as one change that can be
undone, `change(runnable)` makes a change that isn't undone, such as loading, as one batch, and
`read(supplier)` reads the model.

`ModelAccess.of(domain)` gives a domain's access: by default a `CommandStackAccess`, which
executes commands on the domain's command stack as an EMF editor does. `ModelAccess.install`
gives a domain another one, so how changes are made is decided in one place; the optional
`com.humanfactor.emf.vernacular.transaction` bundle gives a transactional one ([Transactions](#transactions)).
A `ModelDocument` gives its own with `getModelAccess()`.

### Deleting safely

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

In the editor's action bar contributor, `SafeDeleteAction` (in `com.humanfactor.emf.vernacular.edit.ui`)
replaces EMF's Delete action. It shows the plan and asks before deleting when other objects
would change. A refused deletion stays enabled, so it can explain which references stand in
the way:

```java
protected DeleteAction createDeleteAction() {
    return new SafeDeleteAction();
}
```

### Filling in new objects

A `wizard` annotation on an EClass lists the features a user fills in when creating one, page
by page. Pages are separated by `|`, each with an optional title. Subclasses inherit the pages:

```
wizard = "Book: title, isbn | Details: pages, author"
```

A class without pages of its own, in code, a Vernacular model file or an annotation, gets one
page per category of its features, as long as any of them has one. Features of a category share
a page titled by it, in model order, and features without a category go on a first page titled
by the class. A feature's category is its item provider's, as a generated item provider gives it
from the GenModel, or else its `category` domain annotation, the same categories the
[property sheet](#properties) groups by. The features are those a user can fill in: changeable,
stored, single-valued, and not containments. `Initialization.categoryPages(false)` turns this
off; a class whose features have no categories is created as usual.

A class's pages are its layout. In a [Vernacular model file](#vernacular-model-files), a page
can go beyond a list of features: after its features, it has sections, each of which lays out
its fields in one or more columns, under a title if it has one. A field names a feature, or a
path such as `author.name`, whose value is shown but can't be edited. A field can choose its
[value editor](#value-editors) by name with `widget`, such as `multiLine`, and give its own
`label` and `help`, which can be `%keys` translated beside the file. Pages, sections and fields
can be shown only while a `condition` holds, and fields enabled only while `enabledWhen`
holds, both written as [decorator conditions](#icons-and-decorators) are. They are checked as the user
fills in the form: a page that isn't shown is skipped, and nothing hidden needs a value.
Librarian lays out a book's details:

```xml
<wizard title="Details">
  <sections title="Catalog" columns="2">
    <fields feature="pages"/>
    <fields feature="category"/>
  </sections>
  <sections title="Author">
    <fields feature="author"/>
    <fields feature="author.bookCount" label="Books by them" condition="author"/>
  </sections>
</wizard>
```

The same layout can be set in code:

```java
initialization.wizard(BOOK, List.of(new Page("Details", List.of(
        new Section("Author", 1, List.of(
                FieldLayout.of(BOOK__AUTHOR),
                FieldLayout.of(ModelPath.parse(BOOK, "author.bookCount")).withLabel("Books by them")
                        .shownWhen(Condition.parse(BOOK, "author"))), null)), null)));
```

What a layout can't express is written in SWT. `WizardReplacements` replaces one page of a
class's wizard by its title, or the whole wizard, for the class and its subclasses. Either
gets the same `InitializationForm`, so the class's initializer still checks the form and
creates the object on Finish. A replacement wizard opens even for a class without pages, and
Finish waits for a replacement page to say it is complete:

```java
WizardReplacements.of(initialization)
        .page(BOOK, "Details", (form, page) -> new BookDetailsPage(form))
        .wizard(WRITER, (form, title) -> new WriterWizard(form, title));
```

`InitializingCreateChildAction` replaces EMF's New Child actions. It opens a wizard with a
field per feature, each edited by its [value editor](#value-editors): text in the value's
display format ("Pages must be a whole number."), check boxes for booleans, and drop-downs for
enumerations and references, listing the objects the reference can reach.

Finish is enabled once every required feature (lower bound of at least one) has a valid value.
It creates the object with its values as one undoable command. Cancel creates nothing.

```java
protected Collection<IAction> generateCreateChildActions(Collection<?> descriptors, ISelection selection) {
    return InitializingCreateChildAction.createActions(activeEditorPart, descriptors, selection,
            Initialization.fromAnnotations());
}
```

The form behind the wizard, `InitializationForm`, has no user interface of its own, so it can
be tested or shown another way.

#### Initializers

An `Initializer` provisions new objects of a class and its subclasses in code, with or without
wizard pages. New Child and New Sibling use it in three steps:
1. `prepare` sets up the new object before the user sees it, after its
   [initial values](#initial-values-conditional-editing-and-value-choices);
2. `check` looks at the values together, for what no single field can say, as the user types.
   A problem for a feature is shown beside its field, and one for the form on the last page;
   Finish waits until there are none;
3. `relate` returns the command that creates or changes related objects, run once the new object
   is in the model. It joins the command that adds the object, so one Undo reverses both, and the
   new object is still what the editor selects. A command that can't run is left out.

```java
Initialization initialization = Initialization.fromAnnotations()
        .initializer(LibraryPackage.Literals.LOAN, new Initializer() {
            @Override
            public List<Problem> check(Creation creation) {
                Loan loan = (Loan) creation.object();
                return loan.getDue() != null && loan.getDue().isBefore(loan.getStart())
                        ? List.of(new Problem(LibraryPackage.Literals.LOAN__DUE, "A loan is due after it starts."))
                        : List.of();
            }

            @Override
            public Command relate(Creation creation) {
                Loan loan = (Loan) creation.object();
                return SetCommand.create(creation.domain(), loan.getBook(), LibraryPackage.Literals.BOOK__ON_LOAN, true);
            }
        });
```

`CreationCommand` is the command that adds an object and then its related changes, for code
that creates objects without the actions.

### Context menus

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

#### Object actions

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
<classes name="Book">
  <actions label="File Under Science" values="category = Science" condition="category = Fiction"/>
</classes>
```

As an annotation, `actions` lists them separated by `;`:
`Mark as Lost: lost = true, shelf = null when not lost; Found: lost = false when lost`.
- Values are what the attribute's type reads from text: an enumeration's name or literal, `true`
  or `false`, a number, or text; `null` clears it. Values can't contain `,` or `;`.
- The condition is a [decorator condition](#icons-and-decorators) every selected object must
  meet; without one the action is always enabled.
- The id is made from the label (`mark-as-lost`), or given with `id` in the file.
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

#### Drag and drop, copy and paste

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
- **Copy** clears features on the copy (a containment reference leaves out its copied
  children) and sets the copy up in code. It applies wherever EMF copies: Copy, Paste and
  copying drops.
- **Paste** refuses a paste with a reason, which leaves Paste disabled, and changes what came in
  with one command, undone with the paste.

`ModelDocument.setInteraction` gives every model's editing domain the policies; the navigator
and editors use the same `Interaction` for object actions unless they override
`getInteraction()`.

#### Undo labels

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

### Tables

`ModelTable` shows one list of a model, such as a library's books, with a row per object.
Choose its columns with a `columns` annotation on the row class. Write `label` for the rows'
labels and icons:

```
columns = "label, pages, author"
```

Without the annotation, a table shows the label and then every stored, changeable attribute and
single reference. A subclass uses its superclass's columns.

```java
ModelTable table = new ModelTable(parent, editingDomain, adapterFactory,
        TableColumns.fromAnnotations().getColumns(LibraryPackage.Literals.BOOK));
table.setInput(library, LibraryPackage.Literals.LIBRARY__BOOKS);
table.hookContextMenu(new EditorContextMenu(editingDomain, Initialization.fromAnnotations()));
```

- Cells use the property sheet's editors, and each edit is one undoable command.
- Enter or F2 edits a cell, Tab moves to the next one, and the arrow keys move around.
- Clicking a header sorts by that column, and clicking it again reverses the order. Ties are
  broken by the columns sorted before.
- `saveState` and `restoreState` keep the column widths, column order and sort order.
- The table follows the model. With nothing selected, New Child adds to the list.

#### Path and computed columns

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

- Sorting compares values of the same comparable type by value, and anything else by text.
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

#### Tree tables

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

#### Grids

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

### Diagrams

A diagram shows part of a model as boxes and lines. The declaration is headless, in
`com.humanfactor.emf.vernacular.edit.diagram`, and the optional `com.humanfactor.emf.vernacular.diagram.feature` feature shows it
in an editor tab. A diagram is declared on its root's class and has a name, and a class can have
several: any object of that class can be opened as each of them. Subclasses inherit their
supertypes' diagrams.

A diagram declares:
- **Nodes:** paths from the root, such as `writers` or `books`, whose objects are shown. `as` a
  subclass shows only its objects. Nodes nested inside a node, from paths starting at its object,
  show inside it, so a containment reference can be a compartment. Each object is shown once.
- **Edges:** references between shown objects, such as `Book.author`. An edge whose ends no node
  of the diagram shows is a mistake.
- **Style:** a node's shape (rectangle, rounded or ellipse), size and colors, and an edge's line
  (solid, dashed or dotted), width, arrow and color; fixed, or by a [condition](#icons-and-decorators),
  where later conditions win.
- **Layout:** tree (the default), spring, grid, radial or manual. Positions moved by hand are
  kept per user, outside the model.
- **Tools:** a node whose path is a single containment reference gets a creation tool, and an
  edge whose reference can be set gets a connection tool; either can be turned off.

In code:

```java
Diagrams diagrams = Diagrams.fromAnnotations().add(
        DiagramDefinition.on(LIBRARY, "Writers and books").layout(DiagramLayout.SPRING)
                .node("writers")
                .node("books", node -> node.style(Style.of().background("#fff0c0"))
                        .when("lost", Style.of().foreground("#c00000"))
                        .node("chapters"))
                .edge(BOOK, "author", edge -> edge.style(Style.of().lineStyle(LineStyle.DASHED)))
                .build());
DiagramContent content = diagrams.getDiagram(LIBRARY, "Writers and books").content(library);
```

`DiagramContent` lists the nodes, each with its parent node and style, and the edges.

In the Vernacular model file:

```xml
<classes name="Library">
  <diagrams name="Writers and books" layout="spring">
    <nodes path="writers" tool="false"/>
    <nodes path="books" shape="rounded" background="#fff0c0">
      <styles condition="lost" foreground="#c00000"/>
      <nodes path="chapters"/>
    </nodes>
    <edges source="Book" reference="author" lineStyle="dashed"/>
  </diagrams>
</classes>
```

A `diagram` annotation on the root's class declares one diagram per line, without styles or
tools:

```
diagram = "Writers and books: nodes writers, books { chapters }; edges Book.author; layout spring
           Novels: nodes books as Novel"
```

Code wins over the file, and the file over annotations, per diagram name.

#### The diagram editor

With `com.humanfactor.emf.vernacular.diagram.ui` installed, every context menu and the Window menu get an **Open
Diagram** submenu listing the diagrams of the selected object, or of the document's root when
nothing is selected. The document offers the diagrams it was given with `setDiagrams`, by default
`Diagrams.fromAnnotations()`, so add diagrams declared in code to that registry. In code:

```java
DiagramEditor.open(page, document, library, document.getDiagrams().getDiagram(LIBRARY, "Writers and books"));
```

Each diagram opens as an editor tab beside the navigator and tables, sharing the document's
dirty state and Save. It shows each node with the document's label, icon (decorators included)
and tooltip, in its style, with nested nodes in a compartment, and each edge as a line. It follows
every change as the navigator does: commands, undo and redo, and other users' commits to a shared
model. It closes when the document closes or its object is removed.

Top-level nodes are placed by the diagram's layout, with Zest's tree, spring, grid or radial
algorithm; a manual layout starts on a grid. Drag a node to move it. Moving changes the layout,
not the model, so it isn't undone and doesn't make the document dirty. Where nodes were moved is
kept per user in a layout file (`DiagramPositions`), outside the model and the server: beside the
document as `<file>.layout` for a file, and in the bundle's state folder, named after the model's
URI and branch, for a shared model. New nodes are placed by the layout without moving the others.
**Arrange All**, on the diagram's context menu, forgets the moves and lays the diagram out again.

#### Editing in the diagram

The diagram edits the model as the navigator does, on the document's command stack, so Undo and
Redo are the document's and every part showing it follows.

- **Palette.** Beside the diagram, the palette has the selection and marquee tools, an
  **Objects** drawer with a tool for each node whose objects can be created (its path is one
  changeable containment reference), and a **Lines** drawer with a tool for each edge whose
  reference can be changed and isn't a containment. A node's `tool(false)`, or an edge's, leaves
  it out. Click in the diagram to create a top-level object there, or in a node to create one of
  its nested objects. New objects go through the new-object wizard where their class has one, as
  New Child does, and are one command.
- **Lines.** Drag from a node to another with a line tool to set the reference (or add to it,
  when it holds many). Drag either end of a line to another node to move it; the classes must
  fit. Selecting lines and pressing Delete, or **Remove Line** on the context menu, unsets or
  removes the references.
- **Names.** F2, **Rename** on the context menu, or a click on a selected node edits its name in
  place: the first attribute of its class's label template that the property sheet can change.
- **Context menu.** The navigator's: New Child (on the root when nothing is selected), Undo,
  Redo, Cut, Copy, Paste, Delete with the deletion rules, and the object actions, then Arrange
  All and zoom. Ctrl with the mouse wheel zooms too.
- **Selection.** The selected nodes' objects are the editor's selection, so the Properties and
  Form views follow them; selecting objects in code with the site's selection provider selects
  their nodes.

In code, `DiagramEditor.createNode(owner, node, location)` creates an object as the palette does,
`setNewObjectForm` fills new objects' forms instead of the wizard, and `DiagramCommands` makes the
model commands: `connect`, `disconnect`, `reconnectSource`, `reconnectTarget` and `rename`.
`configureMenu`, `getInitialization`, `getInteraction` and `createPropertySheetPage` can be
overridden as in `DocumentEditor`.

#### Diagrams of shared models

A diagram of a shared model needs nothing of its own: once `SharedModels.install` has added the
shared state to the document's labels, the diagram shows it as the navigator does.

- **State.** Nodes carry the new, changed, conflict and locked overlays on their icons, and their
  tooltips say who holds a lock.
- **Locked objects.** A node whose object another user has locked is drawn gray with a dashed
  border, and its tooltip says why it is read-only. It can't be renamed in place, nothing can be
  created in it, and lines from it can't be drawn or removed, because each would change the
  locked object. Lines to it can, since they change only the other object. It can still be moved,
  because positions are layout, not model. When they release the lock it is editable again.
- **Other users' commits.** Their new, removed and changed objects and references update the
  diagram when the commit arrives, without making the document dirty. New nodes are placed by
  the layout.
- **Positions.** Each user keeps their own: the layout file goes in the application's state
  folder, under `diagrams`, named after the model's URI and branch, never on the server.

CDO 4.28 can't notify another user's change to a single-valued reference whose type is a class
of a dynamic model (without generated Java classes): it throws in `CDONotificationBuilder`, and
the rest of that commit's notifications are lost, so views don't show it. Generated models
aren't affected.

### Properties

`ModelPropertySheetPage` is the Properties view's page for a model's objects. It is built on
EMF's page, so edits are undoable commands, and it keeps that page's categories, advanced
properties, Restore Default Value and Copy actions. On top of these:
- properties are listed in the order the model declares them, not alphabetically;
- a property with an error or warning has a marker on its value's icon, and the problem's
  message appears in the status line;
- editors come from `ValueEditors`, which table cells, wizards and operation dialogs use too;
- a property's category is the item provider's, as a generated item provider gives it from the
  GenModel, or else the feature's `category` annotation, with the domain source
  `http://www.humanfactor.com/vernacular/model`.

#### Forms for existing objects

`ObjectForm`, in `com.humanfactor.emf.vernacular.edit.init`, lays out an existing object as its layout says,
without any user interface: the pages, sections and fields of its wizard, from
`Initialization.getFormPages`, or one page of every feature a user fills in when the class has
none. Unlike a wizard's form, each field changes the model at once, through one command on the
domain's stack, so Undo takes it back:

```java
ObjectForm form = ObjectForm.of(book, document.getEditingDomain(), initialization, adapterFactory);
form.setProblems((object, feature) -> problemFor(object, feature));
form.addChangeListener(() -> display.asyncExec(this::refresh));
String error = form.getField(BOOK__TITLE).setText("Dune Messiah"); // null when set
```

- Fields read the object as it stands, so a change made elsewhere, by another view, Undo or a
  reaction, is what they show; change listeners hear of it, and a field's problem with its last
  text is forgotten.
- Conditions are checked against the object as it stands. A field is disabled while the
  object's resource is read-only, when its presentation or behavior makes it read-only, and
  for a path such as `author.name`.
- Text that doesn't convert, breaks a facet or that the domain won't set changes nothing, and
  the field's error says why. Setting the value a feature already has adds nothing to Undo.
- `dispose()` stops listening to the object and the stack.

By default a class's form uses its wizard's pages. When the two should differ, for example when
the wizard asks for only a few features, declare a separate **form layout**: a `form` element
beside `wizard` in the Vernacular model file, with the same pages, sections and fields; a `form`
key among the presentation annotations, in the `wizard` key's syntax; or in code:

```java
initialization.form(BOOK, "Book: title, author | Details: isbn, pages");
```

Subclasses inherit it as they do wizard pages. Going from an object's class up through its
superclasses, the first class with a form layout or wizard pages of its own gives the form's
pages, its form layout before its wizard pages. Without either, the form has one page per
category, and otherwise one page of every feature a user fills in.

The **Form** view (`FormView`) shows the object selected in the navigator, a table or another
view this way, beside the Properties view: its pages as tabs, laid out as in its wizard. Typed
text changes the model when the user presses Enter or leaves the field, so each edit is one
command; check boxes and drop-downs change it at once. Fields follow changes made elsewhere,
pages, sections and fields appear and disappear with their conditions, and each field shows its
feature's validation problems. The view can be pinned to its object, and clears when the object
is deleted or the document closes. Open it from **Window > Show View**; Librarian shows it
beside the Properties view. By default it reads layouts and value editors from annotations
and loaded Vernacular model files; to use ones registered in code, subclass it and register the
subclass as a view:

```java
public class MyFormView extends FormView {
    @Override
    protected Initialization getInitialization() {
        return MyApplication.INITIALIZATION;   // the layouts the application registers in code
    }
}
```

`ObjectFormControl`, in `com.humanfactor.emf.vernacular.edit.ui`, lays out an `ObjectForm` in any composite, for
an application that shows forms in a view or editor of its own.

#### Value editors

`ValueEditors` (in `com.humanfactor.emf.vernacular.edit.value`) chooses how each value is edited, without any
user interface, so the property sheet, table cells, new-object wizards and operation dialogs
all edit a value the same way. For a feature it takes, in order:
1. an editor set for the feature in code;
2. the editor the Vernacular model file or the feature's `editor` annotation names;
3. an editor for the feature's data type, then for its Java class;
4. the default for its kind: a check box for booleans, a drop-down for enumerations and single
   references, a color chooser for `RGB`, the values dialog for other multi-valued features,
   and otherwise text.

In the property sheet and tables, an item property descriptor that implements
`CellEditorFactory` is asked first, and `ValueCellEditors` shows the rest; EMF's own editors are
kept for check boxes, drop-downs and text shown as it is stored. Wizards and the operation
dialog show the same editors as form fields (`ValueFields`).

Eleven editors can be named in a model file or an annotation, and code can name more with
`named`:

| `editor` | For | |
|---|---|---|
| `color` | a string such as `#1E90FF`, or an `RGB` | A color chooser (always used for `RGB`) |
| `suggest` | a string | A text field whose drop down offers the values used elsewhere in the model |
| `values` | a multi-valued feature | The values dialog (the default for these features) |
| `multiLine` | a string | Several lines of text |
| `date` | a `LocalDate`, `LocalDateTime` or `Date` | Text in the display format with a button that picks a day from a calendar (the default for these types); empty text is no value, and a picked day keeps the time |
| `spinner` | a whole number that always has a value | A spinner within the type's range and facet bounds |
| `slider` | a whole number that always has a value, with both bounds | A scale with the number beside it |
| `file` | a string, or a URI (EMF's or `java.net.URI`) | Text with a Browse button that picks a file; `file:*.csv;*.txt` offers those file name patterns, as `ValueEditor.file("*.csv", "*.txt")` does in code |
| `folder` | the same | Text with a Browse button that picks a folder |
| `checklist` | a many-valued enumeration or non-containment reference | A check box for each choice |
| `password` | a string | Masked text; the property sheet, tables, label templates and tooltips show dots, and Find doesn't match it |

A whole number "always has a value" when its type is primitive (`int`, `long`, ...) or its
feature is required; otherwise a spinner or slider is shown as text, which can be left empty. A
slider without both a lower and an upper bound is a spinner, and a `date` on a value that isn't
a date is text. In the property sheet and tables, a date cell has the same calendar button, a
spinner cell is a spinner, and a slider is typed in the display format.
A `file` or `folder` on a value that isn't a string or URI is text, a `password` on one that
isn't a string is text, and a `checklist` on a feature without choices is the values dialog (or,
for one value, its own widget). In cells, a chooser opens the platform's dialog, a checklist the
values dialog, and a password is typed masked. Label templates, tooltips and Find know a
password from the `editor` the model file or an annotation names; a password editor registered
only in code masks the value where that registry edits it, so name it in the file to hide it
everywhere. The file checker reports a `file:` name that lists no patterns.

```java
ValueEditors editors = ValueEditors.fromAnnotations()
        .feature(LibraryPackage.Literals.NOVEL__GENRE,
                ValueEditor.suggest(novel -> List.of("Fantasy", "Mystery", "Science fiction")))
        .feature(LibraryPackage.Literals.BOOK__SPINE, ValueEditor.custom(
                (CellEditorFactory) (parent, object, descriptor) -> new SpineCellEditor(parent)));
```

A custom editor is a `CellEditorFactory` in the property sheet and tables; wizards edit its
value as text.

**Display formats.** Text is shown and typed in a `DisplayFormat`, apart from how it is stored:
- one set in code for the data type or its Java class (`format(...)`), or on the editor itself
  (`ValueEditor.text().withFormat(...)`);
- otherwise a built-in one in the registry's locale (`locale(...)`, by default the user's):
  whole numbers without grouping, decimals with the locale's separator, and `java.time` dates,
  date-times and times in the locale's medium style, also accepting its short style and ISO;
- otherwise, and always for a data type with a conversion delegate, the stored text.

**Facets.** Typed values are checked against the data type's facets, as an XML Schema based
model declares them in extended metadata, including those of the types it restricts: bounds,
lengths, patterns and allowed values. A value that breaks one is not set, and the field says
why ("Rating must be at most 5.").

**Markers.** A wizard or dialog field with a problem has an error marker beside it, with the
problem as its hover text. A missing required value is marked once the user has typed
something; the page completes, and Finish or OK is enabled, once every field is valid.

#### Editing a list of values

`FeatureValuesDialog` edits the values of a multi-valued feature, such as a book's keywords or
a writer's co-authors. The values are on the right, where you can arrange them. On the left are
the values to choose from, or, for a data type, a field to type a new value in. It improves on
EMF's dialog:
- choices are filtered by any part of their labels as you type, and a unique feature's chosen
  values aren't offered again;
- a typed value is checked as you type, and the dialog says what is wrong with it ("'ten' is not
  a valid int.") instead of ignoring it;
- Add stops at the feature's upper bound, and OK stays disabled until there are as many values
  as the lower bound;
- several values move up or down together, and removing a typed value puts it back in the field
  so you can correct it.

Nothing changes until OK, and then the new list is set as one undoable command. The property
sheet and table cells open the dialog from a `FeatureValuesCellEditor`. To use it elsewhere:

```java
FeatureValuesDialog dialog = FeatureValuesDialog.forProperty(shell, book, descriptor);
if (dialog.open() == Window.OK) {
    domain.getCommandStack().execute(SetCommand.create(domain, book, feature, dialog.getResult()));
}
```

In an application, the navigator and table editors give the Properties view a
`DocumentPropertySheetPage`, which follows the document and its problems, and the default
perspective shows the view. Override `createPropertySheetPage()` to use other editors.

### With validation

Build `EditorValidation` on an editing domain whose adapter factory is the
`PresentationAdapterFactory`. Problem overlays then appear on group and partition nodes too,
each showing the worst problem below it, and problem messages use the presentation's labels.

The problem overlay is a decorator too: it is drawn in the bottom left corner with priority
100, so a declared decorator with a higher priority there wins.
`ValidationDecoratorAdapterFactory.setOverlayCorner(corner, priority)` moves it.

## Application

### Documents

A `ModelDocument` is the open model file, stored through [Bindery](https://github.com/sdybiec/Bindery):
the navigator, editors and actions all show it. Each model it opens gets its own editing domain
and command stack, which the navigator, editors and their menus pick up when the model changes.

```java
ModelDocument document = new ModelDocument(LibraryPackage.Literals.LIBRARY, adapterFactory,
        DeletionRules.fromAnnotations());
document.addListener(listener);         // opened, saved, closing, closed, dirtyChanged
document.setWarningHandler(handler);    // answers Bindery's questions, such as replacing a file
document.open(uri);                     // if it fails, the current model stays open
document.save();
```

A new model is stored as soon as it is created, so it starts clean. Bindery asks before it
replaces a file that is already there (EDOC-103), and before it upgrades a model saved with an
older version (EDOC-202). In the application, `DocumentActions` answers with Bindery's own
dialogs; without a handler, every such question cancels its action. If an open or Save As
fails, the current model stays where it was.

`document.enableValidation(validator)` validates every model the document opens. The navigator
and table editors then show problem overlays, and the Model Problems view lists the problems of
whichever of them is active. Opening a problem selects its object, switching the navigator to
the tab that shows it.

### Before saving

A save participant runs before each save, by Save or Save As. It can refuse the save, warn and
let the user decide, or make changes, such as stamping when the model was changed, so that they
are saved with it:

```java
document.addSaveParticipant(new SaveParticipant() {
    @Override
    public SaveCheck check(ModelDocument d) {
        return books(d).isEmpty() ? SaveCheck.warn("The library has no books.") : SaveCheck.OK;
    }

    @Override
    public Command beforeSave(ModelDocument d) {
        return SetCommand.create(d.getEditingDomain(), d.getRoot(), LAST_CHANGED, Instant.now());
    }
});
document.setRefuseSaveWithErrors(true);  // no save while validation finds errors
```

- Every participant is checked first. If any refuses, nothing is saved, and `save()` returns an
  error listing each reason.
- Warnings go to the document's save confirmer, which says yes unless one is set. In the
  application, `DocumentActions` sets one that asks "Save Anyway?" through `Interaction`. If the
  user says no, `save()` returns `CANCEL` with the code `ModelDocument.SAVE_DECLINED`, and
  nothing changes. If yes, the model is saved and
  `save()` returns a warning listing them.
- Then every participant's change runs, as one command, so one Undo reverses them all, and the
  saved document is clean.
- `setRefuseSaveWithErrors(true)` refuses the save while the model has errors, from the
  document's validator if validation is enabled, or EMF's own validation if not. It is off by
  default.

### Finding

Edit > Find (Ctrl+F) asks what to find, in the whole model or only in the selected object, and
lists the matches in the Find view, which stays open. Opening a match selects and reveals it in
the navigator, switching to the tab that shows it.

- **Text** is found, ignoring case, in each object's label and in its attribute values. The view
  says where each match is: "Label", or the attribute's display name.
- **A condition** is written as decorators write it, such as `not lost` or `any books: overdue`.
  It's read against each object's class, and objects it doesn't apply to are skipped. If it
  applies to nothing, the view says why.

The search is headless, so code and tests can use it too:

```java
FindResult result = document.getFinder().find(library, FindQuery.text("dune"),
        document.getLabelAdapterFactory());
result.matches();                       // in tree order, each with where it matched
FindQuery.matching(book -> isOverdue(book));   // a condition in code
```

A search provider adds matches the built-in search can't see, such as values computed or kept
outside the model. Its matches come after the built-in ones, each object once:

```java
document.getFinder().addProvider((scope, query) -> catalog.lookUp(scope, query));
```

`DocumentActions.find(query, scope)` runs a search and shows it in the Find view, and
`Interaction.askFind` can be replaced to ask another way.

**On a shared model**, Find asks the server for the objects that could match, and checks only
those, so it doesn't load the whole model. It runs as an OCL query (Bindery's server queries),
which sees uncommitted changes. Matches then come in no particular order, and the Find view
notes what the server couldn't search:

- **Text** is matched on the server in text attributes. The server can't compute labels, or
  show numbers and enumerations as the user sees them, so those are searched only in objects
  already loaded. A password's text is never matched, though the server sees it.
- **A condition** runs on the server where it can be written in OCL. A part that can't, such as a
  `^` or `*` step or a derived feature, is checked here on the objects the server found. A
  preference is read here.
- **A condition in code** (`FindQuery.matching`) is searched here, loading everything, as is any
  search when the server can't run queries. The view says so.

The server needs CDO's OCL query handler (`org.eclipse.emf.cdo.server.ocl`). `QuerySearch` does
this for every document whose engine runs queries, and `Finder.setServerSearch` replaces it.

### Importing and exporting

An application moves data in and out of other formats with importers and exporters it writes
and registers with the document. File > Import and File > Export appear once there is one,
and open a wizard that lists them and asks for the file.

```java
document.addImporter(new Importer() {
    public String getName() { return "Books from CSV"; }
    public List<String> getExtensions() { return List.of("csv"); }
    public Command read(ModelDocument d, URI source) throws IOException {
        return AddCommand.create(d.getEditingDomain(), d.getRoot(), BOOKS, readBooks(source));
    }
});
document.addExporter(new Exporter() {
    public String getName() { return "Catalog as HTML"; }
    public void write(ModelDocument d, URI target) throws IOException { writeCatalog(d, target); }
});
```

- **An import is one command**, labeled "Import from" the file, so one Undo reverses it. An
  importer returns `null` when there's nothing to import. If it can't read the file, or the
  command can't run, nothing changes and the user is told why.
- **A report is an exporter**, written however the application likes, for example to HTML or
  PDF. Vernacular bundles no reporting engine.
- `document.importFrom(importer, uri)` and `exportTo(exporter, uri)` do the same from code.
  `Interaction.askImport` and `askExport` can be replaced to ask another way.
- Register importers and exporters before a model opens, or call `DocumentActions.update()`
  afterwards, so the actions are enabled.

### Preferences

An application declares typed preferences in its Vernacular model file, and Vernacular builds
the preference pages from them, under Window > Preferences.

```xml
<preferences name="showLost" type="boolean" defaultValue="false" label="Show lost books"/>
<preferences name="currency" type="choice" category="Money">
  <choices>EUR</choices>
  <choices>USD</choices>
</preferences>
```

- **Types:** `boolean` (a check box), `string` and `integer` (a text field, checked as the user
  types) and `choice` (a drop-down; the first choice is the default). A preference without a
  category goes on the application's page; each category gets a page beneath it.
- **Conditions** read a preference with `$`: `$showLost`, `not $showLost` or `$currency = USD`,
  combined with `and` and `or`, as in `not lost or $showLost`. **Label templates** show one
  with `{$currency}`.
- **Changing a preference refreshes** every label, icon, decorator, filter and enablement in
  open views, so the tree shows the new setting at once.
- **Code** reads and sets values through `Preferences.getDefault()` (`getBoolean`, `getInteger`,
  `getString`, `set`, `reset`) and hears changes with `addListener`. `declare(Preference.of(...))`
  adds a preference from code.
- Values are kept in the workbench's instance preferences, so they last between sessions; a
  value equal to the default isn't stored. `PreferencePages.useWorkbenchStore` picks the node.

### Transactions

A document can keep its model in a transactional editing domain from EMF Transaction, for
diagrams over the same model (Sirius and GMF need one), background jobs that read or change it,
or validation that rolls back a bad change. Batching notifications per command doesn't need it:
every document already does that ([Once per command](#once-per-command)). Add the optional
`com.humanfactor.emf.vernacular.transaction` bundle, from the `com.humanfactor.emf.vernacular.transaction.feature` feature,
which brings EMF Transaction, EMF Validation and EMF Workspace from the Eclipse release, and set the domains
before a model opens:

```java
document.setDomains(new TransactionalDomains());
```

Everything else works as without transactions:

- Commands run in the stack's transactions; Undo, Redo, dirty state and saving are unchanged,
  partitioned models included.
- `getModelAccess()` is a `TransactionalAccess`, which may be used from any thread:
  `execute` runs a command in a transaction, `change` makes a change without undo in a write
  transaction of its own, and `read` reads in a read-only one. A change outside a transaction is
  refused, as EMF Transaction refuses it.
- A behavior's reactions run as triggers: they join the transaction, and one Undo takes back
  a change and its reactions. Undo names the change, not its reactions.
- Validation on commit is off: Vernacular's validation runs after each change and reports
  problems, as without transactions. `new TransactionalDomains().setValidateOnCommit(true)`
  turns on EMF Transaction's, so a change that breaks an error-level live constraint of EMF
  Validation is rolled back.
- Bindery's own changes when it creates, opens, saves and closes a model run in a write
  transaction without undo, triggers or validation.
- Workbench undo is off. `new TransactionalDomains().setWorkbenchUndo(true)` puts each
  document's commands into the Eclipse operation history through EMF Workspace, which the
  feature also brings: a history shared with operations that aren't EMF commands, such as a
  GMF diagram's. Each document has one undo context, `TransactionalDomains.getUndoContext(document)`,
  and no limit. Undo and Redo work as before, and the workbench's own undo handlers can use
  the context; an undo made through the history updates the document's dirty state.

`ModelJobs` runs reads and commands in a background job when the document's access is
thread-safe, and on the calling thread otherwise, and hands the result to a callback on the
executor given, such as the display's `asyncExec`. Edit > Find uses it, so with transactions a
search runs in the background:

```java
ModelJobs.read(document, "Count books", () -> books(document.getRoot()).size(),
        display::asyncExec, count -> label.setText(count + " books"));
```

Another `DocumentDomains` can supply other kinds of domain: it makes the command stack, the
domain, the model access and how reactions run. `ModelDocument.setDefaultDomains` sets the
domains of every document created after it. Without code, the system property
`vernacular.domains` does the same once the transaction bundle starts: `transactional`, or
`workbench` for workbench undo too. Librarian reads it, so `-Dvernacular.domains=workbench`
runs Librarian with transactions.

### Model versions

Models change. When a model is defined in `.ecore` files rather than generated, keep one file per
version, each with the version at the end of its nsURI, and describe what changed between them
with [Cambium](https://github.com/sdybiec/EMF-Model-Evolution) migrators:

```java
ModelEvolution evolution = ModelEvolution
        .builder(URI.createPlatformPluginURI("/com.example/model/versions/", true), "library")
        .versions("1.0.0", "2.0.0")    // model/versions/*/library.ecore, oldest first
        .migrator(ModelEvolution.renaming("http://www.example.org/library/1.0.0",
                "http://www.example.org/library/2.0.0", "Writer/fullName:name"))
        .build();
evolution.register();
EPackage library = evolution.getCurrentPackage();
```

`register()` hands the evolution to Bindery, which then opens a model saved with any version
upgraded to the newest, once the user agrees. The upgraded model is dirty until it is saved.
`ModelEvolution.renaming` covers renamed classes (`Old:New`) and features (`Class/old:new`);
anything else is a Cambium `IMigrator` of your own. Generated models declare their versions and
migrators with Cambium's own `plugin.xml` extensions instead, where Bindery finds them too.

### The navigator

`ModelNavigator` is a view with one tab per bounded context. Each tab is a tree of some of the
root object's containment references. Declare them on the root class:

```
navigator = "People: writers | Holdings: books, shelves"
```

Without the annotation, there is one tab per containment reference. A tab with one reference
shows its objects at the top level; a tab with several shows their groups.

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

#### Order, filters and hidden classes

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

A **filter** hides the objects of a class while its condition holds. It has a name and a
[decorator condition](#icons-and-decorators) or a predicate in code, and is on or off at first.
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
<classes name="Library">
  <features name="books" order="title"/>
</classes>
<classes name="Book">
  <filters name="Hide Books Without an Author" condition="no author"/>
</classes>
<classes name="Note" hidden="true"/>
```

As annotations: `order = "title"` on the reference, and on the class `hidden = "true"` and
`filters = "Hide Books Without an Author when no author; Hide Drafts when draft on"`.

### Table editors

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

### Views that follow the selection

`ModelSelectionView` is a view that shows something about the object selected in the
navigator, a table editor or another such view, and keeps up as the selection changes. Two
come with the application:
- **Contents** (`ContentsView`): the selected object's children, grouped and partitioned as in
  the navigator.
- **References** (`ReferencesView`): the objects that refer to the selected one, grouped by
  reference, such as the books whose author is the selected writer.
- **Form** (`FormView`): the selected object laid out as its layout says, as described under
  [Forms for existing objects](#forms-for-existing-objects).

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

### The application

A Vernacular application is a few subclasses and their registrations:

```java
public class LibraryApplication extends ModelApplication {
    static final ModelDocument DOCUMENT = new ModelDocument(LibraryPackage.Literals.LIBRARY,
            new PresentationAdapterFactory(new LibraryItemProviderAdapterFactory(), Presentation.fromAnnotations()),
            DeletionRules.fromAnnotations());

    @Override
    protected ModelWorkbenchAdvisor createAdvisor() {
        return new ModelWorkbenchAdvisor(DOCUMENT, "Librarian", LibraryPerspective.ID, List.of("library"));
    }
}

public class LibraryPerspective extends ModelPerspective {
    @Override
    protected String getNavigatorId() {
        return LibraryNavigator.ID;
    }

    @Override
    protected List<String> getBottomViewIds() {
        return List.of(ProblemsView.ID);
    }
}
```

The window shows the model's name in its title, with a star while there are unsaved changes:
- The File menu has New, Open, Close, Save, Save As and the last four models opened.
- The Edit menu's Undo, Redo, Cut, Copy, Paste and Delete act in the navigator or the active
  table.
- New, Open, Close and exiting ask about unsaved changes first.

`DocumentActions` asks its questions through an `Interaction`. Tests can answer them, and so
can a front end that has no file dialogs.

### Generating an application

**Generate Application** on a GenModel (or its `.genmodel` file) writes a `<model>.app` plug-in
next to the model plug-in. It contains the four classes above, plus a model class that makes
the application's one document, and a `plugin.xml` that registers the application, a product,
the perspective and the navigator. By default:
- the root class is the class that nothing contains;
- labels, icons and children come from the edit plug-in's item providers;
- rules come from the model's validation annotations, and the perspective shows the Problems
  view;
- the perspective shows the Properties and Form views below the editors, and Window > Show
  View offers the Find view, which Edit > Find also opens;
- each package gets a starter Vernacular model file, `model/<package>.vernacular`, naming the
  package and its current model version, which the model class's `loadPresentation()` loads
  before the document is made. Presentation you put there wins over the model's annotations.
  The generator writes it once, from the GenModel, and never overwrites it:
  - each concrete class's label template, from the GenClass's label feature, such as
    `label="{title}"` (so labels show the value alone, without the class name EMF's generated
    item providers put first);
  - its table columns: the label, then each stored, single-valued feature that has a property;
  - its wizard pages, where any of those features has a property category: the uncategorized
    features on a page named after the class, then a page per category.
  - one example preference, `example`, used by nothing, so Window > Preferences shows the
    application's preference page from the start; rename it and use it, or delete it.
- a `<Model>Customization` class holds the application's code hooks: `createBehavior()`,
  `createInteraction()`, `createInitialization()` and `configure(document)`, for save
  participants, importers and exporters. Each starts empty; mark the ones you fill in
  `@generated NOT`.

To change these, add an annotation with source `http://www.humanfactor.com/vernacular/application` to the
GenModel:

| Key | Default | |
|---|---|---|
| `rootClass` | the class nothing contains | The class each document holds |
| `name` | the model name | The application's name, in the window title and the product |
| `extension` | the package's first file extension | Files the application opens |
| `itemProviders` | `generated` | `generated` uses the edit plug-in; `reflective` needs none |
| `validation` | `annotations` | `annotations` uses `ModelRules`; `generated` uses the validation plug-in; `none` leaves validation off |
| `pluginId`, `packageName`, `projectDirectory` | `<model plug-in>.app` | Where the plug-in goes |

Unknown keys and bad values are reported as warnings, and the rest is still generated; an
unknown root class stops generation. As with validation code, regeneration keeps methods marked
`@generated NOT` and leaves an edited `MANIFEST.MF`, `build.properties` and `plugin.xml` alone.
A Vernacular model file is written only when there is none, so it's the application's own
afterwards; delete it to use the annotations alone. An application generated before files existed
needs `model/` added to `bin.includes` in its `build.properties`, since that file isn't rewritten.
The generator also runs from code: `ApplicationGenerator.generate(genModel, monitor)`. Model
upgrades stay in the model plug-in, where Cambium finds them.

### Generating without Eclipse

Both generators, the application's and the validation code's, also run in plain Maven with
[ModelForge](https://github.com/sdybiec/ModelForge) 1.0.6 or later, with no Eclipse workspace.
A team adds them to its build as a ModelForge execution:

```xml
<plugin>
  <groupId>com.humanfactor.modelforge</groupId>
  <artifactId>modelforge-maven-plugin</artifactId>
  <version>1.0.6</version>
  <executions>
    <execution>
      <id>vernacular</id>
      <phase>generate-sources</phase>
      <goals><goal>generate</goal></goals>
      <configuration>
        <genmodel>${project.basedir}/model/library.genmodel</genmodel>
        <generatorAdapterFactories> <!-- (1) -->
          <factory>com.humanfactor.emf.vernacular.validation.codegen.ValidationGeneratorAdapterFactory</factory>
          <factory>com.humanfactor.emf.vernacular.app.codegen.ApplicationGeneratorAdapterFactory</factory>
        </generatorAdapterFactories>
        <generatorClasspath> <!-- (2) -->
          <element>${vernacular.plugins}/com.humanfactor.emf.vernacular.validation.codegen.jar</element>
          <element>${vernacular.plugins}/com.humanfactor.emf.vernacular.app.codegen.jar</element>
          <element>${vernacular.plugins}/com.humanfactor.emf.vernacular.validation.jar</element>
        </generatorClasspath>
        <customProjectTypes> <!-- (3) -->
          <customProjectType>
            <name>com.humanfactor.emf.vernacular.validation.codegen.ValidationProject</name>
            <workspaceDirectory>/library.validation</workspaceDirectory>
            <outputDirectory>${project.basedir}/../library.validation</outputDirectory>
          </customProjectType>
          <customProjectType>
            <name>com.humanfactor.emf.vernacular.app.codegen.ApplicationProject</name>
            <workspaceDirectory>/library.app</workspaceDirectory>
            <outputDirectory>${project.basedir}/../library.app</outputDirectory>
          </customProjectType>
        </customProjectTypes>
        <uriMappings> <!-- (4) -->
          <property>
            <name>platform:/resource/library/</name>
            <value>${project.baseUri}</value>
          </property>
        </uriMappings>
      </configuration>
    </execution>
  </executions>
</plugin>
```

1. **`generatorAdapterFactories`** names Vernacular's two generators. ModelForge creates each
   from its `DESCRIPTOR`. Listed factories replace EMF's own, so this execution writes no model or
   edit code: keep those in an execution of their own, with `projectTypes`. List one factory to
   run only that generator.
2. **`generatorClasspath`** is where ModelForge loads the generators from: the jars of
   `com.humanfactor.emf.vernacular.validation.codegen`, `com.humanfactor.emf.vernacular.app.codegen` and
   `com.humanfactor.emf.vernacular.validation` (the validation generator reads the model's rules with it), taken
   from the `plugins` folder of a build of Vernacular's p2 repository
   (`releng/com.humanfactor.emf.vernacular.repository/target/repository`), renamed without their versions here.
   The application generator loads the validation generator's classes, so list all three even
   to run it alone.
3. **`customProjectTypes`** sends each generator's plug-in to a folder. `name` is the
   generator's project type; `workspaceDirectory` is the project the GenModel names for it (by
   default the model plug-in's directory followed by `.validation` or `.app`, or the
   `projectDirectory` key of the GenModel's annotations); `outputDirectory` is where it goes.
4. **`uriMappings`** is needed only when the GenModel refers to its `.ecore` or to other models
   through `platform:/resource/...` or `platform:/plugin/...` URIs, as one saved in an Eclipse
   workspace usually does. Map each such prefix to the folder that holds it; both name and value
   end in `/`. A GenModel whose references are relative paths needs none.

What ModelForge generates is the same, file for file, as Eclipse's Generate Application and
Generate Validation Code, apart from the `.project`, `.classpath` and `.settings` files an Eclipse
workspace adds. Regenerating keeps `@generated NOT` methods and leaves an edited `MANIFEST.MF`,
`build.properties` and `plugin.xml` alone, as in Eclipse. `examples/modelforge-librarian` is a
working project that generates Librarian's plug-ins this way: `generate.sh` copies the jars from a
built repository and runs it, and CI compares its output with Eclipse's.

### Shared models

A document that Bindery's CDO engine opens from a server is shared: other users commit to the same
model while it's open. Add the optional `com.humanfactor.emf.vernacular.cdo.feature` feature, which installs
Bindery's CDO engine and brings CDO and Net4j from the Eclipse release; `ModelDocument` needs
nothing more:

- **Other users' commits** arrive as one change batch each, as a local command does: each label,
  derived value and decoration they affect updates once. Reactions don't run for them, since the
  committing user's application already ran them, and they put nothing on the command stack or
  mark the document dirty. `DocumentListener.changedByOthers` follows each, on the display thread
  in a workbench application (`setSharedEventExecutor` elsewhere).
- **Conflicts.** While any object is in conflict, Undo and Redo are off and
  `DocumentListener.conflictsChanged` says so; resolving the conflicts through Bindery's
  `getConflicts()` turns them back on.
- **Deleted by another user.** An editor showing an object another user deleted closes, and the
  Form view and views that follow the selection drop it.
- **Editing domains.** Shared documents use the standard domains; `TransactionalDomains` refuses
  them, since EMF Transaction can't follow changes made on CDO's thread.
- **History.** When the repository keeps history (CDO audits), `getHistory()` lists the model's
  commits with their time, user and comment, or one object's. `save(comment)` records a comment
  with the commit. `newDocument()` makes a document set up as this one, and `openPast(document,
  commit)` opens the model in it as that commit left it, read-only; `getCounterpart` finds an
  object's counterpart in the other document.
- **Branches.** When the repository keeps branches, `getBranches()` gives Bindery's branches and
  `getBranch()` the one the model is on. `switchBranch(branch)` moves the model to another branch,
  refused while there are uncommitted changes; `createBranch(name, commit)` creates one under the
  current branch, now or from a past commit, refusing a name already taken (EDOC-107); and
  `mergeBranch(branch)` brings another branch's changes in, uncommitted, to commit or roll back,
  with what conflicts marked as conflicts. Listeners hear `branchChanged`, and the switch or merge
  refreshes views as other users' commits do.

`com.humanfactor.emf.vernacular.cdo.ui`, in the same feature, shows them in a workbench application. Install it
when the application creates its advisor:

```java
protected ModelWorkbenchAdvisor createAdvisor() {
    ModelWorkbenchAdvisor advisor = new ModelWorkbenchAdvisor(document, "Librarian", PERSPECTIVE, List.of("library"));
    SharedModels.install(advisor);
    return advisor;
}
```

- **Overlays.** New and changed objects show Bindery's New and Changed overlays in the top left,
  objects in conflict its Conflict overlay in the top right, and locked objects its lock overlays in
  the bottom right, through the decorator layer, so they share corners with the application's
  decorators and validation's overlay. They update after each command, Commit, Rollback, other
  users' commits and lock changes. Move one with `SharedStateAdapterFactory.setOverlay`.
- **Commit and Rollback** follow Save As... in the File menu and Save in the toolbar. Commit is
  Save; Rollback asks first, through `Interaction.confirmRollback`.
- **File > Open Shared...** follows Open... and asks with Bindery's location dialog
  (`Interaction.chooseShared`).
- **Lock and Unlock** are object actions on the shared model's objects, in context menus and as
  Eclipse commands like any other. Lock takes write locks on the selected objects, not their
  contents; Commit and Rollback release them, and Unlock does earlier. An object another user
  has locked can't be changed: its features are read-only in the property sheet, tables and the
  Form view, its object actions are disabled, and Delete, drop and paste refuse it, Delete saying
  who holds the lock. Its tooltip says so too.
- **Conflicts.** When another user's commit leaves objects in conflict, or Commit is refused for
  them (EDOC-701), the conflict dialog lists each object with its conflicting features, my value
  and theirs. For each object the user keeps mine (the default: their changes, with mine reapplied
  on top) or theirs; an object they deleted can only keep theirs. **Roll Back** discards every
  uncommitted change, and Cancel leaves the conflicts for **File > Resolve Conflicts...**. Values
  are shown with the value editors' text, and passwords stay hidden. Replace the dialog with
  `setConflictResolver`, which gets a `ConflictChoices` to fill in (`com.humanfactor.emf.vernacular.app.ui.shared`,
  with the dialog and `SharedStateAdapterFactory`, so offline models use them too). A commit refused because
  another user holds a lock (EDOC-704) shows Bindery's message, which names the object and the
  user.
- **History.** File > History opens the History view (`HistoryView.ID`; add it to the
  perspective's view shortcuts to list it under Show View). It lists the shared model's commits,
  newest first, with each one's time, user and comment, or the commits of the object selected in
  the navigator, a table or another view. **Open**, or a double-click, opens the model as the
  commit left it in a second window, read-only, with the same navigator, tables and views; it
  has only File > Close Window, Copy and Show View, and closing it closes that document
  (`ModelWorkbenchAdvisor.openWindow` opens such a window on any document). **Compare with Now**
  lists each object added, deleted or changed since, with each changed feature's value then and
  now, as the conflict dialog shows values (`HistoryComparison`). In the second window the view
  lists the commits up to its own, and Compare compares with now.
- **Commit comments.** When the document's interaction asks for them
  (`Interaction.commitComment(true)`), Commit asks for a comment with
  `Interaction.askCommitComment`; cancelling leaves the changes uncommitted. The History view
  shows it.
- **Branches.** When the repository keeps branches, the window title and the navigator show the
  model's branch, and the File menu has **Switch Branch...**, **New Branch...** and **Merge
  Branch...**, after Commit and Rollback. Switch and New need the changes committed or rolled back
  first; New asks for a name (`Interaction.askBranchName`) and moves to the new branch; Switch and
  Merge choose from the other branches (`Interaction.chooseBranch`). A merge's conflicts open the
  conflict dialog, as other users' do. The History view's **New Branch from This Commit...**
  starts a branch at the selected commit. Applications add their own File menu actions after
  these with `DocumentActions.addMenuAction`.

### Working offline

`com.humanfactor.emf.vernacular.vellum` opens models on a Vellum server through Bindery's Vellum engine, over
[EMFStore-NG](https://github.com/sdybiec/EMFStore-NG). The document is a local copy of the model
(`vellum://<server>/<project>/<model>`): Open checks it out, or resumes the copy already there,
and Save keeps changes in the copy, with or without the server. Add the optional
`com.humanfactor.emf.vernacular.vellum.feature` feature, which installs Bindery's Vellum engine, EMFStore-NG's
client bundles and the Vellum binding, and brings SLF4J from the Eclipse release. Models on a
CDO server can be worked on offline too (below). `OfflineModels`, in `com.humanfactor.emf.vernacular.app`,
reaches the server for either:

- `commit(document)` saves the local copy, once the save participants agree, and sends its
  changes. A copy behind the server fails with EDOC-703; Sync brings it up to date first.
- `update(document)` brings the server's newer versions in as one change batch, as another user's
  commit to a model shared online arrives: what depends on the changes refreshes once, reactions
  don't run, there's no undo entry, and the document's listeners hear `changedByOthers`.
- `sync(document)` saves, updates and commits.
- An Update or Sync that conflicts with changes not yet committed changes nothing and fails with
  EDOC-702. The document's conflicts then list each element, with my value and theirs, and
  listeners hear `conflictsChanged`; `resolve(document, choices)` merges the newer versions in,
  keeping theirs or mine for each element, as one change batch. My kept changes stay to commit.
- `share(document)` and `checkout(document, uri)` serve applications that turn off sharing on
  New or checking out on Open (`VellumDocumentEngine.OPTION_SHARE_ON_NEW` and
  `OPTION_CHECKOUT_ON_OPEN`).
- While connected, a document watches the server. When the server has a newer version, listeners
  hear `serverChanged` and `isOutOfDate(document)` is true; the model doesn't change until the
  user updates or syncs.

Each returns a diagnostic: OK, or Bindery's error. `isCommitNeeded(document)` says whether the
copy has changes the server hasn't received.

`OfflineActions`, in `com.humanfactor.emf.vernacular.app.ui`, puts them in a workbench application. Install it
once, when the application creates its workbench advisor:

```java
protected ModelWorkbenchAdvisor createAdvisor() {
	ModelWorkbenchAdvisor advisor = new ModelWorkbenchAdvisor(document, "Librarian", PERSPECTIVE, List.of("library"));
	OfflineActions.install(advisor);
	return advisor;
}
```

- **Commit, Update and Sync** follow Save As... in the File menu and Save in the toolbar, with
  Bindery's Vellum icons when its Vellum UI is installed, then **Resolve Conflicts...**. Each is enabled from the local copy's
  state: Commit while it has changes the server hasn't received, none of them while objects are
  in conflict. Update saves unsaved changes first, as Commit and Sync do. A Commit behind the
  server (EDOC-703) says so; Sync brings their versions in and commits.
- **File > Open from Server...** follows Open... and asks with Bindery's location dialog for a
  model on a server of any installed offline engine, which it checks out. `getShareAction()` and `getCheckoutAction()`
  are in no menu, for applications that turn off sharing on New or checking out on Open.
- **Out of date.** While the server has a newer version than the local copy, the model's top
  objects show Bindery's Out of date overlay in the top right, and the window title and status
  line say "out of date", until Update or Sync brings it in. Other front ends can add notes of
  their own with `ModelWorkbenchAdvisor.addTitleNote`.
- **Overlays.** Objects saved and not yet committed show New or Changed, and objects an Update or
  Sync left in conflict show Conflict, as for shared models.
- **Conflicts.** An Update or Sync that conflicts asks once with the conflict dialog shared
  models use, without Roll Back, which offline copies don't have: keep mine or theirs for each
  object, then commit; Cancel leaves the conflicts for Resolve Conflicts.... Replace the dialog
  with `setConflictResolver`.

**Offline against a CDO server.** Add the optional `com.humanfactor.emf.vernacular.cdo.offline.feature` beside
`com.humanfactor.emf.vernacular.cdo.feature`. It installs Bindery's offline mode of the CDO engine, which keeps
the local copy in a small CDO repository of its own on the user's machine (CDO's workspaces,
with CDO's DB store and H2). Open from Server... then checks a `cdo://` model out into a local
copy, and the same Commit, Update, Sync, out-of-date note, overlays and conflict dialog apply.
The server's repository must make IDs on the client and keep history and branches; Bindery
refuses to check out any other. A CDO model opened online stays online, with the shared-model
actions above, and those actions leave a local copy alone. Reopening a recent CDO model opens it
online; Open from Server... resumes the local copy.

**Offline against an EMFStore server.** Add the optional
`com.humanfactor.emf.vernacular.emfstore.feature`. It installs Bindery's EMFStore engine, which keeps
documents as projects on EMFStore 1.9.0 servers (`emfstore://<host>[:<port>]/<projectId>`), its
Cambium migrator, which upgrades local copies when the application's model is newer, and
`com.humanfactor.emf.vernacular.emfstore`, the binding. EMFStore's client installs from EMFStore's
own site, which Vernacular's repository references. EMFStore trusts a server only through its
certificate, so the application adds each one with `EmfStoreDocumentEngine.addServer(host, port,
certificate)` before File > Open from Server... can offer it. New makes a project from
`emfstore://<host>[:<port>]/new/<name>`, and the document then takes the project's ID. The same
Commit, Update, Sync, Share, out-of-date note, overlays and conflict dialog apply. Bindery has no
EMFStore icons, so Commit, Update and Sync show Vellum's when Bindery's Vellum UI is installed,
and text otherwise. An EMFStore document's resource set is EMFStore's whole client workspace, so
validation covers only the project's root element and what it contains.

Each offline engine has a binding, an `OfflineEngine` contributed to the
`com.humanfactor.emf.vernacular.app.offlineEngines` extension point (or registered with
`OfflineModels.register` outside OSGi), which says whether a document is a local copy and passes
Commit, Update and Sync to Bindery. `com.humanfactor.emf.vernacular.vellum`, `com.humanfactor.emf.vernacular.cdo.ui`
and `com.humanfactor.emf.vernacular.emfstore` contribute the three; another engine adds its own.

### In the browser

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

Its user interface is six standard web components: `<vn-app>` is a whole application, with File and Edit
menus, and `<vn-navigator>`, `<vn-table>`, `<vn-form>`, `<vn-problems>` and the new-object wizard
`<vn-new-object>` can be placed on any page. They follow
the WAI-ARIA patterns for keyboards and screen readers, and take their colors from `--vn-*` custom properties.

```ts
import "@humanfactor/vernacular-web/ui";

const app = document.createElement("vn-app");
app.engines = engines;
document.body.append(app);
await app.open("opfs:/City.library");
```

Librarian runs in the browser too, from the same model folder as the desktop example (`npm run librarian` in
`web/`), and a check in both builds compares what the Java and TypeScript cores show for one library, so they
don't drift.

Not in the browser yet: diagrams, Find, import and export, preferences pages,
transactions, and shared models. See [web/README.md](web/README.md).

## Where each customization goes

Vernacular reads an application's customizations from four places. Each kind belongs in one of
them; code wins over the Vernacular model file, and the file over annotations.

| Place | What goes there | Examples |
|---|---|---|
| **Domain annotations** in the `.ecore` (`http://www.humanfactor.com/vernacular/model`) | What the model means, whatever application shows it | `onDelete`, `dependsOn`, `category`, and validation rules such as `notBlank`, `pattern` and `uniqueBy` |
| **The Vernacular model file** (`.vernacular`, in the application's bundle) | How one application shows and lets users edit the model, without code | labels and tooltips, names, icons and decorators, grouping and partitions, the navigator's tabs, order and filters, table columns, set-value actions, wizard pages and layouts, preferences |
| **`Behavior`** (`<Model>Customization.createBehavior()`) | Model logic that a condition can't express | derived values, operations, reactions, initial values, conditional editing, value choices, conversions |
| **Code** on the document, `Presentation`, `Interaction` or `Initialization` | Everything else, and anything that needs SWT or the file system | label and image functions, computed columns, object actions and editing policies, initializers, replaced wizards and pages, save participants, find providers, importers and exporters |

- **Prefer the file** for presentation: it can change without rebuilding, the move tool fills it
  from older presentation annotations, and the IDE checks it as the model changes.
  Presentation annotations in the `.ecore` still work as a shortcut.
- **Prefer `Behavior`** for logic about the model itself, so every view, wizard, table and
  import sees the same derived values and rules. In a generated model, declare Vernacular's
  delegate on the feature or operation so the generated code uses it.
- **Use code** where the file would need a condition it can't express, or where the work isn't
  about one object, such as saving, finding or moving data in and out.

Librarian, below, uses each place.

## Example: Librarian

`examples/com.humanfactor.emf.vernacular.examples.library` is a complete application with no generated code. It
consists of `library.ecore`, a Vernacular model file `model/library.vernacular`, EMF's
reflective item providers, and four small classes. Its file and annotations set up:
- styled labels (`<bold>{title}</bold>[ <qualifier>by {author}</qualifier>]`) and book tooltips;
- a decorator marking books without an author, books sorted by title, and a navigator filter
  that hides books without an author;
- a File Under Science action in the books' context menu, for fiction;
- the navigator's People and Holdings tabs;
- books partitioned by first letter;
- the table's columns and the New Book wizard;
- names translated from `model/library.properties`, such as "ISBN" for `isbn`;
- the rule that a writer can't be deleted while a book names them;
- validation rules: titles and names are required, ISBNs should be 13 digits, and no two books
  share a title. A Problems view lists the problems.
- a preference, "Mark books without an author", that turns the decorator off
  (`no author and $flagUnattributed`), under Window > Preferences.
- a "Writers and books" diagram, under Window > Open Diagram: writers as ellipses, books with
  their authors as lines, and books without an author in red. Its palette creates writers and
  books, and its Author tool draws a line from a book to its writer.
- working offline: File > Open from Server... checks a library out from a Vellum, CDO or EMFStore server, and
  Commit, Update and Sync exchange changes with it (`OfflineActions.install(advisor)` in
  `LibraryApplication`). The window title says "out of date" while the server has a newer version.

Its code (`Library.createBehavior()` and `Library.getDocument()`) adds:
- a writer's derived `bookCount`, and the `addBook(title)` operation offered as "Add book";
- new books starting out "Untitled", titles losing surrounding spaces, and a book's author
  chosen from its own library's writers;
- a warning before saving books without an author;
- File > Import and Export of books as CSV (`BooksCsv`), where an import is one undoable
  command that adds any writers it doesn't know.

The model has two versions under `model/versions`. In 2.0.0 a writer's `fullName` became `name`
and a book's `pageCount` became `pages`, so libraries saved with 1.0.0 open upgraded.

To run it from Eclipse, import the projects and launch an Eclipse Application with the
application `com.humanfactor.emf.vernacular.examples.library.application`.

`tests/com.humanfactor.emf.vernacular.examples.library.tests` runs inside Librarian itself. Its own advisor
opens the window, and the tests drive the navigator, a table editor, saving and upgrading,
the preference, importing and exporting, and the diagram. `LibrarianOfflineTest` starts a
Vellum server in process: it checks a library out, changes it while the server is down, then
updates and syncs once it is back. `LibrarianCdoOfflineTest` and `LibrarianEmfStoreOfflineTest` do
the same against a CDO and an EMFStore server, with another librarian's changes coming in by
Update and Sam's going out by Sync.

## Building

You need Java 21 and Maven 3.9.9 or later. The UI tests need a display; on Linux without one,
use `xvfb-run`.

```bash
mvn verify
```

The document tests (`com.humanfactor.emf.vernacular.app.tests`, `com.humanfactor.emf.vernacular.app.ui.tests` and Librarian's)
run twice: once as they are, and once, as the `transactional` execution, with every document
in a transactional domain with workbench undo. Its reports are in
`target/surefire-reports-transactional`. Another test bundle joins it by setting
`vernacular.skipTransactional` to `false`.

After changing a JET template, rebuild its Java class, then review the generated-code snapshots:

```bash
mvn verify -Dvernacular.updateTemplates=true
```

```bash
mvn verify -Dvernacular.updateSnapshots=true
```

The Java code in `com.humanfactor.emf.vernacular.model` and `com.humanfactor.emf.vernacular.model.edit` is generated from
`bundles/com.humanfactor.emf.vernacular.model/model/vernacular.genmodel`. After changing `vernacular.ecore`,
reload the GenModel in Eclipse (Reload in its editor) and regenerate the model and edit code,
in Eclipse or with [ModelForge](https://github.com/sdybiec/ModelForge), which runs EMF's
generator in plain Maven:

```bash
releng/model-check/check.sh --update
```

Without `--update`, the script regenerates both bundles into copies under
`releng/model-check/target` and fails if anything differs from what is checked in; CI runs it
first. JMerge keeps methods marked `@generated NOT`, and EMF leaves the bundles' `MANIFEST.MF` and
`build.properties` alone. ModelForge doesn't reload the GenModel, so the script stops first if the
GenModel lacks a class, feature or literal of `vernacular.ecore`. It needs Maven and Python 3, not
Eclipse.

The build uses [Tycho](https://github.com/eclipse-tycho/tycho) against Eclipse 2025-09
(`releng/com.humanfactor.emf.vernacular.target`). Bundles require Java 21.

The application bundles build on [Bindery](https://github.com/sdybiec/Bindery), which is not
released yet, so the build takes it from a p2 repository built from Bindery's source. By default
that is a checkout of Bindery beside this one, built with `mvn package`. Tessera, for its XMI
engine, and Vellum, for its Vellum engine, come from Maven Central:

```bash
git clone https://github.com/sdybiec/Bindery ../bindery
(cd ../bindery && mvn -B package -DskipTests)
mvn verify
```

To use a repository elsewhere, pass `-Dbindery.repository=<URL>`. `.github/workflows/build.yml`
checks Bindery out at the commit it pins.

`verify` also builds a p2 repository named Vernacular in `releng/com.humanfactor.emf.vernacular.repository/target/repository`,
zipped beside it as `vernacular-repository-<version>.zip`. It holds the Vernacular and Vernacular
Tools features with their sources, and Bindery, Cambium and Tessera, which the Vernacular feature
requires. EMF and the rest come from the Eclipse 2025-09 release, which the repository references, as it
references Nebula's for the grid `ModelGrid` uses.
CI installs both features from it into a bare Eclipse platform. It also builds an application
against the repository: the generator test generates the model, edit and application plug-ins
from Librarian's own current model (`model/versions/2.0.0/library.ecore`, with EMF's default
GenModel), and the check builds them using
[docs/vernacular.target](docs/vernacular.target) as an application developer would, exports it as
a product and starts it (`releng/application-check`). To run that check locally:

```bash
xvfb-run -a mvn verify -Dvernacular.generatedApplication=$PWD/releng/application-check/generated
```

```bash
xvfb-run -a releng/application-check/check.sh
```

| Bundle | Contents |
|---|---|
| `bundles/com.humanfactor.emf.vernacular.validation` | Rules, validator and tracker. Depends only on EMF Ecore. |
| `bundles/com.humanfactor.emf.vernacular.validation.edit` | Overlay icons and item-provider labels for EMF.Edit |
| `bundles/com.humanfactor.emf.vernacular.validation.ui` | Model Problems view and `ProblemsTable` |
| `bundles/com.humanfactor.emf.vernacular.validation.codegen` | Validation code generator (JET templates in `templates/`) |
| `bundles/com.humanfactor.emf.vernacular.validation.codegen.ui` | Generate Validation Code command |
| `bundles/com.humanfactor.emf.vernacular.edit` | Label templates, group and partition nodes, and safe deletion for EMF.Edit |
| `bundles/com.humanfactor.emf.vernacular.edit.ui` | Context menu, Safe Delete action, deletion dialog, initialization wizard |
| `bundles/com.humanfactor.emf.vernacular.app` | `ModelDocument` on Bindery, model versions, navigator tabs |
| `bundles/com.humanfactor.emf.vernacular.app.ui` | Application, workbench advisor, perspective, navigator, table and tree-table editors, document actions |
| `bundles/com.humanfactor.emf.vernacular.transaction` | Optional transactional editing domains on EMF Transaction, and their model access |
| `bundles/com.humanfactor.emf.vernacular.diagram.ui` | Optional: the diagram editor on GEF Classic, its layouts and layout files, and Open Diagram |
| `bundles/com.humanfactor.emf.vernacular.emfstore` | Optional: the offline actions' binding for Bindery's EMFStore engine |
| `bundles/com.humanfactor.emf.vernacular.cdo.ui` | Optional: shared models' state overlays, Commit, Rollback, Open Shared..., the conflict dialog, the History view and branches |
| `bundles/com.humanfactor.emf.vernacular.app.codegen` | Application generator (JET templates in `templates/`) |
| `bundles/com.humanfactor.emf.vernacular.app.codegen.ui` | Generate Application command |
| `features/com.humanfactor.emf.vernacular.feature` | Runtime feature: validation, edit and application bundles with their UIs |
| `features/com.humanfactor.emf.vernacular.bindery.feature` | Bindery, Cambium and Tessera, required by the runtime feature |
| `features/com.humanfactor.emf.vernacular.transaction.feature` | Optional: the transaction bundle, which brings EMF Transaction, EMF Validation and EMF Workspace |
| `features/com.humanfactor.emf.vernacular.diagram.feature` | Optional: the diagram editor, which brings GEF Classic (Draw2d, GEF and Zest's layouts) |
| `features/com.humanfactor.emf.vernacular.cdo.feature` | Optional: Bindery's CDO engine and the shared models UI, which bring CDO and Net4j |
| `features/com.humanfactor.emf.vernacular.vellum.feature` | Optional: Bindery's Vellum engine, EMFStore-NG's client and the Vellum binding |
| `features/com.humanfactor.emf.vernacular.cdo.offline.feature` | Optional: Bindery's offline mode of the CDO engine, with CDO's workspaces, DB store and H2 |
| `features/com.humanfactor.emf.vernacular.emfstore.feature` | Optional: Bindery's EMFStore engine and its Cambium migrator, and the EMFStore binding; EMFStore 1.9.0's client comes from EMFStore's site |
| `features/com.humanfactor.emf.vernacular.tools.feature` | Tools feature: the generators and their commands, for the Eclipse IDE |
| `releng/com.humanfactor.emf.vernacular.repository` | p2 repository of the features and their source features |
| `releng/com.humanfactor.emf.vernacular.ide` | For the Eclipse IDE: its target platform, the Oomph setup and `eclipse.py` (Working in Eclipse) |
| `tests/com.humanfactor.emf.vernacular.validation.tests` | Runtime tests |
| `tests/com.humanfactor.emf.vernacular.validation.codegen.tests` | Generator tests: template sync, snapshots, generate-compile-run |
| `tests/com.humanfactor.emf.vernacular.validation.ui.tests` | Problems table in SWT, and the view with an editor in a workbench |
| `tests/com.humanfactor.emf.vernacular.edit.tests` | Label templates, grouping, partitioning, commands through group nodes, safe deletion, initialization forms, validation overlays on presentation |
| `tests/com.humanfactor.emf.vernacular.edit.ui.tests` | Context menu, Safe Delete, deletion dialog and initialization wizard in a workbench |
| `tests/com.humanfactor.emf.vernacular.app.tests` | Documents, saving, validation, upgrades and navigator tabs |
| `tests/com.humanfactor.emf.vernacular.app.ui.tests` | Navigator, table editors, document actions and problems in a workbench |
| `tests/com.humanfactor.emf.vernacular.transaction.tests` | Documents in transactional domains: editing, saving, partitioned models, reactions, jobs, workbench undo |
| `tests/com.humanfactor.emf.vernacular.diagram.ui.tests` | Layouts, layout files, and the diagram editor and Open Diagram in a workbench |
| `tests/com.humanfactor.emf.vernacular.emfstore.tests` | Offline documents against an EMFStore 1.9.0 server in process: Commit, Update, Sync, out of date, conflicts, Share and Checkout |
| `tests/com.humanfactor.emf.vernacular.cdo.tests` | Shared documents against an in-memory CDO server: other users' commits, conflicts, deletions, overlays, Commit, Rollback, Open Shared..., the conflict dialog, Lock and Unlock, history, past commits, Compare and commit comments, the History view, and branches |
| `tests/com.humanfactor.emf.vernacular.app.codegen.tests` | Generator tests: template sync, snapshots, generate-compile-open |
| `tests/com.humanfactor.emf.vernacular.examples.library.tests` | Librarian, driven inside its own workbench |

### Working in Eclipse

The quickest start is the Eclipse Installer (Oomph). Start it, switch to Advanced Mode from its menu,
and drag this link onto its title bar, or paste it with Apply Configuration from the menu:

```
https://raw.githubusercontent.com/sdybiec/vernacular/main/releng/com.humanfactor.emf.vernacular.ide/VernacularConfiguration.setup
```

It installs the Eclipse IDE for RCP and RAP Developers 2025-09 with Java 21, clones Vernacular, and Bindery
beside it for the command-line build, imports Vernacular's projects into working sets, and makes
`vernacular-ide.target` the active target platform. To add Vernacular to an Eclipse you already have,
use **File > Import > Oomph > Projects into Workspace**, add
`releng/com.humanfactor.emf.vernacular.ide/Vernacular.setup` with the **+** button under GitHub
Projects, and pick the `main` stream.

By hand, in Eclipse 2025-09 with the plug-in development tools: **File > Import > Existing Projects into
Workspace**, pick the clone and check **Search for nested projects**, leaving out `web`. Then open
`releng/com.humanfactor.emf.vernacular.ide/vernacular-ide.target` and choose **Set as Active Target
Platform**.

`vernacular-ide.target` is the build's target platform plus Bindery, which it installs from the p2
repository Bindery publishes at `https://sdybiec.github.io/Bindery/p2/`, built from Bindery's main. The
command-line build takes Bindery from a local build at the commit CI pins instead, which the IDE can't
see. Bindery projects imported into the workspace take precedence over the target's.

Each test bundle has a launch configuration of its own name, under **Run > Run Configurations > JUnit
Plug-in Test**, that runs its tests as `mvn verify` does; the bundles whose tests the build runs again
in transactional domains also have a `(transactional)` one. `Librarian.launch`, in the Librarian
example, runs Librarian as an Eclipse application.

`releng/com.humanfactor.emf.vernacular.ide/eclipse.py` keeps all this in step with the Maven build, and
CI runs it. It checks that every module has the project files Eclipse imports, with the source folders
`build.properties` compiles, Java 21 and UTF-8, and that the setup names the target. It generates the
IDE target and the launch configurations; after adding a module or a test bundle, or changing the build's
target platform, run it from the repository root with `--write`, which also adds the project files a new
module lacks:

```bash
python3 releng/com.humanfactor.emf.vernacular.ide/eclipse.py --write
```

### Installing

Each release on GitHub has the repository attached as `vernacular-repository-<version>.zip`. In
Eclipse 2025-09, the release Vernacular is built and tested against, choose **Help > Install New
Software**, **Add**, **Archive**, and pick the zip. Keep **Contact all update sites during install
to find required software** checked, so EMF can come from the Eclipse release.

### Building applications against a release

Applications don't need Vernacular's source. [docs/vernacular.target](docs/vernacular.target) is a
target definition with the Vernacular runtime feature, the Eclipse RCP feature and the launchers,
from the Eclipse 2025-09 release and a Vernacular release zip. Copy it into your workspace,
replace `/path/to/vernacular-repository-0.1.0.zip` with the zip you downloaded, and set it as
the target platform (**Window > Preferences > Plug-in Development > Target Platform**). Tycho
builds can use the same file. Install Vernacular Tools into the IDE to run Generate Application.

### Maven Central

Bundles that plain Java and Maven builds can use can also be published to Maven Central as
`com.humanfactor.emf:<bundle symbolic name>`: today the model, edit and validation bundles, the two
code generators and the model file tools. The others need artifacts that aren't on Central and are
in the p2 repository only (see [Maven Central and the
browser](docs/customization.md#maven-central-and-the-browser)). `releng/central/bundles.txt` lists
the published bundles, and `python3 releng/central/pom.py check --online` checks that everything
they require is on Central. To see what would be uploaded without uploading it, after building
Bindery beside Vernacular:

```bash
mvn -pl releng/com.humanfactor.emf.vernacular.target install
```

```bash
mvn -Pcentral -Dgpg.skip -DskipUpload=true -DskipTests -pl "$(python3 releng/central/pom.py modules)" deploy
```

The files are in `bundles/com.humanfactor.emf.vernacular.validation/target/central-deferred`. The
"Publish to Maven Central" workflow (`.github/workflows/central.yml`) uploads them for real. It
runs only when started from the Actions tab on a release tag, publishing `v0.1.0`'s
`0.1.0-SNAPSHOT` build as `0.1.0`, and needs four repository secrets: `CENTRAL_TOKEN_USERNAME` and
`CENTRAL_TOKEN_PASSWORD` (a Central Portal user token for the `com.humanfactor` namespace), and
`GPG_PRIVATE_KEY` and `GPG_PASSPHRASE` (the signing key, whose public half is on a key server
Central reads).

### Releasing

Pushing a tag `v<version>` that matches the version in `pom.xml` (`v0.1.0` for `0.1.0-SNAPSHOT`)
builds and tests as usual, checks the install, and creates a GitHub Release with the zipped
repository. Right after a release, every version moves to the next snapshot.
[docs/releasing.md](docs/releasing.md) has the steps.

Once a release exists, every build compares the exported API packages with it, and fails when a
package changed without the right version increase or a bundle changed without moving past the
released version. See [docs/api.md](docs/api.md) for what is API and how versions rise.

## Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md).

## License

[Eclipse Public License 2.0](LICENSE).

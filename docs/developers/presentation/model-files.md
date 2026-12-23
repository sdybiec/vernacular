# Vernacular model files

A Vernacular model file (`.vernacular`) keeps an application's presentation apart from the
domain model's `.ecore`, so several applications can present one model differently, and a model
you don't own needs no changes. It is an EMF model itself, defined in `com.humanfactor.emf.vernacular.model`,
and holds the same settings as the presentation annotations, each as its own structure: labels,
tooltips, icons and decorators, hidden classes and tree filters, set-value actions, `groupReferences`, navigator tabs, columns and tree columns,
wizard pages, diagrams, and per feature its grouping, partitioning, tree order and property editor. It also holds what annotations can't, such as
[names](../../developers/presentation/names.md#names) for classes, features and enumeration values.

```xml
<vernacular:VernacularModel xmi:version="2.0" xmlns:xmi="http://www.omg.org/XMI"
    xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
    xmlns:vernacular="http://www.humanfactor.com/vernacular/file/1.0"
    packageURI="http://www.example.org/library" modelVersion="2.0.0">
  <language name="Book" label="{title}[ by {author}]"/>
  <navigation name="Library">
    <features name="books">
      <grouping label="Holdings"/>
      <partitioning xsi:type="vernacular:FixedSizePartitions" size="50"/>
    </features>
  </navigation>
  <tables name="Book">
    <columns xsi:type="vernacular:LabelColumn"/>
    <columns xsi:type="vernacular:FeatureColumn" feature="pages"/>
  </tables>
</vernacular:VernacularModel>
```

The file is divided into **contexts**, each a list of its own with its own entry for a class. An
entry says only what its context decides, and entries share nothing but the class's name:

| Element | What it decides | For a class | For a feature, in `features` |
|---|---|---|---|
| `language` | What things are called | `label`, `tooltip`, `displayName`, `pluralName`, `description` | `displayName`, `description` |
| `enums` | What an enumeration's values are called | `literals` | |
| `icons` | What objects look like | `image`, `decorators` | |
| `navigation` | How users find objects | `tabs`, `showRoot`, `filters`, `hidden`, `groupReferences` | `grouping`, `partitioning`, `order` |
| `forms` | How objects are filled in | `wizard`, `form` | `editor`, `readOnlyWhen` |
| `tables` | How lists are shown | `columns`, `treeColumns` | |
| `diagrams` | How objects are drawn | `diagrams` | |
| `actions` | What users can do | `actions` | |
| `preferences` | What users can set | | |

A context can have a file of its own, since an application can load several.

A file names classes and features within its package. Its `packageURI` is the package's nsURI
without the version segment that model versions add, and `modelVersion` records the version it
was last checked against, so a new model version breaks nothing unless names change. A feature's
settings go in an entry for the class that declares it.

### Models of several packages

A model can be several packages, nested in one `.ecore` or in files that refer to each other. Each
package has its own model file, registered for that package:

```java
VernacularFiles.load(LibraryPackage.eINSTANCE, uri("library.vernacular"));
VernacularFiles.load(PersonPackage.eINSTANCE, uri("person.vernacular"));
```

A file can still refer to the other packages of its model:

- **Paths** go through any of them. `^(Library).name` in `person.vernacular` goes up from a person to its
  library, although the person's package knows nothing of libraries.
- **Diagrams** name a class of another package by its name, or as `person.Person` if several packages have
  one of that name.

A package can't tell which others use it, so Vernacular finds them when the packages are loaded
together, registered with EMF, or used by an open document. For packages made in other ways, call
`ModelPackages.connect` with the package that uses the others (`connectPackages` in the browser)
before loading the files.

### Loading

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
class in one context, or for the same feature in one entry, are a mistake. The combined settings are registered on
the package, where every reader made with `fromAnnotations()` finds them (`Presentation`,
`TableColumns`, `NavigatorTabs`, `Initialization`, `ValueEditors`); readers made with
`empty()` ignore them. `VernacularFiles.unregister` goes back to annotations alone.

## Changing settings while the application runs

Loading or registering a package's files again replaces its settings, and open views show the
change at once: labels, icons, order and partitions, the navigator's tabs and filters, table
columns, forms, properties and diagrams. They keep the selection, what is expanded, the page
showing, column widths and sorting. An open wizard keeps the pages it was opened with.

To show a file while someone is editing it, register what is right in it:

```java
FileSettings settings = VernacularFiles.registerValid(LibraryPackage.eINSTANCE, List.of(model));
settings.getProblems().forEach(System.err::println); // what was left out
```

A mistake costs only the smallest thing it is in, such as one column or field, or a page's
condition, which then doesn't apply. An application should load its own files with `load`, which
refuses mistakes. `VernacularFiles.problems` lists the mistakes without registering anything. Each
`FileProblem` names the object in the file it is about, such as a column, and the feature that is
wrong. Change files on the thread the model is edited on, which is the UI thread in an
Eclipse application.

A view of your own that shows labels through the document's adapter factory follows without more
code. One that keeps something else it made from the settings can make it again with
`FilesFollower.follow(control, change)`, or `VernacularFiles.addListener` outside SWT.

An application whose document is itself a model file shows each mistake on the setting it is in, as
the user edits, with a check of the whole model:

```java
document.enableValidation(new VernacularValidator(ModelRules.registry(VernacularPackage.eINSTANCE)
        .registerModelCheck(new VernacularFileCheck(() -> LibraryPackage.eINSTANCE))));
```

In the browser, `registerVernacularFiles` and `registerValidVernacularFiles` do the same, and
`onVernacularFilesChange` tells a listener. An open document announces the change as `settings`.
`vernacularFileProblems` and `vernacularFileCheck` are the counterparts of `problems` and the check.

## Checking files in the IDE

With the tools feature installed, the IDE checks every `.vernacular` file in the workspace
against the `.ecore` whose package it names, at the newest model version in the workspace. It
checks a file again when it changes, and every file when an `.ecore` changes. Each mistake that
loading would report is a problem marker on the line of the class or feature it is about, with
the closest existing name as a suggestion. A file older than the model gets a warning. A file
whose model isn't in the workspace gets an information marker and isn't checked.

## Editing files in the IDE

The tools feature also has an editor for `.vernacular` files, which a double click opens. It shows
the application's own model: every class, feature and enumeration, with its settings in each
context below it, and the form of whatever is selected beside it.

- **Customize**, on a class, feature or enumeration's context menu, adds settings in a context that
  has none. **Delete** takes settings away. Undo takes back either.
- Names come from the workspace's `.ecore`: classes and features are picked rather than typed, and a
  name the model doesn't have is marked, both in the tree and in the form.
- Paths, conditions, label templates, orders and an action's values are completed as you type.
  **Ctrl+Space** lists what can go where the caret is, and so does typing a character that starts
  something, such as `.` or `{`. A light bulb beside the field shows that it does this.
- **Vernacular Navigator** (*Window > Show View > Other > Vernacular*) shows the same file by context: all
  labels together, all forms together. What is selected there shows in the editor's form too.
- Double-clicking a problem on a model file selects the setting it is about.
- **Vernacular Preview**, a view in the same place, shows the application as its users will see it: see
  [below](#previewing-the-application).
- *Window > Perspective > Open Perspective > Other > Vernacular* arranges these together. The editor works
  in any perspective.

When a model has several packages, the files beside the open one that describe the others open with
it, and are edited, undone and saved together.

The editor follows the workspace. When the `.ecore` changes, the tree and the checks follow. When
the file changes on disk, such as after switching a branch, it is read again; if you have unsaved
changes, the editor asks first.

**Open With > Text Editor** always works, and is the way to repair a file that isn't valid XML. Saving
from the editor keeps the file's encoding and line endings, but lays it out again and removes XML
comments, so it warns before saving a file that has them. A file without changes isn't written.

### Previewing the application

The **Vernacular Preview** shows the navigator of the application whose model file you edited last,
with the form of what is selected there and the table of the list it is in. Each change to the file
shows at once, saved or not, and so does Undo. What is selected and expanded stays.

- It starts with **objects made up from the model**: a few in every list, of every class it can hold.
  Their values vary, and some references are left empty, so conditions hold for some objects and not
  for others. You can change them to see what follows; nothing is saved. The list at the top left
  chooses which class is the root, and **Made-up Objects** makes them afresh.
- **Open Document...** shows one of the application's own documents instead, read-only. It has to be XMI
  of the current model version, since upgrading one takes the application's code.
- **None of the application's code runs.** A value that a `Behavior` computes is a placeholder, and the view
  names those features. A data type that only the application can convert shows the text stored.
- A setting with a mistake is left out until it is right, and the view counts them. While the file
  can't be read, the preview stays as it was.

The preview doesn't show diagrams, wizards, object actions or problems.

### In the running application

An application that you start from the IDE also watches its model files, and the `.properties` files
beside them. When you save one, its open views show the change within a second or so. The open
document, its unsaved changes and the selection stay. Mistakes are left out and written to the error
log.

An installed application doesn't watch them. To choose for yourself, start it with
`-Dcom.humanfactor.emf.vernacular.reload=true` or `false` among the VM arguments, or override
`ModelWorkbenchAdvisor.reloadsFiles()`. An application without that advisor can use `FileReloader`:

```java
FileReloader reloader = FileReloader.start(display::asyncExec, System.err::println);
```

It watches the files that `VernacularFiles.load` read, so a file that wasn't there when the application
started needs a restart. So does a changed image under the same name, a preference page for a new
preference, and a wizard that is already open.

## Updating a file to a new model version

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

## Moving annotations into a file

**Move Presentation to Vernacular Model File**, on an `.ecore` file's context menu in the IDE
(from `com.humanfactor.emf.vernacular.file.ui`, in the tools feature), moves a model's presentation annotations
into a new or existing `.vernacular` file in a project you choose:
- `label`, `tooltip`, `image`, `decorators`, `hidden`, `filters`, `actions`, `groupReferences`,
  `navigator`, `showRoot`, `columns`, `treeColumns`, `wizard`, `form`, `diagram`, `group`, `partition`, `order`,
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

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

> **Status:** early. Stage 1, validation, is nearly done. APIs may change before 1.0.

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
- **Model Problems view** (`org.vernacular.validation.ui`) lists the active editor's problems,
  worst first, in the user's words. Toolbar toggles hide severities, and the view can follow
  the editor's selection. Opening a problem selects its element. `ProblemsTable` is the same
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
`http://www.vernacular.org/validation` to a feature:

| Key | Applies to | Meaning |
|---|---|---|
| `notBlank` | single-valued attributes | `true`: must have a value that is not just spaces |
| `pattern` | attributes | must match this regular expression |
| `min`, `max` | numeric attributes | inclusive bounds; either may be left out |
| `uniqueBy` | many-valued references | no two referenced objects may share this attribute |
| `severity` | any of the above | `error` (default), `warning` or `info` |
| `message` | any of the above | `MessageFormat` pattern: `{0}` is the field's name, `{1}` the value |

Then choose **Generate Validation Code** on the GenModel (or its `.genmodel` file). The
generator writes a `<model>.validation` plug-in next to the model plug-in, with a
`ClassValidator` for each class and a `<Prefix>Validators` class that registers them:

```java
VernacularValidator validator = new VernacularValidator(LibraryValidators.createRegistry());
```

Add hand-written rules to a generated validator's `createRules` and mark it `@generated NOT`;
regeneration keeps it, and leaves an edited `MANIFEST.MF` alone. Mistakes in annotations are
reported as warnings, and the rest is still generated. The generator uses EMF's JET templates
and JMerge, and also runs from code: `ValidationGenerator.generate(genModel, monitor)`.

## Building

You need Java 21 and Maven 3.9.9 or later. The UI tests need a display; on Linux without one,
use `xvfb-run`.

```bash
mvn verify
```

After changing a JET template, rebuild its Java class, then review the generated-code snapshots:

```bash
mvn verify -Dvernacular.updateTemplates=true
```

```bash
mvn verify -Dvernacular.updateSnapshots=true
```

The build uses [Tycho](https://github.com/eclipse-tycho/tycho) against Eclipse 2025-09
(`releng/org.vernacular.target`). Runtime bundles require Java 17.

| Bundle | Contents |
|---|---|
| `bundles/org.vernacular.validation` | Rules, validator and tracker. Depends only on EMF Ecore. |
| `bundles/org.vernacular.validation.edit` | Overlay icons and item-provider labels for EMF.Edit |
| `bundles/org.vernacular.validation.ui` | Model Problems view and `ProblemsTable` |
| `bundles/org.vernacular.validation.codegen` | Validation code generator (JET templates in `templates/`) |
| `bundles/org.vernacular.validation.codegen.ui` | Generate Validation Code command |
| `tests/org.vernacular.validation.tests` | Runtime tests |
| `tests/org.vernacular.validation.codegen.tests` | Generator tests: template sync, snapshots, generate-compile-run |
| `tests/org.vernacular.validation.ui.tests` | Problems table in SWT, and the view with an editor in a workbench |

## Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md).

## License

[Eclipse Public License 2.0](LICENSE).

# Validation

Write rules in the domain's own terms. Vernacular keeps every object's problems current as the
user edits, and shows them as icon overlays in the navigator.

![Validation: a problem becomes visible immediately](../guide/images/07_incremental_validation.svg)

*Librarian in the browser: changing Emma's pages from 474 to 10,001 breaks `Book.pages`'s maximum,
and the table, the form and Problems all show it at once.*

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

### Rules that read other objects

The tracker checks an object again when it, or anything directly in it, changes. If a rule in code reads further, name what it
reads, and the tracker follows that too:

```java
Rule.<Book>of("book.authorNamed", (book, problems) -> { … }).reading(LibraryPackage.Literals.BOOK, "author.name")
```

[Conditions declared in the model](#rules-in-the-model) say this by themselves. A tracker you make yourself also needs
`tracker.setPaths(validator::getPaths)` before it tracks anything; `EditorValidation` and
`document.enableValidation` do that. The browser checks the whole model after each command, so its rules need no paths.

### Checks of a whole model

A rule sees one object. For a problem that only the whole model shows, or a checker you already have
that reads a model from its root, register a `ModelCheck`. It returns problems that each name the
object they are about, and they show there beside the rules' own:

```java
rules.registerModelCheck(root -> unreachableWriters(root).stream()
    .map(writer -> new RuleDiagnostic(Diagnostic.WARNING, "writer.unreachable",
        "No book or article leads to this writer.", writer, null))
    .toList());
```

It runs again after every change to the model, once for a whole command, so prefer rules where they
are enough. A tracker you make yourself also needs `tracker.setModelCheck(validator::checkModel)`;
`EditorValidation` and `document.enableValidation` do that. In the browser, `rules.addModelCheck` takes a
function that returns the problems.

### In an EMF-generated editor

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

## Business keys

A business key is what people tell objects apart by, such as an ISBN. A many-valued reference has one if its Ecore declares
`eKeys`, or has this annotation, which leaves saved files as they are:

```xml
<eStructuralFeatures xsi:type="ecore:EReference" name="books" upperBound="-1" eType="#//Book" containment="true">
  <eAnnotations source="http://humanfactor.com/emf/conflict">
    <details key="key" value="isbn"/>
    <details key="key.onDuplicate" value="conflict"/>
  </eAnnotations>
```

`VernacularValidator` reports two objects in the list with the same key. No rule is needed. The workbench's
[rules editor](presentation/workbench.md#key-policies) edits both, and says how they differ.

| Setting | Values, the default first | Meaning |
|---|---|---|
| `key` | | the attributes compared, together, separated by spaces |
| `key.onDuplicate` | `warn`, `allow`, `conflict`, `reject` | a warning, nothing, or, for the last two, an error |
| `key.scope` | `owner`, `document` | compared in one object's list, or in every such list of the document |
| `key.compare` | `exact`, `ignoreCase`, `normalized` | when two texts are the same; `normalized` also ignores extra spaces |
| `key.empty` | `ignore`, `compare` | whether objects with none of the key filled in are compared |

This takes the place of EMF's own check of `eKeys`, which is always an error and counts empty keys. Bindery's engines follow the
same settings when documents are committed, so a problem seen here is one that Commit would find.
Under `conflict` and `reject`, Commit then asks the user [which to keep](application/offline.md). `key` is about sharing as
well as validation; for a plain check, [`uniqueBy`](#rules-in-the-model) is enough. If a list has both, for the same
attribute, only the rule's problem is shown.

Forms and new-object wizards show it beside the field, before there is a problem to correct. Only `reject` keeps Finish disabled.

An application can make keys stricter in code. The document passes its settings to validation, forms, wizards and the engine:

```java
Function<EReference, EDocumentKeySettings> keys = reference ->
    reference == LibraryPackage.Literals.LIBRARY__BOOKS ? EDocumentKeySettings.onDuplicate(OnDuplicate.REJECT) : null;
document.getOptions().put(EDocumentKeyPolicies.OPTION_KEY_SETTINGS, keys); // before a model is opened
```

Without a document, use `validator.setKeyPolicies` and, for keys with `document` scope, `validator.setDocument`. A tracker you
make yourself also needs `tracker.setComparedAcross(validator::comparesAcrossDocument)` for those; `EditorValidation` does both.

In the browser, give the document the settings, for its problems, forms, wizard and engine alike:

```ts
const books = library.getEStructuralFeature("books");
const document = await VernacularDocument.open(engines, uri, {
  keySettings: (reference) => reference === books ? { onDuplicate: "reject" } : null,
});
```

## Quick fixes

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

In the browser, the fixes are the fourth argument of `report`, and a problem's context menu in Problems offers
them too, also with Shift+F10 or the menu key. `document.fix(problem, fix)` applies one from code:

```ts
Rule.of("book.author", "Completeness", "Requires a writer.", (book, reporter) => {
  if (book.eGet("author") === null) {
    reporter.report("error", "Choose who wrote this book.", author,
      [Fix.set("Mark as anonymous", book, author, anonymous(book))]);
  }
});
```

## Rules in the model

Simple rules can be declared on the Ecore model and generated. Add an annotation with source
`http://www.humanfactor.com/vernacular/validation` to a feature:

| Key | Applies to | Meaning |
|---|---|---|
| `notBlank` | single-valued attributes | `true`: must have a value that is not just spaces |
| `pattern` | attributes | must match this regular expression |
| `min`, `max` | numeric attributes | inclusive bounds; either may be left out |
| `uniqueBy` | many-valued references | no two referenced objects may share this attribute |
| `severity` | any of the above | `error` (default), `warning` or `info` |
| `message` | any of the above | `MessageFormat` pattern: `{0}` is the field's name, `{1}` the value; or a [key](#messages-in-several-languages) |

A feature with several rules can give each its own severity or message, as `pattern.message` or `min.severity`. `min`
and `max` are one rule, under either key.

A rule that needs more than one feature goes on the class, as a [condition](presentation/icons.md#icons-and-decorators) that every object must meet:

```xml
<eClassifiers xsi:type="ecore:EClass" name="Book">
  <eAnnotations source="http://www.humanfactor.com/vernacular/validation">
    <details key="authorKnown" value="author or anthology"/>
    <details key="authorKnown.message" value="Choose who wrote {0}."/>
    <details key="authorKnown.severity" value="warning"/>
    <details key="authorKnown.feature" value="author"/>
  </eAnnotations>
```

The workbench's [rules editor](presentation/workbench.md#the-rules-editor) edits these annotations in a form.

`authorKnown` is the rule's name, and its id is `library.Book.authorKnown`. The message is required, and its `{0}` is the
object's label. `feature` is the field that shows the problem; without it, the problem is the object's. Subclasses
inherit the rule. A condition can follow references, as in `no author or author.name`, and a book is then checked again
when its author's name changes. It can't read preferences (`$name`), because whether a model is valid can't depend on
who looks at it.

[Librarian](librarian.md) has such a rule: `author or not category = Fiction`, so fiction needs an author, and other
books don't.

### Messages in several languages

A message can be a key, written with `%`, so that it can be translated:

```xml
<details key="message" value="%isbn.pattern"/>
```

Its text is in the properties files beside the Vernacular model file, with the
[names](presentation/names.md): `library.properties`, `library_de.properties` and so on. Loading the model file registers
them, on the desktop and in the browser, and the text is looked up when a problem is found. So it doesn't matter whether the
rules or the file are loaded first, and generated validators use keys too.

```properties
isbn.pattern = {0} should be 13 digits.
books.unique = {2} books are titled ''{1}''.
```

A key with no text is a warning when the model file is loaded, checked in the IDE or edited in the workbench. The rule then
uses its default message; a condition has none, so it shows the key. An application with no Vernacular model file registers
its own texts:

```java
ModelTexts.register(LibraryPackage.eINSTANCE, properties::getProperty);
```

In the browser, that is `registerModelTexts(ePackage, (key) => texts.get(key))`. A message in code, passed to `Rules`, can
be a key as well.

`ModelRules` reads these annotations at run time, so a model validates without generated code:

```java
VernacularValidator validator = new VernacularValidator(ModelRules.registry(LibraryPackage.eINSTANCE));
```

A mistake in an annotation makes `registry` throw, listing every mistake. A tool that shows a model whose rules are still
being written can use `ModelRules.registry(classes, included, mistakes)`, which leaves out only the rules with a mistake.

To generate the rules instead, choose **Generate Validation Code** on the GenModel (or its `.genmodel` file). The
generator writes a `<model>.validation` plug-in next to the model plug-in, with a
`ClassValidator` for each class and a `<Prefix>Validators` class that registers them:

```java
VernacularValidator validator = new VernacularValidator(LibraryValidators.createRegistry());
```

Add hand-written rules to a generated validator's `createRules` and mark it `@generated NOT`;
regeneration keeps it, and leaves an edited `MANIFEST.MF` alone. Mistakes in annotations are
reported as warnings, and the rest is still generated. A condition on a class becomes a method too, such as
`createAuthorKnownConditionRule`. The generator uses EMF's JET templates and JMerge,
and also runs from code: `ValidationGenerator.generate(genModel, monitor)`.

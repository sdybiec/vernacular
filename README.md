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

> **Status:** early. Stage 1, validation, has started. APIs may change before 1.0.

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

## Building

You need Java 21 and Maven 3.9.9 or later.

```bash
mvn verify
```

The build uses [Tycho](https://github.com/eclipse-tycho/tycho) against Eclipse 2025-09
(`releng/org.vernacular.target`). Runtime bundles require Java 17.

| Bundle | Contents |
|---|---|
| `bundles/org.vernacular.validation` | Rules, validator and tracker. Depends only on EMF Ecore. |
| `bundles/org.vernacular.validation.edit` | Overlay icons and item-provider labels for EMF.Edit |
| `tests/org.vernacular.validation.tests` | Tests, run headless by `mvn verify` |

## Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md).

## License

[Eclipse Public License 2.0](LICENSE).

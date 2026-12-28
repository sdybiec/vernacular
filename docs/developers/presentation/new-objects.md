# Filling in new objects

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
[property sheet](../../developers/presentation/properties.md#properties) groups by. The features are those a user can fill in: changeable,
stored, single-valued, and not containments (a form for an existing object adds many-valued
ones, as [Forms for existing objects](../../developers/presentation/properties.md#forms-for-existing-objects) says). `Initialization.categoryPages(false)` turns this
off; a class whose features have no categories is created as usual.

A class's pages are its layout. In a [Vernacular model file](../../developers/presentation/model-files.md#vernacular-model-files), a page
can go beyond a list of features: after its features, it has sections, each of which lays out
its fields in one or more columns, under a title if it has one. A field names a feature, or a
path such as `author.name`, whose value is shown but can't be edited. A field can choose its
[value editor](../../developers/presentation/properties.md#value-editors) by name with `widget`, such as `multiLine`, and give its own
`label` and `help`, which can be `%keys` translated beside the file. Pages, sections and fields
can be shown only while a `condition` holds, and fields enabled only while `enabledWhen`
holds, both written as [decorator conditions](../../developers/presentation/icons.md#icons-and-decorators) are. They are checked as the user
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

In Eclipse, the workbench's [form designer](workbench.md#the-form-designer) arranges these pages as they will look.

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
field per feature, each edited by its [value editor](../../developers/presentation/properties.md#value-editors): text in the value's
display format ("Pages must be a whole number."), check boxes for booleans, and drop-downs for
enumerations and references, listing the objects the reference can reach. With more than 200 of them, the drop-down is a field that
[searches](../../developers/presentation/properties.md#many-choices).

Finish is enabled once every required feature (lower bound of at least one) has a valid value, and the object has no
[key](../validation.md#business-keys) that is taken and whose policy rejects duplicates. Other taken keys are only shown.
It creates the object with its values as one undoable command. Cancel creates nothing.

```java
protected Collection<IAction> generateCreateChildActions(Collection<?> descriptors, ISelection selection) {
    return InitializingCreateChildAction.createActions(activeEditorPart, descriptors, selection,
            Initialization.fromAnnotations());
}
```

The form behind the wizard, `InitializationForm`, has no user interface of its own, so it can
be tested or shown another way.

## Initializers

An `Initializer` provisions new objects of a class and its subclasses in code, with or without
wizard pages. New Child and New Sibling use it in three steps:
1. `prepare` sets up the new object before the user sees it, after its
   [initial values](../../developers/presentation/behavior.md#initial-values-conditional-editing-and-value-choices);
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

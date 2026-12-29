# Properties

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

## Forms for existing objects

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

A form layout can also name a feature that **can't be changed**, such as one the model computes. Its field shows the
value and is always disabled, and is never required. A wizard can't name one, since there is nothing to fill in, and a
form without a layout doesn't show it. The field follows every command and Undo. For a change made any other way, say
what the value is [computed from](behavior.md#derived-features) with `dependsOn`.

A form shows **many-valued features** too, as long as they can be changed and aren't
containments: unlike a wizard, which fills in single values only, a form's default page, its
category pages and its layout may name them. Such a field's `getValues()` lists its values,
`getText()` joins them with commas, and `getChoices()` offers what can be picked, without an
empty choice; `choosesValues()` says whether values are picked (enumeration values or objects) or
typed. `setValues(list)` sets them in order as one command, and setting the values the feature
already has adds nothing to Undo. A field is missing while it has fewer values than the
feature's lower bound. In the Form view, the field shows the values with **Edit...** beside them,
which opens the dialog described under
[Editing a list of values](#editing-a-list-of-values); OK sets the values as one change. Containment lists aren't edited
here: their objects are added with New and removed with Delete.

By default a class's form uses its wizard's pages. When the two should differ, for example when
the wizard asks for only a few features, declare a separate **form layout**: a `form` element
beside `wizard` in the Vernacular model file, with the same pages, sections and fields; a `form`
key among the presentation annotations, in the `wizard` key's syntax; or in code:

```java
initialization.form(BOOK, "Book: title, author | Details: isbn, pages");
```

In Eclipse, the workbench's [form designer](workbench.md#the-form-designer) arranges a form as it will look.

Subclasses inherit it as they do wizard pages. Going from an object's class up through its
superclasses, the first class with a form layout or wizard pages of its own gives the form's
pages, its form layout before its wizard pages. Without either, the form has one page per
category, and otherwise one page of every feature the form shows.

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

## Values nobody knows

A writer's year of birth isn't always known, and 0 is a wrong answer. Declare such an attribute *unsettable* in the Ecore model, which
is EMF's own way to tell a value that nobody set from one set to the default:

```xml
<eStructuralFeatures xsi:type="ecore:EAttribute" name="born" unsettable="true" eType="ecore:EDataType http://www.eclipse.org/emf/2002/Ecore#//EInt"/>
```

On the desktop and in the browser, while it isn't set:

- Its field and its cells are empty, whatever its default. Typing 0 sets it to 0, and emptying the field unsets it.
- A [label](labels.md) leaves it out: `{name}[, born {born}]` ends after the name.
- A [condition](icons.md) sees no value, so `born` is false, and so are both `alive = true` and `alive = false`. A range isn't checked,
  and a rule that needs a value reports that there is none.
- It sorts first, with the empty cells.
- A check box, for a yes or no, is neither on nor off. Pressing it goes to yes, then no, then back to unknown.

The generated getter, and `eGet`, still return the default. In code, `KnownValues.get(object, feature)` returns `null` for an unknown
value, as `knownValue(object, feature)` does in the browser; or ask `eIsSet`, or the generated `isSetBorn()`.

## Value editors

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

### Many choices

Where a drop-down would have more than 200 choices, such as a book's author in a large library, the form, the wizards, the
property sheet and table cells show a text field that searches instead. As the user types, a list below it shows the choices that have
every word typed, in any order, ignoring case and accents. Labels that start with the text come first. Down or Ctrl+Space lists
the choices without typing, Enter picks one, and Escape closes the list. Leaving the field empty picks none, if the
feature allows that; leaving it with text that isn't one choice's label puts the value back.

The browser does the same in its forms, wizards, table cells and dialogs for an operation's arguments.

`ChoiceText` gives a text field of your own the same search, and `ChoiceSearch`, which needs no user interface, finds the choices. The browser has a `ChoiceSearch` too.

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

A text editor (`text` or `multiLine`) can also complete what is typed, on Ctrl+Space and after
`.`, `{`, `$`, `<`, `^` or `=`. `withAssist` takes a `TextAssist`, which is given the object, the text
and the caret, and returns the whole text for each completion. `ExpressionAssist` has those of
Vernacular's own [paths, conditions and templates](workbench.md#the-editor):

```java
editors.feature(ReportPackage.Literals.REPORT__SORT_BY, ValueEditor.text().withAssist(
        (report, text, caret) -> ExpressionAssist.path(List.of(LibraryPackage.Literals.BOOK),
                feature -> !feature.isMany(), text, caret)));
```

Give them to the document, once, and its forms, tables, property sheet, new-object wizards, operation
dialogs, conflicts and history all use them, for every model it opens:

```java
document.setValueEditors(editors);
```

Set them before any part shows the document. A generated application does it with
`<Model>Customization.createValueEditors()`. `ValueEditors.of(editingDomain)` finds the document's
editors, which a table or form of your own already does by itself. A single view can still differ:
give its table others with `setValueEditors`, or override `FormView.getValueEditors()`.

A custom editor is a `CellEditorFactory` in the property sheet and tables; forms and wizards edit its
value as text. For a text that is easier to make in a dialog of its own, give a `TextComposer` instead: forms and
wizards show **...** beside the field, which opens it, and the property sheet and tables edit the text:

```java
editors.feature(ReportPackage.Literals.REPORT__QUERY, ValueEditor.custom(
        (TextComposer) (shell, edited, text) -> QueryDialog.open(shell, text)));
```

It returns the new text, or `null` if the user cancelled. `withAssist` completes the text here too.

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

## Editing a list of values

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

A **mixed list**, a [feature map](grouping.md#feature-maps) that a form names, is edited in the same dialog, with the values of all
its lists in their one order and the choices of every list. A value that fits several lists asks which one it goes in, and is shown
with its list's name, as in "Emma (Extras)". Each list's own bounds hold, and if one list can't be changed, neither can the order.
In code, `Field.isMixed()` tells such a field, `getLists()` gives its lists and `getValues()` the map's entries.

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

## With validation

Build `EditorValidation` on an editing domain whose adapter factory is the
`PresentationAdapterFactory`. Problem overlays then appear on group and partition nodes too,
each showing the worst problem below it, and problem messages use the presentation's labels.

The problem overlay is a decorator too: it is drawn in the bottom left corner with priority
100, so a declared decorator with a higher priority there wins.
`ValidationDecoratorAdapterFactory.setOverlayCorner(corner, priority)` moves it.

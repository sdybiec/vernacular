# Customization (design draft)

This note describes how applications customize what Vernacular shows and does: names, labels,
icons, tooltips, the navigator's tree, context menus, undo labels, table columns, drag and
drop, copy and paste, value editors and data types, the provisioning of new objects, saving,
find, import and export, preferences, and forms for existing objects. It is a draft for discussion: nothing in it is built yet, and the names are
placeholders. The [roadmap](roadmap.md)'s stages 7 to 13 plan the work, stage 11
covers the related behavior of the model itself; stage 15 lays out existing objects.

## Why

Vernacular reads presentation from Ecore annotations instead of generating code, so a change
to a label or a grouping needs no regeneration and works with dynamic models. Real
applications also need behavior that annotations can't express:

- **Labels and icons** that depend on the state of children or parents, not only on the
  features they show, and labels that only code can compute.
- **Icon decorators** that come and go with model state, including the state of children and
  parents, in a chosen corner of the icon.
- **Context menus** whose visibility, enablement, handling of several selected objects, and
  effects are decided in code.
- **Table columns** whose values are computed in code, not stored in a feature.
- **Drag and drop, copy and paste** that decide what may be dropped or pasted where, and what
  a copy contains.
- **Initialization wizards** whose pages and logic go well beyond a field per feature, and
  that create or change related objects to keep the model consistent.
- **Field editors** that behave the same in the property sheet, tables and wizards, and
  **custom data types** that are stored, shown, checked and edited properly.
- **Names** in the user's terms and language, not identifiers, for classes, features and
  enumeration values.
- **The navigator's tree**, sorted, filtered, and with some objects hidden.
- **Tooltips** computed from the object.
- **Undo labels** that say what a change did.
- **Saving** that stamps values or refuses to save.
- **Find**, by text or by condition.
- **Import, export and reports.**
- **Preferences** that affect presentation and behavior.

With the old framework, much of this lived in generated classes edited by hand, including
overrides in generated item providers, and the notification gatherer told the user interface
when to refresh.

## Principle: code first, declarations as shortcuts

Every customization point has a code form, and the code form can do everything. A declaration,
in an annotation or a Vernacular model file (below), is a shortcut for the common cases, and is
read into the same code form. Where both are given, code wins, as it already does for
presentation.

This keeps one model of each feature: tests, generated code and annotations all go through
it, and no behavior is only reachable one way.

## Where metadata lives

Vernacular's metadata has three possible homes: the GenModel, as the old framework used;
annotations in the Ecore model, as Vernacular uses today; and separate files. Each
suits a different kind of metadata, so it is split by what it describes.

| Home | Holds | Why there |
|---|---|---|
| Ecore annotations | **Domain semantics**: validation rules (source `http://www.humanfactor.com/vernacular/validation`); `onDelete` integrity, `dependsOn` for derived features and feature categories (source `http://www.humanfactor.com/vernacular/model`) | Facts about the model that any application over it wants. They move with their elements when the model is refactored, and are versioned with it |
| A Vernacular model file, in the application's bundle | **Presentation and interaction**: display names and their translations, labels, tooltips, icons and decorators, navigator tabs, grouping, partitioning, order and filters, table columns, object actions, wizards and layouts, preferences | Works for dynamic models and for models you don't own; several applications can present one model differently; presentation changes without a new model version; nested structures are natural in a model and awkward in annotation strings |
| GenModel annotations | **Generator settings** only: the application generator's `rootClass`, `name`, `itemProviders` and the like | Only generated models have a GenModel, so nothing a dynamic model needs can depend on it |

**Precedence:** code wins over the Vernacular model file, which wins over annotations.

**The Vernacular model file:**

- It is an EMF model itself, so it can be edited with Vernacular.
- It states its package once and refers to classes, features and paths by name within it
  (`Writer`, `Writer/name`, `books.loans.due`), not by full URI. Cambium puts the version in
  each nsURI (`.../library/2.0.0`), so full URIs would break on every new version even
  without renames.
- Every reference is checked when the file loads, and every mistake is listed at once, as
  `ModelRules` does for validation annotations today.
- It is not versioned with the model: it describes the current version only.

**Finding it:**

- **Code names the files.** An application loads its files explicitly, as it already wires
  presentation and model versions, for example `Presentation.load(baseUri, ownUri)`. The
  application generator writes that call into the generated model class. Plain Java tests load
  files the same way, without OSGi.
- **The file belongs to the application**, in its bundle (for example `model/library.vernacular`)
  or in the generated `.app` plug-in, not beside the domain model's `.ecore`. Presentation is
  the application's choice, several applications can present one model differently, models
  you don't own need no change, and the file doesn't have to pick a model version's folder.
- **Each file states the package it describes, and the model version it was last checked
  against.** Loading checks the package, so a file written for another model fails with a
  clear message.
- **Several files combine in the order given**, and a later file wins per setting, so an
  application can add to a shared base file. Two settings for the same thing within one file
  are an error.
- **A naming convention is only a tooling default**: where a new file is created, such as
  `<package>.vernacular`. Nothing looks files up by name at run time.
- **No extension point for now.** It would add discovery that a single-application product
  doesn't need, and wouldn't work in plain Java tests. If separately installed bundles ever
  need to contribute presentation, an extension point can be added on top of the same loading
  code.

**Presentation annotations stay supported** as shortcuts, under the source
`http://www.humanfactor.com/vernacular/presentation`, so existing models keep working; they are not
deprecated. The Vernacular model file is the documented home for anything beyond a simple
label, grouping or column list. In the sections below, "an annotation" for presentation means
either.

**Moving existing annotations:**

- **Domain semantics get their own source.** Today `onDelete` (read by `DeletionRules`) and
  `dependsOn` (read by `DerivedFeatures`) sit under the presentation source. They move to
  `http://www.humanfactor.com/vernacular/model`, with the new `category` key. Vernacular still reads them
  from the presentation source, with a warning pointing at the new one, so existing models
  don't break.
- **A move tool, in the IDE and in code.** "Move Presentation to Vernacular Model File" on an
  `.ecore`, with the same operation as a headless API:
  - it writes the presentation keys (`label`, `group`, `partition`, `groupReferences`,
    `navigator`, `columns`, `treeColumns`, `wizard`, `editor`) into a new or existing
    `.vernacular` file in a bundle you choose;
  - it moves `onDelete` and `dependsOn` to the domain source;
  - it removes the moved keys from the current version's `.ecore` only, and leaves older
    version files alone, since only the current version's presentation is read;
  - where the file already sets something the `.ecore` also sets, the file's setting is kept,
    as it would win anyway, and the tool lists the annotations it dropped;
  - it runs headless, so it is tested without a workbench, and the result is an ordinary change
    to review.
- **Librarian moves** to show the documented home: its presentation goes into a `.vernacular`
  file in its bundle, and its `onDelete` moves to the domain source. The README still shows
  annotations as shortcuts.

**Renames.** Annotations move with the element they annotate; a separate file refers by name,
so a renamed class or feature breaks it. Renames happen two ways, handled differently:

- **A new model version.** Loading against a newer version than the file records is allowed
  when every name still resolves, with a warning that the file is out of date. To catch up, an
  **Update to Current Model Version** command maps every name through the model's Cambium
  migrators, version by version, and records the new version.
  - It uses the same mapping the data migration uses, so the file follows exactly what happens
    to the data. Cambium's `NameMatchingVersionCopier` maps each class and feature through its
    declared renames (`declareClassRename`, `declareFeatureRename`, which
    `ModelEvolution.renaming(...)` uses) and its code hooks (`mapToDifferentEClass`,
    `mapToDifferentFeature`). Cambium 2.1 exposes that mapping (`resolveTargetEClass`,
    `resolveTargetFeature`).
  - The migrators are the application's code, which the IDE can't run, so the command is a
    headless API, `ModelEvolution.updateFile`, run from a test or a small `main`, not an IDE
    command. Check's "out of date" warning names it.
  - A class's or a feature's own entry maps exactly. Inside templates, conditions, action
    values and paths, a feature name maps when every feature of that name maps to the same new
    name; otherwise it is listed.
  - Names it can't map, such as those behind a migrator that isn't a copier, are listed for
    you to fix.
  - The result is an ordinary change to the file, reviewed before it is committed.
  - Renames are never applied silently at load time: the file on disk would then say something
    different from what the application does.
- **A rename during development**, in the current `.ecore`, with no new version. In the IDE,
  the tools feature checks `.vernacular` files against the workspace's `.ecore` files as they
  change, with problem markers and the closest existing name as a suggestion. At run time,
  loading is the backstop: every broken name is an error, all listed at once, each with a
  suggestion.

## Dependencies

Labels, decorators, derived features and enablement all need to know when to recompute. Today
Vernacular tracks this twice: label templates follow the feature paths they show, and
`DerivedFeatureNotifier` follows `dependsOn` paths. Neither can reach an object's container.

**Design:** one dependency engine, used by all of them.

- A dependency is a path from an object: features, references followed one or more times with
  `*`, and `^`, a step to the object's container (`^.status`, `^*.name`).
- `^` is checked against every class that can contain the object, worked out from the model's
  containment references. If those classes don't all have the next feature, the path names
  the class it means, as in `^(Library).name`; that step is then followed only when the
  container is a `Library`. Where the model declares the container reference as an opposite,
  such as `Book.library`, its name works as an ordinary step.
- Code that computes a value declares the paths it reads. The engine watches every object on
  those paths, follows the paths again when they change, and tells its client which objects
  to recompute.
- Declared paths are required for code. A dynamic `EObject` has no hook that reports which
  values a function reads, so dependencies can't be discovered by running the function.
- Paths are checked against the model when they are declared, so a typo fails with a message
  naming the feature, as `dependsOn` does today.
- Notifications are batched per command, so one undoable change refreshes each label once.
- An object with no container doesn't say when it gets one, unless the model declares the
  container reference. Paths that end at such an object are followed again at the end of the
  batch that puts it in a container, such as when a deletion is undone.
- A test helper, `RefreshCheck`, finds paths that code reads but didn't declare: it changes a
  sample model, and reports what changed without a refresh.
- A **preference** can be watched like a feature, so changing one refreshes whatever depends
  on it (see Preferences).

`dependsOn` and label templates become clients of the engine and keep their syntax.

## Names and localization

Today a dynamic model shows its identifiers, humanized by `Presentation.humanize(...)`: class
names in wizards, feature names on fields and group nodes. Enumeration values show their raw
literals. A generated model gets names from its `plugin.properties`, which can be translated;
a dynamic model can't.

**Design:**

- The Vernacular model file gives display names to classes (singular and plural, such as
  "Book" and "Books"), features and enumeration values, and a description for each, used as
  help text in wizards and the property sheet.
- Any name or description can be a `%key`, looked up in a properties file next to the model
  file and translated by locale, as `plugin.properties` is.
- A name comes from the file first, then from a generated item provider's strings, then from
  the humanized identifier as today.
- Group nodes use the plural, wizards and the New Child menu the singular, and undo labels
  both.

## Labels

- A **template**, as today, from the `label` annotation or `Presentation.label(eClass, template)`.
  Its dependencies are the paths it shows.
- A **function** in code, with the paths it depends on:

  ```java
  presentation.label(BOOK, book -> loanText(book), "loans.returned, ^.name");
  ```

- Styled labels, with fonts and colors, could use the same two forms, returning styled text.

Labels are recomputed only for objects the engine reports, and only once per command.

## Tooltips

Tree items and table cells have no hover text today.

**Design:** a tooltip is a template or a function with its dependencies, as a label is, for a
class; a table column can have its own, for its cells. With neither, there is no tooltip.

## Icons and decorators

An object's icon is its base image plus decorators.

- **Base image**: from the item provider, an annotation naming an image, or a function in code
  with dependencies, as for labels.
- **Decorator**: a condition, an image, a corner and dependencies.
  - The condition is a function of the object in code, or an annotation for conditions that
    need no logic: a boolean feature is true, a feature has a value, a list is empty, or an
    enumeration has a given literal. Each of these can also be checked across children by a
    path, such as "any book is overdue". Anything else is written in code.
  - The corner is top-left, top-right, bottom-left or bottom-right, set per decorator and
    changeable by the application.
  - Each corner shows one image. When several decorators apply to the same corner, the one
    with the highest priority wins.
  - The dependencies say which children's or parents' state the condition reads, so a
    decorator can show that any child is overdue, or that the parent is locked.
- The **validation overlay** becomes one decorator: its condition is the rolled-up problem
  severity, which already follows children.

Decorated images are cached by base image and decorators, so equal icons share one image.

## The navigator's tree

The navigator's children can be grouped and partitioned, but they always appear in model
order, and nothing can be filtered or hidden. Tables sort by their headers.

**Design,** per reference or group node:

- **Order:** by a feature or path, by label, or by a comparator in code. A sorted list can't be
  reordered by dragging, since its order comes from the sort.
- **Filters:** a condition, as decorators use, or a predicate in code. A filter can be marked
  switchable, so the user turns it on and off in the view menu.
- **Hidden classes:** objects of these classes don't appear in the tree.

Filters and hidden classes change only what the tree shows. Counts such as `{books#}` and the
deletion plan still see the whole model.

## Context menus

`MenuContribution` already passes the whole selection to code, which returns actions. That
covers hiding, disabling, and treating one object differently from several, but every
contribution repeats the same checks.

**Design:** an object action, declared once:

| Part | Meaning |
|---|---|
| Applies to | A class and its subclasses, or a predicate for "similar" objects that share no class |
| Selection | One object, several, or both |
| Visible | When it appears, given the selection |
| Enabled | When it can run, given the selection; disabled actions can explain why |
| Effect | An EMF command for one object and, where different, for several; run as one undoable command |
| Placement | Menu group, submenu and order |

Annotations can declare the simple cases. Model operations (stage 11) become one kind of object
action. `MenuContribution` stays for items that aren't object actions.

An object action has two layers:

- **Headless**, in `com.humanfactor.emf.vernacular.edit`: everything in the table above, with the effect as an
  EMF command. It is tested without a workbench.
- **User interface**: shown as a JFace action in context menus, and optionally registered as an
  Eclipse command with a handler, so it can have a key binding and appear in the main menu and
  toolbar. Key bindings only reach actions through commands.

## Undo labels

The Undo and Redo menus show EMF's generic command names, such as "Undo Set".

**Design:**

- Object actions and editing policies label their commands with a template, such as
  "Check Out {title}".
- Vernacular's editing domain names EMF's own commands from display names and labels: "Change
  Pages of Dune", "Add Book to Library", "Delete Frank Herbert".

As built: the domain renames the commands it creates rather than wrapping them, so code that
looks for EMF's command classes, such as cut and paste, sees them as before. An editing
policy's command keeps the label its code gives it.

## Table columns

Today a column shows a feature of the rows or the rows' labels, chosen by a `columns`
annotation or in code. A value computed in code, such as a writer's number of overdue books,
needs a derived feature in the model first.

**Design:** a computed column, in code:

```java
Column.computed("overdue", "Overdue", writer -> overdueCount(writer), "books.loans.due");
```

- **Value:** a function of the row, with the paths it depends on, so cells refresh through the
  dependency engine as labels do.
- **Text and image:** the value's text by default, or functions for both; decorators apply as
  they do to icons.
- **Sorting:** by the value where it is comparable, otherwise by its text, with ties broken by
  the columns sorted before, as today.
- **Editing:** read-only by default. A column can take an edit function that turns a new value
  into an EMF command, and the cell editor it uses, so the edit is one undoable change.
- **Saving:** computed columns have ids like any other, so widths, order and sorting are saved.
- **Annotations:** `columns` keeps naming features, and gains paths such as `author.name`.
  Anything that needs logic is a computed column in code.

## Drag and drop, copy and paste

Generated item providers customize these by overriding `createDragAndDropCommand`,
`createCopyCommand` and `createInitializeCopyCommand`. A dynamic model uses EMF's reflective
item providers, which have nothing to override, so today it gets EMF's default behavior.

`VernacularEditingDomain` already intercepts `createCommand` for Delete, and every drop, copy
and paste command passes through it, so the domain consults the policies before the item
providers. (An earlier draft put this in the item provider decorator; the domain sees the
same commands and also covers group and partition nodes, which are their own item providers.)

**Design:** editing policies, per class, headless, in `com.humanfactor.emf.vernacular.edit`, found through
subclasses as object actions are:

| Policy | Decides |
|---|---|
| Drop | Whether a drop is allowed, which operation it is (move, copy or link), and the command it runs |
| Copy | What a copy contains (contents, cross-references), and how the copy is set up, such as new identifiers or cleared fields |
| Paste | Where objects can be pasted, and changes made to them on the way in |

Each policy's result is an EMF command, so a drop or a paste is one undoable change. A
generated item provider's own overrides keep working underneath; a policy registered in code
wins, as presentation does.

## Value editors and data types

Before stage 12, Vernacular had two separate editor systems:

- The property sheet and table cells used `PropertyEditors`, which picked a JFace `CellEditor`
  by feature, by an `editor` annotation, or by Java type, and otherwise used EMF's editors from
  the item property descriptor (`EDataTypeCellEditor`, combo boxes, `FeatureValuesDialog` for
  lists).
- The initialization wizard's `InitializationForm` had three kinds of field (`TEXT`, `BOOLEAN`,
  `CHOICE`), shown as plain SWT controls. It converted values with `EcoreUtil.createFromString`
  and `convertToString`, as EMF's cell editors do.

So an editor customized for the property sheet, such as the color editor, suggestions or the
list dialog, never reaches the wizard, and one feature can be edited differently in two places.

### Reusing EMF's cell editors

What EMF's cell editors do with values fits forms; their widgets don't.

- **Reused:** conversion through the `EFactory`, and choices from the item property
  descriptor. Both work without a user interface.
- **Not reused as form widgets:**
  - A cell editor is activated for one edit and committed on Enter or focus loss, and Escape
    cancels it. A form has every field live at once, committed together on Finish, and a
    wizard edits an object that is thrown away on Cancel.
  - Cell editors build controls for a viewer cell, without layout data. Dialog-based ones,
    such as `ExtendedDialogCellEditor` and Vernacular's list editor, show a label and a button
    laid out for a table row.
  - An `ICellEditorValidator` gives one message, which the property sheet shows in the status
    line. A form needs a marker beside each field, messages as the user types, and page
    completion.
  - `PropertyEditors` matches types by Java class. That misses dynamic data types with no
    instance class, and couldn't tell apart two data types on the same class, such as an ISBN
    and a name.

**Design:** a value editor, headless, with two renderings.

- A **value editor** holds conversion, validation, choices or suggestions, display formatting,
  and a widget kind: text, multi-line text, check box, drop-down, spinner, date, color, or a
  dialog such as the list dialog.
- It is rendered as a **`CellEditor`** in the property sheet and tables, as today, and as a
  **form field** in wizards, layouts and, later, property pages. A dialog-based editor becomes
  a field with a button that opens the same dialog.
- **One registry** serves both, looked up by feature, then by name (from the Vernacular model
  file or an annotation), then by `EDataType`, then by Java class. Looking up by `EDataType`
  works for dynamic types and tells apart types that share a Java class.
- The layout model's widget hints choose among the kinds.

**Built** (stage 12): `ValueEditor`, `ValueEditors`, `EditedValue`, `DisplayFormat` and
`Facets` in `com.humanfactor.emf.vernacular.edit.value`; `ValueCellEditors` and `ValueFields` render them. The
widget kinds are text, multi-line text, text with suggestions, check box, drop-down, color, the
list dialog, and custom cell editors. Stage 15 added a date picker, a spinner and a slider
([More value editors](#more-value-editors)), and the stage 15 leftovers added calendar and spinner
cell editors in the property sheet and tables. Display formats are set
in code; formats in the Vernacular model file come with the layout model.

### Custom data types

A custom data type needs five things, which live in different places:

| Concern | Where |
|---|---|
| **Storage**, the string in the saved file | Generated models: the generated factory's `createXFromString` and `convertXToString`, edited by hand. Dynamic models: EMF's fallback, the instance class's `String` constructor or `valueOf(String)` and `toString()`; where that doesn't round-trip, a conversion delegate installed by `Behavior`, as setting delegates are |
| **Display**, what the user reads and types | A format per data type, in code or the Vernacular model file, separate from storage. Dates, numbers and money are shown and parsed by locale |
| **Validation** | EMF's facets (`ExtendedMetaData`: bounds, pattern, length), checked as the user types, and Vernacular's rules |
| **Widget** | A value editor registered for the `EDataType` |
| **Empty values** | Whether empty text means null or an empty string; primitive types can't be null |

`EFactoryImpl.createFromString` asks a data type's conversion delegate first, then handles
enumerations and XML Schema types, then falls back to the constructor or `valueOf`. So
conversion delegates are where dynamic models plug in custom types, with the same mechanism as
derived values.

Storage never depends on the locale: the stored string goes into the model file, which must
read the same on any machine. Localized text belongs to the display format.

## Provisioning new objects

Today a wizard is pages of feature fields, checked for type and required values, and New
Child creates one object with those values.

**Design:** keep the logic of provisioning separate from the wizard that shows it.

- An **initializer**, per class, in code:
  - sets initial values before the wizard opens;
  - checks the form as a whole, across fields and against the model;
  - on Finish, builds one compound command that creates the object and creates or changes
    related objects, so the model stays consistent and one undo reverses everything.
- The **wizard** shows the initializer's form. Without a `wizard` annotation, its pages
  come from the features' **categories**, as the old framework did: features of one category
  share a page, in model order, and features without a category go on a first page.
  - A generated model's GenModel categories reach Vernacular already, through the item
    provider's `IItemPropertyDescriptor.getCategory()`.
  - A dynamic model has no GenModel, so a `category` key in the domain annotation
    (`http://www.humanfactor.com/vernacular/model`) on a feature gives the same.
  - The property sheet groups by the same categories, so the two views agree.
  - A `wizard` annotation, or code, still chooses pages explicitly.
- An application can replace the whole wizard for a class, or one page, named by its title,
  with one written in SWT. Either way the replacement works on the
  same initializer, so the provisioning logic stays in one place.
  - **Built:** `WizardReplacements.of(initialization)` in `com.humanfactor.emf.vernacular.edit.ui` keeps
    `Initialization` free of SWT. `wizard(EClass, factory)` replaces the whole wizard, and
    opens even for a class without pages; `page(EClass, title, factory)` replaces one page.
    Both factories get the `InitializationForm`, so the class's initializer still checks it
    and creates the object on Finish, and subclasses use their superclasses' replacements.
    A replaced page is skipped while its page's condition doesn't hold, and Finish waits for
    it to say it is complete.
- The initializer has no user interface, so it is tested without a workbench, as
  `InitializationForm` is today.

**Built** (stage 12): `Initializer` in `com.humanfactor.emf.vernacular.edit.init`, registered per class with
`Initialization.initializer` and inherited by subclasses. Initial values stay on `Behavior`;
the initializer's `prepare` runs after them. `check` returns problems beside fields or for the
form, and `relate` returns the command for related objects, which `CreationCommand` runs after
the command that adds the object, inside the same undo. Building the related command once the
object is in the model, instead of before, lets it use the object's container and siblings.
New Child and New Sibling use the initializer with or without wizard pages.

Category pages are also built: `Initialization.getPages(object, adapterFactory)` falls back to
`byCategory` for a class without pages of its own, but only when one of its features has a
category, so classes without categories are still created without a wizard. Categories are read
through the adapter factory's item property descriptors, which is how a GenModel's categories
reach a generated model, and then from the domain `category` key.

### Declarative layout

Field pages give each field a row. Richer layouts (sections, columns, field groups, a choice of
widget) are cheaper to declare than to code.

**Design:** a small layout model of Vernacular's own, as an Ecore model, so a layout can be
edited with Vernacular itself. Layouts are kept in the Vernacular model file, with the rest of
the presentation.

- A **layout** is for a class, and inherited by subclasses unless they have their own.
- It holds **pages**; a page holds **sections**; a section lays out **fields** in one or more
  columns, in the order given.
- A **field** names a feature, or a path such as `author.name`, and can give a widget hint, which
  picks a value editor's kind (text, multi-line text, check box, drop-down, list, color), a
  label and help text.
- A page, section or field can be shown or enabled only when a **condition** holds: the same
  conditions decorators use in annotations, or a function in code.
- The same layout can serve the wizard and, later, existing objects ([Forms for existing
  objects](#forms-for-existing-objects)).
- What a layout can't express stays in code: a replacement page, or the initializer's logic.
  The model stays small on purpose, so it doesn't become another EMF Forms to maintain.

Without a layout, a wizard has one page per category, as above.

**Built:** the layout is a class's `wizard` pages in the Vernacular model file, so it needs no
element of its own and is inherited as pages already were.

- A page lists features one per row, as before, then its **sections**. A section has a title,
  a number of columns and its **fields**.
- A field names a feature, or a path whose value is shown read-only. It can give a `widget`
  (the name of a registered value editor, such as `multiLine`), a `label` and `help`.
- Pages, sections and fields have a `condition` for when they are shown, and fields an
  `enabledWhen`, both in decorator conditions. In code, `Initialization.wizard(EClass,
  List<Page>)` takes the same layout, where any `Predicate<EObject>` serves as a condition.
- Conditions are checked against the new object as the user fills it in. A page that isn't
  shown is skipped by Next and Back, and what is hidden doesn't keep the form from completing.
  A hidden field keeps any value the user gave it.
- The file checker reports pages with nothing on them, sections without fields or columns,
  features that can't be filled in, bad paths and conditions, and missing translations.
- The property sheet doesn't use layouts; stage 15 lays out existing objects in a Form view.

Other options were considered:

| Option | Why not |
|---|---|
| EMF Forms | The newest release announcement found is 1.25.0, with Eclipse 2020-09, and the project says it will leave the Eclipse release train |
| EEF (Extended Editing Framework) | Brings Sirius-style descriptions and the AQL expression language, is built around the Properties view more than wizards, and no recent release of its own was found. Used by Sirius and by Papyrus 7.0 (Eclipse 2025-06), so worth a look if the Properties view should be described declaratively later |
| Code only (Eclipse Forms toolkit, JFace data binding) | Not declarative; it remains how replacement pages are written |

An application can still use EMF Forms for a replacement page if it accepts that dependency.

## Forms for existing objects

A wizard lays out a new object; the property sheet shows an existing one as a flat, sorted list
of features. Applications with many features per object want the existing object laid out the
same way: grouped in pages and sections, with fields shown and enabled by conditions.

**Design:** a **Form view**, beside the property sheet, that follows the selection and lays out
the selected object as its layout says.

- **Pages are tabs**, each with its features one per row and then its sections. Sections keep
  their titles and columns, and fields their widgets, labels and help, as in wizards.
- **Each field changes the model at once**, through one command, so Undo takes it back and the
  document's dirty state follows. A field whose value changes elsewhere, by another view, Undo
  or a reaction, shows the new value. A field that doesn't convert or breaks a facet changes
  nothing and says why, as in the wizard.
- **Conditions are checked again** after each change: pages, sections and fields are shown or
  hidden, and fields enabled or disabled, as the object changes. A feature that conditional
  editing makes read-only (stage 11) is disabled whatever its layout says.
- **Problems.** A field shows the validation problems of its feature with a marker, as the
  property sheet does.
- **Path fields**, such as `author.name`, show their value and can't be edited, as in wizards.
- **The same value editors** as wizards and the property sheet, so a widget declared once
  serves all three.
- **Headless first.** What the form shows, its conditions and its binding to the model live
  in `com.humanfactor.emf.vernacular.edit`, tested without a workbench; the view in `com.humanfactor.emf.vernacular.app.ui`
  only renders it. Applications without the view can show the form in a view or editor of their
  own.

**Built** (stage 15): `ObjectForm` in `com.humanfactor.emf.vernacular.edit.init` wraps the wizard's
`InitializationForm` with the object as its own parent: its fields set values through a
`SetCommand` on the domain's stack instead of directly, are disabled while the resource is
read-only, and are refreshed by an adapter on the object and a command stack listener.
`Initialization.getFormPages` gives the wizard's pages, or one page of every feature a user
fills in. Problems come from a function the view supplies, so the headless form doesn't depend
on validation.

**Built** (stage 15): `FormView` in `com.humanfactor.emf.vernacular.app.ui` follows the selection as the
Contents and References views do, and shows the selected object's `ObjectForm` through
`ObjectFormControl` in `com.humanfactor.emf.vernacular.edit.ui`: one tab per page shown, each scrolling. The
wizard and the form lay out a page with the same `FormPageControl`. Value fields in a form
hand typed text to the model when the user presses Enter or leaves the field (`Commit.ON_LEAVE`),
so typing doesn't make a command per keystroke, and refresh from the model unless the user is
typing in them. Problems come from the document's validation, as in the property sheet.

**Which layout.** By default, a class's form uses its wizard layout, so one layout serves
both. A class can declare a separate **form layout** when the two should differ, for example
when its wizard asks for only a few features: a `form` element beside `wizard` in the Vernacular
model file, the same key among the presentation annotations, or `Initialization.form(EClass,
List<Page>)` in code. It is inherited by subclasses as the wizard layout is, and checked by the
file checker. Without either, the form has one page per category, as wizards do.

**Built** (stage 15): `form` in the Vernacular model file is a list of the same pages as
`wizard`, checked by the file checker with messages that name the form; the `form` annotation
key and `Initialization.form(EClass, ...)` take the wizard's syntax and layouts. The move tool
moves the `form` key into the file. `Initialization.getFormPages` walks from the object's class
up through its superclasses and takes the first class's own form layout or wizard pages, so a
subclass's own wizard comes before a superclass's form.

**Not chosen:**

| Option | Why not |
|---|---|
| Eclipse's tabbed Properties view | The standard look, in the Properties view itself, but its tabs and sections are declared per contributor in `plugin.xml`, and a layout that varies by class and condition needs a tab descriptor provider and section classes of its own. A Form view needs neither, and the property sheet stays for the features a layout leaves out |
| A form inside the document editor | Ties the form to one editor; a view serves the navigator, tables and editors alike, and an application can still embed the headless form in its editor |
| Always the same layout as the wizard | A wizard often asks for less than the form should show |
| Always a separate layout | Most classes would declare the same layout twice |

### More value editors

Stage 12 left out a spinner and a date picker, because neither SWT control can show an empty
value. Applications also need choosers, check lists and masked text.

- **Date:** the text field, as today, with a button beside it that opens a pop-up calendar.
  Empty text is no value, and dates typed in the locale still work.
- **Spinner:** only for a number that always has a value, a primitive or a required feature,
  within its facet bounds. An optional number keeps the text field, which can be empty.
- **Slider or scale:** for a bounded number, such as a rating or a percentage, with the same
  rule as the spinner.
- **File or folder chooser:** text with a Browse button, for a path or a URI, with a choice of
  file or folder and the file name patterns to offer.
- **Checklist:** check boxes for a many-valued enumeration or reference with a short list of
  choices, instead of the list dialog.
- **Password:** masked text, for a value that shouldn't be shown.

Each is a widget kind of `ValueEditor`, named for the Vernacular model file and annotations
(`date`, `spinner`, `slider`, `file`, `folder`, `checklist`, `password`), and rendered as a
form field in wizards and the Form view, and as a cell editor in the property sheet and tables
where one fits. A dialog-based editor in a table cell opens the same dialog.

**Built (dates and numbers).** `ValueEditor.date()`, `spinner()` and `slider()`, named `date`,
`spinner` and `slider`; a `LocalDate`, `LocalDateTime` or `Date` gets the date editor by
default. `EditedValue.getWidget()` decides what is shown: a spinner or slider on a value that
isn't a whole number, or that can be empty, is text, and a slider without both bounds is a
spinner. `Facets.range(type)` gives a whole-number type's range narrowed by its facets. In the
property sheet and tables the three were at first typed in the display format; the [stage 15
leftovers](#stage-15-leftovers) added a cell calendar and a cell spinner.

**Built (choosers, checklists and passwords).** `ValueEditor.file(patterns...)`, `folder()`,
`checklist()` and `password()`, named `file`, `folder`, `checklist` and `password`. A chooser
stores a string path or a file URI and starts at the current path; patterns are offered in code
only. A checklist shows the same choices as a drop-down, without "none". A password is masked
in fields and cells, and shown as dots in property sheet and table labels; label templates and
Find still see its text.

**Not chosen:**

| Option | Why not |
|---|---|
| A "no value" check box beside every spinner and date picker | Doubles the controls for the common case; a text field already shows an empty value |
| Spinner and date picker for required values only, with no calendar for optional dates | Optional dates are the common case in real models |

## Saving

`DocumentListener` reports that a document was opened, saved, closing, closed or became dirty,
but nothing can act before a save.

**Design:** a save participant, registered with the document, runs before each save. It can:

- refuse the save with a message, or warn and let the user decide;
- make changes, such as stamping who changed the model and when, as one command executed just
  before the save, so the saved document is clean;
- refuse to save while there are validation errors, as an option.

**Built** (stage 13): `SaveParticipant` and `SaveCheck` in `com.humanfactor.emf.vernacular.app`, registered with
`ModelDocument.addSaveParticipant`. Checks run first, then the save confirmer for warnings, then
the participants' changes as one command through `ModelAccess`. `setRefuseSaveWithErrors` adds
the validation option, and `Interaction.confirmSave` asks the user in the application.

## Find

**Design:** a headless search over a document or a selected subtree, by text in labels and
attributes, or by a condition, as decorators use. Results are listed in a Find view or dialog,
and opening one reveals it in the navigator. Applications can add search providers in code.

**Built** (stage 13): `Finder`, `FindQuery`, `FindResult`, `FindMatch` and `SearchProvider` in
`com.humanfactor.emf.vernacular.edit.find`, with a `Finder` on each `ModelDocument`. Edit > Find opens
`FindDialog` through `Interaction.askFind`, and `FindView` lists the matches.

## Import, export and reports

**Design:**

- `Importer` and `Exporter` interfaces, in code, registered by the application. Vernacular
  provides File > Import and File > Export and the wizard around them.
- An import is one undoable command, so it can be undone whole.
- A report is an exporter, for example to HTML or PDF, written by the application. Vernacular
  doesn't bundle a reporting engine.

**Built** (stage 13): `Importer` and `Exporter` in `com.humanfactor.emf.vernacular.app`, registered with
`ModelDocument.addImporter` and `addExporter`; `importFrom` runs an import as one command
through `ModelAccess`. File > Import and Export open `TransferWizard` through
`Interaction.askImport` and `askExport`, and appear only when there is something to list.

## Preferences

**Design:**

- Typed settings (name, type, default, category) are declared in the Vernacular model file,
  and Vernacular builds the preference page from them. Code can add its own pages.
- Conditions, labels and behavior can read a preference, and the dependency engine watches it,
  so changing one refreshes everything that depends on it.

**Built** (stage 13): `Preference`, `PreferenceType` and `Preferences` in
`com.humanfactor.emf.vernacular.edit.preference`, declared by `preferences` entries in the Vernacular model
file or from code. Conditions read them with `$name`, `not $name` and `$name = value`, now with
`and` and `or`; label templates with `{$name}`. A change refreshes every label, icon and tree in
`PresentationAdapterFactory`. `PreferencePages` in `com.humanfactor.emf.vernacular.app.ui` builds a page per
category, keeps values in the workbench's instance preferences, and Window > Preferences
appears when any are declared.

## Transactions (optional)

Real applications have used EMF Transaction mainly for one thing: the notifications of one
command arrive as one batch, so views refresh once per change. Other applications need more of
it: a diagram over the same model (Sirius and GMF require a transactional editing domain),
background jobs that read or change the model, or validation that rolls back a bad change.

Vernacular can't use EMF Transaction today, even through Bindery's editing domain factory:

- A transactional editing domain needs a `TransactionalCommandStack`, but Bindery creates the
  stack itself and passes the factory an `EDocumentCommandStack`, which tracks whether a save
  is needed. For a partitioned model it is the XMI engine's own `PartitionedCommandStack`. One
  stack can't be both.
- Vernacular adds its deletion rules by subclassing the editing domain
  (`VernacularEditingDomain`), and a transactional domain has its own superclass.

**Built** (stage 14): Bindery's editing domain factory can now supply the command stack
(`createCommandStack(EDocumentStackOperation)`, SPI-06). A stack built on another EMF stack
gets Bindery's save tracking and execution listeners from `EDocumentStackSupport`, and runs
each execute, undo and redo inside the `EDocumentStackOperation` Bindery passes it, which for
a partitioned model is the partition operation. `PartitionedCommandStack` is gone. So the first
obstacle above is removed; the second is removed by moving the deletion rules into a command
factory.

**Design:** batching in Vernacular itself, and transactions in an optional bundle.

- **Batching without transactions.** The dependency engine receives changes in batches, one
  per command executed on the stack, whether or not transactions are used. So the benefit
  applications have relied on doesn't need EMF Transaction. A change made outside a command
  is a batch of its own.
- **One way to read and write.** Vernacular's own code changes the model only through a small
  model access interface: run a command, run a change without undo (loading, Cambium
  upgrades), and read. Without transactions it executes commands on the stack as today; with
  them it opens the matching transaction. The old framework's transactional command runners
  are the precedent.
- **An optional bundle, `com.humanfactor.emf.vernacular.transaction`,** supplies a transactional editing
  domain and that interface's transactional form. Only this bundle depends on EMF
  Transaction.
  - EMF Transaction requires EMF Validation, so the bundle brings in both. Eclipse 2025-09,
    which Vernacular targets, ships EMF Transaction 1.10.0 (feature 1.14.1), EMF Validation
    1.9.0 and EMF Workspace 1.6.0, so no other update site is needed. These are 2024 builds
    that each release carries forward unchanged: they work with current Eclipse, but fixes
    come slowly.
  - Batches come from a post-commit listener, so they hold exactly what the transaction
    committed.
  - Reactions (stage 11) run as triggers before commit and join the transaction. The user sees
    the same undo either way: one step for a change and its reactions. With transactions
    there are no changes outside commands to react to.
  - Validation on commit is off by default, and Vernacular's validation runs after each
    commit and reports problems, as without transactions. The old framework turned rollback
    off for the same reason: a rule broken in the middle of the user's work threw the change
    away. An application can still turn it on, to roll back a change that breaks an error-level
    rule.
  - Background jobs read and write through the same interface, in transactions.
  - **Workbench undo** is an option, off by default. With it, the bundle creates its domain
    through EMF Workspace, so commands also go into the Eclipse operation history: a history
    shared with non-EMF operations, and what GMF diagrams require. The old framework always
    worked this way.
    - One undo context per document, not EMF Workspace's default of one per resource: Undo
      in any view of a document undoes that document's last change, as without transactions,
      and a partitioned document's resources share it. A change that touches two documents
      belongs to both contexts.
    - Vernacular's Undo and Redo come from the document rather than being built from EMF's
      actions directly, so they use the workbench's undo handlers with the document's
      context when the option is on.
    - Commands still run through a `CommandStack`, so Bindery's save tracking works once it
      uses a stack listener (below).
- **What it needs first:**
  - Bindery lets the factory supply a command stack that is both transactional and an
    `EDocumentCommandStack`, or engines track saves with a stack listener rather than a stack
    of their own. Partitioned models need the same.
  - The deletion rules move out of the editing domain subclass, into a command factory both
    kinds of domain use.
    **Built** (stage 14): `VernacularCommands` makes safe deletion, the editing policies'
    commands, group and partition nodes as their values, and undo labels for any domain that
    implements `VernacularDomain`; `VernacularEditingDomain` is one such domain.
- **User interface rules.** No code holds a transaction on the user interface thread while
  waiting for a job that needs that thread. Where a job must touch the user interface during a
  transaction, it uses EMF Transaction's privileged runnables.
- **Tests** run with both kinds of editing domain.

**Built** (stage 14): `com.humanfactor.emf.vernacular.transaction`, in its own optional feature.
`TransactionalDomains`, set with `ModelDocument.setDomains`, makes each model's
`TransactionalVernacularDomain` on a `DocumentCommandStack` (EMF Transaction's stack with
Bindery's save tracking and execution listeners), a `TransactionalAccess`, and reactions as
triggers. Where the build differs from the design above:

- **Batches** open and close inside each command's transaction rather than coming from a
  post-commit listener: a derived feature's notification is a change notification, which EMF
  Transaction refuses outside a write transaction. Reactions, as triggers, run as the
  transaction commits, after the command's batch, so their changes update on their own.
- **Bindery's own changes.** Bindery's engines change resources outside commands when they
  create, open, save and close a model, which a transactional domain refuses.
  `DocumentDomains.allowChanges` lets the document run each Bindery action in a write
  transaction without undo, triggers or validation, on the existing domain and on each one
  the action makes.
- **Undo names the change.** When triggers join a command, EMF Transaction puts a compound
  of the two on the stack; `DocumentCommandStack` gives it the command's label.
- **Jobs.** `ModelJobs` in `com.humanfactor.emf.vernacular.app` reads or executes in a job when the
  document's access is thread-safe, and hands the result to an executor such as the
  display's `asyncExec` after the transaction ends. Edit > Find uses it.
- **Workbench undo** is `TransactionalDomains.setWorkbenchUndo(true)`, or
  `setOperationHistory` for a history of the application's own. Each model then gets a
  `DocumentWorkspaceCommandStack`: EMF Workspace's stack with Bindery's save tracking and
  execution listeners. Its commands have the document's context only, with no context per
  resource and no limit, as the stack without the history has none. The operation keeps the
  command's label, which EMF Workspace would otherwise replace. Batches and Bindery's
  partition operation run inside the operation's transaction, also when the workbench undoes
  it without the stack. Vernacular's Undo and Redo needed no change: EMF's actions undo
  through the stack, which undoes the top operation in the document's context, whatever kind
  it is, and the stack tells its listeners of what the history did without it, so the actions
  and the dirty state follow. `TransactionalDomains.getUndoContext(document)` gives the
  context for the workbench's own handlers.
- **Tests with both kinds of domain.** `ModelDocument.setDefaultDomains` sets the domains of
  the documents created after it, and the transaction bundle's activator sets them from the
  system property `vernacular.domains` (`transactional`, or `workbench` for workbench undo
  too). The build runs the document tests a second time with `workbench`: the app tests, the
  app user interface tests and Librarian's. Two tests differ by kind: a reaction's changes
  update after the command's batch with transactions, and Find shows its result once its job
  ends. Librarian reads the same property.

The roadmap plans the batching and the model access interface in stage 7, and the optional
bundle in stage 14.

**Not chosen:**

- Always using transactions gives one code path, but every application carries the dependency
  and the threading rules, and most need only batching.
- Supporting no transactions at all rules out diagrams over the same model and safe background
  writes.

## Generated applications

The application generator writes an application from a GenModel: its model class, navigator,
perspective, `plugin.xml`, manifest and an empty Vernacular model file. Stages 7 to 15 added
places to customize that a generated application doesn't show yet, so a developer has to find
each one in the README. A generated application should start with every place a customization
goes, already wired and mostly empty, as Librarian shows them filled in.

- **A starter model file.** The generated `.vernacular` file is written out from the GenModel
  instead of left empty: each class's label template from the GenClass's label feature, its
  table columns from its GenFeatures that have properties, and its wizard pages from the
  property categories. Each entry is close to what the application would do anyway, and the
  file shows where to change it; labels show the label feature's value alone, without the
  class name EMF's generated item providers put first. It is generated once and never
  overwritten, as `MANIFEST.MF` is.

  **Built.** `StarterFile.entries(genPackage)` decides each concrete class's entry, and the
  `vernacular.jet` template writes it with a comment pointing to the README's guide. Columns
  are the label and each stored, single-valued feature whose GenFeature has a property; wizard
  pages are written only where a feature has a property category.
- **Code hooks.** One generated class, `<Model>Customization`, holds empty registrations for
  `Behavior`, `Interaction`, `Initialization`, value editors and save participants, each with a
  comment pointing to the README's guide; the model class calls it. It replaces today's lone
  `createBehavior()`. The developer marks a method `@generated NOT` to keep their code, as
  everywhere else in generated code.
  - *Built:* `<Model>Customization` has `createBehavior()`, `createInteraction()`,
    `createInitialization()` and `configure(document)`, where save participants, importers and
    exporters go. The model class's `getDocument()` calls the first two and the last; the
    navigator takes the initialization. `createValueEditors()` came in stage 31, with the
    document's own set of value editors. Table editors still read initialization from annotations.
- **Views and preferences.** The generated perspective shows the Form view and offers the Find
  view, and `plugin.xml` declares a preference page; the starter file declares one example
  preference, used by nothing, to show the form.
  - *Built:* the generated perspective puts the Form view beside the Properties view, and every
    Vernacular perspective now offers the Find view in Window > Show View. No `plugin.xml`
    entry was needed for preferences: the workbench advisor already builds the preference pages
    from the preferences the loaded files declare, so the starter file's `example` preference
    is enough to show them.
- **Kept in step.** The generator's snapshot tests cover each template. CI also generates an
  application from Librarian's own GenModel, builds it and runs the application check, so a
  template that stops compiling against a real model fails the build.
  - *Built:* Librarian is a dynamic model and has no GenModel of its own, so the generator test
    makes one from Librarian's current `.ecore` with EMF's defaults, as "New EMF Generator
    Model" would, and generates the model, edit and application plug-ins from it. The
    application check now builds and starts that application instead of the generator test's
    smaller model.

### Stage 15 leftovers

- **Cell editors for dates and numbers.** In the property sheet and tables, a date cell gets a
  button that opens the same calendar as the form field, and a spinner cell an SWT spinner;
  both still accept typed text.
- **Passwords hidden everywhere.** Label templates and tooltips show a password feature's
  value as dots, and Find doesn't match its text.
- **File name patterns without code.** `file:*.csv;*.txt` in the Vernacular model file and
  annotations names the `file` editor with its patterns, as `ValueEditor.file("*.csv", "*.txt")`
  does in code; the file checker checks the syntax.
- *Built:* all three. A date cell is text with the calendar button, and a picked day is applied
  at once; a spinner cell is an SWT spinner, which can also be typed in. A password is known by
  the `editor` its model file or annotation names (`ValueEditors.isPassword`), since label
  templates and Find have no value editor registry; one registered only in code is masked where
  that registry edits it. A `file:` name also works as a layout field's widget hint.

## Shared models

Bindery's CDO engine opens a model shared on a CDO server: each user's edits are a transaction
that commits or rolls back as one unit, other users' commits arrive as they happen, a commit
that conflicts with one made first is refused, and each object reports whether it is new,
changed or in conflict. Vernacular applications can open such a document through Bindery's
engines, but show none of this. They should:

- **Show each object's state.** New, changed and conflicting objects get decorators in the
  navigator, tables and the Form view. Commit and Rollback join the File menu and toolbar while
  the document is shared.
- **Follow other users' changes.** A commit from another user refreshes labels, derived values,
  decorations, tables and forms through the dependency engine, as a local change does.
  Reactions don't run for it: the user who made the change already ran them.
- **Resolve conflicts.** When a commit is refused, or an incoming change conflicts with an
  uncommitted one, a dialog lists the objects in conflict with their values, mine and theirs,
  and lets the user keep theirs or keep mine for each, or roll back.
- **Lock objects.** Lock and Unlock object actions take and release CDO write locks, so a user
  can reserve objects before editing them. Objects another user has locked show the lock
  decorator and can't be edited.

CDO documents use the plain editing domain: CDO's own transaction already groups edits until
Commit, and putting EMF Transaction on top of it would add a second unit of work to keep in
step. Asking for the transactional option on a CDO document is refused with a message that says
why.

### What Bindery gives, and what it needs

Bindery's CDO engine (`com.humanfactor.emf.bindery.engine.cdo`, spec ON-01 to ON-09 and SH-01 to
SH-08) already gives most of this:

- `EDocument.getObjectState(EObject)` answers `NEW`, `CHANGED`, `CONFLICT`, `NOT_LOADED` or
  `CLEAN`, and null for engines that don't share, such as XMI.
- Commit and Rollback, with Save committing too; a refused commit fails with EDOC-701 (a
  conflict) or EDOC-704 (another user's lock), and the transaction keeps its changes.
- Other users' commits reach every open document: listeners hear `updated`, and `locksChanged`
  when locks are taken or released.
- Overlay images for each state and for Locked by you and Locked by someone else, in Bindery's
  corners, and a location dialog over a server's repositories.

CDO itself can deliver another user's commit as ordinary EMF notifications: when the view is
invalidated it sends each loaded object with adapters a `CDODeltaNotification` per changed
feature, then fires an event saying the adapters have been notified. It does this on CDO's own
thread, holding the view's lock, not on the display thread, and only when the session's passive
update mode is `CHANGES`. Bindery's sessions keep CDO's default, `INVALIDATIONS`, in which the
server sends only which objects changed, so no feature notifications are sent.

What Bindery doesn't give yet, and a Bindery pull request adds before Vernacular's work:

- **Changes, not only invalidations.** Sessions use passive update mode `CHANGES`, so other
  users' commits arrive as feature notifications that labels, derived values and views can
  follow one by one.
- **Bracketing incoming changes.** Bindery fires `updated` when CDO invalidates the view, which
  is before CDO sends the notifications. Vernacular needs both ends of one incoming commit:
  `updating(document)` before CDO notifies the model's adapters, and `updated(document)` after,
  on CDO's adapters-notified event. Both are heard on CDO's thread. The view also turns on
  CDO's detachment notifications, so an object another user deleted says so.
- **Locks per object.** `getLockState(EObject)` answering none, yours or another user's (with
  the holder's user ID), and `lock(objects)` and `unlock(objects)` taking and releasing CDO
  write locks, with EDOC-704 when another user holds one. Today Bindery only answers whether
  the document has any lock, and takes none.
- **Conflict details and resolution.** For each object in conflict, the features that conflict
  with my value and theirs, and per object either keep theirs (drop my changes to it) or keep
  mine (take theirs, then reapply mine on top), by rolling back and reapplying the transaction's
  change set. A prototype against a CDO test server showed this works: the result commits and
  other users see it.

These are engine features, so they belong to Bindery as the existing ones do, and other
applications on Bindery's CDO engine get them too. Vernacular then moves its Bindery pin.

### Incoming changes in Vernacular

The headless part uses only Bindery's core API (`EDocumentListener.updating` and `updated`,
`getConflicts()`), so it lives in `ModelDocument` in `com.humanfactor.emf.vernacular.app` and works for any engine
that shares models; it costs nothing for one that doesn't. CDO itself comes in an optional
feature, `com.humanfactor.emf.vernacular.cdo.feature`, which installs Bindery's CDO engine, so applications that
don't share models carry no CDO. When a `ModelDocument` opens a shared document:

- **One batch per incoming commit.** On `updating` it opens a change batch (stage 7's
  `ChangeBatches`) and on `updated` closes it, so a commit that changes a person's first and last
  names refreshes each label that shows the full name once, as a local command does. The
  dependency engine only records on CDO's thread; closing the batch runs the updates, whose
  derived-feature notifications reach EMF.Edit viewers as any notification does, and each of
  Vernacular's own views (the Form view, tables, decorators and the Problems view) hops to the
  display thread with `asyncExec`, as EMF.Edit's viewers already do.
- **No reactions, no undo entry.** While an incoming batch is open, reactions are off: the
  committing user's application already ran them, and running them again would make a second,
  conflicting change. Nothing goes on the command stack. Live validation runs as after a local
  change, so problems another user introduced show up.
- **Undo.** Undo and Redo stay as they are: undoing after a commit is a new local change that
  the next commit sends. While any object is in conflict they are disabled, because CDO has put
  values in place that the commands would overwrite without saying so; resolving the conflicts,
  or Rollback, enables them again.
- **Deleted by another user.** An open editor or Form view showing an object another user
  deleted closes it or shows that it was deleted; the selection drops it.
- **A field being edited.** The Form view keeps the text the user is typing in a field whose
  value changes underneath it; applying it is a local change, which conflicts at Commit if the
  other user changed the same feature.

### Element state, Commit and Rollback

`com.humanfactor.emf.vernacular.cdo.ui` shows Bindery's states through the stage 9 decorator layer, so they
compose with the application's own decorators and the validation overlay by corner and
priority:

| State | Decorator | Corner |
|---|---|---|
| New, Changed | Bindery's New and Changed overlays | top left |
| Conflict | Bindery's Conflict overlay | top right |
| Locked by you, Locked by someone else | Bindery's lock overlays | bottom right |

The corners are Bindery's, so a CDO document looks the same in Vernacular as in a Bindery
editor; an application can move each one, as it can any decorator. Not loaded gets none:
the navigator loads what it shows, and marking the rest would be noise. A state changes without
a notification, such as when Commit makes every object clean, so the decorators refresh after
each command, Commit, Rollback, incoming commit and lock change.

Commit and Rollback join Vernacular's File menu, after Save As..., and the toolbar, after Save,
enabled while the document is shared, not read-only and has uncommitted changes, through
`DocumentActions`, so they work from the navigator and every editor and ask their questions
through the `Interaction`, as Save does. Commit is Save. Rollback asks first, in Bindery's words.
File > Open Shared..., after Open..., opens Bindery's location dialog over the application's CDO
engine. The overlays sit in a label layer that `ModelDocument.addLabelLayer` puts over
validation's, so every view that labels objects shows them. An application turns all of it on
with one call when it creates its workbench advisor, `SharedModels.install(advisor)`.

### Conflicts

A commit refused with EDOC-701, or an incoming commit that leaves objects in conflict, opens the
conflict dialog. It lists each object in conflict by its label, and under it each conflicting
feature with my value and theirs, shown with the value editors' text. For each object the user
chooses:

- **Keep theirs:** drop my changes to the object.
- **Keep mine** (the default): take theirs, then reapply my changes on top, so where both users
  changed a feature my value wins, and their changes to other features stay.

An object another user deleted can only keep theirs. Or **Roll Back** discards every
uncommitted change. My changes to objects not in conflict, my new objects and my locks are kept.
After the dialog the user commits again. Cancel leaves the objects in conflict, with Undo off, and
File > Resolve Conflicts... asks again; so does the next Commit. A commit refused with EDOC-704
names the locked object and its holder instead.

`SharedModels` asks through a `ConflictResolver`, the dialog by default, which fills in a headless
`ConflictChoices`; tests and other front ends supply their own. The dialog, `ConflictChoices` and the
state overlays (`SharedStateAdapterFactory`) are in `com.humanfactor.emf.vernacular.app.ui.shared`, which needs no
CDO, so offline models use them too; `ConflictChoices` says whether Roll Back is offered.

### Locks

Lock and Unlock are object actions (stage 10) for objects in a shared document, enabled by each
object's lock state, for one object or several. They don't change the model, so they run
without a command (`ObjectAction.performing`) and add nothing to Undo. Locking takes CDO write
locks on the selected objects, not their contents, so locking a large object doesn't load
everything under it; to reserve a whole subtree, select it. Commit and Rollback release the
locks, as Bindery's engine does; Unlock releases them earlier.

An object another user has locked can't be changed. The shared document adds an `EditGuard` to
its domain's commands, which refuses such objects with the holder's name. The guard reaches every
way of changing an object, not only the features conditional editing (stage 11) covers: the
property sheet, tables and the Form view show its features read-only; Set, Add, Remove, Move,
Replace, drop and paste on it, or taking objects out of it, can't be executed; its object actions
are disabled; and Delete refuses to delete it, to remove anything from it or to clear its
references, saying who holds the lock. Its tooltip says who holds the lock.

### Not chosen

| Alternative | Why not |
|---|---|
| EMF Transaction over CDO | CDO's transaction already groups edits until Commit; a second unit of work to keep in step |
| Running reactions for incoming changes | The committing user's application already ran them; a second run makes conflicting changes |
| Refreshing every view on `updated` | Loses stage 7's once-per-change updates and redraws what didn't change |
| Invalidations only, as Bindery's sessions have now | Say which objects changed but not which features, so every path through them would have to be recomputed |
| Bindery's own Commit and Rollback commands | They follow the active Bindery editor; Vernacular's navigator is a view, and its documents' actions already live in `DocumentActions` |
| Locking an object's contents with it | Loads everything under it; selecting the subtree does the same when it's wanted |
| A Not loaded decorator | The navigator loads what it shows; marking the rest is noise |

## Generating without Eclipse

Vernacular has two generators, both from a GenModel:
- `com.humanfactor.emf.vernacular.app.codegen` writes an application: its `plugin.xml`, manifest,
  customization class and starter Vernacular model file (stages 5 and 16).
- `com.humanfactor.emf.vernacular.validation.codegen` writes validation code (stage 1).

Today they run only in Eclipse, from the GenModel editor's generate actions.
[ModelForge](https://github.com/sdybiec/ModelForge) runs EMF's generator in plain Maven, and
Vernacular already uses it for the drift check on its own model. It can run other generators
too: `generatorAdapterFactories` names their adapter factories, and `generatorClasspath` gives
the classes. So a team could regenerate a Vernacular application in CI, or on a machine without
Eclipse, from the same GenModel.

### What it takes

- **Adapter factories ModelForge can create.** `ApplicationGeneratorAdapterFactory` and
  `ValidationGeneratorAdapterFactory` extend EMF's `GenModelGeneratorAdapterFactory`. ModelForge
  creates a factory from a `public static DESCRIPTOR` the class declares itself, or else from its
  public no-argument constructor. Each gets its own descriptor, so EMF's isn't inherited.
- **No workspace.** Both generators touch the workspace only when Eclipse is running
  (`EMFPlugin.IS_ECLIPSE_RUNNING`). Files are written through EMF's URI converter, so
  ModelForge's `uriMappings` decide where each project goes.
- **The generator classes.** `generatorClasspath` needs the two generator bundles, whose JET
  templates are compiled into them, and `com.humanfactor.emf.vernacular.validation`, which the validation
  generator reads rules with. All three are plain jars in Vernacular's p2 repository. They must not
  bring their own copy of EMF's codegen, and they don't. Until Vernacular publishes to a Maven
  repository, a project points `generatorClasspath` at the jars in a local build of that
  repository; the README shows how.
- **Generator settings.** The generators read their settings from the GenModel and the Ecore:
  the application generator from the `http://www.humanfactor.com/vernacular/application` annotation, the
  validation generator from the validation annotations. They're the same in Maven and in
  Eclipse.

### In CI

Vernacular's own CI regenerates Librarian's application and validation plug-ins with ModelForge
in a plain Maven project, as the drift check does for `vernacular.ecore`. It compares them, file
for file, with what the generator tests wrote for Librarian through Eclipse in the same run (the
output the application check builds), so the Eclipse and Maven paths can't drift apart. Only the
project files an Eclipse workspace writes (`.project`, `.classpath`, `.settings`) are left out of
the comparison. The generator tests' snapshots aren't used: they come from a different test model.
The README shows a team's `pom.xml` for both generators.

## Shared models, part two

Stage 17 shows a shared model as it is now. Real applications also look back, work apart and
search more than they load. Bindery left two of these out of its CDO engine until an application
needs them:
- ON-06, past commits and branches;
- ON-05, queries run on the server.

Vernacular is now that application, so each starts with a Bindery pull request that restores the
requirement in Bindery's spec and implements it, followed by a Vernacular pin move. Working
offline belongs to Bindery's offline engines (Vellum and EMFStore), which were specified (OFF-01
to OFF-07) but not built when this was planned, so it became a stage of its own, stage 21, on
Bindery's Vellum engine.

### History

- **Bindery.** `EDocumentHistory`, from `EDocument.getHistory()` (null for engines without one),
  lists a document's commits: time, user, comment and the objects each changed. It opens the
  document as of any commit, read-only, through a CDO audit view. The repository must keep
  audits, which Bindery's server configuration states.
- **Vernacular.** A History view lists the open shared model's commits, newest first, and those
  of the selected object when one is selected. Opening one shows the model as it was, in a
  read-only document in a second window, with the same navigator, tables and Form view, so the
  user can keep working in the first. Compare lists what changed
  between that commit and now, feature by feature, with the value editors' text, as the conflict
  dialog does.
- **Commit comments.** Commit asks for a comment when the application wants one
  (`Interaction.commitComment`), and the History view shows it.

### Branches

- **Bindery.** Documents open on a branch (`OPTION_BRANCH`). `EDocumentBranches` creates a
  branch from the current state or a past commit, lists branches, and merges one branch into
  another. A merge reports conflicts as `EDocumentConflict`s, the same as a commit's.
- **Vernacular.** File > Switch Branch... and New Branch...; the window title and the navigator
  show the branch. Merge Branch... merges another branch into the current one. Conflicts go to
  stage 17's conflict dialog, which already shows each object with mine and theirs; Roll Back
  cancels the merge.

### Server queries

- **Bindery.** `EDocumentQueries` runs a query on the server and returns the matching objects,
  loading only those. The query language is CDO's OCL, which runs on the server's revisions.
  Engines without it return null. A query sees the document as the user does, with the
  uncommitted changes, which it sends to the server, on its branch or past commit. It returns
  only elements: a count or other value fails, as does an expression the server can't parse,
  with EDOC-306. The server needs CDO's OCL query handler (`org.eclipse.emf.cdo.server.ocl`).
- **Vernacular.** Find (stage 13) already has a text search and a condition, run over loaded
  objects. On a shared model it turns them into a server query, so it doesn't load the whole
  model. A condition that can't become OCL, such as one that calls code, runs locally over the
  server's candidates and says so. Find providers (stage 13) can supply their own server query.
  - *As built.* The finder takes a `ServerSearch`, which finds candidates the finder then checks
    exactly as in a local search, so the server may find too many but must not miss a match.
    `OclSearch` writes the query with CDO's `cdoAllProperContents` and `cdoMatches`. A text
    search matches text attributes on the server, and labels and other values, such as numbers
    and enumerations shown as the user sees them, only in objects already loaded (the user's
    choice; the alternative was loading everything). A condition is written per class it
    applies to. What OCL can't follow (`^`, `*`, derived or transient features, names OCL
    reserves) becomes `true`, and a negation of it too, so the finder checks it. Preferences are
    read on the client. A condition in code, or a server without OCL queries, is searched
    locally, loading everything, with a note. Rather than Find providers supplying a server
    query, an application can replace the document's `QuerySearch` with
    `Finder.setServerSearch`.

### Working offline

Bindery's spec gives offline work to its offline engines (OFF-01 to OFF-07). The first is
**Vellum**, built in Bindery over [EMFStore-NG](https://github.com/sdybiec/EMFStore-NG), whose
client and server Bindery's build makes from the commit it pins. A Vellum document is a local
copy of a model on a Vellum server (`vellum://<server>/<project>/<model>`): Open checks it out
or resumes it, Save keeps changes locally, and Commit, Update and Sync talk to the server, with
conflicts found at Update. CDO's own workspaces and EMFStore come in stage 22 ([More offline
engines](#more-offline-engines)).

- **Documents.** `com.humanfactor.emf.vernacular.vellum` opens Vellum documents as `ModelDocument`s, as
  `com.humanfactor.emf.vernacular.cdo` does for CDO, and offers Commit, Update, Sync, Share and Checkout
  through the document. Checkout on Open and Share on New stay Vellum's defaults; an
  application that turns either off gets Checkout and Share as actions to place.
- **Incoming changes as one batch.** Vellum's Update, Sync and Resolve bring other users'
  versions in and tell listeners only `updated` afterward, not `updating` first as CDO does.
  Vernacular's own actions start a change batch before calling Vellum and end it after, so the
  versions arrive as one batch, like an incoming CDO commit: one refresh of labels, derived
  values, decorations, tables and diagrams, `changedByOthers` for the document, no reactions and
  no dirty state. No Bindery change is needed. Open's catch-up of a clean copy happens before
  any view exists, so it needs no batch. Update and Resolve clear the undo history, as in
  Bindery.
- **Out of date.** Vellum watches its project while connected and reports a newer version on
  the server with `serverChanged`, off the display thread. Vernacular shows it: the Out of date
  overlay on the document's icon, and "out of date" in the window title and status line. Nothing
  changes until the user runs Update or Sync.
- **Element state and conflicts.** The overlays, read-only rules and conflict dialog are the
  ones shared models already use. An Update or Sync that conflicts lists the conflicts through
  Bindery's `EDocumentConflicts`, as CDO does, and Resolve Conflicts opens Vernacular's conflict
  dialog. The few places in `com.humanfactor.emf.vernacular.cdo.ui` that name CDO's document (finding the
  engine, Rollback, branches and history) move behind the engine they belong to, so the dialog,
  element state and lock overlays serve both engines. Vellum has no locks, branches or history
  view in this stage.
- **Commands.** Bindery's `engine.vellum.ui` adds Commit, Update and Sync handlers of its own.
  Vernacular's File menu uses its own actions instead (`OfflineActions`, now in
  `com.humanfactor.emf.vernacular.app.ui`), because they wrap the change batch and open Vernacular's conflict
  dialog; it reuses Bindery's icons and overlays. The conflict dialog has no Roll Back for Vellum,
  which can't discard uncommitted changes, and the title note comes from
  `ModelWorkbenchAdvisor.addTitleNote`, which any front end can use.

### More offline engines

Stage 22 adds two more ways to work offline, both in Bindery first.

**CDO workspaces, as an offline mode of the CDO engine.** CDO can check a repository's model out
into a local workspace (`org.eclipse.emf.cdo.workspace`, in Eclipse 2025-09), edit it while
disconnected, and later update from the server and commit back, merging what others changed.
Bindery's CDO engine gains an offline mode on it, rather than a third offline engine, so one
engine and one server serve both ways of working:

- **Opening.** A `cdo://` document opened offline is checked out into the local workspace the
  first time and resumed after that. Online stays the default; offline is an engine option.
- **Actions.** Save keeps changes in the local workspace. Commit, Update and Sync reach the
  server, as for Vellum, and conflicts are found at Update and resolved through Bindery's
  `EDocumentConflicts`. Locks, branches, history and server queries belong to the online mode
  and aren't offered offline.
- **Spec.** Bindery's spec today gives offline work only to its offline engines (Vellum,
  EMFStore) and calls CDO online. Its Bindery pull request changes the spec first: the offline
  actions (OFF-01, OFF-02) and the close behavior for a CDO document in offline mode, and a
  column for it in the capability matrix.
- **Vernacular.** An offline CDO document is an offline document like a Vellum one: the same
  Commit, Update and Sync in the File menu, the Out of date overlay, element state and the
  conflict dialog. What `com.humanfactor.emf.vernacular.vellum.ui` did for Vellum moves behind the engine, so
  both offline engines share it: `OfflineModels` and `OfflineActions` move to
  `com.humanfactor.emf.vernacular.app` and `com.humanfactor.emf.vernacular.app.ui`, and each engine contributes an
  `OfflineEngine` binding to the `com.humanfactor.emf.vernacular.app.offlineEngines` extension point
  (`com.humanfactor.emf.vernacular.vellum` for Vellum, `com.humanfactor.emf.vernacular.cdo.ui` for CDO's offline mode).
  `com.humanfactor.emf.vernacular.vellum.ui` goes away. The CDO binding has no icons of its own yet, so
  Commit, Update and Sync show Vellum's when Bindery's Vellum UI is installed, and text
  otherwise. An offline CDO model reopened from Recent Documents opens online, because offline
  is an option and not part of the URI; Open from Server... resumes the local copy.

**EMFStore, after a prototype.** EMFStore's last release, 1.9.0 (2017), is still on Eclipse's
download site (`emfstore/releases_19/190`). Its client and server features install into Eclipse
4.37 with the 2025-09 release; the server's `javax.servlet` 3.x comes from Jetty's ee8 bundles.
Whether it runs on Java 21 hasn't been tried. Bindery's spec already describes its EMFStore
engine and lists building it as an open question. So stage 22 first prototypes, in Bindery: an
EMFStore server in process on Java 21, with Share, Commit, Update and a conflict through the
client API. If that works, the open question closes as "build on 1.9.0" and the engine follows
Bindery's spec, then a pin move and Vernacular's support, as for the CDO offline mode. If it
doesn't, the question closes as "dropped", with the reason, and Vellum stays Bindery's offline
engine on EMFStore's model.

The prototype worked, so the question closed as "build on 1.9.0". Bindery's EMFStore engine
(`com.humanfactor.emf.bindery.engine.emfstore`) keeps documents as projects on EMFStore servers,
named `emfstore://host[:port]/<projectId>`, with Checkout, Share, Commit, Update and Sync,
element states, conflicts (SH-09) and attachments through EMFStore's file transfer (SH-05). Its
bundle `com.humanfactor.emf.bindery.engine.emfstore.migration` upgrades stored projects with
Cambium (SPI-05). Vernacular supports it as a third offline engine: `com.humanfactor.emf.vernacular.emfstore`
contributes its `OfflineEngine` binding, with Share and Checkout as for Vellum, and the optional
`com.humanfactor.emf.vernacular.emfstore.feature` installs the engine, its migrator and the binding. EMFStore
1.9.0's client isn't shipped; Vernacular's repository references EMFStore's own site for it. Bindery has since
moved to EMFStore 2.16.1, from a [fork](https://github.com/sdybiec/org.eclipse.emf.emfstore.core) that maintains it
on Java 21, and Vernacular with it: the repository references the fork's site, and servers have to be the fork's
too. The migrator is now the fork's as well, `org.eclipse.emf.emfstore.migration.cambium`. It keeps upgraders of its own, so
`ModelEvolution.register` tells the offline bindings of the model's versions (`OfflineEngine.registerUpgrader`), and the EMFStore
binding passes them on. An EMFStore document's resource set is EMFStore's whole client workspace, with its other projects and users, so a
document validates its root element and what it contains whenever its root resource isn't in the
resource set (`EditorValidation.setEditingDomain(domain, scope)`).

## Diagrams

Diagrams show part of a model as boxes and lines: classes chosen as nodes, references as edges or
as nesting. Real applications use them to see how objects connect, and to create and connect
them in place.

### Which framework

Eclipse 2025-09 has two:
- **Sirius 7.4**, on GMF: diagrams are designed in a viewpoint specification and run in a Sirius
  session. A session owns its resource set and a transactional editing domain. Using it with a
  Bindery document means a custom session over `ModelDocument`'s domain, and only with stage 14's
  transactional option. It has its own undo, selection and refresh, beside Vernacular's.
- **GEF Classic** (Draw2d and GEF 3.23, with Zest's layouts): a library for building a diagram
  editor, with no model of its own.

Vernacular builds its own diagram view on GEF Classic. The view uses the same machinery as the
navigator, tables and Form view:
- labels, icons, decorators and tooltips (stage 9);
- commands, undo labels and editing policies (stage 10);
- the dependency engine's updates (stage 7);
- locks and element state (stage 17).

So it works with plain, transactional and shared documents alike. Sirius stays possible later for
applications that want its tooling, as an option for transactional documents.

### What a diagram declares

In the Vernacular model file, with the same three forms as everything else:
- **Nodes:** the classes shown, and where their objects come from: a path from the diagram's root,
  such as `writers` or `books`.
- **Edges:** references between nodes, such as a book's `author`. A containment reference can show
  as nesting instead: a compartment inside its container's node.
- **Style:** each node's shape, size and colors, and each edge's line and arrows, fixed or by a
  condition, as decorators are chosen.
- **Layout:** automatic, with a Zest layout algorithm (tree, spring, grid or radial), or by hand.
  Positions moved by hand are kept per user, in a small layout file: beside the document for a
  file, and in the application's state folder, keyed by the model's URI and branch, for a shared
  model. They aren't kept in the model or on the server, which stay free of presentation, so each
  user of a shared model keeps their own layout.
- **Tools:** a palette with creation tools for node classes, which run the new-object wizard
  (stage 12) when the class has one, and connection tools for edge references.

### Where diagrams appear

A diagram is declared on its root's class and has a name, such as "Writers and books" on
`Library`. A class can have several, and any object of that class can be opened as each of them.
Each opens as an editor tab beside the document's navigator and tables, from Window > Open
Diagram or from an object's context menu, with GEF's palette, zoom and undo in the editor area.
Several diagrams of one document can be open at once.

An annotation can declare the simple cases, one diagram per line, without styles or tools:
`Writers and books: nodes writers, books { chapters }; edges Book.author; layout spring`. Braces
nest nodes; `as` a subclass narrows a node to its objects.

### Editing

Everything goes through the document's commands, so undo, reactions, conditional editing and edit
guards apply as in any view:
- moving a node is layout only;
- creating a node, connecting two nodes, reconnecting an edge and deleting are model commands;
- Delete uses the deletion rules and dialog;
- direct edit of a label sets the feature its template shows first;
- the context menu is the same `EditorContextMenu`;
- the Form view and property sheet follow the diagram's selection.

### Delivery

The diagram view is in a new optional bundle, `com.humanfactor.emf.vernacular.diagram.ui`, in its own feature, so
applications without diagrams don't carry GEF. The diagram's declaration is headless, in
`com.humanfactor.emf.vernacular.edit`, so it can be tested without a workbench.

## Maven Central and the browser

Stage 23 does two things: it makes Bindery's and Vernacular's builds ready to publish to Maven
Central, and it brings Vernacular to browser apps.

### Maven Central

Bindery and Vernacular are installed today from their p2 repositories, which is how Eclipse
installs software, and that stays. Maven Central is for plain Java and Maven builds, which can't
read a p2 repository. Both projects use the group `com.humanfactor.emf`.

**What is published.** A bundle is published when it and every bundle it requires resolve from
Maven Central; the others stay p2-only. A POM on Central whose dependencies nobody can fetch would
fail every build that uses it. Several Eclipse bundles aren't on Central, as checked for this plan:

- EMF's `org.eclipse.emf.edit.ui` and `org.eclipse.emf.common.ui`, which Vernacular's and
  Bindery's views, editors and wizards require, so those bundles aren't published.
- CDO, EMF Transaction and Workspace, GEF Classic and EMFStore, so the bundles for shared
  models, transactions, diagrams and EMFStore stay p2-only.
- Bindery's XMI engine isn't published yet, so the bundles that require it, Vernacular's `app`
  among them, wait for it. Tessera, which it builds on, is on Central from 2.6.0.

That leaves Bindery's core and code generation bundles, and eight of Vernacular's: `model`,
`model.edit`, `validation`, `validation.edit`, `edit`, the two code generators
(`validation.codegen`, `app.codegen`) and `file.ui`, the model file tools, which need only the
Eclipse platform's UI. `releng/central/bundles.txt` lists them. None of them requires a Bindery
bundle, so Vernacular's published POMs depend on EMF and the Eclipse platform alone. The set grows
as those blockers go. The build keeps the list honest: `releng/central/pom.py check` fails in CI
when a listed bundle requires something with no Maven artifact mapped, and the publishing
workflow also checks that every mapped artifact is on Central.

**What each artifact has.** Maven Central requires, for each published bundle:

- coordinates `com.humanfactor.emf:<bundle symbolic name>:<version>`, the version being the
  release's (`0.1.0`), which the bundle's manifest also states, with no qualifier;
- a POM with name, description, URL, the EPL-2.0 license, developers and SCM, whose dependencies
  are the Maven artifacts the bundle's requirements map to in
  `releng/central/dependencies.properties`, at the versions of the target's Eclipse release.
  Tycho's own POM leaves out requirements it can't trace to a Maven artifact, so
  `releng/central/pom.py` writes the published one from the bundle's manifest;
- a sources jar and a javadoc jar;
- signatures for every file.

**Publishing.** The `central` profile in `pom.xml` attaches the javadoc jars, writes the POMs,
signs, and uploads the listed bundles through Sonatype's Central Portal as one deployment.
`.github/workflows/central.yml` runs it, only when the owner starts it by hand, on a release tag:
as for the GitHub Release, `v0.1.0` publishes the `0.1.0-SNAPSHOT` build as `0.1.0`, so the run
sets that version in its own checkout before building, and any other ref is refused. It skips
bundles already on Central at that version. The signing key and Central Portal token are
repository secrets the owner adds; the workflow names them and fails clearly without them.
Unless told to publish at once, a validated deployment waits in the Portal until the owner
publishes it there. Nothing is published by any other build.

**Bindery first.** Bindery's build was made ready first, with its spec, and Vernacular's pin moved
to it. Vernacular's published bundles don't require Bindery's yet; when one does, its POM names
Bindery's artifact at a Bindery version on Central.

### Vernacular in the browser

Bindery has browser apps: `@humanfactor/bindery-web` offers the EDocument API in TypeScript over
Sapwood, EMF for TypeScript, with XMI (WEB-01 to WEB-06) and Vellum (WEB-07) engines. Sapwood
0.2.0 gives Ecore, XMI, editing with undo, change recording, validation, storage and sync, but no
item providers or user interface. Browser Vernacular adds what Vernacular adds on the desktop: a
model-driven application from the model and its Vernacular model file.

**Packages.** A `web/` folder in this repository holds `@humanfactor/vernacular-web`, which stage 28
makes ready to publish on npm, with Bindery's web packages. Its main entry is headless; `@humanfactor/vernacular-web/ui` is the
user interface. It depends on Sapwood 0.5.2 and on Bindery's web package, built from the Bindery
commit CI pins. Both use one copy of Sapwood: Bindery's web packages and Vellum's binding move to a
new Sapwood release before Vernacular does. 0.4.0 is the first to read a single-valued reference
whose many-valued opposite is transient, such as Librarian's `Book.author`, and 0.5.1 the first to
undo setting it from one writer to another, which puts back `Writer.books`, a list that can't be
changed. 0.5.2 is the first to undo a change to a list that a feature map keeps.

**The headless core.** It ports what the desktop's headless bundles do, in TypeScript, for
models Sapwood reads:

- **Metadata from the same places.** Domain annotations on the `.ecore`, and the Vernacular model
  file, read with Sapwood's XMI reader against Vernacular's own `.ecore`, loaded as a dynamic
  model. An application's `.vernacular` file serves both its desktop and its browser app.
  Customizations in code are written once per platform: Java on the desktop, TypeScript in the
  browser.
- **Paths and the dependency engine**, with the `^` container syntax, so labels, decorators and
  columns refresh when what they read changes.
- **Presentation**: names, label templates, icons, decorators and their conditions, the
  navigator's order, filters and hidden classes, table columns with path and computed columns,
  and form layouts.
- **Validation**: Sapwood's validation with Vernacular's rules from annotations and code, and a
  tracker that rolls severities up to containers, as on the desktop.
- **Object actions**, from code and the set-values form in the file, with their enablement, and
  undo labels.
- **Documents**: open, create, save and undo through Bindery's web engines, with dirty state and
  Bindery's messages.

**The user interface.** Standard custom elements, with no framework required, so any page or
framework can host them:

| Element | Shows |
| --- | --- |
| `vn-app` | A shell: File (New, Open, Save, Save As) and Edit (Undo, Redo) menus, and the views below |
| `vn-navigator` | The model as a tree, with labels, icons, decorators and context-menu actions |
| `vn-table` | Objects as rows, with the declared columns |
| `vn-tree-table` | Everything below an object as a tree with columns, since [stage 38](#stage-38-the-browser-catches-up) |
| `vn-form` | The selected object, laid out as its layout says, with value editors |
| `vn-problems` | The model's problems; choosing one selects the object, and its context menu offers its quick fixes |

They follow the WAI-ARIA tree, grid and form patterns, so they work from the keyboard and with
screen readers, and are styled through CSS custom properties.

**Not in the browser yet**: transactions, and the CDO and EMFStore engines, which Bindery's web
package doesn't have. [Browser Vernacular, part two](#browser-vernacular-part-two) brought the rest
of the desktop's features, and [stage 27](#stage-27-working-offline-in-the-browser) brings offline work
on Vellum.

**One model, two platforms.** A check runs Librarian's model and model file through both the Java
and the TypeScript cores and compares their labels, decorators, columns and problems, so the two
don't drift.

**Example.** Librarian runs in the browser from the same `library.ecore` and `.vernacular` file as
the desktop application, with documents in the browser's private file system or in files the user
picks. Tests run the core under Node and the user interface in Chromium.

## Browser Vernacular, part two

Browser Vernacular's first version (stage 23) shows and edits a model, but leaves out much of what
the desktop does. Three stages bring the rest of it, in the order later ones build on earlier
ones. Transactions stay desktop-only, and so do the CDO and EMFStore engines, since Bindery's web
package has neither.

Each stage follows the same rules as the first version:

- **The same declarations.** What the Vernacular model file and the annotations declare works in
  the browser with no code, read by the TypeScript core as the Java core reads it.
- **Code is written per platform, in the same shape.** Where the desktop takes Java code, the
  browser takes TypeScript with the same names, arguments and order of precedence (code over the
  file over annotations), so an application ported from one to the other changes syntax, not
  structure.
- **The agreement check grows.** Each stage adds what it computes to the report that the Java and
  TypeScript cores must both produce for Librarian, so the two don't drift.

### Stage 24: behavior and wizards

**Behavior.** A TypeScript `Behavior` mirrors the desktop's: `Behavior.create()`, then `derived`,
`operation`, `react`, `initial`, `editable`, `choices` and `conversion`, each taking a feature,
operation or data type of the model and a function. It is registered on the document, which
installs what the model file and the domain annotations declare (derived values with
`dependsOn`, initial values, conditions for editing) beneath it.

- **Derived values** are computed on read and refresh through the dependency engine, as on the
  desktop: what reads them (labels, decorators, columns, forms) is told when what they read
  changes.
- **Operations** become object actions in the navigator's context menu, as on the desktop, with
  their parameters asked in a small dialog; their changes are one undoable command.
- **Reactions** run after a command changes the feature they watch, inside the same undo step,
  and not for incoming changes (Update and Sync on Vellum documents), as on the desktop.
- **Initial values, conditional editing and value choices** shape new objects and the form's
  fields. The navigator's context menu gains New, as the desktop's New Child: one item for each
  class a containment can take, and in a group or partition, for its reference. The object is
  made with its initial values and added in one undoable command.
- **Conversions** parse and format a data type's values, for dynamic models whose data types
  have no generated factory.

**Wizards.** A `vn-new-object` element asks for a new object's values before it is added, as the
desktop's wizard does: pages from the class's wizard layout (or its feature categories),
sections, fields with their value editors, conditions that show or hide them, and initializers
that set values first. New Child in the navigator opens it where the class has a wizard; Finish
adds the object in one undoable command and Cancel leaves the model as it was. Pages and the
whole wizard can be replaced per class from code, as on the desktop.

**Built:** `NewObjectForm` and `Initialization` in `initialization.ts` are the headless side, as the desktop's
`InitializationForm` and `Initialization.initializer`: the object is made with its initial values and its
initializer's `prepare`, but isn't added until Finish, so Cancel needs no undo. `CreationCommand` adds it, then
runs the initializer's `relate` command, built once the object is in the model. `WizardReplacements` takes the
factories for replaced wizards and pages, which return an element and whether it is complete. A new object's
reference fields offer what is in the parent's resource.

**Agreement.** The report adds each derived value, each new object's initial values, and the
choices each reference offers.

**Built:** browser Librarian runs the Java example's behavior, from `web/examples/librarian/behavior.ts`, which
the browser tests and the agreement report also use. The report lists each object's derived features, the
values a new object of each kind the library holds is given, and the choices of each reference field in each
object's form, and the Java core writes the same lines.

### Stage 25: Find, import and export, and preferences

**Find.** `Finder` searches a document or a subtree for text (in labels and values as shown) or
for objects matching a condition, as the desktop's does, with search providers from code. A
`vn-find` element asks for the query and lists the results; choosing one selects the object in
the navigator. Results refresh as the model changes.

**Built:** `Finder`, `FindQuery`, `FindResult` and search providers in `find.ts`, with a `finder` on each
`VernacularDocument`, which an application can give its own. `<vn-app>` shows Problems and Find as tabs below the
table and form; Edit > Find (Ctrl+F) opens the Find tab, where the query, by text or by a condition, in the
whole document or only in the selected object, is part of the element rather than a dialog. Stage 19's search
on the server isn't in the browser, as Bindery's web engines don't run queries on a server.

**Import and export.** Importers and exporters are registered in code on the document, as on the
desktop: each has a name and file extensions, and an importer returns one undoable command.
File > Import and Export list them; the file comes from the browser's file picker or is
downloaded. Reports are exporters.

**Built:** `Importer` and `Exporter` in `transfer.ts`, registered with `VernacularDocument.addImporter` and
`addExporter` or given in the customizations. `importFrom` runs an import as one command labeled "Import from" the
file; `exportWith` gives what an exporter writes as a `Blob`. As the browser can't write to a path, an exporter
returns its text or bytes rather than writing to a target, and `<vn-app>` saves them. File > Import and Export
appear only when there is something to list, as on the desktop, and a dialog asks which to use when there are
several. Imports read the file through a file input, which every browser has.

**Preferences.** Values are already read as `$name` in conditions and templates. This stage adds
a `vn-preferences` element, which shows the declared preferences on pages by category, and a
store that keeps their values in the browser's local storage, so they stay between visits.
Changing one refreshes what reads it.

**Built:** `Preferences` keeps values in a `PreferenceStore`, as the desktop's `Preferences.Store`: only values
that differ from their defaults, as text, and `set` checks a value's kind and refuses an undeclared name, as the
desktop's does. `useLocalStorage` keeps them in one local-storage entry per app, which `<vn-app>` sets up under its
`preferences-key` attribute or a key for the page's path; a stored value that no longer fits is ignored with a
console warning, and another tab's change is heard. `<vn-preferences>` shows one page for the preferences without a
category and one per category, as the desktop's pages, with Restore Defaults on each; a value is kept as soon as it
is changed and valid, as browser settings pages do, rather than on OK. `<vn-app>` opens it from Edit > Preferences,
where the desktop has Window > Preferences, as its menu bar has no Window menu. A change makes each document send a
`preferences` change, so every view renders again, and validate again.

**Agreement.** The report adds Find results for a few text and condition queries.

**Built:** the report lists, for two searches by text and three by condition (one that applies to nothing), the
summary, each match with where it matched, and the reason a condition applies to nothing; and the books as Librarian
exports them to CSV, which the browser example now does with a port of the desktop's `BooksCsv`. The browser
Librarian also imports books from CSV, and keeps its preference in local storage under its own key.

### Stage 26: diagrams

The diagrams the model file declares for the desktop (stage 20) open in the browser too, from
the same declaration: nodes for the declared classes with their labels, icons, decorators and
declared styles, edges for the declared references, compartments, and the same editing (create
from a palette, connect, reconnect, delete, direct edit, context menus), each change one undoable
command. Creation tools open stage 24's wizard when the class has one.

**Built:** the declaration is ported to `diagrams.ts`, with the desktop's names: `DiagramDefinition.on(...)`
builds a diagram in code, `Diagrams` finds a class's diagrams in code, the model file and the `diagram` presentation
annotation (one of a class's own hides a supertype's of the same name), and `content(root)` works out the nodes,
nested nodes, edges and each one's style, as `DiagramContent` does on the desktop. The model file's diagrams are now
checked like the rest of the file, with the desktop's messages, and a document has `diagrams` among its
customizations.

**Rendering and layout.** A `vn-diagram` element draws the diagram as SVG. It is Vernacular's
own, like the desktop's GEF editor, rather than a diagram library with its own look and model.
Automatic layout comes from elkjs, the Eclipse Layout Kernel in JavaScript (EPL-2.0, on npm).
Zest's algorithms map onto ELK's (tree to mrtree, spring to force, grid to box, radial to
radial), so one declaration lays out alike on both platforms, though not to the pixel. elkjs is
large, so it is loaded only when the first diagram opens and runs in a web worker, so a layout
doesn't hold up the page; apps without diagrams never load it.

**Where diagrams open.** In `vn-app`, a diagram opens as a tab beside the tables and form, as
the desktop opens one as an editor tab: from a Diagram menu or an object's context menu, which
list the diagrams its class declares. Several can be open at once, and closing one keeps its
positions.

**Built:** `<vn-diagram>` draws nodes, compartments, edges, labels, icons, decorators and
styles as SVG, with the desktop editor's sizes (padding, compartment spacing, rounded corners)
and straight edges clipped to each shape. `diagram-layout.ts` lays top-level nodes out with
elkjs and places them as the desktop's editor does: moved by hand first, then where they were,
then the layout for the rest, over edges taken through the top-level nodes they're in.
elkjs is loaded only on the first layout, in-process by default or in a worker when the page
serves elkjs's worker and names it; Librarian's build splits it into a chunk of its own. Places
are kept in local storage as JSON, under `vernacular.diagram:` and the document's URI; damaged
entries are ignored with a warning. In `vn-app` diagrams open as tabs from the Diagram menu or
the navigator's context menu, join the selection like the other views, and close when their
object is deleted.

**Safe deletion.** Deleting from a diagram must follow the same `onDelete` rules as the
navigator, and the browser had no safe deletion, so it comes first, as its own pull request.

**Built:** `deletion.ts` ports the desktop's `DeletionRules`, `DeletionPlan` and
`SafeDeleteCommand`: the rules come from code or the `onDelete` annotation (code wins), a plan
works out what goes, what cascades, which references are cleared and what forbids it, and
describes it in the desktop's sentences, and the command clears the references and removes the
objects as one undoable step labeled as on the desktop ("Delete Emma", "Delete 2 Books"). A
document's `planDeletion` and `delete` use it, refusing changes while the document is read-only.
In `vn-app`, Delete is in the navigator's context menu, on its Delete key and in the Edit menu;
`deleteSelection` in `ui/delete.ts` shows the desktop's dialogs (Cannot Delete with the reasons,
or a question when other objects change too) and is there for the diagram to use. The agreement
report adds Librarian's deletion plans.

**Built:** `diagram-editing.ts` ports the desktop's `DiagramPalette` and `DiagramCommands`: the palette's tools with
the desktop's names and descriptions, and the commands that connect two nodes, move either end of a line (moving its
start is one "Reconnect"), remove lines ("Remove Line", "Remove Lines") and rename a node through the first editable
attribute of its label template. `<vn-diagram>` edits with them, unless the document is read-only: a palette of
Select, Objects and Lines; a creation tool makes the object through the new-object wizard (with the application's
replacements), in the root where the canvas was clicked, which is where the new node goes, or in the node clicked
for a nested one; a line tool connects the node clicked first to the node clicked next, with the status line saying
what to click and Escape dropping it. Lines are options of the listbox beside the nodes: a selected line has handles
to drag either end to another node, and its menu has Move Start…, Move End… and Remove Line. F2, a double-click or
Rename edits a node's name in place (Enter keeps it, Escape doesn't); Delete removes the selected lines or deletes the
selected objects through `deleteSelection`; and each node, line and the canvas has a context menu with New, the
objects' actions, Rename and Delete, and Arrange All and zoom. Actions that ask for arguments run from the navigator.

**Positions moved by hand** are kept per user, as on the desktop: in the browser's storage, keyed
by the document's URI and the diagram's name, never in the model or on a Vellum server.

**Agreement.** The report adds each diagram's nodes and edges for Librarian: what is shown and
connected, not where.

**Built:** for each of the library's diagrams, the report lists every node, with the node it is inside, and every
edge, each with its style as declared and as its conditions change it.

**Built:** Librarian in the browser lays its "Writers and books" diagram out in elkjs's worker, which its build
copies beside the page as `elk-worker.js`. A browser test opens the diagram, checks that the layout ran in that
worker and that a book without an author has its declared style, gives the book an author with the palette's Author
line, drags a writer, saves, and opens the library again in a new page to find the line and the writer's place as
they were left.

## Browser Vernacular, part three

Two more stages follow the same rules as part two: the same declarations, code per platform in
the same shape, and the agreement check where there is something to compare.

### Stage 27: working offline in the browser

Stage 21's offline work, on Bindery's browser Vellum engine (`@humanfactor/bindery-web-vellum`,
WEB-07), which already does the server's side: Checkout, Share, Commit, Update, Sync, conflicts
and their resolution, element state, attachments and watching for new versions. Vernacular adds
what the desktop adds on top of Bindery's Java engine.

- **Optional, as on the desktop.** Vellum support is its own entry point,
  `@humanfactor/vernacular-web/vellum`, so an app that only opens files never loads Vellum's
  packages. It registers Bindery's `VellumDocumentEngine` beside the XMI engine; the app gives it
  the functions Bindery asks for (`workspace`, `metamodel`, `watch`, `content`), built with
  `@emf-vellum/client`: IndexedDB for the workspace and for attachment content, and the server's
  version events for watching.
- **Documents.** A `vellum://<server>/<project>/<model>` URI opens as a `VernacularDocument`, like
  a file. Its offline actions are on the document, named as on the desktop: `commit`, `update`,
  `sync`, `share` and `checkout`, with `isShared`, `isOutOfDate` and `elementState(object)`. A
  document whose engine has none of them doesn't offer them, so XMI documents are unchanged.
- **Incoming changes as one batch.** As on the desktop, Update, Sync and Resolve start a change
  batch before calling Bindery and end it after: one refresh of labels, derived values,
  decorators, tables, forms and diagrams, no reactions and no unsaved changes. They empty the
  undo history, as Bindery does.
- **Out of date.** When the server announces a newer version, the document says so: an Out of
  date overlay on the document's icon, and a note in the title and status line. Nothing changes
  until the user runs Update or Sync.
- **Element state and conflicts.** The navigator, tables and diagrams show the desktop's overlays
  for new, changed and conflicting objects. An Update or Sync that conflicts leaves the model as
  it was and opens a `vn-conflicts` dialog, ported from the desktop's: each conflicting object
  with mine and theirs side by side, Keep Mine or Keep Theirs for one object or for all, applied
  through Bindery's `resolve` and `resolveKeepingTheirs`. The dialog has no Roll Back, as on the
  desktop for Vellum.
- **The File menu.** `vn-app` adds Checkout…, Share, Commit, Update, Sync and Resolve Conflicts…
  when Vellum is registered, enabled as the document allows, with Bindery's icons. Commit asks for
  a message, as on the desktop.
- **Signing in.** The app gives the connection's credentials through `@emf-vellum/client`;
  Vernacular asks for nothing itself. Librarian uses the server's own sign-in.
- **Tests.** Unit tests run in Node against `@emf-vellum/testkit`'s offline workspace, which
  needs no server. A CI job also fetches Vellum's server from Maven Central
  (`com.humanfactor.emf:repository-server`, at the version of `@emf-vellum/client` the browser
  uses), starts it with a small Java launcher that allows the test page's origin (`ServerLauncher`'s
  `allowedOrigins`), and runs Librarian in Chromium against it: Checkout, a Commit from one page,
  an Update in another, and a conflict resolved both ways.
- **Librarian.** It stays file-based by default, so the documentation site's demo needs no
  server. Naming a server (`?vellum=https://host:port`, or the preference it sets) registers the
  Vellum engine and shows the offline actions. The operators' guide covers serving it beside a
  Vellum server, with the server allowing the page's origin.

Not in this stage: Vellum's history, branches and locks, which the desktop doesn't offer for
Vellum either.

**Built:** `VernacularDocument` has `isOffline`, `isShared`, `isOutOfDate`, `conflictCount`, `elementState`,
`commit`, `update`, `sync`, `share`, `conflicts`, `resolve` and `VernacularDocument.checkout`, on any Bindery document
that offers them, so the core itself doesn't load Vellum; `@humanfactor/vernacular-web/vellum` gives Bindery's engine.
Update, Sync and Resolve bring changes in as one batch: listeners hear `incoming` and one `model`, and the model is
validated once. Listeners also hear `server` when the document goes out of date or catches up, and `states` when
element states change. Tests run two users' browsers in Node on Vellum's real engine and `@emf-vellum/testkit`'s
in-memory server: Commit, out of date, Update as one batch with no reactions, a conflict resolved object by object
and for all, Sync and Checkout. Each conflict lists its values, mine and theirs, from Bindery's engine.

`vn-app` offers Checkout… (when the app sets `offline`), Share, Commit…, Update, Sync… and Resolve Conflicts… in the
File menu for a document kept on a server, with Bindery's icons once the app calls `setOfflineIcons`. Commit and Sync
ask for a message. A newer version on the server shows as "(out of date)" in the title and a note in the status
line. An Update or Sync that conflicts opens `vn-conflicts`: each object with its values, mine and theirs, a Keep
choice per object (theirs only, for an object another user deleted), Keep All Mine, Keep All Theirs, Resolve and
Cancel, which leaves the conflicts for Resolve Conflicts…. With the icons set, labels in the navigator, tables, form
and diagrams carry Bindery's overlays: new and changed at the top left, conflict at the top right, and out of date on
the root. The browser tests run vn-app on a stand-in for the engine in the page; the real engine is tested in Node.

`VellumServers` (from `@humanfactor/vernacular-web/vellum`) gives Bindery's engine what it asks for on real servers:
one sign-in per server, Vellum's merge engine in a Web Worker per project (`vellum-worker.ts`) with its local copy in
IndexedDB, the server's version events, and attachments. CI fetches Vellum's server from Maven Central
(`web/test/server/pom.xml`, at the version of `@emf-vellum/client`), starts it with `ServerLauncher` allowing the
test page's origin, and runs Librarian in Chromium for two users, each in a browser context of their own: Ana shares
a library and lets Bob commit to it, Bob checks it out, Ana's commit makes Bob's copy out of date until he updates,
and two conflicts are resolved, one keeping mine and one keeping theirs.

Librarian names its server with `?vellum=`, kept as its "Vellum server" preference, and then loads its Vellum code, a
chunk of its own, and offers Checkout… and Save On Server… (`VernacularDocument.saveOn`, sharing a copy of the
library in the browser as a new project) beside the offline actions, signing in through `vn-app`'s sign-in dialog.
The real-server tests also run the built Librarian: Ana saves her library on the server, Bob's Librarian keeps the
server from one visit to the next and checks it out, and Librarian without a server offers no offline actions. The
operators' guide (Vellum servers, Browser applications) covers serving an application beside a Vellum server.

### Stage 28: generated browser applications

Stage 16's generator writes a desktop application from a GenModel; stage 28 writes a browser one
from the same GenModel and Vernacular model file, so a team gets both from one model.

- **What it writes**: `main.ts` (engines, the model's packages, `vn-app`), an empty `behavior.ts`
  in the shape of the desktop's `<Model>Customization` (Behavior, initializers, value editors,
  importers and exporters, each with a comment on where code goes), `index.html`, a build script
  like Librarian's (copying the model folder and elkjs's worker), `package.json` and
  `tsconfig.json`. The starter model file is the one stage 16 writes, so both applications read
  one file.
- **The model**: `main.ts` loads the `.ecore` files and the model file when the page starts, as
  Librarian does, so the application works on dynamic EMF and `behavior.ts` uses `eGet` and `eSet`.
  No TypeScript classes are generated for the model, so changing it needs no regeneration.
- **Templates shared by two renderers**: the browser application's files are plain template files
  in one folder of the codegen bundle, with `{{name}}` placeholders and whole-line sections
  (`{{#vellum}}` … `{{/vellum}}`, `{{^name}}` for the opposite, and lists written once per item),
  not JET, since TypeScript renders them too; `${name}` would clash with the template literals of
  the TypeScript they write. A small Java renderer runs them in the codegen bundle; a small
  TypeScript one runs them in `web/`. A test has both write Librarian's application and fails if a
  single byte differs.
  Built: `web/src/generate/template.ts` is the TypeScript renderer; `web/test/generate.test.ts`
  generates from the GenModels the Java tests save in `snapshots/inputs` and compares the files, and
  the starter model file, with the Java generator's snapshots.
- **Where it runs**: as another generator in Vernacular's codegen bundle, so it runs from Eclipse
  (Generate Browser Application beside Generate Application) and through ModelForge in plain Maven
  (stage 18); and as an npm script, `vernacular-generate`, for teams without Java, which reads the
  `.ecore` and model file, and the GenModel if there is one, for names such as the model's prefix.
  Built: the `vernacular-generate` command of `@humanfactor/vernacular-web`, in `web/src/generate`,
  which reads a GenModel through Sapwood with GenModel's metamodel embedded in the package, or
  `.ecore` files alone with EMF's defaults, and writes starter model files as the Java generator
  does ([Generating](developers/application/generating.md#without-java)).
- **Packages**: a generated `package.json` names `@humanfactor/vernacular-web`, and through it
  Bindery's `@humanfactor/bindery-web` and, with Vellum, `@humanfactor/bindery-web-vellum`, by
  version. Today these are private and linked from a checkout. Stage 28 makes all three ready to
  publish on npm (public, built JavaScript with type declarations, package metadata, and a
  publishing workflow that runs only when started by hand), as stage 23 did for Maven Central;
  publishing stays the maintainer's step. Until they are published, the generator takes the paths
  of local checkouts instead and writes `file:` dependencies.
  Built: Bindery's `releng/npm/stage.mjs` and Vernacular's `web/scripts/stage-npm.mjs` build the
  packages into the form npm publishes (JavaScript with declarations, exports naming `dist/`,
  compatible `^` versions, and Vellum as optional peer dependencies of Vernacular's), CI installs
  them from their tarballs into an empty project, imports them and type-checks an app against them,
  and each repository's "Publish to npm" workflow publishes them when started by hand
  ([npm](contributing/npm.md)).
- **Vellum**: an option adds stage 27's offline support to what it writes: the optional server
  setting, the worker and the engine bundles in the build, as Librarian has them.
- **Model files**: the browser application reads its own `model/` folder's Vernacular model files
  if it has them, or else the desktop application's, or else starters written into its own, so a
  browser application never switches files under its user.

  Built: `BrowserApplicationGenerator` with its templates and their `files.txt` and
  `versions.properties` in `app.codegen`'s `browser` folder, Generate Browser Application in
  Eclipse, the `webProjectDirectory`, `webVellum` and `webCheckouts` settings, and ModelForge's
  `BrowserApplicationProject` in `examples/modelforge-librarian`
  ([Generating](developers/application/generating.md#generating-a-browser-application)).
- **Tests**: CI generates Librarian's browser app from its GenModel, builds it, and runs a short
  browser test that opens it, as stage 16's job does for the desktop.
  Built: `releng/browser-check`, after ModelForge in CI. It checks that `vernacular-generate`
  writes the same files as ModelForge, installs the application with the browser packages from
  their npm tarballs, type-checks and builds it, and in Chromium makes, saves, changes and reopens
  its document ([Building](contributing/building.md)).

## Browser Vernacular, part four

The browser shows everything the desktop shows, but some of the desktop's editing isn't there yet:
table cells, multi-valued features and drag and drop. Stage 29 brings them, and stage 30 brings
stage 19's history to documents on a Vellum server. They follow the rules of parts two and three:
the same declarations, code per platform in the same shape, and the agreement check where there is
something to compare.

### Stage 29: editing in the browser

- **Table cells.** `vn-table` edits cells in place, as the desktop's tables do:
  Enter, F2 or a double click starts editing a cell with the value editor the form uses for that
  feature (text, check box, choice list, date, number, or the application's own), Enter or Tab
  commits it as one undoable command, and Escape cancels. Cells whose feature conditional editing,
  an editing policy or `EditGuard` makes read-only don't start editing, and say why in their
  tooltip. The WAI-ARIA grid's keyboard navigation is unchanged outside an edit. A conversion's
  error stays in the cell, as it does in the form, until the text is fixed or the edit is cancelled.
  Built: `VernacularDocument.cell(column, row)` gives a cell's field, laid out as the object's form
  lays the feature out, and `Field.readOnlyReason` says why one can't be edited; `vn-table` edits
  in place and sends the reason to the status line through a `vn-status` event. `vn-tree-table`,
  since [stage 38](#stage-38-the-browser-catches-up), edits its cells the same way. A many-valued cell
  is edited in the form.
- **Multi-valued features.** A form field for a many-valued feature shows its values and opens an
  editor, as the desktop's multi-valued feature dialog does: values from the feature's choices (or,
  for a reference, the candidates the scope allows) on one side and the chosen values on the other,
  with Add, Remove, Up and Down, and text entry for data types. OK changes the feature in one
  command; values the feature refuses (uniqueness, bounds) are reported in the editor and keep OK
  disabled. Containment lists aren't edited here: their objects are added through New and removed
  through Delete, as on the desktop.
  Built: forms on both platforms now show changeable, non-containment many-valued features, by
  default and when a form layout names them (`Initialization.inForms` and `inForms`); the model
  file checker accepts them on a form and still refuses them on a wizard. On the desktop, the Form
  view's field shows the values with Edit..., which opens `FeatureValuesDialog`; in the browser,
  `vn-form`'s field opens `editValues`, the same dialog in HTML. On both, `Field.setValues` sets
  the values as one command and does nothing when they haven't changed. The agreement report now
  lists each class's form pages and fields, so the two platforms' forms stay in step.
- **Editing policies.** The desktop's drop, copy and paste policies, in TypeScript on `Interaction`,
  as on the desktop: `drop(eClass, policy)`, `copy(eClass, policy)` and `paste(eClass, policy)`, in
  the shape of `DropPolicy`, `CopyPolicy` and `PastePolicy`, and edit guards on the document with
  `addGuard(guard)`, as `VernacularCommands.addGuard` on the desktop. Without a policy, a drop or
  paste does what EMF's default commands do: a drop on an object moves or copies into the
  containment reference that can hold what is dropped, and a paste adds copies there. Each is one
  undoable command.
- **Drag and drop.** Objects dragged in the navigator move to the object they are dropped on, or
  are copied with Ctrl held; between two objects they are put in that place in an ordered
  feature. The drop target shows whether the drop is allowed and what it would do, and a refused
  drop says why in the status line. Objects can be dragged from a table onto the navigator too.
- **Cut, Copy and Paste**, in the Edit menu, the context menus and with the usual keys, within one
  document: Copy keeps copies made by the copy policy, Cut does so and deletes the originals through
  safe deletion (stage 26), and Paste adds copies into the selected object through the paste
  policy. Pasting between documents or tabs comes in
  [stage 38](#stage-38-the-browser-catches-up).

  Built: `web/src/policies.ts`, `clipboard.ts` and `drag-and-drop.ts` give the policies, an
  EMF-style copier, the clipboard and drop plans; `VernacularDocument` gains `planDrop`, `drop`,
  `copy`, `cut`, `planPaste`, `paste`, `addGuard` and `removeGuard`. The navigator takes drops, with
  a line before or after a row for an ordered place and Ctrl to copy (Ctrl and Shift to link),
  and a table row's label can be dragged onto it. Cut, Copy and Paste are in the Edit menu, the
  navigator's context menu and on Ctrl+X, C and V. A guarded object's fields are read-only, saying
  why.
- **Agreement.** The agreement report adds, for Librarian's library, what a drop and a paste would
  do (allowed or not, and the command's label) for a few fixed cases, from both cores.

  Built: Librarian has the same drop and copy policies on both platforms (`Library.createInteraction()`
  and `librarianInteraction` in `web/examples/librarian/behavior.ts`): books dropped on a writer become
  theirs, and a copied book has no ISBN. The report's "Drops and pastes" section gives, for four drops
  and two pastes, whether each is refused or how it is done, and the objects it changes or adds with
  each book's ISBN, each done and undone. It compares those rather than command labels, since the
  desktop's own drops keep EMF's label, "Drag and Drop". The comparison found that the browser
  refused two drops the desktop does, so the browser now falls back as EMF's `DragAndDropCommand`
  does: a drop that can't go on an object goes before or after it, one in the top or bottom fifth
  of a row that can't go beside it goes on it, and a move that can't be done copies when the drag
  allows copying.

### Stage 30: history on a Vellum server

- **Bindery.** Bindery's browser Vellum engine gives a shared document's history, as its Java
  engines do (ON-06): `history.getCommits()` lists the commits of the document's branch, newest
  first, with time, user and comment, or those that changed one object; `history.open(commit)` opens
  the document as of a commit, read-only; `commit(comment)` takes a comment. Vellum's client already reads a branch's
  history and a past version; this is a Bindery pull request first, then Vernacular's pin moves.
- **History panel.** `vn-history`, a tab beside Problems and Find in `vn-app`, lists the open shared
  document's commits, and the selected object's when one is selected, as the desktop's History
  view does; Whole model lists them all whatever is selected. Files have no History tab, and a
  document not yet shared says so in it.
- **Past versions.** Opening a commit shows the model as it was in a read-only tab of its own, with
  the same navigator, tables, form and diagrams, so the user keeps working in the current one.
  Closing the tab closes the version. While it is shown, the Edit and Diagram menus act on it, and
  the File menu still on the current document.
- **Compare.** Compare lists what changed between a commit and the current document, object by
  object and feature by feature, with the value editors' text, as the conflict dialog does, and
  choosing a row selects the object.
- **Commit comments.** Commit and Sync already ask for a message in the browser (stage 27), so there
  is no counterpart to the desktop's `Interaction.commitComment`; the History panel shows it.
- **Branches** (Switch, New and Merge Branch) are left for a later stage.
- **Tests.** Node tests against Vellum's test kit, and the real-server browser tests (stage 27)
  add a commit with a comment, its listing, opening it and Compare.

## The Vernacular Workbench

Everything an application varies is declared: the Ecore model, the Vernacular model file, annotations
and a little code. Writing those by hand works, but some of them are visual (icons, colors, wizard
pages and their layout) and most are easier to get right with a preview. The Vernacular Workbench is
a set of design-time tools for application designers and developers, with an editor for each point
of variability, starting with icons.

The rules for every workbench tool:

- **Design time only.** Applications ship what the workbench writes (SVG files and entries in the
  model file), never the workbench itself or its libraries. Design entries in the model file, such
  as icon designs, are read by the workbench and ignored at run time.
- **Files are the source.** Each tool edits files in the application's project, readable and
  reviewable in a pull request, and nothing lives only in the workbench.
- **Headless first.** Every generator runs from Maven and ModelForge as well as from the IDE, and CI
  can check that what is committed matches what the design files produce, as the JET templates'
  test does.
- **Eclipse plug-ins.** The tools are plug-ins for the Eclipse IDE, installed with the Oomph setup
  beside the GenModel and the model file they work on, in `com.humanfactor.emf.vernacular.workbench.feature`,
  which no runtime feature includes.
- **Built with Vernacular.** The model file is an EMF model, so the workbench is a Vernacular
  application whose domain is the model file: navigator, forms, tables, object actions, and drag and
  drop, with a preview of the application as it changes. A visual tool, such as the icon designer, is
  a value editor or a view inside it, not a tool of its own.

The foundation comes first (stage 31): the model file as naked objects, and an IDE editor for it.
Icons come next (stage 32), because EMF's generated icons are the same for every class, so they
can't tell entities apart. Visual editors for the other points of variability follow: forms and
wizards (stage 33); navigator tabs, grouping, labels, tooltips and decorators (stage 34); validation
rules (stage 35); and tables and diagrams (stage 37). Until then, the foundation edits them in its forms, and validation rules are edited in the `.ecore`.

### Stage 31: the workbench foundation

The model file's metamodel has edit providers and is all containment, so Vernacular can show it
today. Three things keep it from being good to use: it refers to classes and features by name, as
text, so a form offers text boxes where a developer wants to choose; it has entries only for what is
customized, so a class nobody has customized isn't there to find; and Vernacular's desktop shell has
one document per window, where an IDE has many open files.

- **Prototype first.** The first pull request opens Librarian's model file in a standalone
  Vernacular application, with only labels, forms and a navigator declared, and records what is
  awkward. The rest of this design is checked against it before the work goes on.
- **Names stay in the file.** Files go on referring to the model by name, never by reference, so
  Update to Current Model Version works as it does. The file's shape follows its [bounded
  contexts](#bounded-contexts).
- **References derived from the names.** The metamodel gains references that are derived and never
  saved, such as a class entry's `target`, an `EClass`, and a column's `target`, an
  `EStructuralFeature`. Reading one looks the name up in the application's model; setting one writes
  the name, as one undoable command. A name that isn't found is a problem, with the closest existing
  name as a suggestion. The metamodel embedded in the browser leaves these references out.
- **Pickers.** A derived reference offers the classes, features or enums that fit where it is. Text
  that isn't a single name gets a value editor with content assist: paths, conditions, label
  templates and object action values.
- **The application as the domain.** The navigator's root is an `Application`: every class,
  feature and enum of the model, customized or not, with its preferences and diagrams. These
  design-time objects have a metamodel of their own and hold no state: they are computed from the
  Ecore model and the model file. Customizing something creates its entry in the file, and Reset to
  Default removes it; both undo. A model of several packages has a file for each, and each package
  shows the name of its file.
- **Commands are object actions.** Customize and Reset to Default are actions of the objects they act on,
  so they are in every menu that shows one.
- **The IDE editor.** An editor for `.vernacular` files, each open file with its own document, undo
  history and dirty state. It reads the workspace's `.ecore` files and follows their changes,
  saves through the workspace so that the existing problem markers update, and asks before replacing
  unsaved changes when the file changes on disk.
- **Views without the application shell.** `ModelWorkbenchAdvisor` owns an application's File menu
  and its one document. Vernacular's views don't need it: a navigator given no document shows that
  of the editor used last, and the other views, Save, Undo and Find follow the same document. The
  editors hold the documents open, not the navigator, so the workbench asks about unsaved changes
  when a model's last editor closes. Applications gain the same freedom. Opening a past commit in a
  window of its own still takes the shell.
- **The perspective.** The Vernacular perspective arranges the editor, which has the form in it, with
  the navigator, properties, problems and preview. It is a convenience: the editor works in any
  perspective.
- **The preview.** Shows the application's navigator, a form and a table, over a sample document or
  objects made up from the model. It loads its own copy of the application's packages, so the
  settings being designed never mix with the workbench's own, and it runs no application code:
  values that come from a `Behavior` are shown as placeholders.
- **The text editor stays.** Open With > Text Editor always works, and a file with mistakes opens in
  the workbench with its problems listed. A fault in Vernacular must not stop anyone from repairing
  a file.
- **Hand-written files.** Saving through EMF drops XML comments and lays the file out again. The
  editor keeps the encoding, the line endings and the layout of what didn't change, writes nothing
  when nothing changed, and warns before saving a file that has comments.
- **Its own model file.** The workbench's presentation is a Vernacular model file too, checked by
  the same tools. In CI, `EditedFilesTest` opens Librarian's model file in the workbench, edits it with
  context menus and typing, saves it, and checks that only what it changed is different. It does
  the same to the workbench's own model files.
- **Bundles.** `com.humanfactor.emf.vernacular.workbench` holds the design-time model, its behavior
  and its own model file, with no user interface. `com.humanfactor.emf.vernacular.workbench.ui`
  holds the IDE editor, the perspective and the preview.
- **Later.** The workbench in the browser, for designers without an IDE, could share the design-time
  model and its model file, but it needs a way to reach the application's project.

#### What the prototype showed

The prototype opened a model file in a standalone Vernacular application, built with only what an
application developer has: a model file of its own, value editors in code, and two small subclasses.
Its test edited Librarian's file. The IDE editor has since replaced it, and kept its tests.

**What works as it is:** the tree with its groups, styled labels, order, tables, forms with
sections, undo, saving, required-value problems, and names offered for text. `ValueEditor.suggest`
already offers the application's classes and features for an attribute, so choices from a
`Behavior` aren't needed for that.

**Gaps in Vernacular:**

| Gap | What happens | Where to fix it |
|---|---|---|
| Settings don't change in open views | A label changed and registered again shows only in views made afterwards: `Presentation` keeps what it compiled | Done, on both platforms: live settings, below |
| One mistake refuses the whole file | Nothing registers until every mistake is fixed, so a half-typed condition would stop a live preview | Done, on both platforms: live settings, below |
| File problems don't say which object | `FileProblem` has a file and a message, so two wrong settings gave an empty Model Problems view | Done, on both platforms: problems on settings, below |
| Editors set in code reach one view each | The form, properties, tables and wizards are each given `ValueEditors`, mostly by subclassing | Done: one set of value editors, below |
| No suggestions for a list of names | A tab's references and a page's features are typed as text | Done: references from names, below |
| Computed values can't be edited | A `Behavior` could compute a class from its name, but not set it | Done, on both platforms: references from names, below |
| `^` misses some containers | A path from an abstract class that is only contained as its subclasses was refused | Done, on both platforms |
| A grouped object offers no New Child | With `groupReferences`, a class's menu has only New Sibling; its children are created from its groups | Done, on both platforms: [stage 34](#stage-34-the-navigator-and-labels) |
| Empty groups are always shown | A class has a dozen groups, most of them empty | Done, on both platforms: [stage 34](#stage-34-the-navigator-and-labels) |
| Tabs reach only the root's lists | A tab couldn't collect every class's wizards or diagrams | Done: the model's shape, below |
| A tree can't be organized by names | The view by class was a view in code, since its classes aren't objects of the file | Done: the application as the domain, below |
| What a model says can't change could be deleted | Delete, Cut and Move took objects out of a list that isn't changeable | Done, on both platforms |
| Code can't name an operation | `DisplayNames.setName` refused operations, so an object action kept the name made from the operation's, such as "Reset to default" | Done; the browser has no names set in code |
| Saving rewrites the file | Comments are lost, elements move and default values are left out | Done but for comments: the IDE editor, below |
| A new object isn't selected | New Child left the selection where it was, so the form didn't show what was made | Done: menus select what they make, as the browser did |

#### Bounded contexts

The model file is divided into bounded contexts. Each setting belongs to one context, and contexts
share only the names of the model's classes and features, and the language of conditions and paths.
The file format follows them: the root has a list for each context, and a class has an entry of its
own in each context that says something about it. Until now one `ClassSettings` held everything
about a class, so the tree had every concern under every class, and no navigator tab could show one
concern.

| Context, and its tab | What it decides | Entries in the file | What they hold |
|---|---|---|---|
| **Domain** (read-only) | What there is to present: packages, classes, features, enums | None: the application's Ecore model | |
| **Language** | What things are called | `ClassLanguage`, `FeatureLanguage`, `EnumLanguage` | `label`, `tooltip`, `displayName`, `pluralName`, `description`, literals |
| **Icons** | What things look like | `ClassIcons` | `image`, `decorators`, also of a reference's group; stage 32's designs and palette |
| **Navigation** | How users find things | `ClassNavigation`, `FeatureNavigation` | `tabs`, `showRoot`, `filters`, `hidden`, `groupReferences`, `hideEmptyGroups`; `grouping`, `partitioning`, `order` |
| **Forms** | How things are filled in | `ClassForms`, `FeatureForms` | `wizard`, `form`; `editor`, `readOnlyWhen` |
| **Tables** | How lists are shown | `ClassTables` | `columns`, `treeColumns` |
| **Diagrams** | How things are drawn | `ClassDiagrams` | `diagrams` |
| **Actions** | What users can do | `ClassActions` | `actions` |
| **Privacy** | What is about someone | `ClassPrivacy`, `FeaturePrivacy` | `private` |
| **Preferences** | What users can set | `PreferenceSettings` | |

Validation rules aren't a context: they stay annotations in the Ecore model ([stage 35](#stage-35-validation-rules)).

- **Aggregates.** A class's entry in a context, such as a `ClassForms` with its pages, is an aggregate
  that refers to the class by name. A change to one context never touches another.
- **Shared kernel.** The Domain context, conditions, paths and templates are shared by all, and
  belong to none.
- **Across contexts.** From a class in the Domain tab, a developer goes to its entry in any
  context, and sees which contexts customize it.

- **Run time is unchanged.** The loaders combine the contexts into the same `FileSettings` as before,
  so readers such as `Presentation` and `TableColumns` don't know about them.
- **No migrator.** Vernacular has no users yet, so files in the earlier shape are not upgraded and the
  format's version stays 1.0. This repository's files were converted.

**Two views of one file.** Developers think by concern and by class, so the workbench shows both, over
the same objects:

- **By context**, the navigator's tabs: every form of the application together, every diagram together.
- **By class**, a tree of the application's own model: every class and enum, customized or not, with its
  entry in each context below it. Customize adds an entry in a context that has none, as one undoable
  command. A name in the file that the model doesn't have is listed last, marked as not in the model.

Selecting an entry in either edits it in the same form. The IDE editor shows the file by
class, and the Vernacular Navigator by context. The tree by class is the [application as the domain](#the-application-as-the-domain), with features and what each class inherits.

#### Live testing

Changing a setting should show at once in the application being designed.

1. **In the workbench.** The preview follows each valid change. Registering Librarian's file again
   took about 3 ms, so it can happen on every change. `ApplicationPreview`, in the workbench's headless
   bundle, copies the application's packages and registers copies of the edited files on them; the
   Vernacular Preview view shows it. Placeholders are setting delegates on the copied features.
2. **In the running application.** An application started for development watches its model files and
   reloads them, keeping its open document, selection and unsaved changes. `FileReloader` does this,
   and `ModelWorkbenchAdvisor` starts it when Eclipse runs in development mode, as the IDE starts it.
3. **With real data.** The preview opens a document that the developer chooses, read-only, and shows
   objects made up from the model until then.

**Live settings**, which the preview builds on, are in both platforms' runtimes:

- **Open views follow.** Registering a package's files again, or removing them, tells listeners
  (`VernacularFiles.addListener`, and `onVernacularFilesChange` in the browser). `Presentation` and
  `Initialization` forget what they compiled from the files, and settings given in code stay. The
  navigator, tables, tree tables, forms, properties, selection views, Find and diagrams then show
  the change, keeping the selection, the expanded nodes, the page or tab showing, column widths
  and sorting, and where a diagram's nodes are.
- **Only its own model's files matter to a view.** In the IDE, the workbench's files and those of the
  application being previewed are registered side by side, so a change to one leaves views of the
  other alone, such as the form being typed in.
- **What is right applies.** `VernacularFiles.registerValid` (`registerValidVernacularFiles` in the
  browser) leaves out only the smallest thing a mistake is in: one column, field, decorator,
  filter, action, diagram or tab reference, or a page's condition. `FileSettings.getProblems()`
  lists what was left out. Loading an application's own files still refuses any mistake.
- **An open wizard doesn't follow.** It keeps the pages it was opened with.

#### Problems on settings

- **A problem names its setting.** `FileProblem` has the object in the file it is about, such as a
  column, and the feature that is wrong. `VernacularFiles.problems` (`vernacularFileProblems` in the
  browser) lists them without registering anything.
- **A document can check its whole model.** The file checker reads a file from its root, which no rule
  about one object can do. A `ModelCheck` in the document's `ValidatorRegistry` checks a whole model
  and returns problems on any of its objects. They join the rules' own, so the tree's overlays, the
  form and Model Problems show them.
- **Once for each command.** A document's validation now waits for a command to end, so a command
  that changes many objects checks each of them, and the whole model, once.
- **The two together.** `VernacularFileCheck` (`vernacularFileCheck` in the browser) is the file checker as
  a `ModelCheck`. With it, the workbench shows a misspelled feature on its column as it is typed.

#### One set of value editors

`ModelDocument.setValueEditors` gives a document its editors, and its editing domain carries them, as it
does the interaction. Forms, tables, the property sheet, wizards, operation dialogs, conflicts and
history find them there (`ValueEditors.of(domain)`), so nothing needs a subclass for them; the
prototype's form view is now Vernacular's own. A view given editors of its own keeps them. A generated
application sets them in `<Model>Customization.createValueEditors()`. The browser has no
registry of editors in code yet, only the names in the model file, so there is nothing to share there.

#### References from names

- **Beside each name, a reference.** A class, feature, enum or literal entry has a `target`; a column and
  a field have one for a single feature and none for a path; a navigator tab and a page have `targets`;
  a diagram's nodes and lines have `typeTarget`, `sourceTarget` and `referenceTarget`. They are derived
  and never saved, and the browser's copy of the metamodel leaves them out.
- **Computed by a behavior.** `FileReferences.addTo(behavior, described)` registers them, given a function
  that finds the application's model for a setting, since a file doesn't say where its model is. Without
  it they can't be read, and reading and checking files never needs them.
- **Choices fit the place.** Each offers what the file checker accepts there: classes without an entry in
  the same list, containment references for a tab, features a wizard can fill in for its pages, and the
  classes a node's path can reach. A new entry in a wizard is offered what fits where it will be.
- **Nothing is lost.** Picking writes the name, as one undoable command, and undo restores a misspelled
  one. Setting a list keeps the names in it that aren't found, after those picked. The picker shows
  the checker's problem with the name, and its suggestion.
- **Settable derived values.** Underneath is something any application can use, on both platforms: a
  `Behavior`'s derived value can have a function that sets it, and forms then edit it.

The workbench picks classes, features, enums, literals, tab references and page features this way. A
column or field can also be a path, so it stays text, with [content assist](#content-assist).

#### The application as the domain

`com.humanfactor.emf.vernacular.workbench` has a metamodel for the application being designed, whose objects
are the view by class:

| Class | What it is | What it shows |
|---|---|---|
| `DomainPackage` | A package of the model, and the file that describes it | `types`, `fileName`, `preferences`, and `unresolved`, the entries for classes and enums that the package doesn't have |
| `Application` | The package that the open file describes, itself a `DomainPackage` | `packages`, the model's other packages |
| `DomainClass` | A class, in the model's own order | `features`, `superTypes`, and `inherited`, such as "Label from Publication: {title}" |
| `DomainFeature` | A feature that the class declares | `type` |
| `DomainEnum` | An enum | `values` |

The last three classes are `DomainElement`s, with their `name`, whether they are `customized`, the `contexts` that
customize them, and their `entries` in the file.

- **No state of their own.** `ApplicationDesign.open(file, package, others)` puts the application beside the file in the
  document's resource set, in a resource that is no file, so commands and undo cover both and saving
  writes only the model file. All they say is derived by a `Behavior`, and follows the file
  whichever view or editor changes it.
- **Customize and Reset to Default** are object actions. Customize offers the contexts that an object has no
  entry in; for a feature, it adds its class's entry too if there is none. Reset to Default removes
  the object's entries, a class's features included, and an entry of the class that is left saying
  nothing. Each is one undoable command.
- **The model's parts are fixed.** They can't be deleted, cut, moved or added to, because the metamodel says
  their lists aren't changeable. Vernacular now follows that in any application, on both platforms.
- **Large models.** With 200 classes and 4,000 features, all customized, opening takes about 0.3 s and a rename
  about 0.04 s. The file is indexed once for each change, rather than searched for each object.
- **A navigator over another object.** `ModelNavigator` can show an object computed from the model instead of
  its root (`getNavigatedRoot`), put an object below one that only refers to it (`getTreeParent`), and set
  up its trees (`configureViewer`).

- **Several packages.** A file describes one package, so a model of several has a file for each. The tree
  starts at the open file's package, with the others below it, each with its file's name. Customize
  adds to the file of the class's own package, and a class says what it inherits from another package's
  file. A package without a file is shown and can't be customized.

The workbench opens the files that lie beside the open one and describe the model's other packages, in
the same document, so one Undo and one Save cover them all. It doesn't yet find them anywhere else in a
project, or create one for a package that has none.

#### Content assist

Text that isn't a single name is completed as it is typed: paths, conditions, label templates, a
feature's order and the values an action sets.

- **Completions are headless.** `TextAssist` gives the completions of a text at a caret, for the object
  being edited; `ValueEditor.withAssist` adds one to a text editor. Forms, wizards and the cells of
  tables and the property sheet then show them, so any application can complete its own texts.
- **They follow the parsers.** `ExpressionAssist` splits the text before the caret as `Condition`,
  `LabelTemplate` and the others do, and offers what they accept there. Its test takes valid texts
  and checks that each word in them is offered while it is typed. Where the text before the caret
  is wrong, nothing is offered, and the checker says why.
- **Each setting knows its class.** `ModelFileValueEditors`, in the workbench's headless bundle, has
  the class each setting is about: the entry's own, the rows' for a tree column, the values' for an
  order, and for a style in a diagram, its node's or its line's source.
- **The list doesn't hand anything over.** Accepting a completion is still typing. Escape closes the
  list and nothing else, and leaving the field by way of the list is one change.

Colors, and names of value editors and of code, stay plain text. The browser has no editor for
model files, so it has no content assist.

#### The IDE editor

`com.humanfactor.emf.vernacular.workbench.ui` opens `.vernacular` files in the Eclipse IDE.

- **One document for each file.** Any number of files can be open. Two editors of one file, and the
  tables opened from it, share its document, which closes when the last of them does. The settings'
  behavior is shared too: it finds the package a setting is about from the setting itself
  (`ApplicationDesign.describedBy`).
- **The workspace's models, on two threads.** The problem markers are computed in a job and the editor
  runs on the display thread. EMF fills in parts of a package when they are first asked for, so each has
  packages of its own (`WorkspaceModels`).
- **Changes from outside.** A file that changes is read again, keeping the selection and what is
  expanded. With unsaved changes the editor asks first, at once if the user is in it, or else when they
  come back. If they keep their changes, Save doesn't ask again. Renaming or moving the file is followed.
  Deleting it closes the editor, unless there are unsaved changes to keep.
- **Saving.** Only a file that was changed is written, so saving one of a model's files leaves the comments
  in the others. The encoding stays, and so do the line endings, which EMF takes from the workspace's
  settings unless told otherwise. A tag that says the same as before is written as it was, with its line
  breaks, the order of its attributes and the defaults it states (`TagLayout`). Comments are still lost.
- **Files that can't be read.** The editor says why, offers the text editor, and shows the file as soon as
  it can be read. A file whose model isn't in the workspace is shown by context, without names to pick.
- **No GenModel.** Nothing in a model file refers to one, so the editor reads only `.ecore` files.
- **What Vernacular gained.** The form can be part of an editor (`ObjectFormPane`), as can Undo that first
  takes back text being typed (`PartActions`), and a multi-line field is as tall as it should be.

#### Models of several packages

Cambium's library showed what a model of more than one package needs. Its patrons are `Person`s of
another package, nested in one version and in an `.ecore` of its own in another, and in the nested version
its books are a [feature map](developers/presentation/grouping.md#feature-maps). The tests of both
platforms use both versions.

| Gap | What happened | Now |
|---|---|---|
| `^` between files | `^(Library)` from a `Person` in a file of its own was refused: "Person is never contained" | Packages that use a package are found: loaded together, registered, or connected by a document or behavior |
| Behavior | Took effect only in the root's package and those nested in it | Takes effect in every package of the model that it registers something for |
| Diagrams | Could name only classes of the root's package | Name any class of the model, with its package's name where several have it |
| Filters and subclasses | The View menu, New menus and default tables looked in one package | Look in the whole model |
| The IDE's file checks | Read each `.ecore` alone | Read the workspace's models together |
| Feature maps | Their lists counted as computed: no creation in diagrams, no cleared references on deletion, and the raw map on forms. In the browser, copying a library took the original's books | Their lists are ordinary lists, and the map is never shown |

### Stage 32: icons

The icon tools come from three of the author's own projects, brought into Vernacular under EPL-2.0:
EMF-IconGen (an icon design model, its SVG generator and an SWT icon designer), Icon-Organizer (a
specification for a browsable, tagged library of SVG icons) and Palette-Generator (palettes and
color distance).

- **Icon designs.** An application's icon designs are kept in its Vernacular model file, beside the
  `image` each one produces. Every entry that shows an icon (a class, a group node, a partition, an
  object action, a diagram tool and a decorator) can hold an `icon` design, and the file holds the
  application's palette. A design is a shape (circle, square, pentagon, hexagon or octagon, with
  its fill, gradient, stroke and corner radius), a figure (one or two letters, or a figure from a
  figure set) with its own color, margins, and badges: small figures in the corners, called so
  because a decorator, unlike a badge, depends on a condition. A group's and
  a partition's are in the Icons section, on the entry of their reference; an action's and a diagram
  tool's are on the action, node or edge. The model file's metamodel gains
  IconGen's design classes for this (icon, shape, figure, badge, palette and color); IconGen's
  own containers (its icon generator and icon sets) aren't needed, since the model file is the
  container.
- **Generated defaults.** From the GenModel and the model file, the generator makes a design for
  every concrete class and every group and partition that has none. The figure is the name's first
  letter, or its first two when another target in the set already has that letter, so Book and
  BookOnTape differ. Colors come from the palette, and related classes share a color, in different
  shades: a family is a class's furthest ancestor that not most classes have. A class keeps its
  letters when others are added, since people know their icons. A group's design is its class's figure
  and color on a square, and a partition's is a lighter one, so a user sees what they hold; a group
  whose class's figure another group has gets letters from its own name. Actions and diagram tools
  get none: most need no icon, and a node's tool has its class's.
- **Kept edits.** Each design is generated until a designer changes it, and then customized.
  Regenerating adds designs for new targets, reports designs whose target is gone without deleting
  them, and changes only generated designs, as EMF's `@generated NOT` does for code.
- **Output.** For each design the generator writes `icons/<name>.svg` in color and
  `icons/<name>-disabled.svg` in grays, and sets the `image` of the design's entry in the model file. It never
  replaces an `image` that a person set to something else. Letters and figures are SVG paths, so
  the icons need no fonts. The browser shows SVG as it is. So does the desktop: SWT draws SVG at the size a
  display needs, 16 or 32 pixels, with its fragment `org.eclipse.swt.svg`, which
  `com.humanfactor.emf.vernacular.edit.ui` requires, so no PNGs are needed. Each file says that it
  was generated, and the generator never writes over one that doesn't.
- **Disabled icons.** Where the application shows something disabled, which is a menu item, it uses
  the `-disabled` image when there is one, and otherwise grays the icon. Read-only objects aren't
  shown disabled, so they keep their icons.
- **Palette.** The model file holds the application's palette, which generated designs take
  their colors from. The palette editor, a view after Palette-Generator, generates palettes around the colors
  to keep, offers ColorBrewer's, and edits colors by hue, saturation and lightness. Designs name colors, so
  a rename follows into them in the same command, and generated designs stay generated. The view says when
  two colors are too close to tell apart (by ΔE, including for the common kinds of color blindness),
  and when a color has too little contrast on a light or a dark background. That is advice and
  not a problem of the file: even ColorBrewer's Dark2, the default, has some of each. Icons that look the same, or do
  in grays, are a warning in the editor. None of it fails an application's `IconSet.check()`.
- **Icon designer.** A view of the workbench, after EMF-IconGen's designer: the whole set as a grid, the
  selected design at 16, 32 and 48 pixels and disabled, on light and dark backgrounds, and forms of its
  shape, figure, badges and margin, each change one undoable command. It has no tree of its own: the model file
  editor's tree has every class and its settings, and the two follow each other's selection. The Vernacular Preview is
  its preview of the navigator, and draws designs that aren't saved yet. Generating changes only the model file, as one
  command; saving the file writes the images, so undo never leaves an image without its design.
- **Icon library.** A view of folders of SVG icons, from Icon-Organizer's specification: thumbnails,
  names, categories and tags kept in each folder's `icon-registry.json`, with a source and a
  license for each icon, which can be given to many at once. The view filters by folder, category, tag and text. Dropping an
  icon on a design in the icon designer, or choosing Use for…, copies it into the application's `icons/` folder, sized as the
  other icons are, and makes the design a library design: it has a `library` with the icon's path, source and license
  in place of a shape and figure. Saving and generating write `icons/icon-licenses.txt`, which lists
  the licenses of the icons an application uses, and the editor warns of an icon whose license
  nobody has said. Unlike a drawn icon, the copy is made at once, as the model file alone couldn't make it later, so undo leaves the file.
  A library icon has no `-disabled` image; the platform grays it.
- **Problems.** The model file editor reports a design that can't be drawn, or whose class is gone. An image
  that saving will write isn't reported as missing. A target with no icon, and committed icons that don't
  match their designs, are in the Problems view since [stage 33](#stage-33-forms-and-wizards).
- **Headless generation.** A ModelForge and Maven goal generates the icons from the GenModel, the
  model file: `IconsGenerator` in the application generator's bundle. An application's test fails
  when its committed icons are out of date (`IconSet.check()`), with a property to rewrite them, as
  the JET templates' test has.
- **Bundles.** The icon design classes are in the model file's metamodel, in
  `com.humanfactor.emf.vernacular.model`. `com.humanfactor.emf.vernacular.icons` holds the
  generator and the palette checks, with no user interface. The icon designer is a view of
  `com.humanfactor.emf.vernacular.workbench.ui`, since it edits the file that the model file editor has open, and
  the palette editor and the icon library join it there.
- **Figures and licenses.** The letters are drawn from Jost and Inter (SIL Open Font License), as
  paths. The figure sets include Font Awesome 4.6's icons without its brands (SIL Open Font License; the CC BY 4.0 that later
  versions have isn't theirs), and the palettes include
  ColorBrewer's (Apache 2.0); NOTICE.md credits them.
- **Librarian.** Librarian has a designed icon set, generated and then customized, and the guide's
  icons page shows how to make one like it. It showed that a decorator's image has to say it is smaller
  than an icon, since the desktop draws it as large as it says: 8 pixels, as the browser does.
  Its test isn't run inside Librarian, which doesn't start while an image is missing.

### Stage 33: forms and wizards

A designer arranges a class's form and its new-object wizard on the form itself. The model file can
already say everything this needs (pages, sections, fields, conditions), so its format doesn't change. Three
loose ends come first.

**Loose ends**

- **Icons in the Problems view** (built). The workspace's problem markers have a target with no icon, and committed
  icons that don't match their designs, for applications that have icon designs. An application without any gets
  neither. A class that shows its superclass's icon has one. `IconSet.findMissing()` and `findOutdated()` find
  them, each with the setting it is about; `IconSet.check()`, for tests, is stricter. Files are checked again
  when an image below their folder changes, or a file beside them, whose palette they may use.
- **A diagram that closes while it refreshes** (built). A refresh of the diagram editor waits its turn on the
  display thread, and logged a `NullPointerException` when its document had closed by then. It does nothing now.
- **The preview shows the rest of the application** (built). New opens a class's wizard on the sample; diagrams and
  object actions show; and the rules in the model's annotations run, with their problems on the tree and
  the form. Actions that call an operation, and rules in code, need the application's code, so the preview
  lists them as not run. The diagram and its palette are now a `DiagramPane`, which the diagram editor and the
  preview share, so the workbench requires the diagram bundle, and GEF with it. A rule about a value that code
  computes isn't checked, since the preview has only a placeholder for it.

**The designer** (built)

The Form Designer is a view of the workbench, like the icon designer. It follows the model file editor's
selection, and shows one class's form or wizard in three parts:

| Part | What it shows |
|---|---|
| **The form** | The page as the application draws it, by the same `FormPageControl`, filled in with objects made up from the model. They are the designer's own, since a document open in the preview is read-only and Try needs to change them |
| **The outline** | Pages, sections and fields as a tree, and below them the features not placed yet |
| **The settings** | The selected page's, section's or field's own: title, columns, label, help, value editor, conditions, with [content assist](#content-assist) |

- **Arrange and Try.** In Arrange, a click selects a field or section, a drag moves it, and nothing is typed
  into. In Try, the form works as in the application, to see conditions show and hide things.
- **Hidden things can be reached.** In Arrange, a page, section or field whose condition doesn't hold is
  shown, marked with its condition. The application's form leaves it out, so this is an option of
  `FormPageControl`.
- **Each control knows its setting.** What a page is made from (`Page`, `Section`, `FieldLayout`) remembers the
  object in the file it came from, as a `FileProblem` does, so that a click on a control finds its
  setting. What is empty or has a mistake isn't drawn, and is only in the outline.
- **Without a window.** `FormDesign`, in the workbench bundle, finds a class's pages and makes the commands
  that change them; the view only shows and runs them.
- **Dragging.** A feature from the outline becomes a field where it is dropped; fields move within and
  between sections and pages, and sections are reordered; pages are, in the outline. A line shows where the drop goes,
  and staying on a page's tab shows that page. A field dropped on what isn't placed yet is taken off. A feature
  the form or wizard can't take is refused, by the file checker's own rules.
- **Without a mouse.** The outline does everything that dragging does, with Move Up and Move Down, Cut and
  Paste, New Page, New Section and Delete.
- **One command each.** A drop, rename or deletion is one undoable command in the model file's document,
  so Undo, Save and the preview work as for any other setting. The settings of something that has none in the file
  yet are behind a Customize button, which writes them.

**What the first edit writes.** Often there is nothing in the file for the page being shown:

| The class shows | The first edit |
|---|---|
| A default page, or one per category | Writes the pages as shown, then makes the change, as one command. From then on a new feature isn't added by itself: it is listed under the features not placed yet |
| Pages inherited from a superclass | Asks first: change them there, for every subclass, or copy them to this class |
| Its wizard's pages as its form | Asks first: change both, or give the form its own pages. Either question is asked once while the class shows |
| A page that lists `features` | Keeps the list for a reorder. A label, a second column or anything else a list can't say turns it into an untitled section |

Reset to Default removes a class's pages again.

**Limits.** Pages replaced in SWT (`WizardReplacements`) are code, which the workbench doesn't run, so the
designer shows the declared page. A `widget` that names an editor registered in code is drawn as the usual one,
with its name.

**Dragging over real text boxes and lists** was the risk, since they take the mouse for themselves, and differently
on each platform. In Arrange the page is disabled, so the mouse goes to the control it is in, and a click or drop is
found by the controls' bounds. A trial of this, a small SWT program, showed two things on GTK:

- A text box takes dropped text even while disabled, so what is dragged has a type of its own.
- A text box also keeps any other drop from the page, so every control on it is a drop target too.

CI runs on Linux only, where a test drags with the display's own mouse. The trial is to be run by hand on Windows
and macOS. If a platform doesn't allow it, dragging starts from the labels and section titles there, and the outline is
unaffected.

**Librarian** (built). `EditedFilesTest` arranges a book's wizard in the designer and gives its form pages of its own,
saves the file, and checks that only what changed is different in it.

### Stage 34: the navigator and labels

**Fixes in Vernacular**, on both platforms, in this order, since hiding empty groups would otherwise leave no way
to create the first object:

- **New Child on a grouped object** (built). The menu of an object whose references are grouped offers what its groups
  do, named by class. Where two references take the same class, the group's name is added. New Sibling still offers
  only what isn't in a group, since an object in a group gets its siblings from there.
- **Empty groups can be hidden** (built). `ClassNavigation` gains `hideEmptyGroups`, inherited by subclasses and off by
  default. A group appears with its first object, and goes when a filter hides its last one. While something is dragged
  that a hidden group would take, dropping it on the owner adds it there.
- **Group labels can say what they hold** (built). A group's `label` becomes a template on its owner, such as
  `Books ({books#})` or `Books[ ({overdueCount} overdue)]`, where `overdueCount` is a derived value of the
  library. It needs no new syntax, and it refreshes as labels do. A label without braces means what it did. Zero is a
  value, so a derived count that should say nothing when there are none is null then. New Child menus, which name a
  group apart from any object, use the reference's name instead of a template.
- **Decorators on groups** (built). `FeatureIcons` gains `decorators`, beside the group's image, with conditions on the
  owner, for the group's node: `any books: overdue`. They are in the icons context rather than in navigation, since they
  are what the group looks like, as a class's decorators are. A partition has no object of its own to ask, so partitions
  get neither.

**The Navigator Designer** (built) shows the application's navigator on the preview's sample or a document, live:

- It is one tree, with the tabs at the top, the lists on each below them, and then what the application shows. All tabs
  are in view at once, so a list can be dragged from one to another, which a folder of tabs would hide.
- Tabs are added, renamed and reordered in place, and a containment list is dragged onto a tab. Lists that no tab
  shows are under **Not in a Tab**.
- A list's group, partitioning and order are set from its node or anything in it, and a class's `hidden` and filters
  from any of its objects. What a setting hides shows gray in the designer and says why, so it can be undone there.
- It says where a setting comes from when it is inherited or the default, as the tree by class does. A
  superclass can be chosen to change the setting there.

**The label composer** (built) is a dialog for label, tooltip and group templates, opened from the setting's field: the
text with content assist, the features to insert, and the result for sample objects as it is typed, including one with
empty values. A decorator's condition is shown the same way: which sample objects meet it, on their icons. The other
conditions of a model file use the same dialog, without the icons. It works on the preview's copies, so nothing in the
file changes until it is accepted, and no code of the application runs: it names the values that are made up for that
reason. The button beside the field is a general value editor, `TextComposer`, which applications can use too.

**Incoming references** ("the loans of this book", when only a loan knows its book) are paths too: `~item` steps from
a book to the loans whose `item` it is. This stage was to decide whether they are worth their cost. They are:

- **Need.** Librarian has none: each of its references that a label would follow back has an opposite. Cambium's extended
  library does: `Loan.item` refers to a book that doesn't know its loans.
- **Cost of doing without.** The value in code depends on `^(Library).loans.item`, so every book watches every loan. With
  1,500 books and as many loans, setting that up took 1.7 seconds and 231 MB, and changing one loan updated all 1,500
  books. Both grow with the square of the size.
- **Cost of an index.** EMF's cross-referencer indexed 20,000 books and loans in 48 ms and 7 MB. Vernacular's own index
  covers only the references that some path follows back, so an application that uses none pays nothing.

A step is only for a stored reference with no opposite that isn't a containment, so there is one way to write each path.
The index covers what is loaded: a loan in a file that isn't loaded doesn't count until it is, and a shared model is
fetched whole to make it, which the documentation says to avoid. Asking a CDO server for the references instead is left
for when an application needs it.

**Librarian** (built). `EditedFilesTest` moves Librarian's writers to a new tab in the designer, composes a
group's label, changes the books' partitions and order, hides empty groups, adds a filter, and composes a label and a
decorator's condition, then compares the saved file with what it should be. The agreement report covers the label and
decorators of a group for each of the library's lists.

### Stage 35: validation rules

**Rules stay in the `.ecore`.** They are facts about the model that every application of it shares, so the
workbench edits the annotations in the project's `.ecore`, not the model file, and the generator and the browser go
on reading one place.

**Conditions as rules** (built). Declared rules check one feature. A class can also declare rules that a whole object must
meet, in the condition language of decorators, filters and forms. For a library whose books can be anthologies:

```xml
<eAnnotations source="http://www.humanfactor.com/vernacular/validation">
  <details key="authorKnown" value="author or anthology"/>
  <details key="authorKnown.message" value="Choose who wrote {0}."/>
  <details key="authorKnown.severity" value="warning"/>
  <details key="authorKnown.feature" value="author"/>
</eAnnotations>
```

- On a class, each key without a dot is a rule's name, and its value the condition that must hold. The rule's id
  is `library.Book.authorKnown`. Subclasses inherit it.
- `message` is required, because a condition doesn't say what to do about it; `{0}` is the object's label.
  `severity` is `error` unless it says otherwise. `feature` is where a form shows the problem; without it,
  the problem is the object's.
- Preferences (`$name`) are refused: whether a model is valid can't depend on who looks at it.
- `not` can stand before a comparison, wherever there are conditions. Librarian's first rule needed it: fiction has an author,
  `author or not category = Fiction`, and before that a condition could only list every other category.
- On a feature, `pattern.message`, `min.severity` and the like may now say a rule's own message or severity, since a feature
  with two rules has had to share one of each. `min` and `max` are one rule, under either key.
- Quick fixes, and anything a condition can't say, stay in code.

**Two changes underneath**

- **A bundle for the language** (built). Conditions, paths and the dependency engine are in
  `com.humanfactor.emf.vernacular.expression`, which needs only EMF's core, so that a server can validate without EMF.Edit.
  They were in `com.humanfactor.emf.vernacular.edit`, which re-exports the new bundle. `Condition.parse` reads a condition that
  can't use preferences, as rules can't; `Preferences.condition` reads one that can use the application's.
- **Rechecking what a rule reads** (built). `ValidationTracker` checks a changed object and its container again. A rule that reads
  `author.name`, or anything further away, would go stale, so the tracker follows a declared rule's paths with the
  dependency engine, as labels do. Rules in code can name their paths too, with `reading`. The browser needs none of this:
  its documents check the whole model after each command.

**Both platforms, and the generator** (built). `ModelRules` reads the new rules in Java and TypeScript, and the validation
generator writes them. The agreement report lists each rule's problems on Librarian's sample, and the mistakes in wrong ones, so
the platforms can't differ unnoticed. As for model files, `ModelRules` gains a way to leave out only a rule with a mistake; an application
still refuses any.

**The rules editor** (built)

- **A document of its own.** Edit Validation Rules, on a class, a feature or the `.ecore`, opens an editor for the
  `.ecore`'s rules, with its own Undo and Save, because it changes another file than the model file editor does.
- **Rules as objects.** It shows a rule as an object with a form for its kind (not blank, pattern, range, unique, condition).
  They have a metamodel of their own, `rules.ecore`, and `RulesResource` reads an `.ecore` as such objects and writes them back,
  so undo, Save and the checks are those of any document. It changes nothing else in the `.ecore`, and writes tags that
  didn't change as they were, as the IDE editor does. Comments are lost, with the same warning.
- **Nothing is dropped.** What an annotation says that isn't part of a rule, such as a misspelled key, is an object too, and is written
  back until it is deleted. An annotation whose rules didn't change is written as it was, whichever way it says them.
- **The `.ecore` open elsewhere.** A change on disk is read again, and asked about first when there are unsaved changes, as
  for model files. Keeping them doesn't undo the other change: saving starts from what is on disk and changes only the edited
  annotations. If a class or feature with edited rules is gone, saving is refused.
- **Models without an `.ecore` in the workspace** show their rules and can't be changed.
- **Generated models.** Generated package code has a copy of the annotations, so a running application sees a changed
  rule only after its model code is generated again. The editor says so when the `.ecore` has a GenModel.

**Running rules on a document** (built). The editor runs the rules, saved or not, against the preview's sample or a document that
the developer chooses, and lists how many objects each rule finds, and which, with their messages. Opening one shows
it in the preview. Rules in code don't run there, and it says so.

- **The preview's own objects.** `RuleRun` reads each rule for the preview's copy of its class or feature, so what it finds is what the
  preview shows, and opening it is exact. The Vernacular Rule Results view runs the rules again after each change to them or to
  the objects.
- **Without a model file.** Rules belong to the model, so they can be run before any application of it exists: the preview then
  shows the model without settings.
- **Every rule is listed**, also one that can't run: it has a mistake, or it reads a value that code computes, which is
  only a placeholder in the preview.

**Librarian** (built) declares that rule. CI changes it in the rules editor, adds one that reads another object, takes one away and
runs them on a library, with menus and typing alone, and compares the saved `.ecore` with what it should be.

**Not in this stage.** Keys from `eKeys`, their scope and what happens on a clash are designed in Bindery's
specification, for all engines together, and come to Vernacular in [stage 36](#stage-36-business-keys).

## Keys, designers and the browser

Three stages. The first finds two objects with the same business key when people work at once, after some loose
ends. The second gives the workbench's last two plain forms, tables and diagrams, a visual editor. The third brings
to the browser what it still lacks, business keys included.

### Stage 36: business keys

**Loose ends** come first:

- **The navigator when model files reload** (built). For a document with no root yet, the navigator put null among the nodes to
  expand again, logged an error and went back to its first tab. It leaves the root out now.
- **Waiting for Sync** (built). Sync waits while another user syncs, for 30 seconds by default, and nothing said so. It shows
  Bindery's waiting dialog, `EDocumentWaitMonitor`, after half a second, with Cancel. `OfflineEngine.sync` takes a monitor for
  it. After Cancel, the user's changes are still to be committed. Other users' may have come in already, as when Sync fails.
- **Who may use a document** (built). File > Access... lists who may read, change or administer a stored document, and lets an
  administrator change it, through Bindery's `EDocumentAdministration` (ADM-03). Vellum and EMFStore have it. Bindery
  doesn't on CDO, so the menu item isn't there. The server decides who may; a refusal is shown as it says it.
  `OfflineModels` has the same without a dialog: `getAccess`, `grant` and `revoke`. An engine's binding gives the dialog what is
  particular to its server (`getAccessNote`), such as that Vellum doesn't check user names. The browser has no dialog yet.

**Business keys** are what people tell objects apart by, such as an ISBN. Ecore declares them with a reference's `eKeys`.
Bindery finds and settles duplicates, for all its engines, as its
[specification](https://github.com/sdybiec/Bindery/blob/main/docs/spec/06-keys.md) says: keys, scope, how they are compared, what
an empty key means, and whether a duplicate is allowed, a warning, for the user to decide, or refused. A warning is the default.
Vernacular reads the same policy rather than one of its own:

- **Validation** (built). A reference with a key policy is checked by it, without a rule being declared. The problem replaces EMF's
  own for `eKeys`, which is always an error and counts empty keys, so there is one problem and the policy's severity: a
  warning for `warn`, an error for `conflict` and `reject`, none for `allow`. Generated validators report EMF's too, so
  `VernacularValidator` takes it out of what they report. It is off when structural checks are, as EMF's is. The problem is on
  the object whose list it is, as `uniqueBy`'s is. A key that is unique in the whole document has no such object, so there each
  object with it has a problem that names another, and a change under one root checks the others again.
- **`uniqueBy`** (built) still declares a rule of its own, with its message and severity. On a reference with `eKeys` it can be left
  out. One that names the same attribute as the policy takes the place of the policy's problem, so nothing is reported
  twice. That is only for what the rule finds. It compares values exactly, within one list, so if a policy ignores case or
  compares the whole document, what only the policy finds is still reported.
- **Which bundle** (built). `com.humanfactor.emf.vernacular.validation` needs only EMF's core, so the policy and its check are in a small
  Bindery bundle that does too, `com.humanfactor.emf.bindery.keys`. An open document gives validation, forms and wizards the settings in
  its options that it gives Bindery's engines, `OPTION_KEY_SETTINGS`, which can only tighten the model's. A shared project's
  own settings can loosen them as well. No Bindery engine reads those yet; when one does, the document will pass them on too.
- **As it is typed** (built). A form and a new-object wizard check a key against the other objects of the list, and show the
  problem on the field, before there is a conflict. Only `reject` keeps Finish disabled. A wizard checks at each keystroke. A
  form does when the field is left, since that is when it changes the model, and it leaves a key that is unique in the
  whole document to validation, which already compares it after each change.
- **The conflict dialog** (built) is followed by a second one, for objects that share a key: which list they are in, the key,
  and mine and theirs side by side, with Keep All, Keep Mine or Keep Theirs for each. It is a dialog of its own, not a second
  list, because resolving conflicts brings other users' changes in, and those can make duplicates. It says that references to a
  removed object will point to the one kept, and that those in documents that aren't open will break. Nothing is chosen for the
  user. The same dialog opens after a Commit that the policy stops, and after Save on an online CDO model, which commits too.
  Keep All isn't offered under `reject`. Undo and Redo stay on, since the choice is a command and changing a key settles it.
- **The rules editor** (built) gets a reference's key policy: its `eKeys`, and the annotation's settings. It writes both to the `.ecore`, and
  shows what a setting is when nothing is written. A policy is an object of its own below the reference, not a kind of rule, since it has
  no message, and its severity follows from what a duplicate means. Details of the annotation that aren't about keys
  stay as they are. Running the rules finds duplicates too, also where a `uniqueBy` reports them. A project's own settings are the
  server's, so they aren't edited here.
- **Keys without `eKeys`** (built). Declaring `eKeys` also changes saved files: EMF then writes references to objects without an ID by their
  keys, which break when a key changes, and which Sapwood 0.5.2 can't read. The annotation's `key` gives the same check and leaves
  files alone. The rules editor offers both and shows how saved references are written.
- **Librarian** (built) declares a library's books to be keyed by ISBN, with the annotation for that reason, and its test on a Vellum
  server has two people add the same book.

**Order.** Vellum's merge has to let its caller turn its own question off first, then Bindery's bundle and the Vellum engine, then EMFStore.
Vernacular follows by moving its pin. CDO's server check waits for a prototype, and nothing here depends on it.

**Not in this stage.** Combining two objects into one. Bindery leaves it for later, because each value that differs has to be
asked about.

### Stage 37: tables and diagrams

Two more designers for the workbench, built as the Form Designer and Navigator Designer are: on the preview's sample or a document,
following the model file editor's selection, each change one undoable command in the model file, and everything that a drag does
also possible with the keyboard.

**The Table Designer** (built) shows a class's table with its own columns, live:

- **On the table.** Drag a header to reorder a column, and its edge to set its width. Drag a feature from the list of what isn't
  shown to add one, and a column onto that list to remove it. A header can't be dragged off the table, as was first planned: the
  platforms move headers themselves, and only within the table.
- **Width and alignment** are new in the model file. A column there says only what it shows, so `Column` gains `width` and `alignment`,
  read on both platforms. A width that the user has set, which `saveState` keeps, comes first. GTK stretches a last column to the
  table's edge, which isn't the user's doing, so neither the tables nor the designer keep that.
- **Columns that aren't a feature.** A path (`author.name`) and the label column are added and changed in the settings, with content
  assist. A computed column is made in the application's code, which the workbench doesn't run and the file doesn't name, so the designer says
  that it can't show any.
- **Tables and tree-tables.** A switch shows `treeColumns` for a root's class, on the tree, where the first column holds the tree.
- **The first edit** of a class that has no columns in the file writes those it shows, and Reset to Default removes them, as in the Form
  Designer. Columns inherited from a superclass are changed there or copied, asked once.

**The Diagram Designer** (built) shows a declared diagram, drawn by the `DiagramPane` that
applications use:

- **On the diagram.** Selecting a figure selects its node or edge declaration, not the object. Its shape, size, colors, line and
  arrow are set beside it, and every figure of that kind changes.
- **What is on it.** The outline lists nodes, nested nodes and edges, and what could be added: the containment lists that can
  be reached, and the references between the classes shown. Adding an edge asks for no more than its reference when
  that is enough. A reference whose opposite is on the diagram isn't offered, and deleting a node also deletes the edges that no
  other node could carry, since the file checker would refuse them.
- **Conditions.** Styles by condition open the label composer's condition dialog, which shows the objects that meet it.
- **The palette** is shown as users will see it, and each tool's name and icon are set there: clicking a tool selects its node or edge. The
  name is a new setting, `toolLabel`, on the desktop and in the browser. A new icon starts from the class's.
- **Positions aren't designed.** They belong to each user, so moving a figure in the designer changes nothing in the file. The layout is a setting.
- **A new diagram** starts from a class: its containment lists as nodes, and the references between them as edges, but for derived ones. Of
  two opposites, the one that can be changed is the edge.

**Both are headless underneath.** `TableDesign` and `DiagramDesign`, in the workbench bundle, make the commands, as `FormDesign` does, and
refuse what the file checker would.

**Librarian** (built). `EditedFilesTest` moves, sizes, swaps and retypes the columns of Librarian's books, and gives a library
a tree-table of its own. On its diagram it changes a shape and a line, names a tool, hides another, designs an icon for a third, adds a
style by condition, and makes a second diagram. It uses menus and typing alone, then compares the saved file with what it should be.

### Stage 38: the browser catches up

- **Tree-tables.** `vn-tree-table` shows a containment tree with columns, from `treeColumns`, which the browser already reads. It is a
  WAI-ARIA tree grid. Its tree is the navigator's and its cells are `vn-table`'s, with the same editors, so neither is written twice.
  Built: `TreeTableElement` extends `NavigatorElement`, so it has the navigator's groups, partitions, menu, dragging, and Cut, Copy and
  Paste, and draws its rows with `Cells`, which `vn-table` uses too. `AppElement.openTreeTable(object)` opens one in a tab, as
  `ModelTreeTableEditor.open` does on the desktop, and Edit's commands act on the row chosen in it. When a new value moves an object
  to another partition, the tree expands to keep its row in view. Neither browser table sorts by its headers yet.
- **Pasting between documents and tabs.** Copy also puts the objects on the system clipboard, as XMI, and Paste reads them back in another
  document or tab whose model has their package. The paste policy decides, as it does within a document. A reference to an object that
  wasn't copied can't be kept in another document, so it is left out, and the status line says how many were. Where the browser
  refuses to read the clipboard, Paste works within the page as now. What is read is data from outside: it is parsed as a
  document would be, never run, and refused if it isn't objects of that model.
  Built: `Clipboard.text` is the copies as XMI and `VernacularDocument.receive(text)` takes another document's, so both work without
  the user interface. Values of password features are left out of the text. Within its own document, Paste uses the copies themselves,
  which keep references to objects that weren't copied. Ctrl+V needs no permission, because the browser gives the page what is on the
  clipboard; Edit > Paste has to read it, which the browser may ask about or refuse. A page can't tell what another tab copied
  without reading it, so Paste is then enabled wherever the selected row can change, and the status line says why if nothing can be
  pasted. In a tree without rows, as in a new document, Paste goes into the document's root.
- **Business keys.** Bindery's browser packages get the same policy, check and conflicts in TypeScript, then `vn-conflicts`, forms and the new-object wizard show
  them. Example models with expected results test both implementations, and the agreement report lists Librarian's duplicates.
  Built: `web/src/keys.ts` finds a document's duplicates and a field's taken key, with the desktop's messages. `keySettings` in a
  document's customizations is what `OPTION_KEY_SETTINGS` is on the desktop. `VernacularDocument.keyConflicts()` and
  `resolveKeys(map)` pass on Bindery's, and `<vn-conflicts>` asks which objects to keep, choosing nothing for the user. The worker
  leaves duplicate keys out of Vellum's own merge, so a list whose policy only warns is merged without a question. The agreement
  report has a library with two books of one ISBN, and lists what the forms and a new book's wizard say of each.
- **Librarian.** The browser's Librarian needed no code for these, except that no menu opened a tree-table.
  Built: `<vn-app>` has a View menu with Open Tree-Table, for the selected object if anything is below it and otherwise for the
  document, and Close Tree-Table. Librarian declares no `treeColumns`, so it shows the default ones. The agreement report compares
  them, and a test of the built application opens one, pastes a book in a second tab and gives two books one ISBN.
- **Sapwood.** Files with references into a keyed list need the fix that reads and writes their paths as EMF does. It is on Sapwood's main
  branch but not in 0.5.2, so the keys part waits for a version on npm. The rest of the stage doesn't.

## History, a larger example and combining duplicates

Three stages. The first closes gaps that a larger application would meet at once. The second builds that application, to
find out what Vernacular still lacks for real use and with a lot of data. The third adds the choice that business keys left out.

### Stage 39: history beyond CDO, and the browser

**History on the desktop.** The History view, past versions and Compare were written for CDO models, but `ModelDocument.getHistory()`
and what opens a past version know nothing of CDO. Bindery's Vellum and EMFStore engines keep history now, so only the views have to move:

- **Where.** `HistoryView`, `HistoryComparison` and `ComparisonDialog` go from `cdo.ui` to `app.ui`, with File > History. An
  application without a server doesn't show the command, since its documents have no history. There are no users yet, so the old
  names aren't kept.
- **What differs by engine.** Branches stay CDO's: New Branch from This Commit shows only for a document that has branches. A model
  that was never shared has no history yet, and the view says so. Vellum and EMFStore list the versions up to the one the
  local copy has, so newer ones appear after Update.
- **Not reachable.** Each list asks the server, so without it the view keeps what it shows and says why it can't refresh.
- **Commit comments.** Commit and Sync ask for one, as Commit on CDO does, through `Interaction.askCommitComment`.

Built: as designed, with one addition. Listing one object's commits on Vellum asks the server once for each version, on every click in
the navigator, so the view has a Follow the Selection setting, which starts off for local copies and on for models worked on online.
`DocumentListener.committed` tells the view when to list again, since Save on a local copy commits nothing. `DocumentActions` holds File >
History, so an application with both kinds of server shows it once.

**Sorting in the browser.** Clicking a header of `vn-table` or `vn-tree-table` sorts by it, and again reverses, as on the
desktop. A tree-table sorts the children of each node. Numbers and dates sort as values, not text, empty cells come first, and ties
are broken by the columns sorted before. The header has `aria-sort` and is reached with the keyboard. Sorting is the
view's own: it changes nothing in the document. The agreement report compares sorted columns on both platforms.

**Group icons.** The browser shows the icon that a group declares, but nothing for one that declares none. It gets the folder that the desktop shows.

Built: both as designed. Partitions with no icon of their own get the desktop's stack of rows too. Comparing sorted columns in the
agreement report found two mistakes on the desktop, which are fixed: an enumeration sorted by its text unless its classes were
generated, and a tree-table collapsed the partitions of a group that sorting moved. Spaces at the ends of a text, which Java and
the browser order differently, count on neither.

**Accessibility.** The target is WCAG 2.2, level AA.

- **Checked automatically.** The Chromium tests run axe-core over every view, menu and dialog, in both themes. A violation fails
  the test. axe-core is a development dependency only (MPL-2.0), and isn't shipped.
- **By keyboard.** A test does Librarian's main tasks without a pointer: opening, creating, editing, moving, deleting, resolving a
  conflict and drawing a line in a diagram. What can only be dragged today gets a command.
- **What a tool can't tell.** Whether a screen reader's words make sense needs a person. A page in the documentation lists the steps
  to try with NVDA and VoiceOver, and says which haven't been tried.

**Dark theme.** The elements take their colors from custom properties such as `--vn-text`, each with a light value written where it is
used, in about 110 places. The values move to one sheet, with a light and a dark set. `color-scheme` follows the system, and
`theme="light"` or `theme="dark"` on `<vn-app>` fixes it. An application that sets a property wins in both. Icons drawn from designs
keep their colors, and the check measures their contrast on both backgrounds. A diagram's declared colors are the application's
own, so in the dark theme a diagram keeps a light canvas unless its colors are declared for both, which is left for later.

Built: as designed, in `web/src/ui/theme.ts`. A test checks the contrast of text on every background it is used on, in both
themes. It found three light colors too faint on a selected row, which are now a little darker.

Built: as designed. The first run of axe-core found these mistakes, now fixed:

- the Problems table held its summary, which a grid can't
- two attributes were set on elements that can't have them, for read-only fields and for fields with several values
- the diagram's 100% button had a name that differed from its text
- Find's check box and radio buttons were too small a target
- a table cell being edited was a second stop for Tab, around its own editor

Writing the tests found another: clicking Finish right after typing did nothing if the value brought a message, which moved the button
from under the pointer. What could only be dragged, an object in the navigator and a node in a diagram, has the commands
**Move To…** and **Move Node…**, which work with clicks too. The first node of an empty diagram can be made from the keyboard. The
steps for a screen reader are in the [user guide](guide/accessibility.md). They haven't been tried.

### Stage 40: a larger example

Librarian is small on purpose: three classes and a few books. This example is a public library with branches, staff and loans, and about
30,000 objects. It is designed in the workbench, as an application developer would, and what gets in the way is fixed in Vernacular.

**The model** is new, based on Cambium's two library models, with a package for each bounded context, which become the navigator's tabs:

| Package | Classes | What it exercises |
|---|---|---|
| Catalog | Work, with books and recordings, and Writer | Inheritance, 22,500 books in one list, a feature map of mixed items |
| People | Person, Employee and Borrower | A class shared by contexts, a manager reference between employees |
| Circulation | Branch, Copy and Loan | Dates, derived values such as overdue, rules across packages |

A library contains branches, and holds the three contexts' objects. The names are settled with the model. It has generated code on
the desktop, which Librarian doesn't, and is dynamic in the browser.

Built: the example is called **Athenaeum**, in `examples/com.humanfactor.emf.vernacular.examples.athenaeum.model`. Its model is four files, one for
each context and `athenaeum.ecore` for the library that holds them. What differs from the plan, and why:

- **The feature map is in reading lists**, which mix books and recordings in one order. The catalog's 22,565 books are an ordinary list,
  since EMF takes seconds to open a list of that length kept in a feature map ([Feature maps](developers/presentation/grouping.md#feature-maps)).
- **People is what the others share.** Writers are people too, and the days in Circulation are its `Date`, a `LocalDate`. The packages refer to each
  other in one direction only: Catalog to People, and Circulation to both. A borrower's loans are found by going back from the loans.
- **Rules across packages** are conditions: a loan's `not copy.work.referenceOnly`, and `returned or not borrower.blocked`.
- **Derived values** are written by hand in the generated code: a writer's `workCount`, a copy's `onLoan` and a loan's `overdue`. That one
  changes overnight, without any change to the model.

**The data.** Cambium's test data has 22,565 books and 7,204 writers from Project Gutenberg's catalog. Project Gutenberg's pages offer that
catalog for reuse but name no license for it, and other sources contradict each other, so **it doesn't go in this repository**:

- **A script** converts a copy that the developer has, and makes up employees, borrowers and loans. The same seed gives the same file.
- **Without a copy**, the script makes up the books and writers too, with the same counts and the same uneven spread: over a third of the
  titles begin with T, mostly for "The", hundreds are used twice or more, and most writers have one book but a few have hundreds. CI uses this.
- **The demo** on the documentation site has a small made-up library.

Built: `data/athenaeum.py` in the model's bundle, in Python as the build's other scripts are. It writes 33,900 objects in under a
second: the books and writers, and by default 300 recordings, 522 borrowers, 60 employees, 40 reading lists, and 8 branches with 2,000 copies and
1,200 loans. Converting Cambium's file also joins titles that are broken into lines, and repairs a few with damaged accents.
`small.athenaeum`, with 627 objects, is made by the script and checked in, for the demo and for tests. Java's generated code and the browser both save it
exactly as the script wrote it.

**Speed.** Everything is measured before anything is changed, on both platforms, with the generated data:

| Measured | Limit to aim for |
|---|---|
| Opening the document until the navigator shows | 5 seconds |
| Expanding a list, or a partition of it | 0.5 seconds |
| Typing in a form until every view has followed | 0.1 seconds |
| Find through the whole document | 2 seconds |
| Checking the whole document | 5 seconds, without blocking the window |

The limits are for the machine CI runs on, and may change once there are measurements. CI fails at twice a limit, since its machines
vary. The likely work, to be confirmed by measuring:

- **Desktop.** Tables and trees make an item for every row, and refresh all of them on a change. They would make rows as they are shown,
  and refresh only what a change touches.
- **Browser.** Tables and trees draw every row. They would draw those in view, and still tell assistive technology how many there are.
- **Partitions.** `firstLetter` leaves over 8,000 books under T. It could skip a leading article, by language, and split a large letter further.
- **Validation** would go through the document in the background, a part at a time.

Measured, before any change, on a cloud machine with 4 cores (Athenaeum's made-up library; milliseconds, the middle one where a step is repeated):

| Measured | Limit | Desktop | Browser |
|---|---|---|---|
| Opening the document until the navigator shows | 5,000 | **5,670** | 890 |
| Expanding a list (books or writers, into their letters) | 500 | **1,520** | **550** |
| Expanding the largest partition, 8,000 books under T | 500 | **1,520** | **850** |
| Selecting a book until the form shows it | 500 | **34,240** | **5,090** |
| Typing in a form, with the navigator and form open | 100 | **5,890** | **2,020** |
| Typing in a form, with the table, Find and Problems open too | 100 | **6,110** | **13,170** |
| Showing a table of every book | 500 | **5,850** | **4,220** |
| Finding text through the whole document | 2,000 | 240 | 190 |
| Finding a word that thousands of books have | 2,000 | **2,010** | 910 |
| Checking the whole document, with every view open | 5,000 | 1,060 | 3,920 |

Those in bold are over their limit. Selecting and the table weren't in the plan, but are what people do most. `SpeedTest` and
`npm run test:speed` measure these in CI. A step over its limit has a ceiling of about twice its time here for now, which the pull request that makes it
faster lowers, to twice the limit in the end. Where the time goes, from profiles of both:

- **The form offers every writer.** A book's writer is a drop-down of 7,204 choices. Filling and laying it out takes nearly all of the 34 seconds on the
  desktop. A list this long needs a field that searches as one types, which wasn't in the plan.
- **One change rebuilds the tree.** Any title may change the order and the letters, so both platforms sort all 22,565 books again and work
  out every label on the way, several times over on the desktop. A change needs to move only the row it touches.
- **Every row is made**, as expected, in the desktop's tables and trees and in the browser's.
- **A browser cell makes a form** to ask whether it can be edited: over a third of the time to show the table. A class can answer that once
  for all its rows, unless a condition decides.
- **Selecting in the browser draws the table more than once**, since its rows, caption and selection are each set and each draw it.
- **Finding and checking are fast enough**, or nearly so. Checking still holds the window, for a second on the desktop and four in the browser.

Built, on the desktop. Each step now meets its limit, on the same kind of machine (milliseconds, the middle one of three runs):

| Measured | Limit | Before | Now |
|---|---|---|---|
| Opening the document until the navigator shows | 5,000 | 5,670 | 2,130 |
| Expanding a list (books or writers, into their letters) | 500 | 1,520 | 25 |
| Expanding the largest partition, 8,000 books under T | 500 | 1,520 | 285 |
| Selecting a book until the form shows it | 500 | 34,240 | 120 |
| Typing in a form, with the navigator and form open | 100 | 5,890 | 70 |
| Typing in a form, with the table, Find and Problems open too | 100 | 6,110 | 55 |
| Adding a book, and undoing it (new here) | 500 | 4,650 | 115 |
| Showing a table of every book | 500 | 5,850 | 175 |
| Finding text through the whole document | 2,000 | 240 | 365 |
| Finding a word that thousands of books have | 2,000 | 2,010 | 215 |
| Checking the whole document, with every view open | 5,000 | 1,060 | 390 |

- **A field that searches** takes the place of a drop-down with more than 200 choices, in forms, wizards, the property sheet and table cells
  ([Many choices](developers/presentation/properties.md#many-choices)).
- **A change moves only what it affects.** The navigator keeps how it arranged a list, with each value's label and place in the order. A
  retitled, added or removed book is placed into that, and only its row moves. More than ten rows out of place in one letter, or a new letter, still
  refresh as before.
- **Tables make rows as they are drawn**, those of Find included. Trees still make every row of a list that is expanded, since JFace
  can't sort or filter a tree that makes its rows as they are drawn; what took the time was measuring each row's height, and they now all have one height.
- **Letters weren't split**, nor articles skipped: expanding 8,000 books is quick enough. Both may still be wanted for finding one's way.
- **Checking still holds the window**, for under half a second. Going through the document in the background, as planned, isn't worth its cost at that.
- **Adding a book wasn't measured before.** It took nearly five seconds, since the library, its group and each letter all refreshed every row.

Built, in the browser, on the same kind of machine:

| Measured | Limit | Before | Now |
|---|---|---|---|
| Opening the document until the navigator shows | 5,000 | 890 | 830 |
| Expanding a list (books or writers, into their letters) | 500 | 550 | 30 |
| Expanding the largest partition, 8,000 books under T | 500 | 850 | 30 |
| Selecting a book until the form shows it | 500 | 5,090 | 60 |
| Typing in a form, with the navigator and form open | 100 | 2,020 | 80 |
| Typing in a form, with the table, Find and Problems open too | 100 | 13,170 | 90 |
| Adding a book, and undoing it (new here) | 500 | not measured | 130 |
| Showing a table of every book | 500 | 4,220 | 40 |
| Finding text through the whole document | 2,000 | 190 | 180 |
| Finding a word that thousands of books have | 2,000 | 910 | 135 |
| Checking the whole document, with every view open | 5,000 | 3,920 | 370 |

- **Lists of more than 200 rows draw those in view**, and a few beyond, in tables, trees, tree-tables, Find and Problems. The focused row and one being
  edited stay drawn when they are scrolled away. Assistive technology is told how many rows there are, and which one each is.
  The browser's own search in the page only sees the rows that are drawn; Find sees them all.
- **The same field that searches** as on the desktop, in forms, wizards, table cells and the dialogs that ask for an operation's arguments.
- **A long list stays arranged.** The navigator notes what its order, labels, filters and partitions read, and looks again only at the
  values that changed. Code that doesn't say what it reads is still asked about every value.
- **Checking and Find's refresh run in slices** of a few milliseconds, so the page stays usable meanwhile. In a large document, Problems and
  Find's matches therefore follow a moment after typing, later than the time above, which ends when the form, navigator and table are drawn.
- **Typing is close to its limit.** Over a third of it is Sapwood's: a command goes through every object of the document to record what it changes.

CI now fails at twice the limit for every step on both platforms.

**Settings.** Each package has a model file, `model/<package>.vernacular`, begun for these measurements with labels, tabs, letters and the
table's columns. The application is designed from them in the workbench.

**Finding the gaps.** Each one found is listed here with what was done, as stage 31's prototype did for the workbench. A small one is fixed in the
pull request that met it, a large one gets its own or waits for a later stage.

Built: the desktop application, in `examples/com.humanfactor.emf.vernacular.examples.athenaeum`. Its names, tabs, icons, forms, wizards,
tables, filter, simple actions and staff diagram are in the four model files. They were made in the workbench's editor and designers, and then the
icons' pictures, the columns' widths and a few details were written in the files. One class, `Athenaeum`, has what model files can't say: that a loan
starts today, what may be lent and to whom, Return and Renew, and what dropping a work does.

| Found | What was done |
|---|---|
| Twelve settings had no field in the workbench's editor, such as a feature's name and whether to hide empty groups. Their classes showed another's form | They have forms, and a test checks that every setting is in one |
| A tab showed its lists in the model's order on the desktop, not in the tab's, which the browser follows and the Navigator Designer changes | The desktop follows the tab's order |
| A reading list showed the works it only refers to as its children on the desktop, and offered to create some in it, because they are in a feature map | Only what a feature map contains is shown and created, as in the browser |
| A loan becomes overdue at midnight, but nothing in the model changes, so nothing was refreshed | On the desktop, computed values are computed again when the day changes ([Values that aren't in the model](developers/presentation/behavior.md#values-that-arent-in-the-model)) |
| É had a letter of its own after Z | An accented letter goes under the plain one, unless the user's language has two letters, on both platforms |
| Adding a book could take four seconds on Linux, in some runs and not in others. Each label update set the row's colors again, and GTK then measured every row open below it. What makes GTK do so in one run and not in another wasn't found | Only colors that changed are set |

These wait:

- **Where a new object will go.** A new loan's wizard offers the copies of every branch, on both platforms, since code that narrows the choices isn't told
  which branch the loan is for. Code that gives initial values is.
- **The order of a reading list.** Its form edits its books and its recordings as two lists. The one order they share can be neither seen nor changed.
- **Yes and no in tables** are shown as `true` and `false` on the desktop. A check mark would be easier to read.
- **A number nobody knows**, such as a writer's year of birth, is stored as 0, and forms and tables show it as 0.

Built: the application in the browser, in `web/examples/athenaeum`, from the same four model files. One script, `behavior.ts`, has what the class `Athenaeum`
has, and the three derived values. It found more:

| Found in the browser | What was done |
|---|---|
| A loan became overdue at midnight only once something else changed | `<vn-app>` follows the day, as the desktop does |
| A day was shown as `2026-12-03T00:00:00.000Z` and typed as text, and needed a conversion in code | A `LocalDate` is read, shown in the user's language and edited with a date field, without code |
| A required choice that nobody had made showed the first one as if it were chosen, and choosing that one did nothing | The list starts empty |
| The table went blank after a change while a group was selected, and a letter's table showed the whole list after an edit | It stays on the group or letter |

**Documentation.** A guide follows the design of the application from its model to both platforms, and a page gives the measured times and
how to keep an application fast.

Built: [Athenaeum](developers/athenaeum.md), with the demo, and [Keeping an application fast](developers/application/speed.md).

### Stage 41: combining duplicates

When two people add the same thing, neither copy may have everything. Combine is the fourth choice beside Keep All, Keep Mine and Keep
Theirs. Bindery does the work, so its specification comes first:

- **What is kept.** Theirs survives with its ID, as other users have it already. Its unset features take mine's values, and its lists
  gain what only mine has, in mine's order. References to mine then point to it, and mine is deleted.
- **Contained objects** move to the survivor. If its list has a key policy and both have an object with the same key, those two are a
  duplicate of their own, decided next.
- **Values that differ** are the user's to choose, each with mine and theirs side by side. Nothing is chosen in advance, and
  Combine isn't done until all are decided. The key itself is taken from theirs.
- **More than two.** Mine are combined into theirs one after another. If all are mine, the first in the list survives.
- **One command,** so Undo takes it all back, as with the other choices.
- **Examples** in Bindery's `keys.json` say what each case gives, and test the Java and the TypeScript alike.

Vernacular shows Combine in the desktop's and the browser's dialog, with the values that differ below the objects they belong to. Names, labels and value
editors are the application's. The agreement report compares what combining two of Librarian's books gives, and Librarian's test on
a Vellum server has two people add the same book, each with something the other lacks.

Built: on the desktop, `ModelDocument.getKeyDifferences` and `resolveKeys(choices, values)`, `KeyConflictChoices` and the Duplicate Keys
dialog; in the browser, `keyDifferences`, `resolveKeys(map, values)`, a `KeyConflictChoices` of its own and `<vn-conflicts>`. After
combining, both ask about the duplicates it brought together, and not again about those left undecided.

**Settled in Bindery's specification:** EMF decides whether a feature set to its default counts as unset, so only an unsettable feature
keeps its default. Derived features are left out, as they are computed again. An unchangeable one that differs keeps theirs, and the
dialog shows that mine is lost. Lists that only refer to their objects don't offer Combine.

## Closing gaps, the desktop's look, branches and translation

Four stages. The first closes what Athenaeum found and left waiting, and gives the browser quick fixes. The second does for the desktop
what stage 39 did for the browser: a dark theme and accessibility. The third brings branches to Vellum documents. The fourth makes Vernacular's own
text translatable, and comes last so that it covers the others' text too.

### Stage 42: Athenaeum's gaps, and quick fixes in the browser

**Where a new object will go.** `Behavior.parentOf(object)` on the desktop already gives the object that a new one will be created in, to code that
narrows its choices. Athenaeum was written without it, and asks the loan for a container that it doesn't have yet. The browser has no
such function. It gets the same one, set by the new-object form, and Athenaeum uses it on both platforms: a new loan offers the copies of its branch.

**One order for a mixed list.** A feature map keeps several lists in one order, such as a reading list's books and recordings, and nothing
shows that order.

- **In a form**, a field can name the feature map itself, `items`, where today only its lists can be named. It shows all the values in their one order. Its dialog
  moves them up and down, removes them, and adds from the choices of every list. A value that fits several lists asks which.
- **What is chosen, not contained.** The map can be named if its lists refer to objects without containing them, or hold enumeration values.
  Contained objects are ordered in the navigator, and there would be nothing to add them from.
- **Opt-in.** A form that doesn't name the map is laid out as before, and a map that isn't named still shows only through its lists.
- **Undo in the browser** needs Sapwood 0.5.2, which undoes changes to lists that a feature map keeps. Vernacular and Bindery's browser packages
  have to use one version, so Bindery moved first, and then Vernacular (built).

Built: `Field.isMixed()` and `FeatureValuesDialog.forLists` on the desktop, `Field.mixed` and the values dialog in the browser. The value of
a list that isn't the only one to fit is shown with its list's name, each list's bounds are kept, and a list that can't be changed keeps the order from changing.

**Yes and no in tables.** A Boolean column shows a check mark or nothing, centered, on both platforms, instead of `true` and `false`.
In the browser, assistive technology is told yes, no or unknown. On the desktop it gets the cell's text, so a no is an empty cell, until
stage 43 looks at names. Find and export keep what they have now. An attribute that can also be unknown shows a dash for that.

**Numbers nobody knows.** A model says that a value can be unknown by declaring its attribute *unsettable*, which is EMF's own setting:

- An unsettable attribute that isn't set is empty in forms, tables, labels and exports, whatever its default is.
- Clearing its field unsets it. Typing 0 sets it to 0.
- Conditions and rules see an unset value as missing, so `born` alone is false for it, and a range isn't checked.
- Sorting puts unset values first, as it does empty cells.
- Attributes that aren't unsettable behave as now. There is no setting in the model file for this.
- A check box for a yes or no that can be unknown goes from neither on nor off to yes, to no and back.

Built: `KnownValues` on the desktop and `knownValue` in the browser read a value, or null if it is unknown, and forms, tables, the property
sheet, labels, conditions, paths, rules, Compare and the Duplicate Keys dialog use them. `Behavior.parentOf` is in the browser.

Athenaeum's `born` and `died` become unsettable, its script stops writing 0 for them, and its small library is made again.

Built, and `year`, `pages` and `minutes` too, which said "0 if it isn't known" as well. The script already left out what it doesn't know, so the
small library is the same file as before.

**Quick fixes in the browser.** A rule in TypeScript can report fixes with a problem, as one in Java can: a label, and the changes to make.
`Rules.inRange` offers the bound that was crossed, as on the desktop. `<vn-problems>` offers a problem's fixes in its context menu, which also
opens from the keyboard, and each runs as one undoable command. The agreement report compares the fixes' labels and what they change.

Built: `Fix` and `ModelChanges` as on the desktop, a fourth argument to a rule's `report`, and `document.fix(problem, fix)`. In the browser a
fix also asks the document's guards about each object it changes. The navigator, diagrams and Problems now share one context menu, which
moves to fit in the window. The agreement report makes each fix
and undoes it on both platforms.

**What Athenaeum showed.** Its loans have a rule with a fix, for one due before it was borrowed, and a reading list's form shows its one order. That
form showed a bug: in the browser, a library opened from a file had links in its reading lists instead of the books. EMF follows such links
as it loads a file, and Sapwood leaves them. A document now follows those of its feature maps when it opens, without loading anything for it.

### Stage 43: the desktop's dark theme and accessibility

**The dark theme.** Vernacular's applications don't include Eclipse's theming, and the views set about 30 colors of their own, most of them in
diagrams and the workbench.

- **First, a trial** of Librarian and Athenaeum with Eclipse's dark theme and theming bundles, to list what doesn't follow. Linux's own dark
  theme, which SWT follows without Eclipse's, is tried too.
  What the trial found: views, forms, tables, wizards and preferences follow both dark themes on their own. The workbench's icon galleries stayed
  white, and in Eclipse's dark theme qualifiers and counts in labels had a contrast of 3.4:1 or less. Diagrams keep their nodes' light colors on a dark
  canvas. Where Linux is dark and an application has no Eclipse themes, the tool selected in a diagram's palette can't be read; with
  Eclipse's themes in the application, they turn dark with Linux, and it can.
- **Colors by name.** What the views draw themselves takes its colors from Eclipse's color registry, with a value for each theme, so
  an application can change them. System colors stay system colors.
  Built as `ModelColors`: the qualifier, count and decorations of a label, and errors, with a contrast of at least 4.5:1 in Eclipse's light and
  dark themes. They are Vernacular's own names, not JFace's, so that the workbench doesn't change the rest of an IDE. A diagram's canvas, nodes, text and lines have names as well.
- **Icons** drawn from designs are checked for contrast on both backgrounds, as in the browser.
- **Diagrams.** An application's declared colors were chosen for a light canvas. A color can be declared for the dark theme as well, on both
  platforms. A diagram with a declared color that has no dark value keeps its light canvas in the dark theme, as the browser's do now.
  Built as `darkForeground` and `darkBackground`, beside `foreground` and `background`. A color and its dark value go together: a conditional style that
  sets one never takes the other's from the node. GEF's palette reads its colors only once, so Vernacular gives it the theme's when that changes.
- **Choosing.** Preferences offer Light, Dark and the system's setting. Generated applications include what this needs.
  The choice is Eclipse's own, kept where its Appearance page keeps it, so the theme is in place before the first window opens. It is offered only
  where an application has Eclipse's themes and starts with one. On Linux, SWT learns whether the system is dark only as it starts.
  Built into the generator: the product it writes starts in Eclipse's light theme, and so do Librarian's and Athenaeum's, which had no product before.
  `app.ui` requires the bundle with the themes, so an application written by hand needs only the product property. CI starts the generated application in
  both themes.

**Accessibility.** There is no axe for SWT, so the tests do what they can:

- **Names.** A test opens every view, editor, wizard and dialog, goes through its controls and fails on one that a screen reader would find without a
  name. Views that draw themselves, such as the diagram, report their contents through SWT's `Accessible`.
  Built as `ControlNames`, which gives a control a name, and `NameCheck`, which applications can use in their own tests too. Vernacular's UI tests
  open its views, editors, wizards and dialogs already, so the check runs in them, and looks at each window as it closes. The most common cause
  of a missing name was a label that wasn't right beside its control: a list below a toolbar, or a text with a button. What Eclipse makes itself, such as a window's
  toolbars, is left out.
- **By keyboard.** A test does the same tasks as the browser's without a pointer. **Move To…** and **Move Node…** come to the desktop, for what
  can only be dragged there.
  Built as `MoveToAction`, over a headless `DropChoices` that offers what the same drops would do, policies and locks included, in the
  navigator and in the workbench's tree of a model file. In a diagram the palette's tools work with Enter, and a line's ends have
  **Move Start…** and **Move End…**. GEF's own way to draw lines by keyboard moves the mouse pointer, which Wayland doesn't allow, so
  Vernacular's tools use the node with the focus. Two more things needed a pointer: a table's columns, now in a **Column** menu, and choosing
  mine or theirs in the conflict dialog, now with buttons. The workbench's designers had buttons for what is dragged there already.
- **Contrast** is measured for the named colors in both themes.
- **What needs a person.** The tests run on Linux only. The user guide gets the steps to try with NVDA, VoiceOver and Orca, and for looking at the dark theme
  on Windows and macOS, and says which haven't been tried.
  Built into its [accessibility page](guide/accessibility.md#what-to-try-with-a-screen-reader). So far none has been tried.

### Stage 44: branches of Vellum documents

New Branch, Switch Branch and Merge Branch work on CDO models today, through Bindery's `EDocumentBranches`. Vellum's server has branches, but its
clients don't offer what that interface promises, so the work starts there:

| Where | What is missing |
|---|---|
| Vellum, Java | Its workspace updates from and commits to `trunk` only |
| Vellum, browser | A workspace can be on any branch, but merging commits at once. Bindery's `merge` leaves the result uncommitted, so that the user can look at it first |
| Bindery | Both Vellum engines follow `trunk`, and the browser's API has no branches |
| Vernacular | The commands are in `cdo.ui`, and the browser has none |

- **Local copies.** Each branch has its own on the user's machine, with its own uncommitted changes. Switching keeps those of the branch that is left,
  so nothing has to be committed or thrown away first. On CDO, switching still asks for that. Working on a branch already opened doesn't need the server.
- **New Branch** starts from the version that the local copy has, or from a commit chosen in History, and switches to it. The user is told that
  uncommitted changes stay on the branch they were made on.
- **Merge Branch** brings in what the other branch did since the two parted, as uncommitted changes. Where both changed the same value the user decides, with the
  dialogs that Update uses, also for duplicate keys. Commit then records which version was merged, so that merging again brings only what is new.
- **Names.** Vellum's branches are a flat list beginning with `trunk`, not paths under `MAIN`. The dialogs show what the engine gives.
- **History** shows the branch the document is on, and says which commits are merges.
- **In Vernacular**, the commands move from `cdo.ui` to `app.ui` and show for any document that has branches. The browser gets them in its File menu,
  and the branch's name beside the document's.
- **EMFStore** stays without branches.

Two repositories have to change before Vernacular can, and Bindery's part needs a published version of Vellum with the first. Vellum's and Bindery's own specifications settle the details.

### Stage 45: translation

An application's own names can be translated already, with keys such as `%book` in its model file. Vernacular's menus, dialogs, buttons and messages
are English in the code: roughly 850 on the desktop, of which more than a third are in the workbench, and 260 in the browser.

**What is covered.** Everything that an application's users see, on both platforms. The workbench and the generators, which only developers see,
stay in English. So do logs and the messages of mistakes in a program. Eclipse's own dialogs have Eclipse's language packs.

- **On the desktop**, each bundle keeps its text in `messages.properties` and reads it through Eclipse's `NLS`. Names in `plugin.xml` go to
  `plugin.properties`. The language is the one Eclipse was started in. A language is added with a file such as `messages_de.properties` beside the English one, in the bundle
  or in a fragment of it. The preview of a problem report stays in English, for those who look after the application, but the names of its parts don't.
- **In the browser**, the text is in one catalog per language, a module that is loaded only if it is needed. The page's `lang` decides, or else the browser's
  setting, and `lang` on `<vn-app>` fixes it. An application can add a language, or replace a text, without changing Vernacular. Changing `lang` shows
  the window in the new language at once, except a dialog that is open and the status line, which keeps its last message.
- **Whole sentences.** A text has numbered places for what is filled in, and is never put together from parts, since word order differs. One that counts
  something has a form for one and a form for several. A text doesn't add an article or a small letter to a model's name, which other
  languages can't do by rule: a diagram's tool says "Line from Book: Author", not "Connects a Book to its author". Languages with more forms than two aren't covered yet.
- **A missing text** falls back to English.
- **Rule messages.** A message in the Ecore model may be a key too, `%isbn.pattern`, found in the properties files beside the Vernacular model file, as the names are. A key with no text is a warning, not a mistake that stops the file from loading, since it may be the model that is wrong. Bindery's messages stay
  in English, with their codes, until Bindery translates them.
- **Dates, numbers and sorting** follow the user's language already.

**Checks.** A made-up language, used only in tests, puts accents on every text and makes it a third longer. A test opens every view in it and fails on any text without
accents that isn't the model's, which finds what was missed, and shows where a longer text doesn't fit. Another compares the languages' keys and
numbered places. The desktop and the browser use the same words: the agreement report is written in German as well.

**German** is the sample language, for Vernacular's text and for Librarian's names. It is written with this stage, and a native speaker should read it before anyone relies
on it. A key can now stand for any text that a model file shows users, so that Librarian's labels, tabs and page titles are translated too, and its code finds its own
texts in the same files. [Translation](developers/application/translation.md) says how to add another language.

## Models in a CDO repository

### Stage 46: CDO made easy

CDO leaves much to its developers: sessions, transactions, conflicts, locks, offline copies, the state of each object. An application on Vernacular gets these
from Bindery's CDO engine and Vernacular's commands and dialogs, and has no CDO code of its own ([Shared models](developers/application/shared-models.md)).
Opening a large model was slow and is solved. What is left is setting up a server, saying what one lacks, and an example that shows it.

**Measured before the change.** Athenaeum's made-up library, 33,900 objects, on a CDO 4.28 server that keeps history and branches in an H2 database on disk, reached over TCP on the
same machine, through a relay that counts requests and can delay them. One run each, on a cloud machine with 4 cores:

| Step | Time | Requests |
|---|---|---|
| Opening until the navigator shows, no delay | 13 seconds | 33,900 |
| The same, with a round trip of 2 ms, as in a building's network | 106 seconds | 33,900 |
| Storing the library | 4 to 5 seconds | about 100 |
| Expanding the largest partition | 0.3 to 0.7 seconds | none |
| Typing in a form until every view has followed | 85 to 216 ms | none |
| Adding a book, or undoing it | 0.14 to 0.2 seconds | none |
| Find | 0.4 to 1.3 seconds | 2 |
| Commit | about 0.05 to 0.12 seconds | 2 |
| Another user's commit until the views show it | about 0.05 seconds | 2 |

Opening was the problem, and the only one: once a model is open, it is about as quick as a file. Validation adds almost nothing to it. The cause was below Vernacular:

- **CDO loads plain EMF objects all at once.** A model's generated classes are plain EMF unless its GenModel was set up for CDO. CDO wraps such an object, and
  filling its containment lists loads each child, and so on down, one request each. Bindery's specification said that objects load as they are reached (ON-04). That
  is true only of CDO's own object classes.
- **Asking for everything first solves it.** CDO's `cdoPrefetch` fetches a whole document in one go:

| Reading the library with CDO's own API, before any user interface | Time | Requests |
|---|---|---|
| Plain EMF classes, no delay | 13 seconds | 33,900 |
| Plain EMF classes, CDO's prefetching in chunks of 1,000, round trip 2 ms | 36 seconds | 10,600 |
| Plain EMF classes, everything first, 2 ms, the server's cache empty | 1.7 seconds | 3 |
| Plain EMF classes, everything first, 20 ms, the server's cache empty | 1.1 seconds | 3 |
| CDO's own classes, the library alone, no delay | 0.06 seconds | 4 |
| CDO's own classes, then every book's title, no delay | 7 seconds | 22,500 |
| CDO's own classes, the same in chunks of 1,000, 2 ms | 1.4 seconds | 28 |

  The run with 20 ms came second, with the program warmed up, so the two show that delay hardly matters any more. It transfers 5.3 MB, so a slow line matters more than a distant server: about 4 seconds at 10 Mbit/s.
- **CDO's own classes don't help Vernacular by themselves.** With them, opening still made 33,900 requests. The notifier for derived features attaches to every object, and it is
  the first of several that do: validation, reactions and the index of references that `~` follows back are others.

**Measured after it.** Bindery now fetches the document first. The same library, server and kind of machine, one run for each number:

| Opening until the navigator shows | Before | After |
|---|---|---|
| No delay | 13 seconds | 2.2 to 2.8 seconds |
| Round trip of 2 ms | 106 seconds | 2.3 seconds |
| Round trip of 20 ms | not measured | 2.1 seconds |
| Requests | 33,900 | 13 |

The other steps take about as long as they did.

**Two more things turned up:**

- **CDO can't store feature maps.** Its API dropped them as of 4.5. Athenaeum's reading lists are one, so its libraries can't be stored in CDO at all, and the user is told
  only that "The datatype 'EFeatureMapEntry' is not a valid classifier". The measurements leave the lists' contents out.
- **A server that lacks something says nothing.** Without history or branches, those commands are just missing. Offline work is refused, but only when somebody tries it.

#### The design

- **Opening** (Bindery, built). The engine fetches the whole document in one go before it reads it, if the class of its root is a plain EMF one. With CDO's own classes it
  leaves loading to CDO, which fetches up to 1,000 elements of a list at a time. The same goes for a past version and an offline copy; a switch of branches already fetched what differs in one go.
  Bindery's specification and guides say which models load as they are reached. In Vernacular, `SharedLoadingTest` allows 30 requests for opening 300 objects.
- **Feature maps** (Bindery). New, Save As... and Save On... refuse such a model before anything is sent, with an error of its own that names the feature. The documentation shows what to use
  instead: one ordinary list of a common supertype, as `Work` is to books and recordings, which also keeps one order.
- **What a repository offers** (built). Bindery tells an application whether a repository keeps history and branches, and whether it can be worked on offline. Vernacular shows the commands disabled, with
  the reason, instead of leaving them out, and **File > Repository Information** lists what the server offers and which setting each missing thing needs.
- **A development server** (built). `com.humanfactor.emf.vernacular.cdo.server` starts a CDO server with one command, or from a launch in the IDE: an H2 database in a folder, with history, branches,
  IDs made on the client, commits one at a time, Bindery's check for duplicate keys, and queries, so that everything Vernacular offers works. It listens on the developer's machine only and asks for no
  sign-in. It is for development and tests, not for production, for which the operators' guide gets the same settings as a `cdo-server.xml`. Vernacular's
  CDO tests use it too.
- **The generator** (built). A GenModel setting, `cdo`, adds the feature, `SharedModels.install` and a launch for the development server to a generated desktop application, and `offline` adds
  offline work. It warns about feature maps.
- **Librarian, live** (built). Librarian gets shared editing beside its offline work, and the documentation walks through two librarians editing one library: a change arriving, a lock, a conflict and a merge ([Two librarians, one library](guide/together.md)). Writing it down showed that
  users had no way to name a server or to put a model on one, so File > Add Repository... and Save on Server... were added for every application.
- **Speed is checked in CI** (built), as for files: Athenaeum on a CDO server of the test's own with a round trip of 2 ms, without its reading lists. Opening should take 5 seconds, the other steps what they may take on a file, and each
  fails at twice that. `SharedLoadingTest` counts requests already, which no slow machine can disturb.

#### Left out

- **Models larger than memory.** Opening fetches the whole document, as it does now. Loading only what is shown would need models generated for CDO, and Vernacular's own parts to stop attaching to every
  object: Problems would then cover only what is loaded unless the user asks for a full check, and paths with `~` would ask the server. That is a stage of its own, for when somebody has such a model. Until then,
  a large model can be split into several documents.
- **Settings for transactions, locks and conflicts.** Save commits, the user takes locks, and conflicts go to a dialog. A setting would bring back a part of what is hidden here, so each waits for an
  application that needs it.
- **CDO in the browser.** It would need a server between the two. Vellum works in the browser already.

## Dependable shared editing, and EMFStore in the browser

Stage 46 made a CDO server easy to start with. Stage 47 is about the days when something goes wrong: the connection drops, the program crashes, the server stops answering. Most of the
work below that is done: Bindery connects again by itself, takes the user's locks again and can keep uncommitted changes in a file. Vernacular shows none of it yet. Stage 48 brings a server that
desktop users already have to the browser.

### Stage 47: dependable CDO editing

#### Loose ends first

- **Access keys** (built). Several English File menu items shared a letter, such as Save on Server... and Open from Server.... No two items of a menu share one now. Access... and Add Repository...
  have none, since there are more items than letters that suit them. `AccessKeysTest` checks the menu bar's menus in English and in German.
- **Athenaeum's rule messages** (built) are keys with English and German texts, as Librarian's are, in a properties file beside each package's model file. The rule in its code, and its quick fix, have theirs there too.
- **A generated CDO application is used in a test** (built). `releng/application-check` starts the development server as its own process. The generated application stores a library on it and commits a change, and a second run opens it again.
- **Bindery's location dialog** (built) has a name for its tree, which screen readers need, and texts that can be translated, with German ones.

#### A lost connection

Built. Bindery tells listeners when a document's connection is lost, and when it is back and the document has caught up (`connectionChanged`). The user can go on editing meanwhile.

- **A bar says so.** At the top of the navigator, tables, forms and diagrams of that model: "The connection to the server is lost. You can keep editing until it is back." It goes away by itself. A short
  interruption shouldn't make it flash, so it shows only after two seconds without a connection.
- **Connect Now,** a link in the bar, tries at once. Bindery tries by itself, at most 30 seconds apart, but it stops when the server refuses the password it remembers, and asks for one only when the user does something that needs the server.
- **Commands follow.** Lock, Unlock, the branch commands and History are disabled with that reason, as what a server lacks is already. Commit and Save stay: they try to connect too, and keep the changes if that fails. Rollback works without the server.
- **Lost locks get a bar of their own.** The server releases a user's locks when the connection goes, and Bindery takes them again unless somebody else was faster (`locksLost`). The bar then names the
  objects, up to three and the number of the others, and stays until the user closes it, since they may be editing those objects. **Show** selects the first one in the navigator.
- **Accessible.** The bar is text, not only a color, in both themes and in German. Screen readers hear it when it appears. It never takes the focus.

`ModelDocument` passes both events on, on the display thread, as `DocumentListener.connectionChanged` and `locksLost`, so an application can show them its own way.

#### No freezing

Built, in Bindery. A request that was under way when the server went away waited for Net4j's whole timeout, 10 seconds, and the window with it. Bindery now ends such a request once the connection is known to be lost, with the
error for a lost connection (EDOC-602). That leaves a server that stays connected and doesn't answer, where only the timeout can tell; such a request goes on waiting for it. Tests cover both cases.

#### Changes that arrive while a view reads

Built. CDO brings in other users' commits on a thread of its own, while views, validation and labels read the same objects on the display thread. EMF's lists aren't made for that. `SharedUnderLoadTest` has one user commit
about 25 times a second while the other's tree, table and form are refreshed without a pause, for generated and dynamic models. It failed: trees and tables met lists that were changing.

So the changes now come in on the display's thread, between the views' own work:

- **In Bindery's engine.** `ModelDocument` names the display's thread when it opens a model (`EDocument.OPTION_CHANGE_THREAD`). Each commit waits until that thread gets to it.
- **Without waiting for itself.** When the display's thread waits for a change, such as for its own commit to come back, the engine applies what has come meanwhile. No second thread is involved, so two can't wait for each
  other. The window's commits took under 0.1 seconds in the test.
- **Deleted meanwhile.** An object can be read while the news of its deletion waits for the thread. It is shown as it was.
- **The rule that remains.** The display's thread must not wait for another that saves or switches branches, unless it runs its event loop.

#### After a crash

Bindery's CDO engine can keep a document's uncommitted changes in a file, written within about two seconds of each change (EDOC-409). Vernacular turns that on for every application with shared models.

- **Where.** In the workspace's metadata, in a folder of `com.humanfactor.emf.vernacular.cdo.ui`, readable only by the user where the file system supports it. The file goes once there is nothing uncommitted.
- **Opening the model again** asks: "{model} has changes from {time} that weren't committed." with **Restore Edits**, **Discard Edits** and **Cancel**. Cancel doesn't open the model and keeps the file. The question
  is asked through `Interaction`, like the others, so an application can replace it.
- **What restored changes are.** Uncommitted ones, as before the crash, without the undo history. What another user changed meanwhile is a conflict, and goes to the usual dialog. Locks aren't taken again.
- **Turning it off.** The file isn't encrypted, and it holds every value that changed, also those of features marked private. A product with confidential models sets
  `com.humanfactor.emf.vernacular.cdo.ui/keepUnsavedEdits=false` in its `plugin_customization.ini`. The operators' guide says where the files are.
- **Problem reports** never include these files.

#### Librarian and the guide

"Two librarians, one library" goes on with a server that is stopped and started again, and a Librarian that is killed and gets its changes back. Tests do the same.

#### Left out

- **Recovery for the other engines.** Vellum, EMFStore and CDO's offline mode keep saved changes in a local copy already; only changes since the last Save are lost there. Files have no recovery either.
- **Working on through a long outage.** Uncommitted changes wait in memory and in the recovery file. Who often works without a connection should use offline work instead.

### Stage 48: EMFStore in the browser

Bindery has an EMFStore engine for browsers since January 2027. It opens the projects that desktop users work on, with Commit, Update, Sync, conflicts and, with a storage, copies on the device. Vernacular's browser side knows only
Vellum servers.

- **The same menus.** An EMFStore model has Commit..., Update, Sync..., Resolve Conflicts..., Checkout and the overlays that a Vellum model has. What an engine doesn't offer is disabled, with the reason, as on the
  desktop: branches, and creating a project, which stays on the desktop.
- **`EmfStoreServers`**, from `@humanfactor/vernacular-web/emfstore`, is to EMFStore what `VellumServers` is to Vellum: one sign-in per server with `<vn-app>`'s dialog, copies on the device, and the address of each server's web interface, which has a port of its own
  that only the application knows. Its packages are optional, so an application without EMFStore installs nothing of it.
- **Offline.** Copies are kept on the device. Without a connection nobody can sign in, so the page remembers the user's name, never the password, and shows that user's copies. A model that another tab has open is shown read-only, after asking (EDOC-112).
- **Business keys** (Bindery). The browser's EMFStore engine checks key policies before Commit and when changes come together, as its Vellum engine does, with the same classes. Vernacular's dialog for duplicates, with Combine, then works unchanged.
- **Version history** comes last, because it needs more than Bindery: EMFStore's interface for web clients serves only the newest version. Three steps, each of use to the next:
  1. EMFStore: the interface lists a project's versions, with author, time and message, and serves the model as of one of them, to users who may read the project.
  2. Bindery: `EDocumentHistory` on the browser's EMFStore engine, as on its Vellum engine.
  3. Vernacular: the History view and Compare work on it without changes of their own.

  The rest of the stage doesn't wait for it. Until then History is disabled, with the reason.
- **Librarian** in the browser takes an EMFStore server beside its Vellum one. A test in CI starts a real server, fills it from the desktop, and has a desktop user and a browser user change one library: a change each way, a conflict, a duplicate ISBN, and a change made offline.

#### Left out

- **Branches on EMFStore,** which have been left out on the desktop too.
- **Attachments in the browser on EMFStore.** Bindery's engine doesn't carry their content yet.
- **Creating EMFStore projects in the browser.** It needs a change in the server's web interface, and few users need it: a project is made once.

## Decisions

- **Object actions are headless, with two user interface layers**: JFace actions in context
  menus, and optionally Eclipse commands with handlers.
- **Container paths use `^`, checked against every possible container**, and name a class
  where the containers differ: `^(Library).name`.
- **Decorators in annotations cover conditions that need no logic**: a boolean feature, a
  value present, an empty list or an enumeration literal, also across children by a path.
- **Wizards can be replaced whole, per class, or one page at a time**, both on the same
  initializer.
- **Drag and drop, copy and paste are customized by editing policies** per class, consulted
  by `VernacularEditingDomain` before the item providers' own commands.
- **Wizard pages default to feature categories**: the GenModel's for generated models, a
  `category` key in the domain annotation for dynamic ones, shared with the property sheet.
- **EMF Forms is not a dependency.** Declarative layout is a small layout model of
  Vernacular's own.
- **Computed table columns are required**: a function of the row with its dependencies,
  optionally editable through a command.
- **Metadata is split by what it describes**: domain semantics as Ecore annotations,
  presentation and interaction (layouts included) in a Vernacular model file, and generator
  settings on the GenModel. Code wins over the file, which wins over
  annotations; presentation annotations stay supported as shortcuts.
- **Applications name their Vernacular model files in code.** The files live in the
  application's bundle, state the package they describe, and combine in order, later files
  winning. No run-time lookup by name and no extension point for now.
- **Files refer to the model by name within its package**, and record the model version they
  were last checked against. An **Update to Current Model Version** command maps names
  through the model's Cambium migrators; renames are never applied at load time. The IDE
  checks files against the workspace's models as they change.
- **Domain semantics have their own annotation source**, `http://www.humanfactor.com/vernacular/model`:
  `onDelete`, `dependsOn` and `category`. The presentation source is still read for the first
  two, with a warning.
- **A move tool**, in the IDE and in code, moves an `.ecore`'s presentation annotations into a
  Vernacular model file and its domain keys to the domain source. Presentation annotations are
  not deprecated. Librarian moves to a file.
- **Value editors are headless, with two renderings**: a `CellEditor` in the property sheet
  and tables, and a form field in wizards and layouts, from one registry looked up by feature,
  name, `EDataType` and Java class. EMF's conversion and choices are reused; its cell editor
  widgets are not used in forms.
- **Custom data types** are stored through the `EFactory`, with conversion delegates for
  dynamic models, shown through a locale-aware display format kept apart from storage,
  validated by EMF's facets and Vernacular's rules, and edited by a value editor registered for
  the `EDataType`.
- **Eight more areas need customizing**, from real applications: names and localization, the
  navigator's order and filters, tooltips, undo labels, save hooks, find, import and export
  (with reports as exporters), and preferences. Each has a design above.
- **Transactions are optional.** Vernacular batches notifications per command itself, and
  writes only through a model access interface. An optional bundle,
  `com.humanfactor.emf.vernacular.transaction`, supplies a transactional editing domain, with reactions as
  triggers. Validation on commit is off by default; validation runs after commit. Workbench
  undo through EMF Workspace is an option, off by default, with one undo context per
  document. It needs a Bindery change to its command stack, and the deletion rules moved out
  of `VernacularEditingDomain`.
- **Diagrams.** Vernacular's own diagram editor on GEF Classic, not Sirius. Diagrams are named
  and declared on their root's class, open as editor tabs, and keep positions moved by hand per
  user, outside the model and the server.
- **Vellum is the first offline engine.** Vernacular wraps Update, Sync and Resolve in one
  change batch itself; out of date is shown, never acted on, until the user updates.
- **Maven Central gets only bundles whose dependencies are all on Central.** The rest stay
  p2-only, a check in the build keeps it so, and publishing runs only when the owner starts it.
- **Browser Vernacular is a headless TypeScript core with standard web components.** It shares
  the Vernacular model file and annotations with the desktop; code customizations are written
  per platform.
- **The browser catches up in three stages**: behavior and wizards, then Find, import and export
  and preferences, then diagrams. Its code API mirrors the desktop's names and shape; diagrams
  are drawn as Vernacular's own SVG with elkjs layouts; the agreement check grows with each
  stage.

- **The workbench is Eclipse IDE plug-ins,** installed with the Oomph setup beside the projects
  they edit, rather than a standalone application or a browser tool.

- **Icon designs live in the Vernacular model file,** next to the `image` each one produces, rather
  than in a separate `.icongen` file. The model file's metamodel gains IconGen's design classes, and
  the application's palette is in the file too.

- **EMF-IconGen, Icon-Organizer and Palette-Generator are EPL-2.0.** Their author released their
  code and models under EPL-2.0 for use in Vernacular. EMF-IconGen's list of a paint maker's named
  colors (`sherwin-williams-colors.txt`) is left out.

- **Business keys are Bindery's.** Vernacular reads Bindery's key policy, from `eKeys` and its annotation, instead of declaring
  keys of its own, so validation, forms and merges agree. A duplicate is a warning unless the model or project says otherwise.

- **The large example's data isn't in the repository.** Project Gutenberg's pages name no license for its catalog, so a script
  converts a developer's own copy, and CI uses made-up data of the same size and shape.
- **CDO's limits are named, not hidden** (stage 46). Bindery refuses a model with feature maps before it sends anything, with an error that names the feature. Storing them another way
  would leave data in the repository that other CDO clients don't understand. A command that a repository can't serve is shown disabled, with the reason, so users learn what
  their server could do.
- **A CDO document is loaded whole** (stage 46). Models larger than memory are for a later stage, when an application needs them.
- **The rest of stage 46 comes after stage 45.** Only opening a large model came first, since CDO could hardly be used for one without it.

## Open questions

None at present.

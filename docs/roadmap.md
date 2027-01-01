# Roadmap

Vernacular brings over the useful parts of three older frameworks (validation, editor
adapters and the application framework) in stages. Each stage ends with a green headless build
and tests for the behaviour it adds.

## Stage 1: Validation (done)

| Done | Item |
|---|---|
| ✅ | Tycho build on Eclipse 2025-09, Java 21, CI |
| ✅ | Rule API (`Rule`, `ProblemReporter`, `Rules`), replacing the old `Inspector` and `Problem` types |
| ✅ | `ClassValidator` and `ValidatorRegistry`, with rule inheritance through supertypes |
| ✅ | `VernacularValidator`: an EMF `EValidator` that reuses EMF's structural checks and keeps generated validators |
| ✅ | `ValidationTracker`: incremental validation and severity roll-up, replacing `ModelValidationAdapter` |
| ✅ | EMF.Edit overlay decorator and item-provider labels |
| ✅ | Model Problems view (`com.humanfactor.emf.vernacular.validation.ui`) built on tracker events, with `ProblemList` as its headless model |
| ✅ | Code generator: `ClassValidator` subclasses and a registry per package, from annotations on the Ecore model |
| ✅ | Generate Validation Code command for GenModels and `.genmodel` files |
| ✅ | Quick fixes, built on EMF commands, offered in the Model Problems view's context menu |
| ✅ | `EditorValidation`: live validation for an EMF editor in a few lines; workbench tests for the view |

### What changed from the old validation framework

| Old | New | Why |
|---|---|---|
| Custom `Diagnostic`, `Problem`, `Severity` | EMF's `Diagnostic`, `RuleDiagnostic` | Works with EMF and Eclipse tools unchanged |
| `Inspector` classes, one per check | `Rule` interface and lambdas | Less code per rule; generated code stays small |
| Generated multiplicity, attribute and reference inspectors | EMF's `EObjectValidator` | EMF already checks these; no copied code to maintain |
| Castor XML Schema checkers and Apache ORO | EMF facet checks and `java.util.regex` | Third-party copies with unclear licensing are gone |
| Per-object adapters with dirty flags, global problem model singleton | One `ValidationTracker` per model, with listeners | Testable without a workbench; no global state |
| Parents marked dirty, overlays recomputed later | Severities updated deepest first, stopping early | Always consistent, and cheap |
| `BatchValidator` and transactional listener | `runDeferred(...)` | One mechanism, with or without EMF Transaction |
| Generated item providers edited for overlays | `ValidationDecoratorAdapterFactory` | Works with any item provider |
| log4j, Guava | Nothing | Fewer runtime dependencies |

## Stage 2: Editor adapters (done)

| | |
|---|---|
| ✅ | Label templates from annotations, refreshed when anything they show changes |
| ✅ | Group references: intermediary nodes per containment reference, with a default for classes with several kinds of children |
| ✅ | List partitioning: none, fixed size, or a Java classifier; commands through group and partition nodes |
| ✅ | Safe deletion: references cleared, cascades and vetoes from annotations, a described plan, one undoable command |
| ✅ | Safe Delete action: asks with the plan when other objects change, explains refusals |
| ✅ | Validation overlays on group and partition nodes |
| ✅ | Context menus: New Child and New Sibling with wizards, edit actions, per-class contributions |
| ✅ | Initialization wizards: pages of fields from annotations, required fields, one undoable New Child |

The old framework's non-model intermediaries (`Single`, `Partitioned`,
`PartitionedWithinSingle`) are now two settings: whether a reference is grouped, and how it is
partitioned. The old `menucontributions` package (child and sibling menus, edit actions,
per-class `MenuContributionsDescriptor`s) is now `EditorContextMenu` and `MenuContribution`.
- Menus are built when they open, not on every selection change.
- A contribution for a class also applies to its subclasses, and to mixed selections of them.
- Safe Delete looks for references only when it runs.

## Stage 3: Application framework (done)

The single-model RCP application: shared editing domain, perspective, tabbed navigator per
bounded context, table editors, persistence.

| | |
|---|---|
| ✅ | `ModelDocument`: one model file and one editing domain for its life; new, open, save, save as, close, dirty state |
| ✅ | Navigator tabs per bounded context, from annotations or code |
| ✅ | `ModelNavigator` view: a tree per tab, context menus, drag and drop, openers, save |
| ✅ | `ModelTable`: columns from annotations, cells edited as commands, keyboard editing, multi-column sorting, saved layout |
| ✅ | `ModelTableEditor`: a list of the shared document in a table; one `DocumentSaveable` for every part |
| ✅ | File actions: New, Open, Close, Save, Save As, recent models; unsaved changes asked about once |
| ✅ | `ModelApplication`, workbench and action bar advisors, `ModelPerspective` |
| ✅ | Librarian example from an annotated Ecore model, with tests run inside the application |
| ✅ | Validation in the application: problems for the whole document, overlays, Problems view following the navigator; rules read from annotations at run time (`ModelRules`) |

The old application was generated per model. Vernacular's is a set of classes to subclass,
configured by the same annotations as the presentation. The old table editor's cursor classes
(`ArrowKeyTableCursor`, `CellEditorTableCursor` and the tree variants), sort dialog and `IField`
columns are replaced by JFace's cell editing and focus cells, header sorting, and `Column`.

## Stage 4: Persistence and model versions (done)

Models are stored through [Bindery](https://github.com/sdybiec/Bindery) and upgraded with
[Cambium](https://github.com/sdybiec/EMF-Model-Evolution).

| | |
|---|---|
| ✅ | Java 21 throughout; Bindery built from source into a p2 repository the build reads |
| ✅ | `ModelDocument` on Bindery's `EDocument`: new, open, open read-only, save, save as, close; dirty state from Bindery's command stack |
| ✅ | One editing domain per model, made through Bindery's editing domain factory option; the navigator, table editors and context menus rebind when the model changes |
| ✅ | Bindery's questions (replace a file, upgrade a model) answered by its dialogs in the application, or by a handler in tests |
| ✅ | `ModelEvolution`: versions read from `.ecore` files, rename migrators, registered with Bindery |
| ✅ | Librarian in two versions; libraries saved with 1.0.0 open upgraded |

Bindery took two changes for this: it is now under EPL-2.0, and it takes an editing domain
factory, so Vernacular's domain (with its deletion rules) wraps Bindery's command stack and
resource set.

## Stage 5: Generation and richer views (done)

| | |
|---|---|
| ✅ | Application generator: a `<model>.app` plug-in (model, application, perspective, navigator, `plugin.xml`) from a GenModel, with settings on a GenModel annotation, and a Generate Application command |
| ✅ | Problems view grouped by rule or by element; the view remembers the choice |
| ✅ | Property sheet: model order, problem markers, editors chosen per descriptor, feature, annotation or type (color, suggestions), shared with table cells; the Properties view in applications |
| ✅ | Views that follow the selection: `ModelSelectionView`, with Contents and References views, pinning, and recomputation after each change; Window > Show View in applications |
| ✅ | Tree tables: `ModelTreeTable` (the navigator's tree with feature columns matched by name, shared cell editing and sorting) and `ModelTreeTableEditor`; table editors share a `DocumentEditor` base |
| ✅ | Notifications for derived features: `dependsOn` paths (with `*` for repeated references), a `DerivedFeatureNotifier` that sends `SET` notifications when a computed value changes, attached by `ModelDocument` |
| ✅ | Editing a multi-valued feature in a dialog: `FeatureValuesDialog` (filtered choices, checked typed values, bounds) as the default editor for multi-valued properties and table cells |

## Stage 6: Packaging (done)

Goal: Vernacular installable into an Eclipse IDE and usable as a target platform for
applications, with both checked in CI.

| | |
|---|---|
| ✅ | Features: a runtime feature (validation, edit and application bundles with their UIs), a tools feature (the generators and their commands, for the Eclipse IDE), and source features. The example and the tests stay out of both |
| ✅ | A p2 repository (`releng/com.humanfactor.emf.vernacular.repository`) with a category for each feature, built by `verify`. It holds only Vernacular's own features until the dependencies item is decided |
| ✅ | Dependencies: the repository includes Bindery, Cambium and Tessera in a feature that the runtime feature requires (`com.humanfactor.emf.vernacular.bindery.feature`), and references the Eclipse 2025-09 release for EMF, the workbench and SLF4J |
| ✅ | An install test in CI: install both features from the built repository into a bare Eclipse platform |
| ✅ | Build a generated application against the repository as its target platform, in CI: `releng/application-check` builds the application the generator test produces with [vernacular.target](https://github.com/sdybiec/vernacular/blob/main/docs/vernacular.target), exports it as a product and starts it |
| ✅ | Legal: `NOTICE.md` lists every bundle that is shipped or required, with its license; features carry the EPL-2.0 license and copyright; bundles and their source bundles include `about.html` |
| ✅ | API: mark internal packages `x-internal`, review the exported packages before they are frozen, and add an API baseline check. The review is in [api.md](api.md): runtime packages are API, generator packages are internal, and CI compares each build with the latest published version, once there is one |
| ✅ | Publishing workflow: a `v*` tag that matches the version in `pom.xml` builds, tests and install-checks the repository, and attaches it, zipped, to a GitHub Release. Moving to the next snapshot version afterwards is a manual step, described in [releasing.md](releasing.md) |
| ✅ | Documentation: installing from the repository, a target definition for application developers ([vernacular.target](https://github.com/sdybiec/vernacular/blob/main/docs/vernacular.target)), and the publishing steps in [releasing.md](releasing.md) |

## Stages 7 to 13: Behavior and customization

Goal: a place for the behavior and customization that annotations can't express, that works
the same for dynamic and generated models.

With generated model code, behavior lives in methods marked `@generated NOT`: derived getters,
operation bodies, setters with side effects. Generated item providers decide, for example,
which values to offer, and how drag and drop and copying work. A dynamic model has neither, so
today it can't compute a derived value or run an operation, and a reflective item provider
offers every value a reference can reach. Stages 1 to 5 give structure and presentation a code
fallback wherever there's an annotation; these stages do the same for behavior, and cover the
customization real applications need.

The design is in [customization.md](customization.md): code first, with declarations as
shortcuts; domain semantics as Ecore annotations, presentation and interaction in a Vernacular
model file, generator settings on the GenModel; and code winning over the file, which wins
over annotations.

The stages follow what each needs first. The dependency engine and the Vernacular model file
come first because everything later refreshes through the one and is declared in the other.
Each stage ends, as earlier ones did, with a green build, tests for what it adds, the Librarian
example using it, and the README updated.

## Stage 7: Dependencies (done)

One dependency engine, so everything later refreshes the same way. An internal change, with no
new file format.

| | |
|---|---|
| ✅ | One dependency engine for labels, tooltips, decorators, computed columns, derived features, enablement and preferences, replacing the two trackers in label templates and `DerivedFeatureNotifier`. Paths gain `^`, a step to the container, checked against every possible container (`^(Library).name` where they differ); notifications are batched per command, with or without EMF Transaction |
| ✅ | A model access interface through which Vernacular's own code changes and reads the model: run a command, run a change without undo (loading, Cambium upgrades), and read. Without transactions it executes commands on the stack as today; stage 14 adds its transactional form |
| ✅ | A domain annotation source, `http://www.humanfactor.com/vernacular/model`, for `onDelete`, `dependsOn` and `category`. The presentation source is still read for `onDelete` and `dependsOn`, with a warning |

## Stage 8: The Vernacular model file (done)

The home for presentation and interaction. At first it holds the presentation settings that
annotations already give, so it is tested against existing behavior.

| | |
|---|---|
| ✅ | The Vernacular model file: an EMF model in the application's bundle, naming classes and features within its package and recording the model version it was checked against. Applications load their files in code, combined in order, later files winning; every reference is checked on load, with suggestions for broken names |
| ✅ | Generated applications start a `.vernacular` file per package in their `model/` folder, and their model class loads it |
| ✅ | The file holds today's presentation settings: labels, grouping, partitioning, navigator tabs, columns, wizards and property editors, with the same results as the annotations |
| ✅ | Move Presentation to Vernacular Model File, in the IDE and as a headless API: presentation annotations into a file, `onDelete` and `dependsOn` to the domain source, from the current version's `.ecore` only |
| ✅ | Update to Current Model Version, as a headless API (`ModelEvolution.updateFile`): map a file's names through the model's Cambium migrators, the same mapping the data uses, listing what it can't map. Cambium 2.1's accessors expose the mapping, through Bindery's move to Cambium 2.1.1 |
| ✅ | Checking `.vernacular` files against the workspace's models in the IDE, with problem markers and suggested names |
| ✅ | Librarian moves its presentation into a `.vernacular` file, and its `onDelete` to the domain source |

## Stage 9: Presentation (done)

Labels, icons and what the navigator and tables show, customized in code and in the file.

| | |
|---|---|
| ✅ | Names and localization: display names for classes (singular and plural), features and enumeration values, with descriptions; `%key` names translated from a properties file; falling back to a generated item provider's strings, then the humanized identifier |
| ✅ | Labels computed in code, with their dependencies, beside today's templates; styled labels |
| ✅ | Tooltips per class: a template or a function, in code, the file or an annotation (per table column with computed columns, below) |
| ✅ | Icons and decorators: a base image from code or the file, and decorators with a condition, an image, a corner, a priority and dependencies on child or parent state. The validation overlay becomes one decorator. Annotations declare conditions that need no logic |
| ✅ | The navigator's tree: order by a feature, a path, the label or a comparator; filters, which the user can switch; hidden classes. Counts and deletion still see the whole model |
| ✅ | Computed table columns: a function of the row with its dependencies, sorted by value, optionally editable through a command. `columns` annotations gain paths such as `author.name` |

## Stage 10: Interaction (done)

What users do with objects: context menus, drag and drop, copy and paste, and what undo says.
Operations join the object actions in stage 11.

| | |
|---|---|
| ✅ | Object actions: what they apply to (a class or a predicate), one object or several, visibility, enablement with a reason, an undoable command for each case, and placement. Headless, in an `Interaction` registry, and shown in context menus. Set-value actions are declared in the file or annotations. `MenuContribution` stays for other items |
| ✅ | Object actions as Eclipse commands, with key bindings and main menu or toolbar entries, through a generic handler (`ObjectActionHandler`, naming the action after its class or in a command parameter) |
| ✅ | Editing policies for drop, copy and paste, per class, consulted by `VernacularEditingDomain` before the item providers' own commands. Each result is one undoable command. Set in code on `Interaction`, which `ModelDocument` shares with its domains, the navigator and the editors |
| ✅ | Undo labels: templates for object actions (`withUndoLabel("Check Out {title}")`), and readable names for EMF's own commands, such as "Change Pages of Dune", given by `VernacularEditingDomain`. An editing policy's command keeps the label its code gives it |

## Stage 11: Model behavior (done)

Behavior that EMF runs: computed values, operations and reactions, for dynamic and generated
models.

| | |
|---|---|
| ✅ | A `Behavior` registry per package, in code: behavior for a class, a feature or an operation, inherited by subclasses. Installed as EMF delegates: directly for dynamic models; for generated models, only on features and operations whose Ecore declares Vernacular's delegate, so their generated code calls it. Elsewhere a generated model's own code runs, and a registration that can't take effect is reported. The application generator writes an empty `createBehavior()` in the generated model class for hand-written registrations, and writes no behavior itself |
| ✅ | Derived values: compute a derived feature with a function, installed as EMF's setting delegate, so `eGet` works on dynamic and generated models alike. `dependsOn` keeps notifying as before |
| ✅ | Operations: implement an `EOperation` with a function, installed as EMF's invocation delegate, so `eInvoke` works on dynamic models. Each operation is also an object action (stage 10), its parameters asked for with the wizard's fields |
| ✅ | Reactions: changes that follow a change, such as a date set when a status changes. Each reaction is its own command, executed after the change that caused it, and undo combines them: undoing the change undoes its reactions, and redo replays both as recorded. Reactions also follow changes made outside commands, as their own undo entries. They don't run during undo, redo, loading or model upgrades; cascades have cycle detection and a depth limit |
| ✅ | Initial values: computed values for new objects, such as today's date, a generated identifier or a value taken from the parent, used by initializers (stage 12) |
| ✅ | Conditional editing: whether a feature can be changed, decided per object, for the property sheet, table cells, wizards and layouts, for example a book that can't be edited while it is checked out |
| ✅ | Value choices: narrow the values offered for a reference or attribute per object, for drop-downs, the property sheet and `FeatureValuesDialog`, without a generated item provider |
| ✅ | Conversion delegates for custom data types in dynamic models, installed by `Behavior`, where the instance class's `String` constructor or `valueOf` and `toString` don't round-trip. Storage never depends on the locale; see [Value editors and data types](customization.md#value-editors-and-data-types) |

Decided:

- **Generated models use `Behavior` where their Ecore declares Vernacular's delegate.** EMF's
  generated code calls setting and invocation delegates only when the model declares them
  before generation; otherwise the generated method runs, edited by hand as today. Generators
  write only the `createBehavior()` hook, never behavior.
- **Reactions run after the change, and undo combines them with it.** This covers changes made
  outside commands too, which a reaction inside the causing command could not.

## Stage 12: Provisioning new objects (done)

Creating objects with their related objects, through initializers and wizards laid out by
category or by a layout model, with field editors shared with the property sheet and tables.

| | |
|---|---|
| ✅ | Value editors, headless, with two renderings: a `CellEditor` for the property sheet and tables, and a form field for wizards and layouts. One registry by feature, name, `EDataType` and Java class replaces `PropertyEditors` and the wizard's own field kinds. Display formats per data type, localized and kept apart from storage; EMF's facets checked as the user types; per-field markers and page completion |
| ✅ | Initializers, per class and headless: initial values, a check of the whole form, and on Finish one compound command that also creates or changes related objects |
| ✅ | Wizard pages from feature categories when a class has no `wizard` annotation: the GenModel's categories for generated models, the domain `category` key for dynamic ones. The property sheet groups by the same categories |
| ✅ | A layout model of Vernacular's own, in the Vernacular model file: pages, sections and fields per class, with widget hints that pick a value editor's kind, and conditions. EMF Forms is not a dependency |
| ✅ | Replacing a whole wizard for a class, or one page by its title, with SWT code working on the same initializer |

## Stage 13: Application (done)

Saving, finding, moving data in and out, and preferences.

| | |
|---|---|
| ✅ | Save participants: run before a save, refuse it or warn, stamp values in one command just before saving, and optionally refuse while there are validation errors |
| ✅ | Find: a headless search by text or by condition, over a document or a subtree, with results that reveal objects in the navigator; search providers in code |
| ✅ | Import and export: `Importer` and `Exporter` interfaces, File > Import and Export, an import as one undoable command, and reports as exporters. No bundled reporting engine |
| ✅ | Preferences: typed settings declared in the Vernacular model file, a generated preference page, and preferences watched by the dependency engine |
| ✅ | Librarian uses each kind of behavior and customization from stages 7 to 13, and the README says where each goes: domain annotations, the Vernacular model file, `Behavior`, or code |

## Stage 14: Transactions, optional (done)

Goal: applications can choose a transactional editing domain from EMF Transaction, for diagrams
over the same model, background jobs that read or change it, workbench undo, or validation that
rolls back a bad change. Batching notifications per command doesn't need it: stage 7 already does that. The
design is in [customization.md](customization.md#transactions-optional).

| | |
|---|---|
| ✅ | Bindery: the editing domain factory can supply a command stack that is both transactional and an `EDocumentCommandStack`, partitioned models included (Bindery's SPI-06; Vernacular builds against it) |
| ✅ | The deletion rules move out of `VernacularEditingDomain` into a command factory that both kinds of editing domain use: `VernacularCommands`, found through `VernacularDomain`, which also makes the policies' commands and the undo labels |
| ✅ | An optional bundle, `com.humanfactor.emf.vernacular.transaction`, the only one that depends on EMF Transaction: a transactional editing domain and the transactional form of the model access interface (`TransactionalDomains`, set on a document with `setDomains`, in the optional `com.humanfactor.emf.vernacular.transaction.feature`) |
| ✅ | Batches inside each command's transaction, since a derived feature's notification needs a write transaction; reactions as triggers that join the transaction, with the same single undo step as without transactions; validation on commit, off by default, with validation after commit instead |
| ✅ | Workbench undo through EMF Workspace, an option off by default: commands also go into the Eclipse operation history, with one undo context per document and no limit; Vernacular's Undo and Redo undo through the document's stack, which undoes the top operation in that context, so they work the same with it on |
| ✅ | Background jobs read and write through the model access interface in transactions (`ModelJobs`, which Find uses); no transaction held on the user interface thread while waiting on a job, and a job's result reaches the user interface after its transaction ends, so it needs no privileged runnables |
| ✅ | The test suite runs with both kinds of editing domain, and Librarian can run with either: the document tests (`com.humanfactor.emf.vernacular.app.tests`, `com.humanfactor.emf.vernacular.app.ui.tests` and Librarian's) run a second time with every document in a transactional domain with workbench undo, set by the system property `vernacular.domains`, which also chooses Librarian's |

Eclipse 2025-09 ships EMF Transaction 1.10.0, EMF Validation 1.9.0 (which EMF Transaction
requires) and EMF Workspace 1.6.0, all from the release repository Vernacular already uses.

## Stage 15: Forms and value editors (done)

Goal: existing objects laid out as their layouts say, not only new ones, and the value editors
stage 12 left out and applications need. The design is in
[customization.md](customization.md#forms-for-existing-objects).

| | |
|---|---|
| ✅ | A headless form for an existing object in `com.humanfactor.emf.vernacular.edit`: its pages, sections and fields from the class's layout, conditions checked again after each change, each field changing the model through one command and showing changes made elsewhere, and its feature's problems |
| ✅ | A Form view in `com.humanfactor.emf.vernacular.app.ui` that follows the selection and renders the form, pages as tabs; Librarian shows it |
| ✅ | A separate layout for existing objects, used instead of the wizard's when a class declares one: `form` beside `wizard` in the Vernacular model file and the annotations, and `Initialization.form` in code; inherited by subclasses and checked by the file checker |
| ✅ | Date and number value editors: a date field with a pop-up calendar, empty text being no value; a spinner and a slider for numbers that always have a value, within their facet bounds |
| ✅ | File and folder choosers, a checklist for a many-valued enumeration or reference, and password text |

Each value editor works in wizards and the Form view, and as a cell editor in the property sheet
and tables where one fits, and is named for the Vernacular model file and annotations.

## Stage 16: Generated applications (done)

Goal: a generated application that starts with every place a customization goes, and the
pieces stage 15 left out. The design is in
[customization.md](customization.md#generated-applications).

| | |
|---|---|
| ✅ | A starter Vernacular model file written out from the GenModel: label templates, table columns and wizard pages from categories |
| ✅ | A generated `<Model>Customization` class with empty `Behavior`, `Interaction`, `Initialization`, value editor and save participant registrations, replacing `createBehavior()` |
| ✅ | The Form and Find views in the generated perspective, a preference page, and an example preference in the starter file |
| ✅ | CI generates an application from Librarian's GenModel, builds it and runs the application check |
| ✅ | Calendar and spinner cell editors; passwords hidden from label templates, tooltips and Find; file name patterns in the model file and annotations |

## Stage 17: Shared models (done)

Goal: Vernacular applications that show and work with a model shared through Bindery's CDO
engine. The design is in [customization.md](customization.md#shared-models).

| | |
|---|---|
| ✅ | Design: how element state, other users' commits, conflicts and locks reach Vernacular's views and dependency engine |
| ✅ | Bindery: passive update mode `CHANGES`; `updating` and `updated` around each incoming commit's notifications, and detachment notifications; lock state per object, with lock and unlock; conflict details with keep theirs and keep mine. Then a Vernacular pull request moves the Bindery pin |
| ✅ | Shared documents in `ModelDocument`, and `com.humanfactor.emf.vernacular.cdo.feature` with Bindery's CDO engine: each incoming commit is one change batch, without reactions or an undo entry, with views updating on the display thread; Undo and Redo off while objects are in conflict; objects deleted by another user leave editors and the selection; the transactional option refused for CDO documents |
| ✅ | `com.humanfactor.emf.vernacular.cdo.ui`: element state and lock decorators through the decorator layer; Commit and Rollback in the File menu and toolbar through `DocumentActions`; File > Open Shared... with Bindery's location dialog |
| ✅ | The conflict dialog: each object in conflict with my value and theirs, keep theirs or keep mine, or Roll Back; EDOC-704 names the locked object and its holder |
| ✅ | Lock and Unlock object actions; objects another user has locked are read-only, through an edit guard on the domain's commands, and refuse Delete, drop and paste |

Each pull request tests against an embedded CDO server, as Bindery's CDO tests do.

## Stage 18: Generating without Eclipse (done)

Goal: Vernacular's application and validation generators run in plain Maven with
[ModelForge](https://github.com/sdybiec/ModelForge), as they do in Eclipse. The design is in
[customization.md](customization.md#generating-without-eclipse).

| | |
|---|---|
| ✅ | Both generators' adapter factories declare their own `DESCRIPTOR`, so ModelForge creates them; tests generate through each `DESCRIPTOR` alone, with the project's workspace directory mapped elsewhere, as ModelForge does (generating outside OSGi is the example's job) |
| ✅ | A plain Maven example project, `examples/modelforge-librarian`, that generates Librarian's application and validation code with ModelForge, from the jars in a local build of Vernacular's p2 repository |
| ✅ | CI runs the example, with ModelForge 1.0.6 from Maven Central, and compares its output file for file with what the generator tests write for Librarian through Eclipse in the same run, so Eclipse and Maven generate the same files |
| ✅ | README: a team's `pom.xml` for both generators, with `generatorClasspath`, `customProjectTypes` and `uriMappings` |

## Stage 19: Shared models, part two (done)

Goal: looking back at a shared model, working on branches, and searching on the server. The
design is in [customization.md](customization.md#shared-models-part-two). Working offline is
stage 21.
Each Bindery row restores or adds a requirement in Bindery's spec, then a Vernacular pull
request moves the Bindery pin.

| | |
|---|---|
| ✅ | Bindery: history (ON-06): a document's commits with time, user, comment and changed objects, and a read-only document as of any commit. Then a Vernacular pull request moves the Bindery pin |
| ✅ | History view: the shared model's commits, or the selected object's; opening a past state read-only, in a second window; Compare with now; commit comments |
| ✅ | Bindery: branches (ON-06): open on a branch, create, list, switch and merge, with merge conflicts as `EDocumentConflict`s; in the same Bindery pull request and pin move as history |
| ✅ | Switch Branch..., New Branch... and Merge Branch..., with the branch shown and merge conflicts in the conflict dialog |
| ✅ | Bindery: server queries (ON-05) in CDO's OCL: `EDocumentQueries` runs an OCL expression on the server and returns the document's matching elements, seeing uncommitted changes; failures are EDOC-306. Then a Vernacular pull request moves the Bindery pin |
| ✅ | Find on a shared model runs on the server, loading only the matches; conditions that can't become OCL run locally over the server's candidates |

Each pull request tests against an embedded CDO server, as stage 17's do.

## Stage 20: Diagrams (done)

Goal: diagram views over the same model, built on GEF Classic with Vernacular's labels, commands,
undo, dependency engine and locks, for plain, transactional and shared documents. The design is
in [customization.md](customization.md#diagrams).

| | |
|---|---|
| ✅ | The diagram declaration, headless in `com.humanfactor.emf.vernacular.edit`: nodes from paths, edges from references, containment as nesting, styles by condition, layout and tools; in code, the Vernacular model file and annotations |
| ✅ | `com.humanfactor.emf.vernacular.diagram.ui` and its feature: a diagram editor showing nodes and edges with Vernacular's labels, icons and decorators, updated through the dependency engine; Zest layouts; positions kept per user in a layout file, beside the document for a file; Open Diagram on context menus and the Window menu |
| ✅ | Editing in the diagram: creating nodes (through the new-object wizard where there is one), connecting, reconnecting, deleting with the deletion rules, direct edit of labels; the context menu, Form view and property sheet follow its selection |
| ✅ | Diagrams of shared models: element state and lock overlays, read-only locked objects, and other users' commits updating the diagram |
| ✅ | Librarian: a diagram of writers and their books |

## Stage 21: Working offline (done)

Goal: working on a shared model while disconnected, then updating from the server and syncing
back, on Bindery's Vellum engine over [EMFStore-NG](https://github.com/sdybiec/EMFStore-NG). The
design is in [customization.md](customization.md#working-offline).

| | |
|---|---|
| ✅ | The design note and this stage: Vellum as the first offline engine |
| ✅ | `com.humanfactor.emf.vernacular.vellum`: offline documents headless. Commit, Update, Sync, Share and Checkout through the document, with Update, Sync and Resolve each bringing other users' versions in as one change batch; out of date and element state; conflicts through the same conflict model as CDO. Tested against EMFStore-NG's server in process |
| ✅ | `com.humanfactor.emf.vernacular.vellum.ui`: Commit, Update and Sync in the File menu; the Out of date overlay, with "out of date" in the window title and status line; element state and conflict overlays; Resolve Conflicts through Vernacular's conflict dialog, which no longer needs CDO |
| ✅ | CI and the install check with EMFStore-NG's bundles |
| ✅ | Librarian offline: a Vellum model checked out, changed disconnected, updated and synced |

## Stage 22: More offline engines (done)

Goal: working offline against a CDO server, and deciding whether Bindery's EMFStore engine is
built. The design is in [customization.md](customization.md#more-offline-engines).

| | |
|---|---|
| ✅ | The design note and this stage |
| ✅ | Bindery: an offline mode of the CDO engine on CDO workspaces, with its spec (OFF-01, OFF-02, closing, capability matrix) and tests against a CDO server in process |
| ✅ | Move Vernacular's Bindery pin to it |
| ✅ | Vernacular: offline CDO documents with the same Commit, Update and Sync, overlays and conflict dialog as Vellum's, which move behind the engine so both offline engines share them; Librarian working offline against a CDO server |
| ✅ | Bindery: an EMFStore 1.9.0 prototype on Java 21, with a server in process and Share, Commit, Update and a conflict through the client API, closing Bindery's open question either way (it worked: "build on 1.9.0") |
| ✅ | Bindery's EMFStore engine as its spec describes: the engine, conflicts and attachments, and upgrading with Cambium |
| ✅ | Move Vernacular's Bindery pin to it |
| ✅ | Vernacular's support for EMFStore documents: the binding, an optional feature with Bindery's engine and migrator, and Librarian working offline against an EMFStore server |

## Stage 23: Maven Central and the browser (done)

Goal: Bindery's and Vernacular's builds ready to publish to Maven Central, and Vernacular in
browser apps. The design is in [customization.md](customization.md#maven-central-and-the-browser).

| | |
|---|---|
| ✅ | The design note and this stage |
| ✅ | Bindery: its build ready for Maven Central, with its spec: sources and javadoc jars, POM metadata and signatures for the bundles whose dependencies are all on Central, a check that keeps it so, and a publishing workflow started by hand |
| ✅ | Move Vernacular's Bindery pin to it |
| ✅ | Vernacular: its build ready for Maven Central the same way |
| ✅ | Bindery: its web package on Sapwood 0.2.0, and Vernacular's pin moved to it |
| ✅ | Browser Vernacular's headless core in `web/`: the model file and annotations, paths and dependencies, presentation, validation, object actions and documents through Bindery's web engines |
| ✅ | Its user interface as web components: the application shell, navigator, table, form and problems |
| ✅ | Librarian in the browser, a check that the Java and TypeScript cores agree on Librarian, and CI for both |

## Stage 24: Behavior and wizards in the browser (done)

Goal: browser Vernacular runs an application's behavior and asks for new objects' values, as the
desktop does (stages 11 and 12). The design is in
[customization.md](customization.md#stage-24-behavior-and-wizards).

| | |
|---|---|
| ✅ | The design note and stages 24 to 26 |
| ✅ | A TypeScript `Behavior` with the desktop's names and shape, registered on the document: derived values with their dependencies, from code, the model file and annotations, and conversions |
| ✅ | Operations as object actions, and reactions |
| ✅ | Initial values, conditional editing and value choices |
| ✅ | The new-object wizard as a web component: pages, sections and fields from layouts or feature categories, conditions, initializers, and replacing pages or the wizard per class |
| ✅ | Librarian using them, and the agreement report extended with derived values, initial values and choices |

## Stage 25: Find, import and export, and preferences in the browser (done)

Goal: the rest of stage 13 in the browser. The design is in
[customization.md](customization.md#stage-25-find-import-and-export-and-preferences).

| | |
|---|---|
| ✅ | Find: text and condition queries over a document or subtree, search providers, and a `vn-find` element whose results select objects |
| ✅ | Import and export: importers and exporters registered on the document, in the File menu, through the browser's file picker and downloads |
| ✅ | Preferences: a `vn-preferences` element with pages by category, and values kept in local storage |
| ✅ | Librarian using them, and Find results in the agreement report |

## Stage 26: Diagrams in the browser (done)

Goal: stage 20's diagrams in the browser, from the same declarations. The design is in
[customization.md](customization.md#stage-26-diagrams).

| | |
|---|---|
| ✅ | The declaration in the TypeScript core, from code, the model file and annotations, checked as the desktop checks it, with each diagram's nodes and edges in the agreement report |
| ✅ | A `vn-diagram` element drawing nodes, edges, compartments, labels, icons, decorators and styles as SVG, with elkjs layouts and positions kept per user in browser storage |
| ✅ | Safe deletion in the TypeScript core (the `onDelete` rules, deletion plans and one undoable command), with Delete in the navigator and Edit menu, its dialog, and Librarian's deletion plans in the agreement report |
| ✅ | Editing: palette, create (through the wizard), connect, reconnect, delete, direct edit and context menus, each one undoable command |
| ✅ | Librarian's diagram in the browser |

## Stage 27: Working offline in the browser (done)

Goal: stage 21's offline work in the browser, on Bindery's browser Vellum engine. The design is in
[customization.md](customization.md#stage-27-working-offline-in-the-browser).

| | |
|---|---|
| ✅ | Vellum documents in the TypeScript core: Commit, Update, Sync, Share and Checkout, incoming changes as one batch, out of date, element state and conflicts, tested in Node against Vellum's test kit |
| ✅ | The File menu's offline actions, the overlays, and a `vn-conflicts` dialog |
| ✅ | A CI job that starts Vellum's server from Maven Central and runs browser tests against it |
| ✅ | Librarian with an optional Vellum server, and the operators' guide |

## Stage 28: Generated browser applications (done)

Goal: stage 16's generator for the browser: a starter browser application from the same GenModel and
model file. The design is in
[customization.md](customization.md#stage-28-generated-browser-applications).

| | |
|---|---|
| ✅ | Bindery's web packages ready to publish on npm |
| ✅ | Vernacular's web package ready to publish on npm, with a publishing workflow started by hand |
| ✅ | The browser generator: shared templates (`main.ts`, `behavior.ts`, `index.html`, build script, `package.json`, `tsconfig.json`, with Vellum as an option), the Java renderer, Eclipse's Generate Browser Application and ModelForge |
| ✅ | The npm script, `vernacular-generate`, and a test that both renderers write the same files |
| ✅ | CI generates Librarian's browser application, builds it and opens it in a browser; documentation |

## Stage 29: Editing in the browser (done)

Goal: the desktop's remaining editing in the browser: table cells, multi-valued features, and drag
and drop with cut, copy and paste. The design is in
[customization.md](customization.md#stage-29-editing-in-the-browser).

| | |
|---|---|
| ✅ | The design note and the roadmap for stages 29 and 30 |
| ✅ | Editing cells in place in tables and tree-tables |
| ✅ | The multi-valued feature editor |
| ✅ | Drop, copy and paste policies on `Interaction` and edit guards on the document; drag and drop in the navigator; Cut, Copy and Paste |
| ✅ | Librarian using them, drops and pastes in the agreement report, and the documentation |

## Stage 30: History on a Vellum server (done)

Goal: stage 19's history in the browser, for documents on a Vellum server: the History panel, past
versions, Compare and commit comments. The design is in
[customization.md](customization.md#stage-30-history-on-a-vellum-server).

| | |
|---|---|
| ✅ | Bindery: history, past versions and commit comments in its browser Vellum engine |
| ✅ | Vernacular's Bindery pin moved to it |
| ✅ | `vn-history`, past versions in read-only tabs, Compare and commit comments |
| ✅ | Librarian, and the real-server browser tests |

## Stage 31: The workbench foundation (done)

Goal: the Vernacular Workbench as a Vernacular application whose domain is the model file, in the
Eclipse IDE. The design is in [customization.md](customization.md#stage-31-the-workbench-foundation).

| | |
|---|---|
| ✅ | Design note and roadmap |
| ✅ | Prototype: Librarian's model file open in a standalone Vernacular application, and what it shows about this design |
| ✅ | The model file's bounded contexts, as navigator tabs, and a view of the file by the application's classes |
| ✅ | Live settings, on both platforms: settings that change in open views, and valid settings applied beside mistakes |
| ✅ | The other gaps the prototype found in Vernacular: problems on objects, one registry of value editors |
| ✅ | References derived from the model file's names, and pickers for them |
| ✅ | The application as the domain: every class, feature and enum, customized or not |
| ✅ | Models of several packages, each with its own model file, and feature maps, on both platforms |
| ✅ | Vernacular's views without the application shell: several documents in a window |
| ✅ | The IDE editor for `.vernacular` files, and the Vernacular perspective |
| ✅ | Editors with content assist for paths, conditions and templates |
| ✅ | The preview, which follows each change, and running applications that reload their model files |
| ✅ | Librarian's model file edited in the workbench in CI, and the documentation |

## Stage 32: The workbench: icons (done)

Goal: the first visual tools in the Vernacular Workbench, for icons: designs generated for every
class and group and then customized, an icon designer and an icon library in the Eclipse IDE, the
application's palette, and SVG icons written into the application. The design is in
[customization.md](customization.md#stage-32-icons).

| | |
|---|---|
| ✅ | Design note and roadmap |
| ✅ | Icon designs of classes and decorators and the palette in the model file, and the generator, headless: default designs, SVG output, the Maven goal and the check that committed icons are current |
| ✅ | Images and icon designs for groups, partitions, object actions and diagram tools, on the desktop and in the browser, and the `-disabled` images where something is shown disabled |
| ✅ | The icon designer, the workbench's editor for a model file's icon designs |
| ✅ | The palette editor and its checks |
| ✅ | The icon library view, and assigning library icons |
| ✅ | Librarian with a designed icon set, and the documentation |

## Stage 33: The workbench: forms and wizards (done)

Goal: arrange a class's form and new-object wizard on the form itself, and close what stages 31 and 32 left
open. The design is in [customization.md](customization.md#stage-33-forms-and-wizards).

| | |
|---|---|
| ✅ | Design note and roadmap for stages 33 to 35 |
| ✅ | Missing and outdated icons in the Problems view, and no error when a diagram's document closes during a refresh |
| ✅ | Wizards, diagrams, object actions and problems in the preview |
| ✅ | The Form Designer: the live form, its outline and the selected part's settings |
| ✅ | Dragging onto the form and the outline |
| ✅ | Librarian's forms arranged in the designer in CI, and the documentation |

## Stage 34: The workbench: the navigator and labels (done)

Goal: design the navigator on a live tree, and compose labels with the result in view. The design is in
[customization.md](customization.md#stage-34-the-navigator-and-labels).

| | |
|---|---|
| ✅ | New Child on a grouped object, and hiding empty groups, on both platforms |
| ✅ | Group labels as templates, and decorators on groups, on both platforms |
| ✅ | The Navigator Designer: tabs, groups, partitions, order, filters and hidden classes |
| ✅ | The label composer, for labels, tooltips, group labels and decorators |
| ✅ | Paths along incoming references, `~item`, on both platforms |
| ✅ | Librarian's navigator and labels edited in CI, and the documentation |

## Stage 35: The workbench: validation rules (done)

Goal: rules across features without code, and an editor that runs them on real data. The design is in
[customization.md](customization.md#stage-35-validation-rules).

| | |
|---|---|
| ✅ | A bundle for conditions, paths and the dependency engine, which validation can use |
| ✅ | Condition rules and each rule's own message and severity, in Java and the browser, rechecked when what they read changes, and in the agreement report |
| ✅ | Condition rules in the validation generator |
| ✅ | The rules editor for a project's `.ecore` |
| ✅ | Running the rules on a sample or a document |
| ✅ | Librarian's rules, and the documentation |

## Stage 36: Business keys (done)

Goal: find two objects with the same business key when people work at once, and let the user decide. The design is in
[customization.md](customization.md#stage-36-business-keys).

| | |
|---|---|
| ✅ | Loose ends: the navigator when model files reload, and a waiting dialog with Cancel for Sync |
| ✅ | Access to a stored document, on Vellum and EMFStore, with the Bindery pin move it needs |
| ✅ | Vellum: a merge lets its caller say which keyed lists it asks about |
| ✅ | Bindery: the key policy, the check and key conflicts, on Vellum and then EMFStore |
| ✅ | Bindery: key conflicts on CDO, and a check in the server for the policy `reject` |
| ✅ | Validation by the key policy, in place of EMF's error, and keys checked in forms and wizards |
| ✅ | Key conflicts in the conflict dialog |
| ✅ | Key policies in the rules editor, Librarian's keys, and the documentation |

## Stage 37: The workbench: tables and diagrams (done)

Goal: arrange tables and diagrams where they are shown. The design is in
[customization.md](customization.md#stage-37-tables-and-diagrams).

| | |
|---|---|
| ✅ | The Table Designer, for tables and tree-tables |
| ✅ | The Diagram Designer: nodes, edges, shapes, styles and layout |
| ✅ | The diagram's palette, and new diagrams |
| ✅ | Librarian's tables and diagram edited in CI, and the documentation |

## Stage 38: The browser catches up (done)

Goal: tree-tables, pasting between documents and business keys in the browser. The design is in
[customization.md](customization.md#stage-38-the-browser-catches-up).

| | |
|---|---|
| ✅ | Tree-tables |
| ✅ | Copy and paste between documents and tabs |
| ✅ | Bindery: business keys in its browser packages |
| ✅ | Business keys in forms, wizards and the conflict dialog, and in the agreement report |
| ✅ | Librarian in the browser, and the documentation |

## Stage 39: History beyond CDO, and the browser (done)

Goal: history on Vellum and EMFStore on the desktop, and a browser version that sorts, has a dark theme and can be used without a
pointer. The design is in [customization.md](customization.md#stage-39-history-beyond-cdo-and-the-browser).

| | |
|---|---|
| ✅ | Design note and roadmap for stages 39 to 41 |
| ✅ | The History view, past versions and Compare for every engine that keeps history |
| ✅ | Sorting by the headers in the browser's tables and tree-tables, and the folder icon on groups |
| ✅ | The dark theme |
| ✅ | Accessibility: checked in the tests, usable by keyboard, and steps for trying a screen reader |

## Stage 40: A larger example (done)

Goal: a library of 30,000 objects in three bounded contexts, to find what a real application still lacks. The design is in
[customization.md](customization.md#stage-40-a-larger-example).

| | |
|---|---|
| ✅ | The model, and the script that converts or makes up its data |
| ✅ | Times measured on both platforms, with limits checked in CI |
| ✅ | Lists, trees, Find and validation made fast enough on the desktop |
| ✅ | The same in the browser |
| ✅ | The application, designed in the workbench, and the gaps it finds |
| ✅ | The application in the browser, its demo, and the documentation |

## Stage 41: Combining duplicates (done)

Goal: make one object of two that are the same, without losing what either has. The design is in
[customization.md](customization.md#stage-41-combining-duplicates).

| | |
|---|---|
| ✅ | Bindery: the specification, and Combine in its Java engines |
| ✅ | Bindery: the same in its browser packages |
| ✅ | Combine in the desktop's dialog |
| ✅ | Combine in the browser's dialog, the agreement report, Librarian and the documentation |

## Stage 42: Athenaeum's gaps, and quick fixes in the browser (done)

Goal: close what the larger example found and left waiting, and offer quick fixes in the browser too. The design is in
[customization.md](customization.md#stage-42-athenaeums-gaps-and-quick-fixes-in-the-browser).

| | |
|---|---|
| ✅ | Design note and roadmap for stages 42 to 45 |
| ✅ | Choices that know where a new object will go, check marks in tables, and values nobody knows, on both platforms |
| ✅ | Bindery's and Vernacular's browser packages on Sapwood 0.5.2 |
| ✅ | A mixed list seen and ordered in its one order, on both platforms |
| ✅ | Quick fixes in the browser |
| ✅ | Athenaeum using them all, the agreement report, and the documentation |

## Stage 43: The desktop's dark theme and accessibility (done)

Goal: desktop applications that follow the dark theme and can be used without a pointer. The design is in
[customization.md](customization.md#stage-43-the-desktops-dark-theme-and-accessibility).

| | |
|---|---|
| ✅ | A trial of the dark theme, and colors by name in every view |
| ✅ | Diagram colors for the dark theme, on both platforms, and the preference |
| ✅ | Names for every control, checked in the tests |
| ✅ | Everything by keyboard, with Move To and Move Node |
| ✅ | Generated applications, both examples, and the steps that need a person |

## Stage 44: Branches of Vellum documents (done)

Goal: New, Switch and Merge Branch for Vellum documents on both platforms. The design is in
[customization.md](customization.md#stage-44-branches-of-vellum-documents).

| | |
|---|---|
| ✅ | Vellum: a Java workspace on any branch, and a merge that can be looked at before it is committed |
| ✅ | Bindery: the specification, and branches in its Java Vellum engine |
| ✅ | Bindery: the same in its browser packages |
| ✅ | The commands on the desktop, for every engine with branches |
| ✅ | The commands in the browser, Librarian on a Vellum server, and the documentation |

## Stage 45: Translation (done)

Goal: everything an application's users see can be translated, with German as the sample. The design is in
[customization.md](customization.md#stage-45-translation).

| | |
|---|---|
| ✅ | The desktop's text in properties files, and the made-up language that finds what was missed |
| ✅ | The browser's text in catalogs, with the same check |
| ✅ | Rule messages as keys |
| ✅ | German for Vernacular and Librarian, compared in the agreement report, and the documentation |

## Stage 46: CDO made easy (done)

Goal: a developer keeps a model in a CDO repository without learning CDO, and a large one opens as quickly as a file. The rest of it comes after stage 45. The design is in
[customization.md](customization.md#stage-46-cdo-made-easy).

| | |
|---|---|
| ✅ | Bindery: a document fetched in one go; the Bindery pin with it, and a test that counts the requests |
| ✅ | Bindery: feature maps refused with an error of their own, and what a repository offers |
| ✅ | The Bindery pin, and Athenaeum's speed on a CDO server checked in CI |
| ✅ | The development server, and the settings for a production one |
| ✅ | Repository Information, and commands disabled with the reason |
| ✅ | The generator's `cdo` and `offline` settings |
| ✅ | Librarian's live editing, and the documentation |

## Stage 47: Dependable CDO editing

Goal: a lost connection, a crash or a server that stops answering costs a user of a shared model no work, and the application says what is going on. The design is in
[customization.md](customization.md#stage-47-dependable-cdo-editing).

| | |
|---|---|
| ✅ | Design note and roadmap for stages 47 and 48 |
| ✅ | Loose ends: access keys in the English menus, Athenaeum's rule messages in German, a generated CDO application used on a server in a test |
| ✅ | Bindery: the location dialog's tree named, and its texts translatable |
| ✅ | Bindery: a request ends when its connection is lost, so the window doesn't freeze |
| ✅ | Changes that arrive while a view reads: a test under load, and Bindery brings them in on the display's thread |
| ⬜ | Bars for a lost connection and lost locks, and commands disabled with the reason |
| ⬜ | Uncommitted changes offered again after a crash |
| ⬜ | Librarian, and the guide with a lost connection and a recovery |

## Stage 48: EMFStore in the browser

Goal: desktop and browser users share one EMFStore model. The design is in
[customization.md](customization.md#stage-48-emfstore-in-the-browser).

| | |
|---|---|
| ⬜ | Bindery: business keys in the browser's EMFStore engine |
| ⬜ | `EmfStoreServers`, and EMFStore models in the browser's menus, conflict dialogs and overlays, with copies on the device |
| ⬜ | Librarian on an EMFStore server, tested in CI with a desktop user and a browser user |
| ⬜ | EMFStore: versions listed and read through the interface for web clients |
| ⬜ | Bindery: history in the browser's EMFStore engine |
| ⬜ | The History view on EMFStore models in the browser, and the documentation |

## Decisions

- **The repository includes Bindery.** Vernacular's p2 repository ships Bindery, Cambium and
  Tessera in `com.humanfactor.emf.vernacular.bindery.feature`, at the versions it is built and tested with, so
  users install from one place. CI still builds Bindery from the commit it pins. When Bindery
  has releases of its own, the feature can give way to a reference to Bindery's repository.

- **Releases are published as GitHub Releases.** The zipped p2 repository is attached to a
  release for each `v*` tag. This works while the repositories are private; users install it as
  an archive. GitHub Pages, for a stable update URL, can follow once the repositories are public.

- **Templates stay in JET.** Generators plug into EMF's `Generator` as their own project type,
  so they get EMF's import handling, formatting and JMerge for free, and run from the same
  places EMF's do. The JET builder isn't needed: a test compiles each template inside OSGi and
  fails if the committed Java class is out of date (`-Dvernacular.updateTemplates=true`
  rewrites it). Snapshot tests keep generated output reviewable.

- **Presentation is read at run time, not generated.** The old framework generated item
  providers from GenModel extensions. Vernacular reads Ecore annotations (or code) through a
  decorator over any item providers. Changing a label or a grouping needs no regeneration,
  works with reflective editors, and is tested without generated code.

- **Browser application templates are plain files, not JET.** Stage 28's generator is rendered by
  both Java and TypeScript, so its templates are plain files with placeholders, which both can
  read; the desktop generators stay in JET.

- **The workbench is a Vernacular application.** Its domain is the model file, so the tools for
  application developers are built with what they build applications with, and what the
  workbench lacks is fixed in Vernacular for everyone. The model file still stores names, not
  references; the workbench derives references from them.

- **Validation rules stay in the Ecore model.** The workbench's rules editor writes annotations in the
  `.ecore`, not in the model file: rules are facts that every application of a model shares, and the
  generator and the browser read them from one place. Conditions join them, so that rules across features need no code.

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
| ✅ | Model Problems view (`org.vernacular.validation.ui`) built on tracker events, with `ProblemList` as its headless model |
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
| ✅ | A p2 repository (`releng/org.vernacular.repository`) with a category for each feature, built by `verify`. It holds only Vernacular's own features until the dependencies item is decided |
| ✅ | Dependencies: the repository includes Bindery, Cambium and Tessera in a feature that the runtime feature requires (`org.vernacular.bindery.feature`), and references the Eclipse 2025-09 release for EMF, the workbench and SLF4J |
| ✅ | An install test in CI: install both features from the built repository into a bare Eclipse platform |
| ✅ | Build a generated application against the repository as its target platform, in CI: `releng/application-check` builds the application the generator test produces with [vernacular.target](vernacular.target), exports it as a product and starts it |
| ✅ | Legal: `NOTICE.md` lists every bundle that is shipped or required, with its license; features carry the EPL-2.0 license and copyright; bundles and their source bundles include `about.html` |
| ✅ | API: mark internal packages `x-internal`, review the exported packages before they are frozen, and add an API baseline check. The review is in [api.md](api.md): runtime packages are API, generator packages are internal, and CI compares each build with the latest published version, once there is one |
| ✅ | Publishing workflow: a `v*` tag that matches the version in `pom.xml` builds, tests and install-checks the repository, and attaches it, zipped, to a GitHub Release. Moving to the next snapshot version afterwards is a manual step, described in [releasing.md](releasing.md) |
| ✅ | Documentation: installing from the repository, a target definition for application developers ([vernacular.target](vernacular.target)), and the publishing steps in [releasing.md](releasing.md) |

## Stage 7: Behavior (draft)

Goal: a place for the behavior that annotations can't express, that works the same for
dynamic and generated models.

With generated model code, behavior lives in methods marked `@generated NOT`: derived getters,
operation bodies, setters with side effects. Generated item providers decide, for example,
which values to offer. A dynamic model has neither, so today it can't compute a derived value or
run an operation, and a reflective item provider offers every value a reference can reach.
Stages 1 to 5 give structure and presentation a code fallback wherever there's an annotation;
this stage does the same for behavior.

How applications customize labels, icons, context menus and the provisioning of new objects
is drafted in [customization.md](customization.md).

| | |
|---|---|
| | A `Behavior` registry per package, in code: behavior for a class, a feature or an operation, inherited by subclasses. Code wins where an annotation also says something, as for presentation |
| | Derived values: compute a derived feature with a function, installed as EMF's setting delegate, so `eGet` works on dynamic and generated models alike. `dependsOn` keeps notifying as before |
| | Operations: implement an `EOperation` with a function, installed as EMF's invocation delegate, so `eInvoke` works on dynamic models |
| | Operations as actions: an operation shown as an action on its class's objects in context menus, as the naked objects pattern does. Parameters are asked for with the initialization wizard's fields; the call is one undoable command |
| | Reactions: changes that follow a change, such as a date set when a status changes, made in the same undoable command as the change that caused them |
| | Initial values: computed values for new objects, such as today's date, a generated identifier or a value taken from the parent, before the wizard opens |
| | Conditional editing: whether a feature can be changed, decided per object, for the property sheet, table cells and wizards, for example a book that can't be edited while it is checked out |
| | Value choices: narrow the values offered for a reference or attribute per object, for drop-downs, the property sheet and `FeatureValuesDialog`, without a generated item provider |
| | The Librarian example uses each kind of behavior, and the README says where behavior goes: annotations, `Behavior`, or generated code |

Open questions:

- **Which behavior has an annotation form.** Simple cases, such as an initial value that is a
  constant or a feature that can't be changed once set, could be annotations. Anything that
  needs real logic stays in code. Where to draw that line is undecided.
- **Generated models.** Generated classes already hold behavior. Whether the generators should
  write `Behavior` registrations for them, or leave such models to their own code, is undecided.
- **Reactions and undo.** A reaction could run as part of the command that caused it, or after
  it as a command of its own that undo combines with it. The first is simpler; the second also
  covers changes made outside the editing domain.
- **The behavior old applications needed.** This list comes from what EMF's generated code
  allows. The applications built on the old frameworks may need kinds of behavior it misses.

## Decisions

- **The repository includes Bindery.** Vernacular's p2 repository ships Bindery, Cambium and
  Tessera in `org.vernacular.bindery.feature`, at the versions it is built and tested with, so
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

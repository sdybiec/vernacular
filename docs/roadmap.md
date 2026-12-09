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

## Stage 6: Release (in progress)

Goal: Vernacular 0.1.0, installable into an Eclipse IDE and usable as a target platform for
applications, published from CI.

With every item done, what remains is the release itself: tagging `v0.1.0` as
[releasing.md](releasing.md) describes.

| | |
|---|---|
| ✅ | Features: a runtime feature (validation, edit and application bundles with their UIs), a tools feature (the generators and their commands, for the Eclipse IDE), and source features. The example and the tests stay out of both |
| ✅ | A p2 repository (`releng/org.vernacular.repository`) with a category for each feature, built by `verify`. It holds only Vernacular's own features until the dependencies item is decided |
| ✅ | Dependencies: the repository includes Bindery, Cambium and Tessera in a feature that the runtime feature requires (`org.vernacular.bindery.feature`), and references the Eclipse 2025-09 release for EMF, the workbench and SLF4J |
| ✅ | An install test in CI: install both features from the built repository into a bare Eclipse platform |
| ✅ | Build a generated application against the repository as its target platform, in CI: `releng/application-check` builds the application the generator test produces with [vernacular.target](vernacular.target), exports it as a product and starts it |
| ✅ | Legal: `NOTICE.md` lists every bundle that is shipped or required, with its license; features carry the EPL-2.0 license and copyright; bundles and their source bundles include `about.html` |
| ✅ | API: mark internal packages `x-internal`, review the exported packages before they are frozen, and add an API baseline check against 0.1.0 for later releases. The review is in [api.md](api.md): runtime packages are API, generator packages are internal, and CI compares each build with the latest release |
| ✅ | Release workflow: a `v*` tag that matches the version in `pom.xml` builds, tests and install-checks the repository, and attaches it, zipped, to a GitHub Release. Moving to the next snapshot version afterwards is a manual step, described in [releasing.md](releasing.md) |
| ✅ | Documentation: installing from the repository, a target definition for application developers ([vernacular.target](vernacular.target)), and the release steps in [releasing.md](releasing.md) |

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

# Roadmap

Vernacular brings over the useful parts of three older frameworks (validation, editor
adapters and the application framework) in stages. Each stage ends with a green headless build
and tests for the behaviour it adds.

## Stage 1: Validation (done)

| Done | Item |
|---|---|
| ✅ | Tycho build on Eclipse 2025-09, Java 21 build and Java 17 runtime, CI |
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

## Stage 2: Editor adapters

GenModel extensions and generator for presentation providers: labels, overlay decorations,
context menus, deletion integrity rules, initialization wizards, and non-model intermediaries
(`Single`, `Partitioned`, `PartitionedWithinSingle` with fixed-size or classifier partitions).
Generated code will be tested with snapshot tests, and the partitioned-list runtime brought
over from EDocument.

## Stage 3: Application framework

The generated single-model RCP application: shared editing domain, perspective, tabbed
navigator per bounded context, table editors, persistence.

## Decisions

- **Templates stay in JET.** Generators plug into EMF's `Generator` as their own project type,
  so they get EMF's import handling, formatting and JMerge for free, and run from the same
  places EMF's do. The JET builder isn't needed: a test compiles each template inside OSGi and
  fails if the committed Java class is out of date (`-Dvernacular.updateTemplates=true`
  rewrites it). Snapshot tests keep generated output reviewable.

## Open questions

- Whether to publish a p2 update site from CI, and where.
- Problems view: grouping by rule or by element.

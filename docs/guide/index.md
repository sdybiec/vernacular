# User guide

*Vernacular: Overview and User Guide* explains what Vernacular provides, walks through
Librarian, and shows where each part of an application is defined. These pages carry its overview,
its tour of Librarian and its comparison of the desktop and the browser, with its illustrations. For
everything else, the guide's sections link to the matching pages of this site, which are kept up to
date with the code.

## Download

The guide is also available as a document to print or read offline:

- [Vernacular_Overview_and_User_Guide.pdf](files/Vernacular_Overview_and_User_Guide.pdf) (PDF, 2.9 MB)
- [Vernacular_Overview_and_User_Guide.docx](files/Vernacular_Overview_and_User_Guide.docx) (Word, 3.8 MB)

!!! note "Written against commit 1955968"
    The downloadable guide describes Vernacular as of commit
    [`1955968`](https://github.com/sdybiec/vernacular/tree/195596881266456a46ac539267c3b10cdc01e0fc).
    [What has changed since](#what-has-changed-since-the-guide) lists where it no longer matches,
    and the pages on this site describe the current code.

## What Vernacular provides

Vernacular builds an application from an EMF domain model instead of hand-written screens. A team
models the domain in Ecore, describes how it should appear and behave, and Vernacular provides the
navigator, tables, forms, validation, commands with undo, documents and storage. Specialized views,
integrations and business logic still need application code, but the infrastructure each
application would otherwise repeat comes from Vernacular.

![Develop the domain. Reuse the infrastructure.](images/01_traditional_vs_model_driven.svg)

*Figure 1. A conventional application repeats infrastructure work in each layer; a Vernacular
application spends its effort on the domain model, its presentation and its behavior.*

Each concern has its place:

- **Ecore** defines classes, types, containment and associations, and domain facts such as what
  happens to references when an object is deleted.
- **The Vernacular model file** (`.vernacular`) defines how those objects appear and are worked
  with: names, labels, navigator tabs, grouping, columns, wizards, actions, preferences and diagrams.
- **Behavior** computes derived values and implements operations, reactions, initial values and
  value choices.
- **Application code** chooses storage, adds save checks, importers and exporters, and anything
  specialized.

[Where each customization goes](../developers/customizations.md) has the details.

## The ecosystem

Vernacular is one of several projects that work together:

- **[Bindery](https://github.com/sdybiec/Bindery)** is the document and storage layer: files, and the
  CDO, Vellum and EMFStore servers, in Java, and files and Vellum in the browser.
- **[Cambium](https://github.com/sdybiec/Cambium)** upgrades data saved with an older version of a model.
- **[Tessera](https://github.com/sdybiec/Tessera)** supports Bindery's XMI documents and partitioned models.
- **[Vellum](https://github.com/sdybiec/Vellum)** is the server and client for working offline.
- **[Sapwood](https://github.com/sdybiec/Sapwood)** is the EMF-style model runtime in TypeScript that
  browser Vernacular runs on.
- **[ModelForge](https://github.com/sdybiec/ModelForge)** runs EMF and Vernacular's generators from Maven,
  without Eclipse.

![The Human Factor framework ecosystem](images/05_human_factor_ecosystem.svg)

*Figure 2. The projects' roles: the desktop and the browser share the model and its presentation,
with a separate runtime on each.*

## Reading the guide

| Guide section | On this site |
|---|---|
| 01 What Vernacular provides | This page |
| 02 Install and build | [Installing](../operators/installing.md), [Building](../contributing/building.md), [Working in Eclipse](../contributing/eclipse.md) |
| 03 Librarian: a first application | [A tour of Librarian](tour.md), [Example: Librarian](../developers/librarian.md) |
| 04 Everyday navigation and editing | [A tour of Librarian](tour.md) |
| 05 Model validation and problem resolution | [Validation](../developers/validation.md) |
| 06 Configure the domain and its presentation | [Where each customization goes](../developers/customizations.md) |
| 07 The .vernacular file | [Model files](../developers/presentation/model-files.md), [Designing in Eclipse](../developers/presentation/workbench.md), [Labels](../developers/presentation/labels.md) |
| 08 Implement model behavior | [Behavior](../developers/presentation/behavior.md) |
| 09 Shape safe, meaningful interactions | [Changing and deleting](../developers/presentation/editing.md), [New objects](../developers/presentation/new-objects.md), [Context menus](../developers/presentation/actions.md) |
| 10 Documents, versions and transactions | [Documents](../developers/application/documents.md), [Model versions](../developers/application/model-versions.md), [Transactions](../developers/application/transactions.md) |
| 11 Storage and online collaboration | [Two librarians, one library](together.md), [Shared models](../developers/application/shared-models.md), [CDO servers](../operators/cdo.md) |
| 12 Work offline and synchronize | [Working offline](../developers/application/offline.md), [Vellum servers](../operators/vellum.md) |
| 13 Extend workbench views and diagrams | [Navigator and views](../developers/application/navigator.md), [Tables](../developers/presentation/tables.md), [Diagrams](../developers/presentation/diagrams.md) |
| 14 Generate your own application | [Generating](../developers/application/generating.md), [Get started](../developers/get-started.md) |
| 15 Build and use Vernacular in the browser | [In the browser](../developers/application/browser.md), [Browser applications](../operators/browser.md) |
| 16 Desktop and browser capability matrix | [Desktop and browser](platforms.md) |
| 17 Troubleshooting and development practice | [Troubleshooting](../operators/troubleshooting.md), [Building](../contributing/building.md) |
| 18 Repository map and maintenance notes | [Contributing](../contributing/index.md), [API](../api.md), [Releasing](../releasing.md) |

## What has changed since the guide

The downloadable guide was written against commit `1955968`. Since then:

- **Diagrams in the browser can be edited.** The guide's sections 16 and 17 say palette creation,
  connecting, reconnecting, direct editing and the diagram's context menus are still to come in the
  browser. They arrived with the rest of [stage 26](../roadmap.md): a browser diagram is edited as on
  the desktop, each change one command for Undo and Redo.
- **The build steps changed.** Section 02 checks out Bindery at `522a70e` and runs
  `releng/tessera.sh`. Bindery's pin is now `BINDERY_REF` in `.github/workflows/build.yml`, and
  Tessera comes from Maven Central, so there is no Tessera step; follow
  [Building](../contributing/building.md).
- **Working in Eclipse is set up for you.** Section 02 copies `docs/vernacular.target` to set the
  target platform, and section 03 asks you to make a launch configuration. The repository now has an
  Eclipse Installer setup, an IDE target with Bindery in it, project files for every project and a
  checked-in `Librarian.launch`; see [Working in Eclipse](../contributing/eclipse.md).
  `docs/vernacular.target` remains the target for building an application against a release.
- **The browser uses Sapwood 0.5.2**, not 0.4.0 as section 15 says.
- **The browser works offline on a Vellum server.** The guide says the browser has no shared or
  offline models; it now has Checkout, Commit, Update, Sync, conflicts and history on a
  [Vellum server](../operators/vellum.md#browser-applications). It still has no CDO or EMFStore.
- **The browser caught up in other ways.** It has tree-tables, pastes between documents and tabs, and checks
  [business keys](../developers/validation.md#business-keys). [Desktop and browser](platforms.md) is current.

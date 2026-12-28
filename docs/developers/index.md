# Developers

Start with [Get started](get-started.md), which takes a model to a running application, and
[Librarian](librarian.md), the example that uses most of what's here, or with
[Athenaeum](athenaeum.md), which follows the design of a larger one.

## How Vernacular fits together

- **The model** is an EMF model, an `.ecore` file, generated or not. Facts about the model itself, which
  any application would want, go in its annotations: validation rules, what happens when an object is
  deleted, what a derived value depends on.
- **The Vernacular model file** (`.vernacular`) says how one application presents the model: labels,
  names, icons, the navigator's tabs, tables, wizard pages, diagrams, actions and preferences.
- **`Behavior`** holds the model logic a condition can't express, written once in Java (and once in
  TypeScript for the browser).
- **Code** on the document and the workbench does the rest: saving, finding, importing and exporting.
- **Bindery** stores the document: XMI files, or models on CDO, Vellum and EMFStore servers.

[Where each customization goes](customizations.md) says which belongs where.

## Guides

- [Validation](validation.md): rules, quick fixes and rules in the model.
- **Presentation**: [overview](presentation/index.md), [model files](presentation/model-files.md),
  [designing in Eclipse](presentation/workbench.md),
  [names](presentation/names.md), [labels and tooltips](presentation/labels.md),
  [icons and decorators](presentation/icons.md), [grouping](presentation/grouping.md),
  [behavior](presentation/behavior.md), [changing and deleting](presentation/editing.md),
  [new objects](presentation/new-objects.md), [context menus](presentation/actions.md),
  [tables](presentation/tables.md), [diagrams](presentation/diagrams.md) and
  [properties](presentation/properties.md).
- **The application**: [documents](application/documents.md), [finding](application/finding.md),
  [importing and exporting](application/import-export.md), [preferences](application/preferences.md),
  [transactions](application/transactions.md), [model versions](application/model-versions.md),
  [the navigator and views](application/navigator.md), [the workbench](application/workbench.md),
  [generating](application/generating.md), [shared models](application/shared-models.md),
  [working offline](application/offline.md) and [the browser](application/browser.md).

## Reference

- [Where each customization goes](customizations.md)
- [API](../api.md): which packages are API, and how their versions rise
- [Design](../customization.md): the design note behind each feature

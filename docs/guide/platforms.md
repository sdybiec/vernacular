# Desktop and browser

Vernacular runs on the desktop, as an Eclipse RCP application on Java and EMF, and in the browser, as
web components on TypeScript and Sapwood. Both read the same `.ecore` and `.vernacular` files, so an
application's model, labels, navigator tabs, columns, forms, rules and diagrams are declared once.
Code isn't shared: behavior is written once in Java and once in TypeScript, through APIs with the
same names.

![One model, two platforms](images/10_desktop_browser_comparison.svg)

*Figure 1. Librarian on the desktop (a mockup, left) and in the browser (a screenshot, right), from the
same definitions, showing the same book. The figure predates editing in browser diagrams; the table
below is current.*

| Capability | Desktop (Java, Eclipse RCP) | Browser (TypeScript) |
|---|---|---|
| Model file, labels, names, icons, decorators, dependencies | Yes, for generated or dynamic EMF models | Yes, from the same files, on Sapwood |
| Validation and problems | Yes, as EMF diagnostics, with quick fixes | Yes: structural checks and declared or coded rules, with a problems list and quick fixes |
| Business keys | Yes: in Problems, forms and wizards, and when changes merge | Yes, the same |
| Navigator and object actions | Yes, with groups, filters and editing policies | Yes, with context menus, operations and safe deletion |
| Behavior and new-object wizards | Yes, with setting delegates, initializers and layouts | Yes; install Behavior before reading or creating objects |
| Forms and properties | A form, a property sheet and the full set of value editors | A form, with editors for single values and a values dialog for several |
| Tables | Editable cells, path and computed columns, tree tables and an optional grid | Editable cells, path and computed columns, and tree tables from the View menu |
| Several values and drag and drop | Yes, with a values dialog and editing policies | Yes, with a values dialog, drag and drop in the navigator, Cut, Copy and Paste, also between documents and browser tabs, and editing policies |
| Find, import and export, preferences | Yes; Find on a shared CDO model runs on the server | Yes, with files the user picks and preferences in local storage |
| Diagrams | Shown and edited, with the optional GEF Classic feature | Shown and edited: palette, lines, renaming, delete, context menus, positions and Arrange All |
| Documents on the user's machine | Bindery's file engines | Bindery's web package, in the browser's private file system or files the user picks |
| Shared models | Optional CDO feature: locks, conflicts, history and branches | No |
| Working offline | Optional Vellum, CDO offline and EMFStore features, with the history of each Vellum and EMFStore model, and branches on Vellum | On a Vellum server, with the history and branches of each model |
| Transactions | Optional EMF Transaction feature | No |

A check runs Librarian's model and model file through both the Java and the TypeScript cores and
compares their labels, problems, business keys, navigator tabs, columns, tree-tables, behavior, searches, import and export,
diagrams and deletion plans, so the two don't drift.
[In the browser](../developers/application/browser.md) explains how to build a browser application.

# Vellum servers

Applications with `com.humanfactor.emf.vernacular.vellum.feature` work on local copies of models kept on a
Vellum server, through Bindery's Vellum engine, and exchange changes with Commit, Update and Sync. Vellum
is the server of [EMFStore-NG](https://github.com/sdybiec/EMFStore-NG); install and run it with that
project's documentation. This page lists what Vernacular applications need from it.

## Projects

- A document's URI is `vellum://<server>[:<port>]/<project>/<model>`, on port 8080 unless it names
  another. A document is a whole project holding one model, and the model segment is the project's ID,
  as in `vellum://models.example.com/orders/orders`.
- Opening a model checks it out into a local copy, or resumes the copy already there; saving keeps
  changes in the copy, with or without the server. New shares the new model as a project.
- The server records each project's metamodel, the model's namespace URI, and refuses a commit from any
  other (EDOC-401). Opening a project whose metamodel the application doesn't have fails with EDOC-201.
- While connected, an application watches each open project on the server's version-event stream, and
  tells the user when the server has a newer version ("out of date").

## Upgrading projects

Vellum upgrades a project on the server, not on clients: a client can't commit an upgraded model,
because the server refuses its metamodel. When the model changes:

1. The server's embedder registers a Cambium migration for each version step on the launched node.
2. You run Vellum's `migrate <project> <branch> <migration>` admin command for each project. It
   re-baselines the project at the new version and records the new metamodel.

Clients at the new version then open and commit it as usual, and clients still at the old one are
refused. Until a project is migrated, a newer client asks (EDOC-202), then shows it upgraded and
read-only, keeping no local copy; Save As... to a new project on the same server stores the upgraded
copy there.

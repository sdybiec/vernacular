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
refused. Opening the model replaces a local copy from before the upgrade, and carries its uncommitted changes to
the new version, still uncommitted. If they can't be carried, the application says why (EDOC-206) and offers the
old copy read-only, so that Save As... can keep them. A model that was open during the upgrade has to be opened
again (EDOC-301). Until a project is migrated, a newer client asks (EDOC-202), then shows it upgraded and
read-only, keeping no local copy; Save As... to a new project on the same server stores the upgraded
copy there.

While a project is closed for maintenance, Commit and Sync fail with EDOC-604 and your reason, and the changes
stay in the local copy.

## Who may use a project

A project belongs to the user who shares it. In a desktop application its administrators decide, with
File > Access..., who may read it (Reader), also commit (Writer), or also delete it and change access
(Administrator). The last administrator stays (EDOC-504). Vellum accepts any user name, so a misspelled one gets
a role nobody can use.

## Browser applications

Browser applications built with `VellumServers` (from `@humanfactor/vernacular-web/vellum`) work on the same
projects as desktop applications: each user's local copy is kept in their browser's IndexedDB for the page's
origin, and Vellum's merge engine runs in a web worker in the page.

- **Allow the page's origin.** The browser refuses the server's answers unless the server names the page's
  origin, such as `https://librarian.example.com`, in `VELLUM_ALLOWED_ORIGINS` (a comma-separated list).
- **Version events.** With `VELLUM_EVENTS_ENABLED=true`, an open document shows "(out of date)" when another
  user commits; without them it learns of newer versions only at Update or Sync.
- **HTTPS.** Serve the page and the server over HTTPS, or both from `localhost`: a page served over HTTPS can't
  reach a server over plain HTTP.
- **Sign-in.** Users sign in with the server's own users, once per page and server.
- **Access.** Users other than the one who shared a project need a role on it. The browser has no dialog for
  that yet: an administrator gives it in a desktop application, or through Vellum's access API
  (`PUT /projects/{id}/acl/{user}`).
- **Serving the application.** Besides its page and scripts, serve the worker script and the three engine
  bundles the build puts beside the page (Librarian's are `vellum-worker.js` and `engine/`), and Bindery's
  icons (`icons/`). The engine bundles are loaded only once a document on a server is opened.

### Librarian on a Vellum server

Librarian in the browser stays file-based unless it is given a server, so the documentation site's demo
needs none. Open it once with the server's address, such as
`https://librarian.example.com/?vellum=https://vellum.example.com:8080` (an address without a scheme is
reached over HTTPS), and it keeps the address as its "Vellum server" preference for later visits; Edit >
Preferences changes or clears it, from the next visit. With a server, File offers Checkout… and, for a
library in the browser, Save On Server…, which shares a copy as a new project, and then Commit…, Update,
Sync… and Resolve Conflicts…. When two people add a book with the same ISBN, the second is asked which to keep, or to
combine them. A library on the server also has a History tab (File > History): its commits
with their users and comments, past versions opened read-only, and Compare with Now. File also offers
Switch Branch…, New Branch… and Merge Branch… for it.

### Branches

There is nothing to set up. Anyone who may commit to a project can make branches of it, and applications offer New, Switch and
Merge Branch in their File menus, on the desktop and in the browser. An upgrade changes one branch at a time: run `migrate` for each. Until a
branch is migrated, an application at the new version says why it can't switch to it (EDOC-202), and branches at
different versions can't be merged (EDOC-301).

### History

- **Nothing to set up.** The server keeps every version of a project, and anyone who can read the project can
  see its history, in the browser and on the desktop.
- **Commit times.** A desktop application records the time of each commit. The browser client leaves it to the
  server, and servers up to Vellum 1.3.0 don't record one, so commits made in a browser show no time there.

Vernacular's own CI starts Vellum's server from Maven Central for its browser tests, as
`web/test/server/server.test.ts` shows:

```bash
VELLUM_REPOSITORY_PORT=8080 \
VELLUM_DB_URL=jdbc:h2:file:/var/lib/vellum/vellum \
VELLUM_USERS=ana:secret,bob:secret \
VELLUM_EVENTS_ENABLED=true \
VELLUM_ALLOWED_ORIGINS=https://librarian.example.com \
java -cp "$CLASSPATH" com.humanfactor.emf.repository.launch.ServerLauncher
```

`$CLASSPATH` is `com.humanfactor.emf:repository-server` and a JDBC driver, such as H2's, with their
dependencies (`mvn dependency:build-classpath` on a pom naming them, as `web/test/server/pom.xml` does).

# CDO servers

Applications with `com.humanfactor.emf.vernacular.cdo.feature` open shared models from a
[CDO](https://eclipse.dev/cdo/) server through Bindery's CDO engine: several users edit the same model,
and each sees the others' commits as they arrive. Set up and run the server with CDO's own documentation;
this page lists what Vernacular applications need from it.

## Connecting

- Clients use CDO 4.28, from the Eclipse 2025-09 release, over Net4j's TCP transport, on CDO's port
  **2036** unless the document's URI names another. An application can connect another way, such as over
  SSL, when its developers give Bindery a connector.
- A document's URI is `cdo://<server>[:<port>]/<repository>/<path>`: the server, then the repository
  name and the resource's path in the repository.
- A server that can't be reached fails with EDOC-601; a connection lost while a document is open with
  EDOC-602, and the user's uncommitted changes stay open. The application connects again by itself.

- Opening a model loads all of it, so the client needs memory for the whole model. A library of 33,900
  objects sends about 5 MB.

## Repository setup

What the repository keeps decides what users can do:

| Users want | The repository must |
|---|---|
| To edit a shared model together, with locks | Nothing more |
| History: past commits, Compare with Now, commit comments | Keep audits (`supportingAudits`) |
| Branches: Switch, New and Merge Branch | Keep audits and branches (`supportingBranches`) |
| To work offline against it (`cdo.offline.feature`) | Make object IDs on the client (`idGenerationLocation` `CLIENT`, so IDs are UUIDs) and keep audits and branches |

Checking a model out for offline work from any other repository fails with EDOC-109 and changes
nothing. Online editing works with either setup. Offline work uses the repository's `MAIN` branch only.

## Local copies

An application working offline keeps one local copy per server and repository, in a small CDO
repository of its own on the user's machine, stored by CDO's DB store in H2. By default it's in the
application's data area; its developers can choose another folder. Every offline document of one
repository shares that copy, so a Commit sends the saved changes of all of them as one commit.

## Upgrades

CDO keeps each object under the model version it was committed with. When a user opens a model stored
under an older version, the application asks first (EDOC-202), then upgrades it in the user's
transaction, and the user's Commit stores the upgrade. The upgraded objects get new IDs, so references
into them from other documents need fixing (EDOC-303). See [Upgrading models](upgrading.md).

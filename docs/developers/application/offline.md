# Working offline

`com.humanfactor.emf.vernacular.vellum` opens models on a Vellum server through Bindery's Vellum engine, over
[EMFStore-NG](https://github.com/sdybiec/EMFStore-NG). The document is a local copy of the model
(`vellum://<server>/<project>/<model>`): Open checks it out, or resumes the copy already there,
and Save keeps changes in the copy, with or without the server. Add the optional
`com.humanfactor.emf.vernacular.vellum.feature` feature, which installs Bindery's Vellum engine, EMFStore-NG's
client bundles and the Vellum binding, and brings SLF4J from the Eclipse release. Models on a
CDO server can be worked on offline too (below). `OfflineModels`, in `com.humanfactor.emf.vernacular.app`,
reaches the server for either:

- `commit(document)` saves the local copy, once the save participants agree, and sends its
  changes. A copy behind the server fails with EDOC-703; Sync brings it up to date first.
- `update(document)` brings the server's newer versions in as one change batch, as another user's
  commit to a model shared online arrives: what depends on the changes refreshes once, reactions
  don't run, there's no undo entry, and the document's listeners hear `changedByOthers`.
- `sync(document)` saves, updates and commits.
- An Update or Sync that conflicts with changes not yet committed changes nothing and fails with
  EDOC-702. The document's conflicts then list each element, with my value and theirs, and
  listeners hear `conflictsChanged`; `resolve(document, choices)` merges the newer versions in,
  keeping theirs or mine for each element, as one change batch. My kept changes stay to commit.
- Objects that share a [business key](../validation.md#business-keys), when its policy is `conflict` or `reject`, stop a Commit
  with EDOC-708, and an Update or Sync with EDOC-702 once their changes are in. The document's `getKeyConflicts()` lists
  them, and `document.resolveKeys(choices)` keeps all of them, mine or theirs, or combines them, as one
  command that Undo takes back. To combine objects that differ, call `document.resolveKeys(choices, values)`, which says whose value
  to take for each of `document.getKeyDifferences(duplicate)`.
- `getAccess(document)` returns each user's role on the model, and `grant(document, user, role)` and
  `revoke(document, user)` change it, on Vellum and EMFStore (`hasAccess(document)`). Only the
  model's administrators may; the server refuses anyone else with EDOC-502.
- `share(document)` and `checkout(document, uri)` serve applications that turn off sharing on
  New or checking out on Open (`VellumDocumentEngine.OPTION_SHARE_ON_NEW` and
  `OPTION_CHECKOUT_ON_OPEN`).
- While connected, a document watches the server. When the server has a newer version, listeners
  hear `serverChanged` and `isOutOfDate(document)` is true; the model doesn't change until the
  user updates or syncs.

Each returns a diagnostic: OK, or Bindery's error. `isCommitNeeded(document)` says whether the
copy has changes the server hasn't received.

`OfflineActions`, in `com.humanfactor.emf.vernacular.app.ui`, puts them in a workbench application. Install it
once, when the application creates its workbench advisor:

```java
protected ModelWorkbenchAdvisor createAdvisor() {
	ModelWorkbenchAdvisor advisor = new ModelWorkbenchAdvisor(document, "Librarian", PERSPECTIVE, List.of("library"));
	OfflineActions.install(advisor);
	return advisor;
}
```

- **Commit, Update and Sync** follow Save As... in the File menu and Save in the toolbar, with
  Bindery's Vellum icons when its Vellum UI is installed, then **Resolve Conflicts...**. Each is enabled from the local copy's
  state: Commit while it has changes the server hasn't received, none of them while objects are
  in conflict. Update saves unsaved changes first, as Commit and Sync do. A Commit behind the
  server (EDOC-703) says so; Sync brings their versions in and commits. While another user is syncing,
  Sync waits its turn, and after half a second a dialog says so and offers Cancel, which leaves your
  changes to be committed. `OfflineModels.sync(document, monitor)` asks a monitor of your own.
- **File > Open from Server...** follows Open... and asks with Bindery's location dialog for a
  model on a server of any installed offline engine, which it checks out. `getShareAction()` and `getCheckoutAction()`
  are in no menu, for applications that turn off sharing on New or checking out on Open.
- **File > History** opens the [History view](shared-models.md), with past versions and Compare with Now, on Vellum and
  EMFStore. It lists the versions up to the one the local copy is based on, so newer ones appear after Update, and a
  model has none until it is shared. Follow the Selection starts off for a local copy, since Vellum's engine asks the server once
  for each version to learn which of them changed one object. Bindery's offline mode of the CDO engine keeps no history.
- **Commit comments.** When the document's interaction asks for them (`Interaction.commitComment(true)`), Commit
  and Sync ask for one with `Interaction.askCommitComment`. Cancelling leaves the changes unsaved and uncommitted, and Sync
  doesn't ask when there is nothing to commit. In code, use `OfflineModels.commit(document, comment)` and
  `OfflineModels.sync(document, comment, monitor)`. `DocumentListener.committed` hears of each commit.
- **File > Access...** lists who may use the model and lets its administrators give, change and take
  away the roles Reader, Writer and Administrator. Each change goes to the server at once, and a
  refusal is shown in the dialog; anyone else gets the server's refusal instead of the dialog. It asks before
  an administrator loses that role, since it may be the user's own. The item is there when an installed
  engine keeps roles, as Vellum's and EMFStore's do and CDO's doesn't. Replace the dialog with
  `Interaction.showAccess`.
- **Out of date.** While the server has a newer version than the local copy, the model's top
  objects show Bindery's Out of date overlay in the top right, and the window title and status
  line say "out of date", until Update or Sync brings it in. Other front ends can add notes of
  their own with `ModelWorkbenchAdvisor.addTitleNote`.
- **Overlays.** Objects saved and not yet committed show New or Changed, and objects an Update or
  Sync left in conflict show Conflict, as for shared models.
- **Conflicts.** An Update or Sync that conflicts asks once with the conflict dialog shared
  models use, without Roll Back, which offline copies don't have: keep mine or theirs for each
  object, then commit; Cancel leaves the conflicts for Resolve Conflicts.... Replace the dialog
  with `setConflictResolver`.
- **Duplicate keys.** After that, or when a Commit is refused for them, a second dialog lists each key that several objects
  share, the list they are in and what differs between them. The user keeps all of them, mine or theirs, combines them, or
  cancels and gives one another key. Nothing is chosen to begin with. `ConflictResolver.resolveKeys` replaces this dialog.
- **Combining duplicates.** Combine makes one object: theirs, or the first if all are mine. It gets what only the others have, their
  lists are joined, and references to the others then point to it. Below the duplicate, the dialog lists the values that differ. The
  user takes mine or theirs for each, and Resolve waits until all are chosen. A value that can't be changed is listed too, since the
  others' is lost. Combining can bring together two objects inside those combined that share a key; the dialog asks about those next.
  Lists that only refer to their objects don't offer Combine. A resolver of your own gets the values from
  `KeyConflictChoices.getValues` and answers with `take`.

<a id="branches"></a>
**Branches.** A model on a Vellum server has branches, beginning with `trunk`, and `document.getBranches()`,
`switchBranch`, `createBranch` and `mergeBranch` work on them as on [CDO's](shared-models.md). `OfflineActions` adds
the same **Switch Branch...**, **New Branch...** and **Merge Branch...** to the File menu, since the engine's binding says that its
models have branches (`OfflineEngine.hasBranches`). They differ from CDO's in three ways:

- *Each branch has a local copy of its own*, with its own uncommitted changes. Switch and New Branch therefore don't need the
  changes committed: they save the model and leave its changes on the branch they were made on, and the question says so. A
  branch the model has been on opens without the server.
- *Other objects show the other branch.* Listeners hear `opened`, then `branchChanged`. Views show the new objects, and editors on
  the old ones close, as when another model opens. Save As... to another project does the same.
- *A merge works as an Update does.* On conflicts nothing is merged until the user resolves them, in the same dialogs, also for objects
  that share a key. A merge can't be rolled back. It is to be committed even if it changed nothing, so that the
  next one brings only what is newer. Until then, merging another branch fails with EDOC-709.

**Offline against a CDO server.** Add the optional `com.humanfactor.emf.vernacular.cdo.offline.feature` beside
`com.humanfactor.emf.vernacular.cdo.feature`. It installs Bindery's offline mode of the CDO engine, which keeps
the local copy in a small CDO repository of its own on the user's machine (CDO's workspaces,
with CDO's DB store and H2). Open from Server... then checks a `cdo://` model out into a local
copy, and the same Commit, Update, Sync, out-of-date note, overlays and conflict dialog apply.
The server's repository must make IDs on the client and keep history and branches; Bindery
refuses to check out any other. A CDO model opened online stays online, with the shared-model
actions above, and those actions leave a local copy alone. Reopening a recent CDO model opens it
online; Open from Server... resumes the local copy.

**Offline against an EMFStore server.** Add the optional
`com.humanfactor.emf.vernacular.emfstore.feature`. It installs Bindery's EMFStore engine, which keeps
documents as projects on [EMFStore 2.13](../../operators/emfstore.md) servers (`emfstore://<host>[:<port>]/<projectId>/<name>`), its
Cambium migrator, with which EMFStore's client upgrades local copies when the application's model is newer, and
`com.humanfactor.emf.vernacular.emfstore`, the binding. EMFStore's client installs from the
site of the EMFStore fork Bindery uses, which Vernacular's repository references. EMFStore trusts a server only through its
certificate, so the application adds each one with `EmfStoreDocumentEngine.addServer(host, port,
certificate)` before File > Open from Server... can offer it. New makes a project from
`emfstore://<host>[:<port>]/new/<name>`, and the document's address then has the project's ID and its own name. The same
Commit, Update, Sync, Share, out-of-date note, overlays and conflict dialog apply. Bindery has no
EMFStore icon for Share, so it shows Vellum's when Bindery's Vellum UI is installed, and text
otherwise. An EMFStore document's resource set is EMFStore's whole client workspace, so
validation covers only the project's root element and what it contains.

Each offline engine has a binding, an `OfflineEngine` contributed to the
`com.humanfactor.emf.vernacular.app.offlineEngines` extension point (or registered with
`OfflineModels.register` outside OSGi), which says whether a document is a local copy and passes
Commit, Update and Sync to Bindery. `getAccessNote()` gives the access dialog what its users should know. `com.humanfactor.emf.vernacular.vellum`, `com.humanfactor.emf.vernacular.cdo.ui`
and `com.humanfactor.emf.vernacular.emfstore` contribute the three; another engine adds its own.

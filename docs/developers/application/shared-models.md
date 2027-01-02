# Shared models

![Choose a persistence and collaboration mode](../../guide/images/09_persistence_collaboration_modes.svg)

*A local file, a shared model on a CDO server, and local copies kept offline with Vellum, CDO or
EMFStore ([Working offline](offline.md)). Dashed arrows are exchanges the user starts, not a
connection that stays open.*

A document that Bindery's CDO engine opens from a server is shared: other users commit to the same
model while it's open. Add the optional `com.humanfactor.emf.vernacular.cdo.feature` feature, which installs
Bindery's CDO engine and brings CDO and Net4j from the Eclipse release; `ModelDocument` needs
nothing more:

- **Other users' commits** arrive as one change batch each, as a local command does: each label,
  derived value and decoration they affect updates once. Reactions don't run for them, since the
  committing user's application already ran them, and they put nothing on the command stack or
  mark the document dirty. In a workbench application they come in on the display thread, between
  the window's own work, so no view reads a list while it changes, and
  `DocumentListener.changedByOthers` follows each. Elsewhere, pass `setSharedEventExecutor` an
  `EDocumentChangeThread`, such as Bindery's `EDocumentDisplayThread`, before opening a model. Don't
  let that thread wait for another that saves or switches branches, unless it runs its event loop.
- **Loading.** Opening loads the whole model into memory, whatever its size, since Vernacular follows
  every object to keep labels and derived values up to date. Bindery fetches it in a few requests, so
  distance to the server matters little: a library of 33,900 objects opens in 2 to 3 seconds, also when
  each request takes 20 ms ([Keeping an application fast](speed.md)).
- **Feature maps** can't be stored in CDO. New, Save and Save As... refuse a model with one
  before anything is sent, with an error that names it (EDOC-408). Use one ordinary list of a common
  supertype instead, which keeps one order too: `Work`, for a list of books and recordings.
- **Conflicts.** While any object is in conflict, Undo and Redo are off and
  `DocumentListener.conflictsChanged` says so; resolving the conflicts through Bindery's
  `getConflicts()` turns them back on.
- **Deleted by another user.** An editor showing an object another user deleted closes, and the
  Form view and views that follow the selection drop it.
- **Editing domains.** Shared documents use the standard domains; `TransactionalDomains` refuses
  them, since EMF Transaction can't follow changes made on CDO's thread.
- **History.** When the repository keeps history (CDO audits), `getHistory()` lists the model's
  commits with their time, user and comment, or one object's. `save(comment)` records a comment
  with the commit. `newDocument()` makes a document set up as this one, and `openPast(document,
  commit)` opens the model in it as that commit left it, read-only; `getCounterpart` finds an
  object's counterpart in the other document.
- **Branches.** When the repository keeps branches, `getBranches()` gives Bindery's branches and
  `getBranch()` the one the model is on. `switchBranch(branch)` moves the model to another branch,
  refused while there are uncommitted changes; `createBranch(name, commit)` creates one under the
  current branch, now or from a past commit, refusing a name already taken (EDOC-107); and
  `mergeBranch(branch)` brings another branch's changes in, uncommitted, to commit or roll back,
  with what conflicts marked as conflicts. Listeners hear `branchChanged`, and the switch or merge
  refreshes views as other users' commits do. Vellum's models have branches too, and
  [keep a local copy of each](offline.md#branches).

## A server to develop with

`com.humanfactor.emf.vernacular.cdo.server.feature` is a CDO server that starts with one command. Install it into the
Eclipse IDE, or any other Eclipse, and run:

```sh
eclipse -nosplash -application com.humanfactor.emf.vernacular.cdo.server.application -folder my-server
```

It says where it runs, and goes on until Ctrl+C:

```text
The CDO server is running at cdo://localhost:2036/repo
```

Enter it once in the application, with **File > Add Repository...**, then **Save on Server...** puts a model there and **Open
Shared...** opens it. The repository has
history, branches, IDs made on the client, queries and the check for duplicate keys, so everything on this page and
[offline work](offline.md) can be tried.

| Argument | Default |
|---|---|
| `-folder`, where the server keeps its database. It goes on with what is there; delete the folder to start again | `cdo-server`, in the current folder |
| `-port`, or 0 for any that is free | 2036 |
| `-repository`, the repository's name | `repo` |

With Vernacular's projects in the workspace, the launch configuration **CDO Development Server** does the same, and an
application [generated with `cdo`](generating.md#models-on-a-cdo-server) has one of its own.

**In tests**, `DevelopmentServer.startInMemory()` starts one on a free port, with an empty repository that goes when it
is closed:

```java
try (DevelopmentServer server = DevelopmentServer.startInMemory()) {
    document.saveAs(server.getDocumentURI("branch.library"));
}
```

It is for development only: just this computer can reach it, and it asks for no sign-in. For a team's server, see
[CDO servers](../../operators/cdo.md#a-cdo-serverxml-with-everything).

## In a workbench application

An application [generated with `cdo`](generating.md#models-on-a-cdo-server) has all of this already.
[Two librarians, one library](../../guide/together.md) shows it from the users' side.

`com.humanfactor.emf.vernacular.cdo.ui`, in the same feature as Bindery's engine, shows them in a workbench application. Install it
when the application creates its advisor:

```java
protected ModelWorkbenchAdvisor createAdvisor() {
    ModelWorkbenchAdvisor advisor = new ModelWorkbenchAdvisor(document, "Librarian", PERSPECTIVE, List.of("library"));
    SharedModels.install(advisor);
    return advisor;
}
```

- **Overlays.** New and changed objects show Bindery's New and Changed overlays in the top left,
  objects in conflict its Conflict overlay in the top right, and locked objects its lock overlays in
  the bottom right, through the decorator layer, so they share corners with the application's
  decorators and validation's overlay. They update after each command, Commit, Rollback, other
  users' commits and lock changes. Move one with `SharedStateAdapterFactory.setOverlay`.
- **Commit and Rollback** follow Save As... in the File menu and Save in the toolbar. Commit is
  Save; Rollback asks first, through `Interaction.confirmRollback`.
- **File > Open Shared...** follows Open... and asks with Bindery's location dialog
  (`Interaction.chooseShared`).
- **File > Add Repository...** asks for a repository's address (`Interaction.askAddress`), and keeps it in the workspace's
  preferences if a server answers there. The location dialogs offer it from then on, those of [offline work](offline.md) too. Open
  Shared... and Save on Server... ask for one by themselves while there is none. A product can offer repositories from the
  start, in its `plugin_customization.ini`, with spaces between them:
  `com.humanfactor.emf.vernacular.cdo.ui/repositories=cdo://models.example.com/library`.
- **File > Save on Server...** stores the open model in a repository (`Interaction.chooseToShare`) and goes on with it there, with an
  undo history of its own; the file stays as it was last saved. **Save As...** does the reverse, from a server to a file. In
  code, both are `ModelDocument.saveAs` with the other engine's URI.
- **A lost connection** shows a bar above the navigator, tables, forms and diagrams of the model, after
  two seconds and until it is back. Users can go on editing. Bindery connects again by itself, and
  **Connect Now** in the bar tries at once. Meanwhile Lock, Unlock, the branch commands and History are
  disabled with the reason; Commit, Save and Rollback aren't. The server releases a user's locks when
  the connection goes. If another user locked or changed such an object before it was back, a second
  bar names it until the user closes it, and **Show** selects it in the navigator. Put the bars above a
  view of your own with `DocumentBars`: create the view's controls in its `getBody()` and call
  `setDocument`. To show the events another way, listen for `DocumentListener.connectionChanged` and
  `locksLost`, which come on the display thread; `ModelDocument.isConnected`, `whyDisconnected` and
  `getLostLocks` tell the state, and `connect()`, called off the display thread, tries again.
- **Lock and Unlock** are object actions on the shared model's objects, in context menus and as
  Eclipse commands like any other. Lock takes write locks on the selected objects, not their
  contents; Commit and Rollback release them, and Unlock does earlier. An object another user
  has locked can't be changed: its features are read-only in the property sheet, tables and the
  Form view, its object actions are disabled, and Delete, drop and paste refuse it, Delete saying
  who holds the lock. Its tooltip says so too.
- **Conflicts.** When another user's commit leaves objects in conflict, or Commit is refused for
  them (EDOC-701), the conflict dialog lists each object with its conflicting features, my value
  and theirs. For each object the user keeps mine (the default: their changes, with mine reapplied
  on top) or theirs, in its row or with **Keep Mine** and **Keep Theirs** for all that are selected; an object they deleted can only keep theirs. **Roll Back** discards every
  uncommitted change, and Cancel leaves the conflicts for **File > Resolve Conflicts...**. Values
  are shown with the value editors' text, and passwords stay hidden. Replace the dialog with
  `setConflictResolver`, which gets a `ConflictChoices` to fill in (`com.humanfactor.emf.vernacular.app.ui.shared`,
  with the dialog and `SharedStateAdapterFactory`, so offline models use them too). A commit refused because
  another user holds a lock (EDOC-704) shows Bindery's message, which names the object and the
  user.
- **Duplicate keys.** Commit and Save are refused (EDOC-708) while objects share a
  [business key](../validation.md#business-keys) whose policy is `conflict` or `reject`. They open the
  [duplicate keys dialog](offline.md) that offline models use, after the conflict dialog if there are conflicts too.
- **History.** File > History opens the History view (`HistoryView.ID`; add it to the
  perspective's view shortcuts to list it under Show View). It is the same view for CDO, Vellum and EMFStore
  models. It lists the shared model's commits,
  newest first, with each one's time, user and comment, or the commits of the object selected in
  the navigator, a table or another view. Turn **Follow the Selection** off in its view menu to keep the whole
  model's commits listed. If the server can't be reached, the commits already listed stay, and the view says why
  it couldn't list them again. **Open**, or a double-click, opens the model as the
  commit left it in a second window, read-only, with the same navigator, tables and views; it
  has only File > Close Window, Copy and Show View, and closing it closes that document
  (`ModelWorkbenchAdvisor.openWindow` opens such a window on any document). **Compare with Now**
  lists each object added, deleted or changed since, with each changed feature's value then and
  now, as the conflict dialog shows values (`HistoryComparison`). In the second window the view
  lists the commits up to its own, and Compare compares with now.
- **Commit comments.** When the document's interaction asks for them
  (`Interaction.commitComment(true)`), Commit asks for a comment with
  `Interaction.askCommitComment`; cancelling leaves the changes uncommitted. The History view
  shows it.
- **Beside offline work.** An application can install both `OfflineActions` and `SharedModels`, as Librarian does. Commit and
  Resolve Conflicts... are then shown once, and run for the kind of model that is open. An application's own kind of server can
  join them with `DocumentActions.addCommitAction` and `addResolveConflictsAction`.
- **Branches.** When the repository keeps branches, the window title, the navigator and the History view show the
  model's branch, and the File menu's **Switch Branch...**, **New Branch...** and **Merge
  Branch...** (`BranchActions`), after Commit and Rollback, are enabled. Switch and New need the changes committed or rolled back
  first; New asks for a name (`Interaction.askBranchName`) and moves to the new branch; Switch and
  Merge choose from the other branches (`Interaction.chooseBranch`). A merge's conflicts open the
  conflict dialog, as other users' do. The History view says which commits merged a branch, and its **New Branch from This
  Commit...** starts a branch at the selected commit; both are there only for a model that has branches.
  `SharedModels` and `OfflineActions` add the three actions once between them, and `DocumentActions.addBranchActions`
  adds them in an application with neither. Applications add their own File menu actions after
  these with `DocumentActions.addMenuAction`.
- **What the repository lacks.** History and the branch commands are disabled for a model that hasn't got them, and
  their tooltips say why: it is a file, a local copy, or in a repository that keeps none. `ModelDocument.whyMissing`
  gives the reason, and `addMissingReason` adds one for an engine of your own. **File > Repository
  Information** lists what the model's repository offers and the server settings it lacks for the rest, and copies them
  as text for the [server's administrator](../../operators/cdo.md#repository-setup). For a local copy it asks the server.
  Show it another way with `SharedModels.setRepositoryInformation`.

# Two librarians, one library

Two people can edit one library at the same time when it is on a CDO server. This page does it on one computer, with two
Librarians and the server that comes for development. It takes about ten minutes, and shows what each librarian sees when
the other commits, locks a book, changes the same title, or works on a branch.

You need Vernacular's projects in Eclipse, as [Working in Eclipse](../contributing/eclipse.md) explains.

## Start the server and two Librarians

1. In Run > Run Configurations, run **CDO Development Server**. The Console view says where it is:
   `The CDO server is running at cdo://localhost:2036/repo`.
2. Run **Librarian**. This is Sam's.
3. Run **Librarian 2**, which has a workspace of its own. This is Dana's.

## Put a library on the server

1. Sam chooses **File > New...**, makes `branch.library`, and adds two books, Dune and Emma.
2. Sam chooses **File > Save on Server...**. Librarian knows no server yet, so it asks for the address of one: enter
   `cdo://localhost:2036/repo`. It remembers the address once a server has answered there.
3. Select `repo`, keep the name `branch.library`, and press **Save**. Sam now works on the server's library: the window's title
   says `branch.library [MAIN]`. The file stays as it was last saved.
4. Dana chooses **File > Open Shared...**, enters the same address, and opens `branch.library`.

From now on, **Save** and **Commit** do the same thing: they send the changes to the server. Until then the changes are only in
your own window, and their objects are marked as new or changed.

## A change arrives

1. Dana adds a book, Persuasion, under Holdings, and commits.
2. It appears in Sam's navigator by itself. Sam's own uncommitted changes stay, and Undo still undoes only those.
3. Sam opens **File > History**. It lists both commits, the newest first. **Compare with Now** says what has changed since the
   selected one.

## A lock

1. Dana right-clicks Emma and chooses **Lock**. The book gets a lock on its icon, in both windows.
2. Sam selects Emma. Its fields can't be changed, Delete refuses it, and its tooltip says that another user has locked it. Dune
   can still be changed.
3. Dana changes Emma's title and commits. Commit releases the lock, so Sam sees the new title and can edit the book again.
   **Unlock** releases it without a commit.

This server asks nobody to sign in, so it has no name to show for the other user. A [team's server](../operators/cdo.md) that asks
for one shows it, in the tooltip and in the History view.

## A conflict

1. Sam changes Dune's title to `Dune (1965)` and doesn't commit.
2. Dana changes the same title to `Dune, Part One` and commits.
3. Sam's Librarian opens a dialog with the book, both titles, and a choice for each object: **Keep Mine** or **Keep Theirs**.
   Sam keeps theirs or mine, presses **Resolve**, and commits.

**Cancel** leaves the conflict for later: the book is marked, Commit refuses, and **File > Resolve Conflicts...** asks again.
**Roll Back** gives up all of Sam's uncommitted changes. Two people who change different books, or different fields of one book,
get no question.

## A branch, and a merge

1. Sam commits, then chooses **File > New Branch...** and names it `summer`. The title says `[MAIN/summer]`.
2. Sam adds a book, Walden, and commits. Dana, on `MAIN`, doesn't see it. Dana changes a title and commits; Sam doesn't see that.
3. Sam chooses **File > Switch Branch...** and `MAIN`. Walden is gone, and Dana's title is there.
4. Sam chooses **File > Merge Branch...** and `MAIN/summer`. Walden comes back as an uncommitted change, to look at first. **Commit**
   sends it to Dana, and **Rollback** gives the merge up.

If both branches changed the same field, the merge asks with the dialog above.

## Take it with you

**Save As...** saves the server's library as a file, and goes on with the file. To keep working on the server's library without a
connection, open it with **File > Open from Server...** instead: that makes a local copy, and **Commit**, **Update** and **Sync**
exchange changes with the server when you choose to. See [Working offline](../developers/application/offline.md).

## Next

- [Shared models](../developers/application/shared-models.md): how to add this to your own application.
- [CDO servers](../operators/cdo.md): a server for a team, with a database and sign-in.

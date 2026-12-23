# Designing in Eclipse

The Vernacular Workbench is an editor for [model files](model-files.md) in the Eclipse IDE, with a
preview of the application that follows every change. It comes with **Vernacular Tools**: see
[Get started](../get-started.md) for installing them.

![The Vernacular perspective, with Librarian's model file](../../guide/images/workbench.png)

*Window > Perspective > Open Perspective > Other > Vernacular* arranges its parts. The editor works in
any perspective, and its views are under *Window > Show View > Other > Vernacular*.

## A first change

This changes how [Librarian](../librarian.md) shows its writers. It works the same for an application of your own.

1. Import Librarian's project, and double-click `model/library.vernacular`.
2. Expand **Writer** and select its **Language**. In the form, change **Label** to
   `{name}[, {bookCount} books]`. **Ctrl+Space** after `{` lists a writer's features. While the name of a
   feature is wrong, the form says so.
3. In the **Vernacular Preview**, choose the **People** tab. Its writers already have the new label. The number
   of books is a placeholder, since the application's code computes it.
4. Right-click **Writer** and choose **Customize > Tables**. The new entry is selected. Right-click its
   **Columns**, choose **New Child**, and add a column for the label and one for a feature: pick
   `bookCount` in the form. The preview's **Table** tab shows them.
5. **Undo** takes back each step. **Reset to Default**, in a class's menu, removes all that the file says
   about it.
6. Save. If Librarian is running from the IDE, its window changes too.

## The editor

The tree is the application's own model: every class, feature and enumeration, with its settings in each
context below it. The form shows whatever is selected.

- **Customize**, on a class, feature or enumeration's context menu, adds settings in a context that has
  none, and **New Child** adds to a list, such as a table's columns. What they add is selected, ready to
  fill in. **Delete** takes settings away.
- Names come from the workspace's `.ecore`: classes and features are picked rather than typed, and a
  name the model doesn't have is marked, both in the tree and in the form.
- Paths, conditions, label templates, orders and an action's values are completed as you type.
  **Ctrl+Space** lists what can go where the caret is, and so does typing a character that starts
  something, such as `.` or `{`. A light bulb beside the field shows that it does this.
- The **Vernacular Navigator** shows the same file by context: all labels together, all forms together.
  What is selected there shows in the editor's form too.
- Double-clicking a problem on a model file selects the setting it is about.

When a model has several packages, the files beside the open one that describe the others open with
it, and are edited, undone and saved together.

The editor follows the workspace. When the `.ecore` changes, the tree and the checks follow. When
the file changes on disk, such as after switching a branch, it is read again; if you have unsaved
changes, the editor asks first.

**Open With > Text Editor** always works, and is the way to repair a file that isn't valid XML. Saving
from the editor changes only what you changed: the rest keeps its layout, as do the file's encoding
and line endings. XML comments are the exception: they are removed, so the editor warns before saving
a file that has them. A file without changes isn't written.

## The preview

The **Vernacular Preview** shows the navigator of the application whose model file you edited last,
with the form of what is selected there and the table of the list it is in. Each change to the file
shows at once, saved or not, and so does Undo. What is selected and expanded stays.

- It starts with **objects made up from the model**: a few in every list, of every class it can hold.
  Their values vary, and some references are left empty, so conditions hold for some objects and not
  for others. You can change them to see what follows; nothing is saved. The list at the top left
  chooses which class is the root, and **Made-up Objects** makes them afresh.
- **Open Document...** shows one of the application's own documents instead, read-only. It has to be XMI
  of the current model version, since upgrading one takes the application's code.
- **None of the application's code runs.** A value that a `Behavior` computes is a placeholder, and the view
  names those features. A data type that only the application can convert shows the text stored.
- A setting with a mistake is left out until it is right, and the view counts them. While the file
  can't be read, the preview stays as it was.

The preview doesn't show diagrams, wizards, object actions or problems.

## In the running application

An application that you start from the IDE also watches its model files, and the `.properties` files
beside them. When you save one, its open views show the change within a second or so. The open
document, its unsaved changes and the selection stay. Mistakes are left out and written to the error
log.

An installed application doesn't watch them. To choose for yourself, start it with
`-Dcom.humanfactor.emf.vernacular.reload=true` or `false` among the VM arguments, or override
`ModelWorkbenchAdvisor.reloadsFiles()`. An application without that advisor can use `FileReloader`:

```java
FileReloader reloader = FileReloader.start(display::asyncExec, System.err::println);
```

It watches the files that `VernacularFiles.load` read, so a file that wasn't there when the application
started needs a restart. So does a changed image under the same name, a preference page for a new
preference, and a wizard that is already open.

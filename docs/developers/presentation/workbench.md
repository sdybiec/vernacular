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
   feature is wrong, the form says so. **...** beside the field opens the [label composer](#the-label-composer), which
   shows the label of a few made-up writers while you type.
3. In the **Vernacular Preview**, choose the **People** tab. Its writers already have the new label. The number
   of books is a placeholder, since the application's code computes it.
4. Right-click **Writer** and choose **Customize > Tables**. The new entry is selected. Right-click its
   **Columns**, choose **New Child**, and add a column for the label and one for a feature: pick
   `bookCount` in the form. The preview's **Table** tab shows them.
5. Open *Window > Show View > Other > Vernacular > Vernacular Navigator Designer*, select **Writers** and set its **Order** to
   `name descending`. The preview reverses the writers.
6. Open the **Vernacular Diagrams** view beside it, and click a writer. Set its **Shape** to `rectangle` and its **Tool Label** to
   `New Writer`: every writer changes, and so does the palette.
7. **Undo** takes back each step. **Reset to Default**, in a class's menu, removes all that the file says
   about it.
8. Save. If Librarian is running from the IDE, its window changes too.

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
- **...** beside a label template or condition [composes it](#the-label-composer) with the result in view.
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
with the form of what is selected there, the table of the list it is in, and its diagram. Each change to the file
shows at once, saved or not, and so does Undo. What is selected and expanded stays.

- It starts with **objects made up from the model**: a few in every list, of every class it can hold.
  Their values vary, and some references are left empty, so conditions hold for some objects and not
  for others. You can change them to see what follows; nothing is saved. The list at the top left
  chooses which class is the root, and **Made-up Objects** makes them afresh.
- **Open Document...** shows one of the application's own documents instead, read-only. It has to be XMI
  of the current model version, since upgrading one takes the application's code.
- **New Child** and **New Sibling** on the context menu open the class's new-object wizard. Object actions
  that set values run, and Undo reverts them.
- The **Diagram** tab shows the diagrams of the selected object, or of the nearest object containing it that has any.
  You can move and add nodes there as in the application; where you moved them isn't saved.
- **The rules in the model's annotations are checked** after each change, with EMF's own checks. Problems show on the
  tree's icons and beside the form's fields. Made-up values can break a rule too: Librarian's made-up ISBNs
  aren't 13 digits.
- **None of the application's code runs.** A value that a `Behavior` computes is a placeholder, and the view
  names those features. A data type that only the application can convert shows the text stored. Actions that
  call an operation are disabled, under **Not Run in the Preview** on the context menu. The view names the
  constraints that EMF generates methods for, which it doesn't check; it can't tell which other rules an
  application's code has.
- A setting with a mistake is left out until it is right, and the view counts them. While the file
  can't be read, the preview stays as it was.

## The form designer

The **Vernacular Forms** view arranges the [form of a class](properties.md), or the [wizard for its new objects](new-objects.md), in the
model file you edited last.

![The form designer, with the wizard for Librarian's books](../../guide/images/form-designer.png)

- Choose the class, and its **Form** or **Wizard**. The view also follows what you select in the editor.
- **Arrange** shows every page, section and field, those with a condition marked with it. Click one to select
  it, here or in the outline on the left, and change its settings on the right.
- **Try** has the form work as in the application, on made-up objects, to see what the conditions do.
- **Drag** a field or section on the form to where it should go: a line shows where that is. To take a field to another page, stay on
  the page's tab for a moment. Drag a feature from **Not Placed Yet** onto the form to add it, and a field back there to take it off.
  You can drag within the outline too, and pages only there.
- **Move Up**, **Move Down**, **Cut** and **Paste** in the outline do the same without dragging. **Paste** puts a field after the selected
  one, or at the end of the selected section or page. **New Page** and **New Section** add after what is selected.
- **Not Placed Yet** lists the features the form could show and doesn't. **Add**, or a double click, places one.
- A field that its page only lists by name has no settings. **Customize** gives it some, by making the
  page's list a section.

Each change can be undone, and the preview shows it at once.

**The first change writes the pages.** A class without pages in the file shows ones made from the model. The
first change writes them to the file as they were, with the change. From then on a feature you add to the
model isn't on the form by itself, but under **Not Placed Yet**. **Reset to Default** removes the class's pages again.

**Shared pages.** A class can show its superclass's pages, and a form its wizard's. The view says so, and asks
before the first change: change them there, for everything that shows them, or change a copy.

An editor or page that the application's code provides isn't shown, since no code runs: a field shows its usual editor
with the name of its own, and the page shows as declared.

## The navigator designer

The **Vernacular Navigator Designer** view arranges the application's [navigator](../application/navigator.md) in the model file you edited last.

![The navigator designer, with Librarian's writers hidden](../../guide/images/navigator-designer.png)

The tree has the tabs at the top, the lists on each tab below them, and then what the application shows, with made-up objects.
**Open Document...** in the view's menu shows one of the application's documents instead. If a document of the application can start
with one of several classes, choose which at the top: each has its own tabs.

- **New Tab** adds a tab after the selected one. **Rename**, or F2, changes a tab's title where it is.
- **Drag** a list onto a tab, or a tab or list to another position. **Move Up**, **Move Down**, **Cut** and **Paste** do the same without
  dragging. A tab goes when its last list is moved to another.
- **Delete** removes a tab, or takes a list off it. A list that no tab shows is under **Not in a Tab**: drag it onto a
  tab to have it back.
- Select a list, or anything in it, to set its [group, partitions](grouping.md) and order on the right. **...** beside
  the group's label opens the [label composer](#the-label-composer).
- Select an object to hide its class or give it filters. **Class** also offers its superclasses, whose settings count for all
  of their subclasses.

What the application leaves out is gray here, and its tooltip says why, so you can bring it back. A setting that the file
doesn't have shows its default, and where that comes from: a superclass or an annotation.

Each change can be undone, and the preview shows it at once. The first change to the tabs writes them to the file, and from then on
a list you add to the model is under **Not in a Tab**. **Reset to Default** removes the tabs from the file again.

Filters and partitions that the application's code provides aren't shown, since no code runs.

## The table designer

The **Vernacular Tables** view arranges the columns of a class's [tables](tables.md) in the model file you edited last.

![The table designer, with Librarian's books](../../guide/images/table-designer.png)

Choose a class at the top, or select it in the editor. **Table** shows a table that lists its objects, and **Tree-table** shows what
is below one of them. The rows are made up. **Open Document...** in the view's menu shows one of the application's documents instead.

- **Drag** a header to move its column, and a header's edge to set its width. **Usual Width** takes the width away again.
- Drag a feature from **Not Shown** onto the table to give it a column. Drag a column onto **Not Shown** to remove it.
- **Add**, **Move Left**, **Move Right** and **Delete** do the same without dragging.
- Click a header to select its column, and set its feature, width and alignment on the right. A feature can be a path, such as
  `author.name`, which is completed as you type.
- **New Column** adds a column whose path you then type. **New Label Column** adds the objects' labels and icons.

Each change can be undone, and the preview shows it at once. The first change to a class without columns writes those it shows to the
file, and **Reset to Default** removes them again. If the columns are a superclass's, the view asks whether to change them there or in a
copy.

A column with a mistake is only in the list. Columns that the application's code adds or computes aren't shown, since no code runs.

## The diagram designer

The **Vernacular Diagrams** view arranges the application's [diagrams](diagrams.md) in the model file you edited last, each drawn as
the application draws it.

![The diagram designer, with Librarian's books selected](../../guide/images/diagram-designer.png)

Choose a diagram at the top, or select it in the editor. The objects are made up. **Open Document...** in the view's menu shows one of
the application's documents instead.

- **New Diagram...** asks for a class, and makes a diagram with what the class contains as nodes and the references between them as
  lines. **Delete Diagram**, in the view's menu, removes the whole diagram.
- **Click a figure** to select the node or line that declares it, with every figure of that kind. Set its shape, size, colors, line
  and arrow on the right, and they all change. Click beside the figures to set the diagram's name and layout.
- **Not Shown** lists what could be added: the lists that can be reached from the diagram's object, those of the objects shown, which are
  nested in their boxes, and the references between the classes shown. Double-click one, or press **Add**. A reference isn't
  listed once its opposite is on the diagram, since that is the same line.
- **Move Up** and **Move Down** change the order. The first node that reaches an object shows it, and the last style whose condition holds
  wins.
- **New Style...** opens the [label composer](#the-label-composer) for a condition. The new style's colors are then set on the right.
  Selecting a style selects the figures that meet its condition.
- **Click a tool of the palette** to select what it creates or connects, and set the tool's name on the right. **Tool Icon...** gives it an
  icon in the [icon designer](#the-icon-designer), which starts as its class's icon with a plus. **Hide Tool** and **Show Tool** take it off
  the palette and put it back. Tools are in the order of the nodes and lines.
- **Delete** takes something off the diagram. With a node go the lines that can't be drawn without it. A diagram keeps at least one node.

Each change can be undone, and the preview shows it at once. Moving a figure changes nothing in the file, since each user arranges
their own diagram. **Move Node...** in its menu does it with the arrow keys, and **Arrange All** lays it out again. The palette works on the made-up objects.

If a setting has a mistake, the application can't show the diagram, so the view says what is wrong instead of drawing it. A diagram
declared in the model's annotations is written to the file with the first change to it.

## The label composer

**...** beside a [label, tooltip](labels.md) or [group label](grouping.md) opens a dialog that shows the text as the application will,
while you type it.

![The label composer, with the label of Librarian's books](../../guide/images/label-composer.png)

- **Result** shows the text for made-up objects of the class and its subclasses. The last one has no values, so you see
  what is left then, such as a stray comma.
- **Insert** lists the features, what they lead to, the object's container as `^`, and the preferences. Double-click one
  to insert it. For a feature with many values, that inserts how many there are.
- **If Present** puts the selected text in brackets, so that it shows only when every value in it is there. **Bold**, **Italic**,
  **Qualifier** and **Counter** style it. Tooltips are plain text, so they have no styles.
- **Ctrl+Space** completes the text here too. A mistake is explained below the text, and **OK** waits until it is fixed.

Conditions have the same dialog: those of decorators, filters, actions, styles, and pages, sections and fields. **Result** then
says which objects meet the condition, and a [decorator](icons.md) shows on the icons of those that do.

No code of the application runs, so a value that code computes is made up here. The dialog says which ones are.
**OK** makes one change, which can be undone.

## The rules editor

**Edit Validation Rules**, on an `.ecore` file, or on a class or feature in the model file editor, opens the
[rules that the model declares](../validation.md#rules-in-the-model).

![The rules editor, with a condition on Librarian's books](../../guide/images/rules-editor.png)

- The tree has the model's classes and features, each with its rules below it. **New Child** offers the kinds of rule that
  it can have: a condition for a class, and for a feature those that suit its type. A list can also have a
  [key policy](#key-policies). **Delete** removes a rule or a policy.
- The form shows the rule's settings. Conditions, attributes and features are completed as you type, and **...** beside a condition
  tries it on made-up objects. A rule with a mistake is marked, here and beside the setting in the form.
- A message can be a [key](../validation.md#messages-in-several-languages), such as `%isbn.pattern`, translated beside the model file.
- A class's form lists the rules it inherits.
- What an annotation says that isn't a rule, such as a misspelled key, is shown as **not a rule**, and stays until you delete it.

To try it on [Librarian](../librarian.md):

1. Right-click `model/versions/2.0.0/library.ecore` and choose **Edit Validation Rules**. Expand **Book** and select
   **fictionHasAuthor**: a warning for fiction without an author.
2. Right-click **Book** and choose **New Child > Condition Rule**. Give it the name `writerNamed`, the condition
   `no author or author.name` and the message `Name the author of {0}.`
3. Right-click **Book** and choose **Run Validation Rules**. The results list the books that each rule finds. Clear
   the name of a writer in the preview, and their books show under the new rule.
4. **Undo** takes back each step. After you save, Librarian has the new rule when you next start it.

### Key policies

A key policy says what tells the objects in a list apart, such as a book's ISBN, and what two with the same key mean. It applies when
[documents are checked](../validation.md#business-keys) and when people [share them](../application/offline.md). To add one,
right-click a many-valued reference and choose **New Child > Key Policy**.

The attributes can be given in either of two places, which find the same duplicates:

| | Written as | Saved documents |
|---|---|---|
| **Attributes** | an annotation that EMF doesn't read | stay as they are |
| **Attributes as eKeys** | the reference's `eKeys`, which other EMF tools know | EMF writes references to the list's objects by these attributes, unless the objects have IDs. References from other documents break when a key changes, and browser applications can't read them yet. |

If both are filled in, **Attributes** counts. **Saved references** shows what the policy means for saved documents. If you aren't sure, use
**Attributes**, as Librarian does for its books.

The other settings show their defaults until you change them, and a default isn't written to the file. Their meanings are in the table of
[business keys](../validation.md#business-keys). A project on a shared server can have settings of its own, which come before
the model's. They are stored on the server, so they aren't shown or edited here.

The rules are in the `.ecore`, so this editor has its own Undo and Save. Saving changes only the annotations of the rules you changed, in
the file as it is then, and the `eKeys` you changed. You can have the `.ecore` open in another editor too, but save there before you save here: an editor that has
the file open with changes of its own may write over these. As with a model file, XML comments are removed, after a warning.
A rule that isn't complete, such as a pattern without a regular expression, can't be saved.

If the model has a GenModel, the editor says so: its generated code has a copy of the annotations, so generate the model code
again for the application to have the changed rules. An `.ecore` from outside the workspace shows its rules, but can't be changed.

### Running the rules

![What Librarian's rules find in a library, beside the preview](../../guide/images/rule-results.png)

**Run Validation Rules**, on the menu of the editor's tree, opens the **Vernacular Rule Results** view. It runs the
rules and key policies as they are in the editor, saved or not, on what the [preview](#the-preview) shows, and runs them again after each change to
the rules or to the objects.

- Each rule has the number of objects it finds, and below it those objects with its message. A rule that couldn't run says
  why: it has a mistake, or it reads a value that the application's code computes.
- Double-click an object to see it in the preview, or a rule to see it in the editor.
- **Open Document...** runs the rules on one of the application's documents, and **Made-up Objects** on objects made up from
  the model. The preview shows them too. Documents are read-only there, but you can change made-up objects and see which
  rules mind.
- If the preview shows another model, or none, **Run Rules** makes it show the rules' own. No model file is needed: without one the
  preview has no settings.

Only the rules of this `.ecore` run: not rules in code, those that the model inherits from other files, or EMF's own
checks, such as a missing required value. The preview's form and tree show the problems of the saved rules, and of EMF's checks.

## The icon designer

The **Vernacular Icons** view shows every [icon design](icons.md#icon-designs) of the model file you
edited last.

![The icon designer, with Librarian's icons](../../guide/images/icon-designer.png)

- **Generate Icons** designs an icon for every class and group that has none, and designs the
  generated ones again after the model or the palette has changed. It leaves the designs you changed as
  they are.
- Select an icon to see it at 16, 32 and 48 pixels, and disabled, on a light and a dark background. The
  tabs on the right hold its **shape**, its **figure** (letters or a picture), its **badges** and its
  **margin**. Color fields complete the names of the palette's colors, and **Choose Picture...** shows the
  pictures there are.
- A design is yours once you change it. **Reset to Generated** gives up the changes.
- Selecting an icon shows its design in the editor's form, and selecting a class or an icon setting in the editor
  shows its icon here.
- Each change can be undone, and the preview shows it at once.

**Saving the model file writes the images**: `icons/<name>.svg` and `icons/<name>-disabled.svg` beside it,
for those that are missing or look different now. It never replaces an image that wasn't made from a design.
A design that can't be drawn, such as one with a color the palette doesn't have, is a warning in the editor, and
its image stays as it was.

To give an icon to an object action, a diagram tool or a decorator, add an **Icon** to it with **New Child** in the editor. It
gets a path for its image too.

## The palette

The **Vernacular Palette** view shows the colors that the [icon designs](icons.md#icon-designs) of the
model file you edited last can name, each with how many icons use it.

![The palette of Librarian's icons](../../guide/images/palette.png)

- **Generate Palette** makes up new colors that are easy to tell apart, in the **Style** and the number you choose.
  Check the colors to keep. They stay as they are, and the new ones are about as strong and as light.
- **Use Palette** takes one of ColorBrewer's palettes, but for the colors that are checked.
- Change the selected color with the sliders, by its **hue**, **saturation** and **lightness**, or give its name and value
  below them. Dragging a slider is one change to undo.
- **Add Color** adds one that differs from the others. **Remove Color** removes the selected one, and
  the editor warns if an icon still names it.

**The icons follow.** A changed color changes every icon that names it. Renaming a color renames it in the
designs too, and with a new palette each design takes the color that is now in the same place.
Generated designs stay generated.

The chart shows the palette as people with each kind of color blindness see it, and in grays. Below it
is what to know about the colors:

- **Hard to tell apart**: two colors differ by less than 20 ΔE (CIE 1976).
- **Look alike** with a kind of color blindness: they differ by less than 10 ΔE as those people see them.
- **Faint** on a light or a dark background: the contrast is less than 3:1, WCAG's least for graphics.

It is advice, not a list of mistakes: letters and pictures tell icons apart too, and nearly every palette has
some. The editor does warn when two classes, groups or partitions have icons that look the same, or
that differ only in a color that is as light.

## The icon library

The **Vernacular Icon Library** view shows folders of SVG icons, to use in the application whose model
file you edited last.

![The icon library, with icons from Font Awesome](../../guide/images/icon-library.png)

1. Choose **Open Library...** and a folder. The view shows the SVG files in it and in its subfolders, and
   opens the same libraries again next time.
2. Find an icon by folder, by words in its name, categories or tags, or by checking
   categories and tags. An icon shows if it has any of the checked categories and any of the checked tags.
3. Choose **Use for...**, or double-click the icon, and choose the class, group, action or other setting that is to have
   it. What is selected in the editor is chosen already. You can also drag the icon onto a design in the icon designer.

The icon is copied into the application's `icons` folder, and the model file records its library, source and
license. Undo takes it back in the model file but leaves the copy. Saving also writes `icons/icon-licenses.txt`,
which lists the icons from libraries and their licenses. The editor warns when an icon's license isn't
known.

To go back, choose **Draw Instead** on the **Library** tab of the icon designer, or **Reset to Generated**.

**Describing icons.** Give the selected icon a name, categories, tags, a source and a license beside the grid.
**Describe Shown Icons...** says the same about every icon shown, such as the license of a whole set.
Save, or **Save Library**, writes this to `icon-registry.json` in the library's folder, so others who use the folder have it too.
**Reload** finds icons that were added since. The view says which are no longer there, and saving forgets them.

## In the running application

An application that you start from the IDE also watches its model files, and the `.properties` files
beside them. When you save one, its open views show the change within a second or so. The open
document, its unsaved changes and the selection stay. Mistakes are left out and written to the error
log.

Icons with a [design](icons.md) are drawn from it, when the application starts and whenever the file is saved, so you see
a new color or letter without generating the images or starting again. The drawings are temporary: generate the images
before you commit, as an installed application shows only those. This needs the bundle
`com.humanfactor.emf.vernacular.icons` in the launch configuration, and a palette in one of the package's own model files.

An installed application doesn't watch them. To choose for yourself, start it with
`-Dcom.humanfactor.emf.vernacular.reload=true` or `false` among the VM arguments, or override
`ModelWorkbenchAdvisor.reloadsFiles()`. An application without that advisor can use `FileReloader`:

```java
FileReloader reloader = FileReloader.start(display::asyncExec, System.err::println);
```

It watches the files that `VernacularFiles.load` read, so a file that wasn't there when the application
started needs a restart. So does a changed image under the same name that has no design or comes from a library, a preference page for a new
preference, and a wizard that is already open.

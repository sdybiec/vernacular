# Diagrams

A diagram shows part of a model as boxes and lines. The declaration is headless, in
`com.humanfactor.emf.vernacular.edit.diagram`, and the optional `com.humanfactor.emf.vernacular.diagram.feature` feature shows it
in an editor tab. A diagram is declared on its root's class and has a name, and a class can have
several: any object of that class can be opened as each of them. Subclasses inherit their
supertypes' diagrams.

A diagram declares:
- **Nodes:** paths from the root, such as `writers` or `books`, whose objects are shown. `as` a
  subclass shows only its objects; the class can be in [another package](model-files.md#models-of-several-packages)
  of the model. Nodes nested inside a node, from paths starting at its object,
  show inside it, so a containment reference can be a compartment. Each object is shown once.
- **Edges:** references between shown objects, such as `Book.author`. An edge whose ends no node
  of the diagram shows is a mistake.
- **Style:** a node's shape (rectangle, rounded or ellipse), size and colors, and an edge's line
  (solid, dashed or dotted), width, arrow and color; fixed, or by a [condition](../../developers/presentation/icons.md#icons-and-decorators),
  where later conditions win.
- **Layout:** tree (the default), spring, grid, radial or manual. Positions moved by hand are
  kept per user, outside the model.
- **Tools:** a node whose path is a single containment reference gets a creation tool, and an
  edge whose reference can be set gets a connection tool; either can be turned off.
  `toolLabel` gives a tool a name of its own, instead of the class's or reference's, and `toolImage` an
  [icon](icons.md#icons-and-decorators).

In Eclipse, the workbench's [diagram designer](workbench.md#the-diagram-designer) sets all of this where it is drawn.

In code:

```java
Diagrams diagrams = Diagrams.fromAnnotations().add(
        DiagramDefinition.on(LIBRARY, "Writers and books").layout(DiagramLayout.SPRING)
                .node("writers")
                .node("books", node -> node.style(Style.of().background("#fff0c0"))
                        .when("lost", Style.of().foreground("#c00000"))
                        .node("chapters"))
                .edge(BOOK, "author", edge -> edge.style(Style.of().lineStyle(LineStyle.DASHED)))
                .build());
DiagramContent content = diagrams.getDiagram(LIBRARY, "Writers and books").content(library);
```

`DiagramContent` lists the nodes, each with its parent node and style, and the edges.

In the Vernacular model file:

```xml
<diagrams name="Library">
  <diagrams name="Writers and books" layout="spring">
    <nodes path="writers" tool="false"/>
    <nodes path="books" shape="rounded" background="#fff0c0">
      <styles condition="lost" foreground="#c00000"/>
      <nodes path="chapters"/>
    </nodes>
    <edges source="Book" reference="author" lineStyle="dashed"/>
  </diagrams>
</diagrams>
```

A `diagram` annotation on the root's class declares one diagram per line, without styles or
tools:

```
diagram = "Writers and books: nodes writers, books { chapters }; edges Book.author; layout spring
           Novels: nodes books as Novel"
```

Code wins over the file, and the file over annotations, per diagram name.

## Colors and the dark theme

A node or line without colors of its own takes the theme's, light or dark. A color you declare was chosen for one of
them, so give it a value for the dark theme too: `darkBackground` beside `background`, and `darkForeground` beside
`foreground`, on nodes and styles; a line has only the foreground.

```xml
<nodes path="books" shape="rounded" background="#fff0c0" darkBackground="#403000">
  <styles condition="lost" foreground="#c00000" darkForeground="#ff9090"/>
</nodes>
```

In code they are `Style.of().background("#fff0c0").darkBackground("#403000")`. The two go together: a style that sets
a background takes no `darkBackground` from the node's own style.

If one declared color in a diagram has no value for the dark theme, the whole diagram keeps its light canvas and light colors in
the dark theme, so that everything on it can still be read. Diagrams follow a change of theme at once, on both platforms.

## The diagram editor

With `com.humanfactor.emf.vernacular.diagram.ui` installed, every context menu and the Window menu get an **Open
Diagram** submenu listing the diagrams of the selected object, or of the document's root when
nothing is selected. The document offers the diagrams it was given with `setDiagrams`, by default
`Diagrams.fromAnnotations()`, so add diagrams declared in code to that registry. In code:

```java
DiagramEditor.open(page, document, library, document.getDiagrams().getDiagram(LIBRARY, "Writers and books"));
```

Each diagram opens as an editor tab beside the navigator and tables, sharing the document's
dirty state and Save. It shows each node with the document's label, icon (decorators included)
and tooltip, in its style, with nested nodes in a compartment, and each edge as a line. It follows
every change as the navigator does: commands, undo and redo, and other users' commits to a shared
model. It closes when the document closes or its object is removed.

Top-level nodes are placed by the diagram's layout, with Zest's tree, spring, grid or radial
algorithm; a manual layout starts on a grid. Drag a node to move it, or choose **Move Node...** in its menu and
press the arrow keys, then Enter. Moving changes the layout,
not the model, so it isn't undone and doesn't make the document dirty. Where nodes were moved is
kept per user in a layout file (`DiagramPositions`), outside the model and the server: beside the
document as `<file>.layout` for a file, and in the bundle's state folder, named after the model's
URI and branch, for a shared model. New nodes are placed by the layout without moving the others.
**Arrange All**, on the diagram's context menu, forgets the moves and lays the diagram out again.

## Editing in the diagram

The diagram edits the model as the navigator does, on the document's command stack, so Undo and
Redo are the document's and every part showing it follows.

- **Palette.** Beside the diagram, the palette has the selection and marquee tools, an
  **Objects** drawer with a tool for each node whose objects can be created (its path is one
  changeable containment reference), and a **Lines** drawer with a tool for each edge whose
  reference can be changed and isn't a containment. A node's `tool(false)`, or an edge's, leaves
  it out. Click in the diagram to create a top-level object there, or in a node to create one of
  its nested objects. New objects go through the new-object wizard where their class has one, as
  New Child does, and are one command.
- **Lines.** Drag from a node to another with a line tool to set the reference (or add to it,
  when it holds many). Drag either end of a line to another node to move it; the classes must
  fit. Selecting lines and pressing Delete, or **Remove Line** on the context menu, unsets or
  removes the references.
- **Without a pointer.** The palette's tools also work with Enter: in the node with the focus, or in the
  diagram when none has it. A line's tool takes the start and then the end, and **Move Start...** and
  **Move End...** on a line's menu move its ends. The status line says what to do next, and why a line can't be drawn.
- **Names.** F2, **Rename** on the context menu, or a click on a selected node edits its name in
  place: the first attribute of its class's label template that the property sheet can change.
- **Context menu.** The navigator's: New Child (on the root when nothing is selected), Undo,
  Redo, Cut, Copy, Paste, Delete with the deletion rules, and the object actions, then Arrange
  All and zoom. Ctrl with the mouse wheel zooms too.
- **Selection.** The selected nodes' objects are the editor's selection, so the Properties and
  Form views follow them; selecting objects in code with the site's selection provider selects
  their nodes.

In code, `DiagramEditor.createNode(owner, node, location)` creates an object as the palette does,
`setNewObjectForm` fills new objects' forms instead of the wizard, and `DiagramCommands` makes the
model commands: `connect`, `disconnect`, `reconnectSource`, `reconnectTarget` and `rename`.
`configureMenu`, `getInitialization`, `getInteraction` and `createPropertySheetPage` can be
overridden as in `DocumentEditor`.

The editor shows a `DiagramPane`: one diagram and its palette, over any editing domain. A view can show one
too, as the workbench's preview does, with `DiagramPositions.unsaved()` where moved nodes needn't be kept.

## Diagrams of shared models

A diagram of a shared model needs nothing of its own: once `SharedModels.install` has added the
shared state to the document's labels, the diagram shows it as the navigator does.

- **State.** Nodes carry the new, changed, conflict and locked overlays on their icons, and their
  tooltips say who holds a lock.
- **Locked objects.** A node whose object another user has locked is drawn gray with a dashed
  border, and its tooltip says why it is read-only. It can't be renamed in place, nothing can be
  created in it, and lines from it can't be drawn or removed, because each would change the
  locked object. Lines to it can, since they change only the other object. It can still be moved,
  because positions are layout, not model. When they release the lock it is editable again.
- **Other users' commits.** Their new, removed and changed objects and references update the
  diagram when the commit arrives, without making the document dirty. New nodes are placed by
  the layout.
- **Positions.** Each user keeps their own: the layout file goes in the application's state
  folder, under `diagrams`, named after the model's URI and branch, never on the server.

CDO 4.28 can't notify another user's change to a single-valued reference whose type is a class
of a dynamic model (without generated Java classes): it throws in `CDONotificationBuilder`, and
the rest of that commit's notifications are lost, so views don't show it. Generated models
aren't affected.

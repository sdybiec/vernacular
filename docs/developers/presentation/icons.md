# Icons and decorators

A class's `image` replaces the item provider's icon for the class and its subclasses. In the
Vernacular model file and in annotations it is a path relative to the file, or a URI; in code
it is anything EMF's image registry accepts, or a function:

```java
presentation.image(BOOK, Library.class.getResource("icons/book.png"));
presentation.image(LOAN, loan -> loan.isRenewal() ? renewalIcon : null, "renewal");
```

A function that returns `null` leaves the item provider's icon.

Images can be SVG files, which stay sharp on every display, with their decorators and overlays, or
PNG or GIF files, which a high-resolution display enlarges.

In your own SWT code, get images from `ModelImages`, in `com.humanfactor.emf.vernacular.edit.ui`, and
labels from `ModelLabelProvider`, or `ModelItemLabelProvider` where plain ones are enough. EMF's image
registry and `AdapterFactoryLabelProvider` put a decorated icon together at 16 pixels, and a
high-resolution display enlarges it.

A group node, a partition, a declared action and a tool of a diagram's palette have images too:

```xml
<icons name="Library">
  <features name="books" image="icons/Library-books.svg" partitionImage="icons/Library-books-partition.svg"/>
</icons>
<actions name="Book">
  <actions label="Mark as Lost" values="lost = true" image="icons/lost.svg"/>
</actions>
<diagrams name="Library">
  <diagrams name="Writers and books">
    <nodes path="books" toolImage="icons/new-book.svg"/>
    <edges source="Book" reference="author" toolImage="icons/author.svg"/>
  </diagrams>
</diagrams>
```

| Where | In the model file | In code | Without one |
|---|---|---|---|
| Group node | `image` of the reference, in the class that declares it | `Presentation.groupImage` | A folder; no icon in the browser |
| Partitions | `partitionImage` of the reference | `Presentation.partitionImage` | As for groups |
| Object action | `image` of the action | `ObjectAction.withImage` | No icon |
| Diagram tool | `toolImage` of the node or edge | `toolImage` of the node's or edge's builder | The class's icon for a node, none for an edge |

**Disabled icons.** A menu item that is disabled shows the image made for that, if there is one:
`lost-disabled.svg` beside `lost.svg`. Otherwise its icon is grayed. The browser finds out by asking
for the file, once for each image.

**Decorators** draw a small image in a corner of an icon while a condition holds. Each has a
condition, an image, a corner (`topLeft`, `topRight`, `bottomLeft` or `bottomRight`; top right
unless given) and a priority (0 unless given). In each corner, the decorator with the highest
priority whose condition holds is drawn. A class's decorators add to those of its supertypes,
and those from code, the file and annotations all apply.

Conditions without logic are declared:

- `overdue`: a boolean is true; any other feature has a value: not null, not blank, not zero,
  not an empty list.
- `no author`, or `not lost`: the opposite.
- `category = Science`: an enumeration has a value, by name or literal; or a boolean is `true`
  or `false`. `not category = Science` is the opposite: any other category, or none.
- `any loans: overdue`: some object a path reaches meets one of the conditions above, so a
  library can show that one of its books has a problem.

In Eclipse, the workbench's [label composer](workbench.md#the-label-composer) shows which objects meet a condition while you type it.

**A group node** has decorators too, as `decorators` of the reference in the model file or as an annotation on it. Their
conditions are about the object that has the reference, so this marks a library's Books while one of them has no author:

```xml
<icons name="Library">
  <features name="books" image="icons/Library-books.svg">
    <decorators condition="any books: no author" image="icons/no-author.svg" corner="bottomRight"/>
  </features>
</icons>
```

In code, it's `presentation.decorateGroup(LIBRARY__BOOKS, "any books: no author", icon, Corner.BOTTOM_RIGHT, 0)`. A
partition has no object of its own to ask, so partitions have neither decorators nor label templates.

Paths are model paths, so `author.name`, `^.open` and `books*` work too, and icons refresh
when anything on them changes. In the Vernacular model file:

```xml
<icons name="Book">
  <decorators condition="no author" image="icons/no-author.png" corner="bottomRight"/>
</icons>
```

As an annotation, `decorators` lists them separated by `;`:
`icons/late.png when any loans: overdue at bottomRight priority 10; icons/new.png when new`.

Anything else is code:

```java
presentation.decorate(MEMBER, "any loans: overdue", lateIcon, Corner.BOTTOM_RIGHT, 10);
presentation.decorate(LOAN, loan -> due(loan).isBefore(today()), lateIcon, Corner.TOP_RIGHT, 0, "due");
```

Mistakes are reported when the file is loaded or the condition is declared, naming the class
and the condition. The file also reports an image that is not there.

## Icon designs

Vernacular can draw an icon from a design in the model file, so an application has a
consistent set of icons before anybody draws one, and a changed palette changes all of them. A
design is a shape with letters or a picture on it:

```xml
<icons name="Book" image="icons/Book.svg">
  <icon>
    <shape kind="hexagon" fill="teal"/>
    <figure figure="fontawesome/book"/>
  </icon>
</icons>
<icons name="Member" image="icons/Member.svg">
  <icon generated="true">
    <shape fill="orange"/>
    <figure text="M"/>
  </icon>
</icons>
<palette>
  <colors name="teal" value="#1b9e77"/>
  <colors name="orange" value="#d95f02"/>
</palette>
```

| Part | What it says |
|---|---|
| `shape` | `kind` (`circle`, `square`, `pentagon`, `hexagon` or `octagon`), `fill`, `tint` (a lighter or darker shade of the fill, from -1 to 1), `gradient`, `stroke`, `strokeWidth`, `cornerRadius` |
| `figure` | One or two letters or digits (`text`, in the `font` `jost` or `inter`), or a picture (`figure`, such as `fontawesome/book`); `color`, `scale`, `offsetX`, `offsetY`. `scale` 1 fits the shape, and 0.5 is half as large. Two letters are as tall as one, and made narrower if they have to be to fit |
| `badges` | Pictures in the corners that are always there: `corner`, `figure`, `color`. For one that depends on a condition, use a decorator, which can have an `icon` design too. It is drawn 8 pixels large |
| `margin` | The space around the shape, as a percentage |
| `library` | In place of all of the above, for an icon from an [icon library](workbench.md#the-icon-library): its `path` in the library, its `source` and its `license`. The image is a copy |

Colors are names from the `palette`, or `#rrggbb`. The workbench's
[palette view](workbench.md#the-palette) generates palettes and shows which colors are hard to tell apart. An installed application reads only
`image`: a design does nothing there until the icons are generated. One that you start from the IDE
[draws them itself](workbench.md#in-the-running-application).

Beside `icon`, which goes with `image`, a reference's entry has `partitionIcon` for its
`partitionImage`, and a diagram's nodes and edges have `toolIcon` for their `toolImage`. Actions
and decorators have `icon`.

### Generating the icons

The generator gives every concrete class that has neither an image nor a design a **generated**
design: the first letter of its name, or two if another class has that letter, on a circle in a
color of the palette. Related classes share a color, in different shades. If no file has a palette,
it adds one. For each design it writes `icons/<name>.svg` beside the model file, and
`icons/<name>-disabled.svg` in light grays, for showing something disabled.

Each group and partition node gets one as well: its class's letters or picture, in the same color, on
a square, and lighter for partitions. It follows its class's design when that changes. When two
groups hold the same class, the second has letters of its own. The generator knows of the groups that
model files and annotations make, but not of those that code does. Actions and diagram tools get an
image only from a design that somebody gives them.

To change a design, edit it and remove `generated="true"`. Generating again then leaves it alone.
The [workbench](workbench.md) removes the mark itself when you change a design.
Designs still marked as generated follow the model and the palette, but a class keeps its letters
when others are added. The generator never touches an `image` that has no design, and never writes
over an SVG file that it didn't make.

- **In Eclipse**, with the workbench's [icon designer](workbench.md#the-icon-designer), which also shows and
  edits the designs.
- **From Maven**, with [ModelForge](../application/generating.md): add the factory
  `com.humanfactor.emf.vernacular.app.codegen.IconsGeneratorAdapterFactory` and the project type
  `com.humanfactor.emf.vernacular.app.codegen.IconsProject`, as Librarian's
  [example](https://github.com/sdybiec/vernacular/tree/main/examples/modelforge-librarian) does. It
  uses the model files in the `model` folder of the generated application.
- **From code**, with the bundle `com.humanfactor.emf.vernacular.icons`, which needs no Eclipse:

    ```java
    IconSet icons = IconSet.load(List.of(LibraryPackage.eINSTANCE), URI.createFileURI("model/library.vernacular"));
    icons.addDesigns();
    icons.save();
    ```

### Icons from a library

An icon that somebody else drew can be used too. The workbench's
[icon library](workbench.md#the-icon-library) copies it into the `icons` folder and records where it comes from:

```xml
<icons name="Loan" image="icons/calendar.svg">
  <icon>
    <library path="font-awesome/objects/calendar.svg" source="Font Awesome 4.6" license="OFL-1.1"/>
  </icon>
</icons>
```

The generator leaves the image alone. It writes `icons/icon-licenses.txt`, which lists each such icon with
its source and license, so you can ship it with the application.

In code, `IconLibrary` reads a folder of SVG icons and its registry, and `IconSet.addImage` and
`IconSet.use` give something one of its icons.

### Keeping them current

Commit the SVG files, and add a test that fails when they are out of date:

```java
assertEquals(List.of(), IconSet.load(packages, files).check());
```

It lists classes and groups without an icon, mistakes in designs, designs whose class or reference is gone, and images that
are missing or don't match their design. Run the test with
`-Dcom.humanfactor.emf.vernacular.icons.update=true` to write them instead. Two things to know:

- Tycho starts the tests in a Java process of their own, which gets only the properties that
  `systemProperties` of `tycho-surefire-plugin` names, so name this one there.
- Don't run it inside the application. A model file with an image that is missing is a mistake, and the application
  may not start to have it written. The check needs only the model and the `icons` bundle.

In the IDE, the Problems view warns of the same two things while you work, in an application that has at least one
icon design: a class or group that shows no icon, and an image that isn't as its design says, such as after
the file was edited as text. **Generate Icons** in the [icon designer](workbench.md#the-icon-designer) puts both right.
A class that shows its superclass's icon isn't reported, though the test above lists it.

### An example: Librarian's icons

[Librarian](../librarian.md) has a set of its own. To make one like it in the
[workbench](workbench.md#the-icon-designer):

1. **Generate Icons** gives the classes and groups letters, in the colors of ColorBrewer's Dark2.
2. Replace the [palette](workbench.md#the-palette). Librarian has five colors with names of its own: `leaf`, `ink`,
   `amber`, `plum` and `brick`.
3. Give each class a picture and a shape: a library is a building on a pentagon, a writer a
   person on a circle, and a book a book on a hexagon. They differ in shape as well as in color, for people who
   don't tell the colors apart.
4. Leave the groups and partitions generated. **Generate Icons** again gives them their class's picture and color.
5. Add an **Icon** to a decorator, an action and a diagram tool with **New Child**. Librarian has a question mark on books
   without an author, a flask for File Under Science and a pencil for the Author line.
6. Save, and commit the images.

This is a class, and a group that follows its member's class:

```xml
<icons name="Library" image="icons/Library.svg">
  <icon margin="4.0">
    <shape kind="pentagon" fill="leaf"/>
    <figure figure="fontawesome/building"/>
  </icon>
  <features name="writers" image="icons/Library-writers.svg">
    <icon generated="true">
      <shape kind="square" fill="ink"/>
      <figure figure="fontawesome/user"/>
    </icon>
  </features>
</icons>
```

`LibrarianIconsTest`, in Vernacular's icon tests, fails when the committed images are out of date.
The browser version shows the same files.

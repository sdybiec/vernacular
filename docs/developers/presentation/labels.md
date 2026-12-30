# Labels

An EClass's `label` annotation is a template such as `{title}[ by {author}]`. `{author}` is
shown as the author's own label, `{books#}` counts a list, and `[...]` is left out when a value
in it is empty. `{^.name}` shows the container's name, with the same paths as `dependsOn`
below. Subclasses inherit templates. Labels refresh when anything they show changes,
including another object's label, once per command however much it changed.

Templates can style their text: `<bold>{title}</bold>[ <qualifier>by {author}</qualifier>]`.
The styles are `bold`, `italic`, `qualifier`, `counter` and `decorations`, the last three
being [colors](#colors) for qualifiers, counts and decorations. Bold and italic nest; a
color can't be combined with another style. The navigator, the selection views and the
tables' label column show the styles; anything that wants plain text gets the text without
the tags. Write `\<` for a `<` that is followed by a letter.

A label a template can't express is computed in code, with the paths it reads, so that it
still refreshes when they change:

```java
presentation.label(BOOK, book -> book.getPages() > 500 ? book.getTitle() + " (long)" : book.getTitle(),
        "title", "pages");
```

Paths go down to children (`books.due`), up to ancestors (`^(Library).name`, `^*.name`),
along any other reference, and [back along one](behavior.md#what-refers-to-an-object) (`~item`, the
loans of a book). A path that code reads but doesn't declare leaves a label out of
date. A test can look for those: `RefreshCheck` changes each value of a sample model in turn,
works every label, icon and decorator out again, and reports each one that changed without a
refresh:

```java
assertEquals(List.of(), new RefreshCheck(document.getLabelAdapterFactory(),
        document.getEditingDomain()).checkEveryChange());
```

The function returns a `String`, or EMF's `StyledString` for a styled label. Code wins over the
Vernacular model file, and the file over annotations.

In Eclipse, the workbench's [label composer](workbench.md#the-label-composer) shows what a template comes to while you type it.

## Tooltips

A class's `tooltip`, in the Vernacular model file, as an annotation or in code, is the text
shown when the pointer rests on one of its objects in the navigator, the selection views or
a table's label column. It is a template like a label, or a function:

```java
presentation.tooltip(BOOK, "{title}[, ISBN {isbn}]");
presentation.tooltip(LOAN, loan -> "Due " + format(loan.getDue()), "due");
```

Tooltips are computed when they are shown, so they never need refreshing. Subclasses inherit
them, and a function that returns `null` shows none.

## Colors

On the desktop, the colors of a label's styles have a value for Eclipse's light themes and one for its dark theme, which can be read on both.
`ModelColors` names them, and the color of errors in what is typed. Use them in views of your own too:

```java
text.append("  not lent yet", ModelColors.QUALIFIER_STYLER);
message.setForeground(ModelColors.get(ModelColors.ERROR));
```

`ModelColors` also names a diagram's canvas, nodes, text and lines; [what a diagram declares](diagrams.md#colors-and-the-dark-theme) comes first.

Users find them under **Vernacular** in the workbench's **Colors and Fonts** preferences. An application without Eclipse's themes gets the
light values, or the dark ones where the system is dark. Viewers with a `ModelLabelProvider` draw their labels again when the theme changes.

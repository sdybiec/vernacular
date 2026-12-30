# Accessibility

What can be done with the keyboard alone, what is checked, and what a person still has to try with a screen reader. The first
sections are about applications in the browser, whose target is WCAG 2.2, level AA. For the others, see
[On the desktop](#on-the-desktop).

## With the keyboard

Tab moves between the menu bar, the views and the fields. Inside a view, the arrow keys, Home and End move.

| Where | Keys |
|---|---|
| Menu bar | Left and Right between menus, Down or Enter to open one, Escape to close it |
| Navigator | Right expands and Left collapses, Enter chooses, Shift+F10 opens the menu, Delete deletes |
| Tables | Up from the first row reaches the headers, where Enter sorts; Enter or F2 on a cell edits it, Space chooses its row |
| A cell being edited | Enter keeps the value, Tab keeps it and moves on, Escape gives it up |
| A field with many choices | Type part of the name, or Down for every choice; Up and Down move, Enter picks, Escape closes the list |
| Diagrams | Arrow keys move through the nodes and then the lines, F2 renames, Shift+F10 opens the menu |
| Anywhere | Ctrl+Z, Ctrl+Y, Ctrl+X, Ctrl+C, Ctrl+V, Ctrl+S, Ctrl+O and Ctrl+F, as the menus show |

Everything that can be dragged can also be done without dragging, with keys or with clicks:

- **Moving, copying or linking an object.** Choose **Move To…** in its menu or in Edit. Then go to the row where it should go,
  in any tab, and press Enter or click it. A menu offers what can be done there, such as *Move Here* or *Move After Darwin*.
  If nothing can, the status line says why. Escape cancels.
- **Moving a node in a diagram.** Choose **Move Node…** in its menu, then press the arrow keys (with Shift for a finer step) and
  Enter, or click where it goes. Escape puts it back.
- **Drawing a line.** Choose its tool in the palette, press Enter on the node where it starts, then on the one where it ends.
- **Moving a line's end.** Choose **Move Start…** or **Move End…** in the line's menu, then the node.

## What is checked

The tests run on every change, in Chromium:

- **[axe-core](https://github.com/dequelabs/axe-core)** looks for what breaks WCAG's rules in Librarian's views, menus and
  dialogs, in the light and the dark theme. A violation fails the build.
- **A keyboard test** makes, edits, moves and deletes books, resolves a conflict, and draws a line in a diagram, without a
  pointer. It fails if the focus can't be seen.

An application's own pages, icons and colors aren't part of these tests. An application that changes the colors should check their contrast.

## On the desktop

Desktop applications use the system's own controls, so screen readers can read them. Every control in Vernacular's views, editors, wizards
and dialogs has a name, and the tests fail on one without. A form's field also says what is wrong with its value. A diagram tells a screen reader its nodes,
what each is connected to, and its lines.

Everything can be done without a pointer:

| Where | Keys |
|---|---|
| Navigator | Right expands and Left collapses, Enter opens, Shift+F10 opens the menu, Delete deletes; Ctrl+Page Up and Ctrl+Page Down change the tab |
| Tables | Arrow keys move through the cells, Enter edits one |
| Diagrams | Arrow keys move through the nodes, / goes to a node's lines, F2 renames, Shift+F10 opens the menu |
| Palette | Up and Down move through the tools, Enter picks one, Tab goes to the diagram |

- **Moving, copying or linking an object.** **Move To...** in its menu or in Edit works as [in the browser](#with-the-keyboard): go to the row
  where it should go, in any tab, and press Enter or click it, then choose from the menu. Escape cancels.
- **Creating in a diagram.** Pick the palette's tool, then press Enter on the node it goes in, or in the diagram itself.
- **Drawing a line.** Pick its tool, press Enter on the node where it starts, then on the one where it ends. **Move Start...** and **Move End...**
  in a line's menu move an end to another node.
- **Moving a node.** Choose **Move Node...** in its menu, press the arrow keys (with Shift for a finer step), then Enter. Escape puts it back.
- **A table's columns.** **Column** in a cell's menu sorts by its column, moves it left or right, and makes it wider or narrower.
- **Conflicts.** **Keep Mine** and **Keep Theirs** choose for the objects selected in the list.

A test does this in Librarian on every change. **No one has tried the desktop with a screen reader yet**, and the tests run on Linux only. The steps to try are
[below](#on-the-desktop-with-a-screen-reader).

## What to try with a screen reader

A tool can't tell whether what a screen reader says makes sense. **None of the steps below has been tried yet**, in the browser or on
the desktop, with any screen reader.

### In the browser with a screen reader

These steps use [Librarian on this site](../developers/librarian.md#try-it-in-your-browser). Try them with NVDA on Windows, in Firefox or
Chrome, and with VoiceOver on a Mac, in Safari.

| Step | What you should hear |
|---|---|
| Tab to the menu bar, open **Edit** | The menu's name, then each item, and which ones are unavailable |
| Tab to the navigator, go to **Holdings**, expand a letter | The tab and that it is selected; each row's name, level, and whether it is expanded |
| Go to a book in the table, then move across its cells | The column's name with each value; which cells are read-only |
| Go up to a header and press Enter twice | The column and its sort order, changed each time |
| Edit **Pages** in a cell, type `many`, press Enter | That the value is invalid, and why |
| In the form, give a book another book's ISBN | The warning, along with the field |
| In a library with over 200 writers, type part of a name in a book's **Author** | That a list opened, each choice as you move to it, and how many more there are |
| Choose **Move To…** for a book, then a writer in **People** | The request to choose a place, then the choices there |
| Choose **New Book** from a letter's menu, and finish | The dialog's name, each field's label, and where the focus goes afterwards |
| Open the diagram and move through it | Each node's name and what it is connected to; each line's two ends |

### On the desktop with a screen reader

These steps use Librarian, started from Eclipse with `Librarian.launch` ([Working in Eclipse](../contributing/eclipse.md)). Start the screen
reader first. Try them with NVDA on Windows, VoiceOver on a Mac, and Orca on Linux.

First choose File > New, and add a writer and two books.

| Step | What you should hear |
|---|---|
| Open the **Edit** menu and move through it | Each item, its shortcut, and which ones are unavailable |
| Go to the navigator, change to **Holdings**, expand a letter | The tab's name; each row's name, and whether it is expanded |
| Select a book and go to the **Form** view | Each field's name, then its value |
| Give a book a second book's ISBN | The warning, along with the field |
| Choose **Open in Table**, move across a book's cells, press Enter on one | The column's name with each value, then the editor and its value |
| Go to the **Model Problems** view | Each problem's description, and the object it is about |
| Choose **Move To...** for a book, then a writer in **People** | The request to choose a place, then the choices there |
| Choose **New Book** from a letter's menu, and finish | The dialog's name, each field's name, and where the focus goes afterwards |
| Choose Window > Open Diagram, and move through it | Each node's name and what it is connected to; each line's two ends |
| Go to the diagram's palette and pick a tool | Each tool's name, and the one picked |

## What to look at in the dark theme

The tests measure the contrast of Vernacular's own colors in both themes, on Linux. **No one has looked at the dark theme on Windows or macOS
yet.** In Librarian there:

| Step | What you should see |
|---|---|
| In Window > Preferences, on Librarian's page, set **Theme** to **Dark** and apply | Every open view, toolbar and menu turns dark, with nothing left white |
| Open the form, a table, the New Book wizard and a confirmation, such as deleting a book | Text, field borders, check boxes and the selected row can be told apart |
| Leave a book without an author, and give another a wrong ISBN | The marks on icons, and the errors in the form and Model Problems, can be read |
| Open the diagram and pick a tool in its palette | The nodes, their text, the lines and the picked tool can be read |
| Set **Theme** to **System**, then change the system between light and dark | The application changes with it, without a restart |
| Quit and start again with **Dark** chosen | The window is dark from the start |

## Reporting a problem

If something is missing, unclear, said twice or can't be read, [open an issue](https://github.com/sdybiec/vernacular/issues) with the step, the
system, and the screen reader or browser you used. If a step works, that is worth reporting too, since no one has tried it.

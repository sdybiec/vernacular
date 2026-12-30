# Names for screen readers

A screen reader says a control's name when it gets the focus. SWT takes the name from the control's own text, or from a
label, but only if the label comes right before the control in the same composite. A table, a tree, or a text with a button beside it
has none by itself.

Vernacular names everything it makes: a form's fields and the buttons beside them, table cells while they are edited, the
navigator's tabs, the views, dialogs and wizards, and a diagram's nodes and lines. In a form, a field's problem is its description, so it is
read out with the field.

## Naming your own controls

In your own views and dialogs, use `ControlNames`:

```java
Table books = new Table(parent, SWT.BORDER);
ControlNames.set(books, "Overdue Books");

// A text with a "..." button beside it: "Due", and "Due: Pick a day" from the button's tooltip.
ControlNames.setAll(composite, "Due");

// Asked for each time, for a name or description that changes.
ControlNames.set(preview, () -> "Cover of " + title());
ControlNames.describe(isbn, () -> problem);
```

A value editor of your own that Vernacular shows in a form or cell gets the feature's name without this.

## Checking them

`NameCheck` finds the controls without a name, for your tests:

```java
assertEquals(List.of(), NameCheck.unnamed(shell));
```

To check everything a test opens, start watching before and finish after. A view or dialog that closes in between is checked as it closes:

```java
private NameCheck names;

@BeforeEach
void watch() {
	names = NameCheck.watch(Display.getCurrent());
}

@AfterEach
void everyControlHasAName() {
	assertEquals(List.of(), names.finish());
}
```

It leaves out what was open before, and a few things that are Eclipse's own: the window's toolbars and status line, the list of suggestions
below a text, and Eclipse's list dialogs.

`NameCheck` asks what SWT would tell a screen reader. It can't tell whether the name makes sense, or what a particular screen reader
does with it. The [user guide](../../guide/accessibility.md#what-to-try-with-a-screen-reader) has steps to try with one.

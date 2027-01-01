# Grouping and partitioning

These tree nodes are not part of the model. A user can still use them as normal: New Child,
paste, drag and drop, and delete on a group or partition all act on the owner's reference, as
one undoable command.

In Eclipse, the workbench's [navigator designer](workbench.md#the-navigator-designer) sets groups, partitions and order on the
navigator as it will look.

**Group references** (`true` / `false`) puts all of a reference's elements under an
intermediary tree node. A Library might contain two separate containment lists, writers and
books. Shown directly under the library, the two kinds are mixed together. Intermediary
"Writers" and "Books" nodes act as virtual folders in the tree, without UI-only classes in the
domain model.

- `group` on a many-valued containment EReference: `true`, `false`, or the node's name.
- A name with a brace in it is a [label template](labels.md) on the object that has the reference, so a group can say
  what it holds: `Books ({books#})`, or `Books[ ({overdueCount} overdue)]`, where `overdueCount` is a derived value of
  the library. A part in square brackets is left out when a value in it is missing, but zero is a value: to say nothing
  when no book is overdue, let `overdueCount` be null then. The label refreshes when what it shows changes. New Child
  menus, which name a group without its objects, use the reference's name for one with a template. In code, it's
  `presentation.group(LIBRARY__BOOKS, "Books ({books#})")`.
- A group's icon can have [decorators](icons.md#icons-and-decorators), with conditions on the same object.
- When a reference doesn't say, its class decides (`groupReferences` on the EClass). Without
  that setting, references are grouped when the class has more than one containment reference
  and at least one of them is many-valued.
- An object's New Child menu offers everything its groups do, named by class. Where two references take the
  same class, the group's name is added: "Entry (Retired)".

**Hide empty groups** (`hideEmptyGroups` on the EClass, or `hideEmptyGroups="true"` on the class's `navigation`
in a model file) leaves a group out of the tree while it has nothing to show, which helps when a class has many
lists and most are empty. It is off by default, and subclasses inherit it. In code, it's
`presentation.hideEmptyGroups(LIBRARY, true)`.

- A group appears with its first object. Create that object from the owner's New Child menu, or drop it on the owner.
- A group whose objects are all filtered out has nothing to show either.

**List partitioning** (none, fixed size, classifier) splits a many-valued list into
sub-groups, each under its own intermediary tree node. Use the `partition` annotation on the
EReference:

| Value | Behavior |
|---|---|
| `none` | EMF's default: no intermediary nodes (the default) |
| `size:50` or `50` | Fixed size: buckets of at most 50 elements ("1–50", "51–100", …), once there are more than 50 |
| `classifier:ID` | A Java `PartitionClassifier` decides the possible partitions and which elements belong in each |

```java
presentation.classifier("decade", new PartitionClassifier() {
    public List<?> getPartitions(Context context, List<? extends EObject> books) {
        return decadesOf(books);     // the partitions, in order; an empty list means none
    }
    public Object classify(Context context, EObject book) {
        return decadeOf(book);       // null, or an unlisted key: shown after the partitions
    }
});
```

`PartitionClassifier.byFirstLetter(n)` is built in. It is registered as
`classifier:firstLetter`, and its partitions use the labels the tree shows. A letter with an accent goes under the one without, unless the
user's language has them as two letters: "Émile" is under E, and "Ångström" is under A in English and after Z in Swedish.

With thousands of values, a change moves only the rows it affects, if the classifier's answers depend on nothing but the
values' labels. A classifier of your own that is like that says so by returning `true` from `isByLabel()`; any other is asked about every value again after
each change. In the browser, a classifier lists what it reads besides the label in `paths`, such as `["year"]`, or `[]` for nothing.

## Feature maps

A feature map keeps several lists in one order. A library's `books`, for example, can hold the values of
`borrowedBooks` and `returnedBooks`. Vernacular shows the lists, and the map only on a form that names it:

- Each list is grouped, partitioned, put on a navigator tab, created in, dropped on and deleted from
  like any other containment reference. Dropping a book on the other list moves it there.
- A form can show the map as **one list in its one order**, if the form names it, as in `items` for a reading list that
  mixes `books` and `recordings`. Its field shows the values of every list, and its
  [dialog](properties.md#editing-a-list-of-values) orders, adds and removes them. This works for a map whose lists
  refer to objects without containing them, or hold enumeration values. A form that doesn't name the map shows its lists.
- The map itself isn't a column or a Find result, and a wizard can't name it.

Ecore marks such lists `derived`, but Vernacular doesn't treat them as computed, since users change them.

Two limits come from the libraries underneath:

- **Slow opening of large files.** EMF finds each reference such as `//@returnedBooks.4404` by counting through
  the map. A library of 22,565 books took 6 to 8 seconds to load, against 0.3 seconds or less with an
  ordinary `books` list. IDs (`xmi:id` or an ID attribute) avoid it, and the browser isn't affected.
- **Not in CDO.** A CDO server can't store a feature map ([Shared models](../application/shared-models.md)).

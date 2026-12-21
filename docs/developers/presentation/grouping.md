# Grouping and partitioning

These tree nodes are not part of the model. A user can still use them as normal: New Child,
paste, drag and drop, and delete on a group or partition all act on the owner's reference, as
one undoable command.

**Group references** (`true` / `false`) puts all of a reference's elements under an
intermediary tree node. A Library might contain two separate containment lists, writers and
books. Shown directly under the library, the two kinds are mixed together. Intermediary
"Writers" and "Books" nodes act as virtual folders in the tree, without UI-only classes in the
domain model.

- `group` on a many-valued containment EReference: `true`, `false`, or the node's name.
- When a reference doesn't say, its class decides (`groupReferences` on the EClass). Without
  that setting, references are grouped when the class has more than one containment reference
  and at least one of them is many-valued.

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
`classifier:firstLetter`, and its partitions use the labels the tree shows.

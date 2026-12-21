# Icons and decorators

A class's `image` replaces the item provider's icon for the class and its subclasses. In the
Vernacular model file and in annotations it is a path relative to the file, or a URI; in code
it is anything EMF's image registry accepts, or a function:

```java
presentation.image(BOOK, Library.class.getResource("icons/book.png"));
presentation.image(LOAN, loan -> loan.isRenewal() ? renewalIcon : null, "renewal");
```

A function that returns `null` leaves the item provider's icon.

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
  or `false`.
- `any loans: overdue`: some object a path reaches meets one of the conditions above, so a
  library can show that one of its books has a problem.

Paths are model paths, so `author.name`, `^.open` and `books*` work too, and icons refresh
when anything on them changes. In the Vernacular model file:

```xml
<classes name="Book">
  <decorators condition="no author" image="icons/no-author.png" corner="bottomRight"/>
</classes>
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

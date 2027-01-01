# Example: Athenaeum

Athenaeum runs a public library: books and recordings, writers, borrowers, staff, branches and loans. It is larger than
[Librarian](librarian.md) in every way. Its model has four packages, its data can have 33,900 objects, and it was designed in
[the workbench](presentation/workbench.md). This page follows its design from the model to the desktop and the browser.

[Open it in your browser](#on-both-platforms), with a small library.

| Where | What |
|---|---|
| `examples/com.humanfactor.emf.vernacular.examples.athenaeum.model` | The model, its generated code, its four model files and icons, and a script that makes data |
| `examples/com.humanfactor.emf.vernacular.examples.athenaeum` | The desktop application |
| `web/examples/athenaeum` | The browser application |

## 1. A package for each context

A catalog, a membership desk and a loan desk use the same words for different things. To a cataloger a book is a title and a writer; at the
loan desk it is one copy with a barcode. Each of these *bounded contexts* has a package of its own:

| Package | Classes | Refers to |
|---|---|---|
| `people` | Person, Borrower, Employee, and the data type Date | nothing |
| `catalog` | Work, with Book and Recording; Writer; ReadingList | `people`, since writers are people |
| `circulation` | Branch, Copy, Loan | `people` and `catalog` |
| `athenaeum` | Library, which contains everything else | all three |

References between packages go in one direction only, so `people` can be used without the others. A borrower doesn't know their loans, because
that would make `people` refer to `circulation`. Where they are needed, a path [follows the loan's reference back](presentation/behavior.md#what-refers-to-an-object),
as in `~borrower`.

Many years, page counts and playing times aren't known. Those attributes are `unsettable`, so one that nobody set is
[shown empty](presentation/properties.md#values-nobody-knows), and not as 0. A reading list keeps its books and recordings in one feature map, `items`, and its form
names that, so users see and change the one order.

What always holds is a [rule in the model](validation.md#rules-in-the-model), so every application of the model has it. This one, on Loan, reads
through two packages:

```xml
<details key="mayBeLent" value="not copy.work.referenceOnly"/>
<details key="mayBeLent.message" value="%mayBeLent"/>
```

Its message is a [key](validation.md#messages-in-several-languages), whose texts are in `circulation.properties` and, in German, `circulation_de.properties`.

## 2. A model file for each package

Each package has a [model file](presentation/model-files.md) beside it, such as `model/circulation.vernacular`. A class's settings go in its own
package's file, and the library's navigator tabs in `athenaeum.vernacular`. An application that uses only the catalog gets the catalog's names, icons and forms with it.

They were designed in this order, which suits most applications:

1. **Labels**, since everything else shows them: `{lastName}[, {firstName}]` for a writer.
2. **Tabs**, one for each context: Catalog, People and Circulation.
3. **Icons**, with one color for each kind of thing.
4. **Marks and filters** for what needs attention. A branch is marked while it has a loan that is overdue (`any loans: overdue`), and
   Hide Returned Loans leaves the rest.
5. **Forms, wizards and tables.** A wizard asks only for what a new object needs, and the form shows the rest.
6. **Actions and diagrams**: Block and Unblock for borrowers, and who manages whom.

## 3. What needs code

Most of the application is in its model and model files. One class on the desktop, `Athenaeum`, and one script in the browser, `behavior.ts`, have the rest:

| What | Why it can't be in a file |
|---|---|
| A loan starts today and is due in 21 days | It reads the calendar |
| A loan offers only copies of its branch that can be lent, and borrowers who aren't blocked | It chooses among other objects |
| A loan isn't due before it was borrowed; if it is, a [quick fix](validation.md#quick-fixes) gives it 21 days | It counts days |
| Return and Renew | They set a day that depends on today |
| Works dropped on a reading list are added to it, and on a writer become theirs | What a drop means is the application's to say |
| A copied borrower has no card number, and a copied copy no barcode | Those name one thing |

The same rule on the desktop:

```java
Behavior.create()
    .initial(CirculationPackage.Literals.LOAN__DUE, (loan, branch) -> LocalDate.now().plusDays(LOAN_DAYS))
```

And in the browser:

```ts
Behavior.create()
  .initial(feature("Loan", "due"), () => today(LOAN_DAYS))
```

A new loan isn't in its branch until its wizard is finished. `Behavior.parentOf(loan)` gives the branch before that too, so the wizard
[offers only that branch's copies](presentation/behavior.md).

Three values are computed: a writer's `workCount`, a copy's `onLoan` and a loan's `overdue`. The desktop's generated classes compute them. The browser
reads the model without generated code, so `behavior.ts` computes them there, each with the paths it reads.

`overdue` also reads the date. A loan becomes overdue at midnight although nothing in the model changes, and both platforms
[follow the day](presentation/behavior.md#values-that-arent-in-the-model).

## On both platforms { #on-both-platforms }

The browser reads the same four `.ecore` files, model files and icons. Below is the application, with a small, made-up library that is kept in your browser's private file system.
<a href="../../demo/athenaeum/" target="_blank">Open it in its own tab</a>.

Some things to try:

- **Lend a book.** In Circulation, right-click a branch and choose New Loan.
- **Renew a loan.** Expand a branch and its Loans, right-click one that is out, and choose Renew. If it was overdue, the marks on it and on its branch go.
- **Fill a reading list.** Drag a book from Books, in Catalog, onto a reading list. Then choose the list, and Edit… beside Items to change the order.
- **Fix a problem.** Set a loan's due day to one before it was borrowed, then right-click the problem in Problems.
- **See who manages whom**, with Diagram > Open Diagram.

<iframe src="../../demo/athenaeum/" title="Athenaeum in the browser" loading="lazy"
        style="width: 100%; height: 640px; border: 1px solid var(--md-default-fg-color--lightest); border-radius: 4px;"></iframe>

To run it yourself:

- **On the desktop**, import the projects into Eclipse ([Working in Eclipse](../contributing/eclipse.md)) and launch `Athenaeum.launch`.
- **In the browser**, run `npm run athenaeum` in `web/` and serve `web/examples/athenaeum/dist/`.

## A library of any size

`data/athenaeum.py` in the model's bundle makes libraries, and the same options always make the same file. The first of these commands makes 33,900
objects, and the second a small one:

```bash
python3 athenaeum.py full.athenaeum
```

```bash
python3 athenaeum.py --books 200 --writers 60 small.athenaeum
```

[Keeping an application fast](application/speed.md) has the times measured with the large one. What Athenaeum showed to be missing in Vernacular, and what was done
about it, is in [the design](../customization.md#stage-40-a-larger-example).

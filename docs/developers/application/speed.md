# Keeping an application fast

Vernacular is measured with [Athenaeum](../athenaeum.md)'s large library: 33,900 objects, with 22,565 books in one list. These are the times on
a cloud machine with 4 cores, in milliseconds. The limit is what we aim for, and CI fails at twice the limit.

| What the user does | Limit | Desktop | Browser |
|---|---|---|---|
| Opens the document, until the navigator shows | 5,000 | 2,130 | 830 |
| Expands a list into its letters | 500 | 25 | 30 |
| Expands the largest letter, 8,000 books | 500 | 285 | 30 |
| Selects a book, until the form shows it | 500 | 120 | 60 |
| Types in a form, until the navigator follows | 100 | 70 | 80 |
| Types in a form with the table, Find and Problems open too | 100 | 55 | 90 |
| Adds a book, or undoes that | 500 | 115 | 130 |
| Changes a preference | 2,000 | 980 | not measured |
| Shows a table of every book | 500 | 175 | 40 |
| Finds text in the whole document | 2,000 | 365 | 180 |
| Finds a word that thousands of books have | 2,000 | 215 | 135 |
| Has the whole document checked | 5,000 | 390 | 370 |

A shared model is as fast, with a [CDO server](shared-models.md) 2 ms away, as in a building's network. CI checks that too, with the same limits:

| On a CDO server | Limit | Desktop |
|---|---|---|
| Opens the document, until the navigator shows | 5,000 | 2,500 |
| Types in a form, until the navigator follows | 100 | 110 |
| Finds text in the whole document, which the server searches | 2,000 | 1,390 |
| Commits a change | 500 | 105 |
| Sees another user's change, from their Commit on | 500 | 30 |

An application of this size needs nothing special. Its own code can still make it slow, in the ways below.

## Say what code reads

A change updates only what depends on it, if Vernacular knows what that is. Labels, conditions and orders in a model file say so by themselves. Code has to be told:

- **Computed values** need `dependsOn` on the desktop, and the paths after the function in the browser
  ([Behavior](../presentation/behavior.md)).
- **Labels, orders and classifiers in code** take the paths they read too. In the browser, a long list ordered or partitioned by code that
  doesn't name them asks about every value after each change.

## Keep what runs for every object short

A label, a decorator's condition, a filter and a rule run for every object of a list or document.

- **Don't search the document in them.** A copy that looks for itself among all loans makes 2,000 copies go through 1,200 loans each. Follow a
  reference back with [`~`](../presentation/behavior.md#what-refers-to-an-object), as in `~copy.returned`, which keeps an index.
- **Prefer a short path.** `^(Library).loans.item` depends on every loan, so each new loan changes every book.

## Split long lists

- **Partition a list** that can grow past a few hundred, by first letter or by code ([Grouping](../presentation/grouping.md)). It is for people more than for speed:
  nobody looks through 8,000 rows.
- **Don't keep a very long list in a feature map.** EMF takes seconds to open one of that length ([Feature maps](../presentation/grouping.md#feature-maps)).
- **Narrow the choices of a reference.** A field with more than 200 choices becomes one that searches as the user types
  ([Many choices](../presentation/properties.md#many-choices)), but the list is still worked out when the user opens it.

## Measure your own

Make a document as large as your users will have, and time the steps in the table with it. Athenaeum's measurements can serve as a pattern:

- **Desktop:** `SpeedTest`, in `tests/com.humanfactor.emf.vernacular.examples.athenaeum.ui.tests`. Its `LibraryServer` runs a CDO server and adds a network's delay.
- **Browser:** `web/test/speed/`, run with `npm run test:speed`.

Time a step until the screen shows its result, not until the command returns, and repeat it: the first time includes loading code.

# Finding

Edit > Find (Ctrl+F) asks what to find, in the whole model or only in the selected object, and
lists the matches in the Find view, which stays open. Opening a match selects and reveals it in
the navigator, switching to the tab that shows it.

- **Text** is found, ignoring case, in each object's label and in its attribute values. The view
  says where each match is: "Label", or the attribute's display name.
- **A condition** is written as decorators write it, such as `not lost` or `any books: overdue`.
  It's read against each object's class, and objects it doesn't apply to are skipped. If it
  applies to nothing, the view says why.

The search is headless, so code and tests can use it too:

```java
FindResult result = document.getFinder().find(library, FindQuery.text("dune"),
        document.getLabelAdapterFactory());
result.matches();                       // in tree order, each with where it matched
FindQuery.matching(book -> isOverdue(book));   // a condition in code
```

A search provider adds matches the built-in search can't see, such as values computed or kept
outside the model. Its matches come after the built-in ones, each object once:

```java
document.getFinder().addProvider((scope, query) -> catalog.lookUp(scope, query));
```

`DocumentActions.find(query, scope)` runs a search and shows it in the Find view, and
`Interaction.askFind` can be replaced to ask another way.

**On a shared model**, Find asks the server for the objects that could match, and checks only
those, so it doesn't load the whole model. It runs as an OCL query (Bindery's server queries),
which sees uncommitted changes. Matches then come in no particular order, and the Find view
notes what the server couldn't search:

- **Text** is matched on the server in text attributes. The server can't compute labels, or
  show numbers and enumerations as the user sees them, so those are searched only in objects
  already loaded. A password's text is never matched, though the server sees it.
- **A condition** runs on the server where it can be written in OCL. A part that can't, such as a
  `^`, `~` or `*` step or a derived feature, is checked here on the objects the server found. A
  preference is read here.
- **A condition in code** (`FindQuery.matching`) is searched here, loading everything, as is any
  search when the server can't run queries. The view says so.

The server needs CDO's OCL query handler (`org.eclipse.emf.cdo.server.ocl`). `QuerySearch` does
this for every document whose engine runs queries, and `Finder.setServerSearch` replaces it.

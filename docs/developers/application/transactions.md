# Transactions

A document can keep its model in a transactional editing domain from EMF Transaction, for
diagrams over the same model (Sirius and GMF need one), background jobs that read or change it,
or validation that rolls back a bad change. Batching notifications per command doesn't need it:
every document already does that ([Once per command](../../developers/presentation/behavior.md#once-per-command)). Add the optional
`com.humanfactor.emf.vernacular.transaction` bundle, from the `com.humanfactor.emf.vernacular.transaction.feature` feature,
which brings EMF Transaction, EMF Validation and EMF Workspace from the Eclipse release, and set the domains
before a model opens:

```java
document.setDomains(new TransactionalDomains());
```

Everything else works as without transactions:

- Commands run in the stack's transactions; Undo, Redo, dirty state and saving are unchanged,
  partitioned models included.
- `getModelAccess()` is a `TransactionalAccess`, which may be used from any thread:
  `execute` runs a command in a transaction, `change` makes a change without undo in a write
  transaction of its own, and `read` reads in a read-only one. A change outside a transaction is
  refused, as EMF Transaction refuses it.
- A behavior's reactions run as triggers: they join the transaction, and one Undo takes back
  a change and its reactions. Undo names the change, not its reactions.
- Validation on commit is off: Vernacular's validation runs after each change and reports
  problems, as without transactions. `new TransactionalDomains().setValidateOnCommit(true)`
  turns on EMF Transaction's, so a change that breaks an error-level live constraint of EMF
  Validation is rolled back.
- Bindery's own changes when it creates, opens, saves and closes a model run in a write
  transaction without undo, triggers or validation.
- Workbench undo is off. `new TransactionalDomains().setWorkbenchUndo(true)` puts each
  document's commands into the Eclipse operation history through EMF Workspace, which the
  feature also brings: a history shared with operations that aren't EMF commands, such as a
  GMF diagram's. Each document has one undo context, `TransactionalDomains.getUndoContext(document)`,
  and no limit. Undo and Redo work as before, and the workbench's own undo handlers can use
  the context; an undo made through the history updates the document's dirty state.

`ModelJobs` runs reads and commands in a background job when the document's access is
thread-safe, and on the calling thread otherwise, and hands the result to a callback on the
executor given, such as the display's `asyncExec`. Edit > Find uses it, so with transactions a
search runs in the background:

```java
ModelJobs.read(document, "Count books", () -> books(document.getRoot()).size(),
        display::asyncExec, count -> label.setText(count + " books"));
```

Another `DocumentDomains` can supply other kinds of domain: it makes the command stack, the
domain, the model access and how reactions run. `ModelDocument.setDefaultDomains` sets the
domains of every document created after it. Without code, the system property
`vernacular.domains` does the same once the transaction bundle starts: `transactional`, or
`workbench` for workbench undo too. Librarian reads it, so `-Dvernacular.domains=workbench`
runs Librarian with transactions.

# The application

A Vernacular application is a few subclasses and their registrations:

```java
public class LibraryApplication extends ModelApplication {
    static final ModelDocument DOCUMENT = new ModelDocument(LibraryPackage.Literals.LIBRARY,
            new PresentationAdapterFactory(new LibraryItemProviderAdapterFactory(), Presentation.fromAnnotations()),
            DeletionRules.fromAnnotations());

    @Override
    protected ModelWorkbenchAdvisor createAdvisor() {
        return new ModelWorkbenchAdvisor(DOCUMENT, "Librarian", LibraryPerspective.ID, List.of("library"));
    }
}

public class LibraryPerspective extends ModelPerspective {
    @Override
    protected String getNavigatorId() {
        return LibraryNavigator.ID;
    }

    @Override
    protected List<String> getBottomViewIds() {
        return List.of(ProblemsView.ID);
    }
}
```

The window shows the model's name in its title, with a star while there are unsaved changes:
- The File menu has New, Open, Close, Save, Save As and the last four models opened.
- The Edit menu's Undo, Redo, Cut, Copy, Paste and Delete act in the navigator or the active
  table.
- New, Open, Close and exiting ask about unsaved changes first.

An application has one document. For views in a workbench where several are open at once, see
[Several documents in one window](navigator.md#several-documents-in-one-window).

`DocumentActions` asks its questions through an `Interaction`. Tests can answer them, and so
can a front end that has no file dialogs.

## Reporting a problem

An error that is logged, such as an exception nobody caught, puts a line in the main window's status line. **Help > Report a Problem...** then
shows a report: the session's errors, the last things done, what is open, and the exact versions. The user adds what happened, can change or leave out any part, and
saves it as a text file or copies it. Nothing is sent, unless you name a server:

```java
reports.setServer(URI.create("https://example.org/reports/"));
```

The report then has a **Send** button too. What is sent is what the user sees, once they press it. It is tried again by itself while the server can't be
reached, and **Reports Sent...** lists what waits, what was sent and what is fixed. Vernacular has no server of its own: the
[design](../../problem-reports.md#the-exchange) describes what yours has to answer. It also needs a page `about` beside the reports that says who reads
them and how long they are kept. Without a key in the application, anyone can send it something, so it has to set limits.

What Vernacular gathers has no values from the model: an action is `Set Book.title`, without the title. Error messages can hold names, and the
end of the error log too, so the user sees the report first, and the log is left out unless it is ticked. Mark what is about people [private](../presentation/behavior.md#private-features),
and the values the open model has for it are masked in both, and in your own parts: `[Person.lastName]`. That makes the report quicker to
check, and doesn't replace checking it: a name typed another way stays in.

Add your application's own parts, or take some out, once the workbench has started:

```java
ProblemReports reports = ModelWorkbenchAdvisor.getRunning().getProblemReports();
reports.addContributor(report -> report.put("loans", "Loans desk", "Scanner: " + scanner.getState(), true));
reports.getRecentActions().add("Scanned a card"); // not whose
```

Pass `false` for a part that can be private, so that it is left out at first. A contributor that throws doesn't stop the report.

A report can offer a copy of the model, which the user has to tick. The report is then saved as a zip file. Private values in the copy are replaced by invented
ones of the same kind, unless the user chooses the real ones: the same value gets the same other one, a text keeps its length and a date its year.

```java
ModelCopy copy = ModelCopy.of(document.getRoot(), document.getPresentation())
        .leaveOut(LibraryPackage.Literals.MEMBER__PASSWORD);
reports.addContributor(report -> report.attach("copy", new ReportAttachment() { // title, file name and description
    @Override
    public byte[] write(boolean invented) throws IOException {
        return copy.toBytes(invented, URI.createURI("copy.library"));
    }
}));
```

Only what is marked private is replaced, and full names and addresses that also stand in other texts. If a feature holds a file or something compressed,
name it with `leaveOutOfInvented`. A reader who knows the people can still recognize them by what isn't private, so say so in the description.

While users mustn't be distracted, such as while something is being timed, call `reports.setHeldBack(true)`: the status line stays as it is,
and shows the note after `setHeldBack(false)`.

To take something else out of every part, such as a password, add a filter. It changes the errors, the error log and your own parts, last of all:

```java
reports.addFilter(text -> text.replaceAll("password=\\S+", "password=[removed]"));
```

A workbench application that isn't built on `ModelWorkbenchAdvisor` can have the same reports from the bundle `com.humanfactor.emf.vernacular.report`, which
needs only the Eclipse workbench. Make a `ProblemReports` in your own workbench advisor, call `start` as it initializes, `watchCommands` before startup and `stop`
after shutdown, show `getNotice()` where your users look, and call `open` from a command.

When the windows don't answer for ten seconds, that counts as an error too, once they answer again. After a session that didn't end normally, such as a
crash, the next one says so, and its report has the last session's last actions and errors. Neither is noticed when the application is started
from the IDE: call `reports.watchSession(folder, SessionWatch.PATIENCE)` to try it there.

An error that you show in a dialog without logging it isn't noticed: log it too. To have no reports at all, override
`ModelWorkbenchAdvisor.reportsProblems()`.

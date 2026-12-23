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

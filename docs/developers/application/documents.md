# Documents

A `ModelDocument` is the open model file, stored through [Bindery](https://github.com/sdybiec/Bindery):
the navigator, editors and actions all show it. Each model it opens gets its own editing domain
and command stack, which the navigator, editors and their menus pick up when the model changes.

```java
ModelDocument document = new ModelDocument(LibraryPackage.Literals.LIBRARY, adapterFactory,
        DeletionRules.fromAnnotations());
document.addListener(listener);         // opened, saved, closing, closed, dirtyChanged
document.setWarningHandler(handler);    // answers Bindery's questions, such as replacing a file
document.open(uri);                     // if it fails, the current model stays open
document.save();
```

A new model is stored as soon as it is created, so it starts clean. Bindery asks before it
replaces a file that is already there (EDOC-103), and before it upgrades a model saved with an
older version (EDOC-202). In the application, `DocumentActions` answers with Bindery's own
dialogs; without a handler, every such question cancels its action. If an open or Save As
fails, the current model stays where it was.

`document.enableValidation(validator)` validates every model the document opens. The navigator
and table editors then show problem overlays, and the Model Problems view lists the problems of
whichever of them is active. Opening a problem selects its object, switching the navigator to
the tab that shows it.

## Before saving

A save participant runs before each save, by Save or Save As. It can refuse the save, warn and
let the user decide, or make changes, such as stamping when the model was changed, so that they
are saved with it:

```java
document.addSaveParticipant(new SaveParticipant() {
    @Override
    public SaveCheck check(ModelDocument d) {
        return books(d).isEmpty() ? SaveCheck.warn("The library has no books.") : SaveCheck.OK;
    }

    @Override
    public Command beforeSave(ModelDocument d) {
        return SetCommand.create(d.getEditingDomain(), d.getRoot(), LAST_CHANGED, Instant.now());
    }
});
document.setRefuseSaveWithErrors(true);  // no save while validation finds errors
```

- Every participant is checked first. If any refuses, nothing is saved, and `save()` returns an
  error listing each reason.
- Warnings go to the document's save confirmer, which says yes unless one is set. In the
  application, `DocumentActions` sets one that asks "Save Anyway?" through `Interaction`. If the
  user says no, `save()` returns `CANCEL` with the code `ModelDocument.SAVE_DECLINED`, and
  nothing changes. If yes, the model is saved and
  `save()` returns a warning listing them.
- Then every participant's change runs, as one command, so one Undo reverses them all, and the
  saved document is clean.
- `setRefuseSaveWithErrors(true)` refuses the save while the model has errors, from the
  document's validator if validation is enabled, or EMF's own validation if not. It is off by
  default.

# Customization (design draft)

This note describes how applications customize labels, icons, context menus and the
provisioning of new objects. It is a draft for discussion: nothing in it is built yet, and the
names are placeholders. The [roadmap](roadmap.md)'s stage 7 covers the related behavior of the
model itself.

## Why

Vernacular reads presentation from Ecore annotations instead of generating code, so a change
to a label or a grouping needs no regeneration and works with dynamic models. Real
applications also need behavior that annotations can't express:

- **Labels and icons** that depend on the state of children or parents, not only on the
  features they show, and labels that only code can compute.
- **Icon decorators** that come and go with model state, including the state of children and
  parents, in a chosen corner of the icon.
- **Context menus** whose visibility, enablement, handling of several selected objects, and
  effects are decided in code.
- **Initialization wizards** whose pages and logic go well beyond a field per feature, and
  that create or change related objects to keep the model consistent.

With the old framework, much of this lived in generated classes edited by hand, and the
notification gatherer told the user interface when to refresh.

## Principle: code first, annotations as shortcuts

Every customization point has a code form, and the code form can do everything. An annotation
is a shortcut for the common, simple cases, and is read into the same code form. Where both are
given, code wins, as it already does for presentation.

This keeps one model of each feature: tests, generated code and annotations all go through
it, and no behavior is only reachable one way.

## Dependencies

Labels, decorators, derived features and enablement all need to know when to recompute. Today
Vernacular tracks this twice: label templates follow the feature paths they show, and
`DerivedFeatureNotifier` follows `dependsOn` paths. Neither can reach an object's container.

**Design:** one dependency engine, used by all of them.

- A dependency is a path from an object: features, references followed one or more times with
  `*`, and a step to the container, for example `^` (`^.status`, `^*.name`).
- Code that computes a value declares the paths it reads. The engine watches every object on
  those paths, follows the paths again when they change, and tells its client which objects
  to recompute.
- Declared paths are required for code. A dynamic `EObject` has no hook that reports which
  values a function reads, so dependencies can't be discovered by running the function.
- Paths are checked against the model when they are declared, so a typo fails with a message
  naming the feature, as `dependsOn` does today.
- Notifications are batched per command, so one undoable change refreshes each label once.

`dependsOn` and label templates become clients of the engine and keep their syntax.

## Labels

- A **template**, as today, from the `label` annotation or `Presentation.label(eClass, template)`.
  Its dependencies are the paths it shows.
- A **function** in code, with the paths it depends on:

  ```java
  presentation.label(BOOK, book -> loanText(book), "loans.returned, ^.name");
  ```

- Styled labels, with fonts and colors, could use the same two forms, returning styled text.

Labels are recomputed only for objects the engine reports, and only once per command.

## Icons and decorators

An object's icon is its base image plus decorators.

- **Base image**: from the item provider, an annotation naming an image, or a function in code
  with dependencies, as for labels.
- **Decorator**: a condition, an image, a corner and dependencies.
  - The condition is a function of the object, or an annotation for simple cases such as a
    feature's value.
  - The corner is top-left, top-right, bottom-left or bottom-right, set per decorator and
    changeable by the application.
  - Each corner shows one image. When several decorators apply to the same corner, the one
    with the highest priority wins.
  - The dependencies say which children's or parents' state the condition reads, so a
    decorator can show that any child is overdue, or that the parent is locked.
- The **validation overlay** becomes one decorator: its condition is the rolled-up problem
  severity, which already follows children.

Decorated images are cached by base image and decorators, so equal icons share one image.

## Context menus

`MenuContribution` already passes the whole selection to code, which returns actions. That
covers hiding, disabling, and treating one object differently from several, but every
contribution repeats the same checks.

**Design:** an object action, declared once:

| Part | Meaning |
|---|---|
| Applies to | A class and its subclasses, or a predicate for "similar" objects that share no class |
| Selection | One object, several, or both |
| Visible | When it appears, given the selection |
| Enabled | When it can run, given the selection; disabled actions can explain why |
| Effect | An EMF command for one object and, where different, for several; run as one undoable command |
| Placement | Menu group, submenu and order |

Annotations can declare the simple cases. Model operations (stage 7) become one kind of object
action. `MenuContribution` stays for items that aren't object actions.

## Provisioning new objects

Today a wizard is pages of feature fields, checked for type and required values, and New
Child creates one object with those values.

**Design:** keep the logic of provisioning separate from the wizard that shows it.

- An **initializer**, per class, in code:
  - sets initial values before the wizard opens;
  - checks the form as a whole, across fields and against the model;
  - on Finish, builds one compound command that creates the object and creates or changes
    related objects, so the model stays consistent and one undo reverses everything.
- The **wizard** shows the initializer's form. The generated field pages stay the default,
  and any page can be replaced with one written in SWT.
- The initializer has no user interface, so it is tested without a workbench, as
  `InitializationForm` is today.

### EMF Forms

EMF Forms renders forms from view models and would make richer pages cheaper. It is not
planned as a dependency:

- The newest release announcement found is 1.25.0, with Eclipse 2020-09.
- The project says it will leave the Eclipse release train, and that active development or
  long-term support is to be asked about on its forum.

Vernacular targets current Eclipse releases, so depending on it risks being held back. A page
written with EMF Forms can still be used as a replacement page by an application that accepts
that dependency.

## Open questions

- **Eclipse commands.** Should object actions also be Eclipse commands with handlers, so they
  can have key bindings and appear in the main menu and toolbar, or stay JFace actions in
  context menus?
- **Container paths.** Is `^` the right notation, and should it follow a specific containment
  reference rather than any container?
- **Decorators in annotations.** Which conditions are common enough to declare without code?
- **Wizard pages.** Does a replacement page plug in per class, per page of the wizard, or
  both?
- **Other areas.** Labels and icons, menus and provisioning come from real applications.
  Other areas, such as property sheet editing or drag and drop, may need the same treatment.

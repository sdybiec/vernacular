# Vernacular

**Model-driven applications that speak the user's language.**

Vernacular builds desktop and browser applications from an [EMF](https://eclipse.dev/modeling/emf/)
domain model, following the [naked objects](https://en.wikipedia.org/wiki/Naked_objects) pattern. The
model is split into bounded contexts, each shown as a tree in the words its users already use. Users
see and edit the model itself, not screens layered on top of it, and developers spend their time on the
model and its rules, not on controller and view code.

<div class="grid cards" markdown>

-   **Developers**

    ---

    Build an application from a model: generate it, then shape how it presents the model, what it
    checks and how it behaves.

    [Get started](developers/get-started.md) · [Guides](developers/index.md)

-   **Operators**

    ---

    Install and run Vernacular applications, and the CDO, EMFStore and Vellum servers that shared and
    offline models live on.

    [Operators' guide](operators/index.md)

-   **Contributors**

    ---

    Build Vernacular itself, work on it in Eclipse, and see where it's going.

    [Contributing](contributing/index.md) · [Roadmap](roadmap.md)

-   **User guide**

    ---

    An overview of Vernacular and a tour of Librarian, with illustrations, also as a PDF to download.

    [User guide](guide/index.md) · [Desktop and browser](guide/platforms.md)

-   **Try it**

    ---

    Librarian, the example application, running in your browser.

    [Librarian](developers/librarian.md#try-it-in-your-browser) · [API reference](api.md#reference-documentation)

</div>

!!! note "Status: early"
    Stages 1 to 26 of the [roadmap](roadmap.md) are done, from validation and the application framework
    to shared models, diagrams, working offline and Vernacular in the browser, with its diagrams; stage 27
    brings working offline to the browser. APIs may change before 1.0.

## What you get

- **Validation** in the domain's own terms, kept current as the user edits, with quick fixes.
- **Presentation** from a Vernacular model file: labels, names, icons, grouping, tables, forms,
  wizards, diagrams and context menus, without code.
- **Behavior**: derived values, operations, reactions, initial values and value choices.
- **An application** with documents, undo, Find, import and export, preferences and model upgrades, on
  [Bindery](https://github.com/sdybiec/Bindery): files, shared models on CDO, and offline work against
  Vellum, CDO and EMFStore servers.
- **The browser**: the same model file and annotations, in TypeScript and standard web components.

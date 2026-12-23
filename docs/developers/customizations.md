# Where each customization goes

Vernacular reads an application's customizations from four places. Each kind belongs in one of
them; code wins over the Vernacular model file, and the file over annotations.

![Customization: put each concern in its proper place](../guide/images/06_customization_layers.svg)

*Where each concern belongs, and which wins when presentation settings meet. Decorators combine, and
domain facts and validation rules aren't presentation settings to override.*

| Place | What goes there | Examples |
|---|---|---|
| **Domain annotations** in the `.ecore` (`http://www.humanfactor.com/vernacular/model`) | What the model means, whatever application shows it | `onDelete`, `dependsOn`, `category`, and validation rules such as `notBlank`, `pattern` and `uniqueBy` |
| **The Vernacular model file** (`.vernacular`, in the application's bundle) | How one application shows and lets users edit the model, without code | labels and tooltips, names, icons and decorators, grouping and partitions, the navigator's tabs, order and filters, table columns, set-value actions, wizard pages and layouts, preferences |
| **`Behavior`** (`<Model>Customization.createBehavior()`) | Model logic that a condition can't express | derived values, operations, reactions, initial values, conditional editing, value choices, conversions |
| **Code** on the document, `Presentation`, `Interaction`, `Initialization` or `ValueEditors` | Everything else, and anything that needs SWT or the file system | label and image functions, computed columns, object actions and editing policies, initializers, replaced wizards and pages, value editors and formats, save participants, find providers, importers and exporters |

- **Prefer the file** for presentation: it can change without rebuilding, the move tool fills it
  from older presentation annotations, and the IDE checks it as the model changes.
  Presentation annotations in the `.ecore` still work as a shortcut.
- **Prefer `Behavior`** for logic about the model itself, so every view, wizard, table and
  import sees the same derived values and rules. In a generated model, declare Vernacular's
  delegate on the feature or operation so the generated code uses it.
- **Use code** where the file would need a condition it can't express, or where the work isn't
  about one object, such as saving, finding or moving data in and out.

Librarian, below, uses each place.

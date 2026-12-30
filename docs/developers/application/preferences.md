# Preferences

An application declares typed preferences in its Vernacular model file, and Vernacular builds
the preference pages from them, under Window > Preferences.

```xml
<preferences name="showLost" type="boolean" defaultValue="false" label="Show lost books"/>
<preferences name="currency" type="choice" category="Money">
  <choices>EUR</choices>
  <choices>USD</choices>
</preferences>
```

- **Types:** `boolean` (a check box), `string` and `integer` (a text field, checked as the user
  types) and `choice` (a drop-down; the first choice is the default). A preference without a
  category goes on the application's page; each category gets a page beneath it.
- **Conditions** read a preference with `$`: `$showLost`, `not $showLost` or `$currency = USD`,
  combined with `and` and `or`, as in `not lost or $showLost`. **Label templates** show one
  with `{$currency}`.
- **Changing a preference refreshes** every label, icon, decorator, filter and enablement in
  open views, so the tree shows the new setting at once.
- **Light and dark.** The application's page also has **Theme**: System, Light or Dark, without anything
  declared. In the browser it is there unless the page fixes `<vn-app>`'s `theme`. On the desktop it is there when
  the application's product starts with one of Eclipse's themes, as a [generated application](generating.md)'s does. For
  another, set the product property `cssTheme` to `org.eclipse.e4.ui.css.theme.e4_default`. System follows the
  operating system while the application runs, except on Linux, where it takes effect at the next start. On a light Linux
  system, an application that starts with Dark chosen keeps light menus: Eclipse changes those only when the theme changes.
- **Code** reads and sets values through `Preferences.getDefault()` (`getBoolean`, `getInteger`,
  `getString`, `set`, `reset`) and hears changes with `addListener`. `declare(Preference.of(...))`
  adds a preference from code.
- Values are kept in the workbench's instance preferences, so they last between sessions; a
  value equal to the default isn't stored. `PreferencePages.useWorkbenchStore` picks the node.

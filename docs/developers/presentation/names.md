# Names

Users see a name for every class, feature and enumeration value: in wizards, group nodes,
navigator tabs, New Child menus, the property sheet, table headers and problem messages. A name
comes from the first of:
1. code: `DisplayNames.setName(element, name)`, `setPlural` and `setDescription`, or the same
   as `presentation.name(...)`, `.plural(...)` and `.description(...)`. Names set in code apply
   to the whole package, in every view;
2. the Vernacular model files registered on the package;
3. a generated model's item provider strings, from its `plugin.properties`;
4. the identifier itself, humanized: `unitPrice` becomes "Unit price". An enumeration value
   keeps its literal.

A file names classes, with a singular and a plural, and features, each with a description shown
as help in the property sheet and as a tooltip in wizards. It names enumeration values in an
entry of their own:

```xml
<language name="Book" displayName="Title" pluralName="Titles">
  <features name="isbn" displayName="%isbn" description="%isbn.description"/>
</language>
<enums name="Category">
  <literals name="Science" displayName="Science and nature"/>
</enums>
```

A name or description that starts with `%` is a key, translated from the properties files beside
the Vernacular model file, with the same name: `library.properties`, `library_de.properties`
and so on, read as UTF-8. The most specific file for the default locale wins, key by key, when
the files are loaded. A key with no translation, or a `%` name with no properties file beside
it, is a mistake that loading reports. The [messages of validation rules](../validation.md#messages-in-several-languages)
are translated in the same files.

Group nodes show the reference's name from code or a file, else its type's plural, else the
reference's name. Wizards and New Child menus use the singular. `DisplayNames.name(element)`,
`plural(eClass)`, `description(element)` and `groupLabel(reference)` give the name any view
should show.

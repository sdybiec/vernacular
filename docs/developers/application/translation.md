# Translation

An application can be in several languages, on the desktop and in the browser. Its text comes from two places:

- **Your application's**: the names of its model, its labels, tabs, actions and rule messages, and what your code says.
- **Vernacular's**: menus, dialogs, buttons and messages. They come in English and German.

[Librarian](../librarian.md) is in both languages. The German is a sample: a native speaker should read it before you rely on it.

## Which language is used

- **On the desktop**, the language Eclipse is started in: the system's, or `-nl de` on the command line or in the product's `.ini` file.
- **In the browser**, `lang` on `<vn-app>`, or else on `<html>`, or else the browser's setting.

For `de-CH`, text for `de-CH` goes before that for `de`, and English fills in what is missing. Dates, numbers and sorting follow the
language too. Eclipse's own dialogs are translated by Eclipse's language packs, which you add to your product.

## Your application's text

1. In the Vernacular model file, write keys where users see text: `label="%book.label"`, `title="%holdings"`. See
   [Names](../presentation/names.md).
2. Put the text beside the file, in `library.properties`, and each language in a file of its own, such as `library_de.properties`. They
   are read as UTF-8.
3. Make the [messages of your rules](../validation.md#messages-in-several-languages) keys as well. They are in the same files.
4. Name what is in `plugin.xml`, such as views and commands, with keys too. Eclipse finds those in `plugin.properties` and
   `plugin_de.properties`; list both in `build.properties`.
5. For what your code says, look the text up in the model's files when you need it. Both platforms can then share it:

```java
String text = ModelTexts.get(LibraryPackage.eINSTANCE, "%unattributed.several");
SaveCheck.warn(MessageFormat.format(text, missing));
```

```ts
formatMessage(modelText(ePackage, "%unattributed.several")!, missing);
```

Write whole sentences with places such as `{0}`, since word order differs. Use one text for one thing and another for several.
In a text with places, an apostrophe is written twice.

A key without a text is a mistake that loading the file reports, in the IDE as well. For a rule's message it is a warning.

## Vernacular's text in another language

**On the desktop**, each bundle's text is in a `messages.properties` file, and its names in `plugin.xml` are in `plugin.properties`. To add
French, copy each to `messages_fr.properties` and `plugin_fr.properties`, and translate them. Put them in Vernacular itself, or, without
changing it, in a fragment of each bundle, under the same folder:

```
com.example.vernacular.edit.ui.fr            (Fragment-Host: com.humanfactor.emf.vernacular.edit.ui)
  com/humanfactor/emf/vernacular/edit/ui/messages/messages_fr.properties
  plugin_fr.properties
```

In a text with places, `{0}`, an apostrophe is written twice; in one without, once. `&` goes before the letter that chooses a menu item
with the keyboard, which should differ between the items of a menu.

**In the browser**, the text is a catalog: `src/texts/en.ts` in English and `src/texts/de.ts` in German. The
[package's README](https://github.com/sdybiec/vernacular/blob/main/web/README.md#other-languages) shows how an application adds one, or
replaces a single text.

These bundles have text for users: `app`, `app.ui`, `cdo.ui`, `diagram.ui`, `edit`, `edit.ui`, `emfstore`, `report`, `validation`,
`validation.ui` and `vellum`. The workbench and the generators, which only developers see, are in English. So are logs, mistakes in a model file, and Bindery's
messages, which have codes to look up.

## Checking a language

Vernacular's tests compare the keys and places of every language with the English ones, and check that the desktop and the browser use the same
words. The agreement test runs Librarian in both languages on both platforms. Another test runs it in a made-up language with accents on every
letter, to find text that isn't in a file and places where a longer text doesn't fit.

# Get started

This takes an EMF model to a running desktop application. You need Java 21 and the Eclipse IDE for RCP
and RAP Developers 2025-09.

## 1. Set up the IDE

1. Download `vernacular-repository-<version>.zip` from a release on GitHub.
2. Install **Vernacular Tools** into the IDE from it (**Help > Install New Software**, **Add**,
   **Archive**), keeping **Contact all update sites during install** checked.
3. Set up the target platform your application builds against, as
   [Building against a release](against-a-release.md) describes.

## 2. Make the model

Make an EMF model as usual: an `.ecore` file and its `.genmodel`, then generate the model code and, if
you want EMF's item providers, the edit code. Vernacular can also use reflective item providers and
needs no edit code then.

## 3. Generate the application

Right-click the `.genmodel` file, or a GenModel element in its editor, and choose **Generate
Application**. It writes a `<model>.app` plug-in next to the model plug-in, registering an application,
a product, a perspective and a navigator, with a starter Vernacular model file in its `model/` folder.
[Generating an application](application/generating.md) lists what it writes and how to change it.

## 4. Run it

Launch an Eclipse Application with the generated product, `<model plug-in>.app.product`. The window has the navigator, the
Problems, Properties and Form views, and File > New, Open, Save and Close.

## 5. Make it speak the users' language

Now work on the model, not on screens:

- Write labels, names, columns, wizard pages and actions in `model/<package>.vernacular`
  ([Vernacular model files](presentation/model-files.md)). A double click opens it in the
  [workbench](presentation/workbench.md), with a preview of the application.
- Add [validation rules](validation.md) to the model.
- [Translate it](application/translation.md) into each language your users speak.
- Add derived values, operations and reactions in the generated `<Model>Customization` class's
  `createBehavior()` ([Behavior](presentation/behavior.md)).

[Librarian](librarian.md) shows each of these on a small model. To build without Eclipse, see
[Generating without Eclipse](application/generating.md#generating-without-eclipse).

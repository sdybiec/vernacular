# Installing

## Into Eclipse

Each release on GitHub has Vernacular's p2 repository attached as `vernacular-repository-<version>.zip`.
In Eclipse 2025-09, the release Vernacular is built and tested against, choose **Help > Install New
Software**, **Add**, **Archive**, and pick the zip. Keep **Contact all update sites during install to find
required software** checked, so EMF can come from the Eclipse release.

The runtime feature, `com.humanfactor.emf.vernacular.feature`, needs only the Eclipse release. The optional
features add what [their servers](index.md) need: CDO and Net4j and SLF4J come from the Eclipse release,
and EMFStore's client from the site of the EMFStore fork Bindery uses, which the repository references.

## Applications

A desktop application is an Eclipse RCP product its developers build against Vernacular's repository
([Building against a release](../developers/against-a-release.md)), so it carries the Vernacular
features it needs. It runs on Java 21. Ship and install it as you would any Eclipse RCP product.

- **System properties.** `-Dvernacular.domains=transactional`, or `workbench` for workbench undo as well,
  puts every document in an EMF Transaction domain, when the application has
  `com.humanfactor.emf.vernacular.transaction.feature` and starts its bundle
  ([Transactions](../developers/application/transactions.md)).
- **Data.** Preferences are kept as Eclipse keeps them. Local copies of offline models are kept on the
  user's machine, in Eclipse's data areas unless the developers chose other folders.

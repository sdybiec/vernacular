# Model versions

Models change. When a model is defined in `.ecore` files rather than generated, keep one file per
version, each with the version at the end of its nsURI, and describe what changed between them
with [Cambium](https://github.com/sdybiec/EMF-Model-Evolution) migrators:

```java
ModelEvolution evolution = ModelEvolution
        .builder(URI.createPlatformPluginURI("/com.example/model/versions/", true), "library")
        .versions("1.0.0", "2.0.0")    // model/versions/*/library.ecore, oldest first
        .migrator(ModelEvolution.renaming("http://www.example.org/library/1.0.0",
                "http://www.example.org/library/2.0.0", "Writer/fullName:name"))
        .build();
evolution.register();
EPackage library = evolution.getCurrentPackage();
```

`register()` hands the evolution to Bindery, which then opens a model saved with any version
upgraded to the newest, once the user agrees. The upgraded model is dirty until it is saved.
`ModelEvolution.renaming` covers renamed classes (`Old:New`) and features (`Class/old:new`);
anything else is a Cambium `IMigrator` of your own. Generated models declare their versions and
migrators with Cambium's own `plugin.xml` extensions instead, where Bindery finds them too.

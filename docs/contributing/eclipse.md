# Working in Eclipse

The quickest start is the Eclipse Installer (Oomph). Start it, switch to Advanced Mode from its menu,
and drag this link onto its title bar, or paste it with Apply Configuration from the menu:

```
https://raw.githubusercontent.com/sdybiec/vernacular/main/releng/com.humanfactor.emf.vernacular.ide/VernacularConfiguration.setup
```

It installs the Eclipse IDE for RCP and RAP Developers 2025-09 with Java 21, clones Vernacular, and Bindery
beside it for the command-line build, imports Vernacular's projects into working sets, and makes
`vernacular-ide.target` the active target platform. To add Vernacular to an Eclipse you already have,
use **File > Import > Oomph > Projects into Workspace**, add
`releng/com.humanfactor.emf.vernacular.ide/Vernacular.setup` with the **+** button under GitHub
Projects, and pick the `main` stream.

By hand, in Eclipse 2025-09 with the plug-in development tools: **File > Import > Existing Projects into
Workspace**, pick the clone and check **Search for nested projects**, leaving out `web`. Then open
`releng/com.humanfactor.emf.vernacular.ide/vernacular-ide.target` and choose **Set as Active Target
Platform**.

`vernacular-ide.target` is the build's target platform plus Bindery, which it installs from the p2
repository Bindery publishes at `https://sdybiec.github.io/Bindery/p2/`, built from Bindery's main. The
command-line build takes Bindery from a local build at the commit CI pins instead, which the IDE can't
see. Bindery projects imported into the workspace take precedence over the target's.

Each test bundle has a launch configuration of its own name, under **Run > Run Configurations > JUnit
Plug-in Test**, that runs its tests as `mvn verify` does; the bundles whose tests the build runs again
in transactional domains also have a `(transactional)` one. `Librarian.launch` and
`Athenaeum.launch`, in the examples, run each as an Eclipse application, and `Librarian 2.launch` a second
Librarian beside the first.

`releng/com.humanfactor.emf.vernacular.ide/eclipse.py` keeps all this in step with the Maven build, and
CI runs it. It checks that every module has the project files Eclipse imports, with the source folders
`build.properties` compiles, Java 21 and UTF-8, and that the setup names the target. It generates the
IDE target and the launch configurations; after adding a module or a test bundle, or changing the build's
target platform, run it from the repository root with `--write`, which also adds the project files a new
module lacks:

```bash
python3 releng/com.humanfactor.emf.vernacular.ide/eclipse.py --write
```

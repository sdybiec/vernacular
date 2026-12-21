# Building applications against a release

Applications don't need Vernacular's source. [docs/vernacular.target](https://github.com/sdybiec/vernacular/blob/main/docs/vernacular.target) is a
target definition with the Vernacular runtime feature, the Eclipse RCP feature and the launchers,
from the Eclipse 2025-09 release and a Vernacular release zip. Copy it into your workspace,
replace `/path/to/vernacular-repository-0.1.0.zip` with the zip you downloaded, and set it as
the target platform (**Window > Preferences > Plug-in Development > Target Platform**). Tycho
builds can use the same file. Install Vernacular Tools into the IDE to run Generate Application.

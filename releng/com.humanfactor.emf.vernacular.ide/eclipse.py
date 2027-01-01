#!/usr/bin/env python3
# Copyright (c) 2026 Vernacular contributors.
#
# This program and the accompanying materials are made available under the
# terms of the Eclipse Public License 2.0 which is available at
# https://www.eclipse.org/legal/epl-2.0/
#
# SPDX-License-Identifier: EPL-2.0
"""Keeps the Eclipse IDE's view of Vernacular in step with the Maven build (README, Working in Eclipse).

Run from the repository root. With no argument it checks, and exits 1 naming each problem; with --write it
writes what it generates and adds the project files a module lacks.

It checks, for each module of the root pom.xml:

- a plug-in: .project names the folder and has the PDE plug-in and Java natures; .classpath has the Java 21
  and plug-in dependency containers and exactly the source folders build.properties lists under source..;
  .settings pins Java 21 and UTF-8, as Tycho compiles;
- a feature: .project has the PDE feature nature;
- any other module: it has a .project, so Eclipse's import finds it.

It generates, and checks are up to date:

- vernacular-ide.target, beside this script: the build's target platform plus Bindery from its p2 repository
  on GitHub Pages, since Maven takes Bindery from a local build the IDE can't see;
- a launch configuration in each test bundle, running its tests as JUnit plug-in tests as Tycho does, and,
  where the Maven build runs a bundle's tests again in transactional domains, a second one doing the same;
- Librarian.launch and Athenaeum.launch in the examples, running each as an Eclipse application, and
  Librarian 2.launch, a second Librarian with a workspace of its own, to edit one library from both;
- CDO Development Server.launch in the server's bundle.

It also checks that Vernacular.setup's target platform task names vernacular-ide.target's target.
"""

import re
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

IDE = Path("releng/com.humanfactor.emf.vernacular.ide")
BUILD_TARGET = Path("releng/com.humanfactor.emf.vernacular.target/com.humanfactor.emf.vernacular.target.target")
IDE_TARGET = IDE / "vernacular-ide.target"
SETUP = IDE / "Vernacular.setup"
APPLICATIONS = {
    "com.humanfactor.emf.vernacular.examples.library": "Librarian",
    "com.humanfactor.emf.vernacular.examples.athenaeum": "Athenaeum",
}
# A second one to run beside the first, for models shared on a server.
SECOND = {"com.humanfactor.emf.vernacular.examples.library": "Librarian 2"}
CDO_SERVER = "com.humanfactor.emf.vernacular.cdo.server"
TRANSACTION = "com.humanfactor.emf.vernacular.transaction"

JRE = "org.eclipse.jdt.launching.JRE_CONTAINER/org.eclipse.jdt.internal.debug.ui.launcher.StandardVMType/JavaSE-21"
PLUGINS = "org.eclipse.pde.core.requiredPlugins"
PLUGIN_NATURES = ["org.eclipse.pde.PluginNature", "org.eclipse.jdt.core.javanature"]
PLUGIN_BUILDERS = ["org.eclipse.jdt.core.javabuilder", "org.eclipse.pde.ManifestBuilder", "org.eclipse.pde.SchemaBuilder"]
FEATURE_NATURE = "org.eclipse.pde.FeatureNature"
JDT_PREFS = {
    "org.eclipse.jdt.core.compiler.codegen.targetPlatform": "21",
    "org.eclipse.jdt.core.compiler.compliance": "21",
    "org.eclipse.jdt.core.compiler.source": "21",
}
POM = "{http://maven.apache.org/POM/4.0.0}"

BINDERY_P2 = "https://sdybiec.github.io/Bindery/p2/"
BINDERY_UNITS = [
    "com.humanfactor.emf.bindery.feature.feature.group",
    "com.humanfactor.emf.bindery.engine.cdo.offline",
    "com.humanfactor.emf.bindery.engine.cdo.server",
    "com.humanfactor.emf.bindery.engine.emfstore",
]

CORE_TEST_APPLICATION = "org.eclipse.pde.junit.runtime.coretestapplication"
UI_TEST_APPLICATION = "org.eclipse.pde.junit.runtime.uitestapplication"


# --- modules -------------------------------------------------------------------------------------------------

def modules(root: Path) -> list[Path]:
    pom = ET.parse(root / "pom.xml").getroot()
    return [root / m.text.strip() for m in pom.iter(f"{POM}module")]


def is_plugin(module: Path) -> bool:
    return (module / "META-INF" / "MANIFEST.MF").is_file()


def is_feature(module: Path) -> bool:
    return (module / "feature.xml").is_file()


def properties(path: Path) -> dict[str, str]:
    if not path.is_file():
        return {}
    text = re.sub(r"\\\n\s*", "", path.read_text(encoding="utf-8"))
    pairs = (line.split("=", 1) for line in text.splitlines() if "=" in line and not line.lstrip().startswith("#"))
    return {key.strip(): value.strip() for key, value in pairs}


def source_folders(module: Path) -> list[str]:
    value = properties(module / "build.properties").get("source..", "")
    return [entry.strip().rstrip("/") for entry in value.split(",") if entry.strip()]


# --- project files -------------------------------------------------------------------------------------------

def project_xml(name: str, builders: list[str], natures: list[str]) -> str:
    lines = ['<?xml version="1.0" encoding="UTF-8"?>', "<projectDescription>", f"\t<name>{name}</name>",
             "\t<comment></comment>", "\t<projects>", "\t</projects>", "\t<buildSpec>"]
    for builder in builders:
        lines += ["\t\t<buildCommand>", f"\t\t\t<name>{builder}</name>", "\t\t\t<arguments>", "\t\t\t</arguments>",
                  "\t\t</buildCommand>"]
    lines += ["\t</buildSpec>", "\t<natures>"] + [f"\t\t<nature>{n}</nature>" for n in natures]
    lines += ["\t</natures>", "</projectDescription>", ""]
    return "\n".join(lines)


def classpath_xml(sources: list[str]) -> str:
    lines = ['<?xml version="1.0" encoding="UTF-8"?>', "<classpath>",
             f'\t<classpathentry kind="con" path="{JRE}"/>',
             f'\t<classpathentry kind="con" path="{PLUGINS}"/>']
    lines += [f'\t<classpathentry kind="src" path="{s}"/>' for s in sources]
    lines += ['\t<classpathentry kind="output" path="bin"/>', "</classpath>", ""]
    return "\n".join(lines)


def jdt_prefs() -> str:
    return "eclipse.preferences.version=1\n" + "".join(f"{k}={v}\n" for k, v in JDT_PREFS.items())


def check_plugin(module: Path, name: str, write: bool) -> list[str]:
    problems: list[str] = []
    project = module / ".project"
    if not project.is_file():
        if not write:
            return [f"{name}: no .project, so Eclipse's import skips it"]
        project.write_text(project_xml(module.name, PLUGIN_BUILDERS, PLUGIN_NATURES), encoding="utf-8")
    description = ET.parse(project).getroot()
    if description.findtext("name") != module.name:
        problems.append(f"{name}: .project is named {description.findtext('name')!r}, not {module.name!r}")
    natures = {nature.text for nature in description.iter("nature")}
    if not set(PLUGIN_NATURES) <= natures:
        problems.append(f"{name}: .project lacks the natures {sorted(set(PLUGIN_NATURES) - natures)}")
    built = source_folders(module)
    classpath = module / ".classpath"
    if not classpath.is_file():
        if not write:
            return problems + [f"{name}: no .classpath"]
        classpath.write_text(classpath_xml(built), encoding="utf-8")
    entries = ET.parse(classpath).getroot().findall("classpathentry")
    containers = {entry.get("path") for entry in entries if entry.get("kind") == "con"}
    for container in (JRE, PLUGINS):
        if container not in containers:
            problems.append(f"{name}: .classpath lacks {container}")
    sources = [entry.get("path").rstrip("/") for entry in entries if entry.get("kind") == "src"]
    if sorted(sources) != sorted(built):
        problems.append(f"{name}: .classpath source folders {sources} differ from build.properties source.. {built}")
    settings = module / ".settings"
    jdt_path = settings / "org.eclipse.jdt.core.prefs"
    resources_path = settings / "org.eclipse.core.resources.prefs"
    if write:
        settings.mkdir(exist_ok=True)
        if not jdt_path.exists():
            jdt_path.write_text(jdt_prefs(), encoding="utf-8")
        if not resources_path.exists():
            resources_path.write_text("eclipse.preferences.version=1\nencoding/<project>=UTF-8\n", encoding="utf-8")
    jdt = properties(jdt_path)
    for key, value in JDT_PREFS.items():
        if jdt.get(key) != value:
            problems.append(f"{name}: .settings/org.eclipse.jdt.core.prefs should set {key}={value}")
    if properties(resources_path).get("encoding/<project>") != "UTF-8":
        problems.append(f"{name}: .settings/org.eclipse.core.resources.prefs should set encoding/<project>=UTF-8")
    return problems


def check_other(module: Path, name: str, write: bool) -> list[str]:
    feature = is_feature(module)
    project = module / ".project"
    if not project.is_file():
        if not write:
            return [f"{name}: no .project, so Eclipse's import skips it"]
        builders, natures = (["org.eclipse.pde.FeatureBuilder"], [FEATURE_NATURE]) if feature else ([], [])
        project.write_text(project_xml(module.name, builders, natures), encoding="utf-8")
    description = ET.parse(project).getroot()
    problems = []
    if description.findtext("name") != module.name:
        problems.append(f"{name}: .project is named {description.findtext('name')!r}, not {module.name!r}")
    if feature and FEATURE_NATURE not in {n.text for n in description.iter("nature")}:
        problems.append(f"{name}: .project lacks the nature {FEATURE_NATURE}")
    return problems


# --- the IDE target ------------------------------------------------------------------------------------------

def ide_target(root: Path) -> str:
    text = (root / BUILD_TARGET).read_text(encoding="utf-8")
    name = ET.parse(root / BUILD_TARGET).getroot().get("name")
    header = (
        "<!-- Generated by eclipse.py from the build's target platform: regenerate it rather than editing it.\n"
        "     For the Eclipse IDE only: the build's target plus Bindery from its p2 repository on GitHub Pages,\n"
        "     since Maven takes Bindery from a local build (the root pom's bindery.repository) that the IDE\n"
        "     can't see. Projects of the same names in the workspace take precedence over these. -->\n")
    start = text.index("<target ")
    body = text[start:].replace(f'<target name="{name}">', f'<target name="{ide_name(name)}">', 1)
    units = "".join(f'      <unit id="{unit}" version="0.0.0"/>\n' for unit in BINDERY_UNITS)
    bindery = (
        "    <!-- Bindery's main, which its GitHub Pages workflow publishes; the command-line build uses the commit\n"
        "         CI pins (README, Building). -->\n"
        '    <location includeAllPlatforms="false" includeConfigurePhase="false" includeMode="planner" '
        'includeSource="true" type="InstallableUnit">\n'
        f'      <repository location="{BINDERY_P2}"/>\n{units}    </location>\n')
    body = body.replace("  </locations>", bindery + "  </locations>", 1)
    return '<?xml version="1.0" encoding="UTF-8" standalone="no"?>\n<?pde version="3.8"?>\n' + header + body


def ide_name(name: str) -> str:
    return name.replace("Vernacular", "Vernacular IDE", 1)


# --- launch configurations -----------------------------------------------------------------------------------

def attribute(kind: str, key: str, value) -> str:
    if kind == "boolean":
        value = "true" if value else "false"
    return f'    <{kind}Attribute key="{key}" value="{value}"/>'


def launch_xml(kind: str, attributes: list[str], extra: list[str] = ()) -> str:
    lines = ['<?xml version="1.0" encoding="UTF-8" standalone="no"?>', f'<launchConfiguration type="{kind}">']
    return "\n".join(lines + sorted(attributes + list(extra)) + ["</launchConfiguration>", ""])


def favorites() -> str:
    return ('    <listAttribute key="org.eclipse.debug.ui.favoriteGroups">'
            '<listEntry value="org.eclipse.debug.ui.launchGroup.debug"/>'
            '<listEntry value="org.eclipse.debug.ui.launchGroup.run"/></listAttribute>')


def bundles_attributes(transactional: bool) -> list[str]:
    if not transactional:
        return [attribute("boolean", "default", True), attribute("boolean", "automaticAdd", True)]
    # Every workspace and needed target bundle, as "all plug-ins" gives, but the transaction bundle started
    # at level 4, as the Maven build's transactional run starts it: only a selected bundle can be started.
    return [attribute("boolean", "default", False), attribute("boolean", "automaticAdd", True),
            attribute("boolean", "automaticIncludeRequirements", True),
            f'    <setAttribute key="selected_workspace_bundles"><setEntry value="{TRANSACTION}@4:true"/></setAttribute>']


def common_attributes(name: str, data: str, product: bool = False) -> list[str]:
    return [
        attribute("boolean", "askclear", False),
        attribute("boolean", "automaticValidate", True),
        attribute("string", "checked", "[NONE]"),
        attribute("boolean", "clearConfig", True),
        attribute("string", "configLocation", f"${{workspace_loc}}/.metadata/.plugins/org.eclipse.pde.core/{name}"),
        attribute("boolean", "includeOptional", True),
        attribute("string", "location", f"${{workspace_loc}}/.metadata/.plugins/org.eclipse.pde.core/{name}/{data}"),
        attribute("string", "org.eclipse.jdt.launching.JRE_CONTAINER", JRE),
        attribute("string", "pde.version", "3.3"),
        attribute("boolean", "show_selected_only", False),
        attribute("boolean", "tracing", False),
        attribute("boolean", "useCustomFeatures", False),
        attribute("boolean", "useDefaultConfig", True),
        attribute("boolean", "useDefaultConfigArea", True),
        attribute("boolean", "useProduct", product),
    ]


def test_launch(bundle: str, settings: dict[str, str], transactional: bool) -> str:
    name = bundle + (" (transactional)" if transactional else "")
    ui = settings.get("ui") == "true"
    arguments = f"-Dvernacular.root=${{project_loc:/{bundle}}}/../.."
    if transactional:
        arguments += " -Dvernacular.domains=workbench"
    attributes = common_attributes(name, "workspace") + bundles_attributes(transactional) + [
        attribute("string", "application", UI_TEST_APPLICATION if ui else CORE_TEST_APPLICATION),
        attribute("boolean", "clearws", True),
        attribute("string", "org.eclipse.jdt.junit.CONTAINER", f"={bundle}"),
        attribute("boolean", "org.eclipse.jdt.junit.KEEPRUNNING_ATTR", False),
        attribute("string", "org.eclipse.jdt.junit.TEST_KIND", "org.eclipse.jdt.junit.loader.junit5"),
        attribute("string", "org.eclipse.jdt.launching.PROJECT_ATTR", bundle),
        attribute("string", "org.eclipse.jdt.launching.VM_ARGUMENTS", arguments),
        attribute("boolean", "run_in_ui_thread", ui),
    ]
    if ui:
        attributes.append(attribute("string", "testApplication", settings.get("application", "org.eclipse.ui.ide.workbench")))
        if settings["arguments"]:
            attributes.append(attribute("string", "org.eclipse.jdt.launching.PROGRAM_ARGUMENTS",
                                        f"-os ${{target.os}} -ws ${{target.ws}} -arch ${{target.arch}} {settings['arguments']}"))
    return launch_xml("org.eclipse.pde.ui.JunitLaunchConfig", attributes, [favorites()])


def test_settings(module: Path) -> dict[str, str]:
    """What the Maven build sets for a test bundle: build.properties' pom.model.property lines, or its pom."""
    build = properties(module / "build.properties")
    settings = {"ui": build.get("pom.model.property.vernacular.uiHarness", "false"),
                "arguments": build.get("pom.model.property.vernacular.uiArguments", ""),
                "transactional": str(build.get("pom.model.property.vernacular.skipTransactional") == "false").lower()}
    pom = module / "pom.xml"
    if pom.is_file():
        root = ET.parse(pom).getroot()
        if root.findtext(f".//{POM}properties/{POM}vernacular.skipTransactional") == "false":
            settings["transactional"] = "true"
        if root.findtext(f".//{POM}useUIHarness") == "true":
            settings["ui"] = "true"
        settings["arguments"] = root.findtext(f".//{POM}properties/{POM}vernacular.uiArguments") or settings["arguments"]
        application = root.findtext(f".//{POM}application")
        if application:
            settings["application"] = application
    return settings


def application_launch(bundle: str, name: str) -> str:
    attributes = common_attributes(name, "runtime", True) + bundles_attributes(False) + [
        attribute("string", "product", f"{bundle}.product"),
        attribute("boolean", "clearws", False),
        attribute("string", "org.eclipse.jdt.launching.VM_ARGUMENTS", ""),
    ]
    return launch_xml("org.eclipse.pde.ui.RuntimeWorkbench", attributes,
                      [favorites()] if name == APPLICATIONS[bundle] else [])


def server_launch() -> str:
    name = "CDO Development Server"
    folder = f"${{workspace_loc}}/.metadata/.plugins/{CDO_SERVER}"
    attributes = common_attributes(name, "runtime") + bundles_attributes(False) + [
        attribute("string", "application", f"{CDO_SERVER}.application"),
        attribute("boolean", "clearws", False),
        attribute("string", "org.eclipse.jdt.launching.PROGRAM_ARGUMENTS", f"-folder &quot;{folder}&quot;"),
        attribute("string", "org.eclipse.jdt.launching.VM_ARGUMENTS", ""),
    ]
    return launch_xml("org.eclipse.pde.ui.RuntimeWorkbench", attributes, [favorites()])


def generated(root: Path) -> dict[Path, str]:
    files = {root / IDE_TARGET: ide_target(root)}
    for module in modules(root):
        if module.parent.name == "tests" and module.name.endswith(".tests"):
            settings = test_settings(module)
            files[module / f"{module.name}.launch"] = test_launch(module.name, settings, False)
            if settings["transactional"] == "true":
                files[module / f"{module.name} (transactional).launch"] = test_launch(module.name, settings, True)
        if module.name == CDO_SERVER:
            files[module / "CDO Development Server.launch"] = server_launch()
        if module.name in APPLICATIONS:
            files[module / f"{APPLICATIONS[module.name]}.launch"] = application_launch(module.name, APPLICATIONS[module.name])
        if module.name in SECOND:
            files[module / f"{SECOND[module.name]}.launch"] = application_launch(module.name, SECOND[module.name])
    return files


# --- the Oomph setup -----------------------------------------------------------------------------------------

def check_setup(root: Path) -> list[str]:
    problems = []
    if not (root / IDE / ".project").is_file():
        problems.append(f"{IDE.as_posix()}: no .project, so Oomph's import leaves out vernacular-ide.target")
    target = ide_name(ET.parse(root / BUILD_TARGET).getroot().get("name"))
    xsi = "{http://www.w3.org/2001/XMLSchema-instance}type"
    named = [task.get("name") for task in ET.parse(root / SETUP).getroot().iter("setupTask")
             if task.get(xsi) == "pde:TargetPlatformTask"]
    if named != [target]:
        problems.append(f"{SETUP.as_posix()}: its target platform task names {named}, not {target!r}")
    return problems


def main(argv: list[str]) -> int:
    write = "--write" in argv
    root = Path.cwd()
    problems = check_setup(root)
    plugins = 0
    for module in modules(root):
        name = module.relative_to(root).as_posix()
        if is_plugin(module):
            plugins += 1
            problems += check_plugin(module, name, write)
        else:
            problems += check_other(module, name, write)
    files = generated(root)
    for path, text in files.items():
        current = path.read_text(encoding="utf-8") if path.is_file() else None
        if current == text:
            continue
        if write:
            path.write_text(text, encoding="utf-8")
            print(f"wrote {path.relative_to(root).as_posix()}")
        else:
            problems.append(f"{path.relative_to(root).as_posix()}: out of date; run {IDE.as_posix()}/eclipse.py --write")
    for problem in problems:
        print(f"::error::{problem}")
    print(f"{plugins} plug-in projects and {len(files)} generated files checked, {len(problems)} problem(s).")
    return 1 if problems else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))

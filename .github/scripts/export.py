"""Check the deployable jar, then export its exact CraftEngine resource tree."""

from pathlib import Path
from shutil import copyfile
from zipfile import ZIP_DEFLATED, ZipFile


def require(condition, message):
    if not condition:
        raise SystemExit(message)


jars = [p for p in Path("build/libs").glob("KaleidoscopeTavern-Paper-*.jar")
        if not p.name.endswith("-sources.jar")]
require(len(jars) == 1, f"Expected one deployable jar, found {jars}")
dist = Path("dist")
dist.mkdir(exist_ok=True)
package = "com/github/ysbbbbbb/kaleidoscopetavern/paper"
with ZipFile(jars[0]) as jar:
    require(jar.testzip() is None, "Damaged plugin jar")
    descriptor = jar.read("plugin.yml").decode().splitlines()
    for line in ("name: KaleidoscopeTavern",
                 f"main: {package.replace('/', '.')}.KaleidoscopeTavernPlugin",
                 "api-version: '26.3'", "depend: [CraftEngine, CustomCrops]",
                 "softdepend: [PlaceholderAPI, CustomNameplates]"):
        require(line in descriptor, f"Missing plugin declaration: {line}")
    for event in ("Press", "Shake", "BarrelTap", "Drink"):
        jar.getinfo(f"{package}/api/event/Tavern{event}Event.class")

    prefix = "tavern-pack/"
    entries = {n.removeprefix(prefix) for n in jar.namelist()
               if n.startswith(prefix) and not n.endswith("/")}
    for name in ("pack.yml", "configuration/blocks.json", "configuration/items.json",
                 "configuration/furniture.json", "configuration/worldgen.json"):
        require(name in entries, f"Missing pack file: {name}")

    # Mirror processResources' first-file-wins order, including the legacy assets.
    sources = {}
    for root, target in (("src/paper/pack", ""),
                         ("src/main/resources/assets", "resourcepack/assets/"),
                         ("src/generated/resources/assets", "resourcepack/assets/")):
        for path in Path(root).rglob("*"):
            if path.is_file():
                sources.setdefault(target + path.relative_to(root).as_posix(), path)
    require(entries == sources.keys(), f"Pack path mismatch: {entries ^ sources.keys()}")
    with ZipFile(dist / "kaleidoscope_tavern-ce-pack.zip", "w", ZIP_DEFLATED) as pack:
        for name in sorted(entries):
            data = jar.read(prefix + name)
            require(data == sources[name].read_bytes(), f"Stale pack file: {name}")
            pack.writestr("kaleidoscope_tavern/" + name, data)
    print(f"Verified {len(entries)} CraftEngine files in {jars[0].name}")
copyfile(jars[0], dist / f"{jars[0].stem}-ce26.12-gha.jar")

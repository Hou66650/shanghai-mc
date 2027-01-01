"""Build Storm Front in a temporary directory using a local Fabric 1.20.1 client."""
import argparse
import importlib.util
import json
import os
import re
from pathlib import Path
import shutil
import subprocess
import sys
import tempfile
import zipfile

HERE = Path(__file__).resolve().parent
OPTICS = HERE.parent / "optics"
ARMY = HERE.parents[1] / "army/src/main/resources"
OUT = HERE / "build"
MOD = "Jiangchao-Front-4.1.jar"


def run(*args, cwd, env=None):
    subprocess.run(list(map(str, args)), cwd=cwd, env=env, check=True)


def python(work, script, *args, env=None):
    run(sys.executable, "-X", "utf8", script, *args, cwd=work, env=env)


def data(work):
    # Only read source. Never run trials against a user's save.
    world = work / "example"
    packs = world / "datapacks"
    packs.mkdir(parents=True)
    shutil.copyfile(HERE.parent / "region_writer.py", work / "region_writer.py")
    shutil.copyfile(HERE.parent / "game.py", work / "game.py")
    python(work, "game.py")
    shutil.copyfile(work / "jiangchao.zip", packs / "jiangchao-open.zip")
    env = {k: v for k, v in os.environ.items() if not k.startswith("JC_TEST_")}
    env["WORLD651"] = str(world)
    for src in ("hud/build_hud.py", "hud/build_impact.py", "pack.py", "arena.py"):
        name = Path(src).name
        shutil.copyfile(HERE / src, work / name)
        python(work, name, *([world] if name == "pack.py" else []), env=env)
        if name.startswith("build_"):
            pack = "sh651-unit-bars.zip" if name == "build_hud.py" else "zz-sh651-impact.zip"
            shutil.copyfile(work / pack, packs / pack)
    shutil.copyfile(work / "jc3-front.zip", packs / "jc3-front.zip")
    functions = {}
    for name in ("jiangchao-open", "sh651-unit-bars", "zz-sh651-impact", "jc3-front"):
        pack = packs / (name + ".zip")
        with zipfile.ZipFile(pack) as z:
            assert z.testzip() is None and "pack.mcmeta" in z.namelist()
            for name in z.namelist():
                if name.endswith((".json", ".mcmeta")):
                    json.loads(z.read(name))
                if name.endswith(".mcfunction"):
                    functions[name] = z.read(name).decode()
    for name, text in functions.items():
        for domain, target in re.findall(r"\bfunction ([\w]+):([\w/]+)", text):
            path = f"data/{domain}/functions/{target}.mcfunction"
            if path not in functions:
                raise ValueError(f"{name} calls missing {path}")
    print(len(functions), "active functions checked")
    with zipfile.ZipFile(packs / "jc3-front.zip") as z:
        spawn = z.read("data/jc/functions/spawn.mcfunction").decode()
        assert "G 重炮" in spawn and "F8" not in spawn
        assert b"jcDown 100" in z.read("data/jc/functions/down.mcfunction")
    destination = OUT / "example/datapacks"
    destination.mkdir(parents=True, exist_ok=True)
    for pack in packs.glob("*.zip"):
        shutil.copyfile(pack, destination / pack.name)
    shutil.copyfile(work / "r.27.-6.mca", OUT / "r.27.-6.mca")


def classes(root, jar):
    with zipfile.ZipFile(jar, "w", zipfile.ZIP_DEFLATED) as z:
        for f in sorted(root.rglob("*.class")):
            z.write(f, f.relative_to(root).as_posix())


def build(work, args):
    spec = importlib.util.spec_from_file_location("optics_build", OPTICS / "build.py")
    optics = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(optics)
    cp = optics.classpath(args.game.resolve(), args.libraries.resolve())
    jars = cp.split(os.pathsep)
    libraries = [j for j in jars if "processedMods" not in Path(j).parts
                 and Path(j).name != "client-intermediary.jar"]
    java, javac = [args.jdk.resolve() / "bin" / (cmd + (".exe" if os.name == "nt" else ""))
                   for cmd in ("java", "javac")]

    def compile_java(out, path, sources):
        run(javac, "-proc:none", "--release", "17", "-encoding", "UTF-8",
            "-cp", path, "-d", out, *sorted(sources), cwd=work)

    def remap(source, target, src, dst, *classpath):
        run(java, "-Xmx1G", "-cp", args.remapper.resolve(), "net.fabricmc.tinyremapper.Main",
            source, target, "yarn.tiny", src, dst, *classpath, "--ignoreConflicts", cwd=work)

    with zipfile.ZipFile(args.yarn) as mappings:
        (work / "yarn.tiny").write_bytes(mappings.read("mappings/mappings.tiny"))
    # Build an isolated compile classpath. Do not distribute the game or third-party classes.
    seen = set()
    with zipfile.ZipFile(work / "combined.jar", "w", zipfile.ZIP_DEFLATED) as merged:
        for path in jars:
            if path in libraries:
                continue
            with zipfile.ZipFile(path) as src:
                for name in src.namelist():
                    if name.endswith(".class") and name not in seen and not name.startswith("META-INF/"):
                        merged.writestr(name, src.read(name))
                        seen.add(name)
    remap("combined.jar", "named.jar", "intermediary", "named")
    compile_java("classes", os.pathsep.join(["named.jar", *libraries]), (HERE / "src").rglob("*.java"))
    compile_java("checks", "classes", HERE.glob("Test*.java"))
    for test in ("TestFront", "TestKeys"):
        run(java, "-ea", "-cp", os.pathsep.join(["classes", "checks"]),
            "cn.shanghai.army.front." + test, cwd=work)
    classes(work / "classes", work / "named-mod.jar")
    remap("named-mod.jar", "remapped.jar", "named", "intermediary", "named.jar")
    compile_java("opt-bin", "remapped.jar" + os.pathsep + cp, (HERE / "opt").glob("*.java"))
    # Generate the optics effects and textures from the original sources.
    for source in (OPTICS / "mesh.py", OPTICS / "sounds.py", HERE / "mesh.py"):
        shutil.copyfile(source, work / source.name)
        python(work, source.name)
    from release import package
    package(work, ARMY)
    with zipfile.ZipFile(work / MOD) as z:
        assert z.testzip() is None and len(z.namelist()) == len(set(z.namelist()))
        assert json.loads(z.read("fabric.mod.json"))["version"] == "4.1.0"
        for name in ("cn/shanghai/army/front/FieldMap.class", "jiangchao/mix/Keys.class",
                     "assets/jiangchao/textures/optic4.png", "arsenal.mesh", "shanghai_army.refmap.json"):
            assert name in z.namelist(), name
        assert not any(n.startswith(("net/minecraft/", "net/fabricmc/")) for n in z.namelist())
    shutil.copyfile(work / MOD, OUT / MOD)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--data-only", action="store_true")
    for opt in ("game", "libraries", "jdk", "remapper", "yarn"):
        parser.add_argument("--" + opt, type=Path)
    args = parser.parse_args()
    if not args.data_only and not all((args.game, args.libraries, args.jdk, args.remapper, args.yarn)):
        parser.error("Pass all five paths for the Fabric build, or use --data-only.")
    OUT.mkdir(exist_ok=True)
    with tempfile.TemporaryDirectory(dir=OUT) as tmp:
        work = Path(tmp)
        data(work)
        if not args.data_only:
            build(work, args)
    print("Verified outputs:", OUT)


if __name__ == "__main__":
    main()

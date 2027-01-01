"""Build the Jiangchao client and datapack from source without touching the game."""
import argparse
import os
from pathlib import Path
import shutil
import subprocess
import sys
import tempfile

ROOT = Path(__file__).resolve().parent
JAR = "Jiangchao-Optics-2.0.jar"


def classpath(game, libraries):
    fabric = game / ".fabric"
    clients = list((fabric / "remappedJars").glob("minecraft-1.20.1-*/client-intermediary.jar"))
    if len(clients) != 1:
        raise SystemExit("Expected one Fabric 1.20.1 intermediary client. Select a clean instance or set JC_CLASSPATH.")
    mods = sorted((fabric / "processedMods").glob("fabric-*.jar"))
    if not mods:
        raise SystemExit("Missing processed Fabric API modules. Start the Fabric instance with Fabric API once.")
    jars = [clients[0], *mods]
    for group in (
        "com/mojang/brigadier", "com/mojang/authlib", "com/mojang/datafixerupper",
        "com/mojang/logging", "net/fabricmc", "org/ow2/asm", "com/google/guava",
        "com/google/code/gson", "org/slf4j", "org/joml", "it/unimi", "io/netty",
        "org/apache/logging", "org/apache/commons", "commons-io", "org/lwjgl",
    ):
        jars.extend(p for p in sorted((libraries / group).rglob("*.jar"))
                    if not any(x in p.name for x in ("-natives-", "-sources", "-javadoc")))
    return os.pathsep.join(map(str, jars))


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--game-dir", type=Path, help="Minecraft 1.20.1 instance game directory")
    parser.add_argument("--libraries", type=Path, help="Launcher libraries directory")
    parser.add_argument("--jdk", type=Path, help="JDK home with --release 17 support, defaults to tools on PATH")
    args = parser.parse_args()
    cp = os.getenv("JC_CLASSPATH")
    if not cp:
        if not args.game_dir or not args.libraries:
            parser.error("Specify --game-dir and --libraries, or provide an absolute JC_CLASSPATH.")
        cp = classpath(args.game_dir.resolve(), args.libraries.resolve())

    def tool(name):
        if args.jdk:
            exe = name + (".exe" if os.name == "nt" else "")
            return str(args.jdk.resolve() / "bin" / exe)
        return name

    with tempfile.TemporaryDirectory(prefix="jc-optics-") as tmp:
        work = Path(tmp)
        for script in [ROOT.parent / "game.py", ROOT / "mesh.py", ROOT / "sounds.py", ROOT / "pack.py"]:
            shutil.copyfile(script, work / script.name)

        def run(*command):
            subprocess.run(command, cwd=work, check=True)

        for script in ("game.py", "mesh.py", "sounds.py"):
            run(sys.executable, "-X", "utf8", script)
        javac = [tool("javac"), "-proc:none", "--release", "17", "-encoding", "UTF-8"]
        run(*javac, "-cp", cp, "-d", "bin", *sorted((ROOT / "src").glob("*.java")))
        run(sys.executable, "-X", "utf8", "pack.py")
        cp = JAR + os.pathsep + cp
        run(*javac, "-cp", cp, "-d", "qa", ROOT / "CheckHUD.java")
        run(tool("java"), "-ea", "-Xverify:all", "-cp", "qa" + os.pathsep + cp, "jiangchao.CheckHUD")
        out = ROOT / "build"
        out.mkdir(exist_ok=True)
        for name in (JAR, "jiangchao.zip"):
            shutil.copyfile(work / name, out / name)
        print("Verified files in", out)


if __name__ == "__main__":
    main()

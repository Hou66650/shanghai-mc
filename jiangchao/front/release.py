"""Package the remapped mod with local resources, without a previously published mod."""
import hashlib
import json
import zipfile


def package(work, army):
    dest = work / "Jiangchao-Front-4.1.jar"
    with zipfile.ZipFile(dest, "w", zipfile.ZIP_DEFLATED) as out:
        def write_json(name, obj, **kwargs):
            out.writestr(name, json.dumps(obj, **kwargs))
        meta = json.loads((army / "fabric.mod.json").read_text(encoding="utf8"))
        meta.update(name="Jiangchao | Twin Fronts", version="4.1.0")
        meta["entrypoints"]["client"].insert(0, "jiangchao.Kit")
        meta["mixins"].append("jcoptics.mixins.json")
        meta["entrypoints"]["main"].append("cn.shanghai.army.front.Front")
        meta["entrypoints"]["client"].append("cn.shanghai.army.front.Board")
        write_json("fabric.mod.json", meta, indent=2)
        config = json.loads((army / "shanghai_army.mixins.json").read_text("utf8"))
        config["refmap"] = "shanghai_army.refmap.json"
        write_json("shanghai_army.mixins.json", config)
        ref = {"cn/shanghai/army/mixin/VehicleHealthMixin": {
            "getMaxHealth": "Lnet/minecraft/class_1309;method_6063()F"}}
        write_json(config["refmap"], {"mappings": ref, "data": {"named:intermediary": ref}})
        write_json("jcoptics.mixins.json", {
            "required": True, "minVersion": "0.8", "package": "jiangchao.mix",
            "compatibilityLevel": "JAVA_17",
            "client": ["Action", "Keys", "Camera", "Hands", "Items", "Hud"],
            "injectors": {"defaultRequire": 1}})
        with zipfile.ZipFile(work / "remapped.jar") as jar:
            for name in jar.namelist():
                if name.endswith(".class"):
                    out.writestr(name, jar.read(name))
        for root in (army, work):
            for file in sorted((root / "assets").rglob("*")):
                if file.is_file():
                    out.write(file, file.relative_to(root).as_posix())
        out.write(work / "assets/jiangchao/textures/optic1.png", "assets/jiangchao/textures/optic4.png")
        out.write(work / "arsenal.mesh", "arsenal.mesh")
        for file in sorted((work / "opt-bin").rglob("*.class")):
            out.write(file, file.relative_to(work / "opt-bin").as_posix())
    print(dest.name, dest.stat().st_size, hashlib.sha256(dest.read_bytes()).hexdigest())

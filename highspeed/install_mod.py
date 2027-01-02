"""Install the Fabric mod and disable (without deleting) the legacy datapack."""
from __future__ import annotations

import argparse
from datetime import datetime
import json
from pathlib import Path
import shutil

LEGACY_PACK = 'file/Yunhai-HSR-Beauty-v1.zip'
LEGACY_DATAPACK = 'Yunhai-HSR-System-v1.zip'


def install_mod(instance: Path, world_name: str, dry_run: bool = False) -> None:
    root = Path(__file__).resolve().parent
    instance = instance.expanduser().resolve()
    world = instance / 'saves' / world_name
    jars = [p for p in (root / 'build' / 'libs').glob('yunhai-hsr-*.jar') if not p.name.endswith('-sources.jar')]
    if not jars:
        raise FileNotFoundError('No mod JAR found; run the Gradle build first')
    jar = max(jars, key=lambda p: p.stat().st_mtime)
    if not instance.is_dir() or not (world / 'level.dat').exists():
        raise FileNotFoundError(f'Invalid instance or world: {instance} / {world_name}')
    target = instance / 'mods' / jar.name
    legacy = world / 'datapacks' / LEGACY_DATAPACK
    disabled = legacy.with_suffix('.zip.disabled')
    print(f'Mod: {jar} -> {target}')
    print(f'Legacy datapack: {legacy} -> {disabled}')
    if dry_run:
        print('Dry run only; no files were changed.')
        return

    target.parent.mkdir(parents=True, exist_ok=True)
    # Never leave two jars with the same mod id active in the instance.
    for old_jar in target.parent.glob('yunhai-hsr-*.jar'):
        if old_jar == target:
            continue
        retired = old_jar.with_name(old_jar.name + '.disabled')
        if retired.exists():
            raise FileExistsError(f'Retired jar backup already exists: {retired}')
        old_jar.rename(retired)
        print(f'Previous mod disabled; file retained: {retired.name}')
    shutil.copy2(jar, target)
    if legacy.exists():
        try:
            if disabled.exists():
                print('Legacy datapack backup already exists; leaving both files unchanged.')
            else:
                legacy.rename(disabled)
                print('Legacy datapack disabled; file retained.')
        except OSError as exc:
            print(f'WARNING: legacy datapack is locked. Close the world and run this installer again: {exc}')

    options = instance / 'options.txt'
    lines = options.read_text(encoding='utf-8').splitlines() if options.exists() else []
    selected = ['fabric']
    kept = []
    for line in lines:
        if line.startswith('resourcePacks:'):
            selected = json.loads(line.split(':', 1)[1])
        else:
            kept.append(line)
    selected = [entry for entry in selected if entry != LEGACY_PACK]
    if options.exists():
        stamp = datetime.now().strftime('%Y%m%d-%H%M%S')
        backup = options.with_name(f'options.txt.before-yunhai-mod-{stamp}.bak')
        shutil.copy2(options, backup)
        print(f'Options backup: {backup}')
    kept.append('resourcePacks:' + json.dumps(selected, ensure_ascii=False, separators=(',', ':')))
    options.write_text('\n'.join(kept) + '\n', encoding='utf-8')
    print('Fabric mod installed. Restart Minecraft before opening the world.')


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--instance', type=Path, required=True, help='Path to the instance minecraft directory')
    parser.add_argument('--world', default='新的世界')
    parser.add_argument('--dry-run', action='store_true')
    args = parser.parse_args()
    install_mod(args.instance, args.world, args.dry_run)


if __name__ == '__main__':
    main()

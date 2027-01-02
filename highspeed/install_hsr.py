"""Install the generated Yunhai HSR packs into a Minecraft 1.20.1 instance."""
from __future__ import annotations

import argparse
from datetime import datetime
import json
from pathlib import Path
import shutil

PACK_ID = 'Yunhai-HSR-Beauty-v1.zip'
DATAPACK_ID = 'Yunhai-HSR-System-v1.zip'


def install(instance: Path, world_name: str, dry_run: bool = False) -> None:
    instance = instance.expanduser().resolve()
    world = instance / 'saves' / world_name
    build = Path(__file__).resolve().parent / 'build'
    datapack = build / DATAPACK_ID
    resource_pack = build / PACK_ID
    options = instance / 'options.txt'

    for path in (instance, world / 'level.dat', datapack, resource_pack):
        if not path.exists():
            raise FileNotFoundError(f'Required path is missing: {path}')

    datapack_target = world / 'datapacks' / DATAPACK_ID
    resource_target = instance / 'resourcepacks' / PACK_ID
    print(f'Data pack: {datapack_target}')
    print(f'Resource pack: {resource_target}')
    print(f'Options: {options}')
    if dry_run:
        print('Dry run only; no files were changed.')
        return

    datapack_target.parent.mkdir(parents=True, exist_ok=True)
    resource_target.parent.mkdir(parents=True, exist_ok=True)
    shutil.copy2(datapack, datapack_target)
    shutil.copy2(resource_pack, resource_target)

    selected = ['fabric']
    lines: list[str] = []
    if options.exists():
        lines = options.read_text(encoding='utf-8').splitlines()
        kept: list[str] = []
        for line in lines:
            if line.startswith('resourcePacks:'):
                try:
                    selected = json.loads(line.split(':', 1)[1])
                except json.JSONDecodeError as exc:
                    raise ValueError('Cannot parse resourcePacks in options.txt') from exc
            else:
                kept.append(line)
        lines = kept
        stamp = datetime.now().strftime('%Y%m%d-%H%M%S')
        backup = options.with_name(f'options.txt.yunhai-hsr-{stamp}.bak')
        shutil.copy2(options, backup)
        print(f'Options backup: {backup}')

    pack_entry = f'file/{PACK_ID}'
    if pack_entry in selected:
        selected.remove(pack_entry)
    selected.append(pack_entry)
    lines.append('resourcePacks:' + json.dumps(selected, ensure_ascii=False, separators=(',', ':')))
    options.write_text('\n'.join(lines) + '\n', encoding='utf-8')
    print('Installation complete. Restart the game, or enable the beauty pack from Options > Resource Packs.')
    print('If the world is already open, run /reload once to build the railway.')


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--instance', type=Path, required=True, help='Path to the instance minecraft directory')
    parser.add_argument('--world', default='新的世界', help='Target save directory name')
    parser.add_argument('--dry-run', action='store_true', help='Validate and print paths without changing files')
    args = parser.parse_args()
    install(args.instance, args.world, args.dry_run)


if __name__ == '__main__':
    main()

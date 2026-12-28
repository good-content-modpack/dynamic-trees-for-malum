#!/usr/bin/env python3
"""Validate the exact reobfuscated runtime artifact's discovery wiring."""
import argparse
from collections import Counter
import json
from pathlib import Path
from zipfile import ZipFile

CONFIG = 'dtmalum.mixins.json'
REFMAP = 'dtmalum.refmap.json'
PACKAGE = 'com.goodcontent.dtmalum.mixin'
REQUIRED = {'DynamicTreeFeatureMixin', 'WeepingWellStructureMixin'}


def main_section_manifest(raw):
    fields = {}
    current = None
    for line in raw.decode('utf-8').splitlines():
        if not line:
            break
        if line.startswith(' ') and current:
            fields[current] += line[1:]
            continue
        key, value = line.split(': ', 1)
        current = key.lower()
        if current in fields:
            raise ValueError(f'duplicate manifest attribute {key}')
        fields[current] = value
    return fields


def verify(archive):
    with ZipFile(archive) as jar:
        count = Counter(jar.namelist())
        if any(name.startswith('com/goodcontent/dtmalum/gametest/') and name.endswith('.class') for name in count):
            raise ValueError('native GameTest class leaked into DT Malum runtime')

        def read(name):
            if count[name] != 1:
                raise ValueError(f'expected one archive entry for {name}')
            return jar.read(name)

        manifest = main_section_manifest(read('META-INF/MANIFEST.MF'))
        if CONFIG not in {part.strip() for part in manifest.get('mixinconfigs','').split(',')}:
            raise ValueError('DT Malum mixin config not registered in main manifest section')
        config = json.loads(read(CONFIG))
        if config.get('required') is not True or config.get('package') != PACKAGE or config.get('refmap') != REFMAP:
            raise ValueError('incorrect DT Malum config identity')
        if not REQUIRED.issubset(config.get('mixins', [])):
            raise ValueError('DT Malum required common mixin missing from config')
        for mixin in REQUIRED:
            read(PACKAGE.replace('.','/')+'/'+mixin+'.class')
        refmap = json.loads(read(REFMAP))
        target = PACKAGE.replace('.','/')+'/WeepingWellStructureMixin'
        for group in (refmap.get('mappings', {}), refmap.get('data', {}).get('searge', {})):
            mapping = group.get(target, {}).get('findGenerationPoint')
            if not isinstance(mapping,str) or not mapping.startswith('Lcom/sammy/malum/common/worldgen/WeepingWellStructure;'):
                raise ValueError('missing Weeping Well remap selector')


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('runtime', type=Path)
    args = parser.parse_args()
    verify(args.runtime)


if __name__ == '__main__':
    main()

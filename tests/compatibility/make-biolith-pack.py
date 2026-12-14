"""Build the Biolith test datapack from an unpacked vanilla server JAR."""

import argparse
import json
from pathlib import Path
from zipfile import ZipFile


REPLACEMENTS = (
    ("overworld", "plains"),
    ("the_nether", "nether_wastes"),
    ("the_end", "end_highlands"),
)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("vanilla_jar", type=Path)
    parser.add_argument("world", type=Path)
    parser.add_argument("--legacy-layout", action="store_true")
    args = parser.parse_args()
    pack = args.world / "datapacks/biolith-probe"
    pack.mkdir(parents=True)
    biome_dir = pack / "data/audit/worldgen/biome"
    biome_dir.mkdir(parents=True)
    replacements = []
    with ZipFile(args.vanilla_jar) as archive:
        version = json.loads(archive.read("version.json"))
        formats = version["pack_version"]
        pack_format = formats["data_major"] if "data_major" in formats else formats["data"]
        if isinstance(pack_format, list):
            pack_format = pack_format[0]
        for dimension, vanilla in REPLACEMENTS:
            (biome_dir / f"{dimension}.json").write_bytes(
                archive.read(f"data/minecraft/worldgen/biome/{vanilla}.json")
            )
            replacements.append({"dimension": f"minecraft:{dimension}", "target": f"minecraft:{vanilla}",
                                 "biome": f"audit:{dimension}", "proportion": 1.0})
    metadata = {"pack_format": pack_format, "min_format": pack_format, "max_format": pack_format,
                "description": "Biolith compatibility probe"}
    (pack / "pack.mcmeta").write_text(json.dumps({"pack": metadata}), encoding="utf-8")
    placement_name = "biome_placement.json" if args.legacy_layout else "biome_placement/replacement.json"
    placement = pack / "data/audit/biolith" / placement_name
    placement.parent.mkdir(parents=True)
    placement.write_text(json.dumps({"replacements": replacements}), encoding="utf-8")


if __name__ == "__main__":
    main()

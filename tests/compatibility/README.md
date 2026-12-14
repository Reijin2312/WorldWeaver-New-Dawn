# World generation compatibility checks

Use a disposable server directory for the Minecraft and loader version of this branch. Install the WorldWeaver JAR under test, its dependencies, and the fixture mods for the scenario. Accept the EULA and use a fresh world for each configuration. The probes were run with seed `31739` and the standard world preset. Pass the server launch command after `--` as you would run it from that directory.

| Scenario | Expected biome probes |
| --- | --- |
| Biomes O’ Plenty with TerraBlender | `biomesoplenty:crystalline_chasm` and `biomesoplenty:undergrowth` in `minecraft:the_nether` |
| Biomes O’ Plenty with `crystalline_chasm_enabled=false` | `crystalline_chasm` absent, `undergrowth` still present |
| Regions Unexplored with TerraBlender | `regions_unexplored:bamboo_forest` in `minecraft:overworld` and `regions_unexplored:blackstone_basin` in `minecraft:the_nether` |
| Regions Unexplored with both biome toggles disabled | Both absent, with enabled Biomes O’ Plenty biomes still present |
| Biolith and TerraBlender together | Biolith's registered replacement biomes in the Nether and End, plus an enabled TerraBlender biome in the Nether |

Use the scenarios supported by the installed versions of the fixture mods. For the Biolith case, use a fixture that actually registers replacements for the two dimensions. Loading the Biolith library alone does not exercise biome placement. Use the replacement IDs from that fixture as the arguments to `--find`.

```sh
python tests/compatibility/check-biomes.py --server-dir /path/to/test-server \
  --missing minecraft:the_nether=biomesoplenty:crystalline_chasm \
  --find minecraft:the_nether=biomesoplenty:undergrowth \
  -- java -Xmx2G -jar fabric-server-launch.jar nogui
```

For NeoForge, pass the usual Java command with its generated JVM argument file instead of the Fabric server JAR. The script checks the game’s locate results and saves its own server log.

To create the Biolith fixture, run `python tests/compatibility/make-biolith-pack.py VANILLA_SERVER_JAR WORLD`. Use the versioned server JAR from inside the Minecraft server launcher, which contains `version.json` and the vanilla biome data. Then probe `audit:the_nether` in the Nether and `audit:the_end` in the End. Use `--legacy-layout` for Biolith releases that read `biolith/biome_placement.json`. On NeoForge 1.21.1, the API fixture can register the replacement biomes directly if the installed Biolith build does not load the placement JSON. Build that fixture against the matching Biolith and NeoForge APIs and keep the datapack installed for the test biome definitions.

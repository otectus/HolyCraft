# Texture and worn-model sources

The three atlases in `source/` contain original artwork generated with the OpenAI image tool under project direction. They are retained as source material, not shipped as Minecraft textures. Authorship and rights are recorded in `../ASSET_RIGHTS.yml`.

Run `./art/import-generated-assets.ps1` from PowerShell to reproduce the distributed PNGs. `-SpritesOnly` updates inventory/block sprites without touching armor or the clergy skin. The importer performs deterministic cropping, nearest-neighbor scaling, and UV packing. Worn cloth faces receive an opaque cloth underlay so transparent source margins cannot create holes.

All inventory and block sprites are **16×16**. Worn sheets are **64×32**, and the clergy skin uses the vanilla **64×64** layout. Sheet dimensions describe a collection of surfaces; base cubes use one source texel per unit, with slight inflation for raised cloth layers. The worn sheets use the custom cube unfolds below, rather than vanilla helmet/chestplate UV coordinates.

| Garment surface | UV origin | Cube width × height × depth |
| --- | --- | --- |
| Tunic | 0, 0 | 8 × 12 × 4 |
| Dalmatic / chasuble sleeves | 24, 0 | 4 × 8 × 4 / 4 × 5 × 4 |
| Collar | 40, 0 | 7 × 1 × 5 |
| Hem | 0, 16 | 10 × 4 × 6 |
| Chasuble front/back panels | 32, 16 | 8 × 12 × 1 |
| Dalmatic cuffs | 40, 7 | 4 × 1 × 4 |
| Mitre band | 0, 0 | 8 × 2 × 8 |
| Mitre crown tiers | 0, 12; 18, 12; 32, 12; 42, 12 | 8 × 3 × 1; 6 × 2 × 1; 4 × 1 × 1; 2 × 1 × 1 |
| Mitre ribbons | 40, 0 | 2 × 7 × 1 |

The geometry lives in `VestmentModel.java`; change its cube dimensions and the corresponding importer regions together. `gradlew build` checks inventory dimensions, model references, rights entries, and actual baked geometry. `VestmentModelTest` also exports rest/posed OBJ meshes under `build/agent-handoff/vestment-render/` for visual review. In-game equipment and resource-reload checks remain necessary when changing geometry or UVs.

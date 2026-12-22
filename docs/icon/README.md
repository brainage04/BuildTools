# BuildTools icon

The icon is Minecraft's breeze rod (`item/breeze_rod.png`), the mod's wand, across a darkened stone brick block (`block/stone_bricks.png`) with a green and a red corner for Pos 1 and Pos 2, on a 16x16 grid. Mojang owns both textures, and this repo holds only the finished icon.

## Files

| File | Size | Bytes | sha256 |
|---|---|---|---|
| `icon.png` | 1024x1024 | 21340 | `a0fc23ab0130ff8d3e591f6b7e5cc0b0968af632b5a71dd5230d564b94a1ba8e` |
| `icon-128.png` (in-jar) | 128x128 | 698 | `4f0a7d09db584612b4ee30fff9659bd78b8e487038e349f105ec759dcac45804` |

`common/src/main/resources/assets/buildtools/icon.png` is byte identical to `icon-128.png` and goes into the Fabric jar.

## How to regenerate

The script reads both textures from a Minecraft 26.3 client JAR and writes all three files:

```sh
python3 docs/icon/provenance/render.py <path to the 26.3 client JAR>
```

## Where it is declared

- `fabric/src/main/resources/fabric.mod.json`: `"icon": "assets/buildtools/icon.png"`

The GameTest mod (`fabric/src/gametest/resources/fabric.mod.json`) is a separate test-only mod and gets no icon.

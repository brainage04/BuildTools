# BuildTools

BuildTools is a client-side Fabric and NeoForge mod for Minecraft 26.4.1 that copies building coordinates to the clipboard by clicking blocks with a wand.

## Features

- **Wand**: left-click a block for Pos 1 (the block is not broken), right-click a block for Pos 2, and each click copies the result to the clipboard
- **Clipboard format**: `X Y Z` for one block, `X1 Y1 Z1 to X2 Y2 Z2` for two different blocks
- **Wand item**: a tagged BuildTools Wand breeze rod (Creative only), or wand mode where an empty hand or a held breeze rod is the wand and every other item behaves normally
- **Feedback**: after selecting a block, your next chat message becomes a local note for the copied coordinates. `cancel` skips it and Tab completes earlier notes. Disconnecting resets the selection, wand mode and pending prompt, but keeps your notes until cleared or the game exits.
- **Clear**: sneak + right-click air with the wand empties the selection
- **Outlines**: wireframes around Pos 1 (green), Pos 2 (red) and the box between them (white)
- **Action bar**: shows `Pos 1: X Y Z`, `Pos 2: X Y Z` or `Copied: X1 Y1 Z1 to X2 Y2 Z2` after each click

## Requirements

- Minecraft 26.4.1
- Java 25+
- [Fabric Loader](https://fabricmc.net/use/) 0.20.0+ with [Fabric API](https://modrinth.com/mod/fabric-api) ([download the latest release](https://modrinth.com/mod/fabric-api/versions)), or [NeoForge](https://neoforged.net/) 26.4.0.0-beta+

## Commands/Keybinds

- `/buildtools wand` - puts a BuildTools Wand in the selected hotbar slot (Creative only)
- `/buildtools mode`, `M` (Toggle Wand Mode) - toggles wand mode
- `/buildtools deselect` - clears the selection
- `/buildtools copy` - copies every saved feedback note to the clipboard
- `/buildtools list` - lists the saved feedback notes in chat
- `/buildtools undo` - removes the last saved feedback note
- `/buildtools clear` - clears every saved feedback note

## Documentation

- [Building and GameTests](https://github.com/brainage04/MinecraftModConventions/blob/main/docs/GRADLE_RUN_TASKS.md)
- [Releases](https://github.com/brainage04/MinecraftModConventions/blob/main/docs/RELEASE.md)
- [Modrinth publishing](https://github.com/brainage04/MinecraftModConventions/blob/main/docs/MODRINTH.md)
- [CurseForge publishing](https://github.com/brainage04/MinecraftModConventions/blob/main/docs/CURSEFORGE.md)
- [Icon](docs/icon/README.md) - artwork source and credits

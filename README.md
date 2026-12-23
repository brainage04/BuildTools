# BuildTools

BuildTools is a client-side Fabric and NeoForge mod for Minecraft 26.3 that copies building coordinates to the clipboard by clicking blocks with a wand.

## Features

- **Wand**: left-click a block for Pos 1 (the block is not broken), right-click a block for Pos 2, and each click copies the result to the clipboard
- **Clipboard format**: `X Y Z` for one block, `X1 Y1 Z1 to X2 Y2 Z2` for two different blocks
- **Wand item**: a tagged BuildTools Wand breeze rod (Creative only), or wand mode where an empty hand or a held breeze rod is the wand and every other item behaves normally
- **Clear**: sneak + right-click air with the wand empties the selection
- **Outlines**: wireframes around Pos 1 (green), Pos 2 (red) and the box between them (white)
- **Action bar**: shows `Pos 1: X Y Z`, `Pos 2: X Y Z` or `Copied: X1 Y1 Z1 to X2 Y2 Z2` after each click
- **Feedback clipboard**: after each click, chat asks `Enter your feedback on <coordinates> in chat (or 'cancel' to skip):`. Your next chat message (not a `/` command) is kept in the feedback list as `- <coordinates>: <feedback>` and is not sent to the server, and `cancel` skips the prompt. Selecting again replaces the pending prompt. The confirmation line has clickable `[Copy All]`, `[Undo]` and `[Clear]`. The list is kept until you close the game, and a pending prompt is dropped when you disconnect.
- **Long feedback**: a message over 256 characters that BrainageCombatCompanion splits into several chat messages is kept as one entry, and none of its parts is sent to the server
- **Feedback suggestions**: while the prompt waits for your answer, typing the start of feedback you gave before, in this session or an earlier one, lists it as a chat suggestion with the rest of the line as ghost text. Tab completes it and the arrow keys pick another. Matches that start the earlier text come first, then matches inside it, and within each group the text you gave most often, then the most recent. The suggestions come from `config/buildtools/feedback-history.txt`, which holds one line per time you gave feedback and keeps the last 1000

## Requirements

- Minecraft 26.3
- Java 25+
- [Fabric Loader](https://fabricmc.net/use/) 0.19.5+ with [Fabric API](https://modrinth.com/mod/fabric-api) ([download the latest release](https://modrinth.com/mod/fabric-api/versions)), or [NeoForge](https://neoforged.net/) 26.3.0.99+

## Commands/Keybinds

- `/buildtools wand` - puts a BuildTools Wand in the selected hotbar slot (Creative only)
- `/buildtools mode`, `M` (Toggle Wand Mode) - toggles wand mode
- `/buildtools deselect` - clears the selection
- `/buildtools copy` - copies every feedback entry, one per line, to the clipboard
- `/buildtools list` - lists the feedback entries with numbers
- `/buildtools undo` - removes the last feedback entry
- `/buildtools clear` - removes every feedback entry

## Documentation

- [Building and GameTests](https://github.com/brainage04/MinecraftModConventions/blob/main/docs/GRADLE_RUN_TASKS.md)
- [Releases](https://github.com/brainage04/MinecraftModConventions/blob/main/docs/RELEASE.md)
- [Modrinth publishing](https://github.com/brainage04/MinecraftModConventions/blob/main/docs/MODRINTH.md)
- [CurseForge publishing](https://github.com/brainage04/MinecraftModConventions/blob/main/docs/CURSEFORGE.md)
- [Icon](docs/icon/README.md) - artwork source and credits

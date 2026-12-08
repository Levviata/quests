# Work order: tweaks, bugs and features

**How to read the number:** 20 is the easiest entry and 41 is the hardest.

Difficulty is an estimate from reading the code with comments removed, at commit `90f2251`. Nothing was built or run.

## Status

- Entries 1 to 20 are done. The table lists only what is left.
- Each entry is removed from the table when it is done. Work goes from the lowest remaining number up to 41, one patch file per entry.
- Nothing is built or run in the working environment, so every patch needs compiling and testing on the user's side.

## Order

| # | Type | Entry                                                                       | What to do and what it takes                                                                                                                                                                                                                                                                                      |
|---|------|-----------------------------------------------------------------------------|-------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| 41 | Feature | `Item List` option for item tasks                                           | See "Item List" below. New representation, editor panel, title and icon rules, import. Replaces the `Item` row                                                                                                                                                                                                    |
| 40 | Feature | Three-dots button in the item selector                                      | One button replacing the metadata, capabilities and display name buttons, opening a themed panel like a properties panel. No set size. Clickable preview shows all item data. Capabilities also count when matching, so they need storage, matching and import                                                    |
| 39 | Feature | Match List Modes                                                            | Block ID, Block Entity ID, Block Entity Class, Entity ID, Entity Class, for both Observation and Interaction. Remove the block state mode. Selector, data, tracking, import/export. Imported block state matches get no conversion                                                                                |
| 38 | Feature | `NBT Mode` (match, ignore, contain; default ignore, also for existing quests) | Completion condition. Item tasks (and each Item List entry), fluid tasks, Kill Entity NBT filter. Not item rewards. Not reward table entries                                                                                                                                                                      |
| 37 | Feature | `Convert to Ore Dictionary item`                                            | Entry below the title in the item task menu, with the Reset Progress icon. New menu "Which ore dictionary?" based on Valid Items, with Back, and a hover tooltip adapted from the reward table tooltip. No Submit button: clicking an ore dictionary submits it. Entry hidden when the item has no ore dictionary |
| 36 | Feature | `Dependency` row in Quest Properties                                        | New panel adapted from the table edit menu: an X per entry, a `+` in the header that opens the existing quest book search and adds the chosen quest                                                                                                                                                               |
| 35 | Feature | `Properties` option for Observation and Interaction                         | NBT filter written as `{...}`, nothing else, for both task types. FTB added it to Observation in 1.12.2 version 1.9.0.10. Needs editor, entity and block entity NBT matching, import/export                                                                                                                       |
| 34 | Feature | `Min Submitted to Complete` option for item tasks                           | See "Item List" below. Needs progress per list entry, completion rule and editor row. Default: one entry. Do after 41                                                                                                                                                                                             |
| 33 | Feature | Open the options panel after creating a task or reward                      | The first step (item, fluid, number, stage, table) stays. The client has to wait for the server's new id                                                                                                                                                                                                          |
| 32 | Feature | `Ignore Damage`                                                             | Only on items that can be damaged. Variant = metadata minus damage when the item is damaged, as in `LAttributeModifier` lines 58 to 69. The 1.12 importer now throws damage away when `ignore_damage` is set                                                                                                      |
| 31 | Feature | `Ignore Metadata`                                                           | On everything that can have metadata, including blocks matched by Observation and Interaction. Shares the matching chain with 32                                                                                                                                                                                  |
| 30 | Tweak | `Reset Progress` for rewards                                                | Always shown, resets for the whole team. Needs a server operation and a history entry                                                                                                                                                                                                                             |
| 29 | Tweak | One prompt style                                                            | Move the chapter and group renames to the Stage prompt and give the new chapter prompts a title                                                                                                                                                                                                                   |
| 28 | Tweak | XP task: `Amount` becomes `XP`, add `Points` (default false)                | The server already reads `points`. Needs option, validation, texts and icon number                                                                                                                                                                                                                                |
| 27 | Tweak | Visit Dimension title uses the localized name, else the id                  | Read `dimension.<dimension id>.title` from Minecraft language files (mod or resource pack) in the game's language, else show the id                                                                                                                                                                               |
| 26 | Bug | Edit NBT prompt drawn under the item list                                   | Raise the prompt above the items behind it; check the other popups                                                                                                                                                                                                                                                |
| 25 | Tweak | Select Stat Name: id moves to the hover tooltip                             | The list picker needs per-entry tooltips; keep search by id                                                                                                                                                                                                                                                       |
| 24 | Tweak | Remove task screen options and mentions; drop on import and export          | Editor, quick menu, validation, importers, exporter                                                                                                                                                                                                                                                               |
| 23 | Tweak | Remove `Match Data Components`; drop on import and export                   | Editors, tracker, validation, importers, exporter, tests. Do together with 38                                                                                                                                                                                                                                     |
| 22 | Tweak | `true`, `false`, `default` in lower case                                    | Screens compare these exact strings, so display and stored value must be separated                                                                                                                                                                                                                                |
| 21 | Tweak | `Group` option in chapter properties; side panel `+` creates a chapter      | Group chapters are no longer created: remove the creation path. existing chapter groups stay as is                                                                                                                                                                                                                |

New options are dropped when exporting to the newer FTB Quests format.

## Session log

Decisions from the session of 2026-12-08, on top of the answers already in this document.

- Work order: start at the lowest remaining entry and go up to 41.
- Entry 20 is done (patch `entry-20-fluid-tank-icon.patch`). The tank overlay is drawn over fluid task icons everywhere: task slots, quest node icons, search rows (chapter results included) and the quest and chapter toasts. Forge Energy keeps its red tile. The fluid selector screen is unchanged.
- Entry 34 is built after 41, in its own patch.
- Exporting to the newer FTB Quests format is unsupported and is not maintained. This is already noted in `original-features.md`.

## Item List (entries 41 and 34)

Adapted from FTB Quests behavior, not its layout.

- An `Item List` row in the item task's options, replacing the `Item` row. Its tooltip shows the type, the current items and the default `[]`.
- Clicking it opens a new panel titled `Item List`, adapted from the table edit menu. Clicking an entry opens our item selector.
- Each entry keeps its own damage, NBT and count.
- The task's `Count` multiplies each entry's count.
- `Min Submitted to Complete` sets how many entries must be submitted to complete the task. Default: one. Its info box reads: "How many entries in Item List need to be submitted to complete the task. Does nothing if Item List is empty."
- The task title follows the list contents, for example `[Dark Oak Sapling, Iron Ore]`. A custom title overrides it.
- The task icon cycles through the list. A custom icon overrides it.
- Clicking the task opens Valid Items.
- Imported "any of these" item filters (several items, or an ore dictionary) are replaced by this behavior.
- The task's progress shows entries completed (tooltip, progress bar, pinned panel).
- On a consuming task, a Submit takes partial amounts of each entry, and the progress of each entry is remembered until it is full.
- Min Submitted to Complete defaults to one entry: the task completes as soon as that many entries are full. Once the task is complete, the other entries no longer take items.

## Prompts (entry 29)

- **Move to the Stage prompt:** chapter rename, group rename, new chapter, new chapter in a group.
- **Already use it:** Stage, XP and Forge Energy amounts, reward table fields, hovered tooltip.
- **Leave as they are:** quest text editor, image and link dialogs, NBT editor, yes/no confirmations.

## Sources for entry 35

- [FTB Quests 1.9.0.10 release page](https://www.curseforge.com/minecraft/mc-mods/ftb-quests-forge/files/3004160)
- [CraftersLand update notes](https://forum.craftersland.net/topic/40756-roguelike-adventures-and-dungeons-server-update-to-modpack-version-139-is-complete/)
- [FTB Quests changelog](https://github.com/FTBTeam/FTB-Quests/blob/main/CHANGELOG.md)

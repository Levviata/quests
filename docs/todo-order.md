# Work order: tweaks, bugs and features

**How to read the number:** 1 is the easiest entry and 39 is the hardest. **The bigger number has the bigger priority**, so work starts at 39. An entry with an open question waits for the answer.

Difficulty is an estimate from reading the code with comments removed. Nothing was built or run.

## Order

| # | Type | Entry | What it takes | Questions |
|---|------|-------|---------------|-----------|
| 39 | Feature | `Properties` option for Observation and Interaction tasks | Behavior unknown. Likely new data, matching, editor and import/export | Q1 |
| 38 | Feature | `Item List` option for item tasks | Matching of several items exists, an editor for them does not. The 1.12 importer keeps only the id of each item in a list, so per-item damage and NBT need a new representation | Q1, Q2 |
| 37 | Feature | Three-dots panel in the item selector (size, metadata, capabilities, display name) and clickable preview showing all item data | New themed panel and data view. Item specs hold id, damage and NBT only, so capabilities need storage, matching and import/export | Q3 |
| 36 | Feature | Match List Modes: Block ID, Block Entity ID, Block Entity Class, Entity ID, Entity Class | Observation knows block and entity, Interaction also block state. Needs selector modes, data, tracking and import/export | Q4 |
| 35 | Feature | `NBT Mode` (match, ignore, contain; default ignore, also for existing quests) | A matching system: item spec, tracker, hand-in, editor, quick menu, import/export. The 1.12 importer now throws NBT away when `ignore_nbt` is set | Q5 |
| 34 | Feature | `Dependency` option | A screen to list, add and remove dependencies, with a quest picker | Q6 |
| 33 | Feature | `Ignore Damage` | Same chain as NBT Mode. The 1.12 importer now throws damage away when `ignore_damage` is set | Q5, Q7 |
| 32 | Feature | Open the options panel after creating a task or reward | The server creates the id, so the client has to wait for the sync before opening. Covers every task and reward type | Q8 |
| 31 | Feature | `Convert to Ore Dictionary item` in the item task menu | Ore filters already exist. Needs the menu entry, the conversion and a choice when an item has several ore names | Q9 |
| 30 | Tweak | `Reset Progress` for rewards | No single-reward reset exists. Needs a server operation, history entry and menu entry | Q10 |
| 29 | Tweak | One prompt style (see below) | Moves the rename screens to the Stage prompt and gives the chapter prompts a title | |
| 28 | Tweak | XP task: `Amount` becomes `XP`, add `Points` (default false) | The server already reads `points`. Needs the option, validation, texts, icon number and import/export check | |
| 27 | Feature | `Group` option in chapter properties; the side panel `+` asks for a chapter directly | Moving a chapter between groups already works. Removing `Chapter Group` from `+` removes the only way found to create a group | Q11 |
| 26 | Bug | Edit NBT prompt drawn under the item list | The prompt is not raised above the items drawn behind it. Check the other popups too | |
| 25 | Tweak | One glass pane texture over the whole right-click menu | Menus are drawn as flat boxes in the code, so the target look is unclear | Q12 |
| 24 | Tweak | Select Stat Name: id moves to the hover tooltip | The list picker has to gain per-entry tooltips; keep search by id | |
| 23 | Tweak | Visit Dimension title uses the localized name, else the id | As far as known, 1.12 has no standard language key for dimensions | Q13 |
| 22 | Tweak | Fluid task icon with `ftbquests:textures/tasks/tank.png` over it | The texture comes from FTB Quests and the add-task menu already uses it. Needs layering on the task slot and anywhere else the icon shows | |
| 21 | Tweak | Location `Dimension` shown like Visit Dimension; default `minecraft:overworld` | The editor already falls back to `minecraft:overworld`. The 1.12 modernizer converts numeric dimensions for Visit Dimension but not for Location | Q14 |
| 20 | Tweak | Remove task screen options and mentions; drop on import | Editor, quick menu, tooltip, server validation, importers and exporter | |
| 19 | Tweak | Remove `Match Data Components` | Item and fluid tasks, quick menu, tracker, validation, import/export and tests. Do together with 35 | Q15 |
| 18 | Feature | `Fluid NBT` option | The fluid NBT value and the prompt already exist | |
| 17 | Tweak | Values that open a selector are purple | Colors are chosen by value kind, and numbers are already purple | Q16 |
| 16 | Tweak | `true`, `false`, `default` in lower case | Many screens and quick menus compare these exact strings, so display and stored value must be separated | |
| 15 | Bug | Close `x` the same size as the pin icon | Both are drawn in 10x10, so the difference is probably padding inside the textures | |
| 14 | Tweak | Preview item sits in an inventory slot | Reuse the catalog slot drawing. Do together with 13 | |
| 13 | Bug | Preview item overlaps the preview box border | The item is scaled to the full 32 px of the box, over its border | |
| 12 | Bug | Even spacing of List Mode, search, sort and mod buttons | The gaps are 2, 4 and 2 px | |
| 11 | Tweak | XP levels task shows the number on its icon | One count label | |
| 10 | Tweak | Info box texts for Title, Icon, Optional Task; remove gray text for Tags, Consume Items, Disable Completion Toast | Text changes | Q17 |
| 9 | Bug | Move Left / Right only with more than one task or reward | Two conditions | |
| 8 | Tweak | Reward `Amount` becomes `Count` | Label | Q18 |
| 7 | Tweak | `Only Count Crafted Items` becomes `Only Detect From Crafting` | Two labels | |
| 6 | Tweak | Pin button tooltips `Pin` / `Unpin` (quest panel and side panel) | Two tooltips | |
| 5 | Tweak | Forge Energy progress in dark green | One color code | |
| 4 | Tweak | `[x%]` in light gray (fluid and energy) | Two color codes | |
| 3 | Tweak | `[Optional Task]` with brackets | One string | |
| 2 | Tweak | Remove `Click to confirm` | One line | |
| 1 | Tweak | `Click to hand in` becomes `Click to submit` | A few strings | Q19 |

## Prompts (entry 29)

- **Move to the Stage prompt:** new chapter, new chapter in a group, chapter rename, group rename.
- **Already use it:** Stage, XP and Forge Energy amounts, reward table fields, hovered tooltip.
- **Leave as they are:** quest text editor (three fields), image and link dialogs (several fields), NBT editor, yes/no confirmations.

## Open questions

- **Q1.** No public description of `Properties` or `Item List` was found, and the Wayback Machine page was blocked. Can you send text or screenshots showing what each does?
- **Q2.** In an item list, does each item keep its own damage, NBT and count?
- **Q3.** Does "set size" mean the stack count? Should capabilities also affect whether a task accepts an item?
- **Q4.** What happens to the Interaction task's existing block state mode? Should Observation and Interaction both get exactly these five modes?
- **Q5.** Which elements are eligible: item tasks, item rewards (`Only One`), reward table entries, fluid tasks, the Kill Entity NBT filter?
- **Q6.** Is `Dependency` a row in Quest Properties, a right-click menu entry, or both? How do you want to pick quests?
- **Q7.** In 1.12 the metadata and the damage of an item are the same number. Which amount should be removed? An example item would help.
- **Q8.** When creation first asks for something (item, fluid, number, stage, reward table), should that step stay, with the panel opening after it?
- **Q9.** If an item has several ore names, or none, what should happen?
- **Q10.** Does resetting a reward apply to you only or the whole team? Show it always, or only once claimed?
- **Q11.** Where should new chapter groups be created?
- **Q12.** What do you see now that looks like several panes, and which texture is the glass pane? A screenshot would settle it.
- **Q13.** What counts as a localized name: a language key (which one?), or a fixed name such as "The Nether"?
- **Q14.** Where do you see `0`: on an imported task or a new one?
- **Q15.** When importing or exporting `match_components`, drop it, or map `exact` to NBT Mode `match`?
- **Q16.** Should number values stay purple, or change so that purple means "opens a selector" only?
- **Q17.** Are these texts for tasks only, or also rewards, quests and chapters?
- **Q18.** Item reward only, or also the XP and XP Levels rewards?
- **Q19.** Should `Click to hand in items` become `Click to submit items`, and the `Hand in items` button too?
- **Q20.** How should the new options be written when exporting to the newer FTB Quests format: dropped, or kept as extra keys?

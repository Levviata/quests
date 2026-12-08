# Original features

Things Reflib Quests has or does differently from FTB Quests 26.1.2 on purpose. Differences like these are not bugs when comparing the two. Each line names where to look in the code. This is the only document kept in the repository; it is updated only when asked.

- **Platform**: Minecraft 1.12.2 on Cleanroom only, built on the `reflib` library (`src/`). Party teams are a separate server-side mod (`reflibteams`, `/rteam`). `reflibdebug` is a development tool (local control port for scripting a client), not part of the mod.
- **Own theme**: dirt and grass panel texture, opaque stone map background, chevron dependency line texture (`QuestArt`, `Ui`). FTB's translucent map over the world is not copied. Decision by the user.
- **Upstream art from a player-supplied jar**: quest shapes and icons are read from an FTB Quests jar the player puts in `reflib-supplied/` (`reflib` `SuppliedAssets`, `QuestArt`). No FTB art is shipped.
- modern format exporting is no longer supported.

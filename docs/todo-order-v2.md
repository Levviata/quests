# TODO order

**The list STARTS with the EASIEST entry.** The easiest entry has the BIGGEST number (43) and the numbers count down toward the HARDEST entry, which is number 1.

Work top to bottom: quick wins first, biggest systems last. Entries keep their original text from `bugs.txt`; the tag at the end of each one is its original number there.

Send a patch per entry. If usage is going to ran out, send the patch.

---

43. "Take a Copy of the Item" should be "Copy this Task" *(was #16)*
42. the title of the valid items menu should be "Valid Items" not "Item that works for [...]". *(was #25)*
41. pin and unpin tooltip of the chapter panel is incorrect. the tooltip should be "Pin" and "Unpin" like the quest panel's pin button *(was #9)*
40. remove the "" in the entity type value in the kill task *(was #31)*
39. empty reward tables should have the title of "Empty table" instead of "Any of these items" *(was #27)*
38. Edit File menu's accept and cancel button doesnt have any hover tooltip *(was #35)*
37. make the valid items menu have a minimum width to contain the title and the buttons. *(was #24)*
36. the quest icon of a Forge energy task is the old redstone block icon, it should use the new icon *(was #23)*
35. the Convert to Ore Dictionary option needs to be below the title -> section -> here, right now its inside the group of the title. *(was #4)*
34. even out the padding of the Paste Quest and Paste Quest Link plus the sectioner that the context menu has when those options are available. *(was #20)*
33. single item task entries cannot be converted to ore dictionary because the Convert to Ore Dictionary option is not available in their context menu *(was #8)*
32. the gradle.properties is missing the semVer/version for some odd reason. Who knows where "v0.0.1" comes from... Comes from cleanroom gradle, fix version *(was build and releases)*
31. make the location task take the player's current dimension on creation *(was #26)*
30. the info box icon should be filled with a blue hue and it's rims should be a darker blue, get the tonals from the info box's info icon, the tonals should be distinct enough to be seen from low resolution *(was #7)*
29. make the header text "None" of the image selector use the same header as the text. also make the preview box dissapear when nothing is selected *(was #33)*
28. make the fluid selector preview box have a inventory styled box (check out the item selector, i want the preview box like that) *(was #29)*
27. in the Item Data menu, change the copy behaviour of: ID, copy will give "modid:itemid" instead of "ID: modid:itemid"; Count, on copy will give the count number only; Metadata, on copy will only give the metadata number; Display Name, on copy it will only give the string; NBT, will give the nbt only; capabiltiies, on copy will only give the capabilities. make the Copy button follow the new behaviour as well, give the player valid item data so that they are able to copy and paste into the /give command *(was #34)*
26. When setting the custom title of a reward table the custom title doesnt override the table's title, making the custom title useless. *(was #15)*
25. when adding a quest with the option Add Dependency, the Dependency option doesn't have the quest that was added as depedency. Probably an oversight from the new Dependency option implementation because Add Dependency was implemented before it.< *(was #13)*
24. "Make Task Icon the Quest Icon" doesn't take into account the real icon of the task neither does it use FTB assets *(was #21)*
23. when no text is written in the search bar, no quests appear, only the chapter headers. Expected behaviour is quests always appear when browsing without needing to search the exact name of X quest for X to appear, all are displayed *(was #2)*
22. check if the grid that appears when moving an object (quest, image, etc.) is actually using the grid scale option. *(was #11)*
21. when bezier editing, the dependant quest hides the bezier point behind the dependant quest's icon *(was #12)*
20. collecting a choice reward from the reward screen (the one that opens when clicking the reward button) doesn't open the menu to choose the rewards, which in turn means it can't be cashed out. *(was #10)*
19. make the Quick Edit Properties... context menu stay after choosing an option instead of closing it *(was #22)*
18. Give info boxes' tooltip a new line after X words so that it doesnt clutter the whole screen. Propose a formula for X, mine is to dynamically give a new line to the tooltip on hover whenever the contents are over half the width of the scaled resolution *(was #5)*
17. make the lines that separates entries in the reward edit table menu (and the inner menu) use cobblestone, check if the item list menu is also using cobblestone for their lines. add a entry to the theme so it can be changed. *(was #28)*
16. make stage task use Game Stages API *(was #1)*
15. update the quest description editor's Insert Quest Link's search Select Quest Object screen to be at par with the newer search screen *(was #3)*
14. the version and display name of published jars are not correct. *(was build and releases)*
13. minecraft:bust and other paintings dont display in the description of a quest when they are embedded as images *(was #14)*
12. Entries in the item list that are converted to ore dictionary should not put all their ores into the item list and instead, the converted entry to ore dictionary should hold all it's ores. so one converted entry -> one entry with X ore dictionary. Today, when converting an item entry in item list menu, the convertee's ores fill up the whole item list, which is annoying and impractical. *(was #6)*
11. when copying a task, the context menu of the task does not show an option to paste it, neither does the context menu of the quest book (right click empty space on the quest book) show any option to paste. *(was #17)*
10. rewards can't be copied or pasted *(was #18)*
9. children linked quests cannot be moved. note: the children have their own position. the father's position is not moved when a children is moved *(was #19)*
8. add a ID button for: dimension, entity, image, interaction and observation, advancement, structure selectors. the button will have "ID" as its icon and it will open a prompt (the same as in the NBT button in the item selector), the prompt will have nothing when it opens and when the player puts a valid ID the selector's choice will switch out to it. invalid IDs get the same message as in the item selector's Item Options' "ID" value. *(was #30)*
7. remove the image button in the Image's option menu and in the Add Image menu of the quest description editor (only do after the ID button entry, 30th, is done). Then, make the Image and Image Location value open the image selector. *(was #32, depends on the ID button entry above)*
6. color palette for options' values. Today, in the options panel for many tasks/rewards/quests properties use a variety of colors to showcase numbers/selectors/true,false,default/Default,Option2,Option3,Option4,Option5/etc., these color palettes were not planned at the start and so, there is definitely room for a proper audit with a planned color scheme. *(was generalization)*
5. moving quests to other chapters *(was missing features)*
4. custom task API *(was missing features)*
3. emergency items (investigate public wiki and other public data. NO source code) *(was missing features)*
2. loot crate behaviour (research public data again) *(was missing features)*
1. Text creation *(was New features)*

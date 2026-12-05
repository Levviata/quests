/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.client;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.util.text.TextComponentString;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import com.levviata.reflib.api.data.DataNode;
import com.levviata.reflibquests.model.QuestBook;
import com.levviata.reflibquests.theme.OneColor;
import com.levviata.reflibquests.theme.ThemeFile;
import com.levviata.reflibquests.theme.ThemeStore;

/** Lists the themes of one kind (the player's, or the quest book's) and creates, imports and opens them for editing. */
@SideOnly(Side.CLIENT)
final class ThemeManagerScreen extends SettingsScreen {

    private static final List<String> STARTS = List.of("Minecraft", "One Color", "Blank");

    private final ThemeFile.Scope scope;
    private String newName = "";
    private String start = "Minecraft";
    private String importFile = "ftb_quests_theme.txt";
    private String importName = "";

    ThemeManagerScreen(GuiScreen parent, ThemeFile.Scope scope) {
        super(parent, scope == ThemeFile.Scope.PLAYER ? "Your Themes" : "Quest Book Themes");
        this.scope = scope;
        section("Themes");
        Map<String, String> themes = themes();
        if (themes.isEmpty()) {
            text("No themes yet", () -> "Create one below", v -> { }).plainText();
        }
        for (String n : themes.keySet()) {
            SettingsScreen.Entry e = text(n, () -> "Edit", v -> { }).plainText();
            e.pick = done -> Minecraft.getMinecraft().displayGuiScreen(new ThemeEditorScreen(this, scope, n, themes.get(n), true));
        }
        section("New Theme");
        text("Name", () -> newName, v -> newName = ThemeFile.cleanName(v)).tip("Letters, digits, '_' and '-'.").plainText();
        choice("Start From", STARTS, () -> start, v -> start = v);
        SettingsScreen.Entry create = text("Create and Edit", () -> "Create", v -> { }).plainText();
        create.pick = done -> create();
        section("Import");
        text("File", () -> importFile, v -> importFile = v.strip()).plainText()
                .tip("A .txt file in your config/reflibquests/themes folder, for example an FTB Quests ftb_quests_theme.txt.");
        text("Save As", () -> importName, v -> importName = ThemeFile.cleanName(v)).plainText().tip("The name of the new theme.");
        SettingsScreen.Entry imp = text("Import File", () -> "Import", v -> { }).plainText();
        imp.pick = done -> importIt();
    }

    private Map<String, String> themes() {
        if (scope == ThemeFile.Scope.PLAYER) {
            return Themes.playerThemes();
        }
        QuestBook b = ClientQuests.book();
        return b == null ? new TreeMap<>() : b.themeFiles;
    }

    private void say(String text) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player != null) {
            mc.player.sendMessage(new TextComponentString("[Quests] " + text));
        }
    }

    private void create() {
        if (newName.isEmpty() || Themes.reserved(newName) || themes().containsKey(newName)) {
            say("Pick a name that isn't taken ('minecraft' and 'one_color' are reserved).");
            return;
        }
        String text = switch (start) {
            case "One Color" -> OneColor.theme(OneColor.DEFAULT_BASE).write();
            case "Blank" -> "";
            default -> Themes.builtinText("minecraft");
        };
        Minecraft.getMinecraft().displayGuiScreen(new ThemeEditorScreen(this, scope, newName, text, false));
    }

    private void importIt() {
        String fileName = importFile;
        if (importName.isEmpty() || Themes.reserved(importName) || fileName.isEmpty() || fileName.contains("/") || fileName.contains("\\") || fileName.contains("..")) {
            say("Type a file name from your themes folder and a name for the new theme.");
            return;
        }
        Path src = Themes.playerDir().resolve(fileName);
        try {
            if (Files.size(src) > ThemeStore.MAX_BYTES) {
                say("That file is too big for a theme.");
                return;
            }
            String text = ThemeFile.parse(new String(Files.readAllBytes(src), StandardCharsets.UTF_8)).write();
            if (scope == ThemeFile.Scope.PLAYER) {
                say(Themes.savePlayer(importName, text) ? "Imported '" + importName + "'." : "Couldn't import that file.");
                Minecraft.getMinecraft().displayGuiScreen(new ThemeManagerScreen(parent, scope));
            } else {
                TableEdits.send("save_theme", DataNode.Compound.empty().with("name", importName).with("text", text));
                Minecraft.getMinecraft().displayGuiScreen(parent);
            }
        } catch (IOException ex) {
            say("Couldn't read " + fileName + " in the themes folder.");
        }
    }

    @Override
    protected void accepted() {

    }

    @Override
    protected void cancelled() {

    }
}

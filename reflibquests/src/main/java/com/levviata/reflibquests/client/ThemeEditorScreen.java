/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.client;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.util.text.TextComponentString;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import com.levviata.reflib.api.data.DataNode;
import com.levviata.reflibquests.theme.OneColor;
import com.levviata.reflibquests.theme.ThemeFile;
import com.levviata.reflibquests.theme.ThemeStore;
import com.levviata.reflibquests.theme.Tok;

/** Edits one theme: every token of {@link Tok} as a row, saved as a player theme or sent to the server as a quest book theme. */
@SideOnly(Side.CLIENT)
final class ThemeEditorScreen extends SettingsScreen {

    private final ThemeFile.Scope scope;
    private final String name;
    private final ThemeFile file;
    private final Map<String, String> values = new LinkedHashMap<>();
    private final boolean existing;

    ThemeEditorScreen(GuiScreen parent, ThemeFile.Scope scope, String name, String text, boolean existing) {
        super(parent, "Edit Theme: " + name);
        this.scope = scope;
        this.name = name;
        this.existing = existing;
        this.file = ThemeFile.parse(text);
        for (Tok t : Tok.values()) {
            String v = file.get(t.key);
            values.put(t.key, v == null ? "" : v);
        }
        for (String group : Tok.groups()) {
            section(group);
            for (Tok t : Tok.inGroup(group)) {
                row(t);
            }
        }
        section("Theme");
        if (scope == ThemeFile.Scope.PLAYER) {
            action("Export in FTB Quests Format", "Export", () -> exportFtb());
        }
        if (existing) {
            action("Delete This Theme", "Delete", () -> delete());
        }
    }

    private void action(String label, String shown, Runnable run) {
        SettingsScreen.Entry e = text(label, () -> shown, v -> { }).plainText();
        e.pick = done -> run.run();
    }

    private void row(Tok t) {
        switch (t.kind) {
            case CHOICE -> choice(t.label, List.of("vanilla", "flat"), () -> values.get(t.key).isEmpty() ? t.fallback : values.get(t.key), v -> values.put(t.key, v))
                    .tip("Vanilla: Minecraft's button texture\nFlat: a plain box in the button colors").defaults(t.fallback);
            case NUMBER -> number(t.label, false, () -> values.get(t.key), v -> setNumber(t, v))
                    .tip("Empty: not set by this theme").defaults(t.fallback.isEmpty() ? "none" : t.fallback);
            case TEXTURE -> text(t.label, () -> values.get(t.key), v -> values.put(t.key, v.strip()))
                    .tip("A texture such as minecraft:textures/blocks/stone.png\n'none' makes the panel flat\nEmpty: not set by this theme").defaults(t.fallback);
            default -> {
                SettingsScreen.Entry e = text(t.label, () -> values.get(t.key), v -> setColor(t, v)).withSwatch().plainText();
                e.tip(t == Tok.BASE_COLOR ? "Pick one color and every panel color is derived from it (this replaces the colors above).\n#RRGGBB, or 'none' for the Minecraft look"
                        : "#RRGGBB or #AARRGGBB\nEmpty: not set by this theme").defaults(t.fallback.isEmpty() ? "none" : t.fallback);
            }
        }
    }

    private void setNumber(Tok t, String v) {
        String s = v.strip();
        if (s.isEmpty()) {
            values.put(t.key, "");
            return;
        }
        try {
            double d = Double.parseDouble(s);
            if (d >= 0 && d <= 1000) {
                values.put(t.key, s);
            }
        } catch (NumberFormatException ignored) {

        }
    }

    private void setColor(Tok t, String v) {
        String s = v.strip();
        if (s.isEmpty() || s.equalsIgnoreCase(OneColor.NONE) && t == Tok.BASE_COLOR) {
            values.put(t.key, s.toLowerCase(java.util.Locale.ROOT));
            return;
        }
        if (!s.startsWith("#")) {
            s = "#" + s;
        }
        if (!s.matches("#([0-9A-Fa-f]{6}|[0-9A-Fa-f]{8})")) {
            return;
        }
        s = s.toUpperCase(java.util.Locale.ROOT);
        values.put(t.key, s);
        if (t == Tok.BASE_COLOR) {
            for (Map.Entry<String, String> e : OneColor.derive(ThemeFile.parseColor(s, OneColor.DEFAULT_BASE)).entrySet()) {
                values.put(e.getKey(), e.getValue());
            }
        }
    }

    private String build() {
        for (Tok t : Tok.values()) {
            file.set(t.key, values.get(t.key));
        }
        return file.write();
    }

    private void say(String text) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player != null) {
            mc.player.sendMessage(new TextComponentString("[Quests] " + text));
        }
    }

    private void exportFtb() {
        java.nio.file.Path out = ThemeStore.exportFtb(Themes.playerDir(), build());
        say(out == null ? "Couldn't export the theme." : "Exported to " + out + " (Reflib-only keys are left out).");
    }

    private void delete() {
        if (scope == ThemeFile.Scope.PLAYER) {
            Themes.deletePlayer(name);
            if (("player:" + name).equals(ClientPrefs.themeName)) {
                ClientPrefs.themeName = "";
                ClientPrefs.save();
            }
        } else {
            TableEdits.send("delete_theme", DataNode.Compound.empty().with("name", name));
        }
        Minecraft.getMinecraft().displayGuiScreen(parent);
    }

    @Override
    protected void accepted() {
        String text = build();
        if (scope == ThemeFile.Scope.PLAYER) {
            if (!Themes.savePlayer(name, text)) {
                say("Couldn't save that theme (the name 'minecraft' and 'one_color' are taken).");
            }
        } else {
            TableEdits.send("save_theme", DataNode.Compound.empty().with("name", name).with("text", text));
        }
    }

    @Override
    protected void cancelled() {

    }
}

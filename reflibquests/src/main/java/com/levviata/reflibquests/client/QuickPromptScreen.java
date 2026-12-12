/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.client;

import java.io.IOException;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;

import net.minecraft.client.gui.GuiScreen;
import net.minecraft.nbt.JsonToNBT;
import net.minecraft.nbt.NBTException;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import org.lwjgl.input.Keyboard;

import com.levviata.reflib.gui.Rect;
import com.levviata.reflibquests.theme.Tok;

@SideOnly(Side.CLIENT)
/** The one-line popup with accept and cancel buttons, for typing NBT or an ID. */
final class QuickPromptScreen extends GuiScreen {

    private final GuiScreen parent;
    /** Why the typed text can't be used, or null when it can. */
    private final Function<String, String> check;
    /** Uses text that passed the check, after the parent is back. */
    private final Consumer<String> apply;
    private final TextEditor edit;
    private String error = "";

    private QuickPromptScreen(GuiScreen parent, String initial, Function<String, String> check, Consumer<String> apply) {
        this.parent = parent;
        this.check = check;
        this.apply = apply;
        this.edit = new TextEditor(initial, 4000);
        this.edit.selectAll();
    }

    static QuickPromptScreen nbt(GuiScreen parent, String initial, Consumer<NBTTagCompound> accepted) {
        return new QuickPromptScreen(parent, initial, text -> {
            try {
                parse(text);
                return null;
            } catch (NBTException ex) {
                return "Not valid NBT: " + ex.getMessage();
            }
        }, text -> {
            try {
                accepted.accept(parse(text));
            } catch (NBTException ex) {
                throw new IllegalStateException(ex);
            }
        });
    }

    private static NBTTagCompound parse(String text) throws NBTException {
        return text.isEmpty() ? new NBTTagCompound() : JsonToNBT.getTagFromJson(text);
    }

    /** Starts empty, and accepting it empty changes nothing. {@code found} selects the ID and says whether it exists. */
    static QuickPromptScreen id(GuiScreen parent, Predicate<String> found) {
        return new QuickPromptScreen(parent, "",
                text -> text.isEmpty() || found.test(text) ? null : ItemOptionsScreen.ID_NOT_FOUND, text -> {});
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    @Override
    public void initGui() {
        super.initGui();
        Keyboard.enableRepeatEvents(true);
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
        super.onGuiClosed();
    }

    private Rect box() {
        int w = Math.min(width - 20, (int) (width * 0.57));
        int x = Math.max(10, (int) (width * 0.15));
        int y = Math.min(height - 60, (int) (height * 0.68));
        return new Rect(x, y, w, 45 + (errorLines(w).size() - 1) * fontRenderer.FONT_HEIGHT);
    }

    /** The error wrapped to the popup, which grows downwards to hold it. Never empty. */
    private List<String> errorLines(int boxWidth) {
        return fontRenderer.listFormattedStringToWidth(error, boxWidth - 28);
    }

    private Rect ok(Rect b) {
        return new Rect(b.x() + b.width() - 18, b.y() + 3, 16, 16);
    }

    private Rect no(Rect b) {
        return new Rect(b.x() + b.width() - 18, b.y() + 21, 16, 16);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        Ui.drawBehind(parent, this, partialTicks);
        Rect b = box();
        Ui.shadow(b);
        Ui.popup(b);
        Rect line = new Rect(b.x() + 4, b.y() + 5, b.width() - 28, 12);
        RewardTablesScreen.drawFieldText(fontRenderer, line, edit);
        if (!error.isEmpty()) {
            List<String> lines = errorLines(b.width());
            for (int i = 0; i < lines.size(); i++) {
                fontRenderer.drawStringWithShadow(lines.get(i), b.x() + 5, b.y() + 33 + i * fontRenderer.FONT_HEIGHT, 0xFF5555);
            }
        }
        Rect ok = ok(b);
        Rect no = no(b);
        Ui.promptIcon(ok, true, ok.contains(mouseX, mouseY));
        Ui.promptIcon(no, false, no.contains(mouseX, mouseY));
        if (ok.contains(mouseX, mouseY)) {
            drawHoveringText("Accept", mouseX, mouseY);
        } else if (no.contains(mouseX, mouseY)) {
            drawHoveringText("Cancel", mouseX, mouseY);
        }
    }

    private void accept() {
        String text = edit.text().strip();
        String problem = check.apply(text);
        if (problem == null) {
            mc.displayGuiScreen(parent);
            apply.accept(text);
        } else {
            error = problem;
        }
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) throws IOException {
        Rect b = box();
        if (button == 0 && ok(b).contains(mouseX, mouseY)) {
            accept();
        } else if (button == 0 && no(b).contains(mouseX, mouseY) || !b.contains(mouseX, mouseY)) {
            mc.displayGuiScreen(parent);
        }
    }

    @Override
    protected void keyTyped(char typed, int keyCode) throws IOException {
        if (keyCode == Keyboard.KEY_ESCAPE) {
            mc.displayGuiScreen(parent);
        } else if (keyCode == Keyboard.KEY_RETURN || keyCode == Keyboard.KEY_NUMPADENTER) {
            accept();
        } else {
            error = "";
            RewardTablesScreen.typeInto(edit, typed, keyCode, false);
        }
    }
}

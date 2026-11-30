/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiYesNo;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import org.lwjgl.input.Keyboard;

/** A yes or no question that returns to the screen that asked it; Escape answers no. */
@SideOnly(Side.CLIENT)
final class Confirm {

    private Confirm() {}

    static GuiScreen screen(GuiScreen back, String question, Runnable yes) {
        return new GuiYesNo((result, id) -> {
            Minecraft.getMinecraft().displayGuiScreen(back);
            if (result) {
                yes.run();
            }
        }, question, "", 0) {
            @Override
            protected void keyTyped(char typed, int keyCode) {
                if (keyCode == Keyboard.KEY_ESCAPE) {
                    Minecraft.getMinecraft().displayGuiScreen(back);
                }
            }
        };
    }
}

/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import com.levviata.reflibquests.model.Definitions.Quest;

/** Draws the icon a quest shows on the map (its own icon, else the one of its first task) in a menu row. */
@SideOnly(Side.CLIENT)
final class QuestIcons {

    private QuestIcons() {}

    /** Draws the icon of {@code q} with its top left corner at (x, y), {@code scale} times the 16 pixels of an item. */
    static void draw(Quest q, int x, int y, float scale) {
        Minecraft mc = Minecraft.getMinecraft();
        if (q.iconTask() != null) {
            QuestBookWidget.drawTaskLook(q.iconTask(), x, y, 16 * scale);
            return;
        }
        Fluid fluid = QuestText.iconFluid(q);
        if (fluid != null && QuestArt.taskFluid(fluid, x, y, 16 * scale)) {
            return;
        }
        ItemStack stack = QuestText.iconOf(q);
        if (stack == null || stack.isEmpty()) {
            return;
        }
        String image = QuestText.imageOf(stack);
        if (image != null) {
            ImageCatalog.draw(mc, image, x, y, 16 * scale);
            return;
        }
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, 0);
        GlStateManager.scale(scale, scale, 1f);
        RenderHelper.enableGUIStandardItemLighting();
        mc.getRenderItem().renderItemAndEffectIntoGUI(stack, 0, 0);
        RenderHelper.disableStandardItemLighting();
        GlStateManager.disableLighting();
        GlStateManager.popMatrix();
    }
}

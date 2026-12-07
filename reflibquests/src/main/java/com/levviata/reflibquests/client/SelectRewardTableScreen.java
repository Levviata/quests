/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.client;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import com.levviata.reflib.gui.Rect;
import com.levviata.reflibquests.model.Definitions.RewardTable;
import com.levviata.reflibquests.model.QuestBook;
import com.levviata.reflibquests.text.RichText;

/** Picks one reward table from the quest book, by title, with its icon. */
@SideOnly(Side.CLIENT)
final class SelectRewardTableScreen extends PickerScreen<RewardTable> {

    private final Consumer<String> picked;

    SelectRewardTableScreen(GuiScreen parent, Consumer<String> picked) {
        super(parent);
        this.picked = picked;
    }

    @Override
    protected String title() {
        return "Select Reward Table";
    }

    @Override
    protected int rowHeight() {
        return 18;
    }

    @Override
    protected List<RewardTable> entries(String needle) {
        List<RewardTable> shown = new ArrayList<>();
        QuestBook book = ClientQuests.book();
        if (book != null) {
            for (RewardTable t : book.tables().values()) {
                if (matches(RichText.stripCodes(t.title.isEmpty() ? t.id : t.title), needle)) {
                    shown.add(t);
                }
            }
            shown.sort((a, b) -> RewardTablesScreen.plain(a).compareTo(RewardTablesScreen.plain(b)));
        }
        return shown;
    }

    @Override
    protected void drawRow(Rect row, RewardTable t) {
        RenderHelper.enableGUIStandardItemLighting();
        itemRender.renderItemAndEffectIntoGUI(RewardTablesScreen.iconOf(t), row.x() + 2, row.y() + 1);
        RenderHelper.disableStandardItemLighting();
        GlStateManager.disableLighting();
        Ui.drawText(fontRenderer, RichText.toRainbowAware(t.title.isEmpty() ? t.id : t.title), row.x() + 22, row.y() + 5, 0xFFFFFFFF,
                row.width() - 26);
    }

    @Override
    protected void picked(RewardTable t) {
        picked.accept(t.id);
    }

    @Override
    protected String emptyMessage(String needle) {
        return needle.isEmpty() ? "No reward tables yet." : "Nothing found.";
    }
}

/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.client;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import net.minecraft.client.gui.GuiScreen;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import com.levviata.reflib.gui.Rect;

/** Picks one labelled option from a searchable list (the stat names, for one). */
@SideOnly(Side.CLIENT)
final class ListPickerScreen extends PickerScreen<ListPickerScreen.Option> {

    /** One choice. {@code id}, when not empty, is searchable and shown in the hover tooltip instead of the row. */
    record Option(String label, String value, String id) {

        Option(String label, String value) {
            this(label, value, "");
        }
    }

    private final String title;
    private final List<Option> options;
    private final Consumer<String> picked;

    ListPickerScreen(GuiScreen parent, String title, List<Option> options, Consumer<String> picked) {
        super(parent);
        this.title = title;
        this.options = options;
        this.picked = picked;
    }

    @Override
    protected String title() {
        return title;
    }

    @Override
    protected int rowHeight() {
        return 14;
    }

    @Override
    protected List<Option> entries(String needle) {
        List<Option> shown = new ArrayList<>();
        for (Option o : options) {
            if (matches(o.label(), needle) || matches(o.value(), needle) || !o.id().isEmpty() && matches(o.id(), needle)) {
                shown.add(o);
            }
        }
        return shown;
    }

    @Override
    protected void drawRow(Rect row, Option o) {
        Ui.drawText(fontRenderer, o.label(), row.x() + 4, row.y() + 3, 0xFFFFFFFF, row.width() - 8);
    }

    @Override
    protected List<String> rowTooltip(Option o) {
        return o.id().isEmpty() ? List.of() : SelectorBase.idTooltip(o.id());
    }

    @Override
    protected void picked(Option o) {
        picked.accept(o.value());
    }
}

/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

import net.minecraft.client.gui.GuiScreen;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.biome.Biome;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import com.levviata.reflib.gui.Rect;
import com.levviata.reflibquests.io.BiomeIcons;

/** Picks a biome for the Visit Biome task. */
@SideOnly(Side.CLIENT)
final class BiomeSelectorScreen extends SelectorBase<BiomeSelectorScreen.Cell> {

    /** {@code name} is the in-game name, only used by the search. */
    record Cell(String id, String name, ItemStack icon) {}

    private final Consumer<String> picked;
    private final List<Cell> all = new ArrayList<>();
    private Cell selected;

    private BiomeSelectorScreen(GuiScreen parent, Consumer<String> picked) {
        super(parent);
        this.picked = picked;
        for (Biome biome : ForgeRegistries.BIOMES) {
            ResourceLocation key = biome.getRegistryName();
            if (key != null) {
                all.add(new Cell(key.toString(), biome.getBiomeName(), itemOf(BiomeIcons.of(key.toString()))));
            }
        }
    }

    /** {@code current} is the stored value of the task (may be empty or not a registered biome). */
    static BiomeSelectorScreen create(GuiScreen parent, String current, Consumer<String> picked) {
        BiomeSelectorScreen screen = new BiomeSelectorScreen(parent, picked);
        if (current != null && !current.isEmpty()) {
            String id = current.contains(":") ? current : "minecraft:" + current;
            for (Cell c : screen.all) {
                if (c.id().equals(id)) {
                    screen.selected = c;
                    break;
                }
            }
            if (screen.selected == null) {
                screen.selected = new Cell(current, "", itemOf(BiomeIcons.UNKNOWN));
                screen.all.add(screen.selected);
            }
        }
        return screen;
    }

    @Override
    protected String titleText() {
        return selected == null ? "§7None" : idTitle(selected.id());
    }

    @Override
    protected List<Cell> buildCells(String needle) {
        List<Cell> out = new ArrayList<>();
        for (Cell c : all) {
            if (needle.isEmpty() || c.id().contains(needle) || c.name().toLowerCase(Locale.ROOT).contains(needle)) {
                out.add(c);
            }
        }
        return out;
    }

    @Override
    protected int totalCount() {
        return all.size();
    }

    @Override
    protected String modeName() {
        return "All Biomes";
    }

    @Override
    protected boolean searchOnly() {
        return true;
    }

    @Override
    protected void drawModeIcon(Rect mb) {
        renderItem(new ItemStack(Blocks.SAPLING), mb.x() + 2, mb.y() + 2);
    }

    @Override
    protected void drawPreview(Rect p) {
        if (selected != null) {
            renderItemBig(p, selected.icon());
        }
    }

    @Override
    protected void drawCell(Cell cell, int cx, int cy) {
        renderItem(cell.icon(), cx + 1, cy + 1);
    }

    @Override
    protected void drawCellTooltip(Cell cell, int mouseX, int mouseY) {
        drawHoveringText(idTooltip(cell.id()), mouseX, mouseY);
    }

    @Override
    protected void select(Cell cell) {
        selected = cell;
        searchFocused = false;
    }

    @Override
    protected void accept() {
        mc.displayGuiScreen(parent);
        if (selected != null) {
            picked.accept(selected.id());
        }
    }
}

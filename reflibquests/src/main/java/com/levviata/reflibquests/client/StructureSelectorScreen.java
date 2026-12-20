/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import com.levviata.reflib.gui.Rect;
import com.levviata.reflibquests.io.BiomeIcons;
import com.levviata.reflibquests.io.Structures;
import com.levviata.reflibquests.model.CellSort;

/** Picks a structure for the Find Structure task. Searching an alias finds the structure under its listed name. */
@SideOnly(Side.CLIENT)
final class StructureSelectorScreen extends SelectorBase<StructureSelectorScreen.Cell> {

    record Cell(Structures.Structure structure, ItemStack icon) {

        String id() {
            return structure.id();
        }
    }

    private final Consumer<String> picked;
    private final List<Cell> all = new ArrayList<>();
    private Cell selected;
    /** The extra cell of an unsupported stored value. */
    private Cell unknown;
    private String current;
    private Structures.Accuracy accuracy;

    private StructureSelectorScreen(GuiScreen parent, Consumer<String> picked) {
        super(parent);
        this.picked = picked;
        ClientPrefs.ensureLoaded();
        this.accuracy = Structures.Accuracy.of(ClientPrefs.structureAccuracy);
    }

    private void load() {
        all.clear();
        unknown = null;
        selected = null;
        for (Structures.Structure s : Structures.all(accuracy)) {
            all.add(new Cell(s, itemOf(s.icon())));
        }
        if (current == null || current.isEmpty()) {
            return;
        }
        Optional<Structures.Structure> known = Structures.find(current);
        Cell match = null;
        if (known.isPresent()) {
            for (Cell c : all) {
                if (c.structure().equals(known.get())) {
                    match = c;
                }
            }
        }
        if (match == null) {
            Structures.Structure st = known.orElseGet(() -> new Structures.Structure(current, List.of(), BiomeIcons.UNKNOWN, ""));
            match = new Cell(st, itemOf(st.icon()));
            all.add(match);
            if (known.isEmpty()) {
                unknown = match;
            }
        }
        selected = match;
    }

    /** {@code current} is the stored value of the task: a listed name, an alias, empty, or something unsupported. */
    static StructureSelectorScreen create(GuiScreen parent, String current, Consumer<String> picked) {
        StructureSelectorScreen screen = new StructureSelectorScreen(parent, picked);
        screen.current = current;
        screen.load();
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
            if (needle.isEmpty() || c.structure().matches(needle)) {
                out.add(c);
            }
        }
        return out;
    }

    @Override
    protected boolean takesId() {
        return true;
    }

    @Override
    protected boolean pickId(String typed) {
        for (Cell c : all) {
            if (c != unknown && (sameId(typed, c.id()) || c.structure().aliases().stream().anyMatch(a -> sameId(typed, a)))) {
                selected = c;
                return true;
            }
        }
        return false;
    }

    @Override
    protected String dataKey() {
        return super.dataKey() + "|" + accuracy;
    }

    @Override
    protected String sortButtonLabel() {
        return String.valueOf(accuracy.ordinal() + 1);
    }

    @Override
    protected List<String> sortButtonTooltip() {
        return switch (accuracy) {
            case REGISTERED -> List.of("Accuracy §71/3", "§7Registered only", "§8Vanilla, NTM and the structures mods", "§8register with the game");
            case GROUPED -> List.of("Accuracy §72/3", "§7Grouped", "§8Adds template folders and generators,", "§8with trees, ores and plants hidden");
            case EVERYTHING -> List.of("Accuracy §73/3", "§7Everything", "§8Adds every template file and", "§8the hidden resource names");
        };
    }

    @Override
    protected void sortButtonClicked() {
        if (selected != null) {
            current = selected.id();
        }
        accuracy = accuracy.next();
        ClientPrefs.structureAccuracy = accuracy.ordinal();
        ClientPrefs.save();
        load();
        invalidate();
    }

    @Override
    protected String sortName() {
        return "structures";
    }

    @Override
    protected CellSort.Key sortKey(Cell cell) {
        return cell == unknown ? CellSort.Key.LAST : CellSort.Key.of("", cell.id(), CellSort.modOf(cell.id()));
    }

    @Override
    protected int totalCount() {
        return all.size();
    }

    @Override
    protected String modeName() {
        return "All Structures";
    }

    @Override
    protected boolean searchOnly() {
        return true;
    }

    @Override
    protected void drawModeIcon(Rect mb) {
        renderItem(new ItemStack(Items.COMPASS), mb.x() + 2, mb.y() + 2);
    }

    @Override
    protected void drawPreview(Rect p) {
        if (selected != null) {
            renderItemBig(p, selected.icon());
        }
    }

    @Override
    protected void drawCell(Cell cell, int cx, int cy) {
        ResourceLocation logo = cell == unknown ? null : ModLogos.of(CellSort.modOf(cell.id()));
        if (logo == null) {
            renderItem(cell.icon(), cx + 1, cy + 1);
            return;
        }
        GlStateManager.disableLighting();
        GlStateManager.enableBlend();
        GlStateManager.color(1f, 1f, 1f, 1f);
        mc.getTextureManager().bindTexture(logo);
        Gui.drawScaledCustomSizeModalRect(cx + 1, cy + 1, 0, 0, ModLogos.SIZE, ModLogos.SIZE, 16, 16, ModLogos.SIZE, ModLogos.SIZE);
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

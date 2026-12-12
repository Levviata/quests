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
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.JsonToNBT;
import net.minecraft.nbt.NBTException;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.ITextComponent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import com.levviata.reflib.gui.Rect;
import com.levviata.reflibquests.io.AdvancementList;
import com.levviata.reflibquests.io.BiomeIcons;
import com.levviata.reflibquests.model.CellSort;

/**
 * Picks an advancement. The first List Mode shows advancements, the second ("Recipe") those that unlock a recipe,
 * drawn as what the recipe makes. One with a title that also unlocks a recipe is in both.
 */
@SideOnly(Side.CLIENT)
final class AdvancementSelectorScreen extends SelectorBase<AdvancementSelectorScreen.Cell> {

    private static final int ALL = 0;
    private static final int RECIPE = 1;

    private static final ResourceLocation INVENTORY = new ResourceLocation("textures/gui/container/inventory.png");

    /** An empty {@code icon} is drawn as {@code letter}. */
    record Cell(String id, ItemStack icon, String letter) {}

    private final Consumer<String> picked;
    private final String stored;
    private String selected;

    private AdvancementSelectorScreen(GuiScreen parent, String stored, Consumer<String> picked) {
        super(parent);
        this.stored = stored;
        this.selected = stored.isEmpty() ? null : stored;
        this.picked = picked;
    }

    /** {@code current} is the stored advancement (may be empty or one the server doesn't have). */
    static AdvancementSelectorScreen create(GuiScreen parent, String current, Consumer<String> picked) {
        ClientAdvancements.request();
        return new AdvancementSelectorScreen(parent, current == null ? "" : ClientAdvancements.fullId(current), picked);
    }

    /** The cell of an advancement in one List Mode. */
    private static Cell cellOf(AdvancementList.Info a, int which) {
        AdvancementList.Item item = which == RECIPE ? a.output() : a.display() ? a.icon() : AdvancementList.Item.NONE;
        return new Cell(a.id(), stackOf(item), AdvancementList.letter(a.id()));
    }

    static ItemStack stackOf(AdvancementList.Item spec) {
        Item item = spec.id().isEmpty() ? null : Item.getByNameOrId(spec.id());
        if (item == null) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = new ItemStack(item, 1, spec.damage());
        if (!spec.nbt().isEmpty()) {
            try {
                stack.setTagCompound(JsonToNBT.getTagFromJson(spec.nbt()));
            } catch (NBTException ex) {
                // The item is still recognisable without its data.
            }
        }
        return stack;
    }

    /** The stored value when the server's list has arrived and doesn't contain it, otherwise null. */
    private Cell unknownCell() {
        if (stored.isEmpty() || ClientAdvancements.list().isEmpty() || ClientAdvancements.get(stored) != null) {
            return null;
        }
        return new Cell(stored, itemOf(BiomeIcons.UNKNOWN), "");
    }

    private List<Cell> listed(int which) {
        List<Cell> out = new ArrayList<>();
        for (AdvancementList.Info a : ClientAdvancements.list()) {
            if (which == RECIPE ? a.recipe() : a.inAll()) {
                out.add(cellOf(a, which));
            }
        }
        Cell unknown = unknownCell();
        if (which == ALL && unknown != null) {
            out.add(unknown);
        }
        return out;
    }

    @Override
    protected String titleText() {
        return selected == null ? "§7None" : idTitle(selected);
    }

    @Override
    protected String dataKey() {
        return super.dataKey() + "|" + ClientAdvancements.version();
    }

    @Override
    protected List<Cell> buildCells(String needle) {
        List<Cell> out = listed(mode);
        out.removeIf(c -> !needle.isEmpty() && !c.id().contains(needle));
        return out;
    }

    @Override
    protected boolean takesId() {
        return true;
    }

    @Override
    protected boolean pickId(String typed) {
        for (int which : new int[] {mode, mode == ALL ? RECIPE : ALL}) {
            List<Cell> known = listed(which);
            // The extra cell of a stored value the server doesn't have is not a valid ID.
            known.removeIf(c -> ClientAdvancements.get(c.id()) == null);
            Cell found = findId(known, Cell::id, typed);
            if (found != null) {
                if (which != mode) {
                    mode = which;
                    scroll = 0;
                }
                selected = found.id();
                return true;
            }
        }
        return false;
    }

    @Override
    protected String sortName() {
        return "advancements";
    }

    /** By the title; in Recipe mode by the name of the item shown, and by the title only when there is none. */
    @Override
    protected CellSort.Key sortKey(Cell cell) {
        AdvancementList.Info a = ClientAdvancements.get(cell.id());
        if (a == null) {
            return CellSort.Key.LAST;
        }
        String name = mode == RECIPE && !cell.icon().isEmpty() ? cell.icon().getDisplayName() : titleOf(a);
        return CellSort.Key.of(name, cell.id(), CellSort.modOf(cell.id()));
    }

    /** The advancement's title in the player's language, empty when it has none. */
    private static String titleOf(AdvancementList.Info a) {
        if (a.title().isEmpty()) {
            return "";
        }
        try {
            ITextComponent title = ITextComponent.Serializer.jsonToComponent(a.title());
            return title == null ? "" : title.getUnformattedText();
        } catch (RuntimeException ex) {
            return "";
        }
    }

    @Override
    protected int totalCount() {
        return listed(mode).size();
    }

    @Override
    protected int modeCount() {
        return 2;
    }

    @Override
    protected String modeName() {
        return mode == ALL ? "All Advancements" : "Recipe";
    }

    @Override
    protected boolean searchOnly() {
        return true;
    }

    @Override
    protected void drawModeIcon(Rect mb) {
        if (mode == ALL) {
            renderItem(new ItemStack(Blocks.DRAGON_EGG), mb.x() + 2, mb.y() + 2);
        } else {
            // The recipe book button of the inventory screen.
            GlStateManager.color(1f, 1f, 1f, 1f);
            mc.getTextureManager().bindTexture(INVENTORY);
            drawTexturedModalRect(mb.x(), mb.y() + 1, 178, 0, 20, 18);
        }
    }

    @Override
    protected void drawPreview(Rect p) {
        if (selected == null) {
            return;
        }
        AdvancementList.Info a = ClientAdvancements.get(selected);
        Cell c = a == null ? unknownCell() : cellOf(a, mode == RECIPE && a.recipe() ? RECIPE : ALL);
        if (c == null) {
            return;
        }
        if (c.icon().isEmpty()) {
            drawLetterBig(p, c.letter());
        } else {
            renderItemBig(p, c.icon());
        }
    }

    @Override
    protected void drawCell(Cell cell, int cx, int cy) {
        if (cell.icon().isEmpty()) {
            drawLetter(cell.letter(), cx, cy);
        } else {
            renderItem(cell.icon(), cx + 1, cy + 1);
        }
    }

    @Override
    protected void drawCellTooltip(Cell cell, int mouseX, int mouseY) {
        drawHoveringText(idTooltip(cell.id()), mouseX, mouseY);
    }

    @Override
    protected void select(Cell cell) {
        selected = cell.id();
        searchFocused = false;
    }

    @Override
    protected void accept() {
        mc.displayGuiScreen(parent);
        if (selected != null) {
            picked.accept(selected);
        }
    }
}

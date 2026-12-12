/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.client;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Consumer;

import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiScreen;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import com.levviata.reflib.gui.Rect;
import com.levviata.reflibquests.io.AdvancementList;
import com.levviata.reflibquests.model.CellSort;
import com.levviata.reflibquests.model.Criteria;

/**
 * Picks which criteria of one advancement count. Clicking a cell selects or deselects it. All selected and none
 * selected both mean the whole advancement. Empty when the advancement is unknown, and then nothing is changed.
 */
@SideOnly(Side.CLIENT)
final class CriterionSelectorScreen extends SelectorBase<String> {

    private static final int RIM = 1;
    private static final int RIM_COLOR = 0xFFE8C220;
    private static final int RIM_LIGHT = 0xFFFFF29A;

    private final String advancement;
    private final List<String> stored;
    private final Consumer<String> picked;
    /** Null until the advancement's criteria are known. */
    private Set<String> selected;

    private CriterionSelectorScreen(GuiScreen parent, String advancement, List<String> stored, Consumer<String> picked) {
        super(parent);
        this.advancement = advancement;
        this.stored = stored;
        this.picked = picked;
    }

    /**
     * {@code current} is the stored criteria, one per line. {@code picked} receives the new ones in the same form,
     * empty for the whole advancement.
     */
    static CriterionSelectorScreen create(GuiScreen parent, String advancement, String current, Consumer<String> picked) {
        ClientAdvancements.request();
        return new CriterionSelectorScreen(parent, advancement == null ? "" : advancement, Criteria.split(current), picked);
    }

    /** The criteria of the advancement; also sets up the selection the first time they are known. */
    private List<String> criteria() {
        AdvancementList.Info a = ClientAdvancements.get(advancement);
        if (a == null) {
            return List.of();
        }
        if (selected == null) {
            selected = new LinkedHashSet<>(a.criteria());
            if (!stored.isEmpty()) {
                selected.retainAll(stored);
            }
        }
        return a.criteria();
    }

    private int selectedCount(List<String> all) {
        return (int) all.stream().filter(name -> selected.contains(name)).count();
    }

    @Override
    protected String titleText() {
        List<String> all = criteria();
        int count = all.isEmpty() ? 0 : selectedCount(all);
        return count == all.size() ? "Default Criterion" : count + "/" + all.size() + " Criterion Selected";
    }

    @Override
    protected String dataKey() {
        return super.dataKey() + "|" + ClientAdvancements.version();
    }

    @Override
    protected List<String> buildCells(String needle) {
        List<String> out = new ArrayList<>();
        for (String name : criteria()) {
            if (needle.isEmpty() || name.toLowerCase(Locale.ROOT).contains(needle)) {
                out.add(name);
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
        List<String> all = criteria();
        List<String> found = new ArrayList<>();
        for (String word : typed.split("\\s+")) {
            String name = findId(all, java.util.function.Function.identity(), word);
            if (name == null) {
                return false;
            }
            found.add(name);
        }
        selected.clear();
        selected.addAll(found);
        return true;
    }

    @Override
    protected String sortName() {
        return "criteria";
    }

    @Override
    protected CellSort.Key sortKey(String name) {
        return CellSort.Key.of(name, name, "");
    }

    @Override
    protected int totalCount() {
        return criteria().size();
    }

    @Override
    protected String modeName() {
        return "All Criteria";
    }

    @Override
    protected boolean showPreview() {
        return false;
    }

    @Override
    protected boolean previewSpace() {
        return false;
    }

    @Override
    protected boolean searchOnly() {
        return true;
    }

    @Override
    protected void drawModeIcon(Rect mb) {
        if (!Ui.icon(Ui.LIBRARY, "textures/icons/check.png", mb.x() + 2, mb.y() + 2, 16, 16, 0xFFFFFFFF)) {
            fontRenderer.drawStringWithShadow("✔", mb.x() + 6, mb.y() + 6, 0xFF98C600);
        }
    }

    @Override
    protected void drawPreview(Rect p) {
    }

    @Override
    protected void drawCell(String name, int cx, int cy) {
        if (selected != null && selected.contains(name)) {
            // A rim inside the cell's border, with the top and left edges lit.
            int x0 = cx + 1;
            int y0 = cy + 1;
            int x1 = cx + CELL - 1;
            int y1 = cy + CELL - 1;
            Gui.drawRect(x0, y0, x1, y0 + RIM, RIM_COLOR);
            Gui.drawRect(x0, y1 - RIM, x1, y1, RIM_COLOR);
            Gui.drawRect(x0, y0 + RIM, x0 + RIM, y1 - RIM, RIM_COLOR);
            Gui.drawRect(x1 - RIM, y0 + RIM, x1, y1 - RIM, RIM_COLOR);
            Gui.drawRect(x0, y0, x1, y0 + 1, RIM_LIGHT);
            Gui.drawRect(x0, y0, x0 + 1, y1, RIM_LIGHT);
        }
        drawLetter(AdvancementList.initial(name), cx, cy);
    }

    @Override
    protected void drawCellTooltip(String name, int mouseX, int mouseY) {
        drawHoveringText(idTitle(name), mouseX, mouseY);
    }

    @Override
    protected void select(String name) {
        if (!selected.remove(name)) {
            selected.add(name);
        }
        searchFocused = false;
    }

    @Override
    protected void accept() {
        mc.displayGuiScreen(parent);
        List<String> all = criteria();
        if (all.isEmpty()) {
            return;
        }
        List<String> chosen = all.stream().filter(name -> selected.contains(name)).toList();
        picked.accept(chosen.size() == all.size() ? "" : Criteria.join(chosen));
    }
}

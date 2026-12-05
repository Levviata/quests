/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.client;

import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import com.levviata.reflib.api.data.DataNode;
import com.levviata.reflibquests.model.Definitions.Reward;
import com.levviata.reflibquests.model.Definitions.RewardTable;
import com.levviata.reflibquests.model.Definitions.Task;
import com.levviata.reflibquests.model.QuestBook;

/**
 * The icon rules tasks and rewards share: the icon the player picked, the small type badge in the top left corner of
 * a slot, and the stack a reward is shown with on the screens that draw items only.
 */
@SideOnly(Side.CLIENT)
final class SlotIcons {

    private static final Map<String, String> TASK_BADGES = Map.ofEntries(
            Map.entry("kill", "item:minecraft:iron_sword"),
            Map.entry("dimension", "lib:globe"),
            Map.entry("biome", "lib:map"),
            Map.entry("xp", "item:minecraft:experience_bottle"),
            Map.entry("structure", "lib:marker"),
            Map.entry("location", "item:minecraft:compass"),
            Map.entry("advancement", "lib:star"),
            Map.entry("stat", "lib:notes"),
            Map.entry("observation", "lib:visibility_show"),
            Map.entry("interaction", "lib:keyboard"),
            Map.entry("gamestage", "lib:controller"),
            Map.entry("custom", "lib:color_hsb"));

    private static final Map<String, String> REWARD_BADGES = Map.ofEntries(
            Map.entry("command", "item:minecraft:command_block"),
            Map.entry("xp", "item:minecraft:experience_bottle"),
            Map.entry("xp_levels", "item:minecraft:experience_bottle"),
            Map.entry("toast", "lib:chat"),
            Map.entry("advancement", "lib:star"),
            Map.entry("gamestage", "lib:controller"),
            Map.entry("custom", "lib:color_hsb"),
            Map.entry("choice", "lib:sort_az"),
            Map.entry("random", "lib:dice"),
            Map.entry("loot", "lib:money_bag"),
            Map.entry("all_table", "shape:equals"));

    private SlotIcons() {}

    /** The icon the player picked for a task or reward, or null when none is set or it does not resolve. */
    @Nullable
    static ItemStack own(DataNode.Compound params) {
        DataNode.Compound icon = params.getCompound("icon");
        if (icon.entries().isEmpty()) {
            return null;
        }
        ItemStack stack = QuestText.stackOf(icon);
        return stack == null || stack.isEmpty() ? null : stack;
    }

    /**
     * The badge spec for a task slot, or null for none. Custom and game stage tasks already draw their own sprite as
     * the body, so they only get the badge once the player has picked another icon; a location task only gets the
     * compass badge when its icon is not already a compass; an XP task only gets the bottle badge when its icon is not
     * already an XP bottle.
     */
    @Nullable
    static String taskBadge(Task t) {
        String badge = TASK_BADGES.get(t.type());
        ItemStack own = own(t.params());
        switch (t.type()) {
            case "custom":
            case "gamestage":
                return own == null ? null : badge;
            case "location":
                return own == null || own.getItem() == Items.COMPASS ? null : badge;
            case "xp":
                return own == null || own.getItem() == Items.EXPERIENCE_BOTTLE ? null : badge;
            default:
                return badge;
        }
    }

    /**
     * The badge spec for a reward slot, or null for none. Command, game stage and custom rewards already draw their
     * own sprite as the body, so they only get the badge once the player has picked another icon (a command reward
     * whose own icon is a command block gets none either).
     */
    @Nullable
    static String rewardBadge(Reward rw) {
        String badge = REWARD_BADGES.get(rw.type());
        switch (rw.type()) {
            case "xp":
            case "xp_levels": {
                ItemStack own = own(rw.params());
                return own == null || own.getItem() == Items.EXPERIENCE_BOTTLE ? null : badge;
            }
            case "command":
            case "gamestage":
            case "custom": {
                ItemStack own = own(rw.params());
                if (own == null || (rw.type().equals("command") && own.getItem() == commandBlock())) {
                    return null;
                }
                return badge;
            }
            default:
                return badge;
        }
    }

    private static net.minecraft.item.Item commandBlock() {
        return net.minecraft.item.Item.getItemFromBlock(Blocks.COMMAND_BLOCK);
    }

    /**
     * The stack a reward is shown with where only items can be drawn (reward tables, tooltips, the claim screen): the
     * icon the player picked, otherwise what the quest panel draws. Rewards with no item form (game stage, custom) get
     * a chest. Null only for an item reward whose item does not resolve.
     */
    @Nullable
    static ItemStack rewardStack(Reward rw) {
        return rewardStack(rw, 0);
    }

    @Nullable
    private static ItemStack rewardStack(Reward rw, int depth) {
        ItemStack own = own(rw.params());
        if (own != null) {
            return own;
        }
        DataNode.Compound pm = rw.params();
        switch (rw.type()) {
            case "item":
                return QuestText.stackOf(pm.get("item"));
            case "xp":
            case "xp_levels":
                return new ItemStack(Items.EXPERIENCE_BOTTLE);
            case "command":
                return new ItemStack(Blocks.COMMAND_BLOCK);
            case "advancement":
                return QuestText.advancementIcon(pm.getString("advancement", ""));
            case "toast":
                return new ItemStack(Items.SIGN);
            case "choice":
            case "random":
            case "loot":
            case "all_table": {
                QuestBook qb = ClientQuests.book();
                RewardTable table = qb == null ? null : qb.tables().get(com.levviata.reflibquests.io.Ids.tableId(pm));
                if (table != null && !table.entries.isEmpty() && depth < 4 && !table.entries.get(0).reward().type().equals(rw.type())) {
                    ItemStack first = rewardStack(table.entries.get(0).reward(), depth + 1);
                    if (first != null && !first.isEmpty()) {
                        return first;
                    }
                }
                switch (rw.type()) {
                    case "choice":
                        return new ItemStack(Blocks.HOPPER);
                    case "random":
                        return new ItemStack(Blocks.DISPENSER);
                    case "all_table":
                        return new ItemStack(Blocks.ENDER_CHEST);
                    default:
                        return new ItemStack(Blocks.CHEST);
                }
            }
            default:
                return new ItemStack(Blocks.CHEST);
        }
    }
}

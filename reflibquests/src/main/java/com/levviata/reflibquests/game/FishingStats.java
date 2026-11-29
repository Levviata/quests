/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.game;

import java.util.List;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.stats.StatBase;
import net.minecraft.stats.StatBasic;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.TextComponentTranslation;

import com.levviata.reflibquests.model.Stats;

/**
 * 1.12.2 keeps no statistic for junk or treasure fished, so these two are registered here. They live in the player's
 * own statistics file like the vanilla ones, which is why a stat task reads them the same way.
 */
public final class FishingStats {

    public static final StatBase JUNK_FISHED = new StatBasic("stat.junkFished", new TextComponentTranslation("stat.junkFished"));
    public static final StatBase TREASURE_FISHED = new StatBasic("stat.treasureFished", new TextComponentTranslation("stat.treasureFished"));

    private FishingStats() {
    }

    /** Registers both. Must run before any player's statistics file is read, or the file's saved counts are dropped as unknown. */
    public static void init() {
        JUNK_FISHED.initIndependentStat().registerStat();
        TREASURE_FISHED.initIndependentStat().registerStat();
    }

    /** Adds one to the matching statistic for each junk or treasure item in a catch; plain fish add nothing. */
    public static void record(EntityPlayerMP player, List<ItemStack> catches) {
        for (ItemStack stack : catches) {
            ResourceLocation key = stack.getItem().getRegistryName();
            if (key == null) {
                continue;
            }
            String stat = Stats.fishingStat(key.toString(), stack.isItemEnchanted());
            if ("junk_fished".equals(stat)) {
                player.addStat(JUNK_FISHED, 1);
            } else if ("treasure_fished".equals(stat)) {
                player.addStat(TREASURE_FISHED, 1);
            }
        }
    }
}

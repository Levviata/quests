/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.game;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.Loader;

import net.darkhax.gamestages.GameStageHelper;

/**
 * Stage tasks and rewards go through here. Game Stages is optional: without it every call answers false, so stage tasks
 * never complete and stage rewards can't be claimed. Game Stages classes are only touched once it is known to be loaded.
 */
public final class Stages {

    private Stages() {}

    public static boolean available() {
        return Loader.isModLoaded("gamestages");
    }

    public static boolean has(EntityPlayerMP player, String stage) {
        return available() && GameStageHelper.hasStage(player, stage);
    }

    /** Gives the player the stage, or takes it away, and tells their client. */
    public static boolean set(EntityPlayerMP player, String stage, boolean remove) {
        if (!available()) {
            return false;
        }
        if (remove) {
            GameStageHelper.removeStage(player, stage);
        } else {
            GameStageHelper.addStage(player, stage);
        }
        GameStageHelper.syncPlayer(player);
        return true;
    }
}

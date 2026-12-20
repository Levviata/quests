/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.mixin;

import java.util.Random;

import net.minecraft.world.World;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.levviata.reflibquests.game.StructureRecorder;

@Pseudo
@Mixin(targets = "com.bobmowzie.mowziesmobs.server.world.structure.StructureWroughtnautRoom", remap = false)
public abstract class WroughtnautRoomMixin {

    private static final String METHOD = "tryWroughtChamber(Lnet/minecraft/world/World;Ljava/util/Random;II)V";

    @Inject(method = METHOD, at = @At("HEAD"), require = 0)
    private static void reflibquests$generateStarts(World world, Random rand, int x, int z, CallbackInfo ci) {
        StructureRecorder.beginGenerator("com.bobmowzie.mowziesmobs.server.world.structure.StructureWroughtnautRoom", world);
    }

    @Inject(method = METHOD, at = @At("RETURN"), require = 0)
    private static void reflibquests$generateEnds(World world, Random rand, int x, int z, CallbackInfo ci) {
        StructureRecorder.end();
    }
}

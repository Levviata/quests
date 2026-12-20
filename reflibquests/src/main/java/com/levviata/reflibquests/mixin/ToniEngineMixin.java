/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.levviata.reflibquests.game.StructureRecorder;

@Pseudo
@Mixin(targets = "net.tonicarter.tonistructures.core.Engine", remap = false)
public abstract class ToniEngineMixin {

    private static final String PLACE = "place(Lnet/tonicarter/tonistructures/api/StructureDef;Lnet/tonicarter/tonistructures/api/Plan;Lnet/tonicarter/tonistructures/api/World;)V";

    @Inject(method = PLACE, at = @At("HEAD"), require = 0)
    private static void reflibquests$begin(@Coerce Object definition, @Coerce Object plan, @Coerce Object world, CallbackInfo ci) {
        StructureRecorder.beginNamed(definition);
    }

    @Inject(method = PLACE, at = @At("RETURN"), require = 0)
    private static void reflibquests$end(@Coerce Object definition, @Coerce Object plan, @Coerce Object world, CallbackInfo ci) {
        StructureRecorder.end();
    }
}

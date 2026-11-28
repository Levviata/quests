/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.game;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementRewards;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.ITextComponent;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import com.levviata.reflibquests.io.AdvancementList;

/**
 * Collects every advancement of the server for the editor. The client only knows the ones revealed to its player.
 *
 * <p>An advancement's icon and its unlocked recipes have no server-side getters, so their fields are found by type,
 * which holds under any set of field names.
 */
final class AdvancementCollector {

    private AdvancementCollector() {}

    static List<AdvancementList.Info> collect(MinecraftServer server) {
        List<AdvancementList.Info> out = new ArrayList<>();
        for (Advancement a : server.getAdvancementManager().getAdvancements()) {
            DisplayInfo display = a.getDisplay();
            ItemStack icon = ItemStack.EMPTY;
            if (display != null) {
                for (Object value : fields(DisplayInfo.class, display, ItemStack.class)) {
                    icon = (ItemStack) value;
                }
            }
            List<IRecipe> recipes = recipes(a.getRewards());
            List<String> criteria = new ArrayList<>(a.getCriteria().keySet());
            criteria.sort(String.CASE_INSENSITIVE_ORDER);
            out.add(new AdvancementList.Info(a.getId().toString(), display != null, item(icon), criteria, !recipes.isEmpty(),
                    recipes.isEmpty() ? AdvancementList.Item.NONE : item(recipes.get(0).getRecipeOutput()),
                    display == null ? "" : ITextComponent.Serializer.componentToJson(display.getTitle())));
        }
        out.sort(Comparator.comparing(AdvancementList.Info::id));
        return out;
    }

    /** The registered recipes among the rewards, in their listed order. Loot table names match no recipe. */
    private static List<IRecipe> recipes(AdvancementRewards rewards) {
        List<IRecipe> out = new ArrayList<>();
        for (Object value : fields(AdvancementRewards.class, rewards, ResourceLocation[].class)) {
            for (ResourceLocation name : (ResourceLocation[]) value) {
                IRecipe recipe = ForgeRegistries.RECIPES.getValue(name);
                if (recipe != null) {
                    out.add(recipe);
                }
            }
        }
        return out;
    }

    private static List<Object> fields(Class<?> owner, Object instance, Class<?> type) {
        List<Object> out = new ArrayList<>();
        for (Field field : owner.getDeclaredFields()) {
            if (field.getType() == type && !Modifier.isStatic(field.getModifiers())) {
                try {
                    field.setAccessible(true);
                    Object value = field.get(instance);
                    if (value != null) {
                        out.add(value);
                    }
                } catch (IllegalAccessException ex) {
                    throw new IllegalStateException(ex);
                }
            }
        }
        return out;
    }

    private static AdvancementList.Item item(ItemStack stack) {
        if (stack.isEmpty() || stack.getItem().getRegistryName() == null) {
            return AdvancementList.Item.NONE;
        }
        return new AdvancementList.Item(stack.getItem().getRegistryName().toString(), stack.getMetadata(),
                stack.getTagCompound() == null ? "" : stack.getTagCompound().toString());
    }
}

/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.client;

import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import com.levviata.reflibquests.ReflibQuestsMod;

@SideOnly(Side.CLIENT)
final class JeiBridge {

    private JeiBridge() {}

    static boolean available() {
        return Loader.isModLoaded("jei");
    }

    static boolean showRecipes(ItemStack stack) {
        return show(stack, "OUTPUT");
    }

    /** JEI's uses screen for the item. */
    static boolean showUses(ItemStack stack) {
        return show(stack, "INPUT");
    }

    private static boolean show(ItemStack stack, String modeName) {
        if (!available() || stack.isEmpty()) {
            return false;
        }
        try {
            Object runtime = Class.forName("mezz.jei.Internal").getMethod("getRuntime").invoke(null);
            if (runtime == null) {
                return false;
            }
            Object registry = runtime.getClass().getMethod("getRecipeRegistry").invoke(runtime);
            Class<?> mode = Class.forName("mezz.jei.api.recipe.IFocus$Mode");
            Object focus = registry.getClass().getMethod("createFocus", mode, Object.class)
                    .invoke(registry, Enum.valueOf(mode.asSubclass(Enum.class), modeName), stack);
            Object gui = runtime.getClass().getMethod("getRecipesGui").invoke(runtime);
            gui.getClass().getMethod("show", Class.forName("mezz.jei.api.recipe.IFocus")).invoke(gui, focus);
            return true;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError ex) {
            ReflibQuestsMod.LOGGER.debug("Cannot open the JEI recipe screen: {}", ex.toString());
            return false;
        }
    }

    /** One of JEI's key bindings ("showRecipe", "showUses", "bookmark"), or null when JEI does not have it. */
    private static net.minecraft.client.settings.KeyBinding binding(String name) {
        try {
            Object key = Class.forName("mezz.jei.config.KeyBindings").getField(name).get(null);
            return key instanceof net.minecraft.client.settings.KeyBinding kb ? kb : null;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError ex) {
            return null;
        }
    }

    /**
     * Whether {@code keyCode} is JEI's key for {@code name}. A key bound without a modifier still counts while Shift is held, which
     * the inspect panel needs. Falls back to {@code defaultKey} when JEI's bindings cannot be read.
     */
    static boolean matches(String name, int keyCode, int defaultKey) {
        net.minecraft.client.settings.KeyBinding kb = binding(name);
        if (kb == null) {
            return keyCode == defaultKey;
        }
        net.minecraftforge.client.settings.KeyModifier mod = kb.getKeyModifier();
        return kb.getKeyCode() == keyCode && (mod == net.minecraftforge.client.settings.KeyModifier.NONE || mod.isActive(kb.getKeyConflictContext()));
    }

    /** What JEI shows for its bookmark key, such as "A". */
    static String bookmarkKeyName() {
        net.minecraft.client.settings.KeyBinding kb = binding("bookmark");
        return kb == null ? org.lwjgl.input.Keyboard.getKeyName(org.lwjgl.input.Keyboard.KEY_A) : kb.getDisplayName();
    }

    /** Adds the item to JEI's bookmarks, or removes it when it is already there, the way JEI's own key does. */
    static boolean bookmark(ItemStack stack) {
        if (!available() || stack.isEmpty()) {
            return false;
        }
        try {
            java.lang.reflect.Field handlerField = Class.forName("mezz.jei.Internal").getDeclaredField("inputHandler");
            handlerField.setAccessible(true);
            Object handler = handlerField.get(null);
            if (handler == null) {
                return false;
            }
            java.lang.reflect.Field listField = handler.getClass().getDeclaredField("bookmarkList");
            listField.setAccessible(true);
            Object list = listField.get(handler);
            Class<?> config = Class.forName("mezz.jei.config.Config");
            boolean overlay = (Boolean) config.getMethod("isBookmarkOverlayEnabled").invoke(null);
            ItemStack one = stack.copy();
            one.setCount(1);
            if ((Boolean) list.getClass().getMethod("remove", Object.class).invoke(list, one)) {
                if ((Boolean) list.getClass().getMethod("isEmpty").invoke(list) && overlay) {
                    config.getMethod("toggleBookmarkEnabled").invoke(null);
                }
                return true;
            }
            if (!overlay) {
                config.getMethod("toggleBookmarkEnabled").invoke(null);
            }
            return (Boolean) list.getClass().getMethod("add", Object.class).invoke(list, one);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError ex) {
            ReflibQuestsMod.LOGGER.debug("Cannot bookmark in JEI: {}", ex.toString());
            return false;
        }
    }
}

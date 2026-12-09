/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.client;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

import net.minecraft.client.gui.GuiScreen;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import com.levviata.reflibquests.model.ItemCaps;

/**
 * The panel behind the three-dots button of the item selector: the item's metadata, its display name and its capabilities.
 * Accepting hands the changed stack back to the selector.
 */
@SideOnly(Side.CLIENT)
final class ItemOptionsScreen extends SettingsScreen {

    private final ItemStack stack;
    private final Consumer<ItemStack> applied;
    private final Map<String, String> values = new LinkedHashMap<>();

    ItemOptionsScreen(GuiScreen parent, ItemStack stack, Consumer<ItemStack> applied) {
        super(parent, "Item Options");
        this.stack = stack.copy();
        this.applied = applied;
        values.put("id", String.valueOf(stack.getItem().getRegistryName()));
        values.put("meta", String.valueOf(stack.getMetadata()));
        values.put("name", stack.hasDisplayName() ? stack.getDisplayName() : "");
        NBTTagCompound caps = capsOf(stack);
        values.put("caps", caps == null ? "" : caps.toString());

        text("ID", () -> values.get("id"), this::setId).plainText()
                .tip("The item's registry name, like minecraft:stone. Changing it resets the metadata, display name and capabilities.")
                .defaults(String.valueOf(stack.getItem().getRegistryName())).invalidIf(() -> !idFound(values.get("id")));
        number("Metadata", true, () -> values.get("meta"), v -> values.put("meta", String.valueOf(Math.max(0, Math.min(32766, Integer.parseInt(v.strip()))))))
                .tip("The item's metadata value, also called its damage. Blank is 0.").defaults("0").range("0", "32766");
        text("Display Name", () -> values.get("name"), v -> values.put("name", v))
                .tip("Gives the item a custom name, like an anvil does. Blank removes it.").defaults("");
        Entry capsRow = text("Capabilities", () -> values.get("caps"), v -> values.put("caps", v))
                .tip("The item's ForgeCaps data. The item must have all of it to count, whatever the NBT Mode is.");
        capsRow.plain = true;
        capsRow.formatted(v -> {
            try {
                int n = v.isBlank() ? 0 : net.minecraft.nbt.JsonToNBT.getTagFromJson(v).getKeySet().size();
                return n == 0 ? "None" : "[ " + n + " entr" + (n == 1 ? "y" : "ies") + " ]";
            } catch (net.minecraft.nbt.NBTException ex) {
                return "[ invalid ]";
            }
        });
        capsRow.defaults("");
        capsRow.pick = done -> net.minecraft.client.Minecraft.getMinecraft().displayGuiScreen(
                new QuickNbtScreen(this, values.get("caps").isBlank() ? "{}" : values.get("caps"),
                        tag -> done.accept(tag.isEmpty() ? "" : tag.toString())));
    }

    private static final String ID_NOT_FOUND = "Registry name (ID) not found, old ID will be saved instead";

    /** True when {@code id} names a registered item. */
    private static boolean idFound(String id) {
        if (id == null || id.isBlank()) {
            return false;
        }
        ResourceLocation rl = new ResourceLocation(id.strip());
        return ForgeRegistries.ITEMS.containsKey(rl);
    }

    /** A new valid id starts the item over: the metadata, display name and capabilities go back to their defaults. */
    private void setId(String raw) {
        String id = raw.strip();
        String before = values.get("id");
        values.put("id", id);
        if (idFound(id) && !id.equals(before)) {
            values.put("meta", "0");
            values.put("name", "");
            values.put("caps", "");
        }
    }

    @Override
    protected String footerMessage() {
        return idFound(values.get("id")) ? "" : ID_NOT_FOUND;
    }

    @Override
    protected String footerReserve() {
        return ID_NOT_FOUND;
    }

    private static NBTTagCompound capsOf(ItemStack stack) {
        if (!stack.hasTagCompound() || !stack.getTagCompound().hasKey(ItemCaps.KEY)) {
            return null;
        }
        return stack.getTagCompound().getCompoundTag(ItemCaps.KEY);
    }

    @Override
    protected void accepted() {
        ItemStack out = stack.copy();
        // An id that is not an item leaves the old one; a valid new id makes a fresh stack of the same count, with no NBT.
        String newId = values.get("id").strip();
        if (idFound(newId) && !newId.equals(String.valueOf(stack.getItem().getRegistryName()))) {
            out = new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation(newId)), stack.getCount(), 0);
        }
        int meta;
        try {
            meta = Math.max(0, Math.min(32766, Integer.parseInt(values.get("meta").strip())));
        } catch (NumberFormatException ex) {
            meta = 0;
        }
        out.setItemDamage(meta);
        if (values.get("name").isBlank()) {
            out.clearCustomName();
        } else {
            out.setStackDisplayName(values.get("name"));
        }
        NBTTagCompound tag = out.hasTagCompound() ? out.getTagCompound() : new NBTTagCompound();
        tag.removeTag(ItemCaps.KEY);
        if (!values.get("caps").isBlank()) {
            try {
                NBTTagCompound caps = net.minecraft.nbt.JsonToNBT.getTagFromJson(values.get("caps"));
                if (!caps.isEmpty()) {
                    tag.setTag(ItemCaps.KEY, caps);
                }
            } catch (net.minecraft.nbt.NBTException ex) {
                // Capabilities that are not valid NBT are left out.
            }
        }
        out.setTagCompound(tag.isEmpty() ? null : tag);
        applied.accept(out);
    }

    @Override
    protected void cancelled() {

    }
}

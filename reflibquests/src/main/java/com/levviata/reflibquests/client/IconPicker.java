/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.client;

import java.util.List;
import java.util.function.Consumer;

import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import org.lwjgl.input.Mouse;

import com.levviata.reflib.api.data.DataNode;

@SideOnly(Side.CLIENT)
final class IconPicker {

    static final String KEEP = "Unchanged";
    static final String CLEAR = "Clear";
    static final java.util.List<String> ICON_CHOICES = java.util.List.of(KEEP, CLEAR);

    private IconPicker() {}

    static SettingsScreen.Entry decorate(SettingsScreen.Entry row, DataNode.Compound current) {
        row.pick = done -> open(done);
        row.formatted(v -> describe(v, current));
        return row;
    }

    static String describe(String value, DataNode.Compound current) {
        if (value.equals(CLEAR)) {
            return "None";
        }
        if (value.startsWith("image:")) {
            return value.substring(6);
        }
        if (value.startsWith("item:")) {
            String[] parts = value.substring(5).split("[|]", 3);
            Item item = Item.getByNameOrId(parts[0]);
            if (item != null) {
                ItemStack shown = new ItemStack(item, 1, parts.length < 2 ? 0 : parse(parts[1]));
                return shown.getDisplayName();
            }
            return parts[0];
        }
        if (current == null || current.entries().isEmpty()) {
            return "None";
        }
        if (current.entries().containsKey("task")) {
            return "Task Icon";
        }
        String image = current.getString("image", "");
        if (!image.isEmpty()) {
            return image;
        }
        ItemStack stack = QuestText.stackOf(current);
        return stack == null || stack.isEmpty() ? "None" : stack.getDisplayName();
    }

    private static int parse(String s) {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException ex) {
            return 0;
        }
    }

    static DataNode.Compound edit(String kind, String id, String value) {
        if (value.equals(KEEP) || value.equals("None")) {
            return null;
        }
        DataNode.Compound a = DataNode.Compound.empty().with("kind", kind).with("id", id);
        if (value.startsWith("image:")) {
            return a.with("mode", "image").with("image", value.substring(6));
        }
        if (value.startsWith("item:")) {

            String[] parts = value.substring(5).split("[|]", 3);
            DataNode.Compound item = DataNode.Compound.empty().with("id", parts[0]);
            if (parts.length > 1 && parse(parts[1]) > 0) {
                item = item.with("damage", parse(parts[1]));
            }
            if (parts.length > 2 && !parts[2].isBlank()) {
                DataNode.Compound nbt = com.levviata.reflibquests.model.BookEditor.parseNbt(parts[2]);
                if (nbt != null && !nbt.entries().isEmpty()) {
                    item = item.with("nbt", nbt);
                }
            }
            return a.with("mode", "item").with("item", item);
        }
        return a.with("mode", value.equals("Held Item") ? "held" : "clear");
    }

    private static void open(Consumer<String> done) {
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getMinecraft();
        ScaledResolution res = new ScaledResolution(mc);
        int x = Mouse.getX() / res.getScaleFactor();
        int y = (mc.displayHeight - Mouse.getY()) / res.getScaleFactor();
        GuiScreen parent = mc.currentScreen;
        mc.displayGuiScreen(new PopupMenu(parent, x, y, List.of(
                new PopupMenu.Item("Item Icon", "item:minecraft:diamond", () -> mc.displayGuiScreen(SelectorScreen.items(parent,
                        stack -> done.accept(stack.isEmpty() ? CLEAR
                                : "item:" + stack.getItem().getRegistryName() + (stack.getMetadata() > 0 || stack.hasTagCompound() ? "|" + stack.getMetadata() : "")
                                + (stack.hasTagCompound() && !stack.getTagCompound().isEmpty() ? "|" + stack.getTagCompound() : ""))).allowEmpty())),
                new PopupMenu.Item("Image Icon", "lib:art",
                        () -> mc.displayGuiScreen(SelectorScreen.images(parent, id -> done.accept(id.isEmpty() ? CLEAR : "image:" + id)).allowEmpty())))));
    }
}

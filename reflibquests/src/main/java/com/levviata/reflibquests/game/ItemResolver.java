/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.game;

import javax.annotation.Nullable;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.JsonToNBT;
import net.minecraft.nbt.NBTException;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.oredict.OreDictionary;

import com.levviata.reflib.api.data.DataNode;
import com.levviata.reflibquests.io.IdMap;

public final class ItemResolver {

    /** {@code caps} is the item's {@code ForgeCaps} data; unlike {@code nbt} it is checked whatever the NBT Mode is. */
    public record Resolved(Item item, int meta, int count, @Nullable NBTTagCompound nbt, @Nullable NBTTagCompound caps) {

        public Resolved(Item item, int meta, int count) {
            this(item, meta, count, null, null);
        }

        public Resolved(Item item, int meta, int count, @Nullable NBTTagCompound nbt) {
            this(item, meta, count, nbt, null);
        }

        public ItemStack toStack(int amount) {
            int damage = meta == OreDictionary.WILDCARD_VALUE ? 0 : meta;
            if (caps != null) {
                NBTTagCompound full = new NBTTagCompound();
                full.setString("id", String.valueOf(item.getRegistryName()));
                full.setByte("Count", (byte) 1);
                full.setShort("Damage", (short) damage);
                if (nbt != null) {
                    full.setTag("tag", nbt.copy());
                }
                full.setTag("ForgeCaps", caps.copy());
                ItemStack made = new ItemStack(full);
                if (!made.isEmpty()) {
                    made.setCount(amount);
                    return made;
                }
            }
            ItemStack stack = new ItemStack(item, amount, damage);
            if (nbt != null) {
                stack.setTagCompound(nbt.copy());
            }
            return stack;
        }

        public boolean matches(ItemStack have, MatchRules rules) {
            return !have.isEmpty() && have.getItem() == item
                    && metaMatches(have, rules)
                    && rules.nbt().test(nbt, have.getTagCompound())
                    && capsMatch(have);
        }

        /** Every capability value the task names must be in the item's, whatever the NBT Mode is. */
        private boolean capsMatch(ItemStack have) {
            if (caps == null) {
                return true;
            }
            return net.minecraft.nbt.NBTUtil.areNBTEquals(caps, have.serializeNBT().getCompoundTag("ForgeCaps"), true);
        }

        private boolean metaMatches(ItemStack have, MatchRules rules) {
            if (rules.ignoreMetadata() || meta == OreDictionary.WILDCARD_VALUE) {
                return true;
            }
            if (rules.ignoreDamage() && item.isDamageable()) {
                return variant(have) == variant(toStack(1));
            }
            return have.getMetadata() == meta;
        }
    }

    static int variant(ItemStack stack) {
        return stack.isItemDamaged() ? stack.getMetadata() - stack.getItemDamage() : stack.getMetadata();
    }

    @Nullable
    private static NBTTagCompound capsOf(DataNode.Compound c) {
        DataNode.Compound data = c.getCompound("caps");
        if (data.entries().isEmpty()) {
            return null;
        }
        try {
            return JsonToNBT.getTagFromJson(com.levviata.reflib.api.data.Snbt.printCompact(data));
        } catch (NBTException | RuntimeException ex) {
            return null;
        }
    }

    @Nullable
    private static NBTTagCompound nbtOf(DataNode.Compound c) {
        DataNode.Compound data = c.has("nbt") ? c.getCompound("nbt") : c.getCompound("tag");
        if (data.entries().isEmpty()) {
            return null;
        }
        try {
            return JsonToNBT.getTagFromJson(com.levviata.reflib.api.data.Snbt.printCompact(data));
        } catch (NBTException | RuntimeException ex) {
            return null;
        }
    }

    private ItemResolver() {}

    @Nullable
    public static Resolved resolve(@Nullable DataNode spec, IdMap map) {
        String id;
        int count = 1;
        int damage = -1;
        NBTTagCompound nbt = null;
        NBTTagCompound caps = null;
        if (spec instanceof DataNode.Str s) {
            id = s.value();
        } else if (spec instanceof DataNode.Compound c) {
            id = c.getString("id", "");
            count = Math.max(1, c.getInt("count", c.getInt("Count", 1)));
            damage = c.has("damage") ? c.getInt("damage", -1) : c.has("Damage") ? c.getInt("Damage", -1) : c.getInt("meta", -1);
            nbt = nbtOf(c);
            caps = capsOf(c);
        } else {
            return null;
        }
        if (id.isEmpty()) {
            return null;
        }
        IdMap.ItemTarget target = map.item(id);
        if (!target.name().equals(id) && ForgeRegistries.ITEMS.containsKey(new ResourceLocation(id))) {

            target = new IdMap.ItemTarget(id, 0, false);
        }
        ResourceLocation rl = new ResourceLocation(target.name());
        if (!ForgeRegistries.ITEMS.containsKey(rl)) {
            return null;
        }
        Item item = ForgeRegistries.ITEMS.getValue(rl);
        if (item == null) {
            return null;
        }

        boolean namedHere = ForgeRegistries.ITEMS.containsKey(new ResourceLocation(id));
        int meta = damage >= 0 && namedHere ? damage : target.hasMeta() ? target.meta() : damage >= 0 ? damage : OreDictionary.WILDCARD_VALUE;
        return new Resolved(item, meta, count, nbt, caps);
    }
}

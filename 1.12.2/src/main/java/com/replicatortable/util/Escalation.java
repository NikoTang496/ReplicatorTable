package com.replicatortable.util;

import java.security.MessageDigest;

import com.replicatortable.config.ModConfig;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

/**
 * 每玩家的"已复制次数"记账。
 *
 * 两种键：
 *   itemKey = 注册名 + ":" + meta      -> strict / item 模式下的计费用
 *   nbtKey  = itemKey + 完整 NBT 的 SHA-1 -> 显示次数用（strict / full）
 *
 * 数据存在玩家持久 NBT（PlayerPersisted）里，随玩家存档走。
 */
public final class Escalation {

    private static final String ROOT = "replicatortable:copies";

    private Escalation() {
    }

    private static NBTTagCompound persisted(EntityPlayer player) {
        NBTTagCompound data = player.getEntityData();
        NBTTagCompound persisted = data.getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG);
        if (!data.hasKey(EntityPlayer.PERSISTED_NBT_TAG, 10)) {
            data.setTag(EntityPlayer.PERSISTED_NBT_TAG, persisted);
        }
        return persisted;
    }

    private static NBTTagCompound root(EntityPlayer player) {
        NBTTagCompound persisted = persisted(player);
        if (!persisted.hasKey(ROOT, 10)) {
            persisted.setTag(ROOT, new NBTTagCompound());
        }
        return persisted.getCompoundTag(ROOT);
    }

    public static String itemKey(ItemStack stack) {
        if (stack.isEmpty()) {
            return "empty";
        }
        String id = stack.getItem().getRegistryName() == null
                ? "unknown" : stack.getItem().getRegistryName().toString();
        return id + ":" + stack.getMetadata();
    }

    public static String nbtKey(ItemStack stack) {
        String base = itemKey(stack);
        NBTTagCompound tag = stack.getTagCompound();
        if (tag == null) {
            return base;
        }
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-1");
            byte[] digest = md.digest(tag.toString().getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder(base.length() + 1 + digest.length * 2);
            sb.append(base).append('#');
            for (byte b : digest) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            return base + "#" + tag.toString().hashCode();
        }
    }

    /** 计费次数 */
    public static int priceCount(EntityPlayer player, ItemStack stack) {
        return read(player, "full".equals(ModConfig.escalationMode) ? nbtKey(stack) : itemKey(stack));
    }

    /** 显示次数 */
    public static int displayCount(EntityPlayer player, ItemStack stack) {
        return read(player, "item".equals(ModConfig.escalationMode) ? itemKey(stack) : nbtKey(stack));
    }

    private static int read(EntityPlayer player, String key) {
        return root(player).getInteger(key);
    }

    public static void increment(EntityPlayer player, ItemStack stack) {
        NBTTagCompound root = root(player);
        String pk = "full".equals(ModConfig.escalationMode) ? nbtKey(stack) : itemKey(stack);
        String dk = "item".equals(ModConfig.escalationMode) ? itemKey(stack) : nbtKey(stack);
        root.setInteger(pk, root.getInteger(pk) + 1);
        if (!dk.equals(pk)) {
            root.setInteger(dk, root.getInteger(dk) + 1);
        }
        persisted(player).setTag(ROOT, root);
    }

    /** 本次复制的经验等级价格 */
    public static int cost(EntityPlayer player, ItemStack stack) {
        double multiplier = 1.0D;
        if (ModConfig.escalationEnabled) {
            multiplier += ModConfig.escalationStep * priceCount(player, stack);
            if (ModConfig.escalationCap > 0.0D && multiplier > ModConfig.escalationCap) {
                multiplier = ModConfig.escalationCap;
            }
        }
        int cost = (int) Math.round(ModConfig.costLevels * multiplier);
        return Math.max(1, cost);
    }
}

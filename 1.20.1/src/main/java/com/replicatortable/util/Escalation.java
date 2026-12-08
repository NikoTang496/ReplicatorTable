package com.replicatortable.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

import com.replicatortable.config.ModConfig;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * 每玩家的"已复制次数"记账，存在玩家持久数据（ForgeData）里。
 *   itemKey = 注册名 + ":" + damage   -> strict / item 模式的计费键
 *   nbtKey  = itemKey + 完整 NBT SHA-1 -> 显示次数用（strict / full）
 */
public final class Escalation {

    private static final String ROOT = "replicatortable:copies";

    private Escalation() {
    }

    private static CompoundTag root(Player player) {
        CompoundTag data = player.getPersistentData();
        if (!data.contains(ROOT, 10)) {
            data.put(ROOT, new CompoundTag());
        }
        return data.getCompound(ROOT);
    }

    public static String itemKey(ItemStack stack) {
        if (stack.isEmpty()) {
            return "empty";
        }
        ResourceLocation name = ForgeRegistries.ITEMS.getKey(stack.getItem());
        return (name == null ? "unknown" : name.toString()) + ":" + stack.getDamageValue();
    }

    public static String nbtKey(ItemStack stack) {
        String base = itemKey(stack);
        CompoundTag tag = stack.getTag();
        if (tag == null) {
            return base;
        }
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-1");
            byte[] digest = md.digest(tag.toString().getBytes(StandardCharsets.UTF_8));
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

    private static String mode() {
        return ModConfig.ESCALATION_MODE.get();
    }

    public static int priceCount(Player player, ItemStack stack) {
        return root(player).getInt("full".equals(mode()) ? nbtKey(stack) : itemKey(stack));
    }

    public static int displayCount(Player player, ItemStack stack) {
        return root(player).getInt("item".equals(mode()) ? itemKey(stack) : nbtKey(stack));
    }

    public static void increment(Player player, ItemStack stack) {
        CompoundTag root = root(player);
        String priceKey = "full".equals(mode()) ? nbtKey(stack) : itemKey(stack);
        String displayKey = "item".equals(mode()) ? itemKey(stack) : nbtKey(stack);
        root.putInt(priceKey, root.getInt(priceKey) + 1);
        if (!displayKey.equals(priceKey)) {
            root.putInt(displayKey, root.getInt(displayKey) + 1);
        }
        player.getPersistentData().put(ROOT, root);
    }

    /** 本次复制的经验等级价格 */
    public static int cost(Player player, ItemStack stack) {
        double multiplier = 1.0D;
        if (ModConfig.ESCALATION_ENABLED.get()) {
            multiplier += ModConfig.ESCALATION_STEP.get() * priceCount(player, stack);
            double cap = ModConfig.ESCALATION_CAP.get();
            if (cap > 0.0D && multiplier > cap) {
                multiplier = cap;
            }
        }
        int cost = (int) Math.round(ModConfig.COST_LEVELS.get() * multiplier);
        return Math.max(1, cost);
    }

    /** 纯等级减法：65 -> 35 -> 5；等级条内的进度保留，总经验按新等级重算 */
    public static void deductLevels(Player player, int levels) {
        player.experienceLevel -= levels;
        if (player.experienceLevel < 0) {
            player.experienceLevel = 0;
            player.experienceProgress = 0.0F;
        }
        int total = 0;
        for (int lv = 0; lv < player.experienceLevel; ++lv) {
            total += xpForLevel(lv);
        }
        total += (int) (player.experienceProgress * player.getXpNeededForNextLevel());
        player.totalExperience = total;
    }

    private static int xpForLevel(int level) {
        if (level <= 15) {
            return 2 * level + 7;
        }
        if (level <= 30) {
            return 5 * level - 38;
        }
        return 9 * level - 158;
    }
}
package com.replicatortable.config;

import java.io.File;

import com.replicatortable.ReplicatorTableMod;

import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.config.Configuration;

/**
 * 配置。启动时把路径与每一项的作用写进日志。
 */
public final class ModConfig {

    public static int costLevels = 30;
    public static boolean escalationEnabled = false;
    public static String escalationMode = "strict";
    public static double escalationStep = 0.2D;
    public static double escalationCap = 0.0D;
    public static int maxCopiesPerItem = 0;
    public static String[] blacklist = new String[0];
    public static boolean enableSounds = true;
    public static boolean enableParticles = true;
    public static boolean enableGhostPreview = true;
    public static boolean logConfigOnStart = true;

    private ModConfig() {
    }

    public static void load(File file) {
        Configuration cfg = new Configuration(file, true);
        cfg.load();

        costLevels = cfg.getInt("costLevels", "general", 30, 0, 1000,
                "每次复制消耗的经验等级。例：65 级扣到 35 级。");
        escalationEnabled = cfg.getBoolean("escalationEnabled", "general", false,
                "同一件物品第 2 次起涨价（30 -> 36 -> 42 -> 48 ...）。默认关闭。");
        escalationMode = cfg.getString("escalationMode", "general", "strict",
                "涨价计价键：strict = 按 item+meta 计价、按完整 NBT 计次；full = 全 NBT；item = 只看注册名+meta",
                new String[] { "strict", "full", "item" });
        escalationStep = cfg.getFloat("escalationStep", "general", 0.2F, 0.0F, 100.0F,
                "每多复制一次，倍率增加多少（0.2 = 第 2 次 x1.2）");
        escalationCap = (double) cfg.getFloat("escalationCap", "general", 0.0F, 0.0F, 100.0F,
                "倍率上限；0 = 不封顶");
        maxCopiesPerItem = cfg.getInt("maxCopiesPerItem", "general", 0, 0, 100000,
                "同一件物品最多复制几次；0 = 无限");
        blacklist = cfg.getStringList("blacklist", "general", new String[0],
                "禁止复制的物品注册名列表；留空 = 不限制（连复制台自身也能复制）");

        enableSounds = cfg.getBoolean("enableSounds", "client", true,
                "复制时播放桶装水 / 倒水音效");
        enableParticles = cfg.getBoolean("enableParticles", "client", true,
                "复制时生成淡宝蓝粒子");
        enableGhostPreview = cfg.getBoolean("enableGhostPreview", "client", true,
                "右槽显示左槽物品的灰色预览");
        logConfigOnStart = cfg.getBoolean("logConfigOnStart", "general", true,
                "启动时打印本配置文件的位置与每一项的作用");

        if (cfg.hasChanged()) {
            cfg.save();
        }

        if (logConfigOnStart && ReplicatorTableMod.logger != null) {
            log(file);
        }
    }

    private static void log(File file) {
        ReplicatorTableMod.logger.info("配置文件位置: {}", file.getAbsolutePath());
        ReplicatorTableMod.logger.info("  costLevels = {}            每次复制消耗的经验等级；等级不足时箭头变红不可点", costLevels);
        ReplicatorTableMod.logger.info("  escalationEnabled = {}     同一物品第 2 次起涨价（30->36->42->48…）", escalationEnabled);
        ReplicatorTableMod.logger.info("  escalationMode = {}        计价键：strict=按item+meta计价/按NBT计次", escalationMode);
        ReplicatorTableMod.logger.info("  escalationStep = {}        每多复制一次，倍率 +{}", escalationStep, escalationStep);
        ReplicatorTableMod.logger.info("  escalationCap = {}         倍率上限，0 = 不封顶", escalationCap);
        ReplicatorTableMod.logger.info("  maxCopiesPerItem = {}      同一物品最多复制次数，0 = 无限", maxCopiesPerItem);
        ReplicatorTableMod.logger.info("  blacklist = {}             禁止复制的物品，空 = 不限制（含复制台自身）", blacklist.length);
        ReplicatorTableMod.logger.info("  enableSounds = {}          桶装水 / 倒水音效", enableSounds);
        ReplicatorTableMod.logger.info("  enableParticles = {}       淡宝蓝粒子", enableParticles);
        ReplicatorTableMod.logger.info("  enableGhostPreview = {}    右槽灰色预览", enableGhostPreview);
    }

    public static boolean isBlacklisted(ItemStack stack) {
        if (blacklist == null || blacklist.length == 0) {
            return false;
        }
        if (stack.isEmpty()) {
            return false;
        }
        ResourceLocation name = stack.getItem().getRegistryName();
        if (name == null) {
            return false;
        }
        String id = name.toString();
        for (String s : blacklist) {
            if (s != null && s.trim().equalsIgnoreCase(id)) {
                return true;
            }
        }
        return false;
    }
}

package com.replicatortable.config;

import com.replicatortable.ReplicatorTableMod;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.config.ModConfigEvent;

@Mod.EventBusSubscriber(modid = ReplicatorTableMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ModConfig {

    private static final ForgeConfigSpec.Builder B = new ForgeConfigSpec.Builder();

    public static final ForgeConfigSpec.IntValue COST_LEVELS = B
            .comment("每次复制消耗的经验等级（例：65 级扣到 35 级）")
            .defineInRange("costLevels", 30, 0, 1000);

    public static final ForgeConfigSpec.BooleanValue ESCALATION_ENABLED = B
            .comment("同一件物品第 2 次起涨价（30 -> 36 -> 42 -> 48 ...），默认关闭")
            .define("escalationEnabled", false);

    public static final ForgeConfigSpec.ConfigValue<String> ESCALATION_MODE = B
            .comment("涨价计价键：strict = 按 item 计价/按 NBT 计次；full = 全 NBT；item = 只看注册名")
            .defineInList("escalationMode", "strict", java.util.List.of("strict", "full", "item"));

    public static final ForgeConfigSpec.DoubleValue ESCALATION_STEP = B
            .comment("每多复制一次，倍率增加多少（0.2 = 第 2 次 x1.2）")
            .defineInRange("escalationStep", 0.2D, 0.0D, 100.0D);

    public static final ForgeConfigSpec.DoubleValue ESCALATION_CAP = B
            .comment("倍率上限；0 = 不封顶")
            .defineInRange("escalationCap", 0.0D, 0.0D, 100.0D);

    public static final ForgeConfigSpec.IntValue MAX_COPIES = B
            .comment("同一件物品最多复制几次；0 = 无限")
            .defineInRange("maxCopiesPerItem", 0, 0, 100000);

    public static final ForgeConfigSpec.ConfigValue<java.util.List<? extends String>> BLACKLIST = B
            .comment("禁止复制的物品注册名列表；留空 = 不限制（连复制台自身也能复制）")
            .defineListAllowEmpty(java.util.List.of("blacklist"), java.util.List::of, o -> o instanceof String);

    public static final ForgeConfigSpec.BooleanValue ENABLE_SOUNDS = B
            .comment("复制时播放桶装水 / 倒水音效")
            .define("enableSounds", true);

    public static final ForgeConfigSpec.BooleanValue ENABLE_PARTICLES = B
            .comment("复制时生成淡宝蓝粒子")
            .define("enableParticles", true);

    public static final ForgeConfigSpec.BooleanValue ENABLE_GHOST = B
            .comment("右槽显示左槽物品的灰色预览")
            .define("enableGhostPreview", true);

    public static final ForgeConfigSpec.BooleanValue LOG_ON_START = B
            .comment("启动时打印本配置文件的位置与每一项的作用")
            .define("logConfigOnStart", true);

    public static final ForgeConfigSpec SPEC = B.build();

    private ModConfig() {
    }

    @SubscribeEvent
    public static void onLoad(ModConfigEvent.Loading event) {
        if (event.getConfig().getSpec() == SPEC) {
            log();
        }
    }

    @SubscribeEvent
    public static void onReload(ModConfigEvent.Reloading event) {
        if (event.getConfig().getSpec() == SPEC) {
            log();
        }
    }

    private static void log() {
        if (!LOG_ON_START.get()) {
            return;
        }
        ReplicatorTableMod.LOGGER.info("配置文件: {}",
                net.minecraftforge.fml.loading.FMLPaths.CONFIGDIR.get().resolve("replicatortable-common.toml"));
        ReplicatorTableMod.LOGGER.info("  costLevels = {}            每次复制消耗的经验等级", COST_LEVELS.get());
        ReplicatorTableMod.LOGGER.info("  escalationEnabled = {}     同一物品第 2 次起涨价", ESCALATION_ENABLED.get());
        ReplicatorTableMod.LOGGER.info("  escalationMode = {}        计价键", ESCALATION_MODE.get());
        ReplicatorTableMod.LOGGER.info("  escalationStep = {}        每多复制一次倍率增量", ESCALATION_STEP.get());
        ReplicatorTableMod.LOGGER.info("  escalationCap = {}         倍率上限，0 = 不封顶", ESCALATION_CAP.get());
        ReplicatorTableMod.LOGGER.info("  maxCopiesPerItem = {}      同一物品最多复制次数，0 = 无限", MAX_COPIES.get());
        ReplicatorTableMod.LOGGER.info("  blacklist = {}             禁止复制的物品，空 = 不限制", BLACKLIST.get().size());
        ReplicatorTableMod.LOGGER.info("  enableSounds = {}          桶装水 / 倒水音效", ENABLE_SOUNDS.get());
        ReplicatorTableMod.LOGGER.info("  enableParticles = {}       淡宝蓝粒子", ENABLE_PARTICLES.get());
        ReplicatorTableMod.LOGGER.info("  enableGhostPreview = {}    右槽灰色预览", ENABLE_GHOST.get());
    }

    public static boolean isBlacklisted(ItemStack stack) {
        java.util.List<? extends String> list = BLACKLIST.get();
        if (list.isEmpty() || stack.isEmpty()) {
            return false;
        }
        ResourceLocation name = net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (name == null) {
            return false;
        }
        String id = name.toString();
        for (String s : list) {
            if (s != null && s.trim().equalsIgnoreCase(id)) {
                return true;
            }
        }
        return false;
    }
}
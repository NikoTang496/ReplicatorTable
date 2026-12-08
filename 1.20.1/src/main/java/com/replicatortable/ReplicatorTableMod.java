package com.replicatortable;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;
import com.replicatortable.block.BlockReplicatorTable;
import com.replicatortable.config.ModConfig;
import com.replicatortable.menu.MenuReplicatorTable;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig.Type;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod(ReplicatorTableMod.MODID)
public class ReplicatorTableMod {

    public static final String MODID = "replicatortable";
    public static final Logger LOGGER = LogUtils.getLogger();

    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, MODID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MODID);
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, MODID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    public static final RegistryObject<Block> BLOCK =
            BLOCKS.register("replicator_table", BlockReplicatorTable::new);

    public static final RegistryObject<Item> ITEM =
            ITEMS.register("replicator_table", () -> new BlockItem(BLOCK.get(), new Item.Properties()));

    public static final RegistryObject<MenuType<MenuReplicatorTable>> MENU =
            MENUS.register("replicator_table",
                    () -> IForgeMenuType.create((id, inv, buf) -> new MenuReplicatorTable(id, inv, buf.readBlockPos())));

    public static final RegistryObject<CreativeModeTab> TAB =
            TABS.register(MODID, () -> CreativeModeTab.builder()
                    .icon(() -> new ItemStack(ITEM.get()))
                    .title(Component.translatable("itemGroup.replicatortable"))
                    .displayItems((params, output) -> output.accept(ITEM.get()))
                    .build());

    public ReplicatorTableMod() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        MENUS.register(modBus);
        TABS.register(modBus);
        ModLoadingContext.get().registerConfig(Type.COMMON, ModConfig.SPEC);
    }
}

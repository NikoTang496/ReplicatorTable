package com.replicatortable;

import org.apache.logging.log4j.Logger;

import com.replicatortable.block.BlockReplicatorTable;
import com.replicatortable.client.GuiHandler;
import com.replicatortable.config.ModConfig;
import com.replicatortable.util.SoundScheduler;

import net.minecraft.block.Block;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import net.minecraftforge.registries.IForgeRegistry;

@Mod(modid = ReplicatorTableMod.MODID, name = ReplicatorTableMod.NAME, version = ReplicatorTableMod.VERSION,
        acceptedMinecraftVersions = "[1.12,1.12.2]")
public class ReplicatorTableMod {

    public static final String MODID = "replicatortable";
    public static final String NAME = "Replicator Table";
    public static final String VERSION = "0.1.2";

    @Mod.Instance(MODID)
    public static ReplicatorTableMod INSTANCE;

    public static Logger logger;
    public static BlockReplicatorTable BLOCK;
    public static Item ITEM_BLOCK;

    /** 复制台自己的创造页 */
    public static final CreativeTabs TAB = new CreativeTabs(CreativeTabs.getNextID(), MODID) {
        @Override
        public ItemStack createIcon() {
            return new ItemStack(ReplicatorTableMod.BLOCK);
        }
    };

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        logger = event.getModLog();
        ModConfig.load(event.getSuggestedConfigurationFile());
        BLOCK = new BlockReplicatorTable();
        NetworkRegistry.INSTANCE.registerGuiHandler(this, new GuiHandler());
        MinecraftForge.EVENT_BUS.register(SoundScheduler.INSTANCE);
    }

    @Mod.EventBusSubscriber(modid = MODID)
    public static final class Registrar {

        @SubscribeEvent
        public static void onBlocks(RegistryEvent.Register<Block> event) {
            IForgeRegistry<Block> reg = event.getRegistry();
            reg.register(BLOCK);
        }

        @SubscribeEvent
        public static void onItems(RegistryEvent.Register<Item> event) {
            ITEM_BLOCK = new ItemBlock(BLOCK);
            ITEM_BLOCK.setRegistryName(BLOCK.getRegistryName());
            ITEM_BLOCK.setTranslationKey(BLOCK.getTranslationKey());
            event.getRegistry().register(ITEM_BLOCK);
        }

        @SideOnly(Side.CLIENT)
        @SubscribeEvent
        public static void onModels(ModelRegistryEvent event) {
            ModelLoader.setCustomModelResourceLocation(ITEM_BLOCK, 0,
                    new ModelResourceLocation(MODID + ":replicator_table", "inventory"));
        }
    }
}

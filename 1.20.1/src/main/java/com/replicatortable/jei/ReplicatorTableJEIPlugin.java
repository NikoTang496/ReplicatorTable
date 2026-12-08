package com.replicatortable.jei;

import com.replicatortable.ReplicatorTableMod;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

@JeiPlugin
public class ReplicatorTableJEIPlugin implements IModPlugin {

    private static final ResourceLocation UID = new ResourceLocation(ReplicatorTableMod.MODID, "jei_plugin");

    @Override
    public ResourceLocation getPluginUid() {
        return UID;
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        registration.addIngredientInfo(ReplicatorTableMod.ITEM.get(),
                Component.translatable("jei.replicatortable.desc"));
    }
}
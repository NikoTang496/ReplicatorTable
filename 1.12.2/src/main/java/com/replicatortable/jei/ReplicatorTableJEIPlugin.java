package com.replicatortable.jei;

import com.replicatortable.ReplicatorTableMod;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.IModRegistry;
import mezz.jei.api.JEIPlugin;
import net.minecraft.item.ItemStack;

/**
 * JEI：给复制台加一段说明页（合成表由配方 JSON 自动进 JEI）。
 */
@JEIPlugin
public class ReplicatorTableJEIPlugin implements IModPlugin {

    @Override
    public void register(IModRegistry registry) {
        registry.addDescription(new ItemStack(ReplicatorTableMod.BLOCK),
                "jei.replicatortable.desc");
    }
}

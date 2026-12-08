package com.replicatortable.client;

import com.replicatortable.container.ContainerReplicatorTable;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.network.IGuiHandler;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

public class GuiHandler implements IGuiHandler {

    @Override
    public Object getServerGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        if (id != 0) {
            return null;
        }
        return new ContainerReplicatorTable(player.inventory, world, new BlockPos(x, y, z));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public Object getClientGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        if (id != 0) {
            return null;
        }
        Container container = new ContainerReplicatorTable(player.inventory, world, new BlockPos(x, y, z));
        return ClientGuiFactory.create((ContainerReplicatorTable) container);
    }
}

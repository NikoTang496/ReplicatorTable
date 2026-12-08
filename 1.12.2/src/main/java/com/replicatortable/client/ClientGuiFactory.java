package com.replicatortable.client;

import com.replicatortable.container.ContainerReplicatorTable;

import net.minecraft.client.gui.GuiScreen;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * 把 GUI 类的加载隔离在客户端，服务端不会碰到 Gui 类。
 */
@SideOnly(Side.CLIENT)
public final class ClientGuiFactory {

    private ClientGuiFactory() {
    }

    public static GuiScreen create(ContainerReplicatorTable container) {
        return new GuiReplicatorTable(container);
    }
}

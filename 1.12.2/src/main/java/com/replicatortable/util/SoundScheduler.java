package com.replicatortable.util;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import net.minecraft.init.SoundEvents;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/**
 * 复制成功时的两段水声：立刻播"注水"，4 tick 后播"倒水"。
 */
public final class SoundScheduler {

    private static final class Pending {
        final World world;
        final BlockPos pos;
        int delay;

        Pending(World world, BlockPos pos, int delay) {
            this.world = world;
            this.pos = pos;
            this.delay = delay;
        }
    }

    private static final List<Pending> PENDING = new ArrayList<Pending>();

    public static final SoundScheduler INSTANCE = new SoundScheduler();

    private SoundScheduler() {
    }

    public static void scheduleEmpty(World world, BlockPos pos, int delayTicks) {
        PENDING.add(new Pending(world, pos, delayTicks));
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || PENDING.isEmpty()) {
            return;
        }
        Iterator<Pending> it = PENDING.iterator();
        while (it.hasNext()) {
            Pending pending = it.next();
            if (--pending.delay > 0) {
                continue;
            }
            it.remove();
            if (pending.world != null) {
                pending.world.playSound(null, pending.pos, SoundEvents.ITEM_BUCKET_EMPTY,
                        SoundCategory.BLOCKS, 0.8F, 1.0F);
            }
        }
    }
}

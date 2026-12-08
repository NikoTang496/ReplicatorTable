package com.replicatortable.container;

import com.replicatortable.block.BlockReplicatorTable;
import com.replicatortable.config.ModConfig;
import com.replicatortable.util.Escalation;
import com.replicatortable.util.SoundScheduler;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.IContainerListener;
import net.minecraft.inventory.InventoryBasic;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

/**
 * 铁砧式容器：左槽样机、右槽产物，两个槽都不落在方块上，关界面时退回玩家。
 */
public class ContainerReplicatorTable extends Container {

    public static final int FIELD_COST = 0;

    private final EntityPlayer player;
    private final World world;
    private final BlockPos pos;
    private final InventoryBasic inventory = new InventoryBasic("replicatortable", false, 2);

    private int cost;
    private int lastSent = -1;

    public ContainerReplicatorTable(InventoryPlayer playerInventory, World world, BlockPos pos) {
        this.player = playerInventory.player;
        this.world = world;
        this.pos = pos;

        // 左槽：样机，随意放
        super.addSlotToContainer(new Slot(inventory, 0, 44, 47));
        // 右槽：产物，只能拿不能放
        super.addSlotToContainer(new Slot(inventory, 1, 116, 47) {
            @Override
            public boolean isItemValid(ItemStack stack) {
                return false;
            }

            @Override
            public boolean canTakeStack(EntityPlayer who) {
                return super.getHasStack();
            }
        });

        for (int row = 0; row < 3; ++row) {
            for (int col = 0; col < 9; ++col) {
                super.addSlotToContainer(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
            }
        }
        for (int col = 0; col < 9; ++col) {
            super.addSlotToContainer(new Slot(playerInventory, col, 8 + col * 18, 142));
        }
    }

    public int getCost() {
        return cost;
    }

    public ItemStack getSample() {
        return inventory.getStackInSlot(0);
    }

    public ItemStack getOutput() {
        return inventory.getStackInSlot(1);
    }

    private int computeCost() {
        if (world.isRemote) {
            return cost;
        }
        ItemStack sample = inventory.getStackInSlot(0);
        if (sample.isEmpty()) {
            return 0;
        }
        return Escalation.cost(player, sample);
    }

    @Override
    public void addListener(IContainerListener listener) {
        super.addListener(listener);
        listener.sendWindowProperty(this, FIELD_COST, computeCost());
    }

    @Override
    public void detectAndSendChanges() {
        super.detectAndSendChanges();
        if (world.isRemote) {
            return;
        }
        int now = computeCost();
        if (now != lastSent) {
            lastSent = now;
            for (IContainerListener listener : super.listeners) {
                listener.sendWindowProperty(this, FIELD_COST, now);
            }
        }
    }

    @Override
    public void updateProgressBar(int id, int data) {
        if (id == FIELD_COST) {
            cost = data;
            lastSent = data;
        }
    }

    @Override
    public boolean enchantItem(EntityPlayer who, int id) {
        if (world.isRemote || id != 0) {
            return false;
        }
        ItemStack sample = inventory.getStackInSlot(0);
        if (sample.isEmpty()) {
            message("message.replicatortable.no_target");
            return false;
        }
        if (!inventory.getStackInSlot(1).isEmpty()) {
            message("message.replicatortable.output_busy");
            return false;
        }
        if (ModConfig.isBlacklisted(sample)) {
            message("message.replicatortable.blacklisted");
            return false;
        }
        int price = Escalation.cost(who, sample);
        if (who.experienceLevel < price) {
            message("message.replicatortable.not_enough_xp");
            return false;
        }
        if (ModConfig.maxCopiesPerItem > 0 && Escalation.priceCount(who, sample) >= ModConfig.maxCopiesPerItem) {
            message("message.replicatortable.max_copies");
            return false;
        }

        ItemStack copy = sample.copy();
        copy.setCount(1);
        inventory.setInventorySlotContents(1, copy);

        deductLevels(who, price);
        Escalation.increment(who, sample);
        playEffects();

        lastSent = -1;
        detectAndSendChanges();
        return true;
    }

    private void message(String key) {
        player.sendStatusMessage(new TextComponentTranslation(key), true);
    }

    private void deductLevels(EntityPlayer who, int levels) {
        who.experienceLevel -= levels;
        if (who.experienceLevel < 0) {
            who.experienceLevel = 0;
            who.experience = 0.0F;
        }
        int total = 0;
        for (int lv = 0; lv < who.experienceLevel; ++lv) {
            total += xpForLevel(lv);
        }
        total += (int) (who.experience * who.xpBarCap());
        who.experienceTotal = total;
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

    private void playEffects() {
        if (ModConfig.enableSounds) {
            world.playSound(null, pos, SoundEvents.ITEM_BUCKET_FILL, SoundCategory.BLOCKS, 0.8F, 1.0F);
            SoundScheduler.scheduleEmpty(world, pos, 4);
        }
        if (ModConfig.enableParticles && world instanceof WorldServer) {
            ((WorldServer) world).spawnParticle(EnumParticleTypes.REDSTONE,
                    pos.getX() + 0.5D, pos.getY() + 1.05D, pos.getZ() + 0.5D,
                    12, 0.32D, 0.15D, 0.32D, 0.02D, 169, 228, 242);
        }
    }

    /**
     * Shift + 左键：背包 -> 左槽；左槽 / 右槽 -> 背包（和铁砧一致）。
     */
    @Override
    public ItemStack transferStackInSlot(EntityPlayer who, int index) {
        Slot slot = super.inventorySlots.get(index);
        if (slot == null || !slot.getHasStack()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getStack();
        ItemStack copy = stack.copy();
        boolean moved;
        if (index <= 1) {
            moved = super.mergeItemStack(stack, 2, super.inventorySlots.size(), true);
        } else {
            moved = super.mergeItemStack(stack, 0, 1, false);
        }
        if (!moved) {
            return ItemStack.EMPTY;
        }
        slot.putStack(stack.isEmpty() ? ItemStack.EMPTY : stack);
        return copy;
    }

    @Override
    public boolean canInteractWith(EntityPlayer who) {
        if (world.getBlockState(pos).getBlock() instanceof BlockReplicatorTable) {
            return who.getDistanceSq(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D) <= 64.0D;
        }
        return false;
    }

    @Override
    public void onContainerClosed(EntityPlayer who) {
        super.onContainerClosed(who);
        if (world.isRemote) {
            return;
        }
        for (int i = 0; i < 2; ++i) {
            ItemStack stack = inventory.getStackInSlot(i);
            if (!stack.isEmpty()) {
                inventory.setInventorySlotContents(i, ItemStack.EMPTY);
                if (!who.inventory.addItemStackToInventory(stack)) {
                    who.dropItem(stack, false);
                }
            }
        }
    }
}

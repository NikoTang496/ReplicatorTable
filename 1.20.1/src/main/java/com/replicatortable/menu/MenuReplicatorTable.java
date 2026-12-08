package com.replicatortable.menu;

import com.replicatortable.ReplicatorTableMod;
import com.replicatortable.config.ModConfig;
import com.replicatortable.util.Escalation;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * 铁砧式菜单：左槽样机、右槽产物，两个槽都不落在方块上，关界面时退回玩家。
 */
public class MenuReplicatorTable extends AbstractContainerMenu {

    public static final int SLOT_SAMPLE = 0;
    public static final int SLOT_OUTPUT = 1;
    public static final int BUTTON_COPY = 0;
    public static final int FIELD_COST = 0;

    private final SimpleContainer container = new SimpleContainer(2);
    private final Player player;
    private final BlockPos pos;
    private final Level level;
    private int cost;
    private int lastCost = -1;

    public MenuReplicatorTable(int id, Inventory playerInventory, BlockPos pos) {
        super(ReplicatorTableMod.MENU.get(), id);
        this.player = playerInventory.player;
        this.level = this.player.level();
        this.pos = pos;

        this.addSlot(new Slot(container, SLOT_SAMPLE, 44, 47));
        this.addSlot(new Slot(container, SLOT_OUTPUT, 116, 47) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }

            @Override
            public boolean mayPickup(Player who) {
                return this.hasItem();
            }
        });

        for (int row = 0; row < 3; ++row) {
            for (int col = 0; col < 9; ++col) {
                this.addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
            }
        }
        for (int col = 0; col < 9; ++col) {
            this.addSlot(new Slot(playerInventory, col, 8 + col * 18, 142));
        }

        this.addDataSlots(new ContainerData() {
            @Override
            public int get(int index) {
                if (index != FIELD_COST) {
                    return 0;
                }
                if (MenuReplicatorTable.this.level.isClientSide) {
                    return MenuReplicatorTable.this.cost;
                }
                return MenuReplicatorTable.this.computeCost();
            }

            @Override
            public void set(int index, int value) {
                if (index == FIELD_COST) {
                    MenuReplicatorTable.this.cost = value;
                }
            }

            @Override
            public int getCount() {
                return 1;
            }
        });
    }

    public ItemStack getSample() {
        return container.getItem(SLOT_SAMPLE);
    }

    public ItemStack getOutput() {
        return container.getItem(SLOT_OUTPUT);
    }

    public int getCost() {
        return cost;
    }

    private int computeCost() {
        ItemStack sample = getSample();
        if (sample.isEmpty()) {
            return 0;
        }
        return Escalation.cost(player, sample);
    }

    @Override
    public void broadcastChanges() {
        if (!level.isClientSide) {
            int now = computeCost();
            cost = now;
            lastCost = now;
        }
        super.broadcastChanges();
    }

    @Override
    public boolean clickMenuButton(Player who, int id) {
        if (level.isClientSide || id != BUTTON_COPY || who != player) {
            return false;
        }
        ItemStack sample = getSample();
        if (sample.isEmpty()) {
            message("message.replicatortable.no_target");
            return false;
        }
        if (!getOutput().isEmpty()) {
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
        if (ModConfig.MAX_COPIES.get() > 0 && Escalation.priceCount(who, sample) >= ModConfig.MAX_COPIES.get()) {
            message("message.replicatortable.max_copies");
            return false;
        }

        ItemStack copy = sample.copy();
        copy.setCount(1);
        container.setItem(SLOT_OUTPUT, copy);
        Escalation.deductLevels(who, price);
        Escalation.increment(who, sample);
        playEffects();
        cost = computeCost();
        this.broadcastChanges();
        return true;
    }

    private void message(String key) {
        player.displayClientMessage(Component.translatable(key), true);
    }

    private void playEffects() {
        if (ModConfig.ENABLE_SOUNDS.get()) {
            level.playSound(null, pos, SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 0.8F, 1.0F);
            level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 0.8F, 1.0F);
        }
        if (ModConfig.ENABLE_PARTICLES.get() && level instanceof net.minecraft.server.level.ServerLevel server) {
            server.sendParticles(new net.minecraft.core.particles.DustParticleOptions(
                            new org.joml.Vector3f(0.663F, 0.894F, 0.949F), 1.0F),
                    pos.getX() + 0.5D, pos.getY() + 1.05D, pos.getZ() + 0.5D,
                    12, 0.32D, 0.15D, 0.32D, 0.02D);
        }
    }

    @Override
    public ItemStack quickMoveStack(Player who, int index) {
        Slot slot = index >= 0 && index < this.slots.size() ? this.slots.get(index) : null;
        if (slot == null || !slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        boolean moved;
        if (index <= SLOT_OUTPUT) {
            moved = this.moveItemStackTo(stack, 2, this.slots.size(), true);
        } else {
            moved = this.moveItemStackTo(stack, SLOT_SAMPLE, SLOT_SAMPLE + 1, false);
        }
        if (!moved) {
            return ItemStack.EMPTY;
        }
        slot.set(stack.isEmpty() ? ItemStack.EMPTY : stack);
        return copy;
    }

    @Override
    public boolean stillValid(Player who) {
        if (level.getBlockState(pos).getBlock() != ReplicatorTableMod.BLOCK.get()) {
            return false;
        }
        return who.distanceToSqr(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D) <= 64.0D;
    }

    @Override
    public void removed(Player who) {
        super.removed(who);
        if (level.isClientSide) {
            return;
        }
        for (int i = 0; i < 2; ++i) {
            ItemStack stack = container.getItem(i);
            if (!stack.isEmpty()) {
                container.setItem(i, ItemStack.EMPTY);
                if (!who.getInventory().add(stack)) {
                    who.drop(stack, false);
                }
            }
        }
    }
}
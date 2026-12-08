package com.replicatortable.client;

import com.replicatortable.config.ModConfig;
import com.replicatortable.menu.MenuReplicatorTable;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/**
 * 铁砧式界面。控件全部代码绘制，贴图只负责底图（256×256 图集，左上 176×166 为可见区）。
 */
public class ScreenReplicatorTable extends AbstractContainerScreen<MenuReplicatorTable> {

    private static final ResourceLocation TEXTURE =
            new ResourceLocation("replicatortable", "textures/gui/container/replicator_table.png");

    private static final int SLOT_B_X = 116;
    private static final int SLOT_Y = 47;
    private static final int SLOT_SIZE = 18;
    private static final int ARROW_X = 67;
    private static final int ARROW_Y = 43;
    private static final int ARROW_W = 44;
    private static final int ARROW_H = 20;

    public ScreenReplicatorTable(MenuReplicatorTable menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
    }

    private boolean canCopy() {
        ItemStack sample = this.menu.getSample();
        ItemStack output = this.menu.getOutput();
        return !sample.isEmpty() && output.isEmpty() && this.menu.getCost() > 0
                && this.minecraft != null && this.minecraft.player != null
                && this.minecraft.player.experienceLevel >= this.menu.getCost();
    }

    private boolean arrowHovered(double mouseX, double mouseY) {
        double x = leftPos + ARROW_X;
        double y = topPos + ARROW_Y;
        return mouseX >= x && mouseX < x + ARROW_W && mouseY >= y && mouseY < y + ARROW_H;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);

        ItemStack sample = this.menu.getSample();
        ItemStack output = this.menu.getOutput();

        // 灰影
        if (ModConfig.ENABLE_GHOST.get() && output.isEmpty() && !sample.isEmpty()) {
            int gx = leftPos + SLOT_B_X;
            int gy = topPos + SLOT_Y;
            graphics.renderItem(sample, gx, gy);
            graphics.pose().pushPose();
            graphics.pose().translate(0.0F, 0.0F, 200.0F);
            graphics.fill(gx, gy, gx + 16, gy + 16, 0xA0C6C6C6);
            graphics.fill(gx, gy, gx + 16, gy + 16, 0x34000000);
            graphics.pose().popPose();
        }

        // 箭头按钮
        boolean hover = arrowHovered(mouseX, mouseY);
        boolean usable = !sample.isEmpty() && output.isEmpty();
        boolean affordable = canCopy();
        int plate;
        int border;
        int arrow;
        if (!usable) {
            plate = 0xFF8C8C90;
            border = 0xFF4A4A4E;
            arrow = 0xFF9A9A9E;
        } else if (affordable) {
            plate = hover ? 0xFFE8E8EE : 0xFFC8C8CE;
            border = hover ? 0xFFFFFFFF : 0xFF5E5E64;
            arrow = 0xFF2E2E32;
        } else {
            plate = 0xFF7A7A7E;
            border = 0xFF4A4A4E;
            arrow = 0xFF55555A;
        }
        int bx = leftPos + ARROW_X;
        int by = topPos + ARROW_Y;
        graphics.fill(bx, by, bx + ARROW_W, by + ARROW_H, border);
        graphics.fill(bx + 1, by + 1, bx + ARROW_W - 1, by + ARROW_H - 1, plate);
        graphics.fill(bx + 1, by + 1, bx + ARROW_W - 1, by + 2, 0x40FFFFFF);
        int cy = by + ARROW_H / 2;
        graphics.fill(bx + 6, cy - 1, bx + 19, cy + 1, arrow);
        for (int i = 0; i < 7; ++i) {
            graphics.fill(bx + 19 + i, cy - 1 - i, bx + 20 + i, cy + 1 + i, arrow);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        Component title = this.title;
        graphics.drawString(this.font, title,
                (this.imageWidth - this.font.width(title)) / 2, 6, 0x404040, false);

        ItemStack sample = this.menu.getSample();
        ItemStack output = this.menu.getOutput();
        if (!sample.isEmpty() && output.isEmpty()) {
            int level = this.menu.getCost();
            if (level > 0) {
                String text = String.valueOf(level);
                int color = this.minecraft != null && this.minecraft.player != null
                        && this.minecraft.player.experienceLevel >= level ? 0x80FF20 : 0xFF5555;
                graphics.drawString(this.font, text,
                        ARROW_X + 33 - this.font.width(text) / 2, ARROW_Y + 6, color, true);
            }
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        this.renderTooltip(graphics, mouseX, mouseY);

        // 灰影槽的提示（空槽没有物品，需要自己画）
        ItemStack sample = this.menu.getSample();
        ItemStack output = this.menu.getOutput();
        if (ModConfig.ENABLE_GHOST.get() && output.isEmpty() && !sample.isEmpty()) {
            int x0 = leftPos + SLOT_B_X;
            int y0 = topPos + SLOT_Y;
            if (mouseX >= x0 && mouseX < x0 + SLOT_SIZE && mouseY >= y0 && mouseY < y0 + SLOT_SIZE) {
                graphics.renderTooltip(this.font, sample, mouseX, mouseY);
            }
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && arrowHovered(mouseX, mouseY)) {
            if (this.minecraft != null) {
                this.minecraft.getSoundManager().play(
                        SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
                if (canCopy()) {
                    this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId,
                            MenuReplicatorTable.BUTTON_COPY);
                }
            }
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }


}

package com.replicatortable.client;

import java.util.ArrayList;
import java.util.List;

import com.replicatortable.ReplicatorTableMod;
import com.replicatortable.config.ModConfig;
import com.replicatortable.container.ContainerReplicatorTable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.init.SoundEvents;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * 铁砧式界面：左槽样机、右槽产物（空时灰影），中间是代码绘制的箭头按钮。
 * 槽位与物品的 tooltip 由自己按坐标判定并绘制，不依赖 GuiContainer 的 hoveredSlot。
 */
@SideOnly(Side.CLIENT)
public class GuiReplicatorTable extends GuiContainer {

    private static final ResourceLocation BACKGROUND =
            new ResourceLocation("replicatortable:textures/gui/container/replicator_table.png");

    public static final int W = 176;
    public static final int H = 166;
    public static final int SLOT_SIZE = 18;
    public static final int SLOT_A = 44;
    public static final int SLOT_B = 116;
    public static final int SLOT_Y = 47;
    public static final int ARROW_X = 67;
    public static final int ARROW_Y = 43;
    public static final int ARROW_W = 44;
    public static final int ARROW_H = 20;

    private final ContainerReplicatorTable container;
    private int left;
    private int top;

    public GuiReplicatorTable(ContainerReplicatorTable container) {
        super(container);
        this.container = container;
        this.xSize = W;
        this.ySize = H;
    }

    @Override
    public void initGui() {
        super.initGui();
        this.left = this.guiLeft;
        this.top = this.guiTop;

    }

    private boolean arrowHovered(int mouseX, int mouseY) {
        int x = left + ARROW_X;
        int y = top + ARROW_Y;
        return mouseX >= x && mouseX < x + ARROW_W && mouseY >= y && mouseY < y + ARROW_H;
    }

    private boolean canCopy() {
        ItemStack sample = container.getSample();
        ItemStack output = container.getOutput();
        Minecraft mc = Minecraft.getMinecraft();
        return !sample.isEmpty() && output.isEmpty() && container.getCost() > 0
                && mc.player.experienceLevel >= container.getCost();
    }

    /** 槽位坐标表：index -> (x, y)，与 Container 里注册的顺序一致 */
    private static final int[][] SLOT_POS;

    static {
        List<int[]> pos = new ArrayList<int[]>();
        pos.add(new int[] { SLOT_A, SLOT_Y });       // 0 样机
        pos.add(new int[] { SLOT_B, SLOT_Y });       // 1 产物
        for (int row = 0; row < 3; ++row) {          // 2..28 主背包
            for (int col = 0; col < 9; ++col) {
                pos.add(new int[] { 8 + col * 18, 84 + row * 18 });
            }
        }
        for (int col = 0; col < 9; ++col) {          // 29..37 快捷栏
            pos.add(new int[] { 8 + col * 18, 142 });
        }
        SLOT_POS = pos.toArray(new int[0][]);
    }

    private ItemStack stackUnderMouse(int mouseX, int mouseY) {
        int mx = mouseX - left;
        int my = mouseY - top;
        for (int i = 0; i < SLOT_POS.length && i < container.inventorySlots.size(); ++i) {
            int[] p = SLOT_POS[i];
            if (mx >= p[0] && mx < p[0] + SLOT_SIZE && my >= p[1] && my < p[1] + SLOT_SIZE) {
                Slot slot = container.inventorySlots.get(i);
                ItemStack stack = slot.getStack();
                // 右槽空时显示的是灰影，用样机来做提示
                if (i == 1 && stack.isEmpty()) {
                    return ItemStack.EMPTY;
                }
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        Minecraft mc = Minecraft.getMinecraft();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        mc.getTextureManager().bindTexture(BACKGROUND);
        ((Gui) this).drawTexturedModalRect(left, top, 0, 0, W, H);

        ItemStack sample = container.getSample();
        ItemStack output = container.getOutput();
        boolean hover = arrowHovered(mouseX, mouseY);

        if (ModConfig.enableGhostPreview && output.isEmpty() && !sample.isEmpty()) {
            int gx = left + SLOT_B;
            int gy = top + SLOT_Y;
            GlStateManager.enableBlend();
            // 半透明画物品，再用面板灰盖一层：
            // 方块模型（吃 GL 颜色）和 2D 精灵（内部重置颜色）都会被统一压成灰影
            GlStateManager.color(1.0F, 1.0F, 1.0F, 0.55F);
            mc.getRenderItem().renderItemIntoGUI(sample, gx, gy);
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            // 物品是用 z=100 画的（RenderItem.renderItemModelIntoGUI），
            // 这里的灰罩必须再往前推，否则会被物品本身盖住
            GlStateManager.pushMatrix();
            GlStateManager.translate(0.0F, 0.0F, 200.0F);
            Gui.drawRect(gx, gy, gx + 16, gy + 16, 0xA0C6C6C6);
            Gui.drawRect(gx, gy, gx + 16, gy + 16, 0x34000000);
            GlStateManager.popMatrix();
            GlStateManager.disableBlend();
        }

        drawArrowButton(hover, !sample.isEmpty() && output.isEmpty(), canCopy());
    }

    private void drawArrowButton(boolean hover, boolean usable, boolean affordable) {
        int plate, border, arrow;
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
        int bx = left + ARROW_X;
        int by = top + ARROW_Y;
        Gui.drawRect(bx, by, bx + ARROW_W, by + ARROW_H, border);
        Gui.drawRect(bx + 1, by + 1, bx + ARROW_W - 1, by + ARROW_H - 1, plate);
        Gui.drawRect(bx + 1, by + 1, bx + ARROW_W - 1, by + 2, 0x40FFFFFF);
        int cy = by + ARROW_H / 2;
        Gui.drawRect(bx + 6, cy - 1, bx + 19, cy + 1, arrow);
        for (int i = 0; i < 7; ++i) {
            Gui.drawRect(bx + 19 + i, cy - 1 - i, bx + 20 + i, cy + 1 + i, arrow);
        }
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        Minecraft mc = Minecraft.getMinecraft();
        FontRenderer font = mc.fontRenderer;
        String title = I18n.format("container.replicatortable.replicator_table");
        font.drawString(title, (W - font.getStringWidth(title)) / 2, 6, 0x404040);

        ItemStack sample = container.getSample();
        ItemStack output = container.getOutput();
        if (!sample.isEmpty() && output.isEmpty()) {
            int level = container.getCost();
            if (level > 0) {
                String text = String.valueOf(level);
                int color = mc.player.experienceLevel >= level ? 0x80FF20 : 0xFF5555;
                int w = font.getStringWidth(text);
                font.drawStringWithShadow(text, ARROW_X + 33 - w / 2, ARROW_Y + 6, color);
            }
        }

    }

    /** 提示框画在最后（比物品更上层） */
    private void drawTooltips(int mouseX, int mouseY) {
        ItemStack sample = container.getSample();
        ItemStack output = container.getOutput();
        if (ModConfig.enableGhostPreview && output.isEmpty() && !sample.isEmpty()) {
            int x0 = left + SLOT_B;
            int y0 = top + SLOT_Y;
            if (mouseX >= x0 && mouseX < x0 + SLOT_SIZE && mouseY >= y0 && mouseY < y0 + SLOT_SIZE) {
                drawOwnTooltip(sample, mouseX, mouseY);
                return;
            }
        }
        ItemStack hovered = stackUnderMouse(mouseX, mouseY);
        if (!hovered.isEmpty()) {
            drawOwnTooltip(hovered, mouseX, mouseY);
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        super.drawScreen(mouseX, mouseY, partialTicks);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.disableLighting();
        GlStateManager.disableDepth();
        drawTooltips(mouseX, mouseY);
    }

    private ItemStack tipStack = ItemStack.EMPTY;
    private List<String> tipLines = null;

    @SuppressWarnings("unchecked")
    private void drawOwnTooltip(ItemStack stack, int mouseX, int mouseY) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player == null || stack.isEmpty()) {
            return;
        }
        FontRenderer font = mc.fontRenderer;
        // 缓存：只有悬停物变化时才重新构建提示行，避免每帧解析 NBT / 本地化
        if (tipLines == null || !ItemStack.areItemStacksEqual(stack, tipStack)) {
            tipStack = stack.copy();
            tipLines = stack.getTooltip(mc.player, ITooltipFlag.TooltipFlags.NORMAL);
        }
        List<String> lines = tipLines;
        if (lines == null || lines.isEmpty()) {
            return;
        }
        int w = 0;
        for (String line : lines) {
            int lw = font.getStringWidth(line);
            if (lw > w) {
                w = lw;
            }
        }
        int bx = mouseX + 12;
        int by = mouseY - 12;
        int h = lines.size() * 10 + 4;
        Gui.drawRect(bx - 3, by - 4, bx + w + 3, by + h, 0xF0100010);
        Gui.drawRect(bx - 3, by - 4, bx + w + 3, by - 3, 0x505000FF);
        Gui.drawRect(bx - 3, by + h - 1, bx + w + 3, by + h, 0x5028007F);
        for (int i = 0; i < lines.size(); ++i) {
            font.drawStringWithShadow(lines.get(i), bx, by + i * 10, i == 0 ? 0xFFFFFF : 0xA0A0A0);
        }
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws java.io.IOException {
        super.mouseClicked(mouseX, mouseY, mouseButton);
        if (mouseButton != 0 || !arrowHovered(mouseX, mouseY)) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        mc.getSoundHandler().playSound(
                PositionedSoundRecord.getMasterRecord(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        if (canCopy()) {
            mc.playerController.sendEnchantPacket(container.windowId, 0);
        }
    }
}

// SPDX-License-Identifier: MIT
// Copyright (c) 2026 Saymayhem LLC. See NOTICE.md for original source notices.

package advRocketry.life.client;

import advRocketry.client.ui.ModContainerScreen;
import advRocketry.client.ui.UiButton;
import advRocketry.client.ui.UiEditBox;
import advRocketry.client.ui.UiTheme;
import advRocketry.life.LifeSupportRegistry;
import advRocketry.life.SuitColors;
import advRocketry.life.SuitPaint;
import advRocketry.life.SuitWorkstationMenu;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

public final class SuitScreen<T extends AbstractContainerMenu> extends ModContainerScreen<T> {
    private static final int SUIT_WIDTH = 176;
    private static final int COLORS_WIDTH = 136;
    private static final int[] DEFAULTS = {0x6b567c, 0xaa6cfe};
    private final boolean workstation;
    private final int[] chosen = {SuitColors.UNSET, SuitColors.UNSET};
    private boolean coloring;
    private int editing;
    private boolean typing;
    private ColorPicker picker;
    private UiEditBox hex;
    private UiButton apply;
    private UiButton worn;
    private List<ItemStack> preview = List.of();
    private ItemStack chest = ItemStack.EMPTY;

    public SuitScreen(T menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageHeight = 164;
        workstation = menu instanceof SuitWorkstationMenu;
    }

    @Override
    protected void init() {
        super.init();
        for (var slot : menu.slots)
            if (!(slot.container instanceof Inventory))
                slotHint(
                        slot.index,
                        workstation && slot.index == 0
                                ? "gui.adv_rocketry.suit.hint.armor"
                                : "gui.adv_rocketry.suit.hint.module");
        if (!workstation) return;
        UiButton toggle = button("colors", imageWidth - 50, 3, 44, 13, () -> {
            coloring = !coloring;
            if (coloring) load();
            imageWidth = coloring ? SUIT_WIDTH + COLORS_WIDTH : SUIT_WIDTH;
            rebuildWidgets();
        });
        toggle.selected(coloring);
        picker = null;
        hex = null;
        if (!coloring) return;
        for (int index = 0; index < chosen.length; index++) {
            int target = index;
            UiButton tab =
                    button(index == 0 ? "colors.primary" : "colors.secondary", 176 + index * 64, 24, 62, 15, () -> {
                        editing = target;
                        rebuildWidgets();
                    });
            tab.selected(editing == index);
            tip(tab, index == 0 ? "colors.primary.tip" : "colors.secondary.tip");
        }
        picker = addRenderableWidget(new ColorPicker(
                leftPos + 178, topPos + 44, 72, 70, text("colors.picker"), color -> choose(color, true)));
        hex = addRenderableWidget(new UiEditBox(font, leftPos + 177, topPos + 118, 74, 14, text("colors.hex")));
        hex.setMaxLength(7);
        hex.setFilter(value -> value.matches("#?[0-9a-fA-F]*"));
        hex.setResponder(value -> {
            String digits = value.startsWith("#") ? value.substring(1) : value;
            if (!typing && digits.length() == 6) choose(Integer.parseInt(digits, 16), false);
        });
        tip(hex, "colors.hex");
        apply = button("colors.apply", 176, 137, 46, 16, () -> send(false));
        apply.tone(UiButton.Tone.PRIMARY);
        tip(apply, "colors.apply.tip");
        worn = button("colors.worn", 224, 137, 80, 16, () -> send(true));
        tip(worn, "colors.worn.tip");
        tip(
                button("colors.reset", 254, 117, 50, 16, () -> {
                    chosen[0] = SuitColors.UNSET;
                    chosen[1] = SuitColors.UNSET;
                    show(true);
                }),
                "colors.reset.tip");
        show(true);
        containerTick();
    }

    private static Component text(String key) {
        return Component.translatable("gui.adv_rocketry.suit." + key);
    }

    private static void tip(AbstractWidget widget, String key) {
        widget.setTooltip(Tooltip.create(text(key)));
    }

    private UiButton button(String key, int x, int y, int width, int height, Runnable press) {
        return (UiButton) addRenderableWidget(UiButton.builder(text(key), button -> press.run())
                .bounds(leftPos + x, topPos + y, width, height)
                .build());
    }

    private void load() {
        ItemStack stack = ((SuitWorkstationMenu) menu).suit();
        if (stack.isEmpty()) stack = minecraft.player.getItemBySlot(EquipmentSlot.CHEST);
        chest = stack.is(LifeSupportRegistry.CHEST.get())
                ? stack.copy()
                : minecraft.player.getItemBySlot(EquipmentSlot.CHEST).copy();
        SuitColors colors = SuitColors.of(stack);
        chosen[0] = colors.primary();
        chosen[1] = colors.secondary();
    }

    private int color(int index) {
        return chosen[index] < 0 ? DEFAULTS[index] : chosen[index];
    }

    private void choose(int color, boolean picked) {
        chosen[editing] = color;
        if (!picked) picker.color(color);
        show(picked);
    }

    private void show(boolean updateHex) {
        if (updateHex) {
            typing = true;
            hex.setValue(String.format(Locale.ROOT, "#%06X", color(editing)));
            typing = false;
        }
        if (!picker.dragging()) picker.color(color(editing));
        SuitColors colors = new SuitColors(chosen[0], chosen[1]);
        preview = Stream.of(
                        LifeSupportRegistry.BOOTS,
                        LifeSupportRegistry.LEGS,
                        LifeSupportRegistry.CHEST,
                        LifeSupportRegistry.HELMET)
                .map(item -> {
                    ItemStack stack = chest.is(item.get()) ? chest.copy() : new ItemStack(item.get());
                    colors.apply(stack);
                    return stack;
                })
                .toList();
    }

    private void send(boolean wearing) {
        PacketDistributor.sendToServer(new SuitPaint(menu.containerId, wearing, new SuitColors(chosen[0], chosen[1])));
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (!coloring) return;
        apply.active = !((SuitWorkstationMenu) menu).suit().isEmpty();
        worn.active = SuitWorkstationMenu.wearsSuit(minecraft.player);
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (hex != null && hex.isFocused() && key != 256)
            return hex.keyPressed(key, scanCode, modifiers) || hex.canConsumeInput();
        return super.keyPressed(key, scanCode, modifiers);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        boolean entering = hex != null && !hex.isFocused() && hex.isMouseOver(mouseX, mouseY);
        boolean handled = super.mouseClicked(mouseX, mouseY, button);
        if (entering && hex != null && hex.isFocused()) {
            hex.moveCursorToEnd(false);
            hex.setHighlightPos(0);
        }
        return handled;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (picker == null || !picker.dragging()) return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
        picker.drag(mouseX, mouseY);
        return true;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (picker != null) picker.release();
        return super.mouseReleased(mouseX, mouseY, button);
    }

    private void drawPreview(GuiGraphics graphics, int mouseX, int mouseY) {
        var player = minecraft.player;
        var armor = player.getInventory().armor;
        List<ItemStack> actual = List.copyOf(armor);
        try {
            for (int slot = 0; slot < preview.size(); slot++) armor.set(slot, preview.get(slot));
            InventoryScreen.renderEntityInInventoryFollowsMouse(
                    graphics,
                    leftPos + 255,
                    topPos + 45,
                    leftPos + 303,
                    topPos + 114,
                    29,
                    0.0625F,
                    mouseX,
                    mouseY,
                    player);
        } finally {
            for (int slot = 0; slot < actual.size(); slot++) armor.set(slot, actual.get(slot));
        }
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        super.renderBg(graphics, partialTick, mouseX, mouseY);
        if (coloring) drawPreview(graphics, mouseX, mouseY);
    }

    @Override
    protected void drawTitle(GuiGraphics graphics) {
        if (workstation) UiTheme.title(graphics, font, title, 8, 6, 114);
        else super.drawTitle(graphics);
    }

    @Override
    protected void panels(GuiGraphics graphics) {
        if (workstation) {
            UiTheme.card(graphics, 8, 24, 30, 41);
            UiTheme.card(graphics, 38, 24, 130, 41);
            if (coloring) UiTheme.inset(graphics, 254, 43, 50, 72, UiTheme.BORDER);
        } else UiTheme.card(graphics, 8, 24, 160, 41);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        drawFrame(graphics);
        if (workstation)
            drawLine(graphics, Component.translatable("gui.adv_rocketry.suit.armor"), 13, 29, 24, UiTheme.MUTED);
        drawLine(
                graphics,
                Component.translatable("gui.adv_rocketry.suit.modules"),
                workstation ? 44 : 14,
                29,
                110,
                UiTheme.MUTED);
        if (!coloring) return;
        for (int index = 0; index < chosen.length; index++) {
            int x = 179 + index * 64;
            graphics.fill(x, 36, x + 56, 38, 0xff000000 | color(index));
        }
    }
}

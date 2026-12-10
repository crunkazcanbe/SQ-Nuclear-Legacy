package com.sqc.nuclearsq.reactor.client;

import com.sqc.nuclearsq.network.CherenkovPayload;
import com.sqc.nuclearsq.reactor.Cherenkov;

import com.sqc.nuclearsq.client.compat.GuiGraphics;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.math.MathHelper;
import com.sqc.nuclearsq.compat.net.PacketDistributor;

public class CherenkovScreen extends com.sqc.nuclearsq.compat.gui.SqScreen {
    private static final int STEP = 9;
    private static final int BAR_H = 10;

    private final BlockPos pos;
    private final int original;
    private int value, sent;
    private int barX;
    private double lastMouseX;

    public CherenkovScreen(BlockPos pos, int world) {
        super(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("gui.nuclearsq.cherenkov"));
        this.pos = pos;
        this.original = world;
        this.value = world;
        this.sent = world;
    }

    @Override
    protected void init() {
        barX = width / 2 - original * STEP;
        lastMouseX = width / 2.0;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
    }

    @Override
    public void tick() {
        if (minecraft == null || minecraft.player == null || minecraft.world == null
                || !(minecraft.world.getTileEntity(pos) instanceof Cherenkov.Holder)
                || !minecraft.player.getHeldItemMainhand().isEmpty()) {
            onClose();
            return;
        }
        if (value != sent) send(value);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        lastMouseX = mouseX;
        value = levelAt(mouseX);
        int y = height / 2 + 14, x2 = barX + Cherenkov.MAX * STEP;
        graphics.fill(barX - 3, y - 3, x2 + 4, y + BAR_H + 3, 0xC0101010);
        graphics.fill(barX, y, barX + value * STEP + 1, y + BAR_H, 0xFF4FA8FF);
        for (int i = 0; i <= Cherenkov.MAX; i++) {
            int x = barX + i * STEP;
            graphics.fill(x, y + BAR_H - 3, x + 1, y + BAR_H, i <= value ? 0xFF1C4E8A : 0xFF505050);
        }
        int hx = barX + value * STEP;
        graphics.fill(hx - 2, y - 4, hx + 3, y + BAR_H + 4, 0xFFFFFFFF);
        ITextComponent label = new com.sqc.nuclearsq.compat.gui.SqText.Literal("").append(title).append(": " + value + "/" + Cherenkov.MAX);
        graphics.drawCenteredString(font, label, (barX + x2) / 2, y - 14, 0xFFFFFFFF);
    }

    private int levelAt(double mouseX) {
        return MathHelper.clamp((int) Math.round((mouseX - barX) / STEP), 0, Cherenkov.MAX);
    }

    private void finish(double mouseX) {
        value = levelAt(mouseX);
        if (value != sent) send(value);
        onClose();
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (minecraft != null && minecraft.gameSettings.keyBindUseItem.getKeyCode() == button - 100) {
            finish(mouseX);
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            finish(mouseX);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        if (minecraft != null && minecraft.gameSettings.keyBindUseItem.getKeyCode() == scanCode) {
            finish(lastMouseX);
            return true;
        }
        return super.keyReleased(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == com.sqc.nuclearsq.compat.gui.GLFW.GLFW_KEY_ESCAPE) {
            if (sent != original) send(original);
            onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private void send(int world) {
        PacketDistributor.sendToServer(new CherenkovPayload(pos, world));
        sent = world;
    }
}

package com.nengue.agent.gui;

import com.nengue.agent.config.NengueConfig;
import net.minecraft.client.gui.GuiScreen;

import java.io.IOException;

public final class InGameMenu extends GuiScreen {

    private static final int X = 30;
    private static final int ROW = 18;

    @Override
    public void drawScreen(int mx, int my, float pt) {
        drawDefaultBackground();
        fontRendererObj.drawStringWithShadow("NENGUE CLIENT", X, 30, 0xFFFF4466);
        fontRendererObj.drawStringWithShadow("F6 / RSHIFT / ESC = fechar | clique = toggle", X, 44, 0xFF999999);

        int y = 68;
        y = row("Reach", NengueConfig.reachEnabled, y, mx, my);
        y = row("Reach " + String.format("%.1f", NengueConfig.reach) + " blocos", true, y, mx, my);
        y += 6;
        y = row("Velocity", NengueConfig.velocityEnabled, y, mx, my);
        y = row("KB H " + (int) NengueConfig.velocityHorizontal + "%", true, y, mx, my);
        y = row("KB V " + (int) NengueConfig.velocityVertical + "%", true, y, mx, my);
        y += 6;
        y = row("Speed", NengueConfig.speedEnabled, y, mx, my);
        y = row("Speed x" + String.format("%.1f", NengueConfig.speedMult), true, y, mx, my);
        y += 6;
        y = row("Fly", NengueConfig.flyEnabled, y, mx, my);
        y = row("Fly vel " + String.format("%.1f", NengueConfig.flySpeed), true, y, mx, my);
        y += 6;
        row("AutoClick", NengueConfig.autoClickEnabled, y, mx, my);

        super.drawScreen(mx, my, pt);
    }

    private int row(String t, boolean on, int y, int mx, int my) {
        int c = on ? 0xFF55FF55 : 0xFFCCCCCC;
        if (mx >= X && mx <= X + 260 && my >= y && my < y + 14) {
            c = 0xFFFFFF55;
        }
        fontRendererObj.drawStringWithShadow(t, X, y, c);
        return y + ROW;
    }

    @Override
    protected void mouseClicked(int mx, int my, int btn) throws IOException {
        if (btn != 0) {
            super.mouseClicked(mx, my, btn);
            return;
        }
        int y = 68;
        if (hit(mx, my, y)) { NengueConfig.reachEnabled = !NengueConfig.reachEnabled; NengueConfig.save(); return; }
        y += ROW;
        if (hit(mx, my, y)) { NengueConfig.reach = NengueConfig.reach >= 6 ? 3 : NengueConfig.reach + 0.5; NengueConfig.save(); return; }
        y += ROW + 6;
        if (hit(mx, my, y)) { NengueConfig.velocityEnabled = !NengueConfig.velocityEnabled; NengueConfig.save(); return; }
        y += ROW;
        if (hit(mx, my, y)) { NengueConfig.velocityHorizontal = (NengueConfig.velocityHorizontal + 10) % 110; NengueConfig.save(); return; }
        y += ROW;
        if (hit(mx, my, y)) { NengueConfig.velocityVertical = (NengueConfig.velocityVertical + 10) % 110; NengueConfig.save(); return; }
        y += ROW + 6;
        if (hit(mx, my, y)) { NengueConfig.speedEnabled = !NengueConfig.speedEnabled; NengueConfig.save(); return; }
        y += ROW;
        if (hit(mx, my, y)) { NengueConfig.speedMult = NengueConfig.speedMult >= 3 ? 1 : NengueConfig.speedMult + 0.2; NengueConfig.save(); return; }
        y += ROW + 6;
        if (hit(mx, my, y)) { NengueConfig.flyEnabled = !NengueConfig.flyEnabled; NengueConfig.save(); return; }
        y += ROW;
        if (hit(mx, my, y)) { NengueConfig.flySpeed = NengueConfig.flySpeed >= 2 ? 0.4 : NengueConfig.flySpeed + 0.2; NengueConfig.save(); return; }
        y += ROW + 6;
        if (hit(mx, my, y)) { NengueConfig.autoClickEnabled = !NengueConfig.autoClickEnabled; NengueConfig.save(); }
        super.mouseClicked(mx, my, btn);
    }

    private static boolean hit(int mx, int my, int y) {
        return mx >= X && mx <= X + 260 && my >= y && my < y + 14;
    }

    @Override
    protected void keyTyped(char c, int key) throws IOException {
        if (key == 1 || key == 64 || key == 295 || key == 54) {
            mc.displayGuiScreen(null);
            return;
        }
        super.keyTyped(c, key);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}

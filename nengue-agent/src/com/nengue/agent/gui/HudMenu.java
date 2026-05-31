package com.nengue.agent.gui;

import com.nengue.agent.config.NengueConfig;
import com.nengue.agent.game.MinecraftHook;

public final class HudMenu {

    private static final int X = 12;
    private static final int Y = 12;
    private static final int W = 240;
    private static final int ROW = 14;

    private static boolean open;
    private static boolean lmbWasDown;

    private HudMenu() {
    }

    public static boolean isOpen() {
        return open;
    }

    public static void toggle() {
        open = !open;
    }

    public static void open() {
        open = true;
    }

    public static void close() {
        open = false;
    }

    public static void render(MinecraftHook hook) {
        if (!open) {
            return;
        }
        try {
            int h = 210;
            hook.drawRect(X, Y, X + W, Y + h, 0xCC0A0A12);
            hook.drawRect(X, Y, X + W, Y + 16, 0xFF1A1A28);
            hook.drawString("NENGUE CLIENT", X + 8, Y + 4, 0xFFFF4466);
            hook.drawString("F6/RSHIFT fechar | clique = toggle", X + 8, Y + 20, 0xFF888888);

            int y = Y + 36;
            y = row(hook, "Reach", NengueConfig.reachEnabled, y);
            y = row(hook, "  dist " + String.format("%.1f", NengueConfig.reach), true, y);
            y += 4;
            y = row(hook, "Velocity", NengueConfig.velocityEnabled, y);
            y = row(hook, "  H " + (int) NengueConfig.velocityHorizontal + "%", true, y);
            y = row(hook, "  V " + (int) NengueConfig.velocityVertical + "%", true, y);
            y += 4;
            y = row(hook, "Speed", NengueConfig.speedEnabled, y);
            y = row(hook, "  x" + String.format("%.1f", NengueConfig.speedMult), true, y);
            y += 4;
            y = row(hook, "Fly", NengueConfig.flyEnabled, y);
            y = row(hook, "  vel " + String.format("%.1f", NengueConfig.flySpeed), true, y);
            y += 4;
            row(hook, "AutoClick", NengueConfig.autoClickEnabled, y);

            handleClick(hook);
        } catch (Throwable t) {
            System.out.println("[NENGUE CLIENT] hud: " + t.getMessage());
        }
    }

    private static int row(MinecraftHook hook, String text, boolean on, int y) throws Exception {
        int color = on ? 0xFF55FF55 : 0xFFCCCCCC;
        hook.drawString(text, X + 8, y, color);
        return y + ROW;
    }

    private static void handleClick(MinecraftHook hook) throws Exception {
        boolean down = hook.isMouseDown(0);
        if (!down) {
            lmbWasDown = false;
            return;
        }
        if (lmbWasDown) {
            return;
        }
        lmbWasDown = true;

        int mx = hook.getMouseX();
        int my = hook.getMouseY();
        int y = Y + 36;
        if (hit(mx, my, y)) { NengueConfig.reachEnabled = !NengueConfig.reachEnabled; NengueConfig.save(); return; }
        y += ROW;
        if (hit(mx, my, y)) { NengueConfig.reach = NengueConfig.reach >= 6 ? 3 : NengueConfig.reach + 0.5; NengueConfig.save(); return; }
        y += ROW + 4;
        if (hit(mx, my, y)) { NengueConfig.velocityEnabled = !NengueConfig.velocityEnabled; NengueConfig.save(); return; }
        y += ROW;
        if (hit(mx, my, y)) { NengueConfig.velocityHorizontal = (NengueConfig.velocityHorizontal + 10) % 110; NengueConfig.save(); return; }
        y += ROW;
        if (hit(mx, my, y)) { NengueConfig.velocityVertical = (NengueConfig.velocityVertical + 10) % 110; NengueConfig.save(); return; }
        y += ROW + 4;
        if (hit(mx, my, y)) { NengueConfig.speedEnabled = !NengueConfig.speedEnabled; NengueConfig.save(); return; }
        y += ROW;
        if (hit(mx, my, y)) { NengueConfig.speedMult = NengueConfig.speedMult >= 3 ? 1 : NengueConfig.speedMult + 0.2; NengueConfig.save(); return; }
        y += ROW + 4;
        if (hit(mx, my, y)) { NengueConfig.flyEnabled = !NengueConfig.flyEnabled; NengueConfig.save(); return; }
        y += ROW;
        if (hit(mx, my, y)) { NengueConfig.flySpeed = NengueConfig.flySpeed >= 2 ? 0.4 : NengueConfig.flySpeed + 0.2; NengueConfig.save(); return; }
        y += ROW + 4;
        if (hit(mx, my, y)) { NengueConfig.autoClickEnabled = !NengueConfig.autoClickEnabled; NengueConfig.save(); }
    }

    private static boolean hit(int mx, int my, int y) {
        return mx >= X + 4 && mx <= X + W - 4 && my >= y && my < y + ROW;
    }
}

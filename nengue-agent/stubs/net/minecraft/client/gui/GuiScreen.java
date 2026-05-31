package net.minecraft.client.gui;

import net.minecraft.client.Minecraft;

import java.io.IOException;

public class GuiScreen {
    public Minecraft mc;
    public FontRenderer fontRendererObj;
    public int width;
    public int height;

    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
    }

    public void initGui() {
    }

    protected void keyTyped(char typedChar, int keyCode) throws IOException {
    }

    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
    }

    protected void drawDefaultBackground() {
    }

    public boolean doesGuiPauseGame() {
        return false;
    }
}

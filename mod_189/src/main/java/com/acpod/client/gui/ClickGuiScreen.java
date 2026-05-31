package com.acpod.client.gui;

import com.acpod.client.module.Category;
import com.acpod.client.module.Module;
import com.acpod.client.module.ModuleManager;
import com.acpod.client.module.setting.BooleanSetting;
import com.acpod.client.module.setting.NumberSetting;
import com.acpod.client.module.setting.Setting;
import net.minecraft.client.gui.GuiScreen;
import org.lwjgl.input.Mouse;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class ClickGuiScreen extends GuiScreen {

    private final List<Panel> panels = new ArrayList<Panel>();
    private Panel dragging;
    private int dragOffsetX;
    private int dragOffsetY;

    @Override
    public void initGui() {
        panels.clear();
        int x = 12;
        for (Category category : Category.values()) {
            panels.add(new Panel(category, x, 20, 118));
            x += 126;
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        for (Panel panel : panels) {
            panel.draw(mouseX, mouseY);
        }
        fontRendererObj.drawStringWithShadow("AC POD Ghost 2.1 | 1.8.9", 4, height - 12, 0xFFFFFFFF);
        fontRendererObj.drawStringWithShadow("RSHIFT=menu | LMB=toggle | RMB=settings | Scroll=valor", 4, height - 22, 0xFFAAAAAA);
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        if (mouseButton == 0) {
            for (int i = panels.size() - 1; i >= 0; i--) {
                Panel panel = panels.get(i);
                if (panel.isHeaderHovered(mouseX, mouseY)) {
                    dragging = panel;
                    dragOffsetX = mouseX - panel.x;
                    dragOffsetY = mouseY - panel.y;
                    panels.remove(i);
                    panels.add(panel);
                    return;
                }
            }
        }
        for (Panel panel : panels) {
            if (panel.mouseClicked(mouseX, mouseY, mouseButton)) {
                return;
            }
        }
        super.mouseClicked(mouseX, mouseY, mouseButton);
    }

    @Override
    protected void mouseReleased(int mouseX, int mouseY, int state) {
        dragging = null;
        super.mouseReleased(mouseX, mouseY, state);
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int scroll = Mouse.getEventDWheel();
        if (scroll != 0) {
            net.minecraft.client.gui.ScaledResolution sr = new net.minecraft.client.gui.ScaledResolution(mc);
            int scale = sr.getScaleFactor();
            int mx = Mouse.getEventX() / scale;
            int my = Mouse.getEventY() / scale;
            for (Panel panel : panels) {
                if (panel.mouseScrolled(scroll, mx, my)) {
                    break;
                }
            }
        }
    }

    @Override
    protected void mouseClickMove(int mouseX, int mouseY, int clickedMouseButton, long timeSinceLastClick) {
        if (dragging != null && clickedMouseButton == 0) {
            dragging.x = mouseX - dragOffsetX;
            dragging.y = mouseY - dragOffsetY;
        }
        super.mouseClickMove(mouseX, mouseY, clickedMouseButton, timeSinceLastClick);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    private static class Panel {

        private final Category category;
        private int x;
        private int y;
        private final int width;
        private boolean expanded = true;
        private Module expandedModule;

        Panel(Category category, int x, int y, int width) {
            this.category = category;
            this.x = x;
            this.y = y;
            this.width = width;
        }

        void draw(int mouseX, int mouseY) {
            List<Module> modules = ModuleManager.getByCategory(category);
            int header = 16;
            int moduleHeight = 14;
            int settingHeight = 12;

            int contentHeight = 0;
            if (expanded) {
                contentHeight += modules.size() * moduleHeight;
                if (expandedModule != null) {
                    contentHeight += expandedModule.getSettings().size() * settingHeight + 4;
                }
            }

            int totalHeight = header + (expanded ? contentHeight + 4 : 0);
            GuiHelper.drawRect(x, y, x + width, y + totalHeight, 0xCC101010);
            GuiHelper.drawRect(x, y, x + width, y + header, 0xFF202060);
            Module.mc.fontRendererObj.drawStringWithShadow(category.label, x + 4, y + 4, 0xFFFFFFFF);

            if (!expanded) {
                return;
            }

            int cy = y + header + 2;
            for (Module module : modules) {
                boolean hover = mouseX >= x && mouseX <= x + width && mouseY >= cy && mouseY < cy + moduleHeight;
                int bg = module.enabled ? 0xFF1A4020 : (hover ? 0xFF2A2A2A : 0xFF151515);
                GuiHelper.drawRect(x + 2, cy, x + width - 2, cy + moduleHeight, bg);
                Module.mc.fontRendererObj.drawStringWithShadow(module.name, x + 6, cy + 3, module.enabled ? 0xFF55FF55 : 0xFFCCCCCC);
                cy += moduleHeight;

                if (expandedModule == module) {
                    for (Setting<?> setting : module.getSettings()) {
                        GuiHelper.drawRect(x + 6, cy, x + width - 6, cy + settingHeight, 0xFF0D0D0D);
                        String line = setting.name + ": " + formatSetting(setting);
                        Module.mc.fontRendererObj.drawStringWithShadow(line, x + 8, cy + 2, 0xFF55FFFF);
                        cy += settingHeight;
                    }
                    cy += 2;
                }
            }
        }

        boolean isHeaderHovered(int mouseX, int mouseY) {
            return mouseX >= x && mouseX <= x + width && mouseY >= y && mouseY <= y + 16;
        }

        boolean mouseClicked(int mouseX, int mouseY, int button) {
            if (button == 0 && isHeaderHovered(mouseX, mouseY)) {
                expanded = !expanded;
                return true;
            }
            if (!expanded) {
                return false;
            }

            List<Module> modules = ModuleManager.getByCategory(category);
            int cy = y + 16 + 2;
            for (Module module : modules) {
                if (mouseX >= x && mouseX <= x + width && mouseY >= cy && mouseY < cy + 14) {
                    if (button == 1) {
                        expandedModule = expandedModule == module ? null : module;
                    } else if (button == 0) {
                        module.toggle();
                    }
                    return true;
                }
                cy += 14;
                if (expandedModule == module) {
                    cy += module.getSettings().size() * 12 + 6;
                }
            }
            return false;
        }

        boolean mouseScrolled(int scroll, int mouseX, int mouseY) {
            if (expandedModule == null) {
                return false;
            }

            int cy = y + 16 + 2;
            List<Module> modules = ModuleManager.getByCategory(category);
            for (Module module : modules) {
                cy += 14;
                if (expandedModule != module) {
                    continue;
                }
                for (Setting<?> setting : module.getSettings()) {
                    if (mouseX >= x && mouseX <= x + width && mouseY >= cy && mouseY < cy + 12) {
                        adjustSetting(setting, scroll);
                        return true;
                    }
                    cy += 12;
                }
            }
            return false;
        }

        private void adjustSetting(Setting<?> setting, int scroll) {
            if (setting instanceof NumberSetting) {
                NumberSetting num = (NumberSetting) setting;
                num.add(scroll > 0 ? num.increment : -num.increment);
            } else if (setting instanceof BooleanSetting) {
                ((BooleanSetting) setting).toggle();
            }
            com.acpod.client.config.ConfigManager.save();
        }

        private static String formatSetting(Setting<?> setting) {
            if (setting instanceof NumberSetting) {
                NumberSetting num = (NumberSetting) setting;
                if (num.increment >= 1.0) {
                    return String.valueOf(num.getInt());
                }
                return String.format("%.1f", num.get());
            }
            if (setting instanceof BooleanSetting) {
                return ((BooleanSetting) setting).get() ? "ON" : "OFF";
            }
            return String.valueOf(setting.get());
        }
    }
}

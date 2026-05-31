package com.acpod.client.gui;

import com.acpod.client.config.ConfigManager;
import com.acpod.client.module.Category;
import com.acpod.client.module.Module;
import com.acpod.client.module.ModuleManager;
import com.acpod.client.module.setting.BooleanSetting;
import com.acpod.client.module.setting.ModeSetting;
import com.acpod.client.module.setting.NumberSetting;
import com.acpod.client.module.setting.Setting;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;
import org.lwjgl.input.Mouse;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class ClickGuiScreen extends GuiScreen {

    private static final int HEADER = 20;
    private static final int MODULE_ROW = 15;
    private static final int SETTING_ROW = 20;
    private static final int MODULE_GAP = 3;

    private final List<Panel> panels = new ArrayList<Panel>();
    private Panel dragging;
    private int dragOffsetX;
    private int dragOffsetY;
    private NumberSetting draggingSlider;
    private Panel draggingSliderPanel;

    @Override
    public void initGui() {
        panels.clear();
        int x = 8;
        int panelWidth = 168;
        int gap = 6;
        for (Category category : Category.values()) {
            panels.add(new Panel(category, x, 16, panelWidth));
            x += panelWidth + gap;
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        int maxPanelHeight = height - 36;
        for (Panel panel : panels) {
            panel.draw(mouseX, mouseY, maxPanelHeight);
        }
        fontRendererObj.drawStringWithShadow("Painel interno 1.8.9", 4, height - 12, 0xFFE8ECFF);
        fontRendererObj.drawStringWithShadow(
                "INSERT / F8 menu | LMB toggle | Scroll valor | Arraste barra",
                4, height - 22, 0xFF8A93B0);
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        if (mouseButton == 0) {
            for (int i = panels.size() - 1; i >= 0; i--) {
                Panel panel = panels.get(i);
                NumberSetting setting = panel.getSliderAt(mouseX, mouseY);
                if (setting != null) {
                    draggingSlider = setting;
                    draggingSliderPanel = panel;
                    panel.applySlider(setting, mouseX);
                    return;
                }
            }
        }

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
        draggingSlider = null;
        draggingSliderPanel = null;
        super.mouseReleased(mouseX, mouseY, state);
    }

    @Override
    protected void mouseClickMove(int mouseX, int mouseY, int clickedMouseButton, long timeSinceLastClick) {
        if (draggingSlider != null && draggingSliderPanel != null && clickedMouseButton == 0) {
            draggingSliderPanel.applySlider(draggingSlider, mouseX);
        }
        if (dragging != null && clickedMouseButton == 0) {
            dragging.x = mouseX - dragOffsetX;
            dragging.y = mouseY - dragOffsetY;
        }
        super.mouseClickMove(mouseX, mouseY, clickedMouseButton, timeSinceLastClick);
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int scroll = Mouse.getEventDWheel();
        if (scroll == 0) {
            return;
        }
        ScaledResolution sr = new ScaledResolution(mc);
        int scale = sr.getScaleFactor();
        int mx = Mouse.getEventX() / scale;
        int my = Mouse.getEventY() / scale;
        for (Panel panel : panels) {
            if (panel.mouseScrolled(scroll, mx, my)) {
                break;
            }
        }
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    private class Panel {

        private final Category category;
        private int x;
        private int y;
        private final int width;
        private boolean expanded = true;
        private int scrollY;

        Panel(Category category, int x, int y, int width) {
            this.category = category;
            this.x = x;
            this.y = y;
            this.width = width;
        }

        void draw(int mouseX, int mouseY, int maxHeight) {
            List<Module> modules = ModuleManager.getByCategory(category);
            int contentHeight = computeContentHeight(modules);
            int viewHeight = expanded ? Math.min(contentHeight + 4, maxHeight - HEADER) : 0;
            int totalHeight = HEADER + viewHeight;

            GuiHelper.drawRect(x, y, x + width, y + totalHeight, 0xCC0A0C12);
            GuiHelper.drawRect(x, y, x + width, y + HEADER, 0x99202840);
            GuiHelper.drawRect(x, y, x + width, y + 2, 0xFF4A7CFF);
            fontRendererObj.drawStringWithShadow(category.label, x + 6, y + 6, 0xFFE8ECFF);

            if (!expanded || viewHeight <= 0) {
                return;
            }

            int clipTop = y + HEADER;
            GuiHelper.enableScissor(x, clipTop, width, viewHeight);
            int cy = clipTop + 2 - scrollY;

            for (Module module : modules) {
                boolean hover = mouseX >= x + 2 && mouseX <= x + width - 2
                        && mouseY >= cy && mouseY < cy + MODULE_ROW;
                int bg = module.enabled ? 0xFF1A3040 : (hover ? 0xFF1E2430 : 0xFF121820);
                GuiHelper.drawRect(x + 2, cy, x + width - 2, cy + MODULE_ROW, bg);
                fontRendererObj.drawStringWithShadow(module.name, x + 6, cy + 4,
                        module.enabled ? 0xFF7DFFAA : 0xFFBBBBBB);
                cy += MODULE_ROW;

                for (Setting<?> setting : module.getSettings()) {
                    drawSetting(setting, cy, mouseX, mouseY);
                    cy += SETTING_ROW;
                }
                cy += MODULE_GAP;
            }

            GuiHelper.disableScissor();

            if (contentHeight + 4 > viewHeight) {
                int barHeight = Math.max(16, viewHeight * viewHeight / (contentHeight + 4));
                int barY = clipTop + (int) ((viewHeight - barHeight) * (scrollY / (float) Math.max(1, contentHeight + 4 - viewHeight)));
                GuiHelper.drawRect(x + width - 3, clipTop, x + width - 1, clipTop + viewHeight, 0x55202840);
                GuiHelper.drawRect(x + width - 3, barY, x + width - 1, barY + barHeight, 0xFF4A7CFF);
            }
        }

        private int computeContentHeight(List<Module> modules) {
            int h = 0;
            for (Module module : modules) {
                h += MODULE_ROW + module.getSettings().size() * SETTING_ROW + MODULE_GAP;
            }
            return h;
        }

        private void drawSetting(Setting<?> setting, int cy, int mouseX, int mouseY) {
            int left = x + 4;
            int right = x + width - 8;
            boolean hover = mouseX >= left && mouseX <= right && mouseY >= cy && mouseY < cy + SETTING_ROW;
            GuiHelper.drawRect(left, cy, right, cy + SETTING_ROW - 2, hover ? 0xFF161C28 : 0xFF0D1018);

            if (setting instanceof NumberSetting) {
                NumberSetting num = (NumberSetting) setting;
                String valueText = formatNumber(num);
                fontRendererObj.drawStringWithShadow(num.name, left + 3, cy + 2, 0xFFCCCCCC);
                int valueWidth = fontRendererObj.getStringWidth(valueText);
                fontRendererObj.drawStringWithShadow(valueText, right - valueWidth - 3, cy + 2, 0xFF55D4FF);

                int barTop = cy + 13;
                int barBottom = cy + 17;
                GuiHelper.drawRect(left + 3, barTop, right - 3, barBottom, 0xFF252830);
                int fillRight = left + 3 + (int) ((right - left - 6) * num.getPercent());
                if (fillRight > left + 3) {
                    GuiHelper.drawRect(left + 3, barTop, fillRight, barBottom, 0xFF4A7CFF);
                }
                return;
            }

            if (setting instanceof BooleanSetting) {
                BooleanSetting bool = (BooleanSetting) setting;
                fontRendererObj.drawStringWithShadow(setting.name, left + 3, cy + 2, 0xFFCCCCCC);
                String state = bool.get() ? "ON" : "OFF";
                int stateColor = bool.get() ? 0xFF7DFFAA : 0xFFFF8888;
                int stateWidth = fontRendererObj.getStringWidth(state);
                fontRendererObj.drawStringWithShadow(state, right - stateWidth - 3, cy + 2, stateColor);
                return;
            }

            if (setting instanceof ModeSetting) {
                ModeSetting mode = (ModeSetting) setting;
                fontRendererObj.drawStringWithShadow(setting.name, left + 3, cy + 2, 0xFFCCCCCC);
                String value = mode.get();
                int valueWidth = fontRendererObj.getStringWidth(value);
                fontRendererObj.drawStringWithShadow(value, right - valueWidth - 3, cy + 2, 0xFFFFCC66);
            }
        }

        boolean isHeaderHovered(int mouseX, int mouseY) {
            return mouseX >= x && mouseX <= x + width && mouseY >= y && mouseY <= y + HEADER;
        }

        boolean isContentHovered(int mouseX, int mouseY, int maxHeight) {
            if (!expanded) {
                return false;
            }
            int viewHeight = Math.min(computeContentHeight(ModuleManager.getByCategory(category)) + 4, maxHeight - HEADER);
            return mouseX >= x && mouseX <= x + width && mouseY >= y + HEADER && mouseY <= y + HEADER + viewHeight;
        }

        NumberSetting getSliderAt(int mouseX, int mouseY) {
            if (!expanded) {
                return null;
            }
            int cy = y + HEADER + 2 - scrollY;
            for (Module module : ModuleManager.getByCategory(category)) {
                cy += MODULE_ROW;
                for (Setting<?> setting : module.getSettings()) {
                    if (setting instanceof NumberSetting && isSliderHovered(mouseX, mouseY, cy)) {
                        return (NumberSetting) setting;
                    }
                    cy += SETTING_ROW;
                }
                cy += MODULE_GAP;
            }
            return null;
        }

        void applySlider(NumberSetting setting, int mouseX) {
            int left = x + 10;
            int right = x + width - 10;
            double percent = (mouseX - left) / (double) (right - left);
            setting.setFromPercent(percent);
            ConfigManager.save();
        }

        private boolean isSliderHovered(int mouseX, int mouseY, int cy) {
            return mouseX >= x + 4 && mouseX <= x + width - 8 && mouseY >= cy + 11 && mouseY <= cy + 19;
        }

        boolean mouseClicked(int mouseX, int mouseY, int button) {
            if (button == 0 && isHeaderHovered(mouseX, mouseY)) {
                expanded = !expanded;
                return true;
            }
            if (!expanded) {
                return false;
            }

            int cy = y + HEADER + 2 - scrollY;
            for (Module module : ModuleManager.getByCategory(category)) {
                if (button == 0 && mouseX >= x + 2 && mouseX <= x + width - 2
                        && mouseY >= cy && mouseY < cy + MODULE_ROW) {
                    module.toggle();
                    return true;
                }
                cy += MODULE_ROW;

                for (Setting<?> setting : module.getSettings()) {
                    if (mouseX >= x + 4 && mouseX <= x + width - 8
                            && mouseY >= cy && mouseY < cy + SETTING_ROW) {
                        if (button == 0) {
                            if (setting instanceof BooleanSetting) {
                                ((BooleanSetting) setting).toggle();
                                ConfigManager.save();
                                return true;
                            }
                            if (setting instanceof ModeSetting) {
                                ((ModeSetting) setting).cycle(1);
                                ConfigManager.save();
                                return true;
                            }
                        }
                    }
                    cy += SETTING_ROW;
                }
                cy += MODULE_GAP;
            }
            return false;
        }

        boolean mouseScrolled(int scroll, int mouseX, int mouseY) {
            int maxHeight = height - 36;
            if (!isContentHovered(mouseX, mouseY, maxHeight)) {
                return false;
            }

            if (handleSettingScroll(scroll, mouseX, mouseY)) {
                return true;
            }

            int contentHeight = computeContentHeight(ModuleManager.getByCategory(category)) + 4;
            int viewHeight = Math.min(contentHeight, maxHeight - HEADER);
            if (contentHeight <= viewHeight) {
                return false;
            }

            scrollY -= scroll / 6;
            scrollY = Math.max(0, Math.min(scrollY, contentHeight - viewHeight));
            return true;
        }

        private boolean handleSettingScroll(int scroll, int mouseX, int mouseY) {
            int cy = y + HEADER + 2 - scrollY;
            for (Module module : ModuleManager.getByCategory(category)) {
                cy += MODULE_ROW;
                for (Setting<?> setting : module.getSettings()) {
                    if (mouseX >= x && mouseX <= x + width && mouseY >= cy && mouseY < cy + SETTING_ROW) {
                        adjustSetting(setting, scroll);
                        return true;
                    }
                    cy += SETTING_ROW;
                }
                cy += MODULE_GAP;
            }
            return false;
        }

        private void adjustSetting(Setting<?> setting, int scroll) {
            if (setting instanceof NumberSetting) {
                NumberSetting num = (NumberSetting) setting;
                num.add(scroll > 0 ? num.increment : -num.increment);
            } else if (setting instanceof BooleanSetting) {
                ((BooleanSetting) setting).toggle();
            } else if (setting instanceof ModeSetting) {
                ((ModeSetting) setting).cycle(scroll > 0 ? 1 : -1);
            }
            ConfigManager.save();
        }

        private String formatNumber(NumberSetting num) {
            if (num.increment >= 1.0D) {
                return String.valueOf(num.getInt());
            }
            return String.format("%.2f", num.get());
        }
    }
}

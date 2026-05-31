package com.acpod.client.module;

import com.acpod.client.config.ConfigManager;
import com.acpod.client.module.setting.Setting;
import net.minecraft.client.Minecraft;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public abstract class Module {

    protected static final Minecraft mc = Minecraft.getMinecraft();

    public final String name;
    /** Nome camuflado exibido no HUD / fora do menu. */
    public final String displayName;
    public final Category category;
    public final String description;
    public int keyBind;
    public boolean enabled;

    private final List<Setting<?>> settings = new ArrayList<Setting<?>>();

    protected Module(String name, String displayName, Category category, int keyBind, String description) {
        this.name = name;
        this.displayName = displayName;
        this.category = category;
        this.keyBind = keyBind;
        this.description = description;
    }

    protected <T extends Setting<?>> T addSetting(T setting) {
        settings.add(setting);
        return setting;
    }

    public List<Setting<?>> getSettings() {
        return Collections.unmodifiableList(settings);
    }

    public void toggle() {
        setEnabled(!enabled);
    }

    public void setEnabled(boolean enabled) {
        if (this.enabled == enabled) {
            return;
        }
        this.enabled = enabled;
        if (enabled) {
            onEnable();
        } else {
            onDisable();
        }
        ConfigManager.save();
    }

    public void onEnable() {
    }

    public void onDisable() {
    }

    public void onUpdate() {
    }
}

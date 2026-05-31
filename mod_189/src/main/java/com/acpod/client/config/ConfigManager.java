package com.acpod.client.config;

import com.acpod.client.module.Module;
import com.acpod.client.module.ModuleManager;
import com.acpod.client.module.setting.BooleanSetting;
import com.acpod.client.module.setting.ModeSetting;
import com.acpod.client.module.setting.NumberSetting;
import com.acpod.client.module.setting.Setting;

import java.io.*;
import java.util.Properties;

public final class ConfigManager {

    private static File configFile;

    private ConfigManager() {
    }

    public static void init(File configDir) {
        if (!configDir.exists()) {
            configDir.mkdirs();
        }
        configFile = new File(configDir, "novaoverlay.cfg");
        File legacy = new File(configDir, "nengueclient-mod.cfg");
        if (!configFile.exists() && legacy.exists()) {
            legacy.renameTo(configFile);
        }
    }

    public static void load() {
        if (configFile == null || !configFile.exists()) {
            return;
        }

        Properties props = new Properties();
        FileInputStream in = null;
        try {
            in = new FileInputStream(configFile);
            props.load(in);
        } catch (IOException ignored) {
            return;
        } finally {
            closeQuietly(in);
        }

        for (Module module : ModuleManager.getModules()) {
            String enabledKey = key(module, "enabled");
            if (props.containsKey(enabledKey)) {
                module.enabled = "true".equalsIgnoreCase(props.getProperty(enabledKey));
            }

            String bindKey = key(module, "key");
            if (props.containsKey(bindKey)) {
                try {
                    module.keyBind = Integer.parseInt(props.getProperty(bindKey));
                } catch (NumberFormatException ignored) {
                }
            }

            for (Setting<?> setting : module.getSettings()) {
                String settingKey = key(module, setting.name);
                if (!props.containsKey(settingKey)) {
                    continue;
                }
                if (setting instanceof NumberSetting) {
                    try {
                        ((NumberSetting) setting).set(Double.parseDouble(props.getProperty(settingKey)));
                    } catch (NumberFormatException ignored) {
                    }
                } else if (setting instanceof BooleanSetting) {
                    ((BooleanSetting) setting).set("true".equalsIgnoreCase(props.getProperty(settingKey)));
                } else if (setting instanceof ModeSetting) {
                    ((ModeSetting) setting).set(props.getProperty(settingKey));
                }
            }
        }
    }

    public static void save() {
        if (configFile == null) {
            return;
        }

        Properties props = new Properties();
        for (Module module : ModuleManager.getModules()) {
            props.setProperty(key(module, "enabled"), String.valueOf(module.enabled));
            props.setProperty(key(module, "key"), String.valueOf(module.keyBind));
            for (Setting<?> setting : module.getSettings()) {
                props.setProperty(key(module, setting.name), String.valueOf(setting.get()));
            }
        }

        FileOutputStream out = null;
        try {
            out = new FileOutputStream(configFile);
            props.store(out, "NovaOverlay 1.8.9");
        } catch (IOException ignored) {
        } finally {
            closeQuietly(out);
        }
    }

    private static String key(Module module, String suffix) {
        return module.name.replace(" ", "") + "." + suffix.replace(" ", "");
    }

    private static void closeQuietly(Closeable closeable) {
        if (closeable != null) {
            try {
                closeable.close();
            } catch (IOException ignored) {
            }
        }
    }
}

package com.acpod.client.module;

import com.acpod.client.module.impl.combat.AutoClickModule;
import com.acpod.client.module.impl.combat.BlockHitModule;
import com.acpod.client.module.impl.combat.ReachModule;
import com.acpod.client.module.impl.combat.VelocityModule;
import com.acpod.client.module.impl.combat.WTapModule;
import com.acpod.client.module.impl.movement.AutoSprintModule;
import com.acpod.client.module.impl.movement.BridgeAssistModule;
import com.acpod.client.module.impl.movement.SpeedModule;
import com.acpod.client.module.impl.player.FastPlaceModule;
import com.acpod.client.module.impl.render.FullBrightModule;
import com.acpod.client.module.impl.render.HudModule;
import org.lwjgl.input.Keyboard;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class ModuleManager {

    private static final List<Module> modules = new ArrayList<Module>();

    private ModuleManager() {
    }

    public static void init() {
        modules.clear();
        register(new ReachModule());
        register(new VelocityModule());
        register(new AutoClickModule());
        register(new WTapModule());
        register(new BlockHitModule());
        register(new AutoSprintModule());
        register(new SpeedModule());
        register(new BridgeAssistModule());
        register(new FastPlaceModule());
        register(new FullBrightModule());
        register(new HudModule());
    }

    private static void register(Module module) {
        modules.add(module);
    }

    public static List<Module> getModules() {
        return Collections.unmodifiableList(modules);
    }

    public static List<Module> getByCategory(Category category) {
        List<Module> list = new ArrayList<Module>();
        for (Module module : modules) {
            if (module.category == category) {
                list.add(module);
            }
        }
        return list;
    }

    public static Module getByName(String name) {
        for (Module module : modules) {
            if (module.name.equalsIgnoreCase(name)) {
                return module;
            }
        }
        return null;
    }

    public static void onKey(int key) {
        if (key <= 0) {
            return;
        }
        for (Module module : modules) {
            if (module.keyBind == key) {
                module.toggle();
            }
        }
    }

    public static String keyName(int key) {
        if (key <= 0) {
            return "NONE";
        }
        return Keyboard.getKeyName(key);
    }
}

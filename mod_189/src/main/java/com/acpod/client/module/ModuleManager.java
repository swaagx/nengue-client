package com.acpod.client.module;

import com.acpod.client.module.impl.combat.AutoClickModule;
import com.acpod.client.module.impl.combat.FakeLagModule;
import com.acpod.client.module.impl.combat.ReachModule;
import com.acpod.client.module.impl.combat.VelocityModule;
import com.acpod.client.module.impl.movement.FlyModule;
import com.acpod.client.module.impl.movement.JesusModule;
import com.acpod.client.module.impl.movement.NoFallModule;
import com.acpod.client.module.impl.movement.SafeWalkModule;
import com.acpod.client.module.impl.movement.SpeedModule;
import com.acpod.client.module.impl.player.AutoPlaceModule;
import com.acpod.client.module.impl.player.FastPlaceModule;
import com.acpod.client.module.impl.render.HudModule;
import com.acpod.client.module.impl.render.WallhackModule;
import com.acpod.client.module.impl.render.XrayModule;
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
        register(new HudModule());
        register(new ReachModule());
        register(new VelocityModule());
        register(new AutoClickModule());
        register(new FakeLagModule());
        register(new SpeedModule());
        register(new FlyModule());
        register(new NoFallModule());
        register(new JesusModule());
        register(new SafeWalkModule());
        register(new FastPlaceModule());
        register(new AutoPlaceModule());
        register(new WallhackModule());
        register(new XrayModule());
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

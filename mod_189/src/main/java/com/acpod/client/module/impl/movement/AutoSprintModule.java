package com.acpod.client.module.impl.movement;

import com.acpod.client.module.Category;
import com.acpod.client.module.Module;
import org.lwjgl.input.Keyboard;

public class AutoSprintModule extends Module {

    public AutoSprintModule() {
        super("AutoSprint", Category.MOVEMENT, Keyboard.KEY_NONE, "Sprint automatico");
    }
}

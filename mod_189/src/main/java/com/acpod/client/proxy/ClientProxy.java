package com.acpod.client.proxy;

import com.acpod.client.handler.CombatHandler;
import com.acpod.client.handler.KeyHandler;
import com.acpod.client.handler.MovementHandler;
import com.acpod.client.handler.NetworkHandler;
import com.acpod.client.handler.PlayerHandler;
import com.acpod.client.handler.RenderHandler;
import com.acpod.client.module.Module;
import com.acpod.client.module.ModuleManager;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.input.Keyboard;

public class ClientProxy extends CommonProxy {

    private final KeyHandler keyHandler = new KeyHandler();
    private final CombatHandler combatHandler = new CombatHandler();
    private final MovementHandler movementHandler = new MovementHandler();
    private final NetworkHandler networkHandler = new NetworkHandler();
    private final RenderHandler renderHandler = new RenderHandler();
    private final PlayerHandler playerHandler = new PlayerHandler();
    private final boolean[] keysDown = new boolean[256];

    @Override
    public void init() {
        KeyHandler.registerKeyBindings();
        MinecraftForge.EVENT_BUS.register(keyHandler);
        MinecraftForge.EVENT_BUS.register(combatHandler);
        MinecraftForge.EVENT_BUS.register(movementHandler);
        MinecraftForge.EVENT_BUS.register(networkHandler);
        MinecraftForge.EVENT_BUS.register(renderHandler);
        MinecraftForge.EVENT_BUS.register(playerHandler);
        MinecraftForge.EVENT_BUS.register(this);
    }

    @SubscribeEvent
    public void onKeyInput(InputEvent.KeyInputEvent event) {
        if (keyHandler.consumeMenuPress()) {
            keyHandler.openMenu();
            return;
        }
        if (Keyboard.getEventKeyState()) {
            keyHandler.onKey(Keyboard.getEventKey());
        }
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        if (keyHandler.consumeMenuPress()) {
            keyHandler.openMenu();
            return;
        }
        pollModuleKeys();
    }

    private void pollModuleKeys() {
        for (Module module : ModuleManager.getModules()) {
            if (module.keyBind <= 0) {
                continue;
            }
            pollKey(module.keyBind);
        }
    }

    private void pollKey(int key) {
        if (key < 0 || key >= keysDown.length) {
            return;
        }
        boolean down;
        try {
            down = Keyboard.isKeyDown(key);
        } catch (Exception ignored) {
            return;
        }
        if (down && !keysDown[key]) {
            keyHandler.onKey(key);
        }
        keysDown[key] = down;
    }
}

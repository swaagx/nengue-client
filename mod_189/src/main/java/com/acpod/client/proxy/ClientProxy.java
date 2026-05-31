package com.acpod.client.proxy;

import com.acpod.client.handler.ClientHandler;
import com.acpod.client.handler.CombatHandler;
import com.acpod.client.handler.KeyHandler;
import com.acpod.client.handler.MovementHandler;
import com.acpod.client.handler.RenderHandler;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.input.Keyboard;

public class ClientProxy extends CommonProxy {

    private final KeyHandler keyHandler = new KeyHandler();
    private final ClientHandler clientHandler = new ClientHandler();
    private final CombatHandler combatHandler = new CombatHandler();
    private final MovementHandler movementHandler = new MovementHandler();
    private final RenderHandler renderHandler = new RenderHandler();

    @Override
    public void init() {
        MinecraftForge.EVENT_BUS.register(keyHandler);
        MinecraftForge.EVENT_BUS.register(clientHandler);
        MinecraftForge.EVENT_BUS.register(combatHandler);
        MinecraftForge.EVENT_BUS.register(movementHandler);
        MinecraftForge.EVENT_BUS.register(renderHandler);
        MinecraftForge.EVENT_BUS.register(this);
    }

    @SubscribeEvent
    public void onKey(InputEvent.KeyInputEvent event) {
        if (!Keyboard.getEventKeyState()) {
            return;
        }
        keyHandler.onKey(Keyboard.getEventKey());
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            clientHandler.onTick();
        }
    }
}

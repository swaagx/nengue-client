package com.acpod.client.handler;

import com.acpod.client.module.ModuleManager;
import com.acpod.client.module.impl.combat.FakeLagModule;
import io.netty.channel.Channel;
import io.netty.channel.ChannelDuplexHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelPromise;
import net.minecraft.client.Minecraft;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.client.C00PacketKeepAlive;
import net.minecraft.network.play.client.C03PacketPlayer;
import net.minecraft.network.play.client.C0FPacketConfirmTransaction;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.network.FMLNetworkEvent;

import java.lang.reflect.Field;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

public class NetworkHandler {

    private static final Queue<Packet<?>> DELAYED = new ConcurrentLinkedQueue<Packet<?>>();
    private static boolean injected;
    private static long lastFlush;

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }

        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null || mc.getNetHandler() == null) {
            return;
        }

        tryInject(mc);

        FakeLagModule fakeLag = (FakeLagModule) ModuleManager.getByName("FakeLag");
        if (fakeLag == null || !fakeLag.enabled) {
            flushAll(mc);
            return;
        }

        long delay = fakeLag.delay.getInt();
        if (System.currentTimeMillis() - lastFlush >= delay) {
            flushBurst(mc, fakeLag.burst.getInt());
            lastFlush = System.currentTimeMillis();
        }
    }

    @SubscribeEvent
    public void onDisconnect(FMLNetworkEvent.ClientDisconnectionFromServerEvent event) {
        reset();
    }

    public static void flushAll() {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.getNetHandler() != null) {
            flushAll(mc);
        }
    }

    private static void flushAll(Minecraft mc) {
        Packet<?> packet;
        while ((packet = DELAYED.poll()) != null) {
            mc.getNetHandler().addToSendQueue(packet);
        }
    }

    private static void flushBurst(Minecraft mc, int max) {
        int sent = 0;
        Packet<?> packet;
        while (sent < max && (packet = DELAYED.poll()) != null) {
            mc.getNetHandler().addToSendQueue(packet);
            sent++;
        }
    }

    private static boolean shouldDelay(Packet<?> packet) {
        FakeLagModule fakeLag = (FakeLagModule) ModuleManager.getByName("FakeLag");
        if (fakeLag == null || !fakeLag.enabled) {
            return false;
        }
        return packet instanceof C03PacketPlayer
                || packet instanceof C0FPacketConfirmTransaction
                || packet instanceof C00PacketKeepAlive;
    }

    private static void queue(Packet<?> packet) {
        DELAYED.add(packet);
    }

    private static void tryInject(Minecraft mc) {
        if (injected) {
            return;
        }
        try {
            NetworkManager manager = getNetworkManager(mc.getNetHandler());
            if (manager == null) {
                return;
            }

            Field channelField = NetworkManager.class.getDeclaredField("channel");
            channelField.setAccessible(true);
            Channel channel = (Channel) channelField.get(manager);
            if (channel == null || channel.pipeline().get("nova_sync") != null) {
                return;
            }

            channel.pipeline().addBefore("packet_handler", "nova_sync", new ChannelDuplexHandler() {
                @Override
                public void write(ChannelHandlerContext ctx, Object msg, ChannelPromise promise) throws Exception {
                    if (msg instanceof Packet && shouldDelay((Packet<?>) msg)) {
                        queue((Packet<?>) msg);
                        return;
                    }
                    super.write(ctx, msg, promise);
                }
            });
            injected = true;
        } catch (Exception ignored) {
        }
    }

    private static NetworkManager getNetworkManager(NetHandlerPlayClient handler) {
        try {
            Field field = NetHandlerPlayClient.class.getDeclaredField("netManager");
            field.setAccessible(true);
            return (NetworkManager) field.get(handler);
        } catch (Exception ignored) {
            return null;
        }
    }

    public static void reset() {
        injected = false;
        DELAYED.clear();
        lastFlush = 0L;
    }
}

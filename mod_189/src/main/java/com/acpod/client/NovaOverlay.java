package com.acpod.client;

import com.acpod.client.config.ConfigManager;
import com.acpod.client.module.ModuleManager;
import com.acpod.client.proxy.CommonProxy;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.Mod.EventHandler;
import net.minecraftforge.fml.common.SidedProxy;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.relauncher.Side;

@Mod(
        modid = NovaOverlay.MODID,
        name = NovaOverlay.NAME,
        version = NovaOverlay.VERSION,
        clientSideOnly = true,
        acceptedMinecraftVersions = "[1.8.9]"
)
public class NovaOverlay {

    public static final String MODID = "novaoverlay";
    public static final String NAME = "NovaOverlay";
    public static final String VERSION = "1.0";

    @Mod.Instance(MODID)
    public static NovaOverlay INSTANCE;

    @SidedProxy(clientSide = "com.acpod.client.proxy.ClientProxy", serverSide = "com.acpod.client.proxy.CommonProxy")
    public static CommonProxy proxy;

    @EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        ConfigManager.init(event.getModConfigurationDirectory());
    }

    @EventHandler
    public void init(FMLInitializationEvent event) {
        if (event.getSide() == Side.CLIENT) {
            ModuleManager.init();
            ConfigManager.load();
        }
        proxy.init();
    }
}

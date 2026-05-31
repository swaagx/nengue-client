package com.nengue.agent.util;

import com.nengue.agent.config.NengueConfig;
import com.nengue.agent.game.ClassScanner;
import com.nengue.agent.game.MinecraftHook;

import java.io.File;
import java.io.FileOutputStream;
import java.io.PrintWriter;

public final class AgentStatus {

    private static String lastError = "";
    private static int tickCount;
    private static int moduleTicks;
    private static String bindInfo = "";

    private AgentStatus() {
    }

    public static void setError(String err) {
        lastError = err != null ? err : "";
    }

    public static void heartbeat() {
        tickCount++;
    }

    public static void moduleOk(MinecraftHook hook) {
        moduleTicks++;
        if (hook == null) {
            bindInfo = "";
            return;
        }
        bindInfo = "reach=" + hook.isReachBound()
                + " mot_valid=" + hook.isMotionValidated()
                + " mot_idx=" + hook.getMotionIndex()
                + " ctrl=" + hook.getControllerClassName();
    }

    public static void writeHook(MinecraftHook hook, boolean hookInstalled) {
        try {
            ClassScanner.ScanResult scan = ClassScanner.getLastScan();
            File dir = new File(System.getProperty("java.io.tmpdir"), "NengueClient");
            dir.mkdirs();
            PrintWriter w = new PrintWriter(new FileOutputStream(new File(dir, "status.txt")));
            w.println("agent=ok");
            w.println("build=" + com.nengue.agent.hook.HookInstaller.BUILD);
            w.println("time=" + System.currentTimeMillis());
            w.println("hook=" + hookInstalled);
            w.println("hook_on=" + com.nengue.agent.hook.HookInstaller.getInstalledOn());
            w.println("minecraft=" + (hook != null && hook.hasMinecraft()));
            w.println("mc_valid=" + (hook != null && hook.isMinecraftValidated()));
            w.println("player=" + (hook != null && hook.isPlayerReady()));
            w.println("motion=" + (hook != null && hook.isMotionReady()));
            w.println("ticks=" + tickCount);
            w.println("scan_loaded=" + scan.loadedClasses);
            w.println("scan_bytes=" + scan.bytesOk);
            w.println("scan_mc_named=" + scan.mcInName);
            w.println("scan_best=" + scan.bestName);
            w.println("scan_score=" + scan.bestScore);
            if (scan.mcInName == 0 && scan.loadedClasses > 100) {
                w.println("hint=PROCESSO ERRADO - selecione outro javaw com [MINECRAFT?]");
            }
            w.println("fly_cfg=" + NengueConfig.flyEnabled);
            w.println("reach_cfg=" + NengueConfig.reachEnabled);
            w.println("autoclick_cfg=" + NengueConfig.autoClickEnabled);
            w.println("velocity_cfg=" + NengueConfig.velocityEnabled);
            if (hook != null) {
                w.println("mc_class=" + hook.getMinecraftClassName());
                w.println("player_class=" + hook.getPlayerClassName());
                w.println("motion_mode=" + hook.getMotionMode());
                w.println("bind=" + bindInfo);
                w.println("diag=" + hook.getBindDiagnostics());
                w.println("modules=" + moduleTicks);
            }
            w.println("error=" + lastError);
            w.println("panel=external");
            w.println("asm=" + com.nengue.agent.hook.TickHook.isAsmActive());
            w.println("player_asm=" + com.nengue.agent.hook.TickHook.isPlayerHookActive());
            w.println("player_hook=" + com.nengue.agent.hook.PlayerHook.getHookedClass()
                    + "." + com.nengue.agent.hook.PlayerHook.getHookedMethod());
            w.println("player_hook_fail=" + com.nengue.agent.hook.PlayerHook.getLastFail());
            w.println("reach_hook=" + com.nengue.agent.hook.ReachHookInstaller.getHookedClass()
                    + "." + com.nengue.agent.hook.ReachHookInstaller.getHookedMethod());
            w.println("reach_hook_fail=" + com.nengue.agent.hook.ReachHookInstaller.getLastFail());
            w.close();
        } catch (Throwable ignored) {
        }
    }
}

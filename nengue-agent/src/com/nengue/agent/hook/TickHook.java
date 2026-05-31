package com.nengue.agent.hook;

import com.nengue.agent.config.NengueConfig;
import com.nengue.agent.game.MinecraftHook;
import com.nengue.agent.modules.ModuleRunner;
import com.nengue.agent.util.AgentStatus;

/**
 * Cheats run on the Minecraft client thread only.
 * External WinForms panel writes live.cfg; we reload and apply each tick.
 */
public final class TickHook {

    private static MinecraftHook hook;
    private static ModuleRunner modules;
    private static volatile boolean announced;
    private static volatile long lastAsmTickMs;
    private static volatile long lastPlayerTickMs;
    private static volatile long lastModuleMs;
    private static volatile boolean bootstrapPending;

    private TickHook() {
    }

    public static void install(MinecraftHook h) {
        hook = h;
        modules = new ModuleRunner(h);
        NengueConfig.load();
    }

    public static MinecraftHook getHook() {
        return hook;
    }

    /** Movement cheats — injected into player onLivingUpdate (mid tick, game thread). */
    public static void onPlayerUpdate() {
        lastPlayerTickMs = System.currentTimeMillis();
        if (hook == null || modules == null) {
            return;
        }
        try {
            NengueConfig.reloadIfModified();
            if (hook.refresh()) {
                modules.tickMovement();
            }
        } catch (Throwable t) {
            AgentStatus.setError(t.getMessage() != null ? t.getMessage() : t.getClass().getSimpleName());
        }
    }

    /** End-of-frame fallback from Minecraft game loop. */
    public static void onTick() {
        lastAsmTickMs = System.currentTimeMillis();
        runModules();
    }

    public static boolean claimBootstrap() {
        if (isAsmActive() || bootstrapPending) {
            return false;
        }
        bootstrapPending = true;
        return true;
    }

    public static void onTickFromBootstrap() {
        bootstrapPending = false;
        if (isAsmActive()) {
            return;
        }
        runModules();
    }

    public static boolean isAsmActive() {
        return System.currentTimeMillis() - lastAsmTickMs < 400L;
    }

    public static boolean isPlayerHookActive() {
        return System.currentTimeMillis() - lastPlayerTickMs < 400L;
    }

    private static void runModules() {
        if (hook == null || modules == null) {
            return;
        }
        long now = System.currentTimeMillis();
        if (now - lastModuleMs < 15L) {
            return;
        }
        lastModuleMs = now;

        try {
            AgentStatus.heartbeat();
            NengueConfig.reloadIfModified();

            boolean inWorld = hook.refresh();
            if (inWorld) {
                if (!announced) {
                    announced = true;
                    hook.sendChatMessage("[NENGUE] Ativo! Painel externo = cheats");
                }
                PlayerHook.resetIfBad();
                PlayerHook.tryInstall(HookInstaller.getInstrumentation(), hook);
                ReachHookInstaller.tryInstall(HookInstaller.getInstrumentation(), hook);
                modules.tickCombat();
                modules.tickMovement();
                AgentStatus.setError(hook.getLastError());
                AgentStatus.moduleOk(hook);
            } else if (hook.hasMinecraft()) {
                AgentStatus.setError(hook.getLastError());
            }
        } catch (Throwable t) {
            AgentStatus.setError(t.getMessage() != null ? t.getMessage() : t.getClass().getSimpleName());
        }
    }

    public static void onRender() {
    }
}

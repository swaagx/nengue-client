package com.nengue.agent;

import com.nengue.agent.game.MinecraftHook;
import com.nengue.agent.hook.HookInstaller;
import com.nengue.agent.hook.TickHook;
import com.nengue.agent.util.AgentLog;
import com.nengue.agent.util.AgentStatus;

import java.lang.instrument.Instrumentation;

public final class NengueCore {

    private static volatile boolean running;
    private static long lastStatusWrite;

    private NengueCore() {
    }

    public static void start(Instrumentation inst) {
        if (running) {
            return;
        }
        running = true;

        final MinecraftHook hook = new MinecraftHook(inst);
        TickHook.install(hook);

        try {
            HookInstaller.register(inst, hook);
        } catch (Throwable t) {
            AgentLog.errorOnce("register", t);
        }

        AgentStatus.writeHook(hook, false);

        Thread t = new Thread(new Runnable() {
            @Override
            public void run() {
                bootstrap(inst, hook);
            }
        }, "NengueClient-Main");
        t.setDaemon(true);
        t.start();
    }

    private static void bootstrap(Instrumentation inst, MinecraftHook hook) {
        AgentLog.init("bootstrap " + HookInstaller.BUILD);

        while (running) {
            try {
                if (HookInstaller.isInstalled() && !hook.isMinecraftValidated()) {
                    hook.clearMinecraft();
                    HookInstaller.reset();
                }
                if (HookInstaller.isInstalled() && HookInstaller.getInstalledOn().indexOf('$') >= 0) {
                    hook.clearMinecraft();
                    HookInstaller.reset();
                }

                if (!HookInstaller.isInstalled()) {
                    HookInstaller.tryInstall(inst, hook);
                }

                if (HookInstaller.isInstalled() && !hook.hasMinecraft()) {
                    hook.discoverFromInstrumentation(inst);
                }

                if (HookInstaller.isInstalled() && hook.hasMinecraft() && TickHook.claimBootstrap()) {
                    hook.runOnMainThread(new Runnable() {
                        @Override
                        public void run() {
                            TickHook.onTickFromBootstrap();
                        }
                    });
                }

                long now = System.currentTimeMillis();
                if (now - lastStatusWrite > 300) {
                    lastStatusWrite = now;
                    AgentStatus.writeHook(hook, HookInstaller.isInstalled());
                }

                sleep(HookInstaller.isInstalled() ? 100 : 200);
            } catch (Throwable e) {
                AgentLog.errorOnce("bootstrap", e);
                sleep(500);
            }
        }
    }

    private static void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException ignored) {
        }
    }
}

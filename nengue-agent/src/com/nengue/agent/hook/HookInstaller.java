package com.nengue.agent.hook;

import com.nengue.agent.game.ClassScanner;
import com.nengue.agent.game.MinecraftHook;
import com.nengue.agent.util.AgentLog;

import java.lang.instrument.ClassFileTransformer;
import java.lang.instrument.Instrumentation;

public final class HookInstaller {

    public static final String BUILD = "v23";

    private static volatile boolean installed;
    private static volatile String installedOn;
    private static volatile MinecraftHook boundHook;
    private static volatile Instrumentation instrumentation;
    private static final MinecraftTransformer TRANSFORMER = new MinecraftTransformer();
    private static final PlayerTransformer PLAYER_TRANSFORMER = new PlayerTransformer();
    private static final ReachTransformer REACH_TRANSFORMER = ReachHookInstaller.getTransformer();

    private HookInstaller() {
    }

    public static Instrumentation getInstrumentation() {
        return instrumentation;
    }

    public static void register(Instrumentation inst, MinecraftHook hook) {
        boundHook = hook;
        instrumentation = inst;
        inst.addTransformer(new ClassFileTransformer() {
            @Override
            public byte[] transform(ClassLoader loader, String className, Class<?> classBeingRedefined,
                                    java.security.ProtectionDomain protectionDomain, byte[] classfileBuffer) {
                if (className == null || classfileBuffer == null) {
                    return null;
                }
                byte[] playerPatch = PLAYER_TRANSFORMER.transform(className, classfileBuffer);
                if (playerPatch != null) {
                    return playerPatch;
                }
                byte[] reachPatch = REACH_TRANSFORMER.transform(className, classfileBuffer);
                if (reachPatch != null) {
                    return reachPatch;
                }
                String dotted = className.replace('/', '.');
                if (dotted.indexOf('$') >= 0 || ClassScanner.isPackageBlacklisted(dotted)) {
                    return TRANSFORMER.transform(className, classfileBuffer);
                }
                int score = MinecraftTransformer.scoreMinecraftClass(dotted, classfileBuffer);
                int obf = ClassScanner.scoreBytes(dotted, classfileBuffer);
                if (obf > score) {
                    score = obf;
                }
                if (score < 80) {
                    return TRANSFORMER.transform(className, classfileBuffer);
                }
                byte[] patched = TRANSFORMER.transformTarget(className, classfileBuffer);
                if (patched != null) {
                    installed = true;
                    installedOn = dotted;
                    bindHookClass(loader, dotted, hook);
                    AgentLog.info("auto-hook " + dotted + " score=" + score);
                    return patched;
                }
                byte[] overlay = TRANSFORMER.transformOverlay(className, classfileBuffer);
                return overlay != null ? overlay : TRANSFORMER.transform(className, classfileBuffer);
            }
        }, true);
    }

    private static void bindHookClass(ClassLoader loader, String dotted, MinecraftHook hook) {
        try {
            Class<?> c = Class.forName(dotted, false, loader != null ? loader : ClassLoader.getSystemClassLoader());
            hook.forceBindMinecraft(c);
        } catch (Throwable t) {
            AgentLog.info("bind fail " + dotted + " " + t.getMessage());
        }
    }

    public static void reset() {
        installed = false;
        installedOn = null;
        TRANSFORMER.clearTarget();
    }

    public static boolean tryInstall(Instrumentation inst, MinecraftHook hook) {
        if (isInstalled()) {
            return true;
        }

        ClassScanner.ScanResult scan = ClassScanner.scan(inst);
        Class<?> mc = scan.minecraft;
        if (mc == null) {
            AgentLog.info("scan fail best=" + scan.bestName + " score=" + scan.bestScore
                    + " loaded=" + scan.loadedClasses + " mcNamed=" + scan.mcInName);
            return false;
        }

        return installOn(inst, hook, mc);
    }

    public static boolean tryInstallByScan(Instrumentation inst, MinecraftHook hook) {
        return tryInstall(inst, hook);
    }

    private static boolean installOn(Instrumentation inst, MinecraftHook hook, Class<?> mc) {
        mc = resolveOuterClass(mc, inst);
        if (mc == null) {
            return false;
        }
        try {
            hook.forceBindMinecraft(mc);
            if (!hook.isMinecraftValidated()) {
                hook.clearMinecraft();
                AgentLog.info("rejeitado: " + mc.getName());
                return false;
            }
            TRANSFORMER.setTarget(mc.getName().replace('.', '/'));
            inst.retransformClasses(mc);
            installed = true;
            installedOn = mc.getName();
            System.out.println("[NENGUE CLIENT] Tick hook em: " + mc.getName());
            AgentLog.info("hook ok " + mc.getName());
            retransformOverlays(inst);
            return true;
        } catch (Throwable t) {
            System.out.println("[NENGUE CLIENT] Hook falhou: " + t.getMessage());
            AgentLog.errorOnce("hook", t);
            return false;
        }
    }

    public static boolean isInstalled() {
        if (!installed) {
            return false;
        }
        if (installedOn != null && (isBlacklisted(installedOn.toLowerCase()) || installedOn.indexOf('$') >= 0)) {
            reset();
            return false;
        }
        return true;
    }

    public static String getInstalledOn() {
        return installedOn != null ? installedOn : "none";
    }

    private static boolean isBlacklisted(String lower) {
        return lower.contains("netty") || lower.contains("eventexecutor") || lower.startsWith("io.")
                || lower.startsWith("java.") || lower.startsWith("com.nengue") || lower.contains("$");
    }

    static Class<?> resolveOuterClass(Class<?> c, Instrumentation inst) {
        if (c == null) {
            return null;
        }
        String name = c.getName();
        if (name.indexOf('$') < 0) {
            return c;
        }
        String outer = name.substring(0, name.indexOf('$'));
        for (Class<?> loaded : inst.getAllLoadedClasses()) {
            if (loaded != null && outer.equals(loaded.getName())) {
                return loaded;
            }
        }
        try {
            return Class.forName(outer, false, c.getClassLoader());
        } catch (Throwable t) {
            return null;
        }
    }

    private static void retransformOverlays(Instrumentation inst) {
        for (Class<?> c : inst.getAllLoadedClasses()) {
            if (c == null || c.getName().indexOf('$') >= 0) {
                continue;
            }
            byte[] bytes = ClassScanner.loadBytes(c);
            if (bytes == null || !MinecraftTransformer.hasOverlayMethod(bytes)) {
                continue;
            }
            try {
                inst.retransformClasses(c);
                AgentLog.info("overlay hook " + c.getName());
            } catch (Throwable t) {
                AgentLog.info("overlay fail " + c.getName());
            }
        }
    }
}

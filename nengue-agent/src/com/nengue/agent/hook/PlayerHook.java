package com.nengue.agent.hook;

import com.nengue.agent.game.ClassScanner;
import com.nengue.agent.game.MinecraftHook;
import com.nengue.agent.game.ObfBytecode;
import com.nengue.agent.game.ObfCombat;
import com.nengue.agent.util.AgentLog;

import java.lang.instrument.Instrumentation;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

public final class PlayerHook {

    private static volatile String hookedClass;
    private static volatile String hookedMethod;
    private static volatile String lastFail = "";
    private static final PlayerTransformer TRANSFORMER = new PlayerTransformer();

    private PlayerHook() {
    }

    public static String getHookedClass() {
        return hookedClass != null ? hookedClass : "none";
    }

    public static String getHookedMethod() {
        return hookedMethod != null ? hookedMethod : "none";
    }

    public static String getLastFail() {
        return lastFail != null ? lastFail : "";
    }

    public static void resetIfBad() {
        if (hookedMethod != null && ObfCombat.isBlacklistedMethod(hookedMethod)) {
            hookedClass = null;
            hookedMethod = null;
            TRANSFORMER.setTarget(null, null);
        }
    }

    public static void tryInstall(Instrumentation inst, MinecraftHook hook) {
        if (inst == null || hook == null || !hook.isPlayerReady()) {
            return;
        }
        resetIfBad();

        Object player = hook.getPlayer();
        if (player == null) {
            return;
        }

        Class<?> hookTarget = null;
        String method = null;
        int bestScore = -1;

        for (Class<?> c = player.getClass(); c != null && !c.getName().startsWith("java."); c = c.getSuperclass()) {
            String candidate = findUpdateMethod(inst, c);
            if (candidate == null || ObfCombat.isBlacklistedMethod(candidate)) {
                continue;
            }
            byte[] bytes = ClassScanner.loadBytes(c);
            if (bytes == null) {
                bytes = ClassScanner.captureClassBytes(inst, c);
            }
            int score = scoreMethod(bytes, candidate);
            if (score > bestScore) {
                bestScore = score;
                hookTarget = c;
                method = candidate;
            }
        }

        if (hookTarget == null || method == null) {
            lastFail = "no_method";
            return;
        }

        String name = hookTarget.getName();
        if (name.equals(hookedClass) && method.equals(hookedMethod)) {
            lastFail = "";
            return;
        }
        if (!inst.isModifiableClass(hookTarget)) {
            lastFail = "not_modifiable";
            return;
        }
        try {
            TRANSFORMER.setTarget(name.replace('.', '/'), method);
            inst.retransformClasses(hookTarget);
            hookedClass = name;
            hookedMethod = method;
            lastFail = "";
            AgentLog.info("player hook " + name + "." + method);
        } catch (Throwable t) {
            lastFail = t.getClass().getSimpleName();
            AgentLog.info("player hook fail " + t.getMessage());
        }
    }

    private static int scoreMethod(byte[] bytes, String method) {
        if (bytes == null || method == null) {
            return 1;
        }
        int size = PlayerTransformer.methodSize(bytes, method);
        if (method.equals("onLivingUpdate") || method.equals("func_70636_a")) {
            return size + 10000;
        }
        return size;
    }

    private static String findUpdateMethod(Instrumentation inst, Class<?> c) {
        String fromNames = findNamedLivingUpdate(c);
        if (fromNames != null) {
            return fromNames;
        }
        byte[] bytes = ClassScanner.loadBytes(c);
        if (bytes == null) {
            bytes = ClassScanner.captureClassBytes(inst, c);
        }
        if (bytes != null) {
            String living = ObfBytecode.findLivingUpdateMethod(bytes);
            if (living != null && !ObfCombat.isBlacklistedMethod(living)) {
                return living;
            }
            String fallback = ObfBytecode.findLivingUpdateFallback(bytes);
            if (fallback != null && !ObfCombat.isBlacklistedMethod(fallback)) {
                return fallback;
            }
        }
        return findBestDeclaredVoid(c);
    }

    private static String findNamedLivingUpdate(Class<?> c) {
        for (String name : new String[]{"onLivingUpdate", "func_70636_a", "m_8119_"}) {
            try {
                Method m = c.getDeclaredMethod(name);
                if (m.getReturnType() == void.class && m.getParameterTypes().length == 0
                        && !Modifier.isAbstract(m.getModifiers())) {
                    return name;
                }
            } catch (NoSuchMethodException ignored) {
            }
        }
        return null;
    }

    /** Only declared methods on game class — never Object.wait from getMethods(). */
    private static String findBestDeclaredVoid(Class<?> c) {
        String best = null;
        int bestSize = 0;
        byte[] bytes = ClassScanner.loadBytes(c);
        for (Method m : c.getDeclaredMethods()) {
            if (Modifier.isAbstract(m.getModifiers()) || m.getReturnType() != void.class
                    || m.getParameterTypes().length != 0 || ObfCombat.isBlacklistedMethod(m.getName())) {
                continue;
            }
            int size = bytes != null ? PlayerTransformer.methodSize(bytes, m.getName()) : 0;
            if (size > bestSize) {
                bestSize = size;
                best = m.getName();
            }
        }
        return best;
    }
}

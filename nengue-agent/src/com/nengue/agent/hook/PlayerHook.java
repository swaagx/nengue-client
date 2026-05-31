package com.nengue.agent.hook;

import com.nengue.agent.game.ClassScanner;
import com.nengue.agent.game.MinecraftHook;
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

    public static void tryInstall(Instrumentation inst, MinecraftHook hook) {
        if (inst == null || hook == null || !hook.isPlayerReady()) {
            return;
        }
        Object player = hook.getPlayer();
        if (player == null) {
            return;
        }
        Class<?> hookTarget = null;
        String method = null;
        for (Class<?> c = player.getClass(); c != null && !c.getName().startsWith("java."); c = c.getSuperclass()) {
            method = findUpdateMethod(inst, c);
            if (method != null) {
                hookTarget = c;
                if (method.equals("onLivingUpdate") || method.equals("func_70636_a") || method.equals("m_8119_")) {
                    break;
                }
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

    private static String findUpdateMethod(Instrumentation inst, Class<?> c) {
        String fromNames = findNamedLivingUpdate(c);
        if (fromNames != null) {
            return fromNames;
        }
        byte[] bytes = ClassScanner.captureClassBytes(inst, c);
        if (bytes != null) {
            String named = PlayerTransformer.findUpdateMethod(bytes);
            if (named != null) {
                return named;
            }
        }
        return null;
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
}

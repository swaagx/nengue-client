package com.nengue.agent.hook;

import com.nengue.agent.game.ObfBytecode;
import com.nengue.agent.game.MinecraftHook;
import com.nengue.agent.util.AgentLog;

import java.lang.instrument.Instrumentation;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

public final class ReachHookInstaller {

    private static volatile String hookedClass = "none";
    private static volatile String hookedMethod = "none";
    private static volatile String lastFail = "";
    private static final ReachTransformer TRANSFORMER = new ReachTransformer();

    private ReachHookInstaller() {
    }

    public static String getHookedClass() {
        return hookedClass;
    }

    public static String getHookedMethod() {
        return hookedMethod;
    }

    public static String getLastFail() {
        return lastFail != null ? lastFail : "";
    }

    public static ReachTransformer getTransformer() {
        return TRANSFORMER;
    }

    public static void tryInstall(Instrumentation inst, MinecraftHook hook) {
        if (inst == null || hook == null || hook.getPlayerController() == null) {
            return;
        }
        Object ctrl = hook.getPlayerController();
        Class<?> ctrlClass = ctrl.getClass();
        String cls = ctrlClass.getName();

        if (!cls.equals(hookedClass) && !"none".equals(hookedClass)) {
            TRANSFORMER.clearTarget();
            hookedClass = "none";
            hookedMethod = "none";
        }

        if (cls.equals(hookedClass) && !"none".equals(hookedMethod)) {
            lastFail = "";
            return;
        }

        String method = null;
        Class<?> scan = ctrlClass;
        while (scan != null && !scan.getName().startsWith("java.") && method == null) {
            byte[] bytes = ObfBytecode.classBytes(inst, scan);
            method = ObfBytecode.findBlockReachMethod(bytes);
            if (method == null) {
                method = findFirstFloatMethod(scan);
            }
            scan = scan.getSuperclass();
        }

        if (method == null) {
            lastFail = "no_reach_method";
            return;
        }
        if (!inst.isModifiableClass(ctrlClass)) {
            lastFail = "not_modifiable";
            return;
        }
        try {
            TRANSFORMER.setTarget(cls.replace('.', '/'), method);
            inst.retransformClasses(ctrlClass);
            hookedClass = cls;
            hookedMethod = method;
            lastFail = "";
            AgentLog.info("reach hook " + cls + "." + method);
        } catch (Throwable t) {
            lastFail = t.getClass().getSimpleName();
            AgentLog.info("reach hook fail " + t.getMessage());
        }
    }

    private static String findFirstFloatMethod(Class<?> c) {
        Method best = null;
        for (Method m : c.getDeclaredMethods()) {
            if (Modifier.isStatic(m.getModifiers()) || m.getReturnType() != float.class
                    || m.getParameterTypes().length != 0) {
                continue;
            }
            if (best == null || m.getName().length() < best.getName().length()) {
                best = m;
            }
        }
        return best != null ? best.getName() : null;
    }
}

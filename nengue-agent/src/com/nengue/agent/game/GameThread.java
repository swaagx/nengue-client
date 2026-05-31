package com.nengue.agent.game;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Collection;
import java.util.Queue;
import java.util.concurrent.FutureTask;

/**
 * Runs code on the Minecraft client thread via the game's scheduled task queue.
 * Works on obfuscated 1.8.9 (ave) without needing method names.
 */
public final class GameThread {

    private static Method scheduleMethod;
    private static Field taskQueueField;
    private static Constructor<?> futureTaskCtor;
    private static boolean queueLogged;
    private static boolean methodLogged;

    private GameThread() {
    }

    public static void run(MinecraftHook hook, Runnable task) {
        if (hook == null || task == null) {
            return;
        }
        Object mc = hook.getMinecraft();
        if (mc == null) {
            return;
        }
        if (scheduleViaMethod(mc, task)) {
            return;
        }
        if (scheduleViaQueue(mc, task)) {
            return;
        }
        task.run();
    }

    private static boolean scheduleViaMethod(Object mc, Runnable task) {
        try {
            if (scheduleMethod == null) {
                scheduleMethod = findScheduleMethod(mc.getClass());
            }
            if (scheduleMethod != null) {
                scheduleMethod.invoke(mc, task);
                return true;
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    private static Method findScheduleMethod(Class<?> mcClass) {
        for (Method m : mcClass.getMethods()) {
            Class<?>[] p = m.getParameterTypes();
            if (p.length == 1 && p[0] == Runnable.class && m.getReturnType() == void.class) {
                m.setAccessible(true);
                if (!methodLogged) {
                    methodLogged = true;
                    System.out.println("[NENGUE CLIENT] Scheduler method: " + m.getName());
                }
                return m;
            }
        }
        for (Class<?> c = mcClass; c != null; c = c.getSuperclass()) {
            for (Method m : c.getDeclaredMethods()) {
                Class<?>[] p = m.getParameterTypes();
                if (p.length == 1 && p[0] == Runnable.class) {
                    m.setAccessible(true);
                    if (!methodLogged) {
                        methodLogged = true;
                        System.out.println("[NENGUE CLIENT] Scheduler method: " + m.getName());
                    }
                    return m;
                }
            }
        }
        return null;
    }

    private static boolean scheduleViaQueue(Object mc, Runnable task) {
        try {
            if (taskQueueField == null) {
                taskQueueField = findTaskQueueField(mc.getClass());
            }
            if (taskQueueField == null) {
                return false;
            }
            Object queueObj = taskQueueField.get(mc);
            if (queueObj == null) {
                return false;
            }
            Object futureTask = createFutureTask(task);
            if (futureTask == null) {
                return false;
            }
            if (queueObj instanceof Queue) {
                ((Queue) queueObj).add(futureTask);
            } else if (queueObj instanceof Collection) {
                ((Collection) queueObj).add(futureTask);
            } else {
                Method add = queueObj.getClass().getMethod("add", Object.class);
                add.invoke(queueObj, futureTask);
            }
            if (!queueLogged) {
                queueLogged = true;
                System.out.println("[NENGUE CLIENT] Scheduler queue: " + taskQueueField.getName());
            }
            return true;
        } catch (Throwable ignored) {
        }
        return false;
    }

    private static Field findTaskQueueField(Class<?> mcClass) {
        Field best = null;
        int bestScore = 0;
        for (Field f : mcClass.getDeclaredFields()) {
            if (Modifier.isStatic(f.getModifiers())) {
                continue;
            }
            Class<?> type = f.getType();
            if (!Queue.class.isAssignableFrom(type) && !Collection.class.isAssignableFrom(type)) {
                continue;
            }
            String tn = type.getName().toLowerCase();
            int score = 1;
            if (tn.contains("queue") || tn.contains("deque") || tn.contains("list")) {
                score += 5;
            }
            if (f.getName().toLowerCase().contains("schedule") || f.getName().contains("71440")) {
                score += 10;
            }
            if (score > bestScore) {
                bestScore = score;
                best = f;
            }
        }
        if (best != null) {
            best.setAccessible(true);
        }
        return best;
    }

    private static Object createFutureTask(Runnable task) {
        try {
            if (futureTaskCtor == null) {
                futureTaskCtor = FutureTask.class.getConstructor(Runnable.class, Object.class);
            }
            return futureTaskCtor.newInstance(task, null);
        } catch (Throwable t) {
            return null;
        }
    }
}

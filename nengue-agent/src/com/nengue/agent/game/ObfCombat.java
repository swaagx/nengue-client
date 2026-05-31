package com.nengue.agent.game;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.List;

/** Attack target discovery without deobfuscated class names. */
public final class ObfCombat {

    private static final String[] OBJECT_METHOD_BLACKLIST = {
            "wait", "notify", "notifyAll", "finalize", "registerNatives"
    };

    private ObfCombat() {
    }

    public static boolean isBlacklistedMethod(String name) {
        if (name == null) {
            return true;
        }
        for (String b : OBJECT_METHOD_BLACKLIST) {
            if (b.equals(name)) {
                return true;
            }
        }
        return name.startsWith("<");
    }

    public static Object findAttackTarget(MinecraftHook hook, double reach) {
        Object pointed = hook.getPointedEntity();
        if (pointed != null) {
            return pointed;
        }
        try {
            Object player = hook.getPlayer();
            Object mc = hook.getMinecraft();
            if (player == null || mc == null) {
                return null;
            }
            Object world = findWorld(mc);
            if (world == null) {
                return null;
            }
            List<?> entities = getEntityList(world);
            if (entities == null || entities.isEmpty()) {
                return null;
            }

            double[] pos = readPos(player);
            float yaw = hook.getRotationYaw();
            double yawRad = Math.toRadians(yaw);
            double lookX = -Math.sin(yawRad);
            double lookZ = Math.cos(yawRad);

            Object best = null;
            double bestDist = reach;

            for (Object entity : entities) {
                if (entity == null || entity == player) {
                    continue;
                }
                if (!ObfEntityUtil.looksLikeEntity(entity.getClass())) {
                    continue;
                }
                double[] epos = readPos(entity);
                double dx = epos[0] - pos[0];
                double dy = epos[1] - pos[1];
                double dz = epos[2] - pos[2];
                double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
                if (dist < 1.0D || dist > reach) {
                    continue;
                }
                double flat = Math.sqrt(dx * dx + dz * dz);
                if (flat < 0.01D) {
                    continue;
                }
                double dot = (dx * lookX + dz * lookZ) / flat;
                if (dot < 0.25D) {
                    continue;
                }
                if (dist < bestDist) {
                    bestDist = dist;
                    best = entity;
                }
            }
            return best;
        } catch (Throwable t) {
            return null;
        }
    }

    private static double[] readPos(Object entity) throws Exception {
        List<Field> doubles = ObfEntityUtil.collectDoubleFields(entity.getClass());
        if (doubles.size() >= 3) {
            return new double[]{
                    doubles.get(0).getDouble(entity),
                    doubles.get(1).getDouble(entity),
                    doubles.get(2).getDouble(entity)
            };
        }
        return new double[]{0, 0, 0};
    }

    private static Object findWorld(Object mc) throws IllegalAccessException {
        Object named = ReflectFields.getField(mc, "theWorld", "field_71441_e", "world", "level");
        if (named != null) {
            return named;
        }
        for (Field f : mc.getClass().getDeclaredFields()) {
            if (Modifier.isStatic(f.getModifiers())) {
                continue;
            }
            f.setAccessible(true);
            Object val = f.get(mc);
            if (val != null && getEntityList(val) != null) {
                return val;
            }
        }
        return null;
    }

    @SuppressWarnings("unchecked")
    private static List<?> getEntityList(Object world) throws IllegalAccessException {
        for (Field f : world.getClass().getDeclaredFields()) {
            if (Modifier.isStatic(f.getModifiers())) {
                continue;
            }
            if (List.class.isAssignableFrom(f.getType())) {
                f.setAccessible(true);
                Object list = f.get(world);
                if (list instanceof List) {
                    return (List<?>) list;
                }
            }
        }
        for (Class<?> c = world.getClass(); c != null && !c.getName().startsWith("java."); c = c.getSuperclass()) {
            for (Field f : c.getDeclaredFields()) {
                if (List.class.isAssignableFrom(f.getType())) {
                    f.setAccessible(true);
                    Object list = f.get(world);
                    if (list instanceof List) {
                        return (List<?>) list;
                    }
                }
            }
        }
        return null;
    }
}

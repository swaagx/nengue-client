package com.nengue.agent.game;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.List;

public final class EntityUtil {

    private EntityUtil() {
    }

    @SuppressWarnings("unchecked")
    public static Object getEntityInCrosshair(MinecraftHook hook, double reach) {
        try {
            Object player = hook.getPlayer();
            Object mc = hook.getMinecraft();
            if (player == null || mc == null) {
                return null;
            }

            ClassLoader loader = hook.getGameLoader();
            Class<?> vec3 = Class.forName(findClass(loader, "Vec3", "net.minecraft.util.Vec3"), true, loader);
            Class<?> aabb = Class.forName(findClass(loader, "AxisAlignedBB", "net.minecraft.util.AxisAlignedBB"), true, loader);

            Method getEye = findMethod(player.getClass(), "getPositionEyes", float.class);
            Method getLook = findMethod(player.getClass(), "getLook", float.class);
            getEye.setAccessible(true);
            getLook.setAccessible(true);
            Object eye = getEye.invoke(player, 1.0F);
            Object look = getLook.invoke(player, 1.0F);

            Object end = addVector(vec3, eye, scaleVector(vec3, look, reach));

            Object world = getWorld(mc);
            if (world == null) {
                return null;
            }

            Method getEntities = findMethod(world.getClass(), "getEntitiesWithinAABBExcludingEntity", aabb, Object.class);
            if (getEntities == null) {
                return null;
            }

            Object bb = getEntityBoundingBox(player);
            Object expanded = expandBoundingBox(aabb, bb, look, reach);

            List<Object> entities = (List<Object>) getEntities.invoke(world, expanded, player);
            if (entities == null) {
                return null;
            }

            Object closest = null;
            double closestDist = reach;

            for (Object entity : entities) {
                if (!canBeCollidedWith(entity)) {
                    continue;
                }
                double dist = distanceToEntity(player, entity);
                if (dist < closestDist) {
                    closestDist = dist;
                    closest = entity;
                }
            }
            return closest;
        } catch (Throwable t) {
            return null;
        }
    }

    private static Object getWorld(Object mc) throws IllegalAccessException {
        for (Field f : mc.getClass().getDeclaredFields()) {
            if (Modifier.isStatic(f.getModifiers())) {
                continue;
            }
            f.setAccessible(true);
            Object val = f.get(mc);
            if (val != null && val.getClass().getName().toLowerCase().contains("world")) {
                return val;
            }
        }
        return null;
    }

    private static Object getEntityBoundingBox(Object entity) throws Exception {
        Method m = findMethod(entity.getClass(), "getEntityBoundingBox");
        m.setAccessible(true);
        return m.invoke(entity);
    }

    private static boolean canBeCollidedWith(Object entity) {
        try {
            Method m = findMethod(entity.getClass(), "canBeCollidedWith");
            if (m == null) {
                return true;
            }
            m.setAccessible(true);
            return (Boolean) m.invoke(entity);
        } catch (Throwable t) {
            return true;
        }
    }

    private static double distanceToEntity(Object player, Object entity) {
        try {
            Method m = findMethod(player.getClass(), "getDistanceToEntity", entity.getClass());
            if (m == null) {
                m = findMethod(player.getClass(), "getDistance", entity.getClass());
            }
            if (m == null) {
                return Double.MAX_VALUE;
            }
            m.setAccessible(true);
            Object result = m.invoke(player, entity);
            if (result instanceof Float) {
                return ((Float) result).doubleValue();
            }
            if (result instanceof Double) {
                return (Double) result;
            }
        } catch (Throwable ignored) {
        }
        return Double.MAX_VALUE;
    }

    private static String findClass(ClassLoader loader, String simple, String full) {
        try {
            Class.forName(full, false, loader);
            return full;
        } catch (Throwable t) {
            return simple;
        }
    }

    private static Method findMethod(Class<?> c, String namePart, Class<?>... params) {
        for (Class<?> k = c; k != null; k = k.getSuperclass()) {
            for (Method m : k.getDeclaredMethods()) {
                if (m.getName().toLowerCase().contains(namePart.toLowerCase()) && m.getParameterTypes().length == params.length) {
                    boolean ok = true;
                    for (int i = 0; i < params.length; i++) {
                        if (!m.getParameterTypes()[i].isAssignableFrom(params[i]) && !params[i].isAssignableFrom(m.getParameterTypes()[i])) {
                            ok = false;
                            break;
                        }
                    }
                    if (ok) {
                        return m;
                    }
                }
            }
        }
        return null;
    }

    private static Object addVector(Class<?> vec3, Object a, Object b) throws Exception {
        for (Method m : vec3.getMethods()) {
            if (m.getName().toLowerCase().contains("addvector") && m.getParameterTypes().length == 3) {
                Field xf = a.getClass().getDeclaredField(findCoordField(a, "x"));
                Field yf = a.getClass().getDeclaredField(findCoordField(a, "y"));
                Field zf = a.getClass().getDeclaredField(findCoordField(a, "z"));
                xf.setAccessible(true);
                yf.setAccessible(true);
                zf.setAccessible(true);
                double bx = getCoord(b, "x");
                double by = getCoord(b, "y");
                double bz = getCoord(b, "z");
                return m.invoke(a, bx, by, bz);
            }
        }
        return a;
    }

    private static Object scaleVector(Class<?> vec3, Object v, double scale) throws Exception {
        double x = getCoord(v, "x") * scale;
        double y = getCoord(v, "y") * scale;
        double z = getCoord(v, "z") * scale;
        for (Method m : vec3.getMethods()) {
            if (m.getName().equals("<init>") && m.getParameterTypes().length == 3) {
                return m.invoke(null, x, y, z);
            }
        }
        return v;
    }

    private static double getCoord(Object v, String axis) throws Exception {
        Field f = v.getClass().getDeclaredField(findCoordField(v, axis));
        f.setAccessible(true);
        return f.getDouble(v);
    }

    private static String findCoordField(Object v, String axis) {
        for (Field f : v.getClass().getDeclaredFields()) {
            if (f.getType() == double.class && f.getName().toLowerCase().contains(axis)) {
                return f.getName();
            }
        }
        if ("x".equals(axis)) {
            return "field_72450_a";
        }
        if ("y".equals(axis)) {
            return "field_72448_b";
        }
        return "field_72449_c";
    }

    private static Object expandBoundingBox(Class<?> aabbClass, Object bb, Object look, double reach) {
        return bb;
    }
}

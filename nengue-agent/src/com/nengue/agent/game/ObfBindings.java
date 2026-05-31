package com.nengue.agent.game;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;

/** Heuristic field binding for obfuscated MC 1.8.9 clients. */
public final class ObfBindings {

    private ObfBindings() {
    }

    public static Field findBlockReach(Object controller) {
        if (controller == null) {
            return null;
        }
        Field named = ReflectFields.findField(controller.getClass(),
                "blockReachDistance", "field_78770_f");
        if (named != null && named.getType() == float.class) {
            named.setAccessible(true);
            return named;
        }
        Field best = null;
        float bestScore = -1;
        for (Field f : allFloatFields(controller.getClass())) {
            try {
                float v = f.getFloat(controller);
                if (v >= 3.0F && v <= 6.5F) {
                    float score = 10.0F - Math.abs(v - 4.5F);
                    if (score > bestScore) {
                        bestScore = score;
                        best = f;
                    }
                }
            } catch (Throwable ignored) {
            }
        }
        return best;
    }

    /** Sets every float on controller that looks like reach (3–6). */
    public static void setAllReachFloats(Object controller, float reach) {
        if (controller == null) {
            return;
        }
        for (Field f : allFloatFields(controller.getClass())) {
            try {
                float v = f.getFloat(controller);
                if (v >= 3.5F && v <= 6.0F) {
                    f.setFloat(controller, reach);
                }
            } catch (Throwable ignored) {
            }
        }
    }

    public static Object findPlayerController(Object minecraft, Class<?> mcClass) throws IllegalAccessException {
        if (minecraft == null || mcClass == null) {
            return null;
        }
        Object named = ReflectFields.getField(minecraft,
                "playerController", "field_71442_b", "interactionManager", "gameMode");
        if (named != null) {
            return named;
        }

        Object best = null;
        int bestScore = -1;
        for (Field f : allInstanceFields(mcClass)) {
            if (Modifier.isStatic(f.getModifiers())) {
                continue;
            }
            try {
                f.setAccessible(true);
                Object val = f.get(minecraft);
                if (val == null) {
                    continue;
                }
                int score = scoreAsController(val);
                if (score > bestScore) {
                    bestScore = score;
                    best = val;
                }
            } catch (Throwable ignored) {
            }
        }
        if (bestScore >= 40) {
            return best;
        }
        return findControllerByReachField(minecraft, mcClass);
    }

    public static Object findControllerByReachField(Object minecraft, Class<?> mcClass) throws IllegalAccessException {
        for (Field f : allInstanceFields(mcClass)) {
            if (Modifier.isStatic(f.getModifiers())) {
                continue;
            }
            try {
                f.setAccessible(true);
                Object val = f.get(minecraft);
                if (val != null && findBlockReach(val) != null) {
                    return val;
                }
            } catch (Throwable ignored) {
            }
        }
        return null;
    }

    public static Method findAttackMethod(Object controller, Object player) {
        if (controller == null || player == null) {
            return null;
        }
        Class<?> playerClass = player.getClass();
        Class<?> c = controller.getClass();
        Method best = null;
        int bestScore = -1;
        for (Method m : c.getMethods()) {
            if (Modifier.isStatic(m.getModifiers()) || m.getReturnType() != void.class) {
                continue;
            }
            Class<?>[] p = m.getParameterTypes();
            if (p.length != 2 || p[0].isPrimitive() || p[1].isPrimitive()) {
                continue;
            }
            int score = 0;
            if (p[0].isAssignableFrom(playerClass) || playerClass.isAssignableFrom(p[0])) {
                score += 20;
            }
            if (ObfEntityUtil.looksLikeEntity(p[1])) {
                score += 40;
            }
            String n = m.getName().toLowerCase();
            if (n.contains("attack")) {
                score += 30;
            }
            if (score > bestScore) {
                bestScore = score;
                best = m;
            }
        }
        if (best != null && bestScore >= 20) {
            best.setAccessible(true);
            return best;
        }
        return null;
    }

    public static Object getPointedEntityViaField(Object minecraft, Class<?> mcClass, String mopFieldName) {
        if (minecraft == null || mopFieldName == null) {
            return null;
        }
        try {
            Field mopField = ReflectFields.findField(mcClass, mopFieldName);
            if (mopField == null) {
                for (Field f : mcClass.getDeclaredFields()) {
                    if (f.getName().equals(mopFieldName)) {
                        mopField = f;
                        break;
                    }
                }
            }
            if (mopField == null) {
                return null;
            }
            mopField.setAccessible(true);
            Object mop = mopField.get(minecraft);
            if (mop == null) {
                return null;
            }
            Object ent = ReflectFields.getField(mop, "entityHit", "field_72308_g", "entity");
            if (ent != null) {
                return ent;
            }
            for (Field f : mop.getClass().getDeclaredFields()) {
                if (Modifier.isStatic(f.getModifiers())) {
                    continue;
                }
                f.setAccessible(true);
                Object val = f.get(mop);
                if (val != null && ObfEntityUtil.looksLikeEntity(val.getClass())) {
                    return val;
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    public static Object getPointedEntity(Object minecraft, Class<?> mcClass) {
        if (minecraft == null) {
            return null;
        }
        try {
            Object mop = ReflectFields.getFieldValue(minecraft, mcClass,
                    "objectMouseOver", "field_71476_x", "hitResult");
            if (mop == null) {
                return null;
            }
            Object ent = ReflectFields.getField(mop, "entityHit", "field_72308_g", "entity");
            if (ent != null) {
                return ent;
            }
            for (Field f : mop.getClass().getDeclaredFields()) {
                if (Modifier.isStatic(f.getModifiers())) {
                    continue;
                }
                f.setAccessible(true);
                Object val = f.get(mop);
                if (val != null && val != mop && ObfEntityUtil.looksLikeEntity(val.getClass())) {
                    return val;
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static int scoreAsController(Object obj) {
        if (obj == null) {
            return 0;
        }
        Class<?> c = obj.getClass();
        if (c.getName().startsWith("java.") || ObfEntityUtil.looksLikeEntity(c)) {
            return 0;
        }
        int score = 0;
        if (findBlockReach(obj) != null) {
            score += 60;
        }
        if (ObfEntityUtil.collectDoubleFields(c).size() <= 2) {
            score += 15;
        }
        return score;
    }

    /**
     * MC 1.8.9 Entity field order: 0-2 pos, 3-5 motion — always use index 3 on obf clients.
     */
    public static void bindMotionFields(Object player, Class<?> playerClass, Field[] out) throws IllegalAccessException {
        try {
            out[0] = findDoubleFieldNamed(playerClass, "motionX", "field_70159_w");
            out[1] = findDoubleFieldNamed(playerClass, "motionY", "field_70181_x");
            out[2] = findDoubleFieldNamed(playerClass, "motionZ", "field_70179_y");
            return;
        } catch (NoSuchFieldException ignored) {
        }

        List<Field> doubles = ObfEntityUtil.collectDoubleFields(playerClass);
        int idx = ObfBytecode.findBestMotionIndex(player, doubles);
        if (idx < 0 && doubles.size() >= 6) {
            idx = 3;
        }
        if (idx >= 0 && doubles.size() >= idx + 3) {
            out[0] = doubles.get(idx);
            out[1] = doubles.get(idx + 1);
            out[2] = doubles.get(idx + 2);
            out[0].setAccessible(true);
            out[1].setAccessible(true);
            out[2].setAccessible(true);
        }
    }

    public static int getMotionIndex(Object player, Class<?> playerClass, Field motionX) {
        List<Field> doubles = ObfEntityUtil.collectDoubleFields(playerClass);
        return ObfBytecode.resolveMotionIndex(player, doubles, motionX);
    }

    private static Field findDoubleFieldNamed(Class<?> c, String... names) throws NoSuchFieldException {
        Field f = ReflectFields.findField(c, names);
        if (f != null && f.getType() == double.class) {
            f.setAccessible(true);
            return f;
        }
        throw new NoSuchFieldException();
    }

    static List<Field> allFloatFields(Class<?> start) {
        List<Field> list = new ArrayList<Field>();
        for (Class<?> c = start; c != null && !c.getName().startsWith("java."); c = c.getSuperclass()) {
            try {
                for (Field f : c.getDeclaredFields()) {
                    if (f.getType() == float.class && !Modifier.isStatic(f.getModifiers())) {
                        f.setAccessible(true);
                        list.add(f);
                    }
                }
            } catch (Throwable ignored) {
            }
        }
        return list;
    }

    private static List<Field> allInstanceFields(Class<?> start) {
        List<Field> list = new ArrayList<Field>();
        for (Class<?> c = start; c != null && !c.getName().startsWith("java."); c = c.getSuperclass()) {
            try {
                for (Field f : c.getDeclaredFields()) {
                    if (!Modifier.isStatic(f.getModifiers())) {
                        list.add(f);
                    }
                }
            } catch (Throwable ignored) {
            }
        }
        return list;
    }
}

package com.nengue.agent.game;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;

final class ReflectFields {

    private ReflectFields() {
    }

    static Object getField(Object target, String... names) {
        if (target == null) {
            return null;
        }
        Class<?> c = target.getClass();
        for (String name : names) {
            Field f = findField(c, name);
            if (f == null) {
                continue;
            }
            try {
                f.setAccessible(true);
                return f.get(target);
            } catch (Throwable ignored) {
            }
        }
        return null;
    }

    /**
     * Like getField but searches the provided explicit class (not target.getClass()),
     * useful when the target's runtime class is a subclass and the field is on a superclass.
     */
    static Object getFieldValue(Object target, Class<?> startClass, String... names) {
        if (target == null || startClass == null) {
            return null;
        }
        for (String name : names) {
            Field f = findField(startClass, name);
            if (f == null) {
                continue;
            }
            try {
                f.setAccessible(true);
                return f.get(target);
            } catch (Throwable ignored) {
            }
        }
        return null;
    }

    static Field findField(Class<?> start, String... names) {
        for (Class<?> c = start; c != null; c = c.getSuperclass()) {
            for (Field f : c.getDeclaredFields()) {
                for (String n : names) {
                    if (f.getName().equals(n) || f.getName().equalsIgnoreCase(n)) {
                        return f;
                    }
                }
            }
        }
        return null;
    }

    static Field findFieldByTypeHint(Class<?> start, String hint) {
        for (Class<?> c = start; c != null; c = c.getSuperclass()) {
            for (Field f : c.getDeclaredFields()) {
                if (Modifier.isStatic(f.getModifiers())) {
                    continue;
                }
                String tn = f.getType().getName().toLowerCase();
                if (tn.contains(hint.toLowerCase())) {
                    return f;
                }
            }
        }
        return null;
    }

    static Field findBooleanField(Class<?> start, String... names) {
        for (Class<?> c = start; c != null; c = c.getSuperclass()) {
            for (Field f : c.getDeclaredFields()) {
                if (f.getType() != boolean.class) {
                    continue;
                }
                for (String n : names) {
                    if (f.getName().equalsIgnoreCase(n) || f.getName().toLowerCase().contains(n.toLowerCase())) {
                        f.setAccessible(true);
                        return f;
                    }
                }
            }
        }
        return null;
    }

    static void setBoolean(Object target, Field f, boolean v) throws IllegalAccessException {
        if (f != null && target != null) {
            f.setAccessible(true);
            f.setBoolean(target, v);
        }
    }

    static double getDouble(Object target, Field f) throws IllegalAccessException {
        f.setAccessible(true);
        return f.getDouble(target);
    }

    static void setDouble(Object target, Field f, double v) throws IllegalAccessException {
        f.setAccessible(true);
        f.setDouble(target, v);
    }
}

package com.nengue.agent.game;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.FieldVisitor;
import org.objectweb.asm.Opcodes;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;

public final class ObfEntityUtil {

    private ObfEntityUtil() {
    }

    public static boolean looksLikeEntity(Class<?> c) {
        if (c == null) {
            return false;
        }
        byte[] bytes = ClassScanner.loadBytes(c);
        if (bytes == null) {
            return countDoublesSafe(c) >= 6;
        }
        final int[] doubles = {0};
        final int[] floats = {0};
        try {
            ClassReader reader = new ClassReader(bytes);
            reader.accept(new ClassVisitor(Opcodes.ASM9) {
                @Override
                public FieldVisitor visitField(int access, String name, String descriptor,
                        String signature, Object value) {
                    if ("D".equals(descriptor)) {
                        doubles[0]++;
                    }
                    if ("F".equals(descriptor)) {
                        floats[0]++;
                    }
                    return null;
                }
            }, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        } catch (Throwable t) {
            return countDoublesSafe(c) >= 6;
        }
        return doubles[0] >= 4 && floats[0] >= 1;
    }

    public static List<String> listInstanceFields(Class<?> c) {
        List<String> names = new ArrayList<String>();
        byte[] bytes = ClassScanner.loadBytes(c);
        if (bytes == null) {
            return names;
        }
        try {
            ClassReader reader = new ClassReader(bytes);
            reader.accept(new ClassVisitor(Opcodes.ASM9) {
                @Override
                public FieldVisitor visitField(int access, String name, String descriptor,
                        String signature, Object value) {
                    if ((access & Opcodes.ACC_STATIC) == 0) {
                        names.add(name);
                    }
                    return null;
                }
            }, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        } catch (Throwable ignored) {
        }
        return names;
    }

    public static void bindMotionFields(Object player, Class<?> playerClass,
                                        Field[] outMotionXYZ) throws IllegalAccessException {
        List<Field> doubles = collectDoubleFields(playerClass);
        if (doubles.size() >= 6) {
            outMotionXYZ[0] = doubles.get(3);
            outMotionXYZ[1] = doubles.get(4);
            outMotionXYZ[2] = doubles.get(5);
            return;
        }
        if (doubles.size() >= 3) {
            outMotionXYZ[0] = doubles.get(0);
            outMotionXYZ[1] = doubles.get(1);
            outMotionXYZ[2] = doubles.get(2);
        }
    }

    public static List<Field> collectDoubleFields(Class<?> start) {
        List<Field> doubles = new ArrayList<Field>();
        List<Class<?>> chain = new ArrayList<Class<?>>();
        for (Class<?> c = start; c != null && !c.getName().startsWith("java."); c = c.getSuperclass()) {
            chain.add(0, c);
        }
        for (Class<?> c : chain) {
            boolean added = false;
            try {
                for (Field f : c.getDeclaredFields()) {
                    if (f.getType() == double.class && !Modifier.isStatic(f.getModifiers())) {
                        f.setAccessible(true);
                        doubles.add(f);
                        added = true;
                    }
                }
            } catch (Throwable ignored) {
            }
            if (!added) {
                for (String fn : listInstanceFields(c)) {
                    try {
                        Field f = c.getDeclaredField(fn);
                        if (f.getType() == double.class && !Modifier.isStatic(f.getModifiers())) {
                            f.setAccessible(true);
                            doubles.add(f);
                        }
                    } catch (Throwable ignored2) {
                    }
                }
            }
        }
        return doubles;
    }

    private static int countDoublesSafe(Class<?> c) {
        int n = 0;
        for (Class<?> k = c; k != null && !k.getName().startsWith("java."); k = k.getSuperclass()) {
            try {
                for (Field f : k.getDeclaredFields()) {
                    if (f.getType() == double.class) {
                        n++;
                    }
                }
            } catch (Throwable ignored) {
            }
        }
        return n;
    }

    public static Field findFloatField(Class<?> start, int indexFromEnd) {
        List<Field> floats = new ArrayList<Field>();
        for (Class<?> c = start; c != null && !c.getName().startsWith("java."); c = c.getSuperclass()) {
            try {
                for (Field f : c.getDeclaredFields()) {
                    if (f.getType() == float.class && !Modifier.isStatic(f.getModifiers())) {
                        f.setAccessible(true);
                        floats.add(0, f);
                    }
                }
            } catch (Throwable ignored) {
            }
        }
        if (floats.isEmpty()) {
            return null;
        }
        int idx = Math.max(0, floats.size() - 1 - indexFromEnd);
        return floats.get(idx);
    }

    public static Field findBoolField(Class<?> start, String... hints) {
        for (Class<?> c = start; c != null && !c.getName().startsWith("java."); c = c.getSuperclass()) {
            try {
                for (Field f : c.getDeclaredFields()) {
                    if (f.getType() != boolean.class || Modifier.isStatic(f.getModifiers())) {
                        continue;
                    }
                    for (String h : hints) {
                        if (f.getName().equalsIgnoreCase(h)) {
                            f.setAccessible(true);
                            return f;
                        }
                    }
                }
            } catch (Throwable ignored) {
            }
        }
        List<Field> bools = new ArrayList<Field>();
        for (Class<?> c = start; c != null && !c.getName().startsWith("java."); c = c.getSuperclass()) {
            try {
                for (Field f : c.getDeclaredFields()) {
                    if (f.getType() == boolean.class && !Modifier.isStatic(f.getModifiers())) {
                        f.setAccessible(true);
                        bools.add(f);
                    }
                }
            } catch (Throwable ignored) {
            }
        }
        return bools.isEmpty() ? null : bools.get(bools.size() - 1);
    }
}

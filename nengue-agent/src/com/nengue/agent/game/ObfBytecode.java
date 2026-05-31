package com.nengue.agent.game;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.FieldVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.instrument.Instrumentation;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Bytecode-level discovery for obfuscated MC 1.8.9 — no MCP names required. */
public final class ObfBytecode implements Opcodes {

    private ObfBytecode() {
    }

    public static String findClickMouse(byte[] mcBytes) {
        if (mcBytes == null) {
            return null;
        }
        final String[] best = {null};
        final int[] bestScore = {0};
        try {
            new ClassReader(mcBytes).accept(new ClassVisitor(ASM9) {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor,
                                                 String signature, String[] exceptions) {
                    if (!"()V".equals(descriptor) || (access & ACC_ABSTRACT) != 0
                            || name.startsWith("<")) {
                        return null;
                    }
                    return new MethodVisitor(ASM9) {
                        private int score;
                        private boolean getField;
                        private boolean attackCall;

                        @Override
                        public void visitFieldInsn(int opcode, String owner, String fname, String desc) {
                            if (opcode == GETFIELD && "L".equals(desc.substring(0, 1))) {
                                getField = true;
                                score += 5;
                            }
                        }

                        @Override
                        public void visitMethodInsn(int opcode, String owner, String mname,
                                                    String mdesc, boolean itf) {
                            if (opcode == INVOKEVIRTUAL || opcode == INVOKEINTERFACE) {
                                if (mdesc != null && mdesc.startsWith("(L") && mdesc.endsWith(")V")
                                        && countParams(mdesc) >= 2) {
                                    attackCall = true;
                                    score += 25;
                                }
                                if ("swingItem".equals(mname) || mname.contains("swing")
                                        || "func_71038_i".equals(mname)) {
                                    score += 15;
                                }
                            }
                        }

                        @Override
                        public void visitEnd() {
                            if (getField && attackCall && score > bestScore[0]) {
                                bestScore[0] = score;
                                best[0] = name;
                            }
                        }
                    };
                }
            }, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        } catch (Throwable ignored) {
        }
        return best[0];
    }

    public static String findObjectMouseOverField(byte[] mcBytes, byte[] mopBytes) {
        if (mcBytes == null || mopBytes == null) {
            return findMopFieldHeuristic(mcBytes);
        }
        String mopInternal = readInternalName(mopBytes);
        if (mopInternal == null) {
            return findMopFieldHeuristic(mcBytes);
        }
        final String[] found = {null};
        try {
            new ClassReader(mcBytes).accept(new ClassVisitor(ASM9) {
                @Override
                public FieldVisitor visitField(int access, String name, String descriptor,
                                               String signature, Object value) {
                    if ((access & ACC_STATIC) == 0 && ("L" + mopInternal + ";").equals(descriptor)) {
                        found[0] = name;
                    }
                    return null;
                }
            }, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        } catch (Throwable ignored) {
        }
        return found[0] != null ? found[0] : findMopFieldHeuristic(mcBytes);
    }

    public static String findMovingObjectPositionClass(Instrumentation inst) {
        if (inst == null) {
            return null;
        }
        Class<?> bestClass = null;
        int bestScore = 0;
        for (Class<?> c : inst.getAllLoadedClasses()) {
            if (c == null || c.isInterface() || c.getName().indexOf('$') >= 0) {
                continue;
            }
            byte[] bytes = ClassScanner.loadBytes(c);
            if (bytes == null) {
                bytes = ClassScanner.captureClassBytes(inst, c);
            }
            if (bytes == null) {
                continue;
            }
            int score = scoreMovingObjectPosition(bytes);
            if (score > bestScore) {
                bestScore = score;
                bestClass = c;
            }
        }
        return bestClass != null ? bestClass.getName() : null;
    }

    public static String findBlockReachMethod(byte[] controllerBytes) {
        if (controllerBytes == null) {
            return null;
        }
        final String[] best = {null};
        final int[] bestScore = {0};
        try {
            new ClassReader(controllerBytes).accept(new ClassVisitor(ASM9) {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor,
                                                 String signature, String[] exceptions) {
                    if (!"()F".equals(descriptor) || (access & ACC_ABSTRACT) != 0
                            || name.startsWith("<")) {
                        return null;
                    }
                    return new MethodVisitor(ASM9) {
                        private int score;
                        private boolean hasFloatReturn;

                        @Override
                        public void visitLdcInsn(Object value) {
                            if (value instanceof Float) {
                                float f = (Float) value;
                                if (f >= 3.0F && f <= 6.5F) {
                                    score += 40;
                                }
                            }
                        }

                        @Override
                        public void visitInsn(int opcode) {
                            if (opcode >= FCONST_0 && opcode <= FCONST_2) {
                                score += 10;
                            }
                        }

                        @Override
                        public void visitFieldInsn(int opcode, String owner, String fname, String desc) {
                            if (opcode == GETFIELD && "F".equals(desc)) {
                                score += 20;
                            }
                        }

                        @Override
                        public void visitEnd() {
                            hasFloatReturn = true;
                            if (score > bestScore[0]) {
                                bestScore[0] = score;
                                best[0] = name;
                            }
                        }
                    };
                }
            }, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        } catch (Throwable ignored) {
        }
        return best[0];
    }

    public static String findAttackEntityMethod(byte[] controllerBytes, String playerInternal) {
        if (controllerBytes == null) {
            return null;
        }
        final String[] best = {null};
        final int[] bestScore = {0};
        try {
            new ClassReader(controllerBytes).accept(new ClassVisitor(ASM9) {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor,
                                                 String signature, String[] exceptions) {
                    if ((access & ACC_ABSTRACT) != 0 || !descriptor.startsWith("(L") || !descriptor.endsWith(")V")) {
                        return null;
                    }
                    if (countParams(descriptor) != 2) {
                        return null;
                    }
                    Type[] args = Type.getArgumentTypes(descriptor);
                    if (args[0].getSort() != Type.OBJECT || args[1].getSort() != Type.OBJECT) {
                        return null;
                    }
                    int score = 10;
                    if (playerInternal != null && args[0].getInternalName().equals(playerInternal)) {
                        score += 30;
                    }
                    if (name.toLowerCase().contains("attack")) {
                        score += 20;
                    }
                    if (score > bestScore[0]) {
                        bestScore[0] = score;
                        best[0] = name;
                    }
                    return null;
                }
            }, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        } catch (Throwable ignored) {
        }
        return best[0];
    }

    public static String findLivingUpdateMethod(byte[] bytes) {
        if (bytes == null) {
            return null;
        }
        String named = findNamedMethod(bytes, "onLivingUpdate", "func_70636_a", "m_8119_");
        if (named != null) {
            return named;
        }
        final String[] best = {null};
        final int[] bestScore = {0};
        try {
            new ClassReader(bytes).accept(new ClassVisitor(ASM9) {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor,
                                                 String signature, String[] exceptions) {
                    if (!"()V".equals(descriptor) || (access & ACC_ABSTRACT) != 0
                            || name.startsWith("<")) {
                        return null;
                    }
                    return new MethodVisitor(ASM9) {
                        private int insns;
                        private int score;
                        private boolean invokesSuper;

                        @Override
                        public void visitMethodInsn(int opcode, String owner, String mname,
                                                    String mdesc, boolean itf) {
                            insns++;
                            if (opcode == INVOKESPECIAL && "()V".equals(mdesc)) {
                                invokesSuper = true;
                                score += 15;
                            }
                            if (mdesc != null && mdesc.contains(")V") && mdesc.contains("D")) {
                                score += 5;
                            }
                        }

                        @Override
                        public void visitFieldInsn(int opcode, String owner, String fname, String desc) {
                            insns++;
                            if ("D".equals(desc) && opcode == PUTFIELD) {
                                score += 8;
                            }
                        }

                        @Override
                        public void visitInsn(int opcode) {
                            insns++;
                        }

                        @Override
                        public void visitVarInsn(int opcode, int var) {
                            insns++;
                        }

                        @Override
                        public void visitEnd() {
                            if (insns >= 20 && insns <= 8000 && score > bestScore[0]) {
                                bestScore[0] = score;
                                best[0] = name;
                            }
                        }
                    };
                }
            }, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        } catch (Throwable ignored) {
        }
        return best[0] != null ? best[0] : findLivingUpdateFallback(bytes);
    }

    public static String findLivingUpdateFallback(byte[] bytes) {
        return com.nengue.agent.hook.PlayerTransformer.findLargestVoidMethod(bytes);
    }

    /** Validate motion triplet via write probe — no magnitude heuristics (fail while falling). */
    public static boolean validateMotionTriplet(Object player, List<Field> doubles, int idx) {
        if (player == null || doubles == null || idx < 3 || idx + 2 >= doubles.size()) {
            return false;
        }
        try {
            Field motX = doubles.get(idx);
            Field motY = doubles.get(idx + 1);
            Field motZ = doubles.get(idx + 2);
            if (doubles.size() >= 3) {
                if (motX == doubles.get(0) || motY == doubles.get(1) || motZ == doubles.get(2)) {
                    return false;
                }
            }
            return writeProbe(motY, player);
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean writeProbe(Field field, Object target) {
        if (field == null || target == null) {
            return false;
        }
        try {
            field.setAccessible(true);
            double saved = field.getDouble(target);
            double probe = saved + 0.0001D;
            field.setDouble(target, probe);
            boolean ok = Math.abs(field.getDouble(target) - probe) < 0.00001D;
            field.setDouble(target, saved);
            return ok;
        } catch (Throwable t) {
            return false;
        }
    }

    public static int indexOfField(List<Field> fields, Field target) {
        if (fields == null || target == null) {
            return -1;
        }
        for (int i = 0; i < fields.size(); i++) {
            if (fields.get(i) == target) {
                return i;
            }
        }
        return -1;
    }

    public static int findBestMotionIndex(Object player, List<Field> doubles) {
        if (doubles == null || doubles.size() < 6) {
            return -1;
        }
        int[] candidates = {3, 6, 9, 12};
        for (int idx : candidates) {
            if (idx + 2 < doubles.size() && validateMotionTriplet(player, doubles, idx)) {
                return idx;
            }
        }
        for (int idx = 3; idx + 2 < doubles.size(); idx++) {
            if (validateMotionTriplet(player, doubles, idx)) {
                return idx;
            }
        }
        return -1;
    }

    public static int resolveMotionIndex(Object player, List<Field> doubles, Field motionX) {
        int idx = indexOfField(doubles, motionX);
        if (idx >= 3 && validateMotionTriplet(player, doubles, idx)) {
            return idx;
        }
        return findBestMotionIndex(player, doubles);
    }

    private static String findNamedMethod(byte[] bytes, String... names) {
        final String[] found = {null};
        try {
            new ClassReader(bytes).accept(new ClassVisitor(ASM9) {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor,
                                                 String signature, String[] exceptions) {
                    if (!"()V".equals(descriptor)) {
                        return null;
                    }
                    for (String n : names) {
                        if (n.equals(name)) {
                            found[0] = name;
                        }
                    }
                    return null;
                }
            }, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        } catch (Throwable ignored) {
        }
        return found[0];
    }

    private static String findMopFieldHeuristic(byte[] mcBytes) {
        if (mcBytes == null) {
            return null;
        }
        final Map<String, Integer> refFields = new HashMap<String, Integer>();
        try {
            new ClassReader(mcBytes).accept(new ClassVisitor(ASM9) {
                @Override
                public FieldVisitor visitField(int access, String name, String descriptor,
                                               String signature, Object value) {
                    if ((access & ACC_STATIC) == 0 && descriptor.startsWith("L")
                            && !descriptor.startsWith("Ljava/")) {
                        refFields.put(name, refFields.containsKey(name) ? refFields.get(name) + 1 : 1);
                    }
                    return null;
                }
            }, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        } catch (Throwable ignored) {
        }
        String best = null;
        for (Map.Entry<String, Integer> e : refFields.entrySet()) {
            if (best == null || e.getValue() > refFields.get(best)) {
                best = e.getKey();
            }
        }
        return best;
    }

    private static int scoreMovingObjectPosition(byte[] bytes) {
        final int[] score = {0};
        try {
            new ClassReader(bytes).accept(new ClassVisitor(ASM9) {
                @Override
                public FieldVisitor visitField(int access, String name, String descriptor,
                                               String signature, Object value) {
                    if ((access & ACC_STATIC) != 0) {
                        return null;
                    }
                    if (descriptor.startsWith("L") && !descriptor.startsWith("Ljava/")) {
                        score[0] += 5;
                    }
                    if ("Lnet/minecraft/util/Vec3;".equals(descriptor) || descriptor.contains("Vec3")) {
                        score[0] += 10;
                    }
                    return null;
                }
            }, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        } catch (Throwable ignored) {
        }
        return score[0];
    }

    private static String readInternalName(byte[] bytes) {
        final String[] name = {null};
        try {
            new ClassReader(bytes).accept(new ClassVisitor(ASM9) {
                @Override
                public void visit(int version, int access, String n, String signature,
                                  String superName, String[] interfaces) {
                    name[0] = n;
                }
            }, ClassReader.SKIP_FRAMES);
        } catch (Throwable ignored) {
        }
        return name[0];
    }

    private static int countParams(String desc) {
        return Type.getArgumentTypes(desc).length;
    }

    public static Method resolveMethod(Class<?> c, String name, String descriptor) {
        if (c == null || name == null) {
            return null;
        }
        try {
            for (Method m : c.getMethods()) {
                if (m.getName().equals(name) && (descriptor == null || Type.getMethodDescriptor(m).equals(descriptor))) {
                    m.setAccessible(true);
                    return m;
                }
            }
            Method m = c.getDeclaredMethod(name);
            m.setAccessible(true);
            return m;
        } catch (Throwable t) {
            return null;
        }
    }

    public static Field resolveField(Class<?> c, String name) {
        if (c == null || name == null) {
            return null;
        }
        Field f = ReflectFields.findField(c, name);
        if (f != null) {
            f.setAccessible(true);
        }
        return f;
    }

    public static byte[] classBytes(java.lang.instrument.Instrumentation inst, Class<?> c) {
        byte[] b = ClassScanner.loadBytes(c);
        if (b == null && inst != null) {
            b = ClassScanner.captureClassBytes(inst, c);
        }
        return b;
    }
}

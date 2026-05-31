package com.nengue.agent.game;

import com.nengue.agent.hook.MinecraftTransformer;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.FieldVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

import java.io.InputStream;
import java.lang.instrument.ClassFileTransformer;
import java.lang.instrument.Instrumentation;
import java.util.HashSet;
import java.util.Set;

public final class ClassScanner {

    private static volatile ScanResult lastScan = new ScanResult();
    private static volatile long lastScanTime;

    private ClassScanner() {
    }

    public static ScanResult getLastScan() {
        return lastScan;
    }

    public static Class<?> findMinecraft(Instrumentation inst) {
        long now = System.currentTimeMillis();
        if (now - lastScanTime > 1500 || lastScan.minecraft == null) {
            lastScan = scanInternal(inst);
            lastScanTime = now;
        }
        return lastScan.minecraft;
    }

    public static ScanResult scan(Instrumentation inst) {
        lastScan = scanInternal(inst);
        lastScanTime = System.currentTimeMillis();
        return lastScan;
    }

    private static ScanResult scanInternal(Instrumentation inst) {
        ScanResult r = new ScanResult();
        Class<?>[] all = inst.getAllLoadedClasses();
        r.loadedClasses = all.length;

        Set<String> guiTypes = new HashSet<String>();
        for (Class<?> c : all) {
            if (c == null || c.isInterface()) {
                continue;
            }
            String name = c.getName();
            if (name.indexOf('$') >= 0 || isPackageBlacklisted(name)) {
                continue;
            }
            byte[] bytes = loadBytes(c);
            if (bytes == null) {
                continue;
            }
            r.bytesOk++;
            guiTypes.addAll(collectGuiScreenTypes(name, bytes));
        }

        Class<?> best = null;
        for (Class<?> c : all) {
            if (c == null || c.isInterface() || c.isPrimitive()) {
                continue;
            }
            String name = c.getName();
            if (name.toLowerCase().contains("minecraft")) {
                r.mcInName++;
            }
            if (name.equals("net.minecraft.client.Minecraft") || name.equals("net.minecraft.client.MinecraftClient")) {
                r.minecraft = c;
                r.bestName = name;
                r.bestScore = 500;
                return r;
            }
        }

        for (Class<?> c : all) {
            if (c == null || c.isInterface() || c.isPrimitive()) {
                continue;
            }
            String name = c.getName();
            if (name.indexOf('$') >= 0 || isPackageBlacklisted(name)) {
                continue;
            }
            byte[] bytes = loadBytes(c);
            if (bytes == null) {
                continue;
            }
            int score = scoreClientClass(name, bytes, guiTypes);
            int named = MinecraftTransformer.scoreMinecraftClass(name, bytes);
            if (named > score) {
                score = named;
            }
            if (score > r.bestScore) {
                r.bestScore = score;
                r.bestName = name;
                best = c;
            }
        }

        if (best != null && r.bestScore >= 150) {
            r.minecraft = best;
        }
        return r;
    }

    public static int scoreBytes(String className, byte[] bytes) {
        if (className.indexOf('$') >= 0 || isPackageBlacklisted(className)) {
            return 0;
        }
        Set<String> gui = collectGuiScreenTypes(className, bytes);
        return scoreClientClass(className, bytes, gui);
    }

    private static int scoreClientClass(String className, byte[] bytes, Set<String> guiTypes) {
        if (className.indexOf('$') >= 0 || isPackageBlacklisted(className)) {
            return 0;
        }

        String self = className.replace('.', '/');
        final int[] score = {0};
        final boolean[] staticSelf = {false};
        final boolean[] displayGui = {false};
        final boolean[] tickVoid = {false};
        final int[] methodCount = {0};

        try {
            ClassReader reader = new ClassReader(bytes);
            reader.accept(new ClassVisitor(Opcodes.ASM9) {
                @Override
                public FieldVisitor visitField(int access, String name, String descriptor,
                        String signature, Object value) {
                    if ((access & Opcodes.ACC_STATIC) != 0 && ("L" + self + ";").equals(descriptor)) {
                        staticSelf[0] = true;
                        score[0] += 120;
                    }
                    if ("thePlayer".equals(name) || "field_71439_g".equals(name) || "player".equals(name)) {
                        score[0] += 100;
                    }
                    return null;
                }

                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor,
                        String signature, String[] exceptions) {
                    methodCount[0]++;
                    if ("()V".equals(descriptor) && (access & Opcodes.ACC_PUBLIC) != 0) {
                        tickVoid[0] = true;
                    }
                    if (!displayGui[0] && descriptor.startsWith("(L") && descriptor.endsWith(";)V")) {
                        String param = descriptor.substring(2, descriptor.length() - 2);
                        if (guiTypes.contains(param)) {
                            displayGui[0] = true;
                            score[0] += 150;
                        }
                    }
                    if (name.contains("displayGui") || "func_147108_a".equals(name)) {
                        displayGui[0] = true;
                        score[0] += 80;
                    }
                    return null;
                }
            }, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        } catch (Throwable t) {
            return 0;
        }

        if (!staticSelf[0]) {
            return 0;
        }

        if (displayGui[0]) {
            score[0] += 40;
        } else if (!tickVoid[0]) {
            return 0;
        }

        if (!className.contains(".")) {
            score[0] += 100;
            if (className.length() >= 2 && className.length() <= 4) {
                score[0] += 80;
            }
        } else if (className.contains("minecraft.client")) {
            score[0] += 120;
        } else {
            score[0] -= 50;
        }

        if (bytes.length > 40000) {
            score[0] += 60;
        } else if (bytes.length < 8000) {
            score[0] -= 40;
        }

        if (methodCount[0] > 80) {
            score[0] += 40;
        }

        return score[0];
    }

    private static Set<String> collectGuiScreenTypes(String className, byte[] bytes) {
        Set<String> types = new HashSet<String>();
        String self = className.replace('.', '/');
        try {
            ClassReader reader = new ClassReader(bytes);
            reader.accept(new ClassVisitor(Opcodes.ASM9) {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor,
                        String signature, String[] exceptions) {
                    if ("(IIF)V".equals(descriptor)) {
                        types.add(self);
                    }
                    return null;
                }
            }, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        } catch (Throwable ignored) {
        }
        return types;
    }

    /** OptiFine, libraries, etc. — never the main client class. */
    public static boolean isPackageBlacklisted(String name) {
        String lower = name.toLowerCase();
        if (lower.contains("optifine")) {
            return true;
        }
        if (lower.contains("netty") || lower.contains("eventexecutor")) {
            return true;
        }
        if (lower.startsWith("com.") || lower.startsWith("org.") || lower.startsWith("io.")) {
            return true;
        }
        if (lower.startsWith("net.") && !lower.startsWith("net.minecraft")) {
            return true;
        }
        if (lower.startsWith("java.") || lower.startsWith("sun.") || lower.startsWith("com.nengue")) {
            return true;
        }
        return false;
    }

    public static byte[] loadBytes(Class<?> c) {
        String res = c.getName().replace('.', '/') + ".class";
        InputStream in = null;
        try {
            in = c.getResourceAsStream("/" + res);
            if (in == null && c.getClassLoader() != null) {
                in = c.getClassLoader().getResourceAsStream(res);
            }
            if (in == null) {
                return null;
            }
            byte[] buf = new byte[8192];
            java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
            int n;
            while ((n = in.read(buf)) > 0) {
                out.write(buf, 0, n);
            }
            return out.toByteArray();
        } catch (Throwable t) {
            return null;
        } finally {
            if (in != null) {
                try {
                    in.close();
                } catch (Throwable ignored) {
                }
            }
        }
    }

    /** Reads .class bytes from disk or via one-shot retransform when resources are unavailable. */
    public static byte[] captureClassBytes(Instrumentation inst, Class<?> c) {
        byte[] fromResource = loadBytes(c);
        if (fromResource != null || inst == null || c == null) {
            return fromResource;
        }
        final byte[][] box = {null};
        final String want = c.getName();
        ClassFileTransformer capture = new ClassFileTransformer() {
            @Override
            public byte[] transform(ClassLoader loader, String className, Class<?> classBeingRedefined,
                                    java.security.ProtectionDomain protectionDomain, byte[] classfileBuffer) {
                if (className != null && className.replace('/', '.').equals(want)) {
                    box[0] = classfileBuffer;
                }
                return null;
            }
        };
        try {
            inst.addTransformer(capture, true);
            inst.retransformClasses(c);
        } catch (Throwable ignored) {
        } finally {
            inst.removeTransformer(capture);
        }
        return box[0];
    }

    public static final class ScanResult {
        public Class<?> minecraft;
        public int loadedClasses;
        public int bytesOk;
        public int mcInName;
        public String bestName = "none";
        public int bestScore;
    }
}

package com.nengue.agent.hook;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.FieldVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

public final class MinecraftTransformer implements Opcodes {

    private volatile String targetInternalName;

    public void setTarget(String internalName) {
        this.targetInternalName = internalName;
    }

    public void clearTarget() {
        targetInternalName = null;
    }

    public byte[] transform(String className, byte[] bytes) {
        if (bytes == null || targetInternalName == null) {
            return null;
        }
        if (!className.replace('.', '/').equals(targetInternalName)) {
            return null;
        }
        return transformTarget(className, bytes);
    }

    public byte[] transformTarget(String className, byte[] bytes) {
        if (bytes == null) {
            return null;
        }
        ClassReader reader = new ClassReader(bytes);
        // COMPUTE_FRAMES: fully recomputes stack frames so JVM verifier accepts injected bytecode.
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_FRAMES) {
            @Override
            protected String getCommonSuperClass(String type1, String type2) {
                // Conservative fallback — safe for simple void-method start/end injections.
                return "java/lang/Object";
            }
        };

        final boolean[] hooked = {false};
        // EXPAND_FRAMES is required when using COMPUTE_FRAMES on the writer.
        reader.accept(new ClassVisitor(ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor,
                                             String signature, String[] exceptions) {
                MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                if ((access & ACC_ABSTRACT) != 0 || (access & ACC_NATIVE) != 0) {
                    return mv;
                }
                final boolean tickMethod = isTickMethod(name, descriptor);
                if (!tickMethod) {
                    // Obfuscated clients: hook game loop via Display.update() instead of named runTick.
                    return new MethodVisitor(ASM9, mv) {
                        @Override
                        public void visitMethodInsn(int opcode, String owner, String mname,
                                                    String mdesc, boolean iface) {
                            if (INVOKESTATIC == opcode
                                    && "update".equals(mname)
                                    && "()V".equals(mdesc)
                                    && owner.contains("Display")) {
                                visitMethodInsn(INVOKESTATIC,
                                        "com/nengue/agent/hook/TickHook", "onTick", "()V", false);
                                hooked[0] = true;
                            }
                            super.visitMethodInsn(opcode, owner, mname, mdesc, iface);
                        }
                    };
                }
                return new MethodVisitor(ASM9, mv) {
                    @Override
                    public void visitCode() {
                        super.visitCode();
                        hooked[0] = true;
                        visitMethodInsn(INVOKESTATIC,
                                "com/nengue/agent/hook/TickHook", "onTick", "()V", false);
                    }
                };
            }
        }, ClassReader.EXPAND_FRAMES);

        if (!hooked[0]) {
            return null;
        }
        System.out.println("[NENGUE CLIENT] Hook injetado: " + className);
        return writer.toByteArray();
    }

    public byte[] transformOverlay(String className, byte[] bytes) {
        // Overlay/render hooks removed — menu is external WinForms panel.
        return null;
    }

    public static boolean hasOverlayMethod(byte[] bytes) {
        if (bytes == null) {
            return false;
        }
        final boolean[] found = {false};
        try {
            new ClassReader(bytes).accept(new ClassVisitor(ASM9) {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
                    if (isOverlayRenderMethod(name, descriptor)) {
                        found[0] = true;
                    }
                    return null;
                }
            }, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        } catch (Throwable ignored) {
        }
        return found[0];
    }

    public static int scoreMinecraftClass(String className, byte[] bytes) {
        String lower = className.toLowerCase();
        if (lower.contains("netty") || lower.contains("eventexecutor") || lower.startsWith("io.")
                || lower.startsWith("java.") || lower.startsWith("com.nengue")) {
            return 0;
        }

        int score = 0;
        if (className.equals("net.minecraft.client.Minecraft")) {
            score += 300;
        }
        if (className.equals("net.minecraft.client.MinecraftClient")) {
            score += 300;
        }
        if (lower.contains("minecraft.client.minecraft")) {
            score += 200;
        }

        try {
            final boolean[] playerField = {false};
            final boolean[] tick = {false};
            final boolean[] displayGui = {false};
            ClassReader reader = new ClassReader(bytes);
            reader.accept(new ClassVisitor(ASM9) {
                @Override
                public FieldVisitor visitField(int access, String name, String descriptor, String signature, Object value) {
                    if ("thePlayer".equals(name) || "field_71439_g".equals(name) || "player".equals(name)
                            || "localPlayer".equals(name) || "clientPlayer".equals(name)) {
                        playerField[0] = true;
                    }
                    return null;
                }

                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
                    if (isTickMethod(name, descriptor) || isRenderLoopMethod(name, descriptor)) {
                        tick[0] = true;
                    }
                    if (name.contains("displayGui") || name.equals("func_147108_a")) {
                        displayGui[0] = true;
                    }
                    return null;
                }
            }, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);

            if (playerField[0]) {
                score += 150;
            }
            if (tick[0]) {
                score += 40;
            }
            if (displayGui[0]) {
                score += 60;
            }
        } catch (Throwable t) {
            return 0;
        }

        if (!lower.contains("minecraft") && score < 100) {
            return 0;
        }
        return score;
    }

    private static boolean isOverlayRenderMethod(String name, String descriptor) {
        if (!"(F)V".equals(descriptor)) {
            return false;
        }
        // MC 1.8.9 SRG: GuiIngame.renderGameOverlay = func_175180_a  (func_180436_a was WRONG)
        if (name.equals("func_175180_a") || name.equals("func_180436_a")) {
            return true;
        }
        if (name.contains("renderGameOverlay") || name.contains("renderHud")) {
            return true;
        }
        String lower = name.toLowerCase();
        return (lower.contains("ingame") || lower.contains("overlay") || lower.contains("hud"))
                && lower.contains("render");
    }

    /**
     * runGameLoop fires once per frame AFTER all rendering; hooking its RETURN gives a safe
     * place to draw the HUD even when the GuiIngame overlay hook is unavailable.
     */
    private static boolean isRenderLoopMethod(String name, String descriptor) {
        if (!"()V".equals(descriptor)) {
            return false;
        }
        // MC 1.8.9 SRG func_71411_j = runGameLoop
        return name.equals("func_71411_j") || name.equals("runGameLoop") || name.equals("m_91326_");
    }

    private static boolean isTickMethod(String name, String descriptor) {
        if (!"()V".equals(descriptor)) {
            return false;
        }
        if (name.equals("runTick") || name.equals("tick") || name.equals("func_71407_l") || name.equals("m_91332_")) {
            return true;
        }
        return name.toLowerCase().contains("runtick");
    }
}
